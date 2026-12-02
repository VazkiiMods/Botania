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
import net.minecraft.world.level.block.state.BlockState;

import org.violetmoon.botania.api.block.capabilities.RedStringDispenserTarget;

/**
 * Red string trigger logic for dispensers, droppers, and crafters.
 */
public record VanillaRedStringDispenserTarget(Level level, BlockPos pos, BlockState state) implements RedStringDispenserTarget {
	@Override
	public void triggerDispense() {
		level.scheduleTick(pos, state.getBlock(), 4);
	}
}
