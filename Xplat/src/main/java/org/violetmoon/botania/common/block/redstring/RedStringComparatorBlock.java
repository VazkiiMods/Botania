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
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

import org.violetmoon.botania.api.BotaniaAPI;
import org.violetmoon.botania.common.block.BotaniaBlocks;
import org.violetmoon.botania.common.block.entity.BotaniaBlockEntities;
import org.violetmoon.botania.common.block.entity.redstring.RedStringBlockEntity;

import org.jetbrains.annotations.Nullable;

public class RedStringComparatorBlock extends TrackingRedStringBlock {
	private boolean caughtReentrantCall;
	private final ThreadLocal<Boolean> reentranceCheck = ThreadLocal.withInitial(() -> false);

	public RedStringComparatorBlock(BlockBehaviour.Properties properties) {
		super(properties, false);
	}

	/**
	 * Called from LevelMixin for {@link Level#updateNeighbourForOutputSignal(BlockPos, Block)} to replicate the
	 * comparator updates to any potentially relevant red-stringed comparators. Comparator updates happen around any
	 * red-stringed comparator blocks that <em>could></em> bind to the update source, even if it doesn't actually end up
	 * reading from it.
	 */
	public static void updateForSource(Level level, BlockPos pos) {
		for (var candidate : BotaniaBlocks.RED_STRINGED_COMPARATOR.getTrackingCandidates(level, pos)) {
			if (!candidate.isRemoved()) {
				level.updateNeighbourForOutputSignal(candidate.getBlockPos(), candidate.getBlockState().getBlock());
			} else {
				BotaniaAPI.LOGGER.info("Encountered stale candidate red-stringed comparator block entity for {} at {}",
						candidate.getBlockState(), candidate.getBlockPos(), new IllegalStateException());
			}
		}
	}

	@Override
	public boolean hasAnalogOutputSignal(BlockState state) {
		return true;
	}

	@Override
	public int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
		if (reentranceCheck.get()) {
			if (!caughtReentrantCall) {
				caughtReentrantCall = true;
				BotaniaAPI.LOGGER.warn(
						"Loop detected while determining output signal of red-stringed comparator at {} in {}. "
								+ "(No further instances of such loops will be reported during this session.)",
						pos, level.dimension(), new IllegalStateException());
			}
			return 0;
		}
		reentranceCheck.set(true);
		try {
			Binding binding = updateBindingIfInvalidOrStale(level, pos, state);
			return binding != null ? binding.blockState().getAnalogOutputSignal(level, binding.pos()) : 0;
		} finally {
			reentranceCheck.remove();
		}
	}

	@Override
	public RedStringBlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new RedStringBlockEntity(BotaniaBlockEntities.RED_STRINGED_COMPARATOR, pos, state);
	}

	@Override
	protected boolean isValidTarget(RedStringBlockEntity redStringBlockEntity, Level level,
			BlockPos targetPos, BlockState targetState, @Nullable BlockEntity targetEntity) {
		return targetState.hasAnalogOutputSignal();
	}
}
