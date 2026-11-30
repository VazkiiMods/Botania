/*
 * This class is distributed as part of the Botania Mod.
 * Get the Source Code in github:
 * https://github.com/Vazkii/Botania
 *
 * Botania is Open Source and distributed under the
 * Botania License: http://botaniamod.net/license.php
 */

package org.violetmoon.botania.common.block.flower;

import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;

import org.violetmoon.botania.api.block.entity.SpecialFlowerBlockEntity;
import org.violetmoon.botania.api.block.state.BotaniaStateProperties;
import org.violetmoon.botania.common.component.BotaniaDataComponents;

import java.util.function.Supplier;

public class SlowGeneratingFlowerWithCooldownBlock extends SlowGeneratingFlowerBlock {

	public SlowGeneratingFlowerWithCooldownBlock(Holder<MobEffect> stewEffect,
			int stewDuration, Properties props,
			Supplier<BlockEntityType<? extends SpecialFlowerBlockEntity>> blockEntityType) {
		super(stewEffect, stewDuration, props, blockEntityType);
		registerDefaultState(defaultBlockState()
				.setValue(BotaniaStateProperties.ON_COOLDOWN, false));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder);
		builder.add(BotaniaStateProperties.ON_COOLDOWN);
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		return super.getStateForPlacement(context)
				.setValue(BotaniaStateProperties.ON_COOLDOWN,
						context.getItemInHand().has(BotaniaDataComponents.COOLDOWN));
	}

}
