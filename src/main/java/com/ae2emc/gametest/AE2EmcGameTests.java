package com.ae2emc.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import appeng.api.AECapabilities;
import appeng.api.crafting.PatternDetailsHelper;
import appeng.api.stacks.AEItemKey;

import moze_intel.projecte.api.proxy.IEMCProxy;

import com.ae2emc.AE2Emc;
import com.ae2emc.ModRegistries;
import com.ae2emc.block.EmcAssemblerBlockEntity;
import com.ae2emc.pattern.EmcPatternDetails;

/** Server-side smoke tests. Run with {@code ./gradlew runGameTestServer}. */
@GameTestHolder(AE2Emc.MODID)
@PrefixGameTestTemplate(false)
public class AE2EmcGameTests {

    /** ProjectE computes its EMC map on datapack sync (normally when a player joins); the test server has none. */
    private static void ensureEmcMapped(GameTestHelper helper) {
        if (IEMCProxy.INSTANCE.getValue(Items.DIAMOND) <= 0) {
            NeoForge.EVENT_BUS.post(new OnDatapackSyncEvent(helper.getLevel().getServer().getPlayerList(), null));
        }
    }

    @GameTest(template = "empty")
    public static void assemblerIsCraftingMachine(GameTestHelper helper) {
        var rel = new BlockPos(1, 1, 1);
        helper.setBlock(rel, ModRegistries.EMC_ASSEMBLER.get());
        var abs = helper.absolutePos(rel);
        var level = helper.getLevel();

        helper.assertTrue(level.getBlockEntity(abs) instanceof EmcAssemblerBlockEntity, "missing block entity");
        for (var side : Direction.values()) {
            helper.assertTrue(level.getCapability(AECapabilities.CRAFTING_MACHINE, abs, side) != null,
                    "missing crafting machine capability on " + side);
        }
        helper.assertTrue(level.getCapability(AECapabilities.IN_WORLD_GRID_NODE_HOST, abs, null) == null,
                "assembler must not be an ME network node");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void emcPatternCostsItemValueTimesAmount(GameTestHelper helper) {
        ensureEmcMapped(helper);
        var level = helper.getLevel();
        long diamond = IEMCProxy.INSTANCE.getValue(Items.DIAMOND);
        helper.assertTrue(diamond > 0, "diamond has no EMC");

        var stack = EmcPatternDetails.create(AEItemKey.of(Items.DIAMOND), 3);
        helper.assertTrue(PatternDetailsHelper.isEncodedPattern(stack), "not recognised as an AE2 pattern");
        var details = PatternDetailsHelper.decodePattern(stack, level);
        helper.assertTrue(details instanceof EmcPatternDetails, "did not decode: " + details);

        var emc = (EmcPatternDetails) details;
        helper.assertTrue(emc.getInputs().length == 0, "EMC patterns must have no AE2 inputs");
        helper.assertTrue(emc.getEmcCost() == diamond * 3, "cost " + emc.getEmcCost() + " != " + diamond * 3);
        var out = emc.getPrimaryOutput();
        helper.assertTrue(out.what().equals(AEItemKey.of(Items.DIAMOND)) && out.amount() == 3, "wrong output " + out);
        helper.assertTrue(!emc.supportsPushInputsToExternalInventory(), "must only go to crafting machines");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void patternWithoutEmcValueIsInvalid(GameTestHelper helper) {
        ensureEmcMapped(helper);
        var stack = EmcPatternDetails.create(AEItemKey.of(Items.BEDROCK), 1);
        helper.assertTrue(PatternDetailsHelper.decodePattern(stack, helper.getLevel()) == null,
                "bedrock (no EMC) must not decode");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void markedCraftingPatternStillDecodes(GameTestHelper helper) {
        var level = helper.getLevel();
        var grid = new net.minecraft.world.item.ItemStack[9];
        java.util.Arrays.fill(grid, net.minecraft.world.item.ItemStack.EMPTY);
        grid[1] = new net.minecraft.world.item.ItemStack(Items.DIAMOND);
        grid[4] = new net.minecraft.world.item.ItemStack(Items.DIAMOND);
        grid[7] = new net.minecraft.world.item.ItemStack(Items.STICK);
        var input = net.minecraft.world.item.crafting.CraftingInput.of(3, 3, java.util.Arrays.asList(grid));
        var recipe = level.getRecipeManager()
                .getRecipeFor(net.minecraft.world.item.crafting.RecipeType.CRAFTING, input, level).orElseThrow();
        var result = recipe.value().assemble(input, level.registryAccess());
        var pattern = PatternDetailsHelper.encodeCraftingPattern(recipe, grid, result, false, false);

        var marked = com.ae2emc.pattern.EmcPermissions.withEmcAllowed(pattern, true);
        var details = PatternDetailsHelper.decodePattern(marked, level);
        helper.assertTrue(details != null, "marked AE2 pattern no longer decodes");
        helper.assertTrue(com.ae2emc.pattern.EmcPermissions.isEmcAllowed(details), "mark lost on decode");
        helper.assertTrue(details.getPrimaryOutput().what().equals(AEItemKey.of(Items.DIAMOND_SWORD)), "wrong output");
        helper.assertTrue(!com.ae2emc.pattern.EmcPermissions.isEmcAllowed(
                PatternDetailsHelper.decodePattern(pattern, level)), "unmarked pattern reported as marked");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void requesterMixinsApplied(GameTestHelper helper) {
        try {
            var job = Class.forName("appeng.crafting.execution.ExecutingCraftingJob");
            var accessor = Class.forName("com.ae2emc.mixin.ExecutingCraftingJobAccessor");
            helper.assertTrue(accessor.isAssignableFrom(job), "ExecutingCraftingJob accessor not applied");
            // Loading the targets throws if a required mixin fails to apply
            Class.forName("appeng.crafting.execution.CraftingCpuLogic");
            Class.forName("appeng.crafting.CraftingCalculation");
            Class.forName("appeng.crafting.CraftingTreeNode");
            Class.forName("appeng.crafting.CraftingTreeProcess");
            Class.forName("appeng.menu.me.crafting.CraftConfirmMenu");
            Class.forName("appeng.menu.me.items.PatternEncodingTermMenu");
            helper.assertTrue(com.ae2emc.pattern.EmcCalculationHolder.class.isAssignableFrom(
                    Class.forName("appeng.crafting.CraftingCalculation")), "calculation mixin not applied");
            helper.assertTrue(com.ae2emc.pattern.EmcConfirmHolder.class.isAssignableFrom(
                    Class.forName("appeng.menu.me.crafting.CraftConfirmMenu")), "confirm menu mixin not applied");
            helper.assertTrue(com.ae2emc.pattern.EmcToggleHolder.class.isAssignableFrom(
                    Class.forName("appeng.menu.me.items.PatternEncodingTermMenu")), "encoding toggle mixin not applied");
        } catch (ClassNotFoundException e) {
            helper.fail("class missing: " + e.getMessage());
        }
        helper.succeed();
    }
}
