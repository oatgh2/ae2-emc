package com.ae2emc.emc;

import java.math.BigInteger;
import java.util.UUID;

import org.jetbrains.annotations.Nullable;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import moze_intel.projecte.api.capabilities.IKnowledgeProvider;
import moze_intel.projecte.api.capabilities.PECapabilities;
import moze_intel.projecte.api.proxy.IEMCProxy;

/**
 * Access to a player's ProjectE EMC and knowledge.
 * <p>
 * ProjectE only exposes a read-only view of offline players, so all operations require the owner to be online:
 * offline owners are treated as having 0 EMC and no knowledge.
 */
public final class EmcHelper {
    private static final BigInteger LONG_MAX = BigInteger.valueOf(Long.MAX_VALUE);

    private EmcHelper() {
    }

    @Nullable
    public static ServerPlayer onlinePlayer(@Nullable MinecraftServer server, @Nullable UUID owner) {
        if (server == null || owner == null) {
            return null;
        }
        return server.getPlayerList().getPlayer(owner);
    }

    @Nullable
    public static IKnowledgeProvider knowledge(@Nullable ServerPlayer player) {
        return player == null ? null : player.getCapability(PECapabilities.KNOWLEDGE_CAPABILITY);
    }

    /** The player's EMC, capped to Long.MAX_VALUE. 0 when offline. */
    public static long getEmc(@Nullable ServerPlayer player) {
        var k = knowledge(player);
        if (k == null) {
            return 0;
        }
        return k.getEmc().min(LONG_MAX).max(BigInteger.ZERO).longValue();
    }

    /**
     * Read-only EMC of any player, online or offline (ProjectE keeps a read-only view of offline players). Use for
     * display only; it may touch the disk for offline players, so callers should cache it.
     */
    public static long peekEmc(@Nullable MinecraftServer server, @Nullable UUID player) {
        if (player == null) {
            return 0;
        }
        var online = onlinePlayer(server, player);
        if (online != null) {
            return getEmc(online);
        }
        try {
            var k = moze_intel.projecte.api.proxy.ITransmutationProxy.INSTANCE.getKnowledgeProviderFor(player);
            return k == null ? 0 : k.getEmc().min(LONG_MAX).max(BigInteger.ZERO).longValue();
        } catch (RuntimeException e) {
            return 0;
        }
    }

    /** Removes up to {@code amount} EMC. Returns what was (or would be) removed. */
    public static long extractEmc(@Nullable ServerPlayer player, long amount, boolean simulate) {
        var k = knowledge(player);
        if (k == null || amount <= 0) {
            return 0;
        }
        long taken = Math.min(amount, getEmc(player));
        if (!simulate && taken > 0) {
            k.setEmc(k.getEmc().subtract(BigInteger.valueOf(taken)));
            k.syncEmc(player);
        }
        return taken;
    }

    /** Gives EMC back to the player. Returns what was (or would be) accepted (0 when offline). */
    public static long insertEmc(@Nullable ServerPlayer player, long amount, boolean simulate) {
        var k = knowledge(player);
        if (k == null || amount <= 0) {
            return 0;
        }
        if (!simulate) {
            k.setEmc(k.getEmc().add(BigInteger.valueOf(amount)));
            k.syncEmc(player);
        }
        return amount;
    }

    /** EMC value of a single stack (value * count), 0 when it has no EMC. */
    public static long valueOf(ItemStack stack) {
        if (stack.isEmpty()) {
            return 0;
        }
        return IEMCProxy.INSTANCE.getValue(stack) * stack.getCount();
    }

    /** Whether the player has learned this item in the transmutation table (or has full knowledge). */
    public static boolean knows(@Nullable ServerPlayer player, ItemStack stack) {
        var k = knowledge(player);
        return k != null && (k.hasFullKnowledge() || k.hasKnowledge(stack.copyWithCount(1)));
    }
}
