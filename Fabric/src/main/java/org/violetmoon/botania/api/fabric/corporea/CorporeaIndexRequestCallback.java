/*
 * This class is distributed as part of the Botania Mod.
 * Get the Source Code in github:
 * https://github.com/Vazkii/Botania
 *
 * Botania is Open Source and distributed under the
 * Botania License: http://botaniamod.net/license.php
 */
package org.violetmoon.botania.api.fabric.corporea;

import net.minecraft.server.level.ServerPlayer;

import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.EventFactory;

import org.violetmoon.botania.api.corporea.CorporeaRequestMatcher;
import org.violetmoon.botania.api.corporea.CorporeaSpark;

/**
 * CorporeaIndexRequestEvent is fired when a player attempts to request an item from a corporea index.
 */
public interface CorporeaIndexRequestCallback {
	Event<CorporeaIndexRequestCallback> EVENT = EventFactory.createArrayBacked(CorporeaIndexRequestCallback.class,
			listeners -> (pl, req, count, spark) -> {
				for (CorporeaIndexRequestCallback listener : listeners) {
					if (listener.onIndexRequest(pl, req, count, spark)) {
						return true;
					}
				}
				return false;
			});

	/**
	 * @return {@code true} to cancel the request
	 */
	boolean onIndexRequest(ServerPlayer requester, CorporeaRequestMatcher request, int requestCount, CorporeaSpark indexSpark);
}
