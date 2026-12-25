/*
 * This class is distributed as part of the Botania Mod.
 * Get the Source Code in github:
 * https://github.com/Vazkii/Botania
 *
 * Botania is Open Source and distributed under the
 * Botania License: http://botaniamod.net/license.php
 */

package org.violetmoon.botania.common.entity.capabilities;

import java.util.List;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.Level;

import org.violetmoon.botania.api.block.capabilities.Paintable;
import org.violetmoon.botania.api.entity.SparkEntity;
import org.violetmoon.botania.api.internal.ManaBurst;
import org.violetmoon.botania.network.clientbound.PaintslingerLensEntityEffectPacket;
import org.violetmoon.botania.xplat.XplatAbstractions;

import it.unimi.dsi.fastutil.ints.IntList;

public record SparkPaintable(SparkEntity spark) implements Paintable {
	public static final int COST = 24;

	@Override
	public boolean applyColor(List<DyeColor> intendedColors, ManaBurst manaBurst) {
		Entity entity = spark.entity();
		if (!entity.isAlive() || intendedColors.isEmpty()) {
			return false;
		}

		Level level = entity.level();
		DyeColor newNetwork = Paintable.getColorToApply(intendedColors, level);
		if (spark.getNetwork() == newNetwork) {
			return false;
		}

		XplatAbstractions.INSTANCE.sendToNear(level, entity.blockPosition(),
				new PaintslingerLensEntityEffectPacket(newNetwork, IntList.of(entity.getId())));
		spark.setNetwork(newNetwork);
		manaBurst.setMana(manaBurst.getMana() - COST);
		return manaBurst.getMana() <= 0;
	}
}
