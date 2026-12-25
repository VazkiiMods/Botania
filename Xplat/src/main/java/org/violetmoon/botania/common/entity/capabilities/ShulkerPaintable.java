/*
 * This class is distributed as part of the Botania Mod.
 * Get the Source Code in github:
 * https://github.com/Vazkii/Botania
 *
 * Botania is Open Source and distributed under the
 * Botania License: http://botaniamod.net/license.php
 */

package org.violetmoon.botania.common.entity.capabilities;

import java.util.Optional;

import net.minecraft.world.entity.monster.Shulker;
import net.minecraft.world.item.DyeColor;

import org.jetbrains.annotations.Nullable;

// B-side Shulk-Me-Not is going to have a field day with this one, right? ...right!?
public class ShulkerPaintable extends NearbySameColorEntityPaintable<Shulker> {
	public static final int MANA_RANGE_FACTOR = 32;
	public static final int MANA_PER_SHULKER = 5;

	public ShulkerPaintable(Shulker hitEntity) {
		super(hitEntity, MANA_RANGE_FACTOR, MANA_PER_SHULKER);
	}

	@Override
	protected @Nullable DyeColor getColor(Shulker entity) {
		return entity.getColor();
	}

	@Override
	protected boolean applyColor(Shulker entity, @Nullable DyeColor color) {
		entity.setVariant(Optional.ofNullable(color));
		return true;
	}
}
