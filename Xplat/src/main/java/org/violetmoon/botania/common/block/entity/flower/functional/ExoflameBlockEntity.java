/*
 * This class is distributed as part of the Botania Mod.
 * Get the Source Code in github:
 * https://github.com/Vazkii/Botania
 *
 * Botania is Open Source and distributed under the
 * Botania License: http://botaniamod.net/license.php
 */
package org.violetmoon.botania.common.block.entity.flower.functional;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

import org.violetmoon.botania.api.block.capabilities.ExoflameHeatable;
import org.violetmoon.botania.api.block.entity.FunctionalFlowerBlockEntity;
import org.violetmoon.botania.api.block.entity.RadiusDescriptor;
import org.violetmoon.botania.common.block.entity.BotaniaBlockEntities;
import org.violetmoon.botania.common.helper.BlockEntityHelper;

public class ExoflameBlockEntity extends FunctionalFlowerBlockEntity {
	private static final int RANGE = 5;
	private static final int RANGE_Y = 2;
	private static final int COST = 300;
	private static final int REQUIRED_MANA = 2;
	private static final int UPDATE_INTERVAL = 2;

	public ExoflameBlockEntity(BlockPos pos, BlockState state) {
		super(BotaniaBlockEntities.EXOFLAME, pos, state);
	}

	@Override
	public void tickFlower() {
		super.tickFlower();

		if (getLevel().isClientSide() || getMana() <= REQUIRED_MANA) {
			return;
		}

		boolean updateThisTick = shouldUpdateThisTick();
		BlockPos effectivePos = getEffectivePos();

		BlockEntityHelper.scanChunkBlockEntities(getLevel(),
				BlockEntityHelper.chunksAroundBlock(effectivePos, RANGE),
				BlockEntityHelper.rangeCuboid(effectivePos, RANGE, RANGE_Y),
				ExoflameHeatable.LOOKUP::find
		).forEach(heatable -> {
			if (getMana() < COST || !heatable.canSmelt()) {
				return;
			}

			if (heatable.getBurnTime() < UPDATE_INTERVAL) {
				heatable.boostBurnTime();
				addMana(-COST);
			}

			if (updateThisTick) {
				heatable.boostCookTime();
			}
		});
	}

	@Override
	protected int getUpdateInterval() {
		return UPDATE_INTERVAL;
	}

	@Override
	public RadiusDescriptor getRadius() {
		return RadiusDescriptor.Rectangle.square(getEffectivePos(), RANGE);
	}

	@Override
	public int getMaxMana() {
		return COST;
	}

	@Override
	public int getColor() {
		return 0x661600;
	}

}
