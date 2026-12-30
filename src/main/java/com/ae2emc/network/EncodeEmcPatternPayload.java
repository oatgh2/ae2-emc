package com.ae2emc.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.item.ItemStack;

import com.ae2emc.AE2Emc;

/**
 * Client → server: "encode an EMC pattern for {@code item} × {@code amount} in the Pattern Encoding Terminal menu
 * {@code containerId}". Sent by the Transmutation tab; fully re-validated by {@link EmcPatternEncoding}.
 */
public record EncodeEmcPatternPayload(int containerId, ItemStack item, int amount) implements CustomPacketPayload {
    public static final Type<EncodeEmcPatternPayload> TYPE = new Type<>(AE2Emc.id("encode_emc_pattern"));

    public static final StreamCodec<RegistryFriendlyByteBuf, EncodeEmcPatternPayload> STREAM_CODEC = StreamCodec
            .composite(
                    ByteBufCodecs.VAR_INT, EncodeEmcPatternPayload::containerId,
                    ItemStack.STREAM_CODEC, EncodeEmcPatternPayload::item,
                    ByteBufCodecs.VAR_INT, EncodeEmcPatternPayload::amount,
                    EncodeEmcPatternPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
