package com.ae2emc.client;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import appeng.client.gui.me.crafting.CraftConfirmScreen;

import moze_intel.projecte.api.capabilities.PECapabilities;

import com.ae2emc.AE2Emc;
import com.ae2emc.mixin.CraftConfirmScreenAccessor;
import com.ae2emc.network.SetUseEmcPayload;
import com.ae2emc.pattern.EmcConfirmHolder;

/**
 * "Use EMC?" button in AE2's crafting plan screen, between Cancel and Start. Only visible when an EMC alternative
 * exists (or is in use). When on, its label shows the EMC cost.
 */
@EventBusSubscriber(modid = AE2Emc.MODID, value = Dist.CLIENT)
public final class CraftPlanEmcButton extends Button {
    private static final int GAP = 4;

    private final CraftConfirmScreen screen;

    private CraftPlanEmcButton(CraftConfirmScreen screen) {
        super(0, 0, 0, 20, Component.empty(), b -> ((CraftPlanEmcButton) b).toggle(), DEFAULT_NARRATION);
        this.screen = screen;
    }

    @SubscribeEvent
    static void onScreenInit(ScreenEvent.Init.Post event) {
        if (event.getScreen() instanceof CraftConfirmScreen screen) {
            event.addListener(new CraftPlanEmcButton(screen));
        }
    }

    private EmcConfirmHolder holder() {
        return (EmcConfirmHolder) screen.getMenu();
    }

    private void toggle() {
        var h = holder();
        PacketDistributor.sendToServer(new SetUseEmcPayload(screen.getMenu().containerId, !h.ae2emc$isUseEmc()));
    }

    @Override
    public void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        var h = holder();
        this.visible = h.ae2emc$isEmcOffered() || h.ae2emc$isUseEmc();
        if (!this.visible) {
            return;
        }
        // Fill the gap between AE2's Cancel (left 6, width 50) and Start (left 162) buttons
        var start = ((CraftConfirmScreenAccessor) screen).ae2emc$getStartButton();
        int left = screen.getGuiLeft() + 56 + GAP;
        setX(left);
        setY(start.getY());
        setWidth(start.getX() - GAP - left);

        long cost = h.ae2emc$getEmcCost();
        if (h.ae2emc$isUseEmc()) {
            setMessage(Component.translatable("ae2emc.plan.emc_cost", formatShort(cost))
                    .withStyle(playerEmc() >= cost ? ChatFormatting.LIGHT_PURPLE : ChatFormatting.RED));
        } else {
            setMessage(Component.translatable("ae2emc.plan.use_emc").withStyle(ChatFormatting.LIGHT_PURPLE));
        }
        super.renderWidget(graphics, mouseX, mouseY, partialTick);

        if (isHovered()) {
            graphics.renderTooltip(Minecraft.getInstance().font, tooltipLines(h, cost), mouseX, mouseY);
        }
    }

    private List<FormattedCharSequence> tooltipLines(EmcConfirmHolder h, long cost) {
        var font = Minecraft.getInstance().font;
        var lines = new ArrayList<Component>();
        long have = playerEmc();
        if (h.ae2emc$isUseEmc()) {
            lines.add(Component.translatable("ae2emc.plan.using_emc").withStyle(ChatFormatting.LIGHT_PURPLE));
        } else {
            lines.add(Component.translatable("ae2emc.plan.offer").withStyle(ChatFormatting.LIGHT_PURPLE));
        }
        lines.add(Component.translatable("ae2emc.plan.cost_line", String.format("%,d", cost)));
        lines.add(Component.translatable("ae2emc.plan.your_emc", String.format("%,d", have))
                .withStyle(have >= cost ? ChatFormatting.GRAY : ChatFormatting.RED));
        if (have < cost) {
            lines.add(Component.translatable("ae2emc.plan.not_enough").withStyle(ChatFormatting.RED));
        }
        lines.add(Component.translatable(h.ae2emc$isUseEmc() ? "ae2emc.plan.click_disable" : "ae2emc.plan.click_enable")
                .withStyle(ChatFormatting.DARK_GRAY));
        var out = new ArrayList<FormattedCharSequence>();
        for (var line : lines) {
            out.addAll(font.split(line, 220));
        }
        return out;
    }

    private static long playerEmc() {
        var player = Minecraft.getInstance().player;
        if (player == null) {
            return 0;
        }
        var k = player.getCapability(PECapabilities.KNOWLEDGE_CAPABILITY);
        if (k == null) {
            return 0;
        }
        var emc = k.getEmc();
        return emc.bitLength() >= 63 ? Long.MAX_VALUE : emc.longValue();
    }

    private static String formatShort(long v) {
        if (v < 100_000) {
            return String.format("%,d", v);
        }
        String[] units = { "K", "M", "B", "T", "Q" };
        double d = v;
        int i = -1;
        while (d >= 1000 && i < units.length - 1) {
            d /= 1000;
            i++;
        }
        return String.format(d >= 100 ? "%.0f%s" : "%.1f%s", d, units[i]);
    }
}
