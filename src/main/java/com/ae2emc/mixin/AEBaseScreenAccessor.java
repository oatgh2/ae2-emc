package com.ae2emc.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import appeng.client.gui.AEBaseScreen;
import appeng.client.gui.WidgetContainer;

/** Client: access to the protected widget container of AE2 screens. */
@Mixin(value = AEBaseScreen.class, remap = false)
public interface AEBaseScreenAccessor {
    @Accessor("widgets")
    WidgetContainer ae2emc$getWidgets();
}
