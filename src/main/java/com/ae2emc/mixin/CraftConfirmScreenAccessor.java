package com.ae2emc.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import net.minecraft.client.gui.components.Button;

import appeng.client.gui.me.crafting.CraftConfirmScreen;

@Mixin(value = CraftConfirmScreen.class, remap = false)
public interface CraftConfirmScreenAccessor {
    @Accessor("start")
    Button ae2emc$getStartButton();
}
