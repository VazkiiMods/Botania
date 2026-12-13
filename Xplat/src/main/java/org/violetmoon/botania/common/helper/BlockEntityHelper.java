/*
 * This class is distributed as part of the Botania Mod.
 * Get the Source Code in github:
 * https://github.com/Vazkii/Botania
 *
 * Botania is Open Source and distributed under the
 * Botania License: http://botaniamod.net/license.php
 */

package org.violetmoon.botania.common.helper;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Stream;

import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;

import org.jetbrains.annotations.CheckReturnValue;
import org.jetbrains.annotations.Nullable;

public final class BlockEntityHelper {

	/**
	 * Scans relevant chunks for the nearest block entity within range from the specified center block that matches the
	 * specified predicate.
	 * 
	 * @param level                The level.
	 * @param center               The center block position.
	 * @param rangeLimit           Maximum Euclidean distance from the center block to consider.
	 * @param blockEntityPredicate The predicate the block entity needs to match.
	 * @return Position of the block entity, or <code>null</code> if none was found.
	 */
	@Nullable
	public static BlockPos getClosestMatchingBlockEntity(Level level, BlockPos center,
			int rangeLimit, Predicate<BlockEntity> blockEntityPredicate) {
		long minDist = Long.MAX_VALUE;
		long limitSquared = (long) rangeLimit * rangeLimit;
		BlockPos closestPos = null;

		// POIs might be an even more efficient option for this, but there can only be one POI type per block state
		List<ChunkPos> chunkPosList = chunksAroundBlock(center, rangeLimit).toList();

		for (ChunkPos chunkPos : chunkPosList) {
			LevelChunk chunk = level.getChunkSource().getChunkNow(chunkPos.x, chunkPos.z);
			if (chunk != null) {
				for (Map.Entry<BlockPos, BlockEntity> entry : chunk.getBlockEntities().entrySet()) {
					BlockPos pos = entry.getKey();
					long dist = MathHelper.distSqr(center, pos);
					if (dist > minDist || dist > limitSquared) {
						continue;
					}
					if (blockEntityPredicate.test(entry.getValue())) {
						minDist = dist;
						closestPos = pos;
					}
				}
			}
		}

		return closestPos;
	}

	/**
	 * Generates a stream of chunk positions that include all chunks necessary to fully the given square range around
	 * the specified center position.
	 */
	@CheckReturnValue
	public static Stream<ChunkPos> chunksAroundBlock(BlockPos center, int range) {
		ChunkPos start = new ChunkPos(
				SectionPos.blockToSectionCoord(center.getX() - range),
				SectionPos.blockToSectionCoord(center.getZ() - range)
		);
		ChunkPos end = new ChunkPos(
				SectionPos.blockToSectionCoord(center.getX() + range),
				SectionPos.blockToSectionCoord(center.getZ() + range)
		);
		return ChunkPos.rangeClosed(start, end);
	}

	/**
	 * Creates a predicate describing an axis-aligned cube of accepted block positions around a center.
	 * Its side length is (2 * range + 1).
	 */
	@CheckReturnValue
	public static Predicate<BlockPos> rangeCube(BlockPos center, int range) {
		return rangeCuboid(center, range, range);
	}

	/**
	 * Creates a predicate describing an axis-aligned cuboid of accepted block positions around a center.
	 * Its horizontal size is (2 * rangeH + 1) and its height is (2 * rangeV + 1).
	 */
	@CheckReturnValue
	public static Predicate<BlockPos> rangeCuboid(BlockPos center, int rangeH, int rangeV) {
		return pos -> Math.abs(center.getX() - pos.getX()) <= rangeH
				&& Math.abs(center.getY() - pos.getY()) <= rangeV
				&& Math.abs(center.getZ() - pos.getZ()) <= rangeH;
	}

	/**
	 * Creates a predicate describing a sphere with a given radius of accepted block positions around a center.
	 * (Radius is defined based on the block's center position, for both the center block and the position to test.)
	 */
	@CheckReturnValue
	public static Predicate<BlockPos> radiusSphere(BlockPos center, int radius) {
		return pos -> MathHelper.distSqr(center, pos) <= (long) radius * radius;
	}

	/**
	 * Generates a stream of results based on the block entities in a given list of relevant chunks.
	 * (Results can be the block entities themselves, but don't have to be.)
	 *
	 * @param level               The level.
	 * @param relevantChunks      A stream of relevant chunks, e.g. from {@link #chunksAroundBlock(BlockPos, int)}.
	 *                            (Unloaded and partially generated chunks will be ignored.)
	 * @param positionPredicate   A predicate to test the validity of a given block position.
	 * @param blockEntitySelector A selector function that tests a given block entity and returns a non-null value to be
	 *                            included in the output stream. The selector should return <code>null</code> for block
	 *                            entities to be skipped.
	 * @return a stream of the non-null output values generated by the selector function for positions of block entities
	 *         accepted by the position predicate.
	 * @param <T> The type of output values to be included in the stream. (not necessarily extending
	 *            {@link BlockEntity})
	 */
	@CheckReturnValue
	public static <T> Stream<T> scanChunkBlockEntities(Level level, Stream<ChunkPos> relevantChunks,
			Predicate<? super BlockPos> positionPredicate, Function<? super BlockEntity, @Nullable T> blockEntitySelector) {

		return relevantChunks
				.flatMap(chunkPos -> {
					LevelChunk chunk = level.getChunkSource().getChunkNow(chunkPos.x, chunkPos.z);
					return chunk != null
							? chunk.getBlockEntities().values().stream()
									.filter(blockEntity -> positionPredicate.test(blockEntity.getBlockPos()))
									.map(blockEntitySelector)
									.filter(Objects::nonNull)
							: Stream.empty();
				});
	}
}
