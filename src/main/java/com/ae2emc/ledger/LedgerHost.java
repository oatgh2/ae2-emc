package com.ae2emc.ledger;

import net.minecraft.world.entity.player.Player;

import com.ae2emc.block.PayerMode;

/** A block with an EMC history and an owner-controlled mode (EMC Assembler, EMC Disassembler). */
public interface LedgerHost {
    EmcLedger getLedger();

    @org.jetbrains.annotations.Nullable
    String getOwnerName();

    boolean isOwner(Player player);

    /** Owner, or an operator, may clear the history. */
    default boolean canClearLedger(Player player) {
        return isOwner(player) || player.hasPermissions(2);
    }

    void clearLedger();

    PayerMode getPayerMode();

    void setPayerMode(PayerMode mode);

    boolean isHostRemoved();
}
