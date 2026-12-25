/*
 * This class is distributed as part of the Botania Mod.
 * Get the Source Code in github:
 * https://github.com/Vazkii/Botania
 *
 * Botania is Open Source and distributed under the
 * Botania License: http://botaniamod.net/license.php
 */

package org.violetmoon.botania.common.entity.capabilities;

import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.item.DyeColor;

import org.jetbrains.annotations.Nullable;

public class SheepPaintable extends NearbySameColorEntityPaintable<Sheep> {
	public static final int MANA_RANGE_FACTOR = 25;
	public static final int MANA_PER_SHEEP = 2;

	public SheepPaintable(Sheep hitEntity) {
		super(hitEntity, MANA_RANGE_FACTOR, MANA_PER_SHEEP);
	}

	@Override
	protected DyeColor getColor(Sheep entity) {
		return entity.getColor();
	}

	@Override
	protected boolean applyColor(Sheep entity, @Nullable DyeColor color) {
		if (color == null) {
			// can't really "undye" a sheep's coat
			return false;
		}
		entity.setColor(color);
		return true;
	}
}
