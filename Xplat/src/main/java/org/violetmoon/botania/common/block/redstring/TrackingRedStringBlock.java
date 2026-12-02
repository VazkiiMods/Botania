/*
 * This class is distributed as part of the Botania Mod.
 * Get the Source Code in github:
 * https://github.com/Vazkii/Botania
 *
 * Botania is Open Source and distributed under the
 * Botania License: http://botaniamod.net/license.php
 */

package org.violetmoon.botania.common.block.redstring;

import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

import org.violetmoon.botania.common.block.entity.redstring.RedStringBlockEntity;

import it.unimi.dsi.fastutil.objects.Object2ReferenceOpenHashMap;
import org.jetbrains.annotations.Nullable;

/**
 * A red-stringed block type that maintains reverse tracking data for potentially bound positions to the corresponding
 * block entities relevant for this block type.
 */
public abstract class TrackingRedStringBlock extends RedStringBlock {
	public static final int EXPECTED_BLOCK_ENTITIES_PER_TRACKED_POSITION = 1;

	private final Map<ResourceKey<Level>, Map<BlockPos, Set<RedStringBlockEntity>>> serverTrackingData;
	@Nullable
	private final Map<ResourceKey<Level>, Map<BlockPos, Set<RedStringBlockEntity>>> clientTrackingData;

	protected TrackingRedStringBlock(Properties properties, boolean trackOnClient) {
		super(properties);
		serverTrackingData = new Object2ReferenceOpenHashMap<>();
		clientTrackingData = trackOnClient ? new Object2ReferenceOpenHashMap<>() : null;
	}

	@Nullable
	private Map<BlockPos, Set<RedStringBlockEntity>> getTrackingData(Level level, boolean createIfMissing) {
		var trackingData = level.isClientSide() ? clientTrackingData : serverTrackingData;
		if (trackingData == null) {
			return null;
		}

		return createIfMissing
				? trackingData.computeIfAbsent(level.dimension(), dimension -> new Object2ReferenceOpenHashMap<>())
				: trackingData.get(level.dimension());
	}

	@Override
	public void addMappingCandidates(Level level, RedStringBlockEntity blockEntity, List<BlockPos> bindingCandidates) {
		var trackedPositions = getTrackingData(level, true);
		if (trackedPositions == null) {
			return;
		}

		for (BlockPos candidatePos : bindingCandidates) {
			var trackedBlockEntities = trackedPositions.computeIfAbsent(candidatePos,
					pos -> Collections.newSetFromMap(new WeakHashMap<>(EXPECTED_BLOCK_ENTITIES_PER_TRACKED_POSITION))
			);
			trackedBlockEntities.add(blockEntity);
		}
	}

	@Override
	public void removeMappingCandidates(Level level, RedStringBlockEntity blockEntity,
			List<BlockPos> bindingCandidates) {
		var trackedPositions = getTrackingData(level, false);
		if (trackedPositions == null) {
			return;
		}

		for (BlockPos candidatePos : bindingCandidates) {
			var trackedBlockEntities = trackedPositions.get(candidatePos);
			if (trackedBlockEntities != null && trackedBlockEntities.remove(blockEntity)
					&& trackedBlockEntities.isEmpty()) {
				trackedPositions.remove(candidatePos);
			}
		}
	}

	/**
	 * Returns a collection of RedStringBlockEntities that might care about the specified position in that level.
	 */
	public Collection<RedStringBlockEntity> getTrackingCandidates(Level level, BlockPos pos) {
		var trackedPositions = getTrackingData(level, false);
		if (trackedPositions == null || trackedPositions.isEmpty()) {
			return List.of();
		}

		var trackedBlockEntities = trackedPositions.get(pos);
		if (trackedBlockEntities == null) {
			return List.of();
		}
		if (trackedBlockEntities.isEmpty()) {
			trackedPositions.remove(pos);
		}

		return List.copyOf(trackedBlockEntities);
	}
}
