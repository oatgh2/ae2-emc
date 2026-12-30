package com.ae2emc.client.transmutation;

import java.util.Collection;
import java.util.Map;

import org.jetbrains.annotations.Nullable;

import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import appeng.client.gui.WidgetContainer;
import appeng.client.gui.me.items.PatternEncodingTermScreen;
import appeng.client.gui.style.ScreenStyle;
import appeng.client.gui.style.WidgetStyle;
import appeng.client.gui.widgets.IconButton;
import appeng.client.gui.widgets.Scrollbar;
import appeng.client.gui.widgets.TabButton;
import appeng.parts.encoding.EncodingMode;

import com.ae2emc.ModRegistries;
import com.ae2emc.mixin.ScreenStyleAccessor;
import com.ae2emc.mixin.WidgetContainerAccessor;

/**
 * Client-side state of the "Transmutation" tab of one Pattern Encoding Terminal screen.
 * <p>
 * AE2's {@link EncodingMode} is a fixed enum and is synced with the server, so our tab is a purely client-side
 * overlay: while it is active, AE2's current mode panel is hidden (see the screen mixin) and our
 * {@link TransmutationPanel} plus our own encode button are shown instead. The state resets when the screen is
 * reopened.
 */
public final class TransmutationController {
    // Widget ids (positions are registered into AE2's screen style, see registerStyles)
    static final String ID_TAB = "ae2emcTransmutationTab";
    static final String ID_PANEL = "ae2emcTransmutationPanel";
    static final String ID_SCROLLBAR = "ae2emcTransmutationScrollbar";
    static final String ID_ENCODE = "ae2emcTransmutationEncode";
    private static final String AE2_ENCODE = "encodePattern";
    private static final String AE2_LAST_TAB = "modeTabButton3";

    private final PatternEncodingTermScreen<?> screen;
    private final WidgetContainer widgets;
    private final TransmutationTabButton tabButton;
    private final TransmutationPanel panel;
    private final Scrollbar scrollbar;
    private final TransmutationEncodeButton encodeButton;

    private boolean active;
    private EncodingMode lastMode;

    public TransmutationController(PatternEncodingTermScreen<?> screen, WidgetContainer widgets, ScreenStyle style) {
        this.screen = screen;
        this.widgets = widgets;
        registerStyles(style);

        this.tabButton = new TransmutationTabButton(tabIcon(), btn -> setActive(true));
        widgets.add(ID_TAB, tabButton);

        this.scrollbar = new Scrollbar(Scrollbar.SMALL);
        this.scrollbar.setCaptureMouseWheel(false);
        this.panel = new TransmutationPanel(screen, style, scrollbar);
        widgets.add(ID_PANEL, panel);
        widgets.add(ID_SCROLLBAR, scrollbar);

        this.encodeButton = new TransmutationEncodeButton(btn -> panel.encode(), panel::getEncodeTooltip);
        widgets.add(ID_ENCODE, encodeButton);

        this.lastMode = screen.getMenu().getMode();
        applyVisibility();
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        if (this.active != active) {
            this.active = active;
            applyVisibility();
        }
    }

    public TransmutationPanel getPanel() {
        return panel;
    }

    /** Called at the start of the screen's updateBeforeRender. */
    public void beforeUpdate() {
        // A mode change coming from elsewhere (server sync, JEI recipe transfer, ...) returns to AE2's panels
        var mode = screen.getMenu().getMode();
        if (mode != lastMode) {
            lastMode = mode;
            setActive(false);
        }
    }

    /** Called at the end of the screen's updateBeforeRender, after AE2 updated its own tabs and panels. */
    public void afterUpdate() {
        applyVisibility();
        if (active) {
            panel.updateBeforeRender();
        }
    }

    /** Clicking one of AE2's own mode tabs leaves the Transmutation tab (even if that mode was already selected). */
    public void onScreenMouseClicked(double mouseX, double mouseY, int button, Collection<TabButton> modeTabs) {
        // AE2 screens treat right-clicks on buttons like left-clicks
        if (!active || button > 1) {
            return;
        }
        for (var tab : modeTabs) {
            if (tab.visible && tab.active && tab.isMouseOver(mouseX, mouseY)) {
                setActive(false);
                return;
            }
        }
    }

    private void applyVisibility() {
        tabButton.setSelected(active);
        panel.setVisible(active);
        scrollbar.setVisible(active);
        encodeButton.setVisibility(active);

        AbstractWidget ae2Encode = ((WidgetContainerAccessor) widgets).ae2emc$getWidgets().get(AE2_ENCODE);
        if (ae2Encode instanceof IconButton iconButton) {
            iconButton.setVisibility(!active);
        } else if (ae2Encode != null) {
            ae2Encode.visible = !active;
            ae2Encode.active = !active;
        }
    }

    private static ItemStack tabIcon() {
        var table = BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("projecte", "transmutation_table"));
        if (table != Items.AIR) {
            return new ItemStack(table);
        }
        return new ItemStack(ModRegistries.EMC_PATTERN.get());
    }

    /**
     * {@link WidgetContainer} requires a style entry for every widget id. We add ours to AE2's (cached) style for
     * this screen, derived from AE2's own entries when present so resource packs that move AE2's widgets still line
     * up. Idempotent.
     */
    private static void registerStyles(ScreenStyle style) {
        Map<String, WidgetStyle> map = ((ScreenStyleAccessor) style).ae2emc$getWidgets();

        if (!map.containsKey(ID_TAB)) {
            var lastTab = map.get(AE2_LAST_TAB);
            WidgetStyle tab;
            if (lastTab != null && lastTab.getLeft() != null && lastTab.getBottom() != null) {
                tab = widget(lastTab.getLeft(), lastTab.getBottom() - 21, 22, 22);
            } else {
                tab = widget(173, 90, 22, 22);
            }
            map.put(ID_TAB, tab);
        }

        // The panel covers the same area as AE2's mode panels (AE2 draws their backgrounds at left 8 / bottom 165)
        map.putIfAbsent(ID_PANEL, widget(TransmutationPanel.LEFT, TransmutationPanel.BOTTOM,
                TransmutationPanel.WIDTH, TransmutationPanel.HEIGHT));
        map.putIfAbsent(ID_SCROLLBAR, widget(
                TransmutationPanel.LEFT + TransmutationPanel.SCROLL_X,
                TransmutationPanel.BOTTOM - TransmutationPanel.SCROLL_Y,
                0, TransmutationPanel.SCROLL_HEIGHT));

        if (!map.containsKey(ID_ENCODE)) {
            var ae2Encode = map.get(AE2_ENCODE);
            map.put(ID_ENCODE, ae2Encode != null ? ae2Encode : widget(147, 145, 0, 0));
        }
    }

    private static WidgetStyle widget(int left, int bottom, int width, int height) {
        var ws = new WidgetStyle();
        ws.setLeft(left);
        ws.setBottom(bottom);
        ws.setWidth(width);
        ws.setHeight(height);
        return ws;
    }

    @Nullable
    public AbstractWidget getFocusedSearchField() {
        return panel.getFocusedSearchField();
    }
}
