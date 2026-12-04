/*
 * This class is distributed as part of the Botania Mod.
 * Get the Source Code in github:
 * https://github.com/Vazkii/Botania
 *
 * Botania is Open Source and distributed under the
 * Botania License: http://botaniamod.net/license.php
 */

package org.violetmoon.botania.common.helper;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;

import org.violetmoon.botania.api.item.capability.BlockProvider;

import org.jetbrains.annotations.Nullable;

public class BlockProviderHelper {
	public static BlockProvider asBlockProvider(ItemStack stack, Player player) {
		return new ItemStackBlockProvider(stack, player);
	}

	public static BlockProvider asInfiniteBlockProvider(ItemStack stack) {
		return new InfiniteItemStackBlockProvider(stack);
	}

	private record ItemStackBlockProvider(ItemStack stack, Player player) implements BlockProvider {

		@Override
		public boolean provideBlock(Block block, boolean doIt) {
			final boolean canDo = !stack.isEmpty() && stack.is(block.asItem());
			if (canDo && doIt) {
				stack.consume(1, player);
			}
			return canDo;
		}

		@Override
		public int getBlockCount(Block block) {
			if (!stack.is(block.asItem())) {
				return 0;
			}
			return player.hasInfiniteMaterials() ? -1 : stack.getCount();
		}

		@Nullable
		@Override
		public Block getProvidedBlock() {
			return stack.getItem() instanceof BlockItem blockItem ? blockItem.getBlock() : null;
		}
	}

	private record InfiniteItemStackBlockProvider(ItemStack stack) implements BlockProvider {

		private InfiniteItemStackBlockProvider(ItemStack stack) {
			this.stack = stack.copy();
		}

		@Override
		public boolean provideBlock(Block block, boolean doIt) {
			return stack.is(block.asItem());
		}

		@Override
		public int getBlockCount(Block block) {
			return stack.is(block.asItem()) ? -1 : 0;
		}

		@Nullable
		@Override
		public Block getProvidedBlock() {
			return stack.getItem() instanceof BlockItem blockItem ? blockItem.getBlock() : null;
		}
	}
}
