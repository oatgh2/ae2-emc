package com.ae2emc.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.MenuType;

import appeng.api.stacks.AEKey;
import appeng.menu.AEBaseMenu;
import appeng.menu.guisync.GuiSync;
import appeng.menu.me.crafting.CraftAmountMenu;

import com.ae2emc.disassembler.BurnHolder;
import com.ae2emc.disassembler.EmcBurning;

/** Burn tab data for AE2's "Select Amount" window, synced while the window is open (refreshed 2x/s). */
@Mixin(value = CraftAmountMenu.class, remap = false)
public abstract class CraftAmountMenuMixin extends AEBaseMenu implements BurnHolder {
    @Unique
    @GuiSync(7345)
    public boolean ae2emc$hasDisassembler;
    @Unique
    @GuiSync(7346)
    public long ae2emc$available;
    @Unique
    @GuiSync(7347)
    public boolean ae2emc$craftable = true;
    @Unique
    @GuiSync(7348)
    public long ae2emc$unitEmc;
    @Unique
    @GuiSync(7349)
    public long ae2emc$playerEmc;
    @Unique
    private int ae2emc$ticks = 10;

    @Shadow
    private AEKey whatToCraft;

    private CraftAmountMenuMixin(MenuType<?> type, int id, Inventory inv, Object host) {
        super(type, id, inv, host);
    }

    @Override
    public void broadcastChanges() {
        if (isServerSide() && ++ae2emc$ticks >= 10) {
            ae2emc$ticks = 0;
            ae2emc$refresh();
        }
        super.broadcastChanges();
    }

    @Unique
    private void ae2emc$refresh() {
        if (getPlayer() instanceof ServerPlayer sp) {
            ae2emc$playerEmc = com.ae2emc.emc.EmcHelper.getEmc(sp);
        }
        var host = getActionHost();
        var node = host == null ? null : host.getActionableNode();
        if (node == null || !node.isActive() || whatToCraft == null) {
            ae2emc$hasDisassembler = false;
            return;
        }
        var grid = node.getGrid();
        ae2emc$hasDisassembler = EmcBurning.activeDisassembler(grid) != null;
        ae2emc$available = grid.getStorageService().getCachedInventory().get(whatToCraft);
        ae2emc$craftable = grid.getCraftingService().isCraftable(whatToCraft);
        ae2emc$unitEmc = ae2emc$hasDisassembler ? EmcBurning.unitValue(whatToCraft) : 0;
    }

    @Override
    public boolean ae2emc$hasDisassembler() {
        return ae2emc$hasDisassembler;
    }

    @Override
    public boolean ae2emc$isCraftable() {
        return ae2emc$craftable;
    }

    @Override
    public long ae2emc$available() {
        return ae2emc$available;
    }

    @Override
    public long ae2emc$unitEmc() {
        return ae2emc$unitEmc;
    }

    @Override
    public long ae2emc$playerEmc() {
        return ae2emc$playerEmc;
    }

    @Override
    public void ae2emc$burn(ServerPlayer player, long amount) {
        var host = getActionHost();
        var node = host == null ? null : host.getActionableNode();
        if (node == null || !node.isActive() || whatToCraft == null) {
            return;
        }
        EmcBurning.burn(node.getGrid(), host, player, whatToCraft, amount);
        ae2emc$refresh();
    }
}
