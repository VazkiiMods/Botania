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
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.Nullable;

public final class BlockEntityHelper {

	/**
	 * Scans relevant chunks for the nearest block entity within range from the specified center block that matches the
	 * specified predicate.
	 * 
	 * @param level     The level.
	 * @param center    The center block position.
	 * @param radius    Maximum Euclidean distance from the center block to consider.
	 * @param predicate The predicate the block entity needs to match.
	 * @return Position of the block entity, or <code>null</code> if none was found.
	 */
	@CheckReturnValue
	public static @Nullable BlockPos getClosestMatchingBlockEntity(Level level, BlockPos center, int radius,
			Predicate<BlockEntity> predicate) {
		long minDist = Long.MAX_VALUE;
		long radiusSquared = (long) radius * radius;
		BlockPos closestPos = null;

		// POIs might be an even more efficient option for this, but there can only be one POI type per block state
		List<ChunkPos> chunkPosList = chunksOverlappingCircle(center, radius).toList();

		for (ChunkPos chunkPos : chunkPosList) {
			LevelChunk chunk = level.getChunkSource().getChunkNow(chunkPos.x, chunkPos.z);
			if (chunk != null) {
				for (Map.Entry<BlockPos, BlockEntity> entry : chunk.getBlockEntities().entrySet()) {
					BlockPos pos = entry.getKey();
					long dist = MathHelper.distSqr(center, pos);
					if (dist > minDist || dist > radiusSquared) {
						continue;
					}
					if (predicate.test(entry.getValue())) {
						minDist = dist;
						closestPos = pos;
					}
				}
			}
		}

		return closestPos;
	}

	/**
	 * Generates a stream of chunk positions that include all chunks necessary to fully cover the given square range
	 * of blocks around the specified center position.
	 * (Use this in conjunction with {@link #rangeCube(BlockPos, int)} or {@link #rangeCuboid(BlockPos, int, int)}.)
	 */
	@Contract(pure = true)
	public static Stream<ChunkPos> chunksOverlappingSquare(BlockPos center, int rangeBlocks) {
		ChunkPos start = new ChunkPos(
				SectionPos.blockToSectionCoord(center.getX() - rangeBlocks),
				SectionPos.blockToSectionCoord(center.getZ() - rangeBlocks)
		);
		ChunkPos end = new ChunkPos(
				SectionPos.blockToSectionCoord(center.getX() + rangeBlocks),
				SectionPos.blockToSectionCoord(center.getZ() + rangeBlocks)
		);
		return ChunkPos.rangeClosed(start, end);
	}

	/**
	 * Generates a stream of chunk positions that include all chunks necessary to fully cover the given circle radius of
	 * blocks around the specified center position.
	 * (Use this in conjunction with {@link #radiusSphere(BlockPos, int)}.)
	 */
	@Contract(pure = true)
	public static Stream<ChunkPos> chunksOverlappingCircle(BlockPos center, int radiusBlocks) {
		return chunksOverlappingSquare(center, radiusBlocks).filter(overlapsCircle(center, radiusBlocks));
	}

	/**
	 * This helper method defines a filter that skips any chunk positions not overlapping with a circle of blocks within
	 * the specified radius. It assumes only chunk positions returned by {@link #chunksOverlappingSquare(BlockPos, int)}
	 * with the same parameters are tested.
	 */
	@Contract(pure = true)
	private static Predicate<ChunkPos> overlapsCircle(BlockPos center, int radiusBlocks) {
		int centerX = center.getX();
		int centerZ = center.getZ();
		int centerChunkX = SectionPos.blockToSectionCoord(centerX);
		int centerChunkZ = SectionPos.blockToSectionCoord(centerZ);
		long radiusSquared = (long) radiusBlocks * radiusBlocks;

		return chunkPos -> {
			if (chunkPos.x == centerChunkX || chunkPos.z == centerChunkZ) {
				return true;
			}

			int cornerX = chunkPos.x > centerChunkX ? chunkPos.getMinBlockX() : chunkPos.getMaxBlockX();
			int cornerZ = chunkPos.z > centerChunkZ ? chunkPos.getMinBlockZ() : chunkPos.getMaxBlockZ();
			return Math.abs(cornerX - centerX) <= radiusSquared && Math.abs(cornerZ - centerZ) <= radiusSquared;
		};
	}

	/**
	 * Creates a predicate describing an axis-aligned cube of accepted block positions around a center.
	 * Its side length is (2 * range + 1).
	 */
	@Contract(pure = true)
	public static Predicate<BlockPos> rangeCube(BlockPos center, int range) {
		return rangeCuboid(center, range, range);
	}

	/**
	 * Creates a predicate describing an axis-aligned cuboid of accepted block positions around a center.
	 * Its horizontal size is (2 * rangeH + 1) and its height is (2 * rangeV + 1).
	 */
	@Contract(pure = true)
	public static Predicate<BlockPos> rangeCuboid(BlockPos center, int rangeH, int rangeV) {
		BlockPos immutableCenter = center.immutable();
		return pos -> Math.abs(immutableCenter.getX() - pos.getX()) <= rangeH
				&& Math.abs(immutableCenter.getY() - pos.getY()) <= rangeV
				&& Math.abs(immutableCenter.getZ() - pos.getZ()) <= rangeH;
	}

	/**
	 * Creates a predicate describing a sphere with a given radius of accepted block positions around a center.
	 * (Radius is defined based on the block's center position, for both the center block and the position to test.)
	 */
	@Contract(pure = true)
	public static Predicate<BlockPos> radiusSphere(BlockPos center, int radius) {
		BlockPos immutableCenter = center.immutable();
		long radiusSq = (long) radius * radius;
		return pos -> MathHelper.distSqr(immutableCenter, pos) <= radiusSq;
	}

	/**
	 * Generates a stream of results based on the block entities in a given list of relevant chunks.
	 * (Results can be the block entities themselves, but don't have to be.)
	 *
	 * @param level               The level.
	 * @param relevantChunks      Stream of relevant chunks. (Unloaded and partially generated chunks will be ignored.)
	 * @param positionPredicate   Predicate to test the validity of a given block position.
	 * @param blockEntitySelector Selector function that tests a given block entity and returns a non-null value to be
	 *                            included in the output stream. The selector should return <code>null</code> for block
	 *                            entities to be skipped.
	 * @return Stream of the non-null output values generated by the selector function for positions of block entities
	 *         accepted by the position predicate.
	 * @param <T> The type of output values to be included in the stream.
	 *            (not necessarily extending {@link BlockEntity})
	 */
	@CheckReturnValue
	public static <T> Stream<T> scanChunkBlockEntities(Level level, Stream<ChunkPos> relevantChunks,
			Predicate<? super BlockPos> positionPredicate,
			Function<? super BlockEntity, @Nullable T> blockEntitySelector) {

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
