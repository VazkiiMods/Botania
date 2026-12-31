/*
 * This class is distributed as part of the Botania Mod.
 * Get the Source Code in github:
 * https://github.com/Vazkii/Botania
 *
 * Botania is Open Source and distributed under the
 * Botania License: http://botaniamod.net/license.php
 */
package org.violetmoon.botania.common.block.entity.flower.functional;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;

import org.violetmoon.botania.api.block.entity.FunctionalFlowerBlockEntity;
import org.violetmoon.botania.api.block.entity.RadiusDescriptor;
import org.violetmoon.botania.api.internal.WakeHandler;
import org.violetmoon.botania.common.block.entity.BotaniaBlockEntities;
import org.violetmoon.botania.common.helper.MathHelper;
import org.violetmoon.botania.xplat.BotaniaConfig;

import org.jetbrains.annotations.Nullable;

public class ClayconiaBlockEntity extends FunctionalFlowerBlockEntity {
	private static final int COST = 80;
	private static final int RANGE = 5;
	private static final int RANGE_Y = 3;

	private static final int RANGE_MINI = 2;
	private static final int RANGE_Y_MINI = 1;

	protected ClayconiaBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	public ClayconiaBlockEntity(BlockPos pos, BlockState state) {
		this(BotaniaBlockEntities.CLAYCONIA, pos, state);
	}

	@Override
	protected boolean isIdle(WakeHandler.Conditions conditions) {
		return getMana() < COST;
	}

	@Override
	public void tickFlower() {
		super.tickFlower();

		if (getLevel().isClientSide() || !shouldUpdateThisTick() || getMana() < COST) {
			return;
		}

		BlockPos coords = getCoordsToPut();
		if (coords != null) {
			int stateId = Block.getId(getLevel().getBlockState(coords));
			getLevel().removeBlock(coords, false);
			if (BotaniaConfig.common().blockBreakParticles()) {
				getLevel().levelEvent(LevelEvent.PARTICLES_DESTROY_BLOCK, coords, stateId);
			}
			getLevel().gameEvent(null, GameEvent.BLOCK_DESTROY, coords);
			ItemEntity item = new ItemEntity(getLevel(),
					coords.getX() + 0.5, coords.getY() + 0.5, coords.getZ() + 0.5,
					new ItemStack(Items.CLAY_BALL));
			getLevel().addFreshEntity(item);
			addMana(-COST);
		}
	}

	@Override
	protected int getUpdateInterval() {
		return 5;
	}

	@Nullable
	public BlockPos getCoordsToPut() {
		List<BlockPos> possibleCoords = new ArrayList<>();

		int range = getRange();
		int rangeY = getRangeY();

		for (BlockPos pos : MathHelper.aroundPosClosed(getEffectivePos(), range, rangeY)) {
			BlockState state = getLevel().getBlockState(pos);
			if (state.is(BlockTags.SAND)) {
				possibleCoords.add(pos.immutable());
			}
		}

		if (possibleCoords.isEmpty()) {
			return null;
		}
		return possibleCoords.get(getLevel().getRandom().nextInt(possibleCoords.size()));
	}

	@Override
	public RadiusDescriptor getRadius() {
		return RadiusDescriptor.Rectangle.square(getEffectivePos(), getRange());
	}

	public int getRange() {
		return RANGE;
	}

	public int getRangeY() {
		return RANGE_Y;
	}

	@Override
	public int getColor() {
		return 0x7B8792;
	}

	@Override
	public int getMaxMana() {
		return 640;
	}

	public static class Mini extends ClayconiaBlockEntity {
		public Mini(BlockPos pos, BlockState state) {
			super(BotaniaBlockEntities.CLAYCONIA_PETITE, pos, state);
		}

		@Override
		public int getRange() {
			return RANGE_MINI;
		}

		@Override
		public int getRangeY() {
			return RANGE_Y_MINI;
		}
	}
}
