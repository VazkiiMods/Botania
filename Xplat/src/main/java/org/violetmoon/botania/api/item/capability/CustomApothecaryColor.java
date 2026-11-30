/*
 * This class is distributed as part of the Botania Mod.
 * Get the Source Code in github:
 * https://github.com/Vazkii/Botania
 *
 * Botania is Open Source and distributed under the
 * Botania License: http://botaniamod.net/license.php
 */
package org.violetmoon.botania.api.item.capability;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import org.violetmoon.botania.api.capability.ItemApiNoContext;

import static org.violetmoon.botania.api.BotaniaAPI.botaniaRL;

/**
 * An Item that has this capability can have a special particle color when in the Petal Apothecary.
 */
public interface CustomApothecaryColor {

	ResourceLocation ID = botaniaRL("custom_apothecary_color");
	ItemApiNoContext<CustomApothecaryColor> LOOKUP = new ItemApiNoContext<>(ID, CustomApothecaryColor.class);

	int getParticleColor(ItemStack stack);

}
