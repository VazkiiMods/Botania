/*
 * This class is distributed as part of the Botania Mod.
 * Get the Source Code in github:
 * https://github.com/Vazkii/Botania
 *
 * Botania is Open Source and distributed under the
 * Botania License: http://botaniamod.net/license.php
 */

package org.violetmoon.botania.api.capability;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

/**
 * Cache for a server-side block capability API.
 *
 * @param <A> The capability API type.
 * @apiNote Instances of this can be obtained via any Botania block capability's lookup using the createCache method.
 */
public interface CachedBlockApi<A> extends BlockApiAccess<A> {
	/**
	 * Returns the position for this cache.
	 */
	BlockPos getPos();

	/**
	 * Returns the level for this cache.
	 */
	ServerLevel getLevel();
}
