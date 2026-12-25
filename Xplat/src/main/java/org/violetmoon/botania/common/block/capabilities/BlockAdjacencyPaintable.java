/*
 * This class is distributed as part of the Botania Mod.
 * Get the Source Code in github:
 * https://github.com/Vazkii/Botania
 *
 * Botania is Open Source and distributed under the
 * Botania License: http://botaniamod.net/license.php
 */

package org.violetmoon.botania.common.block.capabilities;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

import org.violetmoon.botania.api.BotaniaAPI;
import org.violetmoon.botania.api.block.capabilities.Paintable;
import org.violetmoon.botania.api.internal.ManaBurst;
import org.violetmoon.botania.network.clientbound.PaintslingerLensBlockEffectPacket;
import org.violetmoon.botania.xplat.XplatAbstractions;

import it.unimi.dsi.fastutil.objects.ObjectIntPair;
import it.unimi.dsi.fastutil.objects.Reference2ReferenceOpenHashMap;
import it.unimi.dsi.fastutil.objects.ReferenceReferencePair;
import org.jetbrains.annotations.Nullable;

/**
 * A paintable block that gets painted along with every adjacent block in range of the same type. (Incomplete color maps
 * are supported, undyeing is not.)
 * <p>
 * This capability supports painting up to {@link #MAX_NUM_BLOCKS}, with each point of available mana being one possible
 * block conversion. However, search range is limited by one step for every {@link #MANA_PER_STEP} points of mana.
 */
public final class BlockAdjacencyPaintable implements Paintable {
	/**
	 * Maximum number of blocks a painting operation can possibly apply to.
	 */
	public static final int MAX_NUM_BLOCKS = 1000;
	/**
	 * How much mana is required to increase the search range (maximum BFS tree depth) by another block.
	 */
	public static final int MANA_PER_STEP = 25;

	/**
	 * Keeps track of which combinations of block entity type changes we already warned about so we don't spam the log.
	 */
	private static final Set<ReferenceReferencePair<BlockEntityType<?>, BlockEntityType<?>>> ALREADY_WARNED = new HashSet<>();

	private final Level level;
	private final BlockPos hitPos;
	private final Block hitBlock;
	private final Map<@Nullable DyeColor, Block> colorMap;

	public BlockAdjacencyPaintable(Level level, BlockPos hitPos, Block hitBlock, Map<@Nullable DyeColor, Block> colorMap) {
		this.level = level;
		this.hitPos = hitPos;
		this.hitBlock = hitBlock;
		this.colorMap = colorMap;
	}

	@Override
	public boolean applyColor(List<DyeColor> intendedColors, ManaBurst manaBurst) {
		List<DyeColor> possibleColors = Paintable.narrowDownList(intendedColors, colorMap.keySet());
		if (possibleColors.isEmpty()
				// don't bother repainting blocks to their current color
				|| possibleColors.size() == 1 && colorMap.get(possibleColors.getFirst()) == hitBlock) {
			return true;
		}

		Projectile entity = manaBurst.entity();
		if (!entity.mayInteract(level, hitPos)) {
			return true;
		}

		List<BlockPos> coordsToPaint = new ArrayList<>();
		Queue<ObjectIntPair<BlockPos>> coordsToCheck = new ArrayDeque<>();
		Set<BlockPos> checkedCoords = new HashSet<>();
		coordsToCheck.add(ObjectIntPair.of(hitPos, 0));
		checkedCoords.add(hitPos);

		int maxNumBlocks = Math.min(manaBurst.getMana(), MAX_NUM_BLOCKS);
		int maxDist = manaBurst.getMana() / MANA_PER_STEP;
		while (!coordsToCheck.isEmpty() && coordsToPaint.size() < maxNumBlocks) {
			ObjectIntPair<BlockPos> remove = coordsToCheck.remove();
			BlockPos coords = remove.first();
			int dist = remove.secondInt();
			coordsToPaint.add(coords);

			if (dist >= maxDist) {
				continue;
			}
			for (Direction dir : Direction.values()) {
				BlockPos candidatePos = coords.relative(dir);
				if (checkedCoords.add(candidatePos)
						// TODO: handle big mana burst potentially accessing positions outside loaded chunks
						&& level.getBlockState(candidatePos).is(hitBlock)
						&& entity.mayInteract(level, candidatePos)) {
					coordsToCheck.add(ObjectIntPair.of(candidatePos, dist + 1));
				}
			}
		}

		Map<DyeColor, List<BlockPos>> paintedCoords = new Reference2ReferenceOpenHashMap<>(possibleColors.size());
		for (BlockPos coords : coordsToPaint) {
			DyeColor placeColor = Paintable.getColorToApply(possibleColors, level);
			BlockState stateThere = level.getBlockState(coords);

			Block newBlock = colorMap.get(placeColor);
			if (!stateThere.is(newBlock)) {
				// we are changing the block type, which will most likely get the BE deleted
				BlockEntity oldBlockEntity = stateThere.hasBlockEntity() ? level.getBlockEntity(coords) : null;
				CompoundTag data = oldBlockEntity != null ? oldBlockEntity.saveWithoutMetadata(level.registryAccess()) : null;
				BlockState newState = newBlock.withPropertiesOf(stateThere);
				if (level.setBlockAndUpdate(coords, newState)) {
					if (newState.hasBlockEntity() && data != null) {
						restoreBlockEntityData(coords, stateThere, oldBlockEntity.getType(), newState, data);
					} else if (newState.hasBlockEntity() || data != null) {
						warnBlockEntityInconsistency(coords, oldBlockEntity, stateThere, newState);
					}
					paintedCoords.computeIfAbsent(
							placeColor,
							color -> new ArrayList<>(coordsToPaint.size() / possibleColors.size())
					).add(coords);
				}
			}
		}

		for (var group : paintedCoords.entrySet()) {
			// TODO: should probably reduce to nearby blocks per player
			XplatAbstractions.INSTANCE.sendToNear(
					level, hitPos, new PaintslingerLensBlockEffectPacket(group.getKey(), group.getValue())
			);
		}
		return true;
	}

	private void warnBlockEntityInconsistency(BlockPos coords, @Nullable BlockEntity oldBlockEntity, BlockState stateThere,
			BlockState newState) {
		BlockEntity newBlockEntity = level.getBlockEntity(coords);
		BlockEntityType<?> oldType = oldBlockEntity != null ? oldBlockEntity.getType() : null;
		BlockEntityType<?> newType = newBlockEntity != null ? newBlockEntity.getType() : null;
		ReferenceReferencePair<BlockEntityType<?>, BlockEntityType<?>> pair = ReferenceReferencePair.of(oldType, newType);
		if (ALREADY_WARNED.add(pair)) {
			//noinspection DataFlowIssue
			BotaniaAPI.LOGGER.warn(
					"Paintslinger caused unexpected change of block entity presence at {} from {} (for {}) to {} (for {}){}",
					coords, BlockEntityType.getKey(oldType), stateThere, BlockEntityType.getKey(newType), newState,
					oldBlockEntity != null ? " - DATA LOSS MAY HAVE OCCURRED!" : ""
			);
		}
	}

	private void restoreBlockEntityData(BlockPos pos, BlockState oldState, BlockEntityType<?> oldType,
			BlockState newState, CompoundTag data) {
		BlockEntity newBlockEntity = level.getBlockEntity(pos);
		if (newBlockEntity == null) {
			return;
		}
		BlockEntityType<?> newType = newBlockEntity.getType();
		if (oldType != newType) {
			ReferenceReferencePair<BlockEntityType<?>, BlockEntityType<?>> pair = ReferenceReferencePair.of(oldType, newType);
			if (ALREADY_WARNED.add(pair)) {
				BotaniaAPI.LOGGER.warn(
						"Paintslinger caused block entity type at {} to change from {} (for {}) to {} (for {}) - DATA LOSS MAY HAVE OCCURRED!",
						pos,
						BlockEntityType.getKey(oldType), oldState,
						BlockEntityType.getKey(newType), newState
				);
			}
		}
		newBlockEntity.loadWithComponents(data, level.registryAccess());
	}

}
