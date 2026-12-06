/*
 * This class is distributed as part of the Botania Mod.
 * Get the Source Code in github:
 * https://github.com/Vazkii/Botania
 *
 * Botania is Open Source and distributed under the
 * Botania License: http://botaniamod.net/license.php
 */

package org.violetmoon.botania.neoforge.integration.corporea;

import java.util.function.Function;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandler;

import org.violetmoon.botania.api.corporea.CorporeaNode;
import org.violetmoon.botania.api.corporea.CorporeaNodeDetector;
import org.violetmoon.botania.api.corporea.CorporeaSpark;
import org.violetmoon.botania.neoforge.block.capabilities.SidedBlockCapabilityCache;

import org.jetbrains.annotations.Nullable;

public class NeoForgeCapCorporeaNodeDetector implements CorporeaNodeDetector {
	@Override
	public @Nullable CorporeaNode getNode(Level level, CorporeaSpark spark) {
		var lookup = getLookup(level, spark);
		IItemHandler inv = getInventory(lookup);
		if (inv != null) {
			return new NeoForgeCapCorporeaNode(level, spark.getAttachPos(), inv, spark);
		}
		return null;
	}

	private Function<@Nullable Direction, @Nullable IItemHandler> getLookup(Level level, CorporeaSpark spark) {
		BlockPos pos = spark.getAttachPos();
		if (spark.canCacheNodeLookups() && level instanceof ServerLevel serverLevel) {
			@SuppressWarnings("unchecked")
			var cachedLookup = (SidedBlockCapabilityCache<IItemHandler>) spark.getNodeLookupCache(this);
			if (cachedLookup == null || !cachedLookup.pos().equals(pos)) {
				cachedLookup = SidedBlockCapabilityCache.create(Capabilities.ItemHandler.BLOCK, serverLevel, pos);
				spark.setNodeLookupCache(this, cachedLookup);
			}
			return cachedLookup::getCapability;
		}

		BlockState blockState = level.getBlockState(pos);
		BlockEntity blockEntity = blockState.hasBlockEntity() ? level.getBlockEntity(pos) : null;
		return side -> level.getCapability(Capabilities.ItemHandler.BLOCK, pos, blockState, blockEntity, side);
	}

	private static @Nullable IItemHandler getInventory(Function<@Nullable Direction, @Nullable IItemHandler> lookup) {
		var storageUp = lookup.apply(Direction.UP);
		return storageUp == null ? lookup.apply(null) : storageUp;
	}
}
