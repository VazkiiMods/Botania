/*
 * This class is distributed as part of the Botania Mod.
 * Get the Source Code in github:
 * https://github.com/Vazkii/Botania
 *
 * Botania is Open Source and distributed under the
 * Botania License: http://botaniamod.net/license.php
 */

package org.violetmoon.botania.common.capabilities;

import org.violetmoon.botania.api.capability.registration.ApiIdRegistration;
import org.violetmoon.botania.api.capability.registration.ApiProviderRegistration;

/**
 * Central entry point for Botania's own common capability API registration logic.
 *
 * @see org.violetmoon.botania.client.BotaniaClientCapabilities
 */
public final class BotaniaCapabilities {

	/**
	 * Defines the capability/API types. Should be called before Botania or any add-on attempts to use these.
	 *
	 * @implNote On NeoForge this happens during the highest priority RegisterCapabilitiesEvent.
	 */
	public static void registerCapabilityTypes(ApiIdRegistration registration) {
		ItemCapabilities.registerLookups(registration);
		BlockCapabilities.registerLookups(registration);
		EntityCapabilities.registerLookups(registration);
	}

	/**
	 * Registers regular capability providers, i.e. anything with a fixed set of target objects.
	 */
	public static void registerCapabilityProviders(ApiProviderRegistration registration) {
		ItemCapabilities.registerProviders(registration);
		BlockCapabilities.registerProviders(registration);
		EntityCapabilities.registerProviders(registration);
	}

	/**
	 * Registers "fallback" capability providers, i.e. anything where we can't define the exact set of target objects,
	 * e.g. because we don't know them or add-ons might register more specific providers we don't want to affect.
	 *
	 * @implNote On NeoForge this happens during the lowest priority RegisterCapabilitiesEvent,
	 *           while on Fabric this is implemented using the various registerFallback methods.
	 */
	public static void registerCapabilityFallbackProviders(ApiProviderRegistration registration) {
		ItemCapabilities.registerFallbackProviders(registration);
		BlockCapabilities.registerFallbackProviders(registration);
	}

	private BotaniaCapabilities() {}
}
