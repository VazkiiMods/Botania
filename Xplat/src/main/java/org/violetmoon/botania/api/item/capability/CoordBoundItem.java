/*
 * This class is distributed as part of the Botania Mod.
 * Get the Source Code in github:
 * https://github.com/Vazkii/Botania
 *
 * Botania is Open Source and distributed under the
 * Botania License: http://botaniamod.net/license.php
 */
package org.violetmoon.botania.api.item.capability;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;

import org.violetmoon.botania.api.capability.ItemApiWithContext;

import org.jetbrains.annotations.Nullable;

import static org.violetmoon.botania.api.BotaniaAPI.botaniaRL;

/**
 * Items with this capability can be bound to a position.
 * That position is highlighted when the item is being held
 *
 * @see org.violetmoon.botania.api.block.entity.Bound
 */
public interface CoordBoundItem {

	ResourceLocation ID = botaniaRL("coord_bound_item");
	ItemApiWithContext<CoordBoundItem, Level> LOOKUP = new ItemApiWithContext<>(ID, CoordBoundItem.class, Level.class);

	@Nullable
	BlockPos getBinding();

}
