package com.ae2emc.mixin;

import java.util.Map;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

import appeng.client.gui.me.items.PatternEncodingTermScreen;
import appeng.client.gui.style.ScreenStyle;
import appeng.client.gui.widgets.TabButton;
import appeng.menu.me.items.PatternEncodingTermMenu;
import appeng.parts.encoding.EncodingMode;

import com.ae2emc.client.transmutation.TransmutationController;
import com.ae2emc.client.transmutation.TransmutationScreenHost;

/**
 * Adds the "Transmutation" tab to AE2's Pattern Encoding Terminal. All logic lives in
 * {@link TransmutationController}; this mixin only wires it into the screen's lifecycle:
 * <ul>
 * <li>constructor: creates the tab button, panel, scrollbar and encode button in the screen's widget container;</li>
 * <li>{@code updateBeforeRender}: while our tab is active, AE2's mode panels are forced invisible and its tabs
 * unselected (this also hides their slots and buttons, exactly like switching AE2 modes does);</li>
 * <li>{@code mouseClicked}: clicking one of AE2's own tabs leaves the Transmutation tab.</li>
 * </ul>
 */
@Mixin(value = PatternEncodingTermScreen.class, remap = false)
public abstract class PatternEncodingTermScreenMixin implements TransmutationScreenHost {
    @Shadow
    @Final
    private Map<EncodingMode, TabButton> modeTabButtons;

    @Unique
    private TransmutationController ae2emc$transmutation;

    @Inject(method = "<init>", at = @At("RETURN"))
    private void ae2emc$addTransmutationTab(PatternEncodingTermMenu menu, Inventory playerInventory,
            Component title, ScreenStyle style, CallbackInfo ci) {
        var screen = (PatternEncodingTermScreen<?>) (Object) this;
        var widgets = ((AEBaseScreenAccessor) (Object) this).ae2emc$getWidgets();
        this.ae2emc$transmutation = new TransmutationController(screen, widgets, style);
    }

    @Inject(method = "updateBeforeRender", at = @At("HEAD"))
    private void ae2emc$beforeUpdate(CallbackInfo ci) {
        if (ae2emc$transmutation != null) {
            ae2emc$transmutation.beforeUpdate();
        }
    }

    @ModifyArg(method = "updateBeforeRender", at = @At(value = "INVOKE",
            target = "Lappeng/client/gui/me/items/EncodingModePanel;setVisible(Z)V"))
    private boolean ae2emc$hideModePanel(boolean visible) {
        return visible && !ae2emc$isTransmutationActive();
    }

    @ModifyArg(method = "updateBeforeRender", at = @At(value = "INVOKE",
            target = "Lappeng/client/gui/widgets/TabButton;setSelected(Z)V"))
    private boolean ae2emc$unselectModeTab(boolean selected) {
        return selected && !ae2emc$isTransmutationActive();
    }

    @Inject(method = "updateBeforeRender", at = @At("TAIL"))
    private void ae2emc$afterUpdate(CallbackInfo ci) {
        if (ae2emc$transmutation != null) {
            ae2emc$transmutation.afterUpdate();
        }
    }

    @Inject(method = "mouseClicked", at = @At("HEAD"))
    private void ae2emc$onMouseClicked(double mouseX, double mouseY, int button,
            CallbackInfoReturnable<Boolean> cir) {
        if (ae2emc$transmutation != null) {
            ae2emc$transmutation.onScreenMouseClicked(mouseX, mouseY, button, modeTabButtons.values());
        }
    }

    @Unique
    private boolean ae2emc$isTransmutationActive() {
        return ae2emc$transmutation != null && ae2emc$transmutation.isActive();
    }

    @Override
    public TransmutationController ae2emc$getTransmutation() {
        return ae2emc$transmutation;
    }
}
