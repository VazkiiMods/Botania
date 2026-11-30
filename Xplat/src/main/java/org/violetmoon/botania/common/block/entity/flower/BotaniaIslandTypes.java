/*
 * This class is distributed as part of the Botania Mod.
 * Get the Source Code in github:
 * https://github.com/Vazkii/Botania
 *
 * Botania is Open Source and distributed under the
 * Botania License: http://botaniamod.net/license.php
 */

package org.violetmoon.botania.common.block.entity.flower;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.Items;

import org.violetmoon.botania.api.block.entity.IslandType;
import org.violetmoon.botania.api.block.entity.SpecialFlowerBlockEntity;
import org.violetmoon.botania.common.item.BotaniaItems;

import java.util.function.BiConsumer;

import static org.violetmoon.botania.api.BotaniaAPI.botaniaRL;

public class BotaniaIslandTypes {

	public static final IslandType GRASS = new IslandType(BotaniaItems.PASTURE_SEEDS, 0, SoundEvents.GRAVEL_PLACE);
	public static final IslandType PODZOL = new IslandType(BotaniaItems.BOREAL_SEEDS, SpecialFlowerBlockEntity.PODZOL_DELAY, SoundEvents.GRAVEL_PLACE);
	public static final IslandType MYCELIUM = new IslandType(BotaniaItems.INFESTATION_SPORES, SpecialFlowerBlockEntity.MYCELIUM_DELAY, SoundEvents.GRAVEL_PLACE);
	public static final IslandType SNOW = new IslandType(Items.SNOWBALL, 0, SoundEvents.SNOW_PLACE);
	public static final IslandType DRY = new IslandType(BotaniaItems.DRY_SEEDS, 0, SoundEvents.GRAVEL_PLACE);
	public static final IslandType GOLDEN = new IslandType(BotaniaItems.GOLDEN_SEEDS, 0, SoundEvents.GRAVEL_PLACE);
	public static final IslandType VIVID = new IslandType(BotaniaItems.VIVID_SEEDS, 0, SoundEvents.GRAVEL_PLACE);
	public static final IslandType SCORCHED = new IslandType(BotaniaItems.SCORCHED_SEEDS, 0, SoundEvents.GRAVEL_PLACE);
	public static final IslandType INFUSED = new IslandType(BotaniaItems.INFUSED_SEEDS, 0, SoundEvents.GRAVEL_PLACE);
	public static final IslandType MUTATED = new IslandType(BotaniaItems.MUTATED_SEEDS, 0, SoundEvents.GRAVEL_PLACE);

	public static void registerIslandTypes(BiConsumer<IslandType, ResourceLocation> r) {
		r.accept(GRASS, IslandType.DEFAULT_ID);
		r.accept(PODZOL, botaniaRL("podzol"));
		r.accept(MYCELIUM, botaniaRL("mycelium"));
		r.accept(SNOW, botaniaRL("snow"));
		r.accept(DRY, botaniaRL("dry"));
		r.accept(GOLDEN, botaniaRL("golden"));
		r.accept(VIVID, botaniaRL("vivid"));
		r.accept(SCORCHED, botaniaRL("scorched"));
		r.accept(INFUSED, botaniaRL("infused"));
		r.accept(MUTATED, botaniaRL("mutated"));
	}
}
