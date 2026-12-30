package com.ae2emc.block;

import org.jetbrains.annotations.Nullable;

import com.mojang.serialization.MapCodec;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

import com.ae2emc.ModRegistries;

/**
 * The EMC Interface: connects the placing player's ProjectE EMC to an AE2 network and executes EMC patterns.
 */
public class EmcInterfaceBlock extends Block implements EntityBlock {
    public static final MapCodec<EmcInterfaceBlock> CODEC = simpleCodec(EmcInterfaceBlock::new);

    public EmcInterfaceBlock(BlockBehaviour.Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new EmcInterfaceBlockEntity(pos, state);
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state,
            BlockEntityType<T> type) {
        if (level.isClientSide() || type != ModRegistries.EMC_INTERFACE_BE.get()) {
            return null;
        }
        return (BlockEntityTicker<T>) (BlockEntityTicker<EmcInterfaceBlockEntity>) (l, p, s,
                be) -> be.serverTick();
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer,
            ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (!level.isClientSide() && placer instanceof Player player
                && level.getBlockEntity(pos) instanceof EmcInterfaceBlockEntity be) {
            be.setOwner(player);
        }
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
            BlockHitResult hitResult) {
        if (!(level.getBlockEntity(pos) instanceof EmcInterfaceBlockEntity be)) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide()) {
            Component message;
            if (be.getOwnerUuid() == null) {
                message = Component.translatable("ae2emc.interface.no_owner");
            } else if (be.getOnlineOwner() == null) {
                message = Component.translatable("ae2emc.interface.owner_offline", be.getOwnerName());
            } else {
                message = Component.translatable("ae2emc.interface.owner", be.getOwnerName());
            }
            player.displayClientMessage(message, true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && !level.isClientSide()
                && level.getBlockEntity(pos) instanceof EmcInterfaceBlockEntity be) {
            be.dropBuffer(level, pos);
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }
}
