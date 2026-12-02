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
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

import org.violetmoon.botania.common.block.entity.BotaniaBlockEntities;
import org.violetmoon.botania.common.block.entity.redstring.RedStringBlockEntity;
import org.violetmoon.botania.common.block.entity.redstring.RedStringContainerBlockEntity;
import org.violetmoon.botania.xplat.XplatAbstractions;

import org.jetbrains.annotations.Nullable;

public class RedStringContainerBlock extends RedStringBlock {

	public RedStringContainerBlock(BlockBehaviour.Properties properties) {
		super(properties);
	}

	@Override
	public RedStringContainerBlockEntity<?> newBlockEntity(BlockPos pos, BlockState state) {
		return XplatAbstractions.instance().newRedStringContainer(BotaniaBlockEntities.RED_STRINGED_CONTAINER, pos, state);
	}

	@Override
	protected boolean isValidTarget(RedStringBlockEntity redStringBlockEntity, Level level,
			BlockPos targetPos, BlockState targetState, @Nullable BlockEntity targetEntity) {
		return redStringBlockEntity instanceof RedStringContainerBlockEntity<?> containerBlockEntity
				&& containerBlockEntity.isBindableContainer(targetPos);
	}
}
