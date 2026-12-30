package com.ae2emc.client;

import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.neoforged.neoforge.network.PacketDistributor;

import appeng.client.gui.me.items.PatternEncodingTermScreen;

import com.ae2emc.client.transmutation.TransmutationScreenHost;
import com.ae2emc.network.SetEmcAllowedPayload;
import com.ae2emc.pattern.EmcToggleHolder;

/**
 * "EMC" toggle of AE2's Pattern Encoding Terminal ("May use EMC"). Shown in all of AE2's encoding modes, hidden while
 * our Transmutation tab is active.
 * <p>
 * Layout, in AE2 style-JSON terms (offset from the screen's left / bottom edge): right below the encoded-pattern slot
 * (left 147, bottom 118, 16x16), in the column between the mode panels (x 8..132) and the mode tabs (x 173+), above the
 * player inventory (slots at bottom 84). Recomputed every frame since AE2 positions relative to the screen bottom.
 */
final class EmcAllowedToggleButton extends AbstractButton {
    static final int LEFT = 143;
    static final int BOTTOM = 99;
    static final int WIDTH = 24;
    static final int HEIGHT = 11;

    private static final int COLOR_ON = 0xFF7A3FB8;
    private static final int COLOR_OFF = 0xFF555555;
    private static final int BORDER_ON = 0xFFC9A0F0;
    private static final int BORDER_OFF = 0xFF8B8B8B;

    private final PatternEncodingTermScreen<?> screen;

    EmcAllowedToggleButton(PatternEncodingTermScreen<?> screen) {
        super(0, 0, WIDTH, HEIGHT, Component.translatable("ae2emc.button.emc_allowed"));
        this.screen = screen;
        updatePosition();
    }

    private EmcToggleHolder holder() {
        return (EmcToggleHolder) screen.getMenu();
    }

    private boolean isOn() {
        return holder().ae2emc$isEmcAllowed();
    }

    private void updatePosition() {
        setX(screen.getGuiLeft() + LEFT);
        setY(screen.getGuiTop() + screen.getYSize() - BOTTOM);
    }

    /** Hidden while the Transmutation tab replaces AE2's encoding panels. */
    private boolean shown() {
        if (screen instanceof TransmutationScreenHost host) {
            var transmutation = host.ae2emc$getTransmutation();
            return transmutation == null || !transmutation.isActive();
        }
        return true;
    }

    @Override
    public void onPress() {
        boolean newState = !isOn();
        holder().ae2emc$setEmcAllowed(newState); // optimistic; the server value is synced back via @GuiSync
        PacketDistributor.sendToServer(new SetEmcAllowedPayload(screen.getMenu().containerId, newState));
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
        // AbstractWidget.render is final, so position and visibility are evaluated here (and in isActive/isMouseOver)
        updatePosition();
        if (!shown()) {
            return;
        }
        boolean on = isOn();
        int x = getX();
        int y = getY();
        int border = isHovered() ? 0xFFFFFFFF : on ? BORDER_ON : BORDER_OFF;
        graphics.fill(x, y, x + width, y + height, border);
        graphics.fill(x + 1, y + 1, x + width - 1, y + height - 1, on ? COLOR_ON : COLOR_OFF);

        var font = Minecraft.getInstance().font;
        int textColor = on ? 0xFFFFFF : 0xA0A0A0;
        int textX = x + (width - font.width(getMessage())) / 2;
        int textY = y + (height - 8) / 2 + 1;
        graphics.drawString(font, getMessage(), textX, textY, textColor, on);

        if (isHovered()) {
            Component tooltip = Component.translatable(
                    on ? "ae2emc.button.emc_allowed.on" : "ae2emc.button.emc_allowed.off");
            List<FormattedCharSequence> lines = font.split(tooltip, 200);
            screen.setTooltipForNextRenderPass(lines);
        }
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        defaultButtonNarrationText(output);
    }
}
