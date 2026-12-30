package com.ae2emc.mixin;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;

import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import appeng.core.definitions.AEItems;
import appeng.menu.guisync.GuiSync;
import appeng.menu.me.items.PatternEncodingTermMenu;
import appeng.menu.slot.RestrictedInputSlot;
import appeng.parts.encoding.EncodingMode;

import com.ae2emc.ModRegistries;
import com.ae2emc.pattern.EmcModeHolder;
import com.ae2emc.pattern.EmcPatternDetails;

@Mixin(value = PatternEncodingTermMenu.class, remap = false)
public abstract class PatternEncodingTermMenuMixin implements EmcModeHolder {

    /** Synced server -> client by AE2's DataSynchronization (which scans all declared fields for @GuiSync). */
    @Unique
    @GuiSync(7337)
    public boolean ae2emc$emcMode = false;

    @Shadow
    public EncodingMode mode;

    @Shadow
    @Final
    private RestrictedInputSlot encodedPatternSlot;

    @Override
    public boolean ae2emc$isEmcMode() {
        return ae2emc$emcMode;
    }

    @Override
    public void ae2emc$setEmcMode(boolean emcMode) {
        this.ae2emc$emcMode = emcMode;
    }

    /**
     * Only the actual encode action produces an EMC pattern. {@code encodePattern()} is also used internally (e.g. by
     * {@code checkFluidSubstitutionSupport}, which needs a real AE2 crafting pattern), so we wrap the value only here
     * rather than at the return of {@code encodeCraftingPattern()}.
     */
    @ModifyExpressionValue(method = "encode()V", at = @At(value = "INVOKE",
            target = "Lappeng/menu/me/items/PatternEncodingTermMenu;encodePattern()Lnet/minecraft/world/item/ItemStack;"))
    private ItemStack ae2emc$wrapEncodedPattern(ItemStack encoded) {
        if (ae2emc$emcMode && mode == EncodingMode.CRAFTING && encoded != null && !encoded.isEmpty()
                && AEItems.CRAFTING_PATTERN.is(encoded)) {
            return EmcPatternDetails.wrap(encoded);
        }
        return encoded;
    }

    /**
     * When a pattern is placed into the encoded-pattern slot, AE2 loads it back into the grid (see
     * PatternEncodingLogicMixin for the EMC-pattern unwrapping). Mirror the pattern's kind in the toggle.
     */
    @Inject(method = "onSlotChange", at = @At("HEAD"))
    private void ae2emc$onSlotChange(Slot s, CallbackInfo ci) {
        if (s != encodedPatternSlot || ((PatternEncodingTermMenu) (Object) this).isClientSide()) {
            return;
        }
        var stack = s.getItem();
        if (stack.is(ModRegistries.EMC_PATTERN.get())) {
            ae2emc$emcMode = true;
        } else if (AEItems.CRAFTING_PATTERN.is(stack)) {
            ae2emc$emcMode = false;
        }
    }
}
