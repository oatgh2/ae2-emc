package com.ae2emc.mixin;

import java.util.Map;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import net.minecraft.client.gui.components.AbstractWidget;

import appeng.client.gui.WidgetContainer;

/** Client: lets us find AE2's own widgets (e.g. the "encodePattern" button) by their style id. */
@Mixin(value = WidgetContainer.class, remap = false)
public interface WidgetContainerAccessor {
    @Accessor("widgets")
    Map<String, AbstractWidget> ae2emc$getWidgets();
}
