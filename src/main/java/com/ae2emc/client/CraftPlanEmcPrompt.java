package com.ae2emc.client;

import java.util.ArrayList;
import java.util.List;

import org.jetbrains.annotations.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import org.lwjgl.glfw.GLFW;

import appeng.client.gui.me.crafting.CraftConfirmScreen;

import moze_intel.projecte.api.capabilities.PECapabilities;

import com.ae2emc.AE2Emc;
import com.ae2emc.mixin.CraftConfirmScreenAccessor;
import com.ae2emc.network.SetUseEmcPayload;
import com.ae2emc.pattern.EmcConfirmHolder;

/**
 * AE2's crafting plan screen, when missing ingredients can be generated with EMC:
 * <ul>
 * <li>a dialog asks "Use EMC?" with the cost, before the player starts the job;</li>
 * <li>afterwards a small button between Cancel and Start shows the choice (and the cost) and toggles it.</li>
 * </ul>
 */
@EventBusSubscriber(modid = AE2Emc.MODID, value = Dist.CLIENT)
public final class CraftPlanEmcPrompt {
    private static final int DIALOG_W = 190;
    private static final int DIALOG_H = 96;
    private static final int Z = 500;

    @Nullable
    private static CraftConfirmScreen current;
    private static boolean answered;
    @Nullable
    private static Button toggle;
    @Nullable
    private static Button yes;
    @Nullable
    private static Button no;

    private CraftPlanEmcPrompt() {
    }

    // --- lifecycle ------------------------------------------------------------------------------------------------

    @SubscribeEvent
    static void onInit(ScreenEvent.Init.Post event) {
        if (!(event.getScreen() instanceof CraftConfirmScreen screen)) {
            return;
        }
        if (current != screen) {
            current = screen;
            answered = false; // a new plan screen asks again
        }
        toggle = Button.builder(Component.empty(), b -> send(!holder(screen).ae2emc$isUseEmc()))
                .bounds(0, 0, 0, 20).build();
        toggle.visible = false;
        event.addListener(toggle);
        yes = Button.builder(Component.translatable("ae2emc.plan.dialog.yes"), b -> {
            answered = true;
            send(true);
        }).bounds(0, 0, 80, 20).build();
        no = Button.builder(Component.translatable("ae2emc.plan.dialog.no"), b -> answered = true)
                .bounds(0, 0, 80, 20).build();
    }

    @SubscribeEvent
    static void onClose(ScreenEvent.Closing event) {
        if (event.getScreen() == current) {
            current = null;
            toggle = yes = no = null;
        }
    }

    private static EmcConfirmHolder holder(CraftConfirmScreen screen) {
        return (EmcConfirmHolder) screen.getMenu();
    }

    private static void send(boolean useEmc) {
        if (current != null) {
            PacketDistributor.sendToServer(new SetUseEmcPayload(current.getMenu().containerId, useEmc));
        }
    }

    private static boolean dialogOpen(CraftConfirmScreen screen) {
        var h = holder(screen);
        return h.ae2emc$isEmcOffered() && !h.ae2emc$isUseEmc() && !answered;
    }

    // --- small toggle button --------------------------------------------------------------------------------------

    @SubscribeEvent
    static void onRenderPre(ScreenEvent.Render.Pre event) {
        if (!(event.getScreen() instanceof CraftConfirmScreen screen) || screen != current || toggle == null) {
            return;
        }
        var h = holder(screen);
        // Must be re-evaluated every frame from here: AbstractWidget.render skips renderWidget while invisible
        toggle.visible = (h.ae2emc$isEmcOffered() || h.ae2emc$isUseEmc()) && !dialogOpen(screen);
        if (!toggle.visible) {
            return;
        }
        var start = ((CraftConfirmScreenAccessor) screen).ae2emc$getStartButton();
        int left = screen.getGuiLeft() + 6 + 50 + 4; // AE2's Cancel button: left 6, width 50
        toggle.setX(left);
        toggle.setY(start.getY());
        toggle.setWidth(start.getX() - 4 - left);
        long cost = h.ae2emc$getEmcCost();
        if (h.ae2emc$isUseEmc()) {
            toggle.setMessage(Component.translatable("ae2emc.plan.emc_cost", formatShort(cost))
                    .withStyle(playerEmc() >= cost ? ChatFormatting.LIGHT_PURPLE : ChatFormatting.RED));
        } else {
            toggle.setMessage(Component.translatable("ae2emc.plan.use_emc").withStyle(ChatFormatting.LIGHT_PURPLE));
        }
    }

    // --- dialog ---------------------------------------------------------------------------------------------------

    @SubscribeEvent
    static void onRenderPost(ScreenEvent.Render.Post event) {
        if (!(event.getScreen() instanceof CraftConfirmScreen screen) || screen != current) {
            return;
        }
        var g = event.getGuiGraphics();
        int mx = event.getMouseX();
        int my = event.getMouseY();
        var h = holder(screen);

        if (!dialogOpen(screen)) {
            if (toggle != null && toggle.visible && toggle.isHovered()) {
                g.renderTooltip(Minecraft.getInstance().font, tooltipLines(h), mx, my);
            }
            return;
        }

        var font = Minecraft.getInstance().font;
        long cost = h.ae2emc$getEmcCost();
        long have = playerEmc();
        int x = screen.getGuiLeft() + (screen.getXSize() - DIALOG_W) / 2;
        int y = screen.getGuiTop() + 30;

        g.pose().pushPose();
        g.pose().translate(0, 0, Z);
        g.fill(0, 0, screen.width, screen.height, 0x90000000);
        // vanilla-style panel
        g.fill(x, y, x + DIALOG_W, y + DIALOG_H, 0xFF000000);
        g.fill(x + 1, y + 1, x + DIALOG_W - 1, y + DIALOG_H - 1, 0xFFFFFFFF);
        g.fill(x + 2, y + 2, x + DIALOG_W - 1, y + DIALOG_H - 1, 0xFF555555);
        g.fill(x + 2, y + 2, x + DIALOG_W - 2, y + DIALOG_H - 2, 0xFFC6C6C6);

        int ty = y + 7;
        g.drawString(font, Component.translatable("ae2emc.plan.dialog.title"), x + 8, ty, 0x5B2A86, false);
        ty += 12;
        for (var line : font.split(Component.translatable("ae2emc.plan.offer"), DIALOG_W - 16)) {
            g.drawString(font, line, x + 8, ty, 0x404040, false);
            ty += 10;
        }
        ty += 2;
        g.drawString(font, Component.translatable("ae2emc.plan.cost_line", String.format("%,d", cost)),
                x + 8, ty, 0x404040, false);
        ty += 10;
        g.drawString(font, Component.translatable("ae2emc.plan.your_emc", String.format("%,d", have)),
                x + 8, ty, have >= cost ? 0x404040 : 0xC02020, false);

        int by = y + DIALOG_H - 26;
        if (yes != null && no != null) {
            yes.setX(x + 8);
            yes.setY(by);
            no.setX(x + DIALOG_W - 8 - 80);
            no.setY(by);
            yes.render(g, mx, my, event.getPartialTick());
            no.render(g, mx, my, event.getPartialTick());
        }
        g.pose().popPose();
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    static void onMouseClick(ScreenEvent.MouseButtonPressed.Pre event) {
        if (!(event.getScreen() instanceof CraftConfirmScreen screen) || screen != current || !dialogOpen(screen)) {
            return;
        }
        // The dialog is modal: nothing underneath gets the click
        event.setCanceled(true);
        if (event.getButton() != GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            return;
        }
        if (yes != null && yes.mouseClicked(event.getMouseX(), event.getMouseY(), event.getButton())) {
            return;
        }
        if (no != null) {
            no.mouseClicked(event.getMouseX(), event.getMouseY(), event.getButton());
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    static void onKey(ScreenEvent.KeyPressed.Pre event) {
        if (!(event.getScreen() instanceof CraftConfirmScreen screen) || screen != current || !dialogOpen(screen)) {
            return;
        }
        // Esc answers "no" (instead of closing the plan); Enter must not start the job behind the dialog
        if (event.getKeyCode() == GLFW.GLFW_KEY_ESCAPE) {
            answered = true;
            event.setCanceled(true);
        } else if (event.getKeyCode() == GLFW.GLFW_KEY_ENTER || event.getKeyCode() == GLFW.GLFW_KEY_KP_ENTER) {
            event.setCanceled(true);
        }
    }

    // --- helpers --------------------------------------------------------------------------------------------------

    private static List<FormattedCharSequence> tooltipLines(EmcConfirmHolder h) {
        var font = Minecraft.getInstance().font;
        long cost = h.ae2emc$getEmcCost();
        long have = playerEmc();
        var lines = new ArrayList<Component>();
        lines.add(Component.translatable(h.ae2emc$isUseEmc() ? "ae2emc.plan.using_emc" : "ae2emc.plan.offer")
                .withStyle(ChatFormatting.LIGHT_PURPLE));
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
