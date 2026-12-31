/*
 * This class is distributed as part of the Botania Mod.
 * Get the Source Code in github:
 * https://github.com/Vazkii/Botania
 *
 * Botania is Open Source and distributed under the
 * Botania License: http://botaniamod.net/license.php
 */
package org.violetmoon.botania.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;

import org.violetmoon.botania.api.internal.WakeHandler;
import org.violetmoon.botania.common.world.SkyblockWorldEvents;
import org.violetmoon.botania.xplat.XplatAbstractions;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerLevel.class)
public class ServerLevelMixin implements WakeHandler.Holder {
	@Unique
	private final WakeHandler botania_wakeHandler = new WakeHandler();

	@Override
	public WakeHandler botania_getWakeHandler() {
		return botania_wakeHandler;
	}

	// (CLAUDE) lets block entities wait for block changes instead of repeatedly searching their surroundings;
	// the new state is already set at this point, and the method returns early for blocks that aren't points of interest
	@Inject(at = @At("HEAD"), method = "onBlockStateChange")
	private void botania_onBlockStateChange(BlockPos pos, BlockState oldState, BlockState newState, CallbackInfo ci) {
		botania_wakeHandler.blockChanged(pos);
	}

	@Inject(at = @At("RETURN"), method = "addPlayer")
	private void onEntityAdd(ServerPlayer entity, CallbackInfo ci) {
		if (XplatAbstractions.INSTANCE.gogLoaded()) {
			SkyblockWorldEvents.syncGogStatus(entity);
		}
	}
}
