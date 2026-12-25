/*
 * This class is distributed as part of the Botania Mod.
 * Get the Source Code in github:
 * https://github.com/Vazkii/Botania
 *
 * Botania is Open Source and distributed under the
 * Botania License: http://botaniamod.net/license.php
 */

package org.violetmoon.botania.common.entity.capabilities;

import java.util.Comparator;
import java.util.List;
import java.util.Map;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

import org.violetmoon.botania.api.block.capabilities.Paintable;
import org.violetmoon.botania.api.internal.ManaBurst;
import org.violetmoon.botania.network.clientbound.PaintslingerLensEntityEffectPacket;
import org.violetmoon.botania.xplat.XplatAbstractions;

import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.ints.IntList;
import it.unimi.dsi.fastutil.objects.Reference2ReferenceOpenHashMap;
import org.jetbrains.annotations.Nullable;

public abstract class NearbySameColorEntityPaintable<T extends Entity> implements Paintable {
	private final T hitEntity;
	private final int manaRangeFactor;
	private final int manaPerEntity;

	protected NearbySameColorEntityPaintable(T hitEntity, int manaRangeFactor, int manaPerEntity) {
		this.hitEntity = hitEntity;
		this.manaRangeFactor = manaRangeFactor;
		this.manaPerEntity = manaPerEntity;
	}

	// supported entities might not currently have a color (e.g. shulkers)
	protected abstract @Nullable DyeColor getColor(T entity);

	// we currently don't support undyeing via paintslinger, but the nullable color leaves open that option for later
	protected abstract boolean applyColor(T entity, @Nullable DyeColor color);

	@Override
	public boolean applyColor(List<DyeColor> intendedColors, ManaBurst manaBurst) {
		DyeColor currentColor = getColor(hitEntity);
		if (intendedColors.isEmpty()
				// for some baffling reason lists are allowed to throw NPE rather than return false for contains(null)
				|| currentColor != null && intendedColors.size() == 1 && intendedColors.contains(currentColor)) {
			return false;
		}

		@SuppressWarnings("unchecked")
		EntityType<T> type = (EntityType<T>) hitEntity.getType();
		Level level = hitEntity.level();
		double range = (double) manaBurst.getMana() / manaRangeFactor;
		AABB checkAabb = hitEntity.getBoundingBox().inflate(range);
		// should include the entity that was originally hit:
		List<T> entities = level.getEntities(type, checkAabb,
				entity -> entity.isAlive() && getColor(entity) == currentColor);
		entities.sort(Comparator.comparing(hitEntity::distanceToSqr));
		int maxNumEntities = Math.min(1000, manaBurst.getMana() / manaPerEntity);
		Map<DyeColor, IntList> painted = new Reference2ReferenceOpenHashMap<>(intendedColors.size());
		int numPainted = 0;
		for (T entity : entities) {
			DyeColor paintColor = Paintable.getColorToApply(intendedColors, level);
			if (applyColor(entity, paintColor)) {
				painted.computeIfAbsent(
						paintColor,
						color -> new IntArrayList(entities.size() / intendedColors.size())
				).add(entity.getId());
				if (numPainted++ >= maxNumEntities) {
					break;
				}
			}
		}
		for (var group : painted.entrySet()) {
			// TODO: should probably reduce to tracked entities per player
			XplatAbstractions.INSTANCE.sendToNear(
					level, BlockPos.containing(hitEntity.position()),
					new PaintslingerLensEntityEffectPacket(group.getKey(), group.getValue())
			);
		}

		manaBurst.setMana(manaBurst.getMana() - manaPerEntity * painted.size());
		return true;
	}
}
