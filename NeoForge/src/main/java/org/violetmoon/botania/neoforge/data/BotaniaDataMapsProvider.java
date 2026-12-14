/*
 * This class is distributed as part of the Botania Mod.
 * Get the Source Code in github:
 * https://github.com/Vazkii/Botania
 *
 * Botania is Open Source and distributed under the
 * Botania License: http://botaniamod.net/license.php
 */

package org.violetmoon.botania.neoforge.data;

import java.util.concurrent.CompletableFuture;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;

import net.neoforged.neoforge.common.conditions.ModLoadedCondition;
import net.neoforged.neoforge.common.conditions.NotCondition;
import net.neoforged.neoforge.common.data.DataMapProvider;
import net.neoforged.neoforge.registries.datamaps.builtin.Compostable;
import net.neoforged.neoforge.registries.datamaps.builtin.FurnaceFuel;
import net.neoforged.neoforge.registries.datamaps.builtin.NeoForgeDataMaps;
import net.neoforged.neoforge.registries.datamaps.builtin.Strippable;

import org.violetmoon.botania.api.BotaniaAPI;
import org.violetmoon.botania.common.block.BotaniaBlocks;
import org.violetmoon.botania.common.handler.CompostingData;
import org.violetmoon.botania.common.lib.BotaniaTags;

public class BotaniaDataMapsProvider extends DataMapProvider {
	public BotaniaDataMapsProvider(PackOutput packOutput,
			CompletableFuture<HolderLookup.Provider> lookupProvider) {
		super(packOutput, lookupProvider);
	}

	@Override
	protected void gather(HolderLookup.Provider provider) {
		final var compostables = builder(NeoForgeDataMaps.COMPOSTABLES);
		CompostingData.init((item, chance) -> compostables.add(
				getItemKey(item), new Compostable(chance, true), false));

		final var strippables = builder(NeoForgeDataMaps.STRIPPABLES);
		BotaniaBlocks.addAxeStripping((input, output) -> strippables.add(
				getBlockKey(input), new Strippable(output), false));

		final var furnaceFuels = builder(NeoForgeDataMaps.FURNACE_FUELS);
		int blazeRodTime = 2400;
		furnaceFuels.add(
				getItemKey(BotaniaBlocks.BLAZE_MESH),
				new FurnaceFuel(10 * blazeRodTime), false,
				new NotCondition(new ModLoadedCondition(BotaniaAPI.GOG_MODID)));
		int wallTime = 300;
		furnaceFuels.add(BotaniaTags.Items.WOODEN_WALLS, new FurnaceFuel(wallTime), false);
		int exoflameTime = AbstractFurnaceBlockEntity.BURN_TIME_STANDARD;
		furnaceFuels.add(getItemKey(BotaniaBlocks.EXOFLAME), new FurnaceFuel(exoflameTime), false);
	}

	private static ResourceLocation getItemKey(ItemLike item) {
		return BuiltInRegistries.ITEM.getKey(item.asItem());
	}

	private static ResourceLocation getBlockKey(Block block) {
		return BuiltInRegistries.BLOCK.getKey(block);
	}
}
