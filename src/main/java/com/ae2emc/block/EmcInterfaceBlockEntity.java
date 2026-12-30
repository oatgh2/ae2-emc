package com.ae2emc.block;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.UUID;

import org.jetbrains.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import appeng.api.config.Actionable;
import appeng.api.crafting.IPatternDetails;
import appeng.api.implementations.blockentities.ICraftingMachine;
import appeng.api.implementations.blockentities.PatternContainerGroup;
import appeng.api.networking.GridFlags;
import appeng.api.networking.GridHelper;
import appeng.api.networking.IGridNode;
import appeng.api.networking.IGridNodeListener;
import appeng.api.networking.IInWorldGridNodeHost;
import appeng.api.networking.IManagedGridNode;
import appeng.api.networking.security.IActionHost;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.AEKey;
import appeng.api.stacks.GenericStack;
import appeng.api.stacks.KeyCounter;
import appeng.api.storage.IStorageMounts;
import appeng.api.storage.IStorageProvider;
import appeng.api.storage.MEStorage;

import com.ae2emc.ModRegistries;
import com.ae2emc.emc.EmcHelper;
import com.ae2emc.emc.EmcKey;
import com.ae2emc.pattern.EmcPatternDetails;

/**
 * Block entity of the EMC Interface.
 * <ul>
 * <li>Exposes the owner's ProjectE EMC to the ME network as {@link EmcKey} (via an {@link IStorageProvider}).</li>
 * <li>Acts as an AE2 {@link ICraftingMachine} that executes {@link EmcPatternDetails}: the EMC input (already
 * extracted from the network by the crafting CPU) is consumed and the recipe outputs are returned to the network.</li>
 * </ul>
 * Outputs are buffered and inserted on the next server tick: AE2's crafting CPU only registers the expected outputs
 * as "waiting for" <em>after</em> {@code pushPattern} returns, so inserting synchronously would bypass the CPU.
 */
public class EmcInterfaceBlockEntity extends BlockEntity
        implements IInWorldGridNodeHost, IActionHost, ICraftingMachine, IStorageProvider {

    private static final String TAG_OWNER = "owner";
    private static final String TAG_OWNER_NAME = "ownerName";
    private static final String TAG_BUFFER = "outputBuffer";
    private static final int RETRY_INTERVAL = 10;

    private static final IGridNodeListener<EmcInterfaceBlockEntity> NODE_LISTENER = new IGridNodeListener<>() {
        @Override
        public void onSaveChanges(EmcInterfaceBlockEntity nodeOwner, IGridNode node) {
            nodeOwner.setChanged();
        }
    };

    private final IManagedGridNode mainNode;
    private final EmcStorage storage = new EmcStorage();
    private final List<GenericStack> outputBuffer = new ArrayList<>();

    @Nullable
    private UUID ownerUuid;
    private String ownerName = "";
    private int retryCooldown = 0;

    public EmcInterfaceBlockEntity(BlockPos pos, BlockState state) {
        super(ModRegistries.EMC_INTERFACE_BE.get(), pos, state);
        this.mainNode = GridHelper.createManagedNode(this, NODE_LISTENER)
                .setInWorldNode(true)
                .setExposedOnSides(EnumSet.allOf(Direction.class))
                .setFlags(GridFlags.REQUIRE_CHANNEL)
                .setIdlePowerUsage(1.0)
                .setVisualRepresentation(ModRegistries.EMC_INTERFACE_ITEM.get())
                .setTagName("proxy")
                .addService(IStorageProvider.class, this);
    }

    // ---------------------------------------------------------------------------------------------------------------
    // Ownership

    public void setOwner(Player player) {
        this.ownerUuid = player.getUUID();
        this.ownerName = player.getGameProfile().getName();
        this.mainNode.setOwningPlayer(player);
        setChanged();
    }

    @Nullable
    public UUID getOwnerUuid() {
        return ownerUuid;
    }

    public String getOwnerName() {
        return ownerName;
    }

    /** The owner if they are online on this server, otherwise null. */
    @Nullable
    public ServerPlayer getOnlineOwner() {
        if (level == null || level.isClientSide()) {
            return null;
        }
        return EmcHelper.onlinePlayer(level.getServer(), ownerUuid);
    }

    // ---------------------------------------------------------------------------------------------------------------
    // Lifecycle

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

    public void serverTick() {
        if (outputBuffer.isEmpty()) {
            return;
        }
        if (retryCooldown > 0) {
            retryCooldown--;
            return;
        }
        flushBuffer();
        if (!outputBuffer.isEmpty()) {
            retryCooldown = RETRY_INTERVAL;
        }
    }

    private void flushBuffer() {
        var node = mainNode.getNode();
        if (node == null || !mainNode.isActive()) {
            return;
        }
        var inventory = node.getGrid().getStorageService().getInventory();
        var source = IActionSource.ofMachine(this);
        boolean changed = false;
        for (int i = 0; i < outputBuffer.size(); i++) {
            var stack = outputBuffer.get(i);
            long inserted = inventory.insert(stack.what(), stack.amount(), Actionable.MODULATE, source);
            if (inserted > 0) {
                changed = true;
                long rest = stack.amount() - inserted;
                if (rest <= 0) {
                    outputBuffer.remove(i--);
                } else {
                    outputBuffer.set(i, new GenericStack(stack.what(), rest));
                }
            }
        }
        if (changed) {
            setChanged();
        }
    }

    /** Drops the buffered outputs into the world (called when the block is broken). */
    public void dropBuffer(Level level, BlockPos pos) {
        var drops = new ArrayList<ItemStack>();
        for (var stack : outputBuffer) {
            stack.what().addDrops(stack.amount(), drops, level, pos);
        }
        outputBuffer.clear();
        for (var drop : drops) {
            Block.popResource(level, pos, drop);
        }
        setChanged();
    }

    // ---------------------------------------------------------------------------------------------------------------
    // NBT

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        mainNode.saveToNBT(tag);
        if (ownerUuid != null) {
            tag.putUUID(TAG_OWNER, ownerUuid);
        }
        tag.putString(TAG_OWNER_NAME, ownerName);
        if (!outputBuffer.isEmpty()) {
            var list = new ListTag();
            for (var stack : outputBuffer) {
                list.add(GenericStack.writeTag(registries, stack));
            }
            tag.put(TAG_BUFFER, list);
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        mainNode.loadFromNBT(tag);
        ownerUuid = tag.hasUUID(TAG_OWNER) ? tag.getUUID(TAG_OWNER) : null;
        ownerName = tag.getString(TAG_OWNER_NAME);
        outputBuffer.clear();
        var list = tag.getList(TAG_BUFFER, Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            var stack = GenericStack.readTag(registries, list.getCompound(i));
            if (stack != null && stack.amount() > 0) {
                outputBuffer.add(stack);
            }
        }
    }

    // ---------------------------------------------------------------------------------------------------------------
    // AE2 grid

    @Override
    public @Nullable IGridNode getGridNode(Direction dir) {
        return mainNode.getNode();
    }

    @Override
    public @Nullable IGridNode getActionableNode() {
        return mainNode.getNode();
    }

    public IManagedGridNode getMainNode() {
        return mainNode;
    }

    @Override
    public void mountInventories(IStorageMounts storageMounts) {
        storageMounts.mount(storage);
    }

    // ---------------------------------------------------------------------------------------------------------------
    // Crafting machine

    @Override
    public PatternContainerGroup getCraftingMachineInfo() {
        return new PatternContainerGroup(AEItemKey.of(ModRegistries.EMC_INTERFACE_ITEM.get()),
                getBlockState().getBlock().getName(), List.of());
    }

    @Override
    public boolean acceptsPlans() {
        return mainNode.isActive() && outputBuffer.isEmpty() && getOnlineOwner() != null;
    }

    @Override
    public boolean pushPattern(IPatternDetails patternDetails, KeyCounter[] inputs, Direction ejectionDirection) {
        if (!(patternDetails instanceof EmcPatternDetails emcPattern)) {
            return false;
        }
        if (!mainNode.isActive() || !outputBuffer.isEmpty()) {
            return false;
        }
        var owner = getOnlineOwner();
        if (owner == null || !EmcHelper.knowsAll(owner, emcPattern.getIngredients())) {
            return false;
        }

        // The EMC in the inputs has already been taken from the network by the crafting CPU: consume it.
        for (var input : inputs) {
            input.clear();
        }

        // Outputs are inserted next tick (see class javadoc).
        for (var output : emcPattern.getOutputs()) {
            if (output != null && output.amount() > 0) {
                outputBuffer.add(output);
            }
        }
        retryCooldown = 0;
        setChanged();
        return true;
    }

    // ---------------------------------------------------------------------------------------------------------------
    // EMC storage

    private class EmcStorage implements MEStorage {
        @Override
        public boolean isPreferredStorageFor(AEKey what, IActionSource source) {
            return what == EmcKey.INSTANCE;
        }

        @Override
        public long insert(AEKey what, long amount, Actionable mode, IActionSource source) {
            if (what != EmcKey.INSTANCE) {
                return 0;
            }
            return EmcHelper.insertEmc(getOnlineOwner(), amount, mode == Actionable.SIMULATE);
        }

        @Override
        public long extract(AEKey what, long amount, Actionable mode, IActionSource source) {
            if (what != EmcKey.INSTANCE) {
                return 0;
            }
            return EmcHelper.extractEmc(getOnlineOwner(), amount, mode == Actionable.SIMULATE);
        }

        @Override
        public void getAvailableStacks(KeyCounter out) {
            long emc = EmcHelper.getEmc(getOnlineOwner());
            if (emc > 0) {
                out.add(EmcKey.INSTANCE, emc);
            }
        }

        @Override
        public Component getDescription() {
            return Component.translatable("ae2emc.storage.description", ownerName);
        }
    }
}
