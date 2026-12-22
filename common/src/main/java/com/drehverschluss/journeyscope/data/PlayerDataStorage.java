package com.drehverschluss.journeyscope.data;

import com.drehverschluss.journeyscope.Constants;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.HashMap;
import java.util.Map;
import java.util.OptionalInt;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.ChunkPos;

/**
 * One compressed NBT file per player: {@code <world>/journeyscope/<uuid>.dat}. Compressing and writing happen in the background,
 * because a large file takes longer than a tick. Server thread only.
 */
public final class PlayerDataStorage {
    public static final int VERSION = 1;

    private final Path folder;
    /** The last write of each player. The next one waits for it, and so does loading. */
    private final Map<UUID, CompletableFuture<Void>> writes = new HashMap<>();

    public PlayerDataStorage(Path worldFolder) {
        this.folder = worldFolder.resolve(Constants.MOD_ID);
    }

    public Path file(UUID player) {
        return folder.resolve(player + ".dat");
    }

    /** Never fails: a file that cannot be read is renamed and the player starts empty. */
    public PlayerData load(UUID player) {
        CompletableFuture<Void> write = writes.remove(player);
        if (write != null) write.join();
        Path file = file(player);
        if (!Files.exists(file)) return new PlayerData();
        try {
            return read(NbtIo.readCompressed(file, NbtAccounter.unlimitedHeap()));
        } catch (Exception e) {
            PlayerData empty = new PlayerData();
            Path broken = folder.resolve(player + ".dat.broken-" + System.currentTimeMillis());
            try {
                Files.move(file, broken);
                Constants.LOG.error("Could not read the discoveries in {}, the player starts empty. The file is now {}", file, broken.getFileName(), e);
            } catch (IOException moveError) {
                empty.savable = false;
                e.addSuppressed(moveError);
                Constants.LOG.error("Could not read or rename {}. The player starts empty and nothing is saved in this session", file, e);
            }
            return empty;
        }
    }

    /** Saves if something changed. */
    public void save(UUID player, PlayerData data) {
        if (!data.dirty || !data.savable) return;
        data.dirty = false;
        CompoundTag tag = write(data);
        writes.compute(player, (id, previous) -> previous == null
            ? CompletableFuture.runAsync(() -> writeFile(player, tag, data), Util.ioPool())
            : previous.thenRunAsync(() -> writeFile(player, tag, data), Util.ioPool()));
    }

    /** Waits until everything is written. */
    public void finish() {
        writes.values().forEach(CompletableFuture::join);
        writes.clear();
    }

    /** Writes a second file first and then replaces the old one. */
    private void writeFile(UUID player, CompoundTag tag, PlayerData data) {
        Path file = file(player), temp = folder.resolve(player + ".dat.tmp");
        try {
            Files.createDirectories(folder);
            NbtIo.writeCompressed(tag, temp);
            try {
                Files.move(temp, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (Exception e) {
            // the next save tries again
            data.dirty = true;
            Constants.LOG.error("Could not save the discoveries to {}, trying again with the next save", file, e);
        }
    }

    // ---- format

    static CompoundTag write(PlayerData data) {
        CompoundTag root = new CompoundTag();
        root.putInt("version", VERSION);
        CompoundTag dimensions = new CompoundTag();
        data.dimensions.forEach((id, dimension) -> {
            if (dimension.isEmpty()) return;
            CompoundTag tag = new CompoundTag();
            ListTag structures = new ListTag();
            dimension.structures.values().forEach(entry -> structures.add(write(entry)));
            tag.put("structures", structures);
            tag.put("regions", write(dimension.regions));
            // missing in files from before there were layers
            ListTag layers = new ListTag();
            dimension.layers.int2ObjectEntrySet().forEach(layer -> {
                CompoundTag l = new CompoundTag();
                l.putInt("layer", layer.getIntKey());
                l.put("regions", write(layer.getValue()));
                layers.add(l);
            });
            if (!layers.isEmpty()) tag.put("layers", layers);
            dimensions.put(id.toString(), tag);
        });
        root.put("dimensions", dimensions);
        return root;
    }

    private static ListTag write(Long2ObjectMap<RegionLevels> regions) {
        ListTag list = new ListTag();
        regions.long2ObjectEntrySet().forEach(region -> {
            CompoundTag tag = new CompoundTag();
            tag.putInt("x", ChunkPos.getX(region.getLongKey()));
            tag.putInt("z", ChunkPos.getZ(region.getLongKey()));
            tag.putByteArray("levels", region.getValue().toBytes());
            list.add(tag);
        });
        return list;
    }

    private static CompoundTag write(StructureEntry entry) {
        CompoundTag tag = new CompoundTag();
        tag.putString("id", entry.key().id().toString());
        tag.putLong("start", entry.key().startChunk());
        tag.putLong("pos", entry.pos().asLong());
        tag.putInt("min_y", entry.minY());
        tag.putInt("max_y", entry.maxY());
        // missing = not known yet, empty = there is no zone
        if (entry.zone().isKnown()) tag.putString("zone", entry.zone().key());
        if (entry.zone().isPresent()) tag.putInt("zone_level", entry.zone().level());
        // missing = not known yet, -1 = there are no mob levels
        if (MobLevel.isKnown(entry.topLevel())) tag.putInt("top_level", entry.topLevel());
        if (MobLevel.isKnown(entry.bottomLevel())) tag.putInt("bottom_level", entry.bottomLevel());
        // missing = not known
        entry.terrainY().ifPresent(y -> tag.putInt("terrain_y", y));
        // the name is from the time when it also stood for the other values
        tag.putBoolean("complete", entry.heightKnown());
        tag.putBoolean("done", entry.done());
        return tag;
    }

    static PlayerData read(CompoundTag root) throws IOException {
        int version = root.getInt("version");
        if (version != VERSION) throw new IOException("Unknown version " + version);
        PlayerData data = new PlayerData();
        CompoundTag dimensions = root.getCompound("dimensions");
        for (String id : dimensions.getAllKeys()) {
            CompoundTag tag = dimensions.getCompound(id);
            DimensionData dimension = data.dimension(ResourceLocation.parse(id));
            for (Tag t : tag.getList("structures", Tag.TAG_COMPOUND)) {
                StructureEntry entry = readEntry((CompoundTag) t);
                dimension.structures.put(entry.key(), entry);
            }
            readRegions(tag, dimension.regions);
            for (Tag t : tag.getList("layers", Tag.TAG_COMPOUND)) readRegions((CompoundTag) t, dimension.layer(((CompoundTag) t).getInt("layer")));
        }
        return data;
    }

    private static void readRegions(CompoundTag tag, Long2ObjectMap<RegionLevels> regions) {
        for (Tag t : tag.getList("regions", Tag.TAG_COMPOUND)) {
            CompoundTag region = (CompoundTag) t;
            regions.put(ChunkPos.asLong(region.getInt("x"), region.getInt("z")), RegionLevels.fromBytes(region.getByteArray("levels")));
        }
    }

    private static StructureEntry readEntry(CompoundTag tag) {
        String key = tag.getString("zone");
        Zone zone = !tag.contains("zone") ? Zone.UNKNOWN : key.isEmpty() ? Zone.NONE : Zone.of(key, tag.getInt("zone_level"));
        return new StructureEntry(new StructureKey(ResourceLocation.parse(tag.getString("id")), tag.getLong("start")), BlockPos.of(tag.getLong("pos")),
            tag.getInt("min_y"), tag.getInt("max_y"), zone, readLevel(tag, "top_level"), readLevel(tag, "bottom_level"),
            tag.contains("terrain_y") ? OptionalInt.of(tag.getInt("terrain_y")) : OptionalInt.empty(), tag.getBoolean("complete"), tag.getBoolean("done"));
    }

    private static int readLevel(CompoundTag tag, String name) {
        return tag.contains(name) ? Math.max(MobLevel.NONE, tag.getInt(name)) : MobLevel.UNKNOWN;
    }
}
