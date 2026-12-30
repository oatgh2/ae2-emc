package com.ae2emc.gametest;

import java.util.Arrays;
import java.util.concurrent.Future;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import appeng.api.crafting.PatternDetailsHelper;
import appeng.api.networking.crafting.CalculationStrategy;
import appeng.api.networking.crafting.ICraftingPlan;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEItemKey;
import appeng.blockentity.crafting.PatternProviderBlockEntity;

import moze_intel.projecte.api.proxy.IEMCProxy;

import com.ae2emc.AE2Emc;
import com.ae2emc.pattern.EmcPatternDetails;
import com.ae2emc.pattern.EmcPermissions;
import com.ae2emc.pattern.EmcPlanCost;

/** Builds a real AE2 network (energy cell + pattern provider) and runs the crafting planner. */
@GameTestHolder(AE2Emc.MODID)
@PrefixGameTestTemplate(false)
public class EmcPlanningGameTests {

    private static ItemStack swordPattern(GameTestHelper helper, boolean markEmc) {
        var level = helper.getLevel();
        var grid = new ItemStack[9];
        Arrays.fill(grid, ItemStack.EMPTY);
        grid[1] = new ItemStack(Items.DIAMOND);
        grid[4] = new ItemStack(Items.DIAMOND);
        grid[7] = new ItemStack(Items.STICK);
        var input = CraftingInput.of(3, 3, Arrays.asList(grid));
        var recipe = level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level).orElseThrow();
        var result = recipe.value().assemble(input, level.registryAccess());
        var pattern = PatternDetailsHelper.encodeCraftingPattern(recipe, grid, result, false, false);
        return EmcPermissions.withEmcAllowed(pattern, markEmc);
    }

    private static void run(GameTestHelper helper, boolean markSword, boolean planWithEmc, boolean expectEmc) {
        if (IEMCProxy.INSTANCE.getValue(Items.DIAMOND) <= 0) {
            NeoForge.EVENT_BUS.post(new OnDatapackSyncEvent(helper.getLevel().getServer().getPlayerList(), null));
        }
        var cell = BuiltInRegistries.BLOCK.get(ResourceLocation.parse("ae2:creative_energy_cell"));
        var provider = BuiltInRegistries.BLOCK.get(ResourceLocation.parse("ae2:pattern_provider"));
        helper.setBlock(new BlockPos(0, 1, 1), cell);
        helper.setBlock(new BlockPos(1, 1, 1), provider);

        helper.runAfterDelay(5, () -> {
            var be = (PatternProviderBlockEntity) helper.getBlockEntity(new BlockPos(1, 1, 1));
            var inv = be.getLogic().getPatternInv();
            inv.addItems(swordPattern(helper, markSword));
            inv.addItems(EmcPatternDetails.create(AEItemKey.of(Items.DIAMOND), 1));

            helper.runAfterDelay(5, () -> {
                var node = be.getMainNode().getNode();
                helper.assertTrue(node != null && node.isActive(), "provider node not active");
                var cs = node.getGrid().getCraftingService();
                helper.assertTrue(cs.isCraftable(AEItemKey.of(Items.DIAMOND)), "diamond EMC pattern not registered");

                Future<ICraftingPlan> future;
                EmcPermissions.beginPlanning(planWithEmc);
                try {
                    future = cs.beginCraftingCalculation(helper.getLevel(), () -> IActionSource.ofMachine(be),
                            AEItemKey.of(Items.DIAMOND_SWORD), 1, CalculationStrategy.CRAFT_LESS);
                } finally {
                    EmcPermissions.endPlanning();
                }
                helper.succeedWhen(() -> {
                    helper.assertTrue(future.isDone(), "plan not finished");
                    ICraftingPlan plan;
                    try {
                        plan = future.get();
                    } catch (Exception e) {
                        throw new RuntimeException(e);
                    }
                    long diamondMissing = plan.missingItems().get(AEItemKey.of(Items.DIAMOND));
                    long cost = EmcPlanCost.of(plan);
                    AE2Emc.LOGGER.info("[plan test] mark={} emc={} -> missing diamonds={} emcCost={} patterns={}",
                            markSword, planWithEmc, diamondMissing, cost, plan.patternTimes().keySet());
                    if (expectEmc) {
                        helper.assertTrue(diamondMissing == 0, "diamonds still missing: " + diamondMissing);
                        helper.assertTrue(cost == 2 * IEMCProxy.INSTANCE.getValue(Items.DIAMOND), "wrong cost " + cost);
                    } else {
                        helper.assertTrue(diamondMissing == 2, "expected 2 missing diamonds, got " + diamondMissing);
                        helper.assertTrue(cost == 0, "EMC used without permission, cost " + cost);
                    }
                });
            });
        });
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void planWithoutEmcLeavesDiamondsMissing(GameTestHelper helper) {
        run(helper, true, false, false);
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void planWithEmcUsesEmcPattern(GameTestHelper helper) {
        run(helper, true, true, true);
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void unmarkedPatternNeverUsesEmc(GameTestHelper helper) {
        run(helper, false, true, false);
    }
}
