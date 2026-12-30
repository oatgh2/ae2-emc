package com.ae2emc.ledger;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.jetbrains.annotations.Nullable;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;

import appeng.api.stacks.AEKey;

/**
 * What an EMC Assembler has spent, aggregated per (requested item, payer) with a per-EMC-item breakdown.
 * <p>
 * Cheap by design: recording is a couple of map updates per executed EMC pattern (no per-tick work), and the size is
 * bounded ({@link #MAX_ENTRIES} entries, least recently used evicted), so NBT and network payloads stay small.
 * {@link #version()} changes on every modification so open screens only resync when something changed.
 */
public final class EmcLedger {
    public static final int MAX_ENTRIES = 100;
    /** Max EMC items kept per entry (an entry normally has a handful). */
    private static final int MAX_ITEMS = 32;

    private record Key(AEKey request, UUID payer) {
    }

    public static final class ItemCost {
        final AEKey item;
        long amount;
        long emc;

        ItemCost(AEKey item) {
            this.item = item;
        }
    }

    public static final class Entry {
        final AEKey request;
        final UUID payer;
        String payerName;
        long emc;
        long lastTime;
        final LinkedHashMap<AEKey, ItemCost> items = new LinkedHashMap<>();

        Entry(AEKey request, UUID payer) {
            this.request = request;
            this.payer = payer;
        }
    }

    private final LinkedHashMap<Key, Entry> entries = new LinkedHashMap<>(16, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<Key, Entry> eldest) {
            return size() > MAX_ENTRIES;
        }
    };
    private long totalEmc;
    private int version;

    /** Records one executed EMC pattern. */
    public void record(AEKey request, UUID payer, String payerName, AEKey item, long amount, long emc, long now) {
        var entry = entries.computeIfAbsent(new Key(request, payer), k -> new Entry(request, payer));
        entry.payerName = payerName;
        entry.emc = saturatedAdd(entry.emc, emc);
        entry.lastTime = now;
        var cost = entry.items.get(item);
        if (cost == null && entry.items.size() < MAX_ITEMS) {
            cost = new ItemCost(item);
            entry.items.put(item, cost);
        }
        if (cost != null) {
            cost.amount = saturatedAdd(cost.amount, amount);
            cost.emc = saturatedAdd(cost.emc, emc);
        }
        totalEmc = saturatedAdd(totalEmc, emc);
        version++;
    }

    public void clear() {
        entries.clear();
        totalEmc = 0;
        version++;
    }

    public int version() {
        return version;
    }

    public long totalEmc() {
        return totalEmc;
    }

    public boolean isEmpty() {
        return entries.isEmpty();
    }

    /** Immutable view for the screen, most recent first. */
    public List<LedgerView.Row> rows() {
        var list = new ArrayList<>(entries.values());
        list.sort(Comparator.comparingLong((Entry e) -> e.lastTime).reversed());
        var rows = new ArrayList<LedgerView.Row>(list.size());
        for (var e : list) {
            var items = new ArrayList<LedgerView.ItemCost>(e.items.size());
            for (var c : e.items.values()) {
                items.add(new LedgerView.ItemCost(c.item, c.amount, c.emc));
            }
            rows.add(new LedgerView.Row(e.request, e.payerName, e.emc, e.lastTime, items));
        }
        return rows;
    }

    // ---------------------------------------------------------------- NBT

    public CompoundTag save(HolderLookup.Provider registries) {
        var tag = new CompoundTag();
        tag.putLong("total", totalEmc);
        var list = new ListTag();
        for (var e : entries.values()) {
            var et = new CompoundTag();
            et.put("request", e.request.toTagGeneric(registries));
            et.putUUID("payer", e.payer);
            et.putString("payerName", e.payerName == null ? "" : e.payerName);
            et.putLong("emc", e.emc);
            et.putLong("last", e.lastTime);
            var items = new ListTag();
            for (var c : e.items.values()) {
                var ct = new CompoundTag();
                ct.put("item", c.item.toTagGeneric(registries));
                ct.putLong("amount", c.amount);
                ct.putLong("emc", c.emc);
                items.add(ct);
            }
            et.put("items", items);
            list.add(et);
        }
        tag.put("entries", list);
        return tag;
    }

    public void load(@Nullable CompoundTag tag, HolderLookup.Provider registries) {
        entries.clear();
        totalEmc = 0;
        version++;
        if (tag == null) {
            return;
        }
        totalEmc = tag.getLong("total");
        var list = tag.getList("entries", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            var et = list.getCompound(i);
            AEKey request;
            try {
                request = AEKey.fromTagGeneric(registries, et.getCompound("request"));
            } catch (RuntimeException ex) {
                request = null;
            }
            if (request == null || !et.hasUUID("payer")) {
                continue; // e.g. the item's mod was removed
            }
            var e = new Entry(request, et.getUUID("payer"));
            e.payerName = et.getString("payerName");
            e.emc = et.getLong("emc");
            e.lastTime = et.getLong("last");
            var items = et.getList("items", Tag.TAG_COMPOUND);
            for (int j = 0; j < items.size(); j++) {
                var ct = items.getCompound(j);
                AEKey item;
                try {
                    item = AEKey.fromTagGeneric(registries, ct.getCompound("item"));
                } catch (RuntimeException ex) {
                    item = null;
                }
                if (item == null) {
                    continue;
                }
                var c = new ItemCost(item);
                c.amount = ct.getLong("amount");
                c.emc = ct.getLong("emc");
                e.items.put(item, c);
            }
            entries.put(new Key(e.request, e.payer), e);
        }
    }

    private static long saturatedAdd(long a, long b) {
        long r = a + b;
        return ((a ^ r) & (b ^ r)) < 0 ? Long.MAX_VALUE : r;
    }
}
