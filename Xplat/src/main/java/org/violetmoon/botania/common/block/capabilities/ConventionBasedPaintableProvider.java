/*
 * This class is distributed as part of the Botania Mod.
 * Get the Source Code in github:
 * https://github.com/Vazkii/Botania
 *
 * Botania is Open Source and distributed under the
 * Botania License: http://botaniamod.net/license.php
 */

package org.violetmoon.botania.common.block.capabilities;

import java.util.Map;

import net.minecraft.core.BlockPos;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import org.violetmoon.botania.api.block.capabilities.Paintable;
import org.violetmoon.botania.common.handler.PaintableBlocksManager;
import org.violetmoon.botania.common.lib.BotaniaTags;

import org.jetbrains.annotations.Nullable;

public class ConventionBasedPaintableProvider {

	public static @Nullable Paintable providePaintable(Level level, BlockPos pos, BlockState state) {
		if (state.hasBlockEntity() && !state.is(BotaniaTags.Blocks.PAINTSLINGER_ALLOW_BLOCK_ENTITY)) {
			return null;
		}
		if (state.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF)
				&& state.hasProperty(BlockStateProperties.CHEST_TYPE)
				&& state.hasProperty(BlockStateProperties.BED_PART)) {
			// TODO: add support for connected blocks
			return null;
		}
		Map<@Nullable DyeColor, Block> colorMap = PaintableBlocksManager.findBlockSet(state.getBlock());
		return new BlockAdjacencyPaintable(level, pos, state.getBlock(), colorMap);
	}
}
