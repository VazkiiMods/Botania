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
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;

import org.violetmoon.botania.api.BotaniaAPI;
import org.violetmoon.botania.common.block.BotaniaBlocks;
import org.violetmoon.botania.common.block.entity.BotaniaBlockEntities;
import org.violetmoon.botania.common.block.entity.redstring.RedStringBlockEntity;
import org.violetmoon.botania.common.handler.BotaniaSounds;

import org.jetbrains.annotations.Nullable;

public class RedStringInterceptorBlock extends TrackingRedStringBlock {

	public static final BooleanProperty POWERED = BlockStateProperties.POWERED;

	public RedStringInterceptorBlock(BlockBehaviour.Properties properties) {
		super(properties, true);
		registerDefaultState(defaultBlockState().setValue(POWERED, false));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder);
		builder.add(POWERED);
	}

	public static InteractionResult onInteract(Player player, Level level, InteractionHand hand, BlockHitResult hit) {
		boolean did = false;
		BlockPos pos = hit.getBlockPos();
		for (RedStringBlockEntity candidate : BotaniaBlocks.RED_STRINGED_INTERCEPTOR.getTrackingCandidates(level, pos)) {
			BlockState candidateBlockState = candidate.getBlockState();
			if (!candidate.isRemoved()
					&& candidateBlockState.getBlock() instanceof RedStringInterceptorBlock block) {
				BlockPos candidatePos = candidate.getBlockPos();
				if (pos.equals(candidate.getBinding())) {
					if (!level.isClientSide()) {
						level.setBlockAndUpdate(candidatePos,
								candidateBlockState.setValue(BlockStateProperties.POWERED, true));
						level.scheduleTick(candidatePos, block, 2);
					}
					did = true;
				}
			} else {
				BotaniaAPI.LOGGER.info("Encountered stale candidate red-stringed interceptor block entity for {} at {}",
						candidateBlockState, candidate.getBlockPos(), new IllegalStateException());
			}
		}

		if (did) {
			player.swing(hand);
			level.playSound(null, pos, BotaniaSounds.RED_STRINGED_INTERCEPTOR_CLICK, SoundSource.BLOCKS);
			return InteractionResult.SUCCESS;
		}
		return InteractionResult.PASS;
	}

	@Override
	public boolean isSignalSource(BlockState state) {
		return true;
	}

	@Override
	public int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
		return state.getValue(POWERED) ? 15 : 0;
	}

	@Override
	public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
		level.setBlockAndUpdate(pos, state.setValue(POWERED, false));
	}

	@Override
	public RedStringBlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new RedStringBlockEntity(BotaniaBlockEntities.RED_STRINGED_INTERCEPTOR, pos, state);
	}

	@Override
	protected boolean isValidTarget(RedStringBlockEntity redStringBlockEntity, Level level,
			BlockPos targetPos, BlockState targetState, @Nullable BlockEntity targetEntity) {
		return targetEntity != null;
	}
}
