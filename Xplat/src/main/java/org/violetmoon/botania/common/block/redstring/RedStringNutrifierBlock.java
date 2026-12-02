/*
 * This class is distributed as part of the Botania Mod.
 * Get the Source Code in github:
 * https://github.com/Vazkii/Botania
 *
 * Botania is Open Source and distributed under the
 * Botania License: http://botaniamod.net/license.php
 */
package org.violetmoon.botania.common.block.redstring;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

import org.violetmoon.botania.common.block.entity.BotaniaBlockEntities;
import org.violetmoon.botania.common.block.entity.redstring.RedStringBlockEntity;

import org.jetbrains.annotations.Nullable;

public class RedStringNutrifierBlock extends RedStringBlock implements BonemealableBlock {

	public RedStringNutrifierBlock(BlockBehaviour.Properties properties) {
		super(properties);
	}

	@Override
	public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state) {
		Binding binding = updateBindingIfInvalidOrStale(level, pos, state);
		return binding != null && binding.blockState().getBlock() instanceof BonemealableBlock mealable
				&& mealable.isValidBonemealTarget(level, binding.pos(), binding.blockState());
	}

	@Override
	public boolean isBonemealSuccess(Level level, RandomSource random, BlockPos pos, BlockState state) {
		Binding binding = updateBindingIfInvalidOrStale(level, pos, state);
		return binding != null && binding.blockState().getBlock() instanceof BonemealableBlock mealable
				&& mealable.isBonemealSuccess(level, random, binding.pos(), binding.blockState());
	}

	@Override
	public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state) {
		Binding binding = updateBindingIfInvalidOrStale(level, pos, state);
		if (binding != null && binding.blockState().getBlock() instanceof BonemealableBlock mealable) {
			mealable.performBonemeal(level, random, binding.pos(), binding.blockState());
		}
	}

	@Override
	public RedStringBlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new RedStringBlockEntity(BotaniaBlockEntities.RED_STRINGED_NUTRIFIER, pos, state);
	}

	@Override
	protected boolean isValidTarget(RedStringBlockEntity redStringBlockEntity, Level level,
			BlockPos targetPos, BlockState targetState, @Nullable BlockEntity targetEntity) {
		return targetState.getBlock() instanceof BonemealableBlock;
	}
}
