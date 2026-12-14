/*
 * This class is distributed as part of the Botania Mod.
 * Get the Source Code in github:
 * https://github.com/Vazkii/Botania
 *
 * Botania is Open Source and distributed under the
 * Botania License: http://botaniamod.net/license.php
 */
package org.violetmoon.botania.common.handler;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;

import org.violetmoon.botania.api.BotaniaAPI;
import org.violetmoon.botania.mixin.AbstractFurnaceBlockEntityAccessor;
import org.violetmoon.botania.xplat.XplatAbstractions;

public class FurnaceHandler {
	public static boolean canSmeltRecipe(AbstractFurnaceBlockEntity furnace, RecipeHolder<?> recipeHolder) {
		var items = ((AbstractFurnaceBlockEntityAccessor) furnace).botania_getItems();
		return XplatAbstractions.INSTANCE.canFurnaceBurn(furnace, recipeHolder, items, furnace.getMaxStackSize());
	}

	public static boolean canSmelt(AbstractFurnaceBlockEntity furnace) {
		ItemStack furnaceItem = furnace.getItem(0);
		if (furnaceItem.isEmpty() || furnace.getLevel() == null) {
			return false;
		}
		try {
			var qc = ((AbstractFurnaceBlockEntityAccessor) furnace).botania_getQuickCheck();
			var currentRecipe = qc.getRecipeFor(new SingleRecipeInput(furnaceItem), furnace.getLevel());
			return currentRecipe.isPresent() && FurnaceHandler.canSmeltRecipe(furnace, currentRecipe.get());
		} catch (Throwable t) {
			BotaniaAPI.LOGGER.error("Failed to determine if furnace TE can smelt", t);
			return false;
		}
	}
}
