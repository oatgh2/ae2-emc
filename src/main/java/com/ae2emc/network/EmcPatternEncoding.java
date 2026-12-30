package com.ae2emc.network;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import appeng.api.crafting.PatternDetailsHelper;
import appeng.api.stacks.AEItemKey;
import appeng.core.definitions.AEItems;
import appeng.menu.me.items.PatternEncodingTermMenu;

import com.ae2emc.emc.EmcHelper;
import com.ae2emc.mixin.PatternEncodingTermMenuAccessor;
import com.ae2emc.pattern.EmcPatternDetails;
import com.ae2emc.pattern.EmcPatternTarget;

/**
 * Server side of the Transmutation tab: encodes an EMC pattern into the Pattern Encoding Terminal's output slot,
 * following the same slot semantics as AE2's {@code PatternEncodingTermMenu.encode()}.
 */
public final class EmcPatternEncoding {
    private EmcPatternEncoding() {
    }

    static void handle(EncodeEmcPatternPayload payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player) {
            encode(player, payload.containerId(), payload.item(), payload.amount());
        }
    }

    public static void encode(ServerPlayer player, int containerId, ItemStack requested, int amount) {
        // Only act on the terminal the player actually has open
        if (!(player.containerMenu instanceof PatternEncodingTermMenu menu)
                || menu.containerId != containerId
                || !menu.stillValid(player)) {
            return;
        }
        if (requested.isEmpty() || amount < 1 || amount > EmcPatternTarget.MAX_AMOUNT) {
            return;
        }

        var item = requested.copyWithCount(1);
        // Never trust the client: knowledge and EMC value are checked server-side
        if (!EmcHelper.knows(player, item)) {
            player.displayClientMessage(Component.translatable("ae2emc.transmutation.not_learned",
                    item.getHoverName()).withStyle(ChatFormatting.RED), false);
            return;
        }
        if (EmcHelper.valueOf(item) <= 0) {
            return;
        }
        var itemKey = AEItemKey.of(item);
        if (itemKey == null) {
            return;
        }

        var slots = (PatternEncodingTermMenuAccessor) menu;
        var encodedSlot = slots.ae2emc$getEncodedPatternSlot();
        var blankSlot = slots.ae2emc$getBlankPatternSlot();

        // Same rules as AE2's encode(): the output slot must be empty or hold an encoded/blank pattern
        var encodeOutput = encodedSlot.getItem();
        if (!encodeOutput.isEmpty()
                && !PatternDetailsHelper.isEncodedPattern(encodeOutput)
                && !AEItems.BLANK_PATTERN.is(encodeOutput)) {
            return;
        }
        if (encodeOutput.isEmpty()) {
            // If nothing is there, consume a blank pattern (pulling one from the network if needed)
            refillBlank(menu, slots);
            var blankPattern = blankSlot.getItem();
            if (blankPattern.isEmpty() || !AEItems.BLANK_PATTERN.is(blankPattern)) {
                player.displayClientMessage(Component.translatable("ae2emc.transmutation.no_blank")
                        .withStyle(ChatFormatting.RED), false);
                return;
            }
            blankPattern.shrink(1);
            if (blankPattern.getCount() <= 0) {
                refillBlank(menu, slots);
            }
        }

        encodedSlot.set(EmcPatternDetails.create(itemKey, amount));
    }

    private static void refillBlank(PatternEncodingTermMenu menu, PatternEncodingTermMenuAccessor slots) {
        // AE2's refillBlank() assumes a grid node; without one there is simply nothing to pull from
        var node = menu.getGridNode();
        if (node != null && node.getGrid() != null) {
            slots.ae2emc$refillBlank();
        }
    }
}
