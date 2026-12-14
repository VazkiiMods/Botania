/*
 * This class is distributed as part of the Botania Mod.
 * Get the Source Code in github:
 * https://github.com/Vazkii/Botania
 *
 * Botania is Open Source and distributed under the
 * Botania License: http://botaniamod.net/license.php
 */
package org.violetmoon.botania.api.block.capabilities;

import java.util.function.IntPredicate;

import net.minecraft.resources.ResourceLocation;

import org.violetmoon.botania.api.block.entity.SpecialFlowerBlockEntity;
import org.violetmoon.botania.api.capability.BlockApiNoContext;

import static org.violetmoon.botania.api.BotaniaAPI.botaniaRL;

/**
 * A Block Entity that has this capability can be heated by an Exoflame flower.
 * 
 * @implNote Botania already provides a default implementation for subclasses of
 *           {@link net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity}.
 */
public interface ExoflameHeatable {
	ResourceLocation ID = botaniaRL("exoflame_heatable");
	BlockApiNoContext<ExoflameHeatable> LOOKUP = new BlockApiNoContext<>(ID, ExoflameHeatable.class);

	/**
	 * Called every tick to potentially apply a boost to the underlying furnace.
	 * How exactly the boost is applied, is up to the individual implementation.
	 *
	 * @param flower          The Exoflame's block entity.
	 * @param updatePredicate A predicate that determines whether this is an update tick, given an update interval.
	 * @param manaBudget      The total mana currently available to work with.
	 * @return The amount of mana this boost consumed. Should be between 0 (e.g. because nothing happened) and
	 *         manaBudget (inclusive).
	 */
	int applyBoost(SpecialFlowerBlockEntity flower, IntPredicate updatePredicate, int manaBudget);
}
