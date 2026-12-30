package com.ae2emc.pattern;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.AEKey;

/** Data stored on an EMC pattern: the item it transmutes into and how many per craft. */
public record EmcPatternTarget(AEItemKey item, int amount) {
    public static final int MAX_AMOUNT = 64 * 64;

    public static final Codec<EmcPatternTarget> CODEC = RecordCodecBuilder.create(i -> i.group(
            AEItemKey.CODEC.fieldOf("item").forGetter(EmcPatternTarget::item),
            Codec.intRange(1, MAX_AMOUNT).fieldOf("amount").forGetter(EmcPatternTarget::amount))
            .apply(i, EmcPatternTarget::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, EmcPatternTarget> STREAM_CODEC = StreamCodec.composite(
            AEKey.STREAM_CODEC.map(k -> (AEItemKey) k, k -> k), EmcPatternTarget::item,
            ByteBufCodecs.VAR_INT, EmcPatternTarget::amount,
            EmcPatternTarget::new);
}
