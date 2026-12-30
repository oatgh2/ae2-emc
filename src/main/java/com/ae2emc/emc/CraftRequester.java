package com.ae2emc.emc;

import org.jetbrains.annotations.Nullable;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import appeng.api.features.IPlayerRegistry;

/**
 * Which player requested the AE2 crafting job currently being executed. Set by {@code CraftingCpuLogicMixin} around
 * {@code CraftingCpuLogic.executeCrafting} (server thread), so crafting machines receiving a pattern inside that call
 * (e.g. the EMC Assembler in {@code pushPattern}) know who to charge.
 */
public final class CraftRequester {
    private static final ThreadLocal<Integer> CURRENT = new ThreadLocal<>();

    private CraftRequester() {
    }

    public static void set(@Nullable Integer aePlayerId) {
        if (aePlayerId == null) {
            CURRENT.remove();
        } else {
            CURRENT.set(aePlayerId);
        }
    }

    public static void clear() {
        CURRENT.remove();
    }

    /** AE2 player id of the requester of the job being executed, or null (automation / unknown / outside a job). */
    @Nullable
    public static Integer currentId() {
        return CURRENT.get();
    }

    /** The requesting player if they are online, else null. */
    @Nullable
    public static ServerPlayer currentPlayer(@Nullable MinecraftServer server) {
        var id = CURRENT.get();
        if (server == null || id == null) {
            return null;
        }
        return IPlayerRegistry.getConnected(server, id);
    }
}
