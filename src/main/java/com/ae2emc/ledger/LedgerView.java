package com.ae2emc.ledger;

import java.util.List;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

import appeng.api.stacks.AEKey;

/** What the EMC Assembler screen shows; sent to the client only while the screen is open. */
public record LedgerView(String ownerName, long totalEmc, boolean canClear, int payerMode, boolean canChangeMode,
        List<Row> rows) {
    public record ItemCost(AEKey item, long amount, long emc) {
        static final StreamCodec<RegistryFriendlyByteBuf, ItemCost> STREAM_CODEC = StreamCodec.composite(
                AEKey.STREAM_CODEC, ItemCost::item,
                ByteBufCodecs.VAR_LONG, ItemCost::amount,
                ByteBufCodecs.VAR_LONG, ItemCost::emc,
                ItemCost::new);
    }

    public record Row(AEKey request, String payerName, long emc, long lastTime, List<ItemCost> items) {
        static final StreamCodec<RegistryFriendlyByteBuf, Row> STREAM_CODEC = StreamCodec.composite(
                AEKey.STREAM_CODEC, Row::request,
                ByteBufCodecs.STRING_UTF8, Row::payerName,
                ByteBufCodecs.VAR_LONG, Row::emc,
                ByteBufCodecs.VAR_LONG, Row::lastTime,
                ItemCost.STREAM_CODEC.apply(ByteBufCodecs.list()), Row::items,
                Row::new);
    }

    public static final LedgerView EMPTY = new LedgerView("", 0, false, 0, false, List.of());

    public static final StreamCodec<RegistryFriendlyByteBuf, LedgerView> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, LedgerView::ownerName,
            ByteBufCodecs.VAR_LONG, LedgerView::totalEmc,
            ByteBufCodecs.BOOL, LedgerView::canClear,
            ByteBufCodecs.VAR_INT, LedgerView::payerMode,
            ByteBufCodecs.BOOL, LedgerView::canChangeMode,
            Row.STREAM_CODEC.apply(ByteBufCodecs.list(EmcLedger.MAX_ENTRIES)), LedgerView::rows,
            LedgerView::new);
}
