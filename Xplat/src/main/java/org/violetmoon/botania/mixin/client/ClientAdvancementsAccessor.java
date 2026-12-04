/*
 * This class is distributed as part of the Botania Mod.
 * Get the Source Code in github:
 * https://github.com/Vazkii/Botania
 *
 * Botania is Open Source and distributed under the
 * Botania License: http://botaniamod.net/license.php
 */

package org.violetmoon.botania.mixin.client;

import vazkii.patchouli.client.base.ClientAdvancements;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ClientAdvancements.class)
public interface ClientAdvancementsAccessor {
	@Accessor("gotFirstAdvPacket")
	static void botania_setGotFirstAdvPacket(boolean gotFirstAdvPacket) {
		throw new IllegalStateException();
	}
}
