/*
 * This class is distributed as part of the Botania Mod.
 * Get the Source Code in github:
 * https://github.com/Vazkii/Botania
 *
 * Botania is Open Source and distributed under the
 * Botania License: http://botaniamod.net/license.php
 */
package org.violetmoon.botania.common.block.entity.mana;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import org.violetmoon.botania.api.mana.ManaPool;
import org.violetmoon.botania.api.mana.ManaReceiver;
import org.violetmoon.botania.common.block.entity.BotaniaBlockEntities;

import org.jetbrains.annotations.UnknownNullability;

public class ManaSplitterBlockEntity extends BlockEntity implements ManaReceiver {
	public ManaSplitterBlockEntity(BlockPos pos, BlockState state) {
		super(BotaniaBlockEntities.MANA_SPLITTER, pos, state);
	}

	/**
	 * (CLAUDE) Determined on demand instead of every tick.
	 */
	private List<ManaReceiver> getValidPools() {
		if (level == null || level.isClientSide()) {
			return List.of();
		}
		List<ManaReceiver> validPools = new ArrayList<>(4);
		for (Direction dir : Direction.Plane.HORIZONTAL) {
			BlockPos pos = worldPosition.relative(dir);
			if (level.hasChunkAt(pos)) {
				var receiver = ManaReceiver.LOOKUP.find(level, pos, dir.getOpposite());
				if (receiver instanceof ManaPool && !receiver.isFull()) {
					validPools.add(receiver);
				}
			}
		}
		return validPools;
	}


	@Override
	@UnknownNullability
	public Level getManaReceiverLevel() {
		return getLevel();
	}

	@Override
	public BlockPos getManaReceiverPos() {
		return getBlockPos();
	}

	@Override
	public int getCurrentMana() {
		return 0;
	}

	@Override
	public boolean isFull() {
		return getValidPools().isEmpty();
	}

	@Override
	public void receiveMana(int mana) {
		List<ManaReceiver> validPools = getValidPools();
		int tiles = validPools.size();
		if (tiles != 0) {
			int manaForEach = mana / tiles;
			for (ManaReceiver pool : validPools) {
				pool.receiveMana(manaForEach);
			}
		}
	}

	@Override
	public boolean canReceiveManaFromBursts() {
		return !isFull();
	}
}
