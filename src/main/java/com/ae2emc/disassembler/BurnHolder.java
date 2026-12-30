package com.ae2emc.disassembler;

import net.minecraft.server.level.ServerPlayer;

/** Duck interface on AE2's CraftAmountMenu (the "Select Amount" window) for the Burn tab. */
public interface BurnHolder {
    boolean ae2emc$hasDisassembler();

    boolean ae2emc$isCraftable();

    long ae2emc$available();

    long ae2emc$unitEmc();

    /** EMC of the player looking at the window. */
    long ae2emc$playerEmc();

    void ae2emc$burn(ServerPlayer player, long amount);
}
