package com.ae2emc.disassembler;

import java.util.EnumSet;
import java.util.UUID;

import org.jetbrains.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import appeng.api.networking.GridFlags;
import appeng.api.networking.GridHelper;
import appeng.api.networking.IGridNode;
import appeng.api.networking.IGridNodeListener;
import appeng.api.networking.IInWorldGridNodeHost;
import appeng.api.networking.IManagedGridNode;

import com.ae2emc.ModRegistries;
import com.ae2emc.block.PayerMode;
import com.ae2emc.ledger.EmcLedger;
import com.ae2emc.ledger.LedgerHost;

/**
 * EMC Disassembler: an ME network device. While it is active, the amount window of the network's terminals (middle
 * click) gets a "Burn" tab that turns stored items into EMC. Keeps a history like the EMC Assembler; its mode chooses
 * who receives the EMC (the player burning, or the owner).
 */
public class EmcDisassemblerBlockEntity extends BlockEntity implements IInWorldGridNodeHost, LedgerHost {
    private static final IGridNodeListener<EmcDisassemblerBlockEntity> NODE_LISTENER = new IGridNodeListener<>() {
        @Override
        public void onSaveChanges(EmcDisassemblerBlockEntity nodeOwner, IGridNode node) {
            nodeOwner.setChanged();
        }
    };

    private final IManagedGridNode mainNode;
    private final EmcLedger ledger = new EmcLedger();
    @Nullable
    private UUID owner;
    private String ownerName = "";
    private PayerMode mode = PayerMode.REQUESTER;

    public EmcDisassemblerBlockEntity(BlockPos pos, BlockState state) {
        super(ModRegistries.EMC_DISASSEMBLER_BE.get(), pos, state);
        this.mainNode = GridHelper.createManagedNode(this, NODE_LISTENER)
                .setInWorldNode(true)
                .setExposedOnSides(EnumSet.allOf(Direction.class))
                .setFlags(GridFlags.REQUIRE_CHANNEL)
                .setIdlePowerUsage(1.0)
                .setVisualRepresentation(ModRegistries.EMC_DISASSEMBLER_ITEM.get())
                .setTagName("node");
    }

    public void setOwner(Player player) {
        this.owner = player.getUUID();
        this.ownerName = player.getGameProfile().getName();
        mainNode.setOwningPlayer(player);
        setChanged();
    }

    @Nullable
    public UUID getOwner() {
        return owner;
    }

    @Override
    public String getOwnerName() {
        return ownerName;
    }

    @Override
    public boolean isOwner(Player player) {
        return owner != null && owner.equals(player.getUUID());
    }

    @Override
    public EmcLedger getLedger() {
        return ledger;
    }

    @Override
    public void clearLedger() {
        ledger.clear();
        setChanged();
    }

    /** Records EMC produced by burning {@code amount} of {@code item}, credited to {@code receiver}. */
    public void record(appeng.api.stacks.AEKey item, UUID receiver, String receiverName, long amount, long emc) {
        ledger.record(item, receiver, receiverName, item, amount, emc, System.currentTimeMillis());
        setChanged();
    }

    @Override
    public PayerMode getPayerMode() {
        return mode;
    }

    /** Only "who burns" and "owner" make sense here. */
    @Override
    public void setPayerMode(PayerMode mode) {
        this.mode = mode == PayerMode.OWNER ? PayerMode.OWNER : PayerMode.REQUESTER;
        setChanged();
    }

    @Override
    public boolean isHostRemoved() {
        return isRemoved();
    }

    public boolean isNodeActive() {
        return mainNode.isActive();
    }

    @Nullable
    @Override
    public IGridNode getGridNode(Direction dir) {
        return mainNode.getNode();
    }

    @Override
    public void clearRemoved() {
        super.clearRemoved();
        GridHelper.onFirstTick(this, be -> be.mainNode.create(be.getLevel(), be.getBlockPos()));
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        mainNode.destroy();
    }

    @Override
    public void onChunkUnloaded() {
        super.onChunkUnloaded();
        mainNode.destroy();
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        mainNode.saveToNBT(tag);
        if (owner != null) {
            tag.putUUID("owner", owner);
        }
        tag.putString("ownerName", ownerName);
        if (mode != PayerMode.REQUESTER) {
            tag.putString("mode", mode.name());
        }
        if (!ledger.isEmpty()) {
            tag.put("ledger", ledger.save(registries));
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        mainNode.loadFromNBT(tag);
        owner = tag.hasUUID("owner") ? tag.getUUID("owner") : null;
        ownerName = tag.getString("ownerName");
        mode = "OWNER".equals(tag.getString("mode")) ? PayerMode.OWNER : PayerMode.REQUESTER;
        ledger.load(tag.contains("ledger", Tag.TAG_COMPOUND) ? tag.getCompound("ledger") : null, registries);
    }
}
