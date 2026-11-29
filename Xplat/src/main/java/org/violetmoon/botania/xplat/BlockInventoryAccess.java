/*
 * This class is distributed as part of the Botania Mod.
 * Get the Source Code in github:
 * https://github.com/Vazkii/Botania
 *
 * Botania is Open Source and distributed under the
 * Botania License: http://botaniamod.net/license.php
 */

package org.violetmoon.botania.xplat;

import net.minecraft.world.item.ItemStack;

import org.jetbrains.annotations.ApiStatus;

/**
 * Abstracted block API capability for interacting with inventory blocks.
 */
@ApiStatus.NonExtendable
public interface BlockInventoryAccess {
	boolean hasInventory();

	/**
	 * Attempts to insert as much of the provided stack as possible. Remainder that didn't fit is returned.
	 */
	ItemStack insert(ItemStack stack);

	/**
	 * Attempts to insert the stack as a single unit and returns whether the operation succeeded. Fails without
	 * inserting anything if the stack didn't fit in its entirety.
	 */
	boolean insertEntirely(ItemStack stack);
}
