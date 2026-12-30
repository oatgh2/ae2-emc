package com.ae2emc.client;

import java.util.HashMap;
import java.util.Map;

import org.jetbrains.annotations.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import appeng.api.stacks.AEKey;
import appeng.menu.me.crafting.CraftConfirmMenu;

import com.ae2emc.AE2Emc;
import com.ae2emc.network.PlanEmcCostsPayload;

/** Client copy of the per-item EMC costs of the crafting plan currently shown, and the EMC icon glyph. */
public final class PlanEmcCosts {
    /** Purple used for EMC text. */
    public static final int EMC_COLOR = 0x9A4FE0;
    private static final Style ICON_STYLE = Style.EMPTY.withFont(AE2Emc.id("emc")).withColor(ChatFormatting.WHITE);

    private static int containerId = -1;
    private static final Map<AEKey, Long> COSTS = new HashMap<>();

    private PlanEmcCosts() {
    }

    public static void handle(PlanEmcCostsPayload payload, IPayloadContext context) {
        containerId = payload.containerId();
        COSTS.clear();
        for (var e : payload.entries()) {
            COSTS.merge(e.what(), e.emc(), Long::sum);
        }
    }

    /** EMC cost of an entry of the open crafting plan, or null if it isn't generated with EMC. */
    @Nullable
    public static Long costOf(AEKey what) {
        var player = Minecraft.getInstance().player;
        if (player == null || !(player.containerMenu instanceof CraftConfirmMenu menu)
                || menu.containerId != containerId) {
            return null;
        }
        return COSTS.get(what);
    }

    /** "◆ 16,384 EMC" with the EMC icon. */
    public static MutableComponent withIcon(Component text) {
        return Component.literal("").withStyle(ICON_STYLE)
                .append(Component.literal(" "))
                .append(text.copy().withColor(EMC_COLOR));
    }

    /** Same, with the text in another color (e.g. red when the player can't afford it). */
    public static MutableComponent withIcon(Component text, int color) {
        var c = withIcon(text);
        c.getSiblings().set(1, text.copy().withColor(color));
        return c;
    }

    public static String format(long emc) {
        return String.format("%,d", emc);
    }
}
