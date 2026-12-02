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

import org.violetmoon.botania.api.capability.BlockApiAccess;

public interface SecondaryLookupProvider<T> {
	BlockApiAccess<T> provideLookup(Level level, BlockPos pos);
}
