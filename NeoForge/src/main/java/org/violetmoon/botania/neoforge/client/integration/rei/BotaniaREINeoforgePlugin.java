/*
 * This class is distributed as part of the Botania Mod.
 * Get the Source Code in github:
 * https://github.com/Vazkii/Botania
 *
 * Botania is Open Source and distributed under the
 * Botania License: http://botaniamod.net/license.php
 */

package org.violetmoon.botania.neoforge.client.integration.rei;

import org.violetmoon.botania.client.integration.rei.BotaniaREIPlugin;

import me.shedaniel.rei.forge.REIPluginClient;

/*
 * For some reason REI requires two different ways to register its plugins for (Neo)Forge and Fabric, respectively.
 * The annotation used here is not available as dummy in the Fabric version, so we can't just apply it in Xplat.
 */
@REIPluginClient
public class BotaniaREINeoforgePlugin extends BotaniaREIPlugin {
}
