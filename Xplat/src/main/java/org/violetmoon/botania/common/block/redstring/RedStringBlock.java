/*
 * This class is distributed as part of the Botania Mod.
 * Get the Source Code in github:
 * https://github.com/Vazkii/Botania
 *
 * Botania is Open Source and distributed under the
 * Botania License: http://botaniamod.net/license.php
 */
package org.violetmoon.botania.common.block.redstring;

import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;

import org.violetmoon.botania.common.block.BotaniaEntityBlock;
import org.violetmoon.botania.common.block.entity.redstring.RedStringBlockEntity;

import org.jetbrains.annotations.Nullable;

public abstract class RedStringBlock extends BotaniaEntityBlock {
	public static final DirectionProperty FACING = BlockStateProperties.FACING;

	protected RedStringBlock(BlockBehaviour.Properties properties) {
		super(properties);
		registerDefaultState(defaultBlockState().setValue(FACING, Direction.DOWN));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder);
		builder.add(FACING);
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		return defaultBlockState().setValue(FACING, context.getNearestLookingDirection().getOpposite());
	}

	@Override
	public abstract RedStringBlockEntity newBlockEntity(BlockPos pos, BlockState state);

	public @Nullable Binding updateBindingIfInvalidOrStale(LevelReader levelReader, BlockPos pos, BlockState state) {
		if (state.hasBlockEntity() && levelReader.getBlockEntity(pos) instanceof RedStringBlockEntity blockEntity
				&& blockEntity.getLevel() != null) {
			Level level = blockEntity.getLevel();
			return updateBindingIfInvalidOrStale(level, blockEntity);
		}
		return null;
	}

	public @Nullable Binding updateBindingIfInvalidOrStale(Level level, RedStringBlockEntity blockEntity) {
		BlockPos boundPos = blockEntity.getPotentiallyStaleBinding();
		if (boundPos != null && !blockEntity.isBindingStale()) {
			BlockState boundState = level.getBlockState(boundPos);
			BlockEntity boundBlockEntity = boundState.hasBlockEntity() ? level.getBlockEntity(boundPos) : null;
			if (isValidTarget(blockEntity, level, boundPos, boundState, boundBlockEntity)) {
				return new Binding(boundPos, boundState, boundBlockEntity);
			}
		}
		return updateBinding(level, blockEntity);
	}

	public @Nullable Binding updateBinding(Level level, RedStringBlockEntity blockEntity) {

		for (BlockPos candidatePos : blockEntity.getBindingCandidates()) {
			BlockState testState = level.getBlockState(candidatePos);
			if (testState.isAir() || testState.getBlock() instanceof RedStringBlock) {
				continue;
			}

			BlockEntity testBlockEntity = testState.hasBlockEntity() ? level.getBlockEntity(candidatePos) : null;
			if (testBlockEntity instanceof RedStringBlockEntity) {
				continue;
			}

			if (isValidTarget(blockEntity, level, candidatePos, testState, testBlockEntity)) {
				blockEntity.setBinding(candidatePos);
				return new Binding(candidatePos, testState, testBlockEntity);
			}
		}

		blockEntity.setBinding(null);
		return null;
	}

	/**
	 * Determines whether a particular block is a valid binding target.
	 * This is never called for testing air or red-stringed blocks, as determined by their block type or block entity.
	 */
	protected abstract boolean isValidTarget(RedStringBlockEntity redStringBlockEntity, Level level,
			BlockPos targetPos, BlockState targetState, @Nullable BlockEntity targetEntity);

	public void addMappingCandidates(Level level, RedStringBlockEntity blockEntity, List<BlockPos> bindingCandidates) {}

	public void removeMappingCandidates(Level level, RedStringBlockEntity blockEntity, List<BlockPos> bindingCandidates) {}

	/**
	 * Result of updating a red-stringed block's binding to a valid block.
	 * 
	 * @param pos         The bound position.
	 * @param blockState  The bound block state.
	 * @param blockEntity The bound block entity, if available.
	 */
	public record Binding(BlockPos pos, BlockState blockState, @Nullable BlockEntity blockEntity) {
	}
}
