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

import org.jetbrains.annotations.Nullable;

/**
 * Access to a particular capability API of a specific block.
 *
 * @param <A> The capability API type.
 */
@FunctionalInterface
public interface BlockApiAccess<A> {
	/**
	 * Attempt to find the potentially cached capability.
	 */
	default @Nullable A find() {
		return find(null);
	}

	/**
	 * Attempt to find the potentially cached capability. An already known block state can be provided for potential
	 * lookup optimizations, if available.
	 */
	@Nullable
	A find(@Nullable BlockState state);
}
