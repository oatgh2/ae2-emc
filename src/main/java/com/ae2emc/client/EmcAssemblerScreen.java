package com.ae2emc.client;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.neoforge.network.PacketDistributor;

import appeng.api.client.AEKeyRendering;

import com.ae2emc.block.PayerMode;
import com.ae2emc.ledger.LedgerView;
import com.ae2emc.menu.EmcAssemblerMenu;
import com.ae2emc.network.ClearLedgerPayload;
import com.ae2emc.network.SetPayerModePayload;

/** EMC Assembler: history of what it generated, who paid and how much EMC each item cost. */
public class EmcAssemblerScreen extends AbstractContainerScreen<EmcAssemblerMenu> {
    private static final int W = 232;
    private static final int H = 196;
    private static final int LIST_X = 8;
    private static final int LIST_Y = 32;
    private static final int LIST_W = 206;
    private static final int ROW_H = 22;
    private static final int ROWS = 6;
    private static final int SCROLL_X = LIST_X + LIST_W + 2;
    private static final int SCROLL_W = 8;

    private static final int C_PANEL = 0xFFC6C6C6;
    private static final int C_LIGHT = 0xFFFFFFFF;
    private static final int C_DARK = 0xFF555555;
    private static final int C_TEXT = 0x404040;
    private static final int C_MUTED = 0x707070;

    private int scroll;
    private Button clearButton;
    private Button modeButton;
    private int lastTooltipKey = -1;
    private long confirmUntil;

    public EmcAssemblerScreen(EmcAssemblerMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        this.imageWidth = W;
        this.imageHeight = H;
    }

    @Override
    protected void init() {
        super.init();
        clearButton = addRenderableWidget(Button.builder(Component.translatable("ae2emc.assembler.clear"), b -> {
            long now = Util.getMillis();
            if (now < confirmUntil) {
                PacketDistributor.sendToServer(new ClearLedgerPayload(menu.containerId));
                confirmUntil = 0;
                scroll = 0;
            } else {
                confirmUntil = now + 3000; // second click within 3s confirms
            }
        }).bounds(leftPos + W - 8 - 96, topPos + H - 8 - 18, 96, 18).build());
        modeButton = addRenderableWidget(Button.builder(Component.empty(), b -> {
            var next = PayerMode.byOrdinal(view().payerMode()).next();
            if (isDisassembler() && next == PayerMode.BOTH) {
                next = next.next();
            }
            PacketDistributor.sendToServer(new SetPayerModePayload(menu.containerId, next.ordinal()));
        }).bounds(leftPos + 8, topPos + H - 8 - 18, 112, 18).build());
    }

    /** Same screen for the EMC Disassembler, with its own texts and only two modes. */
    private boolean isDisassembler() {
        return menu.getType() == com.ae2emc.ModRegistries.EMC_DISASSEMBLER_MENU.get();
    }

    private String k(String suffix) {
        return (isDisassembler() ? "ae2emc.disassembler." : "ae2emc.assembler.") + suffix;
    }

    private String modeKey(PayerMode mode) {
        return k("mode." + mode.name().toLowerCase(java.util.Locale.ROOT));
    }

    private LedgerView view() {
        return menu.getView();
    }

    private int maxScroll() {
        return Math.max(0, view().rows().size() - ROWS);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        var v = view();
        clearButton.visible = v.canClear() && !v.rows().isEmpty();
        clearButton.setMessage(Component.translatable(Util.getMillis() < confirmUntil
                ? "ae2emc.assembler.clear_confirm"
                : "ae2emc.assembler.clear"));
        var mode = PayerMode.byOrdinal(v.payerMode());
        modeButton.setMessage(Component.translatable(k("mode_button"), Component.translatable(modeKey(mode))));
        modeButton.active = v.canChangeMode();
        int tooltipKey = mode.ordinal() * 2 + (v.canChangeMode() ? 1 : 0);
        if (tooltipKey != lastTooltipKey) {
            lastTooltipKey = tooltipKey;
            modeButton.setTooltip(net.minecraft.client.gui.components.Tooltip.create(
                Component.translatable(modeKey(mode) + ".desc")
                        .append(v.canChangeMode() ? Component.empty()
                                : Component.literal("\n\n").append(Component
                                        .translatable("ae2emc.assembler.mode_owner_only")
                                        .withStyle(ChatFormatting.RED)))));
        }
        scroll = Mth.clamp(scroll, 0, maxScroll());
        super.render(g, mouseX, mouseY, partialTick);
        renderRowTooltip(g, mouseX, mouseY);
    }

    // ---------------------------------------------------------------- background

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        int x = leftPos;
        int y = topPos;
        // vanilla-style raised panel
        g.fill(x, y, x + W, y + H, 0xFF000000);
        g.fill(x + 1, y + 1, x + W - 1, y + H - 1, C_LIGHT);
        g.fill(x + 2, y + 2, x + W - 1, y + H - 1, C_DARK);
        g.fill(x + 2, y + 2, x + W - 2, y + H - 2, C_PANEL);
        // sunken list area
        int lx = x + LIST_X - 1;
        int ly = y + LIST_Y - 1;
        int lw = LIST_W + 2 + 2 + SCROLL_W;
        int lh = ROWS * ROW_H + 2;
        g.fill(lx, ly, lx + lw, ly + lh, C_DARK);
        g.fill(lx + 1, ly + 1, lx + lw, ly + lh, C_LIGHT);
        g.fill(lx + 1, ly + 1, lx + lw - 1, ly + lh - 1, 0xFF8B8B8B);
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        var v = view();
        g.drawString(font, title, 8, 7, C_TEXT, false);

        // header: owner and total
        var owner = v.ownerName().isEmpty() ? Component.translatable("ae2emc.assembler.no_owner_short")
                : Component.literal(v.ownerName());
        g.drawString(font, Component.translatable("ae2emc.assembler.owner_label", owner), 8, 19, C_MUTED, false);
        var total = PlanEmcCosts.withIcon(Component.translatable("ae2emc.plan.emc_cost",
                PlanEmcCosts.format(v.totalEmc())));
        g.drawString(font, total, W - 8 - font.width(total), 19, C_TEXT, false);

        var rows = v.rows();
        if (rows.isEmpty()) {
            var empty = Component.translatable(k("empty"));
            g.drawString(font, empty, LIST_X + (LIST_W - font.width(empty)) / 2, LIST_Y + ROWS * ROW_H / 2 - 4,
                    0xE0E0E0, false);
        }
        int relX = mouseX - leftPos;
        int relY = mouseY - topPos;
        for (int i = 0; i < ROWS && scroll + i < rows.size(); i++) {
            renderRow(g, rows.get(scroll + i), LIST_X, LIST_Y + i * ROW_H, i, isOverRow(relX, relY, i));
        }
        renderScrollbar(g, rows.size());

    }

    private void renderRow(GuiGraphics g, LedgerView.Row row, int x, int y, int index, boolean hovered) {
        int bg = hovered ? 0xFFB8A8D8 : (index % 2 == 0 ? 0xFFA0A0A0 : 0xFF979797);
        g.fill(x, y, x + LIST_W, y + ROW_H, bg);

        AEKeyRendering.drawInGui(Minecraft.getInstance(), g, x + 3, y + 3, row.request());

        var cost = PlanEmcCosts.withIcon(Component.literal(PlanEmcCosts.format(row.emc())));
        int costW = font.width(cost);
        int textMax = LIST_W - 24 - costW - 8;

        var name = AEKeyRendering.getDisplayName(row.request());
        g.drawString(font, ellipsize(name.getString(), textMax), x + 23, y + 3, C_TEXT, false);
        var sub = row.payerName() + " · " + ago(row.lastTime()).getString();
        g.pose().pushPose();
        g.pose().translate(x + 23, y + 13, 0);
        g.pose().scale(0.75f, 0.75f, 1);
        g.drawString(font, ellipsize(sub, (int) (textMax / 0.75f)), 0, 0, 0x303030, false);
        g.pose().popPose();

        g.drawString(font, cost, x + LIST_W - 4 - costW, y + 7, C_TEXT, false);
    }

    private void renderScrollbar(GuiGraphics g, int size) {
        int trackH = ROWS * ROW_H;
        g.fill(SCROLL_X, LIST_Y, SCROLL_X + SCROLL_W, LIST_Y + trackH, 0xFF6F6F6F);
        int max = maxScroll();
        int thumbH = size <= ROWS ? trackH : Math.max(12, trackH * ROWS / size);
        int thumbY = max == 0 ? 0 : (trackH - thumbH) * scroll / max;
        g.fill(SCROLL_X, LIST_Y + thumbY, SCROLL_X + SCROLL_W, LIST_Y + thumbY + thumbH, C_DARK);
        g.fill(SCROLL_X, LIST_Y + thumbY, SCROLL_X + SCROLL_W - 1, LIST_Y + thumbY + thumbH - 1, C_LIGHT);
        g.fill(SCROLL_X + 1, LIST_Y + thumbY + 1, SCROLL_X + SCROLL_W - 1, LIST_Y + thumbY + thumbH - 1,
                size <= ROWS ? 0xFFA0A0A0 : C_PANEL);
    }

    private void renderRowTooltip(GuiGraphics g, int mouseX, int mouseY) {
        int relX = mouseX - leftPos;
        int relY = mouseY - topPos;
        var rows = view().rows();
        for (int i = 0; i < ROWS && scroll + i < rows.size(); i++) {
            if (!isOverRow(relX, relY, i)) {
                continue;
            }
            var row = rows.get(scroll + i);
            var lines = new ArrayList<Component>();
            lines.add(AEKeyRendering.getDisplayName(row.request()).copy().withStyle(ChatFormatting.WHITE));
            lines.add(Component.translatable(k("paid_by"), row.payerName())
                    .withStyle(ChatFormatting.GRAY));
            lines.add(ago(row.lastTime()).copy().withStyle(ChatFormatting.DARK_GRAY));
            lines.add(Component.translatable(k("items_header")).withStyle(ChatFormatting.GRAY));
            for (var item : row.items()) {
                lines.add(Component.literal("  " + PlanEmcCosts.format(item.amount()) + "× ")
                        .append(AEKeyRendering.getDisplayName(item.item()))
                        .withStyle(ChatFormatting.GRAY)
                        .append(Component.literal("  "))
                        .append(PlanEmcCosts.withIcon(Component.literal(PlanEmcCosts.format(item.emc())))));
            }
            lines.add(PlanEmcCosts.withIcon(Component.translatable("ae2emc.assembler.row_total",
                    PlanEmcCosts.format(row.emc()))));
            List<FormattedCharSequence> seq = new ArrayList<>();
            for (var l : lines) {
                seq.add(l.getVisualOrderText());
            }
            g.renderTooltip(font, seq, mouseX, mouseY);
            return;
        }
    }

    private boolean isOverRow(int relX, int relY, int i) {
        int y = LIST_Y + i * ROW_H;
        return relX >= LIST_X && relX < LIST_X + LIST_W && relY >= y && relY < y + ROW_H;
    }

    // ---------------------------------------------------------------- input

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (scrollY != 0) {
            scroll = Mth.clamp(scroll - (int) Math.signum(scrollY), 0, maxScroll());
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (dragToScroll(mouseX, mouseY, true)) {
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (dragToScroll(mouseX, mouseY, false)) {
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    private boolean dragToScroll(double mouseX, double mouseY, boolean mustBeOnTrack) {
        double relX = mouseX - leftPos;
        double relY = mouseY - topPos - LIST_Y;
        int trackH = ROWS * ROW_H;
        boolean onTrack = relX >= SCROLL_X && relX < SCROLL_X + SCROLL_W && relY >= 0 && relY < trackH;
        if ((mustBeOnTrack && !onTrack) || maxScroll() == 0 || (!mustBeOnTrack && !draggingScroll)) {
            if (mustBeOnTrack) {
                draggingScroll = false;
            }
            return false;
        }
        draggingScroll = true;
        scroll = Mth.clamp((int) Math.round(relY / trackH * maxScroll()), 0, maxScroll());
        return true;
    }

    private boolean draggingScroll;

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        draggingScroll = false;
        return super.mouseReleased(mouseX, mouseY, button);
    }

    // ---------------------------------------------------------------- helpers

    private String ellipsize(String text, int maxWidth) {
        if (font.width(text) <= maxWidth) {
            return text;
        }
        return font.plainSubstrByWidth(text, Math.max(0, maxWidth - font.width("…"))) + "…";
    }

    private static Component ago(long time) {
        long s = Math.max(0, (System.currentTimeMillis() - time) / 1000);
        if (s < 60) {
            return Component.translatable("ae2emc.assembler.ago.now");
        }
        if (s < 3600) {
            return Component.translatable("ae2emc.assembler.ago.minutes", s / 60);
        }
        if (s < 86400) {
            return Component.translatable("ae2emc.assembler.ago.hours", s / 3600);
        }
        return Component.translatable("ae2emc.assembler.ago.days", s / 86400);
    }
}
