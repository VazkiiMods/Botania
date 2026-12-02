/*
 * This class is distributed as part of the Botania Mod.
 * Get the Source Code in github:
 * https://github.com/Vazkii/Botania
 *
 * Botania is Open Source and distributed under the
 * Botania License: http://botaniamod.net/license.php
 */

package org.violetmoon.botania.neoforge.block.entity;

import java.util.EnumMap;

import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.wrapper.EmptyItemHandler;

import org.violetmoon.botania.common.block.entity.redstring.RedStringBlockEntity;
import org.violetmoon.botania.common.block.entity.redstring.RedStringContainerBlockEntity;
import org.violetmoon.botania.neoforge.block.capabilities.SidedBlockCapabilityCache;

import org.jetbrains.annotations.Nullable;

public class NeoForgeRedStringContainerBlockEntity extends RedStringContainerBlockEntity<IItemHandler> {
	private final RedStringContainerItemHandler itemHandler = new RedStringContainerItemHandler(null);
	private final EnumMap<Direction, RedStringContainerItemHandler> sidedItemHandlers = Util.make(
			new EnumMap<>(Direction.class),
			map -> {
				for (Direction side : Direction.values()) {
					map.put(side, new RedStringContainerItemHandler(side));
				}
			}
	);

	public NeoForgeRedStringContainerBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState blockState) {
		super(type, pos, blockState);
	}

	@Override
	protected ContainerLookup<IItemHandler> makeContainerSupplier(Level level, BlockPos pos) {
		if (level instanceof ServerLevel serverLevel) {
			return SidedBlockCapabilityCache.create(Capabilities.ItemHandler.BLOCK, serverLevel, pos)::getCapability;
		} else {
			return dir -> level.isLoaded(pos) ? level.getCapability(Capabilities.ItemHandler.BLOCK, pos, dir) : null;
		}
	}

	public static @Nullable IItemHandler getItemHandler(RedStringBlockEntity be, @Nullable Direction side) {
		if (be instanceof NeoForgeRedStringContainerBlockEntity containerBlockEntity) {
			return containerBlockEntity.getItemHandler(side);
		}
		return null;
	}

	private IItemHandler getItemHandler(@Nullable Direction side) {
		return side == null ? itemHandler : sidedItemHandlers.get(side);
	}

	private class RedStringContainerItemHandler implements IItemHandler {

		private final @Nullable Direction side;

		public RedStringContainerItemHandler(@Nullable Direction side) {
			this.side = side;
		}

		private IItemHandler getItemHandler() {
			IItemHandler itemHandler = getBoundContainer(side);
			return itemHandler != null ? itemHandler : EmptyItemHandler.INSTANCE;
		}

		@Override
		public int getSlots() {
			return getItemHandler().getSlots();
		}

		@Override
		public ItemStack getStackInSlot(int slot) {
			return getItemHandler().getStackInSlot(slot);
		}

		@Override
		public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
			return getItemHandler().insertItem(slot, stack, simulate);
		}

		@Override
		public ItemStack extractItem(int slot, int amount, boolean simulate) {
			return getItemHandler().extractItem(slot, amount, simulate);
		}

		@Override
		public int getSlotLimit(int slot) {
			return getItemHandler().getSlotLimit(slot);
		}

		@Override
		public boolean isItemValid(int slot, ItemStack stack) {
			return getItemHandler().isItemValid(slot, stack);
		}
	}
}
