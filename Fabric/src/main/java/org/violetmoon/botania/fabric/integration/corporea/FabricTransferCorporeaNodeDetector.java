/*
 * This class is distributed as part of the Botania Mod.
 * Get the Source Code in github:
 * https://github.com/Vazkii/Botania
 *
 * Botania is Open Source and distributed under the
 * Botania License: http://botaniamod.net/license.php
 */

package org.violetmoon.botania.fabric.integration.corporea;

import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;

import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;

import org.violetmoon.botania.api.corporea.CorporeaNode;
import org.violetmoon.botania.api.corporea.CorporeaNodeDetector;
import org.violetmoon.botania.api.corporea.CorporeaSpark;

import org.jetbrains.annotations.Nullable;

public class FabricTransferCorporeaNodeDetector implements CorporeaNodeDetector {
	@Nullable
	@Override
	public CorporeaNode getNode(Level world, CorporeaSpark spark) {
		var inv = ItemStorage.SIDED.find(world, spark.getAttachPos(), Direction.UP);
		if (inv != null && inv.supportsExtraction()) {
			return new FabricTransferCorporeaNode(world, spark.getAttachPos(), inv, spark);
		}
		return null;
	}
}
