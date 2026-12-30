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

    private static final char ICON_CHAR = 0xE000;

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
        return withIcon(text, EMC_COLOR);
    }

    /**
     * Icon + text in the given color. The parts are siblings of an empty root: a sibling inherits its parent's style,
     * so making the icon the parent would draw the text with the icon font too.
     */
    public static MutableComponent withIcon(Component text, int color) {
        return Component.empty()
                .append(Component.literal(String.valueOf(ICON_CHAR)).withStyle(ICON_STYLE))
                .append(Component.literal(" "))
                .append(text.copy().withColor(color));
    }

    public static String format(long emc) {
        return String.format("%,d", emc);
    }
}
