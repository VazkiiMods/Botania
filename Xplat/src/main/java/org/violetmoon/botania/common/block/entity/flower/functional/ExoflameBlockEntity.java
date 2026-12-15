/*
 * This class is distributed as part of the Botania Mod.
 * Get the Source Code in github:
 * https://github.com/Vazkii/Botania
 *
 * Botania is Open Source and distributed under the
 * Botania License: http://botaniamod.net/license.php
 */
package org.violetmoon.botania.common.block.entity.flower.functional;

import java.util.Collections;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

import org.violetmoon.botania.api.block.capabilities.ExoflameHeatable;
import org.violetmoon.botania.api.block.entity.FunctionalFlowerBlockEntity;
import org.violetmoon.botania.api.block.entity.RadiusDescriptor;
import org.violetmoon.botania.common.block.entity.BotaniaBlockEntities;
import org.violetmoon.botania.common.helper.BlockEntityHelper;

import it.unimi.dsi.fastutil.objects.ReferenceArrayList;

public class ExoflameBlockEntity extends FunctionalFlowerBlockEntity {
	private static final int RANGE = 5;
	private static final int RANGE_Y = 2;
	public static final int MAX_MANA = 300;

	private int expectedFurnaceCount;

	public ExoflameBlockEntity(BlockPos pos, BlockState state) {
		super(BotaniaBlockEntities.EXOFLAME, pos, state);
	}

	@Override
	public void tickFlower() {
		super.tickFlower();

		if (getLevel().isClientSide() || getMana() <= 0) {
			return;
		}

		BlockPos effectivePos = getEffectivePos();

		List<ExoflameHeatable> heatables = BlockEntityHelper.scanChunkBlockEntities(
				getLevel(),
				BlockEntityHelper.chunksOverlappingSquare(effectivePos, RANGE),
				BlockEntityHelper.rangeCuboid(effectivePos, RANGE, RANGE_Y),
				ExoflameHeatable.LOOKUP::find
		).collect(ReferenceArrayList.toListWithExpectedSize(expectedFurnaceCount));

		// pre-allocate the same size next time
		expectedFurnaceCount = heatables.size();

		Collections.shuffle(heatables);

		for (ExoflameHeatable heatable : heatables) {
			int consumedMana = heatable.applyBoost(this, interval -> shouldTick(level.getGameTime(), interval), getMana());
			if (consumedMana > 0) {
				addMana(-Math.min(consumedMana, getMana()));
			}

			if (getMana() <= 0) {
				break;
			}
		}
	}

	@Override
	public RadiusDescriptor getRadius() {
		return RadiusDescriptor.Rectangle.square(getEffectivePos(), RANGE);
	}

	@Override
	public int getMaxMana() {
		return MAX_MANA;
	}

	@Override
	public int getColor() {
		return 0x661600;
	}

}
