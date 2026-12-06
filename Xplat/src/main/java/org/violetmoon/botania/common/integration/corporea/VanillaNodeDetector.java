/*
 * This class is distributed as part of the Botania Mod.
 * Get the Source Code in github:
 * https://github.com/Vazkii/Botania
 *
 * Botania is Open Source and distributed under the
 * Botania License: http://botaniamod.net/license.php
 */
package org.violetmoon.botania.common.integration.corporea;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.Container;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.WorldlyContainerHolder;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import org.violetmoon.botania.api.corporea.CorporeaNode;
import org.violetmoon.botania.api.corporea.CorporeaNodeDetector;
import org.violetmoon.botania.api.corporea.CorporeaSpark;
import org.violetmoon.botania.common.impl.corporea.SidedVanillaCorporeaNode;
import org.violetmoon.botania.common.impl.corporea.VanillaCorporeaNode;

import org.jetbrains.annotations.Nullable;

public class VanillaNodeDetector implements CorporeaNodeDetector {
	@Override
	public @Nullable CorporeaNode getNode(Level level, CorporeaSpark spark) {
		BlockPos blockPos = spark.getAttachPos();
		BlockState blockState = level.getBlockState(blockPos);
		Container container = getBlockContainer(level, blockPos, blockState);

		if (container instanceof WorldlyContainer worldlyContainer) {
			return new SidedVanillaCorporeaNode(level, spark.getAttachPos(), spark, worldlyContainer, Direction.UP);
		} else if (container != null) {
			return new VanillaCorporeaNode(level, spark.getAttachPos(), spark, container);
		}
		return null;
	}

	// [VanillaCopy] HopperBlockEntity::getBlockContainer
	private static @Nullable Container getBlockContainer(Level level, BlockPos pos, BlockState state) {
		Block block = state.getBlock();
		if (block instanceof WorldlyContainerHolder containerBlock) {
			return containerBlock.getContainer(state, level, pos);
		}
		if (state.hasBlockEntity() && level.getBlockEntity(pos) instanceof Container container) {
			if (container instanceof ChestBlockEntity && block instanceof ChestBlock chestBlock) {
				return ChestBlock.getContainer(chestBlock, state, level, pos, true);
			}
			return container;
		}
		return null;
	}
}
