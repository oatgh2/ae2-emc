package com.ae2emc.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import com.ae2emc.AE2Emc;
import com.ae2emc.reader.EmcReaderMenu;

/** Server → client: EMC Reader screen state. {@code preview} is -1 when nothing is shown. */
public record ReaderStatePayload(int containerId, String ownerName, int mode, boolean canChange, boolean active,
        long preview) implements CustomPacketPayload {
    public static final Type<ReaderStatePayload> TYPE = new Type<>(AE2Emc.id("reader_state"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ReaderStatePayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, ReaderStatePayload::containerId,
            ByteBufCodecs.STRING_UTF8, ReaderStatePayload::ownerName,
            ByteBufCodecs.VAR_INT, ReaderStatePayload::mode,
            ByteBufCodecs.BOOL, ReaderStatePayload::canChange,
            ByteBufCodecs.BOOL, ReaderStatePayload::active,
            ByteBufCodecs.VAR_LONG, ReaderStatePayload::preview,
            ReaderStatePayload::new);

    @Override
    public Type<ReaderStatePayload> type() {
        return TYPE;
    }

    static void handle(ReaderStatePayload payload, IPayloadContext context) {
        if (context.player().containerMenu instanceof EmcReaderMenu menu
                && menu.containerId == payload.containerId()) {
            menu.setState(payload);
        }
    }
}
