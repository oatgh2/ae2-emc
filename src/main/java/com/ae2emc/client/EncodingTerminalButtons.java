package com.ae2emc.client;

import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import appeng.client.gui.me.items.PatternEncodingTermScreen;
import appeng.menu.me.items.PatternEncodingTermMenu;
import appeng.parts.encoding.EncodingMode;

import com.ae2emc.AE2Emc;
import com.ae2emc.network.SetEmcModePayload;
import com.ae2emc.pattern.EmcModeHolder;

/**
 * Adds the "Use EMC" toggle to AE2's Pattern Encoding Terminal. It sits right below the crafting-result slot of the
 * crafting encoding panel and is only visible in crafting mode.
 */
@EventBusSubscriber(modid = AE2Emc.MODID, value = Dist.CLIENT)
public final class EncodingTerminalButtons {
    // Layout, in AE2 style-JSON terms (offset from the screen's left edge / bottom edge).
    // The crafting result slot is at left=106, bottom=140 (16x16). We place the button just below it.
    private static final int LEFT = 102;
    private static final int BOTTOM = 120;
    private static final int WIDTH = 24;
    private static final int HEIGHT = 11;

    private EncodingTerminalButtons() {
    }

    @SubscribeEvent
    public static void onScreenInit(ScreenEvent.Init.Post event) {
        if (event.getScreen() instanceof PatternEncodingTermScreen<?> screen
                && screen.getMenu() instanceof EmcModeHolder) {
            event.addListener(new EmcModeButton(screen));
        }
    }

    private static final class EmcModeButton extends AbstractButton {
        private static final int COLOR_ON = 0xFF7A3FB8;
        private static final int COLOR_OFF = 0xFF555555;
        private static final int BORDER_ON = 0xFFC9A0F0;
        private static final int BORDER_OFF = 0xFF8B8B8B;

        private final PatternEncodingTermScreen<?> screen;

        EmcModeButton(PatternEncodingTermScreen<?> screen) {
            super(0, 0, WIDTH, HEIGHT, Component.translatable("ae2emc.button.emc_mode"));
            this.screen = screen;
            updatePosition();
        }

        private PatternEncodingTermMenu menu() {
            return screen.getMenu();
        }

        private boolean isOn() {
            return ((EmcModeHolder) menu()).ae2emc$isEmcMode();
        }

        private void updatePosition() {
            setX(screen.getGuiLeft() + LEFT);
            setY(screen.getGuiTop() + screen.getYSize() - BOTTOM);
        }

        @Override
        public void onPress() {
            var menu = menu();
            boolean newState = !isOn();
            ((EmcModeHolder) menu).ae2emc$setEmcMode(newState);
            PacketDistributor.sendToServer(new SetEmcModePayload(menu.containerId, newState));
        }

        /** Only shown (and interactive) while the terminal is in crafting mode. */
        private boolean shown() {
            return menu().getMode() == EncodingMode.CRAFTING;
        }

        @Override
        public boolean isActive() {
            return super.isActive() && shown();
        }

        @Override
        public boolean isMouseOver(double mouseX, double mouseY) {
            return shown() && super.isMouseOver(mouseX, mouseY);
        }

        @Override
        protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
            // AbstractWidget.render is final, so visibility is evaluated here (and in isActive/isMouseOver).
            updatePosition();
            if (!shown()) {
                return;
            }
            boolean on = isOn();
            int x = getX();
            int y = getY();
            int border = on ? BORDER_ON : BORDER_OFF;
            if (isHovered()) {
                border = 0xFFFFFFFF;
            }
            graphics.fill(x, y, x + width, y + height, border);
            graphics.fill(x + 1, y + 1, x + width - 1, y + height - 1, on ? COLOR_ON : COLOR_OFF);

            var font = Minecraft.getInstance().font;
            int textColor = on ? 0xFFFFFF : 0xA0A0A0;
            int textX = x + (width - font.width(getMessage())) / 2;
            int textY = y + (height - 8) / 2 + 1;
            graphics.drawString(font, getMessage(), textX, textY, textColor, on);

            if (isHovered()) {
                Component tooltip = Component.translatable(on ? "ae2emc.button.emc_mode.on" : "ae2emc.button.emc_mode.off");
                List<FormattedCharSequence> lines = font.split(tooltip, 200);
                screen.setTooltipForNextRenderPass(lines);
            }
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput output) {
            defaultButtonNarrationText(output);
        }
    }
}
