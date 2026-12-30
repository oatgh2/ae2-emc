package com.ae2emc.client.transmutation;

import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import appeng.client.gui.widgets.TabButton;

/** AE2-style horizontal mode tab, with a two-line tooltip (title + description). */
public class TransmutationTabButton extends TabButton {
    public TransmutationTabButton(ItemStack icon, OnPress onPress) {
        super(icon, Component.translatable("ae2emc.tab.transmutation"), onPress);
        setStyle(Style.HORIZONTAL);
    }

    @Override
    public List<Component> getTooltipMessage() {
        return List.of(getMessage(),
                Component.translatable("ae2emc.tab.transmutation.tooltip").withStyle(ChatFormatting.GRAY));
    }
}
