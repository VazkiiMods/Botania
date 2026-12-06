/*
 * This class is distributed as part of the Botania Mod.
 * Get the Source Code in github:
 * https://github.com/Vazkii/Botania
 *
 * Botania is Open Source and distributed under the
 * Botania License: http://botaniamod.net/license.php
 */

package org.violetmoon.botania.neoforge.block.capabilities;

import java.util.Map;
import java.util.Objects;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;

import net.neoforged.neoforge.capabilities.BlockCapability;
import net.neoforged.neoforge.capabilities.ICapabilityInvalidationListener;

import it.unimi.dsi.fastutil.objects.Reference2ReferenceOpenHashMap;
import org.jetbrains.annotations.Nullable;

/**
 * Variation of {@link net.neoforged.neoforge.capabilities.BlockCapabilityCache} for {@link BlockCapability} variants
 * with a (nullable) {@link Direction} context that can cache the lookup result for all possible side values.
 */
public class SidedBlockCapabilityCache<T> {

	/**
	 * Load factor for the cache map. A factor of 0.9 means the full set of keys (the six possible directions plus
	 * <code>null</code>) still only requires an array of length 8.
	 */
	private static final float LOAD_FACTOR = 0.9f;
	/**
	 * Expected size for the cache map. While the purpose of this class may be to cache the capability for multiple
	 * sides of the target block, some use cases might be satisfied after the first side already. This errs on the side
	 * of "reduce total memory usage" while potentially causing additional initial allocations. Once the cache "settled
	 * in", it likely doesn't cause further allocations anymore.
	 */
	private static final int EXPECTED_COUNT = 1;

	/**
	 * Creates a new cache instance and registers it to the level.
	 *
	 * @param capability the capability
	 * @param level      the level
	 * @param pos        the position
	 */
	public static <T> SidedBlockCapabilityCache<T> create(BlockCapability<T, @Nullable Direction> capability, ServerLevel level, BlockPos pos) {
		Objects.requireNonNull(capability);

		var cache = new SidedBlockCapabilityCache<>(capability, level, pos.immutable());
		level.registerCapabilityListener(cache.pos, cache.listener);
		return cache;
	}

	private final BlockCapability<T, @Nullable Direction> capability;
	private final ServerLevel level;
	private final BlockPos pos;

	private final Map<@Nullable Direction, @Nullable T> cachedCap = new Reference2ReferenceOpenHashMap<>(EXPECTED_COUNT, LOAD_FACTOR);

	private final ICapabilityInvalidationListener listener;

	private SidedBlockCapabilityCache(BlockCapability<T, @Nullable Direction> capability, ServerLevel level, BlockPos pos) {
		this.capability = capability;
		this.level = level;
		this.pos = pos;

		this.listener = () -> {
			cachedCap.clear();
			return true;
		};
	}

	public ServerLevel level() {
		return level;
	}

	public BlockPos pos() {
		return pos;
	}

	/**
	 * Gets the capability instance for the specified side, or {@code null} if the capability is not present.
	 *
	 * <p>
	 * If {@linkplain #pos() the target position} is not loaded, this method will return {@code null}.
	 */
	public @Nullable T getCapability(@Nullable Direction side) {
		if (!cachedCap.containsKey(side)) {
			if (!level.isLoaded(pos)) {
				// If the position is not loaded, return no capability for now.
				// The cache will be invalidated when the chunk is loaded.
				cachedCap.put(side, null);
			} else {
				cachedCap.put(side, level.getCapability(capability, pos, side));
			}
		}

		return cachedCap.get(side);
	}
}
