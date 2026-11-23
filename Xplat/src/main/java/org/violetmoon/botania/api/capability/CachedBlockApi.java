/*
 * This class is distributed as part of the Botania Mod.
 * Get the Source Code in github:
 * https://github.com/Vazkii/Botania
 *
 * Botania is Open Source and distributed under the
 * Botania License: http://botaniamod.net/license.php
 */

package org.violetmoon.botania.api.capability;

import net.minecraft.world.level.block.state.BlockState;

import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.Nullable;

/**
 * Cache for a block capability.
 */
@ApiStatus.NonExtendable
public interface CachedBlockApi<A> {
	/**
	 * Attempt to find the potentially cached capability.
	 */
	@Nullable
	default A find() {
		return find(null);
	}

	/**
	 * Attempt to find the potentially cached capability.
	 * An already known block state can be provided for potential lookup optimizations, if available.
	 */
	@Nullable
	A find(@Nullable BlockState state);
}
