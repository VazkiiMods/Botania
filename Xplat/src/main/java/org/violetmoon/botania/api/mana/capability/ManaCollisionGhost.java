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

import static org.violetmoon.botania.api.BotaniaAPI.botaniaRL;

/**
 * Any Block, Block Entity, or Entity with this capability has custom collision logic for bursts.
 */
public interface ManaCollisionGhost {
	ResourceLocation ID = botaniaRL("mana_ghost");
	BlockApiNoContext<ManaCollisionGhost> LOOKUP = new BlockApiNoContext<>(ID, ManaCollisionGhost.class);

	enum Behaviour {
		/**
		 * Skip all collision logic, the burst acts as if this block did not exist
		 */
		SKIP_ALL,
		/**
		 * Run all collision logic, including transferring mana, activating {@link ManaTrigger},
		 * calling Lenses, etc.
		 */
		RUN_ALL,
		/**
		 * Only transfer mana and activate {@link ManaTrigger}, do not run any other behaviour
		 * such as killing the burst and calling Lenses.
		 */
		RUN_RECEIVER_TRIGGER,
	}

	Behaviour getGhostBehaviour();

}
