package com.ae2emc.emc;

import com.mojang.serialization.MapCodec;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import appeng.api.stacks.AEKey;
import appeng.api.stacks.AEKeyType;

import com.ae2emc.AE2Emc;

public final class EmcKeyType extends AEKeyType {
    public static final ResourceLocation ID = AE2Emc.id("emc");
    public static final EmcKeyType INSTANCE = new EmcKeyType();

    private EmcKeyType() {
        super(ID, EmcKey.class, Component.translatable("ae2emc.keytype.emc"));
    }

    @Override
    public MapCodec<? extends AEKey> codec() {
        return EmcKey.MAP_CODEC;
    }

    @Override
    public AEKey readFromPacket(RegistryFriendlyByteBuf input) {
        return EmcKey.INSTANCE;
    }

    @Override
    public String getUnitSymbol() {
        return "EMC";
    }
}
