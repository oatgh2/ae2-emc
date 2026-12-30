package com.ae2emc.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

import appeng.menu.me.items.PatternEncodingTermMenu;
import appeng.menu.slot.RestrictedInputSlot;

/** Access to the pattern slots of the Pattern Encoding Terminal menu (server-side EMC pattern encoding). */
@Mixin(value = PatternEncodingTermMenu.class, remap = false)
public interface PatternEncodingTermMenuAccessor {
    @Accessor("blankPatternSlot")
    RestrictedInputSlot ae2emc$getBlankPatternSlot();

    @Accessor("encodedPatternSlot")
    RestrictedInputSlot ae2emc$getEncodedPatternSlot();

    @Invoker("refillBlank")
    void ae2emc$refillBlank();
}
