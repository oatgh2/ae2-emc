package com.ae2emc.reader;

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
import com.ae2emc.block.PayerMode;
import com.ae2emc.network.ReaderStatePayload;

/** EMC Reader screen: mode selector (owner only) and a preview of what the viewer sees. Resent at most 1x/s. */
public class EmcReaderMenu extends AbstractContainerMenu {
    private static final int RESYNC_TICKS = 20;

    private final BlockPos pos;
    @Nullable
    private final EmcReaderBlockEntity blockEntity;
    private final Player player;
    private int ticks = RESYNC_TICKS;
    @Nullable
    private ReaderStatePayload lastSent;

    private ReaderStatePayload state = new ReaderStatePayload(0, "", 0, false, false, -1);

    public EmcReaderMenu(int id, Inventory inv, EmcReaderBlockEntity be) {
        super(ModRegistries.EMC_READER_MENU.get(), id);
        this.pos = be.getBlockPos();
        this.blockEntity = be;
        this.player = inv.player;
    }

    public EmcReaderMenu(int id, Inventory inv, RegistryFriendlyByteBuf buf) {
        super(ModRegistries.EMC_READER_MENU.get(), id);
        this.pos = buf.readBlockPos();
        this.blockEntity = null;
        this.player = inv.player;
    }

    public ReaderStatePayload getState() {
        return state;
    }

    public void setState(ReaderStatePayload state) {
        this.state = state;
    }

    @Override
    public void broadcastChanges() {
        super.broadcastChanges();
        if (blockEntity == null || !(player instanceof ServerPlayer sp) || ++ticks < RESYNC_TICKS) {
            return;
        }
        ticks = 0;
        var node = blockEntity.getMainNode();
        boolean active = blockEntity.isNodeActive();
        long preview = active && node != null ? EmcReaderLogic.visibleEmc(node.getGrid(), sp) : -1;
        var now = new ReaderStatePayload(containerId, blockEntity.getOwnerName(), blockEntity.getMode().ordinal(),
                blockEntity.isOwner(sp), active, preview);
        if (!now.equals(lastSent)) {
            lastSent = now;
            PacketDistributor.sendToPlayer(sp, now);
        }
    }

    public void setMode(ServerPlayer sp, PayerMode mode) {
        if (blockEntity != null && blockEntity.isOwner(sp)) {
            blockEntity.setMode(mode);
            ticks = RESYNC_TICKS;
        }
    }

    @Override
    public boolean stillValid(Player player) {
        if (blockEntity != null && blockEntity.isRemoved()) {
            return false;
        }
        return player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) <= 64;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }
}
