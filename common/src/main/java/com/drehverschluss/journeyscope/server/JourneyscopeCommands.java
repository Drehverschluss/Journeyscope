package com.drehverschluss.journeyscope.server;

import com.drehverschluss.journeyscope.data.DimensionData;
import com.drehverschluss.journeyscope.data.MobLevel;
import com.drehverschluss.journeyscope.data.StructureEntry;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import java.util.Comparator;
import java.util.List;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

/** {@code /journeyscope list|done|reveal|reset}. All texts carry an English fallback for clients without Journeyscope. */
public final class JourneyscopeCommands {
    private static final int LIST_SIZE = 10;
    private static final SimpleCommandExceptionType NOT_INSTALLED = error("not_installed", "This player's client does not have Journeyscope.");
    private static final SimpleCommandExceptionType NO_LIST = error("no_list", "There is no such number. Run /journeyscope list first.");

    private static final SimpleCommandExceptionType STILL_REVEALING = error("still_revealing", "The last reveal for this player is still running.");

    private JourneyscopeCommands() {}

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("journeyscope")
            .then(Commands.literal("list")
                .executes(c -> list(c.getSource(), c.getSource().getPlayerOrException()))
                .then(Commands.argument("player", EntityArgument.player())
                    .requires(source -> source.hasPermission(Commands.LEVEL_GAMEMASTERS))
                    .executes(c -> list(c.getSource(), EntityArgument.getPlayer(c, "player")))))
            .then(Commands.literal("done")
                .then(Commands.argument("number", IntegerArgumentType.integer(1, LIST_SIZE))
                    .executes(c -> done(c.getSource(), IntegerArgumentType.getInteger(c, "number")))))
            .then(Commands.literal("reveal")
                .requires(source -> source.hasPermission(Commands.LEVEL_GAMEMASTERS))
                .executes(c -> reveal(c.getSource(), c.getSource().getPlayerOrException()))
                .then(Commands.argument("player", EntityArgument.player())
                    .executes(c -> reveal(c.getSource(), EntityArgument.getPlayer(c, "player")))))
            .then(Commands.literal("reset")
                .requires(source -> source.hasPermission(Commands.LEVEL_GAMEMASTERS))
                .then(Commands.argument("player", EntityArgument.player())
                    .executes(c -> reset(c.getSource(), EntityArgument.getPlayer(c, "player"))))));
    }

    private static int list(CommandSourceStack source, ServerPlayer target) throws CommandSyntaxException {
        PlayerTracker tracker = tracker(target);
        ResourceLocation dimension = target.serverLevel().dimension().location();
        DimensionData data = tracker.data.dimension(dimension);
        BlockPos from = target.blockPosition();
        List<StructureEntry> visible = data.structures.values().stream()
            .filter(entry -> HiddenStructures.isVisible(target.registryAccess(), entry.key().id()))
            .sorted(Comparator.comparingDouble(entry -> entry.pos().distSqr(from)))
            .toList();
        List<StructureEntry> nearest = visible.subList(0, Math.min(LIST_SIZE, visible.size()));
        // "done" only works for the own player, so only the own list counts
        if (source.getEntity() == target) {
            tracker.lastList = nearest.stream().map(entry -> new PlayerTracker.Listed(dimension, entry.key())).toList();
        }
        source.sendSuccess(() -> text("list.header", "%s has discovered %s structures in %s.", target.getDisplayName(), visible.size(), dimension.toString()), false);
        for (int i = 0; i < nearest.size(); i++) {
            Component line = line(i + 1, nearest.get(i), from);
            source.sendSuccess(() -> line, false);
        }
        return visible.size();
    }

    private static Component line(int number, StructureEntry entry, BlockPos from) {
        Component zone = switch (entry.zone().state()) {
            case UNKNOWN -> text("zone.unknown", "zone not known yet");
            case NONE -> text("zone.none", "no zone");
            case PRESENT -> Component.translatableWithFallback(entry.zone().key(), entry.zone().key()).append(" " + entry.zone().level());
        };
        MutableComponent line = text("list.line", "%s. %s, %s blocks away, %s, level %s to %s, Y %s to %s, ground at Y %s", number, entry.key().id().toString(),
            Math.round(Math.sqrt(entry.pos().distSqr(from))), zone, level(Math.min(entry.bottomLevel(), entry.topLevel())), level(Math.max(entry.bottomLevel(), entry.topLevel())), entry.minY(), entry.maxY(),
            entry.terrainY().isPresent() ? Integer.toString(entry.terrainY().getAsInt()) : "?");
        return entry.done() ? line.append(" ").append(text("list.done", "[done]")) : line;
    }

    private static Component level(int level) {
        return MobLevel.isPresent(level) ? Component.literal(Integer.toString(level)) : Component.literal(level == MobLevel.NONE ? "-" : "?");
    }

    private static int done(CommandSourceStack source, int number) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        PlayerTracker tracker = tracker(player);
        if (number > tracker.lastList.size()) throw NO_LIST.create();
        PlayerTracker.Listed listed = tracker.lastList.get(number - 1);
        DimensionData data = tracker.data.dimensions.get(listed.dimension());
        StructureEntry old = data == null ? null : data.structures.get(listed.key());
        StructureEntry entry = old == null ? null
            : JourneyscopeServer.get().setDone(player, ResourceKey.create(Registries.DIMENSION, listed.dimension()), listed.key(), !old.done());
        if (entry == null) throw NO_LIST.create();
        String id = listed.key().id().toString();
        source.sendSuccess(() -> entry.done() ? text("done.on", "%s is marked as done.", id) : text("done.off", "%s is no longer marked as done.", id), false);
        return entry.done() ? 1 : 0;
    }

    /** Takes some ticks. The answer comes at the end. */
    private static int reveal(CommandSourceStack source, ServerPlayer target) throws CommandSyntaxException {
        boolean started = tracker(target).reveal((structures, added) -> source.sendSuccess(
            () -> text("reveal", "Revealed for %s: %s structures in the loaded chunks, %s of them new.", target.getDisplayName(), structures, added), true));
        if (!started) throw STILL_REVEALING.create();
        return 1;
    }

    private static int reset(CommandSourceStack source, ServerPlayer target) throws CommandSyntaxException {
        tracker(target);
        JourneyscopeServer.get().reset(target);
        source.sendSuccess(() -> text("reset", "Deleted all discoveries of %s.", target.getDisplayName()), true);
        return 1;
    }

    private static PlayerTracker tracker(ServerPlayer player) throws CommandSyntaxException {
        JourneyscopeServer server = JourneyscopeServer.get();
        PlayerTracker tracker = server == null ? null : server.tracker(player);
        if (tracker == null) throw NOT_INSTALLED.create();
        return tracker;
    }

    private static MutableComponent text(String key, String english, Object... args) {
        return Component.translatableWithFallback("commands.journeyscope." + key, english, args);
    }

    private static SimpleCommandExceptionType error(String key, String english) {
        return new SimpleCommandExceptionType(text("error." + key, english));
    }
}
