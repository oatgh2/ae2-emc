package com.ae2emc.client;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

import appeng.client.gui.me.items.PatternEncodingTermScreen;

import com.ae2emc.AE2Emc;
import com.ae2emc.pattern.EmcPermissions;
import com.ae2emc.pattern.EmcToggleHolder;

/** Client side of the "May use EMC" feature: the terminal toggle and the tooltip of marked patterns. */
@EventBusSubscriber(modid = AE2Emc.MODID, value = Dist.CLIENT)
public final class EmcAllowedToggleClientEvents {
    private EmcAllowedToggleClientEvents() {
    }

    @SubscribeEvent
    public static void onScreenInit(ScreenEvent.Init.Post event) {
        if (event.getScreen() instanceof PatternEncodingTermScreen<?> screen
                && screen.getMenu() instanceof EmcToggleHolder) {
            event.addListener(new EmcAllowedToggleButton(screen));
        }
    }

    @SubscribeEvent
    public static void onItemTooltip(ItemTooltipEvent event) {
        if (EmcPermissions.isEmcAllowed(event.getItemStack())) {
            event.getToolTip().add(Component.translatable("ae2emc.pattern.emc_allowed")
                    .withStyle(ChatFormatting.LIGHT_PURPLE));
        }
    }
}
