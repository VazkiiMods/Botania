/*
 * This class is distributed as part of the Botania Mod.
 * Get the Source Code in github:
 * https://github.com/Vazkii/Botania
 *
 * Botania is Open Source and distributed under the
 * Botania License: http://botaniamod.net/license.php
 */
package org.violetmoon.botania.common.block.entity.flower.generating;

import java.util.Arrays;
import java.util.Collections;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BucketPickup;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;

import org.violetmoon.botania.api.block.entity.GeneratingFlowerBlockEntity;
import org.violetmoon.botania.api.block.entity.RadiusDescriptor;
import org.violetmoon.botania.api.block.entity.SpecialFlowerBlockEntity;
import org.violetmoon.botania.api.block.state.BotaniaStateProperties;
import org.violetmoon.botania.api.internal.WakeHandler;
import org.violetmoon.botania.client.fx.WispParticleData;
import org.violetmoon.botania.common.component.BotaniaDataComponents;
import org.violetmoon.botania.common.helper.MathHelper;
import org.violetmoon.botania.mixin.FlowingFluidAccessor;

public abstract class FluidGeneratorBlockEntity extends GeneratingFlowerBlockEntity {
	private static final String TAG_BURN_TIME = "burnTime";
	public static final String TAG_COOLDOWN = "cooldown";

	protected int burnTime, cooldown;
	private final TagKey<Fluid> consumedFluid;
	private final int startBurnTime, manaPerTick, cooldownTime;

	protected FluidGeneratorBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state, TagKey<Fluid> consumedFluid, int startBurnTime, int manaPerTick, int cooldownTime) {
		super(type, pos, state);
		this.consumedFluid = consumedFluid;
		this.startBurnTime = startBurnTime;
		this.manaPerTick = manaPerTick;
		this.cooldownTime = cooldownTime;
	}

	@Override
	protected boolean isIdle(WakeHandler.Conditions conditions) {
		if (burnTime > 0 || cooldown > 0 || getBlockState().getValue(BotaniaStateProperties.GENERATING)
				|| getBlockState().getValue(BotaniaStateProperties.ON_COOLDOWN)) {
			return false;
		}
		// (CLAUDE) not generating means the last search for fluid was unsuccessful or there was no space for more mana
		conditions.awaitBlockChange(MathHelper.inflateBoxAround(getEffectivePos(), 1));
		return true;
	}

	@Override
	public void tickFlower() {
		super.tickFlower();

		if (level.isClientSide()) {
			if (getBlockState().getValue(BotaniaStateProperties.GENERATING)) {
				if (level.getRandom().nextInt(8) == 0) {
					doBurnParticles();
				}
			} else if (getBlockState().getValue(BotaniaStateProperties.ON_COOLDOWN)) {
				doCooldownParticles(this);
			}
			return;
		}

		if (burnTime > 0) {
			if (shouldUpdateThisTick()) {
				addMana(manaPerTick);
			}
			burnTime--;
			markForPersisting();
			return;
		}

		if (cooldown > 0) {
			cooldown--;
			markForPersisting();
		}
		// flower is not generating mana anymore, but may or may not be in cooldown now

		if (getMana() < getMaxMana()) {

			for (BlockPos pos : getShuffledPositionsAround(getEffectivePos())) {

				FluidState fluidState = level.getFluidState(pos);
				if (!fluidState.is(consumedFluid) || !fluidState.isSource()) {
					continue;
				}
				BlockState blockState = level.getBlockState(pos);
				if (!(fluidState.getType() instanceof FlowingFluid flowing)
						|| !((FlowingFluidAccessor) flowing).botania_getNewLiquid(level, pos, blockState).isSource()) {
					// liquid would not form a new source here if this one was removed, so consume it
					if (!(blockState.getBlock() instanceof BucketPickup bucketPickup)
							|| bucketPickup.pickupBlock(null, level, pos, blockState).isEmpty()) {
						continue;
					}
					level.gameEvent(null, GameEvent.FLUID_PICKUP, pos);
				}

				if (cooldown == 0) {
					// slightly vary actual burn time to prevent flowers from eternally being in sync,
					// thus requiring a proper infinite source setup
					burnTime += startBurnTime + level.getRandom().nextInt(2) - level.getRandom().nextInt(2);
					if (!getBlockState().getValue(BotaniaStateProperties.GENERATING)) {
						level.setBlock(getBlockPos(),
								getBlockState()
										.setValue(BotaniaStateProperties.GENERATING, true)
										.setValue(BotaniaStateProperties.ON_COOLDOWN, false),
								Block.UPDATE_CLIENTS);
					}
					level.gameEvent(null, GameEvent.BLOCK_ACTIVATE, getBlockPos());
				}
				// reset cooldown here, as it should be set anyway when the flower is broken while generating mana
				cooldown = cooldownTime;

				level.blockEntityChanged(worldPosition);
				playSound();
				return;
			}
		}

		if (getBlockState().getValue(BotaniaStateProperties.GENERATING)) {
			level.setBlock(getBlockPos(),
					getBlockState()
							.setValue(BotaniaStateProperties.GENERATING, false)
							.setValue(BotaniaStateProperties.ON_COOLDOWN, cooldown > 0),
					Block.UPDATE_CLIENTS);
			level.gameEvent(null, GameEvent.BLOCK_DEACTIVATE, getBlockPos());

		} else if (cooldown == 0 && getBlockState().getValue(BotaniaStateProperties.ON_COOLDOWN)) {
			level.setBlock(getBlockPos(),
					getBlockState().setValue(BotaniaStateProperties.ON_COOLDOWN, false),
					Block.UPDATE_CLIENTS);
		}
	}

	public static void doCooldownParticles(SpecialFlowerBlockEntity self) {
		for (int i = 0; i < 3; i++) {
			WispParticleData data = WispParticleData.wisp((float) Math.random() / 6, 0.1F, 0.1F, 0.1F, 1);
			self.emitParticle(data, 0.5 + Math.random() * 0.2 - 0.1, 0.5 + Math.random() * 0.2 - 0.1,
					0.5 + Math.random() * 0.2 - 0.1, 0, (float) Math.random() / 30, 0);
		}
	}

	private static BlockPos[] getShuffledPositionsAround(BlockPos pos) {
		BlockPos[] posArray = new BlockPos[9];
		int i = 0;
		for (int x = -1; x <= 1; x++) {
			for (int z = -1; z <= 1; z++) {
				posArray[i++] = pos.offset(x, 0, z);
			}
		}
		Collections.shuffle(Arrays.asList(posArray));
		return posArray;
	}

	@Override
	public int getUpdateInterval() {
		return 1;
	}

	public abstract void doBurnParticles();

	public abstract void playSound();

	@Override
	protected void saveAdditional(CompoundTag cmp, HolderLookup.Provider registries) {
		super.saveAdditional(cmp, registries);

		cmp.putInt(TAG_BURN_TIME, burnTime);
		cmp.putInt(TAG_COOLDOWN, cooldown);
	}

	@Override
	protected void loadAdditional(CompoundTag cmp, HolderLookup.Provider registries) {
		super.loadAdditional(cmp, registries);

		burnTime = cmp.getInt(TAG_BURN_TIME);
		cooldown = cmp.getInt(TAG_COOLDOWN);
	}

	@Override
	public RadiusDescriptor getRadius() {
		return RadiusDescriptor.Rectangle.square(getEffectivePos(), 1);
	}

	@Override
	protected void collectImplicitComponents(DataComponentMap.Builder components) {
		if (cooldown > 0) {
			components.set(BotaniaDataComponents.COOLDOWN, cooldown);
		}
	}

	@Override
	protected void applyImplicitComponents(DataComponentInput componentInput) {
		cooldown = componentInput.getOrDefault(BotaniaDataComponents.COOLDOWN, 0);
	}
}
