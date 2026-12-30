package com.ae2emc.client.transmutation;

import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.Screen;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ScreenEvent;

import com.ae2emc.AE2Emc;

/**
 * Routes keyboard input straight to the Transmutation search field while it is focused, before the screen (AE2
 * closes the terminal on the inventory key and swallows spaces) or other mods (JEI hotkeys) can act on it.
 */
@EventBusSubscriber(modid = AE2Emc.MODID, value = Dist.CLIENT)
public final class TransmutationClientEvents {
    private TransmutationClientEvents() {
    }

    @Nullable
    private static AbstractWidget focusedSearchField(Screen screen) {
        if (screen instanceof TransmutationScreenHost host) {
            var transmutation = host.ae2emc$getTransmutation();
            if (transmutation != null) {
                return transmutation.getFocusedSearchField();
            }
        }
        return null;
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onKeyPressed(ScreenEvent.KeyPressed.Pre event) {
        var field = focusedSearchField(event.getScreen());
        if (field == null) {
            return;
        }
        int key = event.getKeyCode();
        if (key == GLFW.GLFW_KEY_ESCAPE || key == GLFW.GLFW_KEY_TAB) {
            return; // same as AE2's own search field: Escape closes the screen, Tab moves focus
        }
        if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) {
            field.setFocused(false);
            event.getScreen().setFocused(null);
        } else {
            field.keyPressed(key, event.getScanCode(), event.getModifiers());
        }
        event.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onCharTyped(ScreenEvent.CharacterTyped.Pre event) {
        var field = focusedSearchField(event.getScreen());
        if (field == null) {
            return;
        }
        field.charTyped(event.getCodePoint(), event.getModifiers());
        event.setCanceled(true);
    }
}
