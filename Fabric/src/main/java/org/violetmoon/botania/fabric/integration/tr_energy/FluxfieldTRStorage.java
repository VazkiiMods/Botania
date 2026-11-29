/*
 * This class is distributed as part of the Botania Mod.
 * Get the Source Code in github:
 * https://github.com/Vazkii/Botania
 *
 * Botania is Open Source and distributed under the
 * Botania License: http://botaniamod.net/license.php
 */

package org.violetmoon.botania.fabric.integration.tr_energy;

import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;

import org.violetmoon.botania.common.block.block_entity.BotaniaBlockEntities;
import org.violetmoon.botania.common.block.block_entity.mana.ManaFluxfieldBlockEntity;

import team.reborn.energy.api.EnergyStorage;
import team.reborn.energy.api.base.SimpleEnergyStorage;

public class FluxfieldTRStorage extends SimpleEnergyStorage {
	public static void register() {
		EnergyStorage.SIDED.registerForBlockEntity((be, dir) -> new FluxfieldTRStorage(be), BotaniaBlockEntities.MANA_FLUXFIELD);
	}

	public static int transferEnergyToNeighbors(Level level, BlockPos pos, int energy) {
		for (Direction e : Direction.values()) {
			BlockPos neighbor = pos.relative(e);
			if (!level.hasChunkAt(neighbor)) {
				continue;
			}

			EnergyStorage storage = EnergyStorage.SIDED.find(level, neighbor, e.getOpposite());
			if (storage != null && storage.supportsInsertion()) {
				try (Transaction transaction = Transaction.openOuter()) {
					energy -= storage.insert(energy, transaction);
					transaction.commit();
					if (energy <= 0) {
						return 0;
					}
				}
			}
		}
		return energy;
	}

	private final ManaFluxfieldBlockEntity generator;

	public FluxfieldTRStorage(ManaFluxfieldBlockEntity generator) {
		super(ManaFluxfieldBlockEntity.MAX_ENERGY, 0, 0);
		this.generator = generator;
	}

	@Override
	public long getAmount() {
		return generator.getEnergy();
	}
}
