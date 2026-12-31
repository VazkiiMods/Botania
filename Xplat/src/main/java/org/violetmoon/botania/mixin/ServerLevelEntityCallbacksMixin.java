/*
 * This class is distributed as part of the Botania Mod.
 * Get the Source Code in github:
 * https://github.com/Vazkii/Botania
 *
 * Botania is Open Source and distributed under the
 * Botania License: http://botaniamod.net/license.php
 */
package org.violetmoon.botania.mixin;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.violetmoon.botania.api.internal.WakeHandler;

/**
 * (CLAUDE) Reports entities that appear in or move to a chunk section, so block entities don't have to search for them.
 */
@Mixin(targets = "net.minecraft.server.level.ServerLevel$EntityCallbacks")
public class ServerLevelEntityCallbacksMixin {
	@Inject(at = @At("TAIL"), method = "onTrackingStart(Lnet/minecraft/world/entity/Entity;)V")
	private void botania_onTrackingStart(Entity entity, CallbackInfo ci) {
		botania_notify(entity);
	}

	@Inject(at = @At("TAIL"), method = "onSectionChange(Lnet/minecraft/world/entity/Entity;)V")
	private void botania_onSectionChange(Entity entity, CallbackInfo ci) {
		botania_notify(entity);
	}

	@Unique
	private void botania_notify(Entity entity) {
		WakeHandler handler = WakeHandler.get(entity.level());
		if (handler != null) {
			handler.entityEntered(entity);
		}
	}
}
