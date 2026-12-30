package com.ae2emc.reader;

import java.util.LinkedHashSet;
import java.util.UUID;

import org.jetbrains.annotations.Nullable;

import net.minecraft.server.level.ServerPlayer;

import appeng.api.networking.IGrid;

import com.ae2emc.block.PayerMode;
import com.ae2emc.emc.EmcHelper;

/** What EMC a viewer sees in the terminals of a network (read-only). */
public final class EmcReaderLogic {
    private EmcReaderLogic() {
    }

    /** EMC shown to {@code viewer}, or -1 if the network has no active EMC Reader (show nothing). */
    public static long visibleEmc(@Nullable IGrid grid, ServerPlayer viewer) {
        if (grid == null) {
            return -1;
        }
        var readers = grid.getActiveMachines(EmcReaderBlockEntity.class);
        if (readers.isEmpty()) {
            return -1;
        }
        var accounts = new LinkedHashSet<UUID>();
        for (var r : readers) {
            accounts.addAll(accountsFor(r.getMode(), viewer.getUUID(), r.getOwner()));
        }
        var server = viewer.getServer();
        long total = 0;
        for (var id : accounts) {
            long emc = EmcHelper.peekEmc(server, id);
            total = total + emc < total ? Long.MAX_VALUE : total + emc;
        }
        return total;
    }

    /** Accounts a reader in {@code mode} shows to {@code viewer} (each counted once by the caller). */
    public static java.util.List<UUID> accountsFor(PayerMode mode, UUID viewer, @Nullable UUID owner) {
        var list = new java.util.ArrayList<UUID>(2);
        if (mode != PayerMode.OWNER) {
            list.add(viewer);
        }
        if (mode != PayerMode.REQUESTER && owner != null && !owner.equals(viewer)) {
            list.add(owner);
        }
        return list;
    }
}
