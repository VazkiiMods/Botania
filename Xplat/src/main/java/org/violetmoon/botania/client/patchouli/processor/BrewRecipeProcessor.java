/*
 * This class is distributed as part of the Botania Mod.
 * Get the Source Code in github:
 * https://github.com/Vazkii/Botania
 *
 * Botania is Open Source and distributed under the
 * Botania License: http://botaniamod.net/license.php
 */
package org.violetmoon.botania.client.patchouli.processor;

import java.util.Arrays;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import org.violetmoon.botania.api.recipe.BotanicalBreweryRecipe;
import org.violetmoon.botania.client.patchouli.PatchouliUtils;
import org.violetmoon.botania.common.crafting.BotaniaRecipeTypes;
import org.violetmoon.botania.common.item.BotaniaItems;

import vazkii.patchouli.api.IComponentProcessor;
import vazkii.patchouli.api.IVariable;
import vazkii.patchouli.api.IVariableProvider;

import org.jetbrains.annotations.Nullable;

public class BrewRecipeProcessor implements IComponentProcessor {
	@Nullable
	private BotanicalBreweryRecipe recipe;

	@Override
	public void setup(Level level, IVariableProvider variables) {
		ResourceLocation id = ResourceLocation.parse(variables.get("recipe", level.registryAccess()).asString());
		this.recipe = PatchouliUtils.getRecipe(level, BotaniaRecipeTypes.BREW_TYPE, id);
	}

	@Nullable
	@Override
	public IVariable process(Level level, String key) {
		if (recipe == null) {
			if (key.equals("is_offset")) {
				return IVariable.wrap(false, level.registryAccess());
			}
			return null;
		}
		if (key.equals("heading")) {
			return IVariable.from(Component.translatable("botaniamisc.brewOf",
					Component.translatable(recipe.getBrew().getTranslationKey())), level.registryAccess());
		}
		if (key.equals("vial")) {
			return IVariable.from(recipe.getOutput(new ItemStack(BotaniaItems.MANAGLASS_VIAL)), level.registryAccess());
		}
		if (key.equals("flask")) {
			return IVariable.from(recipe.getOutput(new ItemStack(BotaniaItems.ALFGLASS_FLASK)), level.registryAccess());
		}
		if (key.startsWith("input")) {
			int requestedIndex = Integer.parseInt(key.substring(5)) - 1;
			int indexOffset = (6 - recipe.getIngredients().size()) / 2; //Center the brew ingredients
			int index = requestedIndex - indexOffset;

			return index < recipe.getIngredients().size() && index >= 0
					? IVariable.wrapList(
							Arrays.stream(recipe.getIngredients().get(index).getItems())
									.map(o -> IVariable.from(o, level.registryAccess()))
									.toList(),
							level.registryAccess())
					: null;
		}
		if (key.equals("is_offset")) {
			return IVariable.wrap(recipe.getIngredients().size() % 2 == 0, level.registryAccess());
		}
		return null;
	}
}
