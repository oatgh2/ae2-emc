package com.ae2emc.reader;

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

/**
 * EMC Reader: an ME network device (uses a channel and power) that makes AE2 terminals on its network show an EMC
 * line, read-only. Whose EMC is shown follows {@link PayerMode}: the viewer's, the owner's, or both summed.
 */
public class EmcReaderBlockEntity extends BlockEntity implements IInWorldGridNodeHost {
    private static final IGridNodeListener<EmcReaderBlockEntity> NODE_LISTENER = new IGridNodeListener<>() {
        @Override
        public void onSaveChanges(EmcReaderBlockEntity nodeOwner, IGridNode node) {
            nodeOwner.setChanged();
        }
    };

    private final IManagedGridNode mainNode;
    @Nullable
    private UUID owner;
    private String ownerName = "";
    private PayerMode mode = PayerMode.REQUESTER;

    public EmcReaderBlockEntity(BlockPos pos, BlockState state) {
        super(ModRegistries.EMC_READER_BE.get(), pos, state);
        this.mainNode = GridHelper.createManagedNode(this, NODE_LISTENER)
                .setInWorldNode(true)
                .setExposedOnSides(EnumSet.allOf(Direction.class))
                .setFlags(GridFlags.REQUIRE_CHANNEL)
                .setIdlePowerUsage(1.0)
                .setVisualRepresentation(ModRegistries.EMC_READER_ITEM.get())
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

    public String getOwnerName() {
        return ownerName;
    }

    public boolean isOwner(Player player) {
        return owner != null && owner.equals(player.getUUID());
    }

    public PayerMode getMode() {
        return mode;
    }

    public void setMode(PayerMode mode) {
        this.mode = mode;
        setChanged();
    }

    /** Connected to a powered network with a channel. */
    public boolean isNodeActive() {
        return mainNode.isActive();
    }

    @Nullable
    public IGridNode getMainNode() {
        return mainNode.getNode();
    }

    @Nullable
    @Override
    public IGridNode getGridNode(Direction dir) {
        return mainNode.getNode();
    }

    // ---------------------------------------------------------------- lifecycle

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

    // ---------------------------------------------------------------- NBT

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
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        mainNode.loadFromNBT(tag);
        owner = tag.hasUUID("owner") ? tag.getUUID("owner") : null;
        ownerName = tag.getString("ownerName");
        mode = PayerMode.REQUESTER;
        if (tag.contains("mode", Tag.TAG_STRING)) {
            try {
                mode = PayerMode.valueOf(tag.getString("mode"));
            } catch (IllegalArgumentException ignored) {
            }
        }
    }
}
