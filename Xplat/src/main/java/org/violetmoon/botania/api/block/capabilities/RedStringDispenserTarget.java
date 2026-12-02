/*
 * This class is distributed as part of the Botania Mod.
 * Get the Source Code in github:
 * https://github.com/Vazkii/Botania
 *
 * Botania is Open Source and distributed under the
 * Botania License: http://botaniamod.net/license.php
 */

package org.violetmoon.botania.api.block.capabilities;

import net.minecraft.resources.ResourceLocation;

import org.violetmoon.botania.api.capability.BlockApiNoContext;

import static org.violetmoon.botania.api.BotaniaAPI.botaniaRL;

/**
 * A block with this capability can be bound to and triggered by a red stringed dispenser.
 */
public interface RedStringDispenserTarget {
	ResourceLocation ID = botaniaRL("red_string_dispenser_target");
	BlockApiNoContext<RedStringDispenserTarget> LOOKUP = new BlockApiNoContext<>(ID, RedStringDispenserTarget.class);

	void triggerDispense();
}
