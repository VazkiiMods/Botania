/*
 * This class is distributed as part of the Botania Mod.
 * Get the Source Code in github:
 * https://github.com/Vazkii/Botania
 *
 * Botania is Open Source and distributed under the
 * Botania License: http://botaniamod.net/license.php
 */
package org.violetmoon.botania.common.block.entity.flower.generating;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import org.violetmoon.botania.api.internal.WakeHandler;
import org.violetmoon.botania.client.fx.WispParticleData;
import org.violetmoon.botania.common.block.entity.BotaniaBlockEntities;
import org.violetmoon.botania.common.component.BotaniaDataComponents;
import org.violetmoon.botania.common.lib.BotaniaTags;

public class HydroangeasBlockEntity extends FluidGeneratorBlockEntity {
	public static final String TAG_PASSIVE_DECAY_TICKS = "passiveDecayTicks";

	public static final int DECAY_TIME = 72000;

	private int passiveDecayTicks;

	public HydroangeasBlockEntity(BlockPos pos, BlockState state) {
		super(BotaniaBlockEntities.HYDROANGEAS, pos, state, BotaniaTags.Fluids.HYDROANGEAS_CONSUMABLE, 40, 1, 0);
	}

	@Override
	protected boolean isIdle(WakeHandler.Conditions conditions) {
		// (CLAUDE) the passive decay timer needs to keep running
		return false;
	}

	@Override
	public void tickFlower() {
		super.tickFlower();

		if (getLevel().isClientSide()) {
			return;
		}
		if (++passiveDecayTicks > DECAY_TIME) {
			getLevel().destroyBlock(getBlockPos(), false);
			if (Blocks.DEAD_BUSH.defaultBlockState().canSurvive(getLevel(), getBlockPos())) {
				getLevel().setBlockAndUpdate(getBlockPos(), Blocks.DEAD_BUSH.defaultBlockState());
			}
		}
	}

	@Override
	public void doBurnParticles() {
		WispParticleData data = WispParticleData.wisp((float) Math.random() / 6, 0.05F, 0.05F, 0.7F, 1);
		emitParticle(data, 0.5 + Math.random() * 0.2 - 0.1, 0.55 + Math.random() * 0.2 - 0.1, 0.5 + Math.random() * 0.2 - 0.1, 0, (float) Math.random() / 60, 0);
	}

	@Override
	public void playSound() {
		//Usage of vanilla sound event: Subtitle is "Sipping", generic sounds are meant to be reused.
		getLevel().playSound(null, getEffectivePos(), SoundEvents.GENERIC_DRINK, SoundSource.BLOCKS, 0.01F, 0.5F + (float) Math.random() * 0.5F);
	}

	@Override
	public int getMaxMana() {
		return 150;
	}

	@Override
	public int getColor() {
		return 0x532FE0;
	}

	@Override
	public void loadAdditional(CompoundTag cmp, HolderLookup.Provider registries) {
		super.loadAdditional(cmp, registries);
		passiveDecayTicks = cmp.getInt(TAG_PASSIVE_DECAY_TICKS);
	}

	@Override
	public void saveAdditional(CompoundTag cmp, HolderLookup.Provider registries) {
		super.saveAdditional(cmp, registries);
		cmp.putInt(TAG_PASSIVE_DECAY_TICKS, passiveDecayTicks);
	}

	@Override
	public int getUpdateInterval() {
		boolean rain = getLevel().getBiome(getEffectivePos()).value()
				.getPrecipitationAt(getEffectivePos()) == Biome.Precipitation.RAIN
				&& (getLevel().isRaining() || getLevel().isThundering());
		return rain ? 2 : 3;
	}

	@Override
	protected void collectImplicitComponents(DataComponentMap.Builder components) {
		super.collectImplicitComponents(components);
		if (passiveDecayTicks > 0) {
			components.set(BotaniaDataComponents.DECAY_TICKS, passiveDecayTicks);
		}
	}

	@Override
	protected void applyImplicitComponents(DataComponentInput componentInput) {
		super.applyImplicitComponents(componentInput);
		passiveDecayTicks = componentInput.getOrDefault(BotaniaDataComponents.DECAY_TICKS, 0);
	}
}
