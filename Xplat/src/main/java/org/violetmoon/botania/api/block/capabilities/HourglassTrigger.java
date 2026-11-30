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
import net.minecraft.world.level.block.entity.BlockEntity;

import org.violetmoon.botania.api.capability.BlockApiNoContext;

import static org.violetmoon.botania.api.BotaniaAPI.botaniaRL;

/**
 * A block with this capability will receive a custom callback when a Hovering
 * Hourglass adjacent to the block turns.
 */
public interface HourglassTrigger {

	ResourceLocation ID = botaniaRL("hourglass_trigger");
	BlockApiNoContext<HourglassTrigger> LOOKUP = new BlockApiNoContext<>(ID, HourglassTrigger.class);

	void onTriggeredByHourglass(BlockEntity hourglass);

}
