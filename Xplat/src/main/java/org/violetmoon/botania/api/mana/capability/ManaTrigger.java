/*
 * This class is distributed as part of the Botania Mod.
 * Get the Source Code in github:
 * https://github.com/Vazkii/Botania
 *
 * Botania is Open Source and distributed under the
 * Botania License: http://botaniamod.net/license.php
 */
package org.violetmoon.botania.api.mana.capability;

import net.minecraft.resources.ResourceLocation;

import org.violetmoon.botania.api.capability.BlockApiNoContext;
import org.violetmoon.botania.api.internal.ManaBurst;

import static org.violetmoon.botania.api.BotaniaAPI.botaniaRL;

/**
 * A Block or Block Entity with this capability will receive a callback when a burst
 * collides with it.
 */
public interface ManaTrigger {

	ResourceLocation ID = botaniaRL("mana_trigger");
	BlockApiNoContext<ManaTrigger> LOOKUP = new BlockApiNoContext<>(ID, ManaTrigger.class);

	void onBurstCollision(ManaBurst burst);

}
