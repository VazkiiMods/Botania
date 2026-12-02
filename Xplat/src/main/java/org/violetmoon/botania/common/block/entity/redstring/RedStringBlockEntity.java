/*
 * This class is distributed as part of the Botania Mod.
 * Get the Source Code in github:
 * https://github.com/Vazkii/Botania
 *
 * Botania is Open Source and distributed under the
 * Botania License: http://botaniamod.net/license.php
 */
package org.violetmoon.botania.common.block.entity.redstring;

import java.util.List;
import java.util.Objects;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import org.violetmoon.botania.api.block.entity.Bound;
import org.violetmoon.botania.common.block.redstring.RedStringBlock;
import org.violetmoon.botania.common.helper.MathHelper;

import org.jetbrains.annotations.Nullable;
import org.jetbrains.annotations.UnknownNullability;

public class RedStringBlockEntity extends BlockEntity implements Bound {
	private long lastBindingUpdate = -1;
	private @Nullable BlockPos binding;
	private @UnknownNullability Direction facing;
	private @Nullable List<BlockPos> bindingCandidates;
	private int version;

	public RedStringBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState blockState) {
		super(type, pos, blockState);
	}

	@Override
	public void setLevel(Level level) {
		super.setLevel(level);
		updateFacing(level, getBlockState());
	}

	@SuppressWarnings("deprecation")
	@Override
	public void setBlockState(BlockState blockState) {
		super.setBlockState(blockState);

		if (level != null) {
			updateFacing(level, blockState);
		}
	}

	protected void updateFacing(Level level, BlockState blockState) {
		RedStringBlock block = (RedStringBlock) blockState.getBlock();
		Direction newFacing = blockState.getValue(BlockStateProperties.FACING);

		if (facing != newFacing) {
			if (bindingCandidates != null) {
				block.removeMappingCandidates(level, this, bindingCandidates);
			}

			facing = newFacing;
			bindingCandidates = getBindingCandidates(getBlockPos(), facing, getRange());
			binding = null;
			lastBindingUpdate = -1;
			version++;

			block.addMappingCandidates(level, this, bindingCandidates);
		}
	}

	@Override
	public void setRemoved() {
		super.setRemoved();

		if (level != null && bindingCandidates != null) {
			RedStringBlock block = (RedStringBlock) getBlockState().getBlock();
			block.removeMappingCandidates(level, this, bindingCandidates);
		}
	}

	public int getRange() {
		return 8;
	}

	private static List<BlockPos> getBindingCandidates(BlockPos pos, Direction direction, int range) {
		final BlockPos[] positions = new BlockPos[range];

		for (int offset = 0; offset < range; offset++) {
			positions[offset] = pos.relative(direction, offset + 1);
		}

		return List.of(positions);
	}

	@Nullable
	@Override
	public BlockPos getBinding() {
		if (!isRemoved() && isBindingStale()
				&& getBlockState().getBlock() instanceof RedStringBlock redStringBlock) {
			//noinspection DataFlowIssue (isBindingStale already ensures that level != null)
			redStringBlock.updateBinding(level, this);
		}
		return binding;
	}

	@Nullable
	public BlockPos getPotentiallyStaleBinding() {
		return binding;
	}

	public boolean isBindingStale() {
		return level != null && lastBindingUpdate != level.getGameTime();
	}

	public void setBinding(@Nullable BlockPos binding) {
		if (!Objects.equals(binding, this.binding)) {
			if (binding != null) {
				BlockPos blockPos = getBlockPos();
				int newDist = MathHelper.manhattanDistance(blockPos, binding);
				if (newDist > getRange() || bindingCandidates == null || !bindingCandidates.contains(binding)) {
					throw new IllegalArgumentException(
							"Invalid binding position %s from %s".formatted(binding, blockPos));
				}
			}

			this.binding = binding;
			version++;
		}
		if (level != null) {
			// should typically not be called if there's no level, but you never know
			lastBindingUpdate = level.getGameTime();
		}
	}

	public List<BlockPos> getBindingCandidates() {
		return bindingCandidates == null ? List.of() : bindingCandidates;
	}

	public Direction getFacing() {
		return facing;
	}

	/**
	 * A value that changes when this
	 */
	public int getVersion() {
		return version;
	}
}
