/*
 * This class is distributed as part of the Botania Mod.
 * Get the Source Code in github:
 * https://github.com/Vazkii/Botania
 *
 * Botania is Open Source and distributed under the
 * Botania License: http://botaniamod.net/license.php
 */

package org.violetmoon.botania.api.block.entity;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.level.ItemLike;

import org.violetmoon.botania.api.BotaniaAPI;

public record IslandType(ItemLike item, int modulatedDelay, SoundEvent changeSound) {

	public static final ResourceLocation DEFAULT_ID = BotaniaAPI.botaniaRL("grass");

	public ResourceLocation islandModel() {
		return BotaniaAPI.instance().getIslandTypeRegistry().getKey(this).withPrefix("block/islands/");
	}
}
