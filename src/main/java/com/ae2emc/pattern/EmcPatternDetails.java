package com.ae2emc.pattern;

import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import appeng.api.crafting.IPatternDetails;
import appeng.api.crafting.PatternDetailsTooltip;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.GenericStack;

import com.ae2emc.ModRegistries;
import com.ae2emc.emc.EmcHelper;

/**
 * An EMC (transmutation) pattern: "pay N EMC → get item". It has <b>no AE2 inputs</b>, so AE2 plans it as free; the
 * EMC is charged at execution time by the EMC Assembler, from the player who requested the craft (or the assembler's
 * owner for automated requests). Encoded in the "Transmutation" tab of the Pattern Encoding Terminal, which only
 * offers items the encoding player has learned in ProjectE.
 * <p>
 * {@link #supportsPushInputsToExternalInventory()} is false, so pattern providers only hand it to an AE2 crafting
 * machine: the EMC Assembler.
 */
public final class EmcPatternDetails implements IPatternDetails {
    private static final IInput[] NO_INPUTS = new IInput[0];

    private final AEItemKey definition;
    private final EmcPatternTarget target;
    private final List<GenericStack> outputs;

    private EmcPatternDetails(AEItemKey definition, EmcPatternTarget target) {
        this.definition = definition;
        this.target = target;
        this.outputs = List.of(new GenericStack(target.item(), target.amount()));
    }

    /** Creates an encoded EMC pattern item. Does NOT check knowledge: callers (server) must. */
    public static ItemStack create(AEItemKey item, int amount) {
        var stack = new ItemStack(ModRegistries.EMC_PATTERN.get());
        stack.set(ModRegistries.EMC_PATTERN_TARGET.get(), new EmcPatternTarget(item, amount));
        return stack;
    }

    /**
     * Decoder used by the EMC pattern item. Throws on invalid patterns (AE2 shows them as invalid).
     * <p>
     * Must NOT depend on EMC values: pattern providers decode their patterns when the world loads, before ProjectE has
     * computed its EMC map (that happens on datapack sync). The cost is read when it is needed instead.
     */
    public static EmcPatternDetails decode(AEItemKey what, Level level) {
        var target = what.get(ModRegistries.EMC_PATTERN_TARGET.get());
        if (target == null) {
            throw new IllegalArgumentException("EMC pattern without target");
        }
        return new EmcPatternDetails(what, target);
    }

    public EmcPatternTarget getTarget() {
        return target;
    }

    /** EMC charged per execution of this pattern (current EMC value of the item × amount); 0 if it has none. */
    public long getEmcCost() {
        long value = EmcHelper.valueOf(target.item().toStack());
        if (value <= 0) {
            return 0;
        }
        long hi = Math.multiplyHigh(value, target.amount());
        long lo = value * target.amount();
        return (hi == 0 && lo >= 0) ? lo : Long.MAX_VALUE;
    }

    @Override
    public AEItemKey getDefinition() {
        return definition;
    }

    @Override
    public IInput[] getInputs() {
        return NO_INPUTS;
    }

    @Override
    public List<GenericStack> getOutputs() {
        return outputs;
    }

    @Override
    public boolean supportsPushInputsToExternalInventory() {
        return false;
    }

    @Override
    public PatternDetailsTooltip getTooltip(Level level, TooltipFlag flags) {
        var tooltip = new PatternDetailsTooltip(PatternDetailsTooltip.OUTPUT_TEXT_PRODUCES);
        tooltip.addInputsAndOutputs(this);
        tooltip.addProperty(Component.translatable("ae2emc.pattern.cost",
                String.format("%,d", getEmcCost())).withStyle(ChatFormatting.LIGHT_PURPLE));
        return tooltip;
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof EmcPatternDetails other && other.definition.equals(definition);
    }

    @Override
    public int hashCode() {
        return definition.hashCode();
    }
}
