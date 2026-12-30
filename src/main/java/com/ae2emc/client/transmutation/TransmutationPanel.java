package com.ae2emc.client.transmutation;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;

import org.jetbrains.annotations.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.network.PacketDistributor;

import moze_intel.projecte.api.ItemInfo;
import moze_intel.projecte.api.capabilities.IKnowledgeProvider;
import moze_intel.projecte.api.capabilities.PECapabilities;
import moze_intel.projecte.api.proxy.IEMCProxy;

import appeng.client.Point;
import appeng.client.gui.AEBaseScreen;
import appeng.client.gui.ICompositeWidget;
import appeng.client.gui.Tooltip;
import appeng.client.gui.me.items.PatternEncodingTermScreen;
import appeng.client.gui.style.ScreenStyle;
import appeng.client.gui.widgets.AE2Button;
import appeng.client.gui.widgets.AETextField;
import appeng.client.gui.widgets.Scrollbar;

import com.ae2emc.AE2Emc;
import com.ae2emc.network.EncodeEmcPatternPayload;
import com.ae2emc.pattern.EmcPatternTarget;

/**
 * The Transmutation encoding panel: a searchable, scrollable grid of every item the player has learned in ProjectE,
 * an amount control and (via {@link TransmutationController}) an encode button that asks the server to encode an EMC
 * pattern. Occupies the same 124x66 area as AE2's own encoding mode panels.
 */
public final class TransmutationPanel implements ICompositeWidget {
    private static final ResourceLocation TEXTURE = AE2Emc.id("textures/gui/transmutation_panel.png");
    private static final int TEXTURE_SIZE = 128;

    // Position of the panel in the dialog (same place AE2 draws its mode panel backgrounds)
    static final int LEFT = 8;
    static final int BOTTOM = 165;
    static final int WIDTH = 124;
    static final int HEIGHT = 66;

    // Layout inside the panel (must match the generated texture)
    private static final int SEARCH_X = 3;
    private static final int SEARCH_Y = 2;
    private static final int SEARCH_W = 118;
    private static final int SEARCH_H = 12;
    private static final int GRID_X = 2;
    private static final int GRID_Y = 15;
    private static final int CELL = 18;
    private static final int COLS = 6;
    private static final int ROWS = 2;
    static final int SCROLL_X = 113;
    static final int SCROLL_Y = 16;
    static final int SCROLL_HEIGHT = 34;
    private static final int BUTTON_SIZE = 12;
    private static final int MINUS_X = 2;
    private static final int PLUS_X = 110;
    private static final int AMOUNT_X = 15;
    private static final int AMOUNT_W = 94;
    private static final int BOTTOM_ROW_Y = 53;

    private static final int SELECTED_COLOR = 0xFF9CD3FF;
    private static final int HOVER_COLOR = 0x80FFFFFF;
    private static final int TEXT_COLOR = 0x404040;

    private final PatternEncodingTermScreen<?> screen;
    private final Scrollbar scrollbar;
    private final AETextField searchField;
    private final AE2Button minusButton;
    private final AE2Button plusButton;

    private boolean visible;
    private int x;
    private int y;

    /** All learned items with EMC, sorted by name. */
    private List<Entry> allEntries = List.of();
    private List<Entry> filtered = List.of();
    private boolean knowledgeFull;
    private int knowledgeSize = -1;
    private boolean hasKnowledge;

    @Nullable
    private ItemStack selected;
    private int amount = 1;

    private record Entry(ItemStack stack, String name, String namespace, String modName, long emc) {
    }

    TransmutationPanel(PatternEncodingTermScreen<?> screen, ScreenStyle style, Scrollbar scrollbar) {
        this.screen = screen;
        this.scrollbar = scrollbar;

        var font = Minecraft.getInstance().font;
        this.searchField = new AETextField(style, font, 0, 0, 0, 0);
        this.searchField.setBordered(false);
        this.searchField.setMaxLength(50);
        this.searchField.setTextColor(0xFFFFFF);
        this.searchField.setSelectionColor(0xFF000080);
        this.searchField.setPlaceholder(Component.translatable("ae2emc.transmutation.search"));
        this.searchField.setTooltipMessage(List.of(Component.translatable("ae2emc.transmutation.search")));
        this.searchField.setResponder(text -> applyFilter());

        this.minusButton = new AE2Button(0, 0, BUTTON_SIZE, BUTTON_SIZE, Component.literal("-"),
                btn -> changeAmount(-1));
        this.plusButton = new AE2Button(0, 0, BUTTON_SIZE, BUTTON_SIZE, Component.literal("+"),
                btn -> changeAmount(1));
    }

    // ---------------------------------------------------------------- ICompositeWidget

    @Override
    public void setPosition(Point position) {
        this.x = position.getX();
        this.y = position.getY();
    }

    @Override
    public void setSize(int width, int height) {
    }

    @Override
    public Rect2i getBounds() {
        return new Rect2i(x, y, WIDTH, HEIGHT);
    }

    @Override
    public boolean isVisible() {
        return visible;
    }

    public void setVisible(boolean visible) {
        if (this.visible == visible) {
            return;
        }
        this.visible = visible;
        searchField.setVisible(visible);
        minusButton.visible = visible;
        plusButton.visible = visible;
        if (!visible) {
            if (searchField.isFocused()) {
                searchField.setFocused(false);
            }
            if (screen.getFocused() == searchField || screen.getFocused() == minusButton
                    || screen.getFocused() == plusButton) {
                screen.setFocused(null);
            }
        } else {
            refreshKnowledge(true);
        }
    }

    @Override
    public void populateScreen(Consumer<AbstractWidget> addWidget, Rect2i bounds, AEBaseScreen<?> screen) {
        int ox = bounds.getX() + x;
        int oy = bounds.getY() + y;

        if (searchField.isFocused()) {
            searchField.setFocused(false); // Minecraft already cleared the screen's focus
        }
        searchField.move(new Point(ox + SEARCH_X, oy + SEARCH_Y));
        searchField.resize(SEARCH_W, SEARCH_H);
        searchField.setVisible(visible);
        addWidget.accept(searchField);

        minusButton.setPosition(ox + MINUS_X, oy + BOTTOM_ROW_Y);
        minusButton.visible = visible;
        addWidget.accept(minusButton);

        plusButton.setPosition(ox + PLUS_X, oy + BOTTOM_ROW_Y);
        plusButton.visible = visible;
        addWidget.accept(plusButton);
    }

    @Override
    public void tick() {
        refreshKnowledge(false);
    }

    @Override
    public void updateBeforeRender() {
        int totalRows = (filtered.size() + COLS - 1) / COLS;
        scrollbar.setRange(0, Math.max(0, totalRows - ROWS), 1);
    }

    @Override
    public void drawBackgroundLayer(GuiGraphics guiGraphics, Rect2i bounds, Point mouse) {
        int ox = bounds.getX() + x;
        int oy = bounds.getY() + y;
        guiGraphics.blit(TEXTURE, ox, oy, 0, 0, WIDTH, HEIGHT, TEXTURE_SIZE, TEXTURE_SIZE);

        int start = scrollbar.getCurrentScroll() * COLS;
        for (int i = 0; i < COLS * ROWS && start + i < filtered.size(); i++) {
            var entry = filtered.get(start + i);
            var cell = cellBounds(i);
            int cx = bounds.getX() + cell.getX();
            int cy = bounds.getY() + cell.getY();

            if (isSelected(entry.stack())) {
                guiGraphics.fill(cx + 1, cy + 1, cx + CELL - 1, cy + CELL - 1, SELECTED_COLOR);
            }
            guiGraphics.renderItem(entry.stack(), cx + 1, cy + 1);
            if (mouse.isIn(cell)) {
                guiGraphics.fill(RenderType.guiOverlay(), cx + 1, cy + 1, cx + CELL - 1, cy + CELL - 1,
                        HOVER_COLOR);
            }
        }
    }

    @Override
    public void drawForegroundLayer(GuiGraphics guiGraphics, Rect2i bounds, Point mouse) {
        var font = Minecraft.getInstance().font;

        var amountText = Component.translatable("ae2emc.transmutation.amount", amount);
        int textW = font.width(amountText);
        guiGraphics.drawString(font, amountText, x + AMOUNT_X + (AMOUNT_W - textW) / 2, y + BOTTOM_ROW_Y + 2,
                TEXT_COLOR, false);

        if (allEntries.isEmpty()) {
            var lines = font.split(Component.translatable("ae2emc.transmutation.empty"), COLS * CELL - 6);
            int lineY = y + GRID_Y + (ROWS * CELL - lines.size() * 10) / 2 + 1;
            for (var line : lines) {
                int lineX = x + GRID_X + (COLS * CELL - font.width(line)) / 2;
                guiGraphics.drawString(font, line, lineX, lineY, TEXT_COLOR, false);
                lineY += 10;
            }
        }
    }

    @Override
    public boolean onMouseDown(Point mousePos, int button) {
        var entry = getEntryAt(mousePos);
        if (entry == null) {
            return false; // let the search field, buttons and scrollbar handle it
        }
        selected = entry.stack();
        Minecraft.getInstance().getSoundManager()
                .play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
        return true;
    }

    @Override
    public boolean onMouseWheel(Point mousePos, double delta) {
        if (mousePos.isIn(amountBounds())) {
            changeAmount(delta > 0 ? 1 : -1);
            return true;
        }
        scrollbar.onMouseWheel(mousePos, delta);
        return true; // don't scroll the terminal's item list while over the panel
    }

    @Nullable
    @Override
    public Tooltip getTooltip(int mouseX, int mouseY) {
        var mouse = new Point(mouseX, mouseY);
        var entry = getEntryAt(mouse);
        if (entry != null) {
            var lines = new ArrayList<>(Screen.getTooltipFromItem(Minecraft.getInstance(), entry.stack()));
            lines.add(emcLine(entry.emc()));
            return new Tooltip(lines);
        }
        if (mouse.isIn(amountBounds()) || mouse.isIn(buttonBounds(MINUS_X)) || mouse.isIn(buttonBounds(PLUS_X))) {
            return new Tooltip(
                    Component.translatable("ae2emc.transmutation.amount", amount),
                    Component.translatable("ae2emc.transmutation.amount.hint").withStyle(ChatFormatting.GRAY));
        }
        return null;
    }

    // ---------------------------------------------------------------- actions

    /** Sends the encode request for the selected item. The server re-validates everything. */
    void encode() {
        if (selected == null) {
            return;
        }
        PacketDistributor.sendToServer(new EncodeEmcPatternPayload(screen.getMenu().containerId,
                selected.copyWithCount(1), amount));
    }

    List<Component> getEncodeTooltip() {
        var lines = new ArrayList<Component>();
        lines.add(Component.translatable("ae2emc.transmutation.encode"));
        if (selected == null) {
            lines.add(Component.translatable("ae2emc.transmutation.select_item").withStyle(ChatFormatting.GRAY));
        } else {
            lines.add(Component.empty().append(selected.getHoverName()).append(" x" + amount)
                    .withStyle(ChatFormatting.GRAY));
            long value = IEMCProxy.INSTANCE.getValue(selected);
            if (value > 0) {
                lines.add(emcLine(value * amount));
            }
        }
        return lines;
    }

    private void changeAmount(int direction) {
        int step = Screen.hasControlDown() ? 64 : Screen.hasShiftDown() ? 10 : 1;
        long next = (long) amount + (long) direction * step;
        amount = (int) Math.max(1, Math.min(EmcPatternTarget.MAX_AMOUNT, next));
    }

    @Nullable
    AbstractWidget getFocusedSearchField() {
        return visible && searchField.isVisible() && searchField.isFocused() ? searchField : null;
    }

    // ---------------------------------------------------------------- item list

    private void refreshKnowledge(boolean force) {
        var player = Minecraft.getInstance().player;
        IKnowledgeProvider knowledge = player == null ? null
                : player.getCapability(PECapabilities.KNOWLEDGE_CAPABILITY);
        boolean present = knowledge != null;
        boolean full = present && knowledge.hasFullKnowledge();
        int size = present ? knowledge.getKnowledge().size() : 0;
        if (!force && present == hasKnowledge && full == knowledgeFull && size == knowledgeSize) {
            return;
        }
        hasKnowledge = present;
        knowledgeFull = full;
        knowledgeSize = size;

        var entries = new ArrayList<Entry>();
        if (knowledge != null) {
            if (full) {
                for (var item : BuiltInRegistries.ITEM) {
                    if (item == Items.AIR) {
                        continue;
                    }
                    long emc = IEMCProxy.INSTANCE.getValue(item);
                    if (emc > 0) {
                        entries.add(entry(new ItemStack(item), emc));
                    }
                }
            } else {
                for (ItemInfo info : List.copyOf(knowledge.getKnowledge())) {
                    var stack = info.createStack();
                    if (stack.isEmpty()) {
                        continue;
                    }
                    long emc = IEMCProxy.INSTANCE.getValue(info);
                    if (emc > 0) {
                        entries.add(entry(stack.copyWithCount(1), emc));
                    }
                }
            }
        }
        entries.sort(Comparator.comparing(Entry::name).thenComparing(e -> e.stack().getItem().toString()));
        allEntries = List.copyOf(entries);

        if (selected != null && allEntries.stream().noneMatch(e -> isSelected(e.stack()))) {
            selected = null;
        }
        applyFilter();
    }

    private static final Map<String, String> MOD_NAMES = new HashMap<>();

    private static Entry entry(ItemStack stack, long emc) {
        var namespace = BuiltInRegistries.ITEM.getKey(stack.getItem()).getNamespace();
        var modName = MOD_NAMES.computeIfAbsent(namespace, ns -> ModList.get().getModContainerById(ns)
                .map(c -> c.getModInfo().getDisplayName())
                .orElse(ns)
                .toLowerCase(Locale.ROOT));
        var name = stack.getHoverName().getString().toLowerCase(Locale.ROOT);
        return new Entry(stack, name, namespace, modName, emc);
    }

    private void applyFilter() {
        var query = searchField.getValue().trim().toLowerCase(Locale.ROOT);
        if (query.isEmpty()) {
            filtered = allEntries;
        } else {
            var tokens = query.split("\\s+");
            var result = new ArrayList<Entry>();
            for (var entry : allEntries) {
                if (matches(entry, tokens)) {
                    result.add(entry);
                }
            }
            filtered = result;
        }
        updateBeforeRender();
    }

    private static boolean matches(Entry entry, String[] tokens) {
        for (var token : tokens) {
            if (token.startsWith("@")) {
                var mod = token.substring(1);
                if (!mod.isEmpty() && !entry.namespace().contains(mod) && !entry.modName().contains(mod)) {
                    return false;
                }
            } else if (!entry.name().contains(token)) {
                return false;
            }
        }
        return true;
    }

    // ---------------------------------------------------------------- geometry helpers

    private boolean isSelected(ItemStack stack) {
        return selected != null && ItemStack.isSameItemSameComponents(selected, stack);
    }

    /** Bounds of the n-th visible grid cell, relative to the dialog. */
    private Rect2i cellBounds(int index) {
        int col = index % COLS;
        int row = index / COLS;
        return new Rect2i(x + GRID_X + col * CELL, y + GRID_Y + row * CELL, CELL, CELL);
    }

    private Rect2i amountBounds() {
        return new Rect2i(x + AMOUNT_X, y + BOTTOM_ROW_Y, AMOUNT_W, BUTTON_SIZE);
    }

    private Rect2i buttonBounds(int bx) {
        return new Rect2i(x + bx, y + BOTTOM_ROW_Y, BUTTON_SIZE, BUTTON_SIZE);
    }

    @Nullable
    private Entry getEntryAt(Point mouse) {
        int start = scrollbar.getCurrentScroll() * COLS;
        for (int i = 0; i < COLS * ROWS && start + i < filtered.size(); i++) {
            if (mouse.isIn(cellBounds(i))) {
                return filtered.get(start + i);
            }
        }
        return null;
    }

    private static Component emcLine(long emc) {
        return Component.translatable("ae2emc.transmutation.emc_value", String.format(Locale.ROOT, "%,d", emc))
                .withStyle(ChatFormatting.YELLOW);
    }
}
