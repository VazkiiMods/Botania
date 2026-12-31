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
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.GrowingPlantBodyBlock;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.NyliumBlock;
import net.minecraft.world.level.block.SpreadingSnowyDirtBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

import org.violetmoon.botania.api.block.entity.FunctionalFlowerBlockEntity;
import org.violetmoon.botania.api.block.entity.RadiusDescriptor;
import org.violetmoon.botania.api.internal.WakeHandler;
import org.violetmoon.botania.common.block.entity.BotaniaBlockEntities;
import org.violetmoon.botania.common.handler.BotaniaSounds;
import org.violetmoon.botania.common.lib.BotaniaTags;
import org.violetmoon.botania.mixin.GrowingPlantBodyBlockMixin;
import org.violetmoon.botania.xplat.BotaniaConfig;

public class AgricarnationBlockEntity extends FunctionalFlowerBlockEntity {
	private static final int RANGE = 5;
	private static final int RANGE_MINI = 2;
	private static final int ATTEMPTS = 5;
	private static final int ATTEMPTS_MINI = 1;
	private static final int MANA_COST = 5;
	private static final float BONEMEAL_SUCCESS_CHANCE = 0.5f;

	protected AgricarnationBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	public AgricarnationBlockEntity(BlockPos pos, BlockState state) {
		this(BotaniaBlockEntities.AGRICARNATION, pos, state);
	}

	@Override
	protected boolean isIdle(WakeHandler.Conditions conditions) {
		return isPowered() || getMana() <= MANA_COST;
	}

	@Override
	public void tickFlower() {
		super.tickFlower();

		if (!(getLevel() instanceof ServerLevel serverLevel) || isPowered() || !shouldUpdateThisTick()) {
			return;
		}

		int range = getRange();
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		for (int remainingAttempts = getNumAttempts(); remainingAttempts > 0 && getMana() > MANA_COST; remainingAttempts--) {
			int x = getEffectivePos().getX() + serverLevel.getRandom().nextInt(range * 2 + 1) - range;
			int z = getEffectivePos().getZ() + serverLevel.getRandom().nextInt(range * 2 + 1) - range;

			for (int i = 4; i > -2; i--) {
				int y = getEffectivePos().getY() + i;
				pos.set(x, y, z);
				BlockState state = serverLevel.getBlockState(pos);
				if (state.isAir()) {
					continue;
				}

				Block block = state.getBlock();
				if (block instanceof GrowingPlantBodyBlock) {
					var headPos = ((GrowingPlantBodyBlockMixin) block).botania_getHeadPos(serverLevel, pos, block);
					headPos.ifPresent(pos::set);
				}

				if (isPlant(serverLevel, pos, state, block)) {
					boostGrowth(serverLevel, state, block, pos);
					break;
				}
			}
		}
	}

	private void boostGrowth(ServerLevel level, BlockState state, Block block, BlockPos pos) {
		RandomSource random = level.getRandom();
		if (state.is(BotaniaTags.Blocks.AGRICARNATION_APPLY_BONEMEAL)
				&& block instanceof BonemealableBlock bonemealableBlock
				&& bonemealableBlock.isValidBonemealTarget(level, pos, state)) {
			if (random.nextFloat() < BONEMEAL_SUCCESS_CHANCE
					&& bonemealableBlock.isBonemealSuccess(level, random, pos, state)) {
				bonemealableBlock.performBonemeal(level, random, pos, state);
			}
		} else {
			state.randomTick(level, pos, random);
			if (state.is(BotaniaTags.Blocks.AGRICARNATION_ALWAYS_MODIFIES) && level.getBlockState(pos) == state) {
				// random tick had no observable effect, so probably currently ignoring random ticks
				return;
			}
		}
		addMana(-MANA_COST);
		if (BotaniaConfig.common().blockBreakParticles()) {
			level.levelEvent(LevelEvent.PARTICLES_BEE_GROWTH, pos, 6 + random.nextInt(4));
		}
		level.playSound(null, pos.getX(), pos.getY(), pos.getZ(), BotaniaSounds.AGRICARNATION,
				SoundSource.BLOCKS, 1, 0.5f + random.nextFloat() * 0.5f);
	}

	@Override
	protected int getUpdateInterval() {
		return 6;
	}

	/**
	 * @return Whether the agricarnation considers the given block a plant it can grow. By default,
	 *         grass/mycelium/nylium-like spreading blocks are excluded. They can be explicitly included by being added
	 *         to the AGRICARNATION_GROWTH_CANDIDATE tag. Blocks in AGRICARNATION_GROWTH_EXCLUDED are always excluded.
	 *         Potential included blocks are those that are bonemealable, instance of BushBlock, or in the
	 *         AGRICARNATION_GROWTH_CANDIDATE tag. They are included only if they accept random ticks, or are
	 *         bonemealable and have the AGRICARNATION_APPLY_BONEMEAL tag.
	 */
	private boolean isPlant(Level level, BlockPos pos, BlockState state, Block block) {
		if (state.is(BotaniaTags.Blocks.AGRICARNATION_GROWTH_EXCLUDED)
				// grass/mycelium/nylium-like spreading blocks are excluded unless tagged otherwise
				|| (block instanceof SpreadingSnowyDirtBlock || block instanceof NyliumBlock)
						&& !state.is(BotaniaTags.Blocks.AGRICARNATION_GROWTH_CANDIDATE)) {
			return false;
		}

		boolean couldApplyBonemeal = block instanceof BonemealableBlock bonemealableBlock
				&& bonemealableBlock.isValidBonemealTarget(level, pos, state);

		boolean isTargetCandidate = couldApplyBonemeal
				|| block instanceof BushBlock
				|| state.is(BotaniaTags.Blocks.AGRICARNATION_GROWTH_CANDIDATE);
		boolean acceptsGrowthBoost = state.isRandomlyTicking()
				|| couldApplyBonemeal && state.is(BotaniaTags.Blocks.AGRICARNATION_APPLY_BONEMEAL);

		return isTargetCandidate && acceptsGrowthBoost;

	}

	@Override
	public int getColor() {
		return 0x8EF828;
	}

	@Override
	public int getMaxMana() {
		return 200;
	}

	public int getRange() {
		return RANGE;
	}

	public int getNumAttempts() {
		return ATTEMPTS;
	}

	@Override
	public RadiusDescriptor getRadius() {
		return RadiusDescriptor.Rectangle.square(getEffectivePos(), getRange());
	}

	public static class Mini extends AgricarnationBlockEntity {
		public Mini(BlockPos pos, BlockState state) {
			super(BotaniaBlockEntities.AGRICARNATION_PETITE, pos, state);
		}

		@Override
		public int getRange() {
			return RANGE_MINI;
		}

		@Override
		public int getNumAttempts() {
			return ATTEMPTS_MINI;
		}
	}

}
