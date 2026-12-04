/*
 * This class is distributed as part of the Botania Mod.
 * Get the Source Code in github:
 * https://github.com/Vazkii/Botania
 *
 * Botania is Open Source and distributed under the
 * Botania License: http://botaniamod.net/license.php
 */
package org.violetmoon.botania.api.block.capabilities;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import org.violetmoon.botania.api.capability.BlockApiWithContext;

import static org.violetmoon.botania.api.BotaniaAPI.botaniaRL;

/**
 * A BlockEntity that implements this can be bound to another block
 * via the Wand of the Forest.
 */
public interface WandBindable {

	ResourceLocation ID = botaniaRL("wand_bindable");
	BlockApiWithContext<WandBindable, Direction> LOOKUP =
			new BlockApiWithContext<>(ID, WandBindable.class, Direction.class);

	/**
	 * Return true if the Wand can select this tile.
	 */
	default boolean canSelect(Player player, ItemStack wand, Direction side) {
		return true;
	}

	/**
	 * Call to bind the TileEntity to where the player clicked. Return true to deselect
	 * the TileEntity for another bind or false case the TileEntity should stay selected.
	 */
	boolean bindTo(Player player, ItemStack wand, BlockPos pos, Direction side);

}
