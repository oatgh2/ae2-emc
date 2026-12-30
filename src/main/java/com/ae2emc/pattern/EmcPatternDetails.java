package com.ae2emc.pattern;

import java.util.ArrayList;
import java.util.List;

import org.jetbrains.annotations.Nullable;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.Level;

import appeng.api.crafting.IPatternDetails;
import appeng.api.crafting.PatternDetailsHelper;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.AEKey;
import appeng.api.stacks.GenericStack;

import com.ae2emc.ModRegistries;
import com.ae2emc.emc.EmcHelper;
import com.ae2emc.emc.EmcKey;

/**
 * An EMC pattern: wraps an AE2 crafting pattern. Its only input is EMC equal to the summed EMC of the wrapped
 * recipe's ingredients (option A); its outputs are the wrapped recipe's outputs. Only the EMC Interface (an AE2
 * crafting machine) accepts it.
 */
public final class EmcPatternDetails implements IPatternDetails {
    private final AEItemKey definition;
    private final List<ItemStack> ingredients;
    private final long emcCost;
    private final List<GenericStack> outputs;
    private final IInput[] inputs;

    private EmcPatternDetails(AEItemKey definition, List<ItemStack> ingredients, long emcCost,
            List<GenericStack> outputs) {
        this.definition = definition;
        this.ingredients = List.copyOf(ingredients);
        this.emcCost = emcCost;
        this.outputs = List.copyOf(outputs);
        this.inputs = new IInput[] { new EmcInput(emcCost) };
    }

    /** Wraps an encoded AE2 crafting pattern into an EMC pattern item. */
    public static ItemStack wrap(ItemStack ae2CraftingPattern) {
        var stack = new ItemStack(ModRegistries.EMC_PATTERN.get());
        stack.set(ModRegistries.EMC_PATTERN_SOURCE.get(),
                ItemContainerContents.fromItems(List.of(ae2CraftingPattern.copyWithCount(1))));
        return stack;
    }

    /** The AE2 crafting pattern wrapped by an EMC pattern, or EMPTY. */
    public static ItemStack getSource(@Nullable ItemContainerContents contents) {
        return contents == null ? ItemStack.EMPTY : contents.copyOne();
    }

    /** Decoder used by the EMC pattern item. Throws on invalid patterns (AE2 handles it). */
    public static EmcPatternDetails decode(AEItemKey what, Level level) {
        var source = getSource(what.get(ModRegistries.EMC_PATTERN_SOURCE.get()));
        if (source.isEmpty()) {
            throw new IllegalArgumentException("EMC pattern without source pattern");
        }
        var inner = PatternDetailsHelper.decodePattern(source, level);
        if (inner == null) {
            throw new IllegalArgumentException("Invalid source pattern");
        }

        var ingredients = new ArrayList<ItemStack>();
        long cost = 0;
        for (var input : inner.getInputs()) {
            var possible = input.getPossibleInputs();
            if (possible.length == 0 || !(possible[0].what() instanceof AEItemKey itemKey)) {
                throw new IllegalArgumentException("EMC patterns only support item ingredients");
            }
            long count = possible[0].amount() * input.getMultiplier();
            var stack = itemKey.toStack((int) count);
            long value = EmcHelper.valueOf(stack);
            if (value <= 0) {
                throw new IllegalArgumentException("Ingredient has no EMC value: " + itemKey);
            }
            ingredients.add(stack);
            cost = Math.addExact(cost, value);
        }
        return new EmcPatternDetails(what, ingredients, cost, inner.getOutputs());
    }

    /** Concrete ingredients of the wrapped recipe (one stack per pattern input). */
    public List<ItemStack> getIngredients() {
        return ingredients;
    }

    public long getEmcCost() {
        return emcCost;
    }

    @Override
    public AEItemKey getDefinition() {
        return definition;
    }

    @Override
    public IInput[] getInputs() {
        return inputs;
    }

    @Override
    public List<GenericStack> getOutputs() {
        return outputs;
    }

    @Override
    public boolean supportsPushInputsToExternalInventory() {
        // Only the EMC Interface (via ICraftingMachine) can process these.
        return false;
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof EmcPatternDetails other && other.definition.equals(definition);
    }

    @Override
    public int hashCode() {
        return definition.hashCode();
    }

    private record EmcInput(long cost) implements IInput {
        @Override
        public GenericStack[] getPossibleInputs() {
            return new GenericStack[] { new GenericStack(EmcKey.INSTANCE, cost) };
        }

        @Override
        public long getMultiplier() {
            return 1;
        }

        @Override
        public boolean isValid(AEKey input, Level level) {
            return input == EmcKey.INSTANCE;
        }

        @Override
        public @Nullable AEKey getRemainingKey(AEKey template) {
            return null;
        }
    }
}
