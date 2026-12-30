package com.ae2emc.client.transmutation;

import java.util.List;
import java.util.function.Supplier;

import net.minecraft.network.chat.Component;

import appeng.client.gui.Icon;
import appeng.client.gui.widgets.IconButton;

/** Same look as AE2's "Encode Pattern" button (which it replaces while the Transmutation tab is active). */
public class TransmutationEncodeButton extends IconButton {
    private final Supplier<List<Component>> tooltip;

    public TransmutationEncodeButton(OnPress onPress, Supplier<List<Component>> tooltip) {
        super(onPress);
        this.tooltip = tooltip;
        setMessage(Component.translatable("ae2emc.transmutation.encode"));
    }

    @Override
    protected Icon getIcon() {
        return Icon.WHITE_ARROW_DOWN;
    }

    @Override
    public List<Component> getTooltipMessage() {
        return tooltip.get();
    }
}
