package com.drehverschluss.journeyscope.client;

import java.util.List;
import java.util.Locale;
import net.minecraft.network.chat.Component;

/** What a structure is drawn as. There are exactly these ten kinds, in the order of the legend. */
public enum StructureKind {
    DUNGEONS, MINESHAFTS, TRIAL_CHAMBERS, MONUMENTS, OUTPOSTS, MANSIONS, VILLAGES, RUINS, SHIPS, OTHER;

    /** The first kind with a matching word wins, see {@link StructureKinds}. OTHER is what is left. */
    static final List<StructureKind> MATCH_ORDER = List.of(MINESHAFTS, TRIAL_CHAMBERS, SHIPS, OUTPOSTS, MANSIONS, MONUMENTS, RUINS, DUNGEONS, VILLAGES);

    /** Name in the rules file and in the saved map state. */
    public final String id = name().toLowerCase(Locale.ROOT);

    public Component title() {
        return Component.translatable("journeyscope.kind." + id);
    }
}
