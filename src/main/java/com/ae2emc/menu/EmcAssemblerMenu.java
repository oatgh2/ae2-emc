package com.ae2emc.menu;

import org.jetbrains.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

import com.ae2emc.ModRegistries;
import com.ae2emc.ledger.LedgerHost;
import com.ae2emc.ledger.LedgerView;
import com.ae2emc.network.AssemblerLedgerPayload;

/**
 * EMC Assembler screen (no slots). The server sends the ledger when the screen opens, then again only when it changed,
 * at most once per second. Nothing is sent while nobody has the screen open.
 */
public class EmcAssemblerMenu extends AbstractContainerMenu {
    private static final int RESYNC_TICKS = 20;

    private final BlockPos pos;
    @Nullable
    private final LedgerHost blockEntity;
    private final Player player;
    private int sentVersion = Integer.MIN_VALUE;
    private int ticksSinceSend = RESYNC_TICKS;

    /** Client view, filled by {@link AssemblerLedgerPayload}. */
    private LedgerView view = LedgerView.EMPTY;

    /** Server. */
    public EmcAssemblerMenu(net.minecraft.world.inventory.MenuType<?> type, int id, Inventory inv, BlockPos pos,
            LedgerHost be) {
        super(type, id);
        this.pos = pos;
        this.blockEntity = be;
        this.player = inv.player;
    }

    /** Client. */
    public EmcAssemblerMenu(net.minecraft.world.inventory.MenuType<?> type, int id, Inventory inv,
            RegistryFriendlyByteBuf buf) {
        super(type, id);
        this.pos = buf.readBlockPos();
        this.blockEntity = null;
        this.player = inv.player;
    }

    public BlockPos getPos() {
        return pos;
    }

    public LedgerView getView() {
        return view;
    }

    public void setView(LedgerView view) {
        this.view = view;
    }

    @Override
    public void broadcastChanges() {
        super.broadcastChanges();
        if (blockEntity == null || !(player instanceof ServerPlayer sp)) {
            return;
        }
        ticksSinceSend++;
        var ledger = blockEntity.getLedger();
        int version = ledger.version() * 31 + blockEntity.getPayerMode().ordinal();
        if (version != sentVersion && ticksSinceSend >= RESYNC_TICKS) {
            sentVersion = version;
            ticksSinceSend = 0;
            var owner = blockEntity.getOwnerName();
            var view = new LedgerView(owner == null ? "" : owner, ledger.totalEmc(),
                    blockEntity.canClearLedger(sp), blockEntity.getPayerMode().ordinal(), blockEntity.isOwner(sp),
                    ledger.rows());
            PacketDistributor.sendToPlayer(sp, new AssemblerLedgerPayload(containerId, view));
        }
    }

    /** Server: only the owner may change whose EMC is spent. */
    public void setPayerMode(ServerPlayer sp, com.ae2emc.block.PayerMode mode) {
        if (blockEntity != null && blockEntity.isOwner(sp)) {
            blockEntity.setPayerMode(mode);
            ticksSinceSend = RESYNC_TICKS;
        }
    }

    /** Server: clear request from the screen. */
    public void clearLedger(ServerPlayer sp) {
        if (blockEntity != null && blockEntity.canClearLedger(sp)) {
            blockEntity.clearLedger();
            ticksSinceSend = RESYNC_TICKS; // show the result right away
        }
    }

    @Override
    public boolean stillValid(Player player) {
        if (blockEntity != null && blockEntity.isHostRemoved()) {
            return false;
        }
        return player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) <= 64;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }
}
