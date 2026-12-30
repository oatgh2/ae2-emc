package com.ae2emc.disassembler;

import org.jetbrains.annotations.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import appeng.api.networking.IGrid;
import appeng.api.networking.security.IActionHost;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.AEKey;
import appeng.api.storage.StorageHelper;
import appeng.me.helpers.PlayerSource;

import com.ae2emc.block.PayerMode;
import com.ae2emc.emc.EmcHelper;

/** Burns items stored in an ME network into EMC, through the network's EMC Disassembler. */
public final class EmcBurning {
    private EmcBurning() {
    }

    @Nullable
    public static EmcDisassemblerBlockEntity activeDisassembler(@Nullable IGrid grid) {
        if (grid == null) {
            return null;
        }
        for (var d : grid.getActiveMachines(EmcDisassemblerBlockEntity.class)) {
            return d;
        }
        return null;
    }

    /** EMC of one unit of {@code what}, or 0 if it cannot be burned. */
    public static long unitValue(@Nullable AEKey what) {
        return what instanceof AEItemKey item ? EmcHelper.valueOf(item.toStack()) : 0;
    }

    /** Burns up to {@code amount}; reports the result to the player. Returns how many items were burned. */
    public static long burn(IGrid grid, @Nullable IActionHost host, ServerPlayer player, AEKey what, long amount) {
        var disassembler = activeDisassembler(grid);
        if (disassembler == null) {
            fail(player, "ae2emc.burn.no_disassembler");
            return 0;
        }
        long unit = unitValue(what);
        if (unit <= 0 || !(what instanceof AEItemKey item)) {
            fail(player, "ae2emc.burn.no_value");
            return 0;
        }
        ServerPlayer receiver = player;
        if (disassembler.getPayerMode() == PayerMode.OWNER) {
            receiver = EmcHelper.onlinePlayer(player.getServer(), disassembler.getOwner());
            if (receiver == null) {
                fail(player, "ae2emc.burn.owner_offline");
                return 0;
            }
        }
        long extracted = extract(grid, new PlayerSource(player, host), what, amount, unit);
        if (extracted <= 0) {
            fail(player, "ae2emc.burn.nothing");
            return 0;
        }
        long emc = unit * extracted;
        EmcHelper.insertEmc(receiver, emc, false);

        // Like ProjectE's transmutation table, burning teaches the item to whoever burned it.
        var stack = item.toStack();
        var knowledge = EmcHelper.knowledge(player);
        if (knowledge != null && knowledge.addKnowledge(stack)) {
            knowledge.syncKnowledgeChange(player, moze_intel.projecte.api.ItemInfo.fromStack(stack), true);
        }

        disassembler.record(what, receiver.getUUID(), receiver.getGameProfile().getName(), extracted, emc);
        player.displayClientMessage(Component.translatable("ae2emc.burn.done", String.format("%,d", extracted),
                what.getDisplayName(), String.format("%,d", emc)).withStyle(ChatFormatting.LIGHT_PURPLE), true);
        return extracted;
    }

    /** Takes up to {@code amount} from the network (never more than the EMC counter can hold). */
    public static long extract(IGrid grid, appeng.api.networking.security.IActionSource source, AEKey what,
            long amount, long unit) {
        long maxByEmc = Long.MAX_VALUE / Math.max(1, unit);
        return StorageHelper.poweredExtraction(grid.getEnergyService(), grid.getStorageService().getInventory(),
                what, Math.min(amount, maxByEmc), source);
    }

    private static void fail(ServerPlayer player, String key) {
        player.displayClientMessage(Component.translatable(key).withStyle(ChatFormatting.RED), true);
    }
}
