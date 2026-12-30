package com.ae2emc.block;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

import com.mojang.logging.LogUtils;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import appeng.api.crafting.IPatternDetails;
import appeng.api.implementations.blockentities.ICraftingMachine;
import appeng.api.implementations.blockentities.PatternContainerGroup;
import appeng.api.inventories.InternalInventory;
import appeng.api.inventories.ItemTransfer;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.GenericStack;
import appeng.api.stacks.KeyCounter;

import com.ae2emc.ModRegistries;
import com.ae2emc.emc.CraftRequester;
import com.ae2emc.emc.EmcHelper;
import com.ae2emc.pattern.EmcPatternDetails;

/**
 * EMC Assembler: an AE2 {@link ICraftingMachine} (exposed via {@code AECapabilities.CRAFTING_MACHINE}) that accepts
 * {@link EmcPatternDetails} pushed by an adjacent pattern provider, charges ProjectE EMC and returns the produced items
 * to the provider on its next tick, like AE2's Molecular Assembler.
 */
public class EmcAssemblerBlockEntity extends BlockEntity implements ICraftingMachine {
    private static final Logger LOG = LogUtils.getLogger();

    @Nullable
    private UUID owner;
    @Nullable
    private String ownerName;

    /** EMC spent by this assembler, per requested item and payer (shown in its screen). */
    private final com.ae2emc.ledger.EmcLedger ledger = new com.ae2emc.ledger.EmcLedger();

    private PayerMode payerMode = PayerMode.REQUESTER;

    /** Produced outputs waiting to be returned to the pattern provider. */
    private final List<GenericStack> buffer = new ArrayList<>();
    /** Direction (from this assembler) towards the pattern provider that pushed the current job. */
    @Nullable
    private Direction pushDirection;

    public EmcAssemblerBlockEntity(BlockPos pos, BlockState state) {
        super(ModRegistries.EMC_ASSEMBLER_BE.get(), pos, state);
    }

    // ---------------------------------------------------------------- owner

    public void setOwner(UUID owner, String ownerName) {
        this.owner = owner;
        this.ownerName = ownerName;
        setChanged();
    }

    @Nullable
    public UUID getOwner() {
        return owner;
    }

    @Nullable
    public String getOwnerName() {
        return ownerName;
    }

    // ---------------------------------------------------------------- ICraftingMachine

    @Override
    public PatternContainerGroup getCraftingMachineInfo() {
        return new PatternContainerGroup(AEItemKey.of(ModRegistries.EMC_ASSEMBLER_ITEM.get()),
                ModRegistries.EMC_ASSEMBLER.get().getName(), List.of());
    }

    @Override
    public boolean acceptsPlans() {
        return buffer.isEmpty();
    }

    @Override
    public boolean pushPattern(IPatternDetails patternDetails, KeyCounter[] inputs, Direction ejectionDirection) {
        if (!(patternDetails instanceof EmcPatternDetails pattern) || !buffer.isEmpty()) {
            return false;
        }
        if (level == null || level.isClientSide()) {
            return false;
        }
        var server = level.getServer();
        long cost = pattern.getEmcCost();
        if (cost <= 0) {
            return false;
        }

        boolean hasRequester = CraftRequester.currentId() != null;
        ServerPlayer requester = CraftRequester.currentPlayer(server);
        ServerPlayer ownerPlayer = EmcHelper.onlinePlayer(server, owner);
        if (hasRequester && requester == null && payerMode != PayerMode.OWNER) {
            return false; // requester offline: wait for them
        }
        boolean same = requester != null && ownerPlayer != null && requester.getUUID().equals(ownerPlayer.getUUID());
        long[] split = PayerMode.split(payerMode, cost, hasRequester,
                requester == null ? 0 : EmcHelper.extractEmc(requester, cost, true),
                ownerPlayer == null ? 0 : EmcHelper.extractEmc(ownerPlayer, cost, true), same);
        if (split == null) {
            return false;
        }
        ServerPlayer ownerPayer = same ? requester : ownerPlayer;
        long fromRequester = split[0];
        long fromOwner = split[1];
        long takenR = fromRequester > 0 ? EmcHelper.extractEmc(requester, fromRequester, false) : 0;
        long takenO = fromOwner > 0 ? EmcHelper.extractEmc(ownerPayer, fromOwner, false) : 0;
        if (takenR < fromRequester || takenO < fromOwner) {
            // Should not happen after a successful simulation; refund and refuse.
            if (takenR > 0) {
                EmcHelper.insertEmc(requester, takenR, false);
            }
            if (takenO > 0) {
                EmcHelper.insertEmc(ownerPayer, takenO, false);
            }
            return false;
        }

        var target = pattern.getTarget();
        var request = CraftRequester.currentRequest();
        var requestKey = request != null ? request : target.item();
        long now = System.currentTimeMillis();
        if (takenR > 0) {
            ledger.record(requestKey, requester.getUUID(), requester.getGameProfile().getName(),
                    target.item(), target.amount(), takenR, now);
        }
        if (takenO > 0) {
            ledger.record(requestKey, ownerPayer.getUUID(), ownerPayer.getGameProfile().getName(),
                    target.item(), target.amount(), takenO, now);
        }

        // Outputs are only buffered here: AE2 registers them as "awaited" after pushPattern returns, so they are
        // returned to the provider on the next tick.
        for (var out : pattern.getOutputs()) {
            if (out.amount() > 0) {
                buffer.add(out);
            }
        }
        this.pushDirection = ejectionDirection;
        setChanged();
        return true;
    }

    // ---------------------------------------------------------------- ticking / output

    public void serverTick() {
        if (buffer.isEmpty() || level == null) {
            return;
        }
        pushOut();
    }

    /**
     * Same strategy as {@code MolecularAssemblerBlockEntity.pushOut}: push into the remembered direction (the pattern
     * provider that sent the job, whose return inventory accepts the items); if no direction is known, try all sides.
     * Additionally, if the remembered neighbour no longer exposes an item inventory (provider removed), fall back to
     * all sides so the result is not stuck forever. Whatever doesn't fit stays buffered for the next tick.
     */
    private void pushOut() {
        boolean changed = false;
        List<Direction> targets;
        if (pushDirection != null && wrap(pushDirection) != null) {
            targets = List.of(pushDirection);
        } else {
            targets = List.of(Direction.values());
        }

        for (int i = 0; i < buffer.size(); i++) {
            var stack = buffer.get(i);
            if (!(stack.what() instanceof AEItemKey item)) {
                // EMC patterns only produce items; anything else cannot be returned here.
                LOG.warn("EMC Assembler at {} discarding non-item output {}", worldPosition, stack);
                buffer.remove(i--);
                changed = true;
                continue;
            }
            long remaining = stack.amount();
            for (var d : targets) {
                if (remaining <= 0) {
                    break;
                }
                remaining = pushTo(item, remaining, d);
            }
            if (remaining != stack.amount()) {
                changed = true;
                if (remaining <= 0) {
                    buffer.remove(i--);
                } else {
                    buffer.set(i, new GenericStack(item, remaining));
                }
            }
        }

        if (buffer.isEmpty()) {
            pushDirection = null;
            changed = true;
        }
        if (changed) {
            setChanged();
        }
    }

    @Nullable
    private ItemTransfer wrap(Direction d) {
        return InternalInventory.wrapExternal(level, worldPosition.relative(d), d.getOpposite());
    }

    /** Inserts up to {@code amount} of {@code item} into the neighbour at {@code d}; returns what is left. */
    private long pushTo(AEItemKey item, long amount, Direction d) {
        var adaptor = wrap(d);
        if (adaptor == null) {
            return amount;
        }
        int maxStack = Math.max(1, item.getMaxStackSize());
        while (amount > 0) {
            int count = (int) Math.min(amount, maxStack);
            ItemStack rest = adaptor.addItems(item.toStack(count));
            int inserted = count - (rest.isEmpty() ? 0 : rest.getCount());
            amount -= inserted;
            if (inserted < count) {
                break;
            }
        }
        return amount;
    }

    /** Buffered outputs as item stacks (for dropping when the block is removed). Clears the buffer. */
    public List<ItemStack> takeBufferedItems() {
        var result = new ArrayList<ItemStack>();
        for (var stack : buffer) {
            if (stack.what() instanceof AEItemKey item) {
                long amount = stack.amount();
                int maxStack = Math.max(1, item.getMaxStackSize());
                while (amount > 0) {
                    int count = (int) Math.min(amount, maxStack);
                    result.add(item.toStack(count));
                    amount -= count;
                }
            }
        }
        buffer.clear();
        pushDirection = null;
        setChanged();
        return result;
    }

    public PayerMode getPayerMode() {
        return payerMode;
    }

    public boolean isOwner(net.minecraft.world.entity.player.Player player) {
        return owner != null && owner.equals(player.getUUID());
    }

    public void setPayerMode(PayerMode mode) {
        this.payerMode = mode;
        setChanged();
    }

    public com.ae2emc.ledger.EmcLedger getLedger() {
        return ledger;
    }

    /** Owner, or an operator, may clear the history. */
    public boolean canClearLedger(net.minecraft.world.entity.player.Player player) {
        return (owner != null && owner.equals(player.getUUID())) || player.hasPermissions(2);
    }

    public void clearLedger() {
        ledger.clear();
        setChanged();
    }

    public boolean isWorking() {
        return !buffer.isEmpty();
    }

    // ---------------------------------------------------------------- NBT

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (owner != null) {
            tag.putUUID("owner", owner);
        }
        if (ownerName != null) {
            tag.putString("ownerName", ownerName);
        }
        if (!buffer.isEmpty()) {
            var list = new ListTag();
            for (var stack : buffer) {
                list.add(GenericStack.writeTag(registries, stack));
            }
            tag.put("buffer", list);
        }
        if (pushDirection != null) {
            tag.putInt("pushDirection", pushDirection.get3DDataValue());
        }
        if (payerMode != PayerMode.REQUESTER) {
            tag.putString("payerMode", payerMode.name());
        }
        if (!ledger.isEmpty() || ledger.totalEmc() > 0) {
            tag.put("ledger", ledger.save(registries));
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        owner = tag.hasUUID("owner") ? tag.getUUID("owner") : null;
        ownerName = tag.contains("ownerName", Tag.TAG_STRING) ? tag.getString("ownerName") : null;
        buffer.clear();
        var list = tag.getList("buffer", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            var stack = GenericStack.readTag(registries, list.getCompound(i));
            if (stack != null && stack.amount() > 0) {
                buffer.add(stack);
            }
        }
        payerMode = PayerMode.REQUESTER;
        if (tag.contains("payerMode", Tag.TAG_STRING)) {
            try {
                payerMode = PayerMode.valueOf(tag.getString("payerMode"));
            } catch (IllegalArgumentException ignored) {
            }
        }
        ledger.load(tag.contains("ledger", Tag.TAG_COMPOUND) ? tag.getCompound("ledger") : null, registries);
        pushDirection = tag.contains("pushDirection", Tag.TAG_INT)
                ? Direction.from3DDataValue(tag.getInt("pushDirection"))
                : null;
    }
}
