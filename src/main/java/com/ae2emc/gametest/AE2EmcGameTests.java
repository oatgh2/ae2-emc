package com.ae2emc.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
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
import com.ae2emc.block.EmcInterfaceBlockEntity;
import com.ae2emc.emc.EmcKey;
import com.ae2emc.pattern.EmcModeHolder;
import com.ae2emc.pattern.EmcPatternDetails;

/** Server-side smoke tests. Run with {@code ./gradlew runGameTestServer}. */
@GameTestHolder(AE2Emc.MODID)
@PrefixGameTestTemplate(false)
public class AE2EmcGameTests {

    @GameTest(template = "empty")
    public static void interfaceExposesAe2Capabilities(GameTestHelper helper) {
        var rel = new BlockPos(1, 1, 1);
        helper.setBlock(rel, ModRegistries.EMC_INTERFACE.get());
        var abs = helper.absolutePos(rel);
        var level = helper.getLevel();

        helper.assertTrue(level.getBlockEntity(abs) instanceof EmcInterfaceBlockEntity, "missing block entity");
        helper.assertTrue(level.getCapability(AECapabilities.IN_WORLD_GRID_NODE_HOST, abs, null) != null,
                "missing grid node host capability");
        helper.assertTrue(level.getCapability(AECapabilities.CRAFTING_MACHINE, abs, net.minecraft.core.Direction.UP) != null,
                "missing crafting machine capability");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void emcPatternCostsSumOfIngredients(GameTestHelper helper) {
        // ProjectE computes its EMC map on datapack sync (normally when a player joins); the test server has none.
        if (IEMCProxy.INSTANCE.getValue(Items.OAK_LOG) <= 0) {
            var server = helper.getLevel().getServer();
            NeoForge.EVENT_BUS.post(new OnDatapackSyncEvent(server.getPlayerList(), null));
        }
        checkEmcPattern(helper);
        helper.succeed();
    }

    private static void checkEmcPattern(GameTestHelper helper) {
        var level = helper.getLevel();
        var grid = new ItemStack[9];
        java.util.Arrays.fill(grid, ItemStack.EMPTY);
        grid[0] = new ItemStack(Items.OAK_LOG);
        var input = CraftingInput.of(3, 3, java.util.Arrays.asList(grid));
        var recipe = level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level).orElseThrow();
        var result = recipe.value().assemble(input, level.registryAccess());

        var ae2Pattern = PatternDetailsHelper.encodeCraftingPattern(recipe, grid, result, false, false);
        var emcPattern = EmcPatternDetails.wrap(ae2Pattern);
        var details = PatternDetailsHelper.decodePattern(emcPattern, level);

        helper.assertTrue(details instanceof EmcPatternDetails, "EMC pattern did not decode: " + details);
        var emc = (EmcPatternDetails) details;
        long expected = IEMCProxy.INSTANCE.getValue(Items.OAK_LOG);
        helper.assertTrue(expected > 0, "oak log has no EMC");
        helper.assertTrue(emc.getEmcCost() == expected, "cost " + emc.getEmcCost() + " != " + expected);
        var in = emc.getInputs()[0].getPossibleInputs()[0];
        helper.assertTrue(in.what() == EmcKey.INSTANCE && in.amount() == expected, "wrong input " + in);
        helper.assertTrue(emc.getPrimaryOutput().what().equals(AEItemKey.of(Items.OAK_PLANKS))
                && emc.getPrimaryOutput().amount() == 4, "wrong output " + emc.getPrimaryOutput());
    }

    @GameTest(template = "empty")
    public static void encodingTerminalMixinApplied(GameTestHelper helper) {
        try {
            var menu = Class.forName("appeng.menu.me.items.PatternEncodingTermMenu");
            helper.assertTrue(EmcModeHolder.class.isAssignableFrom(menu), "mixin not applied");
        } catch (ClassNotFoundException e) {
            helper.fail("AE2 menu class missing");
        }
        helper.succeed();
    }
}
