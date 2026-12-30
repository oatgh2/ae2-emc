package com.ae2emc.pattern;

import org.jetbrains.annotations.Nullable;

import net.minecraft.util.Unit;
import net.minecraft.world.item.ItemStack;

import appeng.api.crafting.IPatternDetails;

import com.ae2emc.ModRegistries;

/**
 * Rules for when AE2 may plan an ingredient through an {@link EmcPatternDetails EMC pattern}:
 * <ol>
 * <li>the crafting calculation was started with "use EMC" (the player accepted it in the crafting plan screen), and</li>
 * <li>the pattern that needs the ingredient was encoded with "May use EMC" ({@link ModRegistries#EMC_ALLOWED}) — or the
 * EMC-patterned item itself was requested directly.</li>
 * </ol>
 */
public final class EmcPermissions {
    /** Set on the thread that constructs a CraftingCalculation (see CraftConfirmMenuMixin / CraftingCalculationMixin). */
    private static final ThreadLocal<Boolean> PLANNING_WITH_EMC = new ThreadLocal<>();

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

    public static void beginPlanning(boolean useEmc) {
        PLANNING_WITH_EMC.set(useEmc);
    }

    public static void endPlanning() {
        PLANNING_WITH_EMC.remove();
    }

    /** Whether a calculation constructed now on this thread may use EMC patterns. */
    public static boolean planningWithEmc() {
        return Boolean.TRUE.equals(PLANNING_WITH_EMC.get());
    }
}
