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
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

import org.violetmoon.botania.api.block.capabilities.RedStringDispenserTarget;
import org.violetmoon.botania.api.capability.BlockApiAccess;
import org.violetmoon.botania.common.block.entity.BotaniaBlockEntities;
import org.violetmoon.botania.common.block.entity.redstring.RedStringBlockEntity;
import org.violetmoon.botania.common.block.entity.redstring.RedStringContainerBlockEntity;
import org.violetmoon.botania.xplat.XplatAbstractions;

import org.jetbrains.annotations.Nullable;

public class RedStringDispenserBlock extends RedStringBlock implements SecondaryLookupProvider<RedStringDispenserTarget> {

	public static final BooleanProperty POWERED = BlockStateProperties.POWERED;

	public RedStringDispenserBlock(BlockBehaviour.Properties properties) {
		super(properties);
		registerDefaultState(defaultBlockState().setValue(POWERED, false));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder);
		builder.add(POWERED);
	}

	@Override
	public void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighborBlock, BlockPos neighborPos,
			boolean movedByPiston) {
		boolean isPowered = level.getBestNeighborSignal(pos) > 0;
		boolean wasPowered = state.getValue(POWERED);

		if (isPowered != wasPowered) {
			level.setBlock(pos, state.setValue(POWERED, isPowered), Block.UPDATE_CLIENTS);
			if (isPowered && state.hasBlockEntity()) {
				BlockEntity blockEntity = level.getBlockEntity(pos);
				if (!(blockEntity instanceof RedStringContainerBlockEntity<?> containerBlockEntity)) {
					return;
				}
				Binding binding = updateBinding(level, containerBlockEntity);
				if (binding == null) {
					return;
				}
				BlockApiAccess<RedStringDispenserTarget> blockApiAccess = containerBlockEntity.getBlockApiAccess();
				if (blockApiAccess == null) {
					return;
				}
				RedStringDispenserTarget dispenser = blockApiAccess.find(binding.blockState());
				if (dispenser != null) {
					dispenser.triggerDispense();
				}
			}
		}
	}

	@Override
	public RedStringContainerBlockEntity<?> newBlockEntity(BlockPos pos, BlockState state) {
		return XplatAbstractions.instance().newRedStringContainer(BotaniaBlockEntities.RED_STRINGED_DISPENSER, pos, state);
	}

	@Override
	protected boolean isValidTarget(RedStringBlockEntity redStringBlockEntity, Level level,
			BlockPos targetPos, BlockState targetState, @Nullable BlockEntity targetEntity) {
		return redStringBlockEntity instanceof RedStringContainerBlockEntity<?> containerBlockEntity
				&& containerBlockEntity.hasBlockApiAt(targetPos, targetState);
	}

	@Override
	public BlockApiAccess<RedStringDispenserTarget> provideLookup(Level level, BlockPos pos) {
		return level instanceof ServerLevel serverLevel
				? RedStringDispenserTarget.LOOKUP.createCache(serverLevel, pos)
				: RedStringDispenserTarget.LOOKUP.wrapUncached(level, pos);
	}
}
