package com.ae2emc.client;

import org.jetbrains.annotations.Nullable;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/**
 * A tab drawn with AE2's window palette. The selected tab has the window's face color and merges into the window
 * below it; the others are darker. Shows an item or a 16x16 texture as icon, followed by the label.
 */
public class Ae2TabButton extends AbstractButton {
    /** AE2 window palette (sampled from its GUI textures). */
    public static final int BORDER = 0xFF413F54;
    public static final int LIGHT = 0xFFF2F2F2;
    public static final int FACE = 0xFFCBCCD4;
    public static final int SHADOW = 0xFF878FA5;
    private static final int FACE_OFF = 0xFFA4A8BA;
    private static final int TEXT = 0x404040;
    private static final int TEXT_OFF = 0x5A5A6E;

    private final Runnable onPress;
    @Nullable
    private final ItemStack iconItem;
    @Nullable
    private final ResourceLocation iconTexture;
    private boolean selected;

    public Ae2TabButton(int x, int y, int width, int height, Component label, @Nullable ItemStack iconItem,
            @Nullable ResourceLocation iconTexture, Runnable onPress) {
        super(x, y, width, height, label);
        this.iconItem = iconItem;
        this.iconTexture = iconTexture;
        this.onPress = onPress;
    }

    public void setSelected(boolean selected) {
        this.selected = selected;
    }

    @Override
    public void onPress() {
        if (!selected) {
            onPress.run();
        }
    }

    @Override
    protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        int x = getX();
        int y = getY();
        int w = getWidth();
        int h = getHeight();
        if (selected) {
            // extends 2px into the window so it covers the window's top border and looks attached
            int bottom = y + h + 2;
            g.fill(x, y, x + w, bottom, BORDER);
            g.fill(x + 1, y + 1, x + w - 1, bottom, LIGHT);
            g.fill(x + 2, y + 2, x + w - 1, bottom, FACE);
            g.fill(x + w - 2, y + 2, x + w - 1, bottom - 2, SHADOW);
        } else {
            int top = y + 2;
            g.fill(x, top, x + w, y + h, BORDER);
            g.fill(x + 1, top + 1, x + w - 1, y + h, isHoveredOrFocused() && active ? FACE : FACE_OFF);
            g.fill(x + 1, top + 1, x + w - 1, top + 2, LIGHT);
            g.fill(x + w - 2, top + 2, x + w - 1, y + h, SHADOW);
        }
        if (!active && !selected) {
            g.fill(x + 1, y + 3, x + w - 1, y + h, 0x80000000);
        }

        int iconY = y + (h - 16) / 2 + (selected ? 1 : 2);
        int iconX = x + 4;
        if (iconItem != null) {
            g.renderItem(iconItem, iconX, iconY);
        } else if (iconTexture != null) {
            g.blit(iconTexture, iconX, iconY, 0, 0, 16, 16, 16, 16);
        }
        var font = Minecraft.getInstance().font;
        int textY = y + (h - 8) / 2 + (selected ? 1 : 2);
        g.drawString(font, getMessage(), iconX + 19, textY, selected ? TEXT : TEXT_OFF, false);
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        defaultButtonNarrationText(output);
    }
}
