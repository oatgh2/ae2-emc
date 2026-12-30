package com.ae2emc.pattern;

import org.jetbrains.annotations.Nullable;

import net.minecraft.util.Unit;
import net.minecraft.world.item.ItemStack;

import appeng.api.crafting.IPatternDetails;

import com.ae2emc.ModRegistries;

/**
 * Rules for when AE2 may plan an ingredient through an {@link EmcPatternDetails EMC pattern}: the pattern that needs
 * the ingredient was encoded with "May use EMC" ({@link ModRegistries#EMC_ALLOWED}), or the EMC-patterned item itself
 * was requested directly. AE2 always uses items already in storage first; EMC only covers what is missing.
 */
public final class EmcPermissions {
    private EmcPermissions() {
    }

    public static boolean isEmcAllowed(@Nullable IPatternDetails details) {
        return details != null && details.getDefinition().get(ModRegistries.EMC_ALLOWED.get()) != null;
    }

    public static boolean isEmcAllowed(ItemStack patternStack) {
        return patternStack.has(ModRegistries.EMC_ALLOWED.get());
    }

    /** Returns a copy of an encoded AE2 pattern marked (or unmarked) as "may use EMC". */
    public static ItemStack withEmcAllowed(ItemStack patternStack, boolean allowed) {
        var copy = patternStack.copy();
        if (allowed) {
            copy.set(ModRegistries.EMC_ALLOWED.get(), Unit.INSTANCE);
        } else {
            copy.remove(ModRegistries.EMC_ALLOWED.get());
        }
        return copy;
    }

}
