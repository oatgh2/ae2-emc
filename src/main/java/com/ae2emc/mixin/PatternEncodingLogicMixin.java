package com.ae2emc.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.world.item.ItemStack;

import appeng.parts.encoding.PatternEncodingLogic;

import com.ae2emc.ModRegistries;
import com.ae2emc.pattern.EmcPatternDetails;

/**
 * AE2 loads a pattern placed in the encoded-pattern slot back into the encoding grid, but only knows its own pattern
 * types. For an EMC pattern, load the wrapped AE2 crafting pattern instead so the recipe shows up in the grid.
 */
@Mixin(value = PatternEncodingLogic.class, remap = false)
public abstract class PatternEncodingLogicMixin {

    @Shadow
    private void loadEncodedPattern(ItemStack pattern) {
        throw new AssertionError();
    }

    @Inject(method = "loadEncodedPattern", at = @At("HEAD"), cancellable = true)
    private void ae2emc$unwrapEmcPattern(ItemStack pattern, CallbackInfo ci) {
        if (!pattern.isEmpty() && pattern.is(ModRegistries.EMC_PATTERN.get())) {
            var source = EmcPatternDetails.getSource(pattern.get(ModRegistries.EMC_PATTERN_SOURCE.get()));
            if (!source.isEmpty() && !source.is(ModRegistries.EMC_PATTERN.get())) {
                ci.cancel();
                loadEncodedPattern(source);
            }
        }
    }
}
