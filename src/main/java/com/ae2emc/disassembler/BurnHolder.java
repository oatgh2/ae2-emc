package com.ae2emc.disassembler;

import net.minecraft.server.level.ServerPlayer;

/** Duck interface on AE2's CraftAmountMenu (the "Select Amount" window) for the Burn tab. */
public interface BurnHolder {
    boolean ae2emc$hasDisassembler();

    boolean ae2emc$isCraftable();

    long ae2emc$available();

    long ae2emc$unitEmc();

    void ae2emc$burn(ServerPlayer player, long amount);
}
