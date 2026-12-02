/*
 * This class is distributed as part of the Botania Mod.
 * Get the Source Code in github:
 * https://github.com/Vazkii/Botania
 *
 * Botania is Open Source and distributed under the
 * Botania License: http://botaniamod.net/license.php
 */

package org.violetmoon.botania.fabric.block.entity;

import java.util.EnumMap;
import java.util.Iterator;

import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

import net.fabricmc.fabric.api.lookup.v1.block.BlockApiCache;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
import net.fabricmc.fabric.api.transfer.v1.storage.base.SidedStorageBlockEntity;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;

import org.violetmoon.botania.common.block.entity.redstring.RedStringBlockEntity;
import org.violetmoon.botania.common.block.entity.redstring.RedStringContainerBlockEntity;

import org.jetbrains.annotations.Nullable;

public class FabricRedStringContainerBlockEntity extends RedStringContainerBlockEntity<Storage<ItemVariant>>
		implements SidedStorageBlockEntity {
	private final RedStringContainerStorage storage = new RedStringContainerStorage(null);
	private final EnumMap<Direction, RedStringContainerStorage> directionalStorages = Util.make(
			new EnumMap<>(Direction.class),
			map -> {
				for (Direction side : Direction.values()) {
					map.put(side, new RedStringContainerStorage(side));
				}
			}
	);

	public FabricRedStringContainerBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState blockState) {
		super(type, pos, blockState);
	}

	@Override
	protected ContainerLookup<Storage<ItemVariant>> makeContainerSupplier(Level level, BlockPos pos) {
		if (level instanceof ServerLevel serverLevel) {
			return BlockApiCache.create(ItemStorage.SIDED, serverLevel, pos)::find;
		} else {
			return dir -> level.isLoaded(pos) ? ItemStorage.SIDED.find(level, pos, dir) : null;
		}
	}

	@Nullable
	public static Storage<ItemVariant> getStorage(RedStringBlockEntity container, @Nullable Direction direction) {
		if (container instanceof FabricRedStringContainerBlockEntity containerBlockEntity) {
			return containerBlockEntity.getItemStorage(direction);
		}
		return null;
	}

	@Override
	public Storage<ItemVariant> getItemStorage(@Nullable Direction side) {
		return side == null ? storage : directionalStorages.get(side);
	}

	private class RedStringContainerStorage implements Storage<ItemVariant> {

		private final @Nullable Direction side;

		public RedStringContainerStorage(@Nullable Direction side) {
			this.side = side;
		}

		private Storage<ItemVariant> getStorage() {
			Storage<ItemVariant> storage = getBoundContainer(side);
			return storage != null ? storage : Storage.empty();
		}

		@Override
		public long insert(ItemVariant resource, long maxAmount, TransactionContext transaction) {
			return getStorage().insert(resource, maxAmount, transaction);
		}

		@Override
		public long extract(ItemVariant resource, long maxAmount, TransactionContext transaction) {
			return getStorage().extract(resource, maxAmount, transaction);
		}

		@Override
		public Iterator<StorageView<ItemVariant>> iterator() {
			return getStorage().iterator();
		}

		@Override
		public Iterator<StorageView<ItemVariant>> nonEmptyIterator() {
			return getStorage().nonEmptyIterator();
		}

		@Override
		public Iterable<StorageView<ItemVariant>> nonEmptyViews() {
			return getStorage().nonEmptyViews();
		}

		@Override
		public long getVersion() {
			return getStorage().getVersion() + ((long) FabricRedStringContainerBlockEntity.this.getVersion() << 24);
		}
	}
}
