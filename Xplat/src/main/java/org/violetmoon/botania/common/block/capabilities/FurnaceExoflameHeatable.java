/*
 * This class is distributed as part of the Botania Mod.
 * Get the Source Code in github:
 * https://github.com/Vazkii/Botania
 *
 * Botania is Open Source and distributed under the
 * Botania License: http://botaniamod.net/license.php
 */

package org.violetmoon.botania.common.block.capabilities;

import java.util.function.IntPredicate;
import java.util.function.Supplier;

import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import org.violetmoon.botania.api.BotaniaAPI;
import org.violetmoon.botania.api.block.capabilities.ExoflameHeatable;
import org.violetmoon.botania.api.block.entity.SpecialFlowerBlockEntity;
import org.violetmoon.botania.common.block.BotaniaBlocks;
import org.violetmoon.botania.common.block.entity.flower.functional.ExoflameBlockEntity;
import org.violetmoon.botania.common.handler.FurnaceHandler;
import org.violetmoon.botania.mixin.AbstractFurnaceBlockEntityAccessor;
import org.violetmoon.botania.xplat.XplatAbstractions;

import static org.violetmoon.botania.api.BotaniaAPI.botaniaRL;

public class FurnaceExoflameHeatable implements ExoflameHeatable {
	// slightly more than half the capacity so only one furnace can be boosted per tick
	private static final int REFUEL_MANA_COST = ExoflameBlockEntity.MAX_MANA / 2 + 1;
	private static final int BOOST_MANA_COST = 1;
	private static final int BOOST_INTERVAL = 2;

	// the Exoflame is registered as fuel that burns for the typical duration of processing one item in a furnace
	private static final Supplier<ItemStack> EXOFLAME_STACK = BotaniaBlocks.EXOFLAME.asItem()::getDefaultInstance;
	// that duration is a data packable value on NeoForge, so we want to cache it in a resettable way
	private static final DefaultBurnDurationSupplier DEFAULT_BURN_DURATION = new DefaultBurnDurationSupplier();

	private final AbstractFurnaceBlockEntity furnace;
	private final AbstractFurnaceBlockEntityAccessor furnaceAccessor;
	private final int burnTimeExtension;
	private final int boostManaCost;

	public FurnaceExoflameHeatable(AbstractFurnaceBlockEntity furnace) {
		this.furnace = furnace;

		furnaceAccessor = ((AbstractFurnaceBlockEntityAccessor) furnace);
		burnTimeExtension = furnaceAccessor.botania_getBurnDuration(EXOFLAME_STACK.get());
		boostManaCost = calculateBoostManaCost(burnTimeExtension);
	}

	private static int calculateBoostManaCost(int burnTimeExtension) {
		return Math.max(1,
				Math.round((float) (BOOST_MANA_COST * DEFAULT_BURN_DURATION.getValue()) / burnTimeExtension)
		);
	}

	public static void registerListener() {
		XplatAbstractions.instance().registerReloadListener(
				PackType.SERVER_DATA, botaniaRL("exoflame_burn_duration"), DEFAULT_BURN_DURATION);
	}

	@Override
	public int applyBoost(SpecialFlowerBlockEntity flower, IntPredicate updatePredicate, int manaBudget) {
		if (manaBudget < Math.min(REFUEL_MANA_COST, boostManaCost) || !FurnaceHandler.canSmelt(furnace)) {
			// furnace doesn't have any smeltable items in it, or we don't have enough mana to do anything
			return 0;
		}

		int consumedMana = maybeRefuelFurnace(manaBudget);
		return consumedMana + maybeBoostFurnaceSpeed(updatePredicate, manaBudget - consumedMana);
	}

	private int maybeRefuelFurnace(int manaBudget) {
		if (manaBudget >= REFUEL_MANA_COST) {
			// check if we need to refuel the furnace
			int currentLitTime = furnaceAccessor.botania_getLitTime();
			if (currentLitTime <= 1 && furnace.getLevel() != null) {
				if (currentLitTime == 0 && furnace.getBlockState().hasProperty(BlockStateProperties.LIT)) {
					// light up the currently idle furnace
					furnace.getLevel().setBlockAndUpdate(
							furnace.getBlockPos(),
							furnace.getBlockState().setValue(BlockStateProperties.LIT, true)
					);
				}
				furnaceAccessor.botania_setLitTime(currentLitTime + burnTimeExtension);
				furnaceAccessor.botania_setLitDuration(furnaceAccessor.botania_getLitTime());
				furnace.setChanged();

				return REFUEL_MANA_COST;
			}
		}
		return 0;
	}

	private int maybeBoostFurnaceSpeed(IntPredicate updatePredicate, int manaBudget) {
		if (manaBudget >= boostManaCost && updatePredicate.test(BOOST_INTERVAL)) {
			// check if we can apply a processing speed boost
			int newCookingProgress = furnaceAccessor.botania_getCookingProgress() + 1;
			int maxCookingProgress = furnaceAccessor.botania_getCookingTotalTime() - 1;
			if (newCookingProgress < maxCookingProgress) {
				furnaceAccessor.botania_setCookingProgress(newCookingProgress);
				return boostManaCost;
			}
		}
		return 0;
	}

	private static class DefaultBurnDurationSupplier implements ResourceManagerReloadListener {
		private int defaultBurnDuration = -1;

		public int getValue() {
			if (defaultBurnDuration < 0) {
				defaultBurnDuration = XplatAbstractions.instance().getSmeltingBurnTime(EXOFLAME_STACK.get());
				if (defaultBurnDuration <= 0) {
					BotaniaAPI.LOGGER.error("Failed to determine default Exoflame burn duration");
					defaultBurnDuration = 200;
				}
			}
			return defaultBurnDuration;
		}

		@Override
		public void onResourceManagerReload(ResourceManager resourceManager) {
			defaultBurnDuration = -1;
		}
	}
}
