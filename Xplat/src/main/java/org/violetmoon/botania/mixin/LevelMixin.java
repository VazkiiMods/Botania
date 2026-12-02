/*
 * This class is distributed as part of the Botania Mod.
 * Get the Source Code in github:
 * https://github.com/Vazkii/Botania
 *
 * Botania is Open Source and distributed under the
 * Botania License: http://botaniamod.net/license.php
 */

package org.violetmoon.botania.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

import org.violetmoon.botania.common.block.redstring.RedStringBlock;
import org.violetmoon.botania.common.block.redstring.RedStringComparatorBlock;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Level.class)
public class LevelMixin {
	@Unique
	private boolean botania_updatingRedString;

	@SuppressWarnings("DataFlowIssue")
	@Inject(method = "updateNeighbourForOutputSignal", at = @At("HEAD"))
	void updateRedstringComparators(BlockPos pos, Block block, CallbackInfo ci) {
		// making doubly sure we don't accidentally cause an endless cascade of update calls
		if (!botania_updatingRedString && !(block instanceof RedStringBlock)) {
			try {
				//noinspection UnusedAssignment
				botania_updatingRedString = true;
				RedStringComparatorBlock.updateForSource((Level) (Object) this, pos);
			} finally {
				botania_updatingRedString = false;
			}
		}
	}
}
