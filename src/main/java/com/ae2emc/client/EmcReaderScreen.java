package com.ae2emc.client;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.neoforge.network.PacketDistributor;

import com.ae2emc.block.PayerMode;
import com.ae2emc.network.SetReaderModePayload;
import com.ae2emc.reader.EmcReaderMenu;

/** EMC Reader: whose EMC the network's terminals show, and what this player sees. */
public class EmcReaderScreen extends AbstractContainerScreen<EmcReaderMenu> {
    private static final int W = 196;
    private static final int H = 112;
    private static final int C_TEXT = 0x404040;
    private static final int C_MUTED = 0x707070;

    private Button modeButton;
    private int lastTooltipKey = -1;

    public EmcReaderScreen(EmcReaderMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        this.imageWidth = W;
        this.imageHeight = H;
    }

    @Override
    protected void init() {
        super.init();
        modeButton = addRenderableWidget(Button.builder(Component.empty(), b -> {
            var next = PayerMode.byOrdinal(menu.getState().mode()).next();
            PacketDistributor.sendToServer(new SetReaderModePayload(menu.containerId, next.ordinal()));
        }).bounds(leftPos + 8, topPos + 34, W - 16, 20).build());
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        var s = menu.getState();
        var mode = PayerMode.byOrdinal(s.mode());
        modeButton.setMessage(Component.translatable("ae2emc.reader.mode_button",
                Component.translatable(mode.translationKey())));
        modeButton.active = s.canChange();
        int key = mode.ordinal() * 2 + (s.canChange() ? 1 : 0);
        if (key != lastTooltipKey) {
            lastTooltipKey = key;
            var tip = Component.translatable("ae2emc.reader.mode." + mode.name().toLowerCase(java.util.Locale.ROOT)
                    + ".desc");
            if (!s.canChange()) {
                tip.append(Component.literal("\n\n")).append(Component.translatable("ae2emc.assembler.mode_owner_only")
                        .withStyle(ChatFormatting.RED));
            }
            modeButton.setTooltip(Tooltip.create(tip));
        }
        super.render(g, mouseX, mouseY, partialTick);
        renderTooltip(g, mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        int x = leftPos;
        int y = topPos;
        g.fill(x, y, x + W, y + H, 0xFF000000);
        g.fill(x + 1, y + 1, x + W - 1, y + H - 1, 0xFFFFFFFF);
        g.fill(x + 2, y + 2, x + W - 1, y + H - 1, 0xFF555555);
        g.fill(x + 2, y + 2, x + W - 2, y + H - 2, 0xFFC6C6C6);
        // preview box
        g.fill(x + 7, y + 63, x + W - 7, y + H - 7, 0xFF555555);
        g.fill(x + 8, y + 64, x + W - 7, y + H - 7, 0xFFFFFFFF);
        g.fill(x + 8, y + 64, x + W - 8, y + H - 8, 0xFF8B8B8B);
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        var s = menu.getState();
        g.drawString(font, title, 8, 7, C_TEXT, false);
        var owner = s.ownerName().isEmpty() ? Component.translatable("ae2emc.assembler.no_owner_short")
                : Component.literal(s.ownerName());
        g.drawString(font, Component.translatable("ae2emc.assembler.owner_label", owner), 8, 20, C_MUTED, false);

        var status = s.active()
                ? Component.translatable("ae2emc.reader.online").withStyle(ChatFormatting.DARK_GREEN)
                : Component.translatable("ae2emc.reader.offline").withStyle(ChatFormatting.DARK_RED);
        g.drawString(font, status, W - 8 - font.width(status), 20, 0xFFFFFF, false);

        g.drawString(font, Component.translatable("ae2emc.reader.you_see"), 12, 68, 0xE0E0E0, false);
        Component value = s.preview() >= 0
                ? PlanEmcCosts.withIcon(Component.translatable("ae2emc.plan.emc_cost",
                        PlanEmcCosts.format(s.preview())))
                : Component.translatable("ae2emc.reader.nothing");
        g.pose().pushPose();
        g.pose().translate(12, 82, 0);
        g.pose().scale(1.5f, 1.5f, 1);
        g.drawString(font, value, 0, 0, 0xFFFFFF, true);
        g.pose().popPose();
    }
}
