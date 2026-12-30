package com.ae2emc.mixin;

import java.util.Map;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import appeng.client.gui.style.ScreenStyle;
import appeng.client.gui.style.WidgetStyle;

/**
 * Client: lets us register positions for our own widgets in AE2's (cached) screen style, since
 * {@link appeng.client.gui.WidgetContainer} requires every widget id to have a style entry.
 */
@Mixin(value = ScreenStyle.class, remap = false)
public interface ScreenStyleAccessor {
    @Accessor("widgets")
    Map<String, WidgetStyle> ae2emc$getWidgets();
}
