package com.ae2emc.emc;

import java.util.List;

import com.mojang.serialization.MapCodec;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import appeng.api.stacks.AEKey;
import appeng.api.stacks.AEKeyType;

/**
 * The single AE2 key representing a player's ProjectE EMC. Amount = EMC.
 */
public final class EmcKey extends AEKey {
    public static final EmcKey INSTANCE = new EmcKey();
    public static final MapCodec<EmcKey> MAP_CODEC = MapCodec.unit(INSTANCE);

    private EmcKey() {
    }

    @Override
    public AEKeyType getType() {
        return EmcKeyType.INSTANCE;
    }

    @Override
    public AEKey dropSecondary() {
        return this;
    }

    @Override
    public CompoundTag toTag(HolderLookup.Provider registries) {
        return new CompoundTag();
    }

    @Override
    public Object getPrimaryKey() {
        return this;
    }

    @Override
    public ResourceLocation getId() {
        return EmcKeyType.ID;
    }

    @Override
    public void writeToPacket(RegistryFriendlyByteBuf data) {
    }

    @Override
    protected Component computeDisplayName() {
        return Component.translatable("ae2emc.key.emc");
    }

    @Override
    public void addDrops(long amount, List<ItemStack> drops, Level level, BlockPos pos) {
        // EMC is virtual, nothing to drop
    }

    @Override
    public boolean hasComponents() {
        return false;
    }

    @Override
    public boolean equals(Object o) {
        return o == this;
    }

    @Override
    public int hashCode() {
        return 0x454D43;
    }

    @Override
    public String toString() {
        return "EMC";
    }
}
