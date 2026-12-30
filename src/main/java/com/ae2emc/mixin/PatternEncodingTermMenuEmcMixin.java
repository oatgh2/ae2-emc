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

import appeng.api.crafting.PatternDetailsHelper;
import appeng.menu.guisync.GuiSync;
import appeng.menu.me.items.PatternEncodingTermMenu;
import appeng.menu.slot.RestrictedInputSlot;

import com.ae2emc.ModRegistries;
import com.ae2emc.pattern.EmcPermissions;
import com.ae2emc.pattern.EmcToggleHolder;

/**
 * "May use EMC" toggle of AE2's Pattern Encoding Terminal: a menu flag (synced to the client) that marks every pattern
 * encoded with AE2's encode action with {@link ModRegistries#EMC_ALLOWED}.
 */
@Mixin(value = PatternEncodingTermMenu.class, remap = false)
public abstract class PatternEncodingTermMenuEmcMixin implements EmcToggleHolder {

    /** Synced server -> client by AE2's DataSynchronization (which scans all declared fields for @GuiSync). */
    @Unique
    @GuiSync(7337)
    public boolean ae2emc$emcAllowed = false;

    @Shadow
    @Final
    private RestrictedInputSlot encodedPatternSlot;

    @Override
    public boolean ae2emc$isEmcAllowed() {
        return ae2emc$emcAllowed;
    }

    @Override
    public void ae2emc$setEmcAllowed(boolean allowed) {
        this.ae2emc$emcAllowed = allowed;
    }

    /**
     * Marks the pattern produced by the encode action (all AE2 modes). Only here and not at {@code encodePattern()}'s
     * return, since that method is also used internally (e.g. {@code checkFluidSubstitutionSupport}).
     */
    @ModifyExpressionValue(method = "encode()V", at = @At(value = "INVOKE",
            target = "Lappeng/menu/me/items/PatternEncodingTermMenu;encodePattern()Lnet/minecraft/world/item/ItemStack;"))
    private ItemStack ae2emc$markEncodedPattern(ItemStack encoded) {
        if (ae2emc$emcAllowed && encoded != null && !encoded.isEmpty()
                && !encoded.is(ModRegistries.EMC_PATTERN.get())
                && PatternDetailsHelper.isEncodedPattern(encoded)) {
            return EmcPermissions.withEmcAllowed(encoded, true);
        }
        return encoded;
    }

    /**
     * When an encoded AE2 pattern is placed into the encoded-pattern slot (AE2 loads it back into the grid), mirror its
     * mark in the toggle so editing a pattern keeps its setting.
     */
    @Inject(method = "onSlotChange", at = @At("HEAD"))
    private void ae2emc$mirrorPatternMark(Slot s, CallbackInfo ci) {
        if (s != encodedPatternSlot || ((PatternEncodingTermMenu) (Object) this).isClientSide()) {
            return;
        }
        var stack = s.getItem();
        if (!stack.isEmpty() && !stack.is(ModRegistries.EMC_PATTERN.get())
                && PatternDetailsHelper.isEncodedPattern(stack)) {
            ae2emc$emcAllowed = EmcPermissions.isEmcAllowed(stack);
        }
    }
}
