package com.ae2emc.pattern;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;

import org.jetbrains.annotations.Nullable;

import net.minecraft.server.level.ServerPlayer;

import appeng.api.crafting.IPatternDetails;
import appeng.api.networking.IGrid;
import appeng.api.networking.crafting.ICraftingPlan;
import appeng.helpers.patternprovider.PatternProviderLogic;
import appeng.me.service.CraftingService;

import com.ae2emc.block.EmcAssemblerBlockEntity;
import com.ae2emc.block.PayerMode;
import com.ae2emc.emc.EmcHelper;
import com.ae2emc.mixin.PatternProviderLogicAccessor;

/**
 * How much EMC is available to pay a crafting plan: the EMC of every player the plan's EMC Assemblers may charge
 * (requester and/or owners, according to each assembler's {@link PayerMode}), each counted once.
 */
public final class EmcPlanFunds {
    private EmcPlanFunds() {
    }

    public static long available(@Nullable IGrid grid, ICraftingPlan plan, ServerPlayer requester) {
        var assemblers = assemblersFor(grid, plan);
        if (assemblers.isEmpty()) {
            return EmcHelper.getEmc(requester);
        }
        var server = requester.getServer();
        var payers = new LinkedHashMap<UUID, ServerPlayer>();
        for (var a : assemblers) {
            var mode = a.getPayerMode();
            if (mode != PayerMode.OWNER) {
                payers.put(requester.getUUID(), requester);
            }
            if (mode != PayerMode.REQUESTER) {
                var owner = EmcHelper.onlinePlayer(server, a.getOwner());
                if (owner != null) {
                    payers.put(owner.getUUID(), owner);
                }
            }
        }
        long total = 0;
        for (var p : payers.values()) {
            long emc = EmcHelper.getEmc(p);
            total = total + emc < total ? Long.MAX_VALUE : total + emc;
        }
        return total;
    }

    /** EMC Assemblers next to the pattern providers that hold the plan's EMC patterns. */
    public static Set<EmcAssemblerBlockEntity> assemblersFor(@Nullable IGrid grid, ICraftingPlan plan) {
        var result = new LinkedHashSet<EmcAssemblerBlockEntity>();
        if (grid == null || !(grid.getCraftingService() instanceof CraftingService crafting)) {
            return result;
        }
        for (IPatternDetails pattern : plan.patternTimes().keySet()) {
            if (!(pattern instanceof EmcPatternDetails)) {
                continue;
            }
            for (var provider : crafting.getProviders(pattern)) {
                if (!(provider instanceof PatternProviderLogic logic)) {
                    continue;
                }
                var host = ((PatternProviderLogicAccessor) logic).ae2emc$getHost();
                var be = host.getBlockEntity();
                if (be == null || be.getLevel() == null) {
                    continue;
                }
                for (var dir : host.getTargets()) {
                    var pos = be.getBlockPos().relative(dir);
                    if (be.getLevel().isLoaded(pos)
                            && be.getLevel().getBlockEntity(pos) instanceof EmcAssemblerBlockEntity a) {
                        result.add(a);
                    }
                }
            }
        }
        return result;
    }
}
