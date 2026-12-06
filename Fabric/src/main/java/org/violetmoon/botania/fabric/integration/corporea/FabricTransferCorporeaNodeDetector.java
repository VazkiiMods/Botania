/*
 * This class is distributed as part of the Botania Mod.
 * Get the Source Code in github:
 * https://github.com/Vazkii/Botania
 *
 * Botania is Open Source and distributed under the
 * Botania License: http://botaniamod.net/license.php
 */

package org.violetmoon.botania.fabric.integration.corporea;

import java.util.function.Function;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import net.fabricmc.fabric.api.lookup.v1.block.BlockApiCache;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;

import org.violetmoon.botania.api.corporea.CorporeaNode;
import org.violetmoon.botania.api.corporea.CorporeaNodeDetector;
import org.violetmoon.botania.api.corporea.CorporeaSpark;

import org.jetbrains.annotations.Nullable;

public class FabricTransferCorporeaNodeDetector implements CorporeaNodeDetector {
	@Override
	public @Nullable CorporeaNode getNode(Level level, CorporeaSpark spark) {
		var lookup = getLookup(level, spark);
		Storage<ItemVariant> inv = lookup.apply(Direction.UP);
		if (inv != null && inv.supportsExtraction()) {
			return new FabricTransferCorporeaNode(level, spark.getAttachPos(), inv, spark);
		}
		return null;
	}

	private Function<@Nullable Direction, @Nullable Storage<ItemVariant>> getLookup(Level level, CorporeaSpark spark) {
		BlockPos pos = spark.getAttachPos();
		if (spark.canCacheNodeLookups() && level instanceof ServerLevel serverLevel) {
			@SuppressWarnings("unchecked")
			var cachedLookup = (BlockApiCache<Storage<ItemVariant>, Direction>) spark.getNodeLookupCache(this);
			if (cachedLookup == null || !cachedLookup.getPos().equals(pos)) {
				cachedLookup = BlockApiCache.create(ItemStorage.SIDED, serverLevel, pos);
				spark.setNodeLookupCache(this, cachedLookup);
			}
			return cachedLookup::find;
		}

		BlockState blockState = level.getBlockState(pos);
		BlockEntity blockEntity = blockState.hasBlockEntity() ? level.getBlockEntity(pos) : null;
		return side -> ItemStorage.SIDED.find(level, pos, blockState, blockEntity, side);
	}
}
