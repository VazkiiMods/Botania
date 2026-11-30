/*
 * This class is distributed as part of the Botania Mod.
 * Get the Source Code in github:
 * https://github.com/Vazkii/Botania
 *
 * Botania is Open Source and distributed under the
 * Botania License: http://botaniamod.net/license.php
 */

package org.violetmoon.botania.fabric.integration.sodium;

import net.minecraft.client.renderer.texture.TextureAtlasSprite;

import net.caffeinemc.mods.sodium.api.texture.SpriteUtil;

public class SodiumFabricHelper {
	@SuppressWarnings("UnstableApiUsage")
	public static void markSpriteActive(TextureAtlasSprite sprite) {
		SpriteUtil.INSTANCE.markSpriteActive(sprite);
	}
}
