/*
 * This class is distributed as part of the Botania Mod.
 * Get the Source Code in github:
 * https://github.com/Vazkii/Botania
 *
 * Botania is Open Source and distributed under the
 * Botania License: http://botaniamod.net/license.php
 */
package org.violetmoon.botania.common.item.lens;

import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

import org.violetmoon.botania.api.block.capabilities.Paintable;
import org.violetmoon.botania.api.internal.ManaBurst;
import org.violetmoon.botania.common.helper.ColorHelper;
import org.violetmoon.botania.common.lib.BotaniaTags;

public class PaintslingerLens extends Lens {

	@Override
	public boolean collideBurst(ManaBurst burst, HitResult pos, boolean isManaBlock, boolean shouldKill, ItemStack stack) {
		Entity entity = burst.entity();
		boolean isRainbowLens = LensItem.isLensRainbow(stack);
		DyeColor lensColor = LensItem.getLensColor(stack);
		Level level = entity.level();
		if (level.isClientSide() || burst.isFake()) {
			return shouldKill;
		}

		List<DyeColor> possibleColors = isRainbowLens
				? ColorHelper.supportedColors().toList()
				: lensColor != null ? List.of(lensColor) : List.of();
		if (pos instanceof BlockHitResult blockHitResult) {
			BlockPos blockPos = blockHitResult.getBlockPos();
			BlockState state = level.getBlockState(blockPos);
			if (state.is(BotaniaTags.Blocks.PAINTSLINGER_EXCLUDED)) {
				return true;
			}
			Direction side = blockHitResult.getDirection();
			Paintable paintableBlock = Paintable.BLOCK_LOOKUP.find(level, blockPos, state, null, side);
			if (paintableBlock != null && paintableBlock.applyColor(possibleColors, burst)) {
				return true;
			}
		} else if (pos instanceof EntityHitResult entityHitResult) {
			Entity collidedWith = entityHitResult.getEntity();
			if (collidedWith.isAlive()) {
				// TODO: Is there a point to maybe dyeing dying things?
				Paintable paintableEntity = Paintable.ENTITY_LOOKUP.find(entityHitResult.getEntity());
				if (paintableEntity != null && paintableEntity.applyColor(possibleColors, burst)) {
					return true;
				}
			}
		}

		return shouldKill;
	}

}
