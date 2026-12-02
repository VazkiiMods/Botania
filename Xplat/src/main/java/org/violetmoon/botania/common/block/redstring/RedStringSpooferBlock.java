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
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.FlowerBlock;
import net.minecraft.world.level.block.FlowerPotBlock;
import net.minecraft.world.level.block.FungusBlock;
import net.minecraft.world.level.block.MushroomBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

import org.violetmoon.botania.api.block.entity.SpecialFlowerBlockEntity;
import org.violetmoon.botania.common.block.entity.BotaniaBlockEntities;
import org.violetmoon.botania.common.block.entity.redstring.RedStringBlockEntity;

import org.jetbrains.annotations.Nullable;

public class RedStringSpooferBlock extends RedStringBlock {

	public RedStringSpooferBlock(BlockBehaviour.Properties properties) {
		super(properties);
	}

	@Override
	public RedStringBlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new RedStringBlockEntity(BotaniaBlockEntities.RED_STRINGED_SPOOFER, pos, state);
	}

	@Override
	protected boolean isValidTarget(RedStringBlockEntity redStringBlockEntity, Level level,
			BlockPos targetPos, BlockState targetState, @Nullable BlockEntity targetEntity) {

		if (targetEntity instanceof SpecialFlowerBlockEntity
				|| targetPos.equals(redStringBlockEntity.getBlockPos().above())) {
			return false;
		}

		Block block = targetState.getBlock();
		return isValidPlant(block instanceof FlowerPotBlock flowerPot ? flowerPot.getPotted() : block);
	}

	private static boolean isValidPlant(Block block) {
		return block instanceof FlowerBlock || block instanceof MushroomBlock || block instanceof FungusBlock
				|| block instanceof DoublePlantBlock;
	}
}
