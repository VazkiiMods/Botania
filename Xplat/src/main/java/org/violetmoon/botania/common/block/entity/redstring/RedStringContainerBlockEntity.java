/*
 * This class is distributed as part of the Botania Mod.
 * Get the Source Code in github:
 * https://github.com/Vazkii/Botania
 *
 * Botania is Open Source and distributed under the
 * Botania License: http://botaniamod.net/license.php
 */

package org.violetmoon.botania.common.block.entity.redstring;

import java.util.Map;
import java.util.Objects;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

import org.violetmoon.botania.api.capability.BlockApiAccess;
import org.violetmoon.botania.common.block.redstring.SecondaryLookupProvider;

import it.unimi.dsi.fastutil.objects.Object2ReferenceOpenHashMap;
import org.jetbrains.annotations.Nullable;

public abstract class RedStringContainerBlockEntity<T> extends RedStringBlockEntity {
	private Map<BlockPos, ContainerLookup<T>> containerLookups = Map.of();

	protected RedStringContainerBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState blockState) {
		super(type, pos, blockState);
	}

	@Override
	protected void updateFacing(Level level, BlockState blockState) {
		Direction oldFacing = getFacing();
		super.updateFacing(level, blockState);
		Direction newFacing = getFacing();

		if (oldFacing != newFacing) {
			Block block = blockState.getBlock();
			var newContainerLookups = new Object2ReferenceOpenHashMap<BlockPos, ContainerLookup<T>>(getRange());
			for (BlockPos pos : getBindingCandidates()) {
				ContainerLookup<T> containerLookup = makeContainerSupplier(level, pos);
				if (block instanceof SecondaryLookupProvider<?> provider) {
					BlockApiAccess<?> blockApiAccess = provider.provideLookup(level, pos);
					newContainerLookups.put(pos, new SecondaryLookupWrapper<>(containerLookup, blockApiAccess));
				} else {
					newContainerLookups.put(pos, containerLookup);
				}
			}
			containerLookups = newContainerLookups;
		}
	}

	protected abstract ContainerLookup<T> makeContainerSupplier(Level level, BlockPos pos);

	protected @Nullable T getBoundContainer(@Nullable Direction side) {
		ContainerLookup<T> cache = containerLookups.get(getBinding());
		return cache != null ? cache.find(side) : null;
	}

	public boolean isBindableContainer(BlockPos targetPos) {
		ContainerLookup<?> lookup = containerLookups.get(targetPos);
		return lookup != null && (lookup.find(null) != null
				|| Direction.stream().map(lookup::find).anyMatch(Objects::nonNull));
	}

	public <S> @Nullable BlockApiAccess<S> getBlockApiAccess() {
		BlockPos binding = getBinding();
		return binding != null ? getBlockApiAccessAt(binding) : null;
	}

	private <S> @Nullable BlockApiAccess<S> getBlockApiAccessAt(BlockPos pos) {
		ContainerLookup<T> cache = containerLookups.get(pos);
		if (cache instanceof SecondaryLookupWrapper<?, ?>) {
			// cast is a bit sus unfortunately (and no, we can't do that in instanceof already)
			var wrapper = (SecondaryLookupWrapper<T, S>) cache;
			return wrapper.getSecondaryAccess();
		}
		return null;
	}

	public boolean hasBlockApiAt(BlockPos targetPos, BlockState targetState) {
		BlockApiAccess<?> blockApiAccess = getBlockApiAccessAt(targetPos);
		return blockApiAccess != null && blockApiAccess.find(targetState) != null;
	}

	@FunctionalInterface
	protected interface ContainerLookup<T> {
		@Nullable
		T find(@Nullable Direction side);
	}

	protected static class SecondaryLookupWrapper<T, S> implements ContainerLookup<T> {
		private final ContainerLookup<T> wrapped;
		private final BlockApiAccess<S> secondaryAccess;

		public SecondaryLookupWrapper(ContainerLookup<T> wrapped, BlockApiAccess<S> secondaryAccess) {
			this.wrapped = wrapped;
			this.secondaryAccess = secondaryAccess;
		}

		@Override
		public @Nullable T find(@Nullable Direction side) {
			return wrapped.find(side);
		}

		public BlockApiAccess<S> getSecondaryAccess() {
			return secondaryAccess;
		}
	}
}
