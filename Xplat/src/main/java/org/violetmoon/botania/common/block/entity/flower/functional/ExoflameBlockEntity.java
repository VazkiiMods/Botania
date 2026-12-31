/*
 * This class is distributed as part of the Botania Mod.
 * Get the Source Code in github:
 * https://github.com/Vazkii/Botania
 *
 * Botania is Open Source and distributed under the
 * Botania License: http://botaniamod.net/license.php
 */
package org.violetmoon.botania.common.block.entity.flower.functional;

import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;

import org.violetmoon.botania.api.block.capabilities.ExoflameHeatable;
import org.violetmoon.botania.api.block.entity.FunctionalFlowerBlockEntity;
import org.violetmoon.botania.api.block.entity.RadiusDescriptor;
import org.violetmoon.botania.api.capability.CachedBlockApi;
import org.violetmoon.botania.api.internal.WakeHandler;
import org.violetmoon.botania.common.block.entity.BotaniaBlockEntities;
import org.violetmoon.botania.common.helper.BlockEntityHelper;

import it.unimi.dsi.fastutil.objects.Object2ReferenceOpenHashMap;
import it.unimi.dsi.fastutil.objects.ReferenceArrayList;
import org.jetbrains.annotations.Nullable;
import org.jetbrains.annotations.UnknownNullability;

public class ExoflameBlockEntity extends FunctionalFlowerBlockEntity {
	private static final int RANGE = 5;
	private static final int RANGE_Y = 2;
	public static final int MAX_MANA = 300;
	private static final int CACHE_UPDATE_INTERVAL = 19;

	/**
	 * Cached access to the relevant ExoflameHeatables. We incrementally update this cache in regular intervals, or when
	 * a cached position becomes invalid, or if the flower is planted on a spoofer and the binding changes.
	 * As a result, newly added furnaces might not receive a boost for up to {@link #CACHE_UPDATE_INTERVAL} ticks.
	 */
	private final Map<BlockPos, CachedBlockApi<ExoflameHeatable>> cachedHeatables = new Object2ReferenceOpenHashMap<>();
	private @Nullable BlockPos cachedPosition;
	private @UnknownNullability Predicate<BlockPos> posPredicate;

	public ExoflameBlockEntity(BlockPos pos, BlockState state) {
		super(BotaniaBlockEntities.EXOFLAME, pos, state);
	}

	@Override
	protected boolean isIdle(WakeHandler.Conditions conditions) {
		return getMana() <= 0;
	}

	@Override
	public void tickFlower() {
		super.tickFlower();

		if (getMana() <= 0 || !(level instanceof ServerLevel serverLevel)) {
			return;
		}

		List<ExoflameHeatable> heatables = getHeatables(serverLevel, getEffectivePos());

		// randomize to roughly balance boosts in case we don't have enough mana for everything
		Collections.shuffle(heatables);

		for (ExoflameHeatable heatable : heatables) {
			int consumedMana = heatable.applyBoost(this, this::shouldHeatableUpdate, getMana());
			if (consumedMana > 0) {
				addMana(-Math.min(consumedMana, getMana()));
			}

			if (getMana() <= 0) {
				break;
			}
		}
	}

	private List<ExoflameHeatable> getHeatables(ServerLevel serverLevel, BlockPos effectivePos) {
		boolean posChanged = !effectivePos.equals(cachedPosition);
		if (posChanged) {
			cachedPosition = effectivePos;
			posPredicate = BlockEntityHelper.rangeCuboid(effectivePos, RANGE, RANGE_Y);
		}

		int cacheSize = cachedHeatables.size();
		List<ExoflameHeatable> resultList = new ReferenceArrayList<>(cacheSize);
		Iterator<CachedBlockApi<ExoflameHeatable>> iterator = cachedHeatables.values().iterator();
		while (iterator.hasNext()) {
			CachedBlockApi<ExoflameHeatable> cache = iterator.next();
			if (posChanged && !posPredicate.test(cache.getPos())) {
				// effective position changed and this cached position is now outside the flower's range
				iterator.remove();
				continue;
			}
			ExoflameHeatable heatable = cache.find();
			if (heatable == null) {
				// a cached position no longer contains a valid target, we'll need to update the cache
				iterator.remove();
			} else {
				resultList.add(heatable);
			}
		}

		if (posChanged || cachedHeatables.size() != cacheSize
				|| shouldTick(serverLevel.getGameTime(), CACHE_UPDATE_INTERVAL)) {
			BlockEntityHelper.scanChunkBlockEntities(
					serverLevel,
					BlockEntityHelper.chunksOverlappingSquare(effectivePos, RANGE),
					this::isValidUncachedPosition,
					blockEntity -> {
						ExoflameHeatable exoflameHeatable = ExoflameHeatable.LOOKUP.find(blockEntity);
						if (exoflameHeatable != null) {
							// found a target position that is not cached yet
							BlockPos pos = blockEntity.getBlockPos();
							cachedHeatables.put(pos, ExoflameHeatable.LOOKUP.createCache(serverLevel, pos));
						}
						return exoflameHeatable;
					}
			).forEach(resultList::add);
		}

		return resultList;
	}

	private boolean isValidUncachedPosition(BlockPos pos) {
		return posPredicate.test(pos) && !cachedHeatables.containsKey(pos);
	}

	private boolean shouldHeatableUpdate(int interval) {
		return shouldTick(level.getGameTime(), interval);
	}

	@Override
	public RadiusDescriptor getRadius() {
		return RadiusDescriptor.Rectangle.square(getEffectivePos(), RANGE);
	}

	@Override
	public int getMaxMana() {
		return MAX_MANA;
	}

	@Override
	public int getColor() {
		return 0x661600;
	}

}
