package com.ae2emc.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import com.ae2emc.ModRegistries;

// STUB - to be implemented
public class EmcAssemblerBlockEntity extends BlockEntity {
    public EmcAssemblerBlockEntity(BlockPos pos, BlockState state) {
        super(ModRegistries.EMC_ASSEMBLER_BE.get(), pos, state);
    }
}
