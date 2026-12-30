package com.ae2emc;

import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import appeng.api.crafting.PatternDetailsHelper;

import com.ae2emc.block.EmcInterfaceBlock;
import com.ae2emc.block.EmcInterfaceBlockEntity;
import com.ae2emc.pattern.EmcPatternDetails;

public final class ModRegistries {
    private ModRegistries() {
    }

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(AE2Emc.MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(AE2Emc.MODID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister
            .create(Registries.BLOCK_ENTITY_TYPE, AE2Emc.MODID);
    public static final DeferredRegister.DataComponents COMPONENTS = DeferredRegister
            .createDataComponents(Registries.DATA_COMPONENT_TYPE, AE2Emc.MODID);
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister
            .create(Registries.CREATIVE_MODE_TAB, AE2Emc.MODID);

    /** The AE2 crafting pattern wrapped by an EMC pattern. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<ItemContainerContents>> EMC_PATTERN_SOURCE = COMPONENTS
            .registerComponentType("emc_pattern_source", b -> b
                    .persistent(ItemContainerContents.CODEC)
                    .networkSynchronized(ItemContainerContents.STREAM_CODEC));

    public static final DeferredBlock<EmcInterfaceBlock> EMC_INTERFACE = BLOCKS.registerBlock("emc_interface",
            EmcInterfaceBlock::new, BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_PURPLE).strength(2.2f, 11f).sound(SoundType.METAL)
                    .requiresCorrectToolForDrops());
    public static final DeferredItem<BlockItem> EMC_INTERFACE_ITEM = ITEMS.registerSimpleBlockItem("emc_interface",
            EMC_INTERFACE);

    public static final DeferredItem<Item> EMC_PATTERN = ITEMS.register("emc_pattern",
            () -> PatternDetailsHelper.encodedPatternItemBuilder(EmcPatternDetails::decode).build());

    @SuppressWarnings("DataFlowIssue")
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<EmcInterfaceBlockEntity>> EMC_INTERFACE_BE = BLOCK_ENTITIES
            .register("emc_interface", () -> BlockEntityType.Builder
                    .of(EmcInterfaceBlockEntity::new, EMC_INTERFACE.get()).build(null));

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> TAB = TABS.register("main",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.ae2emc"))
                    .icon(() -> EMC_INTERFACE_ITEM.get().getDefaultInstance())
                    .displayItems((params, output) -> output.accept(EMC_INTERFACE_ITEM.get()))
                    .build());

    static void register(IEventBus bus) {
        BLOCKS.register(bus);
        ITEMS.register(bus);
        BLOCK_ENTITIES.register(bus);
        COMPONENTS.register(bus);
        TABS.register(bus);
    }
}
