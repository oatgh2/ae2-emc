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
    public static void patternWithoutEmcValueCostsNothingAndIsRefused(GameTestHelper helper) {
        ensureEmcMapped(helper);
        // Decoding must not depend on EMC values (providers decode before ProjectE maps EMC on world load)
        var stack = EmcPatternDetails.create(AEItemKey.of(Items.BEDROCK), 1);
        var details = PatternDetailsHelper.decodePattern(stack, helper.getLevel());
        helper.assertTrue(details instanceof EmcPatternDetails, "EMC pattern must decode without an EMC value");
        helper.assertTrue(((EmcPatternDetails) details).getEmcCost() == 0, "bedrock has no EMC cost");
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
    public static void ledgerAggregatesBoundsAndPersists(GameTestHelper helper) {
        var ledger = new com.ae2emc.ledger.EmcLedger();
        var pick = AEItemKey.of(Items.DIAMOND_PICKAXE);
        var payer = java.util.UUID.randomUUID();
        ledger.record(pick, payer, "Dev", AEItemKey.of(Items.DIAMOND), 1, 8192, 1000);
        ledger.record(pick, payer, "Dev", AEItemKey.of(Items.DIAMOND), 1, 8192, 2000);
        ledger.record(pick, payer, "Dev", AEItemKey.of(Items.STICK), 1, 4, 3000);
        var rows = ledger.rows();
        helper.assertTrue(rows.size() == 1, "same request+payer must aggregate, got " + rows.size());
        var row = rows.get(0);
        helper.assertTrue(row.emc() == 16388 && ledger.totalEmc() == 16388, "wrong total " + row.emc());
        helper.assertTrue(row.items().size() == 2 && row.items().get(0).amount() == 2
                && row.items().get(0).emc() == 16384, "wrong item breakdown " + row.items());
        helper.assertTrue(row.lastTime() == 3000, "lastTime not updated");

        // NBT round trip
        var regs = helper.getLevel().registryAccess();
        var copy = new com.ae2emc.ledger.EmcLedger();
        copy.load(ledger.save(regs), regs);
        helper.assertTrue(copy.rows().equals(ledger.rows()) && copy.totalEmc() == ledger.totalEmc(),
                "ledger did not survive save/load");

        // bounded size: oldest entries are evicted
        for (int i = 0; i < com.ae2emc.ledger.EmcLedger.MAX_ENTRIES + 20; i++) {
            ledger.record(pick, java.util.UUID.randomUUID(), "P" + i, AEItemKey.of(Items.STICK), 1, 4, 4000 + i);
        }
        helper.assertTrue(ledger.rows().size() == com.ae2emc.ledger.EmcLedger.MAX_ENTRIES,
                "ledger must stay bounded, size " + ledger.rows().size());
        helper.assertTrue(ledger.rows().get(0).payerName().equals("P" + (com.ae2emc.ledger.EmcLedger.MAX_ENTRIES + 19)),
                "most recent first");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void payerModeSplitsCost(GameTestHelper helper) {
        var R = com.ae2emc.block.PayerMode.REQUESTER;
        var O = com.ae2emc.block.PayerMode.OWNER;
        var B = com.ae2emc.block.PayerMode.BOTH;
        var split = (java.util.function.Function<long[], String>) a -> a == null ? "null" : a[0] + "/" + a[1];
        // requester pays; not enough -> refused
        helper.assertTrue(split.apply(com.ae2emc.block.PayerMode.split(R, 100, true, 150, 1000, false)).equals("100/0"), "R");
        helper.assertTrue(com.ae2emc.block.PayerMode.split(R, 100, true, 50, 1000, false) == null, "R short");
        // owner pays
        helper.assertTrue(split.apply(com.ae2emc.block.PayerMode.split(O, 100, true, 1000, 100, false)).equals("0/100"), "O");
        helper.assertTrue(com.ae2emc.block.PayerMode.split(O, 100, true, 1000, 99, false) == null, "O short");
        // both: requester first, owner covers the rest
        helper.assertTrue(split.apply(com.ae2emc.block.PayerMode.split(B, 100, true, 30, 70, false)).equals("30/70"), "B split");
        helper.assertTrue(split.apply(com.ae2emc.block.PayerMode.split(B, 100, true, 500, 0, false)).equals("100/0"), "B req");
        helper.assertTrue(com.ae2emc.block.PayerMode.split(B, 100, true, 30, 69, false) == null, "B short");
        // automation (no requester): owner pays in every mode
        helper.assertTrue(split.apply(com.ae2emc.block.PayerMode.split(R, 100, false, 0, 100, false)).equals("0/100"), "auto");
        // requester is the owner: counted once
        helper.assertTrue(com.ae2emc.block.PayerMode.split(B, 100, true, 60, 60, true) == null, "same once");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void emcReaderJoinsNetworkAsActiveMachine(GameTestHelper helper) {
        helper.assertTrue(appeng.api.stacks.AEKeyTypes.get(com.ae2emc.emc.EmcKeyType.ID) != null,
                "EMC key type not registered");
        var cell = net.minecraft.core.registries.BuiltInRegistries.BLOCK
                .get(net.minecraft.resources.ResourceLocation.parse("ae2:creative_energy_cell"));
        helper.setBlock(new net.minecraft.core.BlockPos(0, 1, 1), cell);
        helper.setBlock(new net.minecraft.core.BlockPos(1, 1, 1), com.ae2emc.ModRegistries.EMC_READER.get());
        helper.succeedWhen(() -> {
            var be = helper.getBlockEntity(new net.minecraft.core.BlockPos(1, 1, 1));
            helper.assertTrue(be instanceof com.ae2emc.reader.EmcReaderBlockEntity, "no reader BE");
            var reader = (com.ae2emc.reader.EmcReaderBlockEntity) be;
            var node = reader.getMainNode();
            helper.assertTrue(node != null && reader.isNodeActive(), "reader not active on the network");
            helper.assertTrue(node.getGrid().getActiveMachines(com.ae2emc.reader.EmcReaderBlockEntity.class)
                    .contains(reader), "reader not listed as active machine");
        });
    }

    @GameTest(template = "empty", timeoutTicks = 120)
    public static void disassemblerBurnsNetworkItemsIntoEmc(GameTestHelper helper) {
        var reg = net.minecraft.core.registries.BuiltInRegistries.BLOCK;
        helper.setBlock(new net.minecraft.core.BlockPos(0, 1, 1),
                reg.get(net.minecraft.resources.ResourceLocation.parse("ae2:creative_energy_cell")));
        helper.setBlock(new net.minecraft.core.BlockPos(1, 1, 1),
                reg.get(net.minecraft.resources.ResourceLocation.parse("ae2:drive")));
        helper.setBlock(new net.minecraft.core.BlockPos(2, 1, 1), com.ae2emc.ModRegistries.EMC_DISASSEMBLER.get());
        var drive = (appeng.blockentity.storage.DriveBlockEntity) helper
                .getBlockEntity(new net.minecraft.core.BlockPos(1, 1, 1));
        drive.getInternalInventory().addItems(new net.minecraft.world.item.ItemStack(
                net.minecraft.core.registries.BuiltInRegistries.ITEM
                        .get(net.minecraft.resources.ResourceLocation.parse("ae2:item_storage_cell_1k"))));
        var diamond = AEItemKey.of(Items.DIAMOND);
        long unit = com.ae2emc.disassembler.EmcBurning.unitValue(diamond);
        var state = new long[] { 0 }; // 0 = filling, 1 = burned
        helper.succeedWhen(() -> {
            var dis = (com.ae2emc.disassembler.EmcDisassemblerBlockEntity) helper
                    .getBlockEntity(new net.minecraft.core.BlockPos(2, 1, 1));
            helper.assertTrue(dis.isNodeActive(), "disassembler not active");
            var grid = drive.getMainNode().getGrid();
            helper.assertTrue(grid != null, "no grid");
            var storage = grid.getStorageService().getInventory();
            if (state[0] == 0) {
                long in = storage.insert(diamond, 5, appeng.api.config.Actionable.MODULATE,
                        appeng.api.networking.security.IActionSource.empty());
                helper.assertTrue(in == 5, "could not store diamonds: " + in);
                state[0] = 1;
                helper.assertTrue(unit > 0, "diamond has no EMC");
                helper.assertTrue(com.ae2emc.disassembler.EmcBurning.activeDisassembler(grid) == dis,
                        "disassembler not found on grid");
                // ask for more than stored: only what exists is taken
                long burned = com.ae2emc.disassembler.EmcBurning.extract(grid,
                        appeng.api.networking.security.IActionSource.empty(), diamond, 3, unit);
                helper.assertTrue(burned == 3, "burned " + burned);
                dis.record(diamond, java.util.UUID.randomUUID(), "Dev", burned, burned * unit);
                helper.assertTrue(storage.extract(diamond, Long.MAX_VALUE, appeng.api.config.Actionable.SIMULATE,
                        appeng.api.networking.security.IActionSource.empty()) == 2, "2 diamonds should remain");
                var rows = dis.getLedger().rows();
                helper.assertTrue(rows.size() == 1 && rows.get(0).emc() == 3 * unit
                        && rows.get(0).items().get(0).amount() == 3, "ledger " + rows);
            }
        });
    }

    @GameTest(template = "empty")
    public static void emcReaderModesPickAccounts(GameTestHelper helper) {
        var viewer = java.util.UUID.randomUUID();
        var owner = java.util.UUID.randomUUID();
        var L = (java.util.function.BiFunction<com.ae2emc.block.PayerMode, java.util.UUID, java.util.List<java.util.UUID>>)
                (m, o) -> com.ae2emc.reader.EmcReaderLogic.accountsFor(m, viewer, o);
        helper.assertTrue(L.apply(com.ae2emc.block.PayerMode.REQUESTER, owner).equals(java.util.List.of(viewer)), "R");
        helper.assertTrue(L.apply(com.ae2emc.block.PayerMode.OWNER, owner).equals(java.util.List.of(owner)), "O");
        helper.assertTrue(L.apply(com.ae2emc.block.PayerMode.BOTH, owner).equals(java.util.List.of(viewer, owner)), "B");
        helper.assertTrue(L.apply(com.ae2emc.block.PayerMode.BOTH, viewer).equals(java.util.List.of(viewer)), "B self");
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
            Class.forName("appeng.crafting.CraftingTreeNode");
            Class.forName("appeng.crafting.CraftingTreeProcess");
            Class.forName("appeng.menu.me.common.MEStorageMenu");
            Class.forName("appeng.menu.me.crafting.CraftAmountMenu");
            Class.forName("appeng.helpers.patternprovider.PatternProviderLogic");
            Class.forName("appeng.menu.me.items.PatternEncodingTermMenu");
            helper.assertTrue(com.ae2emc.pattern.EmcToggleHolder.class.isAssignableFrom(
                    Class.forName("appeng.menu.me.items.PatternEncodingTermMenu")), "encoding toggle mixin not applied");
        } catch (ClassNotFoundException e) {
            helper.fail("class missing: " + e.getMessage());
        }
        helper.succeed();
    }
}
