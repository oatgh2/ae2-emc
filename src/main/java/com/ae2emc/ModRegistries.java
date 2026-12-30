package com.ae2emc;

import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.Unit;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import appeng.api.crafting.PatternDetailsHelper;

import com.ae2emc.block.EmcAssemblerBlock;
import com.ae2emc.block.EmcAssemblerBlockEntity;
import com.ae2emc.pattern.EmcPatternDetails;
import com.ae2emc.pattern.EmcPatternTarget;

public final class ModRegistries {
    private ModRegistries() {
    }

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(AE2Emc.MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(AE2Emc.MODID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister
            .create(Registries.BLOCK_ENTITY_TYPE, AE2Emc.MODID);
    public static final DeferredRegister.DataComponents COMPONENTS = DeferredRegister
            .createDataComponents(Registries.DATA_COMPONENT_TYPE, AE2Emc.MODID);
    public static final DeferredRegister<net.minecraft.world.inventory.MenuType<?>> MENUS = DeferredRegister
            .create(Registries.MENU, AE2Emc.MODID);
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister
            .create(Registries.CREATIVE_MODE_TAB, AE2Emc.MODID);

    /** What an EMC pattern transmutes into (item + amount per craft). */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<EmcPatternTarget>> EMC_PATTERN_TARGET = COMPONENTS
            .registerComponentType("emc_pattern_target", b -> b
                    .persistent(EmcPatternTarget.CODEC)
                    .networkSynchronized(EmcPatternTarget.STREAM_CODEC));

    /**
     * Marks a normal AE2 pattern (crafting, processing...) as "may use EMC": when it needs an ingredient, AE2 may plan
     * it through an EMC pattern (EMC Assembler) if the player accepts it in the crafting plan screen.
     */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Unit>> EMC_ALLOWED = COMPONENTS
            .registerComponentType("emc_allowed", b -> b
                    .persistent(Unit.CODEC)
                    .networkSynchronized(StreamCodec.unit(Unit.INSTANCE)));

    public static final DeferredBlock<EmcAssemblerBlock> EMC_ASSEMBLER = BLOCKS.registerBlock("emc_assembler",
            EmcAssemblerBlock::new, BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_PURPLE).strength(2.2f, 11f).sound(SoundType.METAL)
                    .requiresCorrectToolForDrops().noOcclusion());
    public static final DeferredItem<BlockItem> EMC_ASSEMBLER_ITEM = ITEMS.registerSimpleBlockItem("emc_assembler",
            EMC_ASSEMBLER);

    public static final DeferredBlock<com.ae2emc.reader.EmcReaderBlock> EMC_READER = BLOCKS.registerBlock(
            "emc_reader", com.ae2emc.reader.EmcReaderBlock::new, BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_PURPLE).strength(2.2f, 11f).sound(SoundType.METAL)
                    .requiresCorrectToolForDrops());
    public static final DeferredItem<BlockItem> EMC_READER_ITEM = ITEMS.registerSimpleBlockItem("emc_reader",
            EMC_READER);

    public static final DeferredBlock<com.ae2emc.disassembler.EmcDisassemblerBlock> EMC_DISASSEMBLER = BLOCKS
            .registerBlock("emc_disassembler", com.ae2emc.disassembler.EmcDisassemblerBlock::new,
                    BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE).strength(2.2f, 11f)
                            .sound(SoundType.METAL).requiresCorrectToolForDrops());
    public static final DeferredItem<BlockItem> EMC_DISASSEMBLER_ITEM = ITEMS
            .registerSimpleBlockItem("emc_disassembler", EMC_DISASSEMBLER);

    public static final DeferredItem<Item> EMC_PATTERN = ITEMS.register("emc_pattern",
            () -> PatternDetailsHelper.encodedPatternItemBuilder(EmcPatternDetails::decode).build());

    @SuppressWarnings("DataFlowIssue")
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<EmcAssemblerBlockEntity>> EMC_ASSEMBLER_BE = BLOCK_ENTITIES
            .register("emc_assembler", () -> BlockEntityType.Builder
                    .of(EmcAssemblerBlockEntity::new, EMC_ASSEMBLER.get()).build(null));

    public static final DeferredHolder<net.minecraft.world.inventory.MenuType<?>, net.minecraft.world.inventory.MenuType<com.ae2emc.menu.EmcAssemblerMenu>> EMC_ASSEMBLER_MENU = MENUS
            .register("emc_assembler", () -> net.neoforged.neoforge.common.extensions.IMenuTypeExtension
                    .create((id, inv, buf) -> new com.ae2emc.menu.EmcAssemblerMenu(ModRegistries.EMC_ASSEMBLER_MENU.get(),
                            id, inv, buf)));

    @SuppressWarnings("DataFlowIssue")
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.ae2emc.reader.EmcReaderBlockEntity>> EMC_READER_BE = BLOCK_ENTITIES
            .register("emc_reader", () -> BlockEntityType.Builder
                    .of(com.ae2emc.reader.EmcReaderBlockEntity::new, EMC_READER.get()).build(null));

    public static final DeferredHolder<net.minecraft.world.inventory.MenuType<?>, net.minecraft.world.inventory.MenuType<com.ae2emc.reader.EmcReaderMenu>> EMC_READER_MENU = MENUS
            .register("emc_reader", () -> net.neoforged.neoforge.common.extensions.IMenuTypeExtension
                    .create(com.ae2emc.reader.EmcReaderMenu::new));

    @SuppressWarnings("DataFlowIssue")
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.ae2emc.disassembler.EmcDisassemblerBlockEntity>> EMC_DISASSEMBLER_BE = BLOCK_ENTITIES
            .register("emc_disassembler", () -> BlockEntityType.Builder
                    .of(com.ae2emc.disassembler.EmcDisassemblerBlockEntity::new, EMC_DISASSEMBLER.get()).build(null));

    public static final DeferredHolder<net.minecraft.world.inventory.MenuType<?>, net.minecraft.world.inventory.MenuType<com.ae2emc.menu.EmcAssemblerMenu>> EMC_DISASSEMBLER_MENU = MENUS
            .register("emc_disassembler", () -> net.neoforged.neoforge.common.extensions.IMenuTypeExtension
                    .create((id, inv, buf) -> new com.ae2emc.menu.EmcAssemblerMenu(
                            ModRegistries.EMC_DISASSEMBLER_MENU.get(), id, inv, buf)));

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> TAB = TABS.register("main",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.ae2emc"))
                    .icon(() -> EMC_ASSEMBLER_ITEM.get().getDefaultInstance())
                    .displayItems((params, output) -> {
                        output.accept(EMC_ASSEMBLER_ITEM.get());
                        output.accept(EMC_READER_ITEM.get());
                        output.accept(EMC_DISASSEMBLER_ITEM.get());
                    })
                    .build());

    static void register(IEventBus bus) {
        BLOCKS.register(bus);
        ITEMS.register(bus);
        BLOCK_ENTITIES.register(bus);
        COMPONENTS.register(bus);
        MENUS.register(bus);
        TABS.register(bus);
        bus.addListener((net.neoforged.neoforge.registries.RegisterEvent e) -> e.register(
                appeng.api.stacks.AEKeyType.REGISTRY_KEY, com.ae2emc.emc.EmcKeyType.ID,
                () -> com.ae2emc.emc.EmcKeyType.INSTANCE));
    }
}
