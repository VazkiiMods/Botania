/*
 * This class is distributed as part of the Botania Mod.
 * Get the Source Code in github:
 * https://github.com/Vazkii/Botania
 *
 * Botania is Open Source and distributed under the
 * Botania License: http://botaniamod.net/license.php
 */
package org.violetmoon.botania.api.block.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;

import org.violetmoon.botania.api.capability.BlockApiNoContext;

import org.jetbrains.annotations.Nullable;

import static org.violetmoon.botania.api.BotaniaAPI.botaniaRL;

/**
 * Any block that has this capability is technically bound
 * to something, and the binding will be shown when hovering
 * over with a Wand of the Forest.
 */
public interface Bound {
	ResourceLocation ID = botaniaRL("bound");
	BlockApiNoContext<Bound> LOOKUP = new BlockApiNoContext<>(ID, Bound.class);

	/**
	 * @deprecated use {@code null} instead
	 */
	@Deprecated
	BlockPos UNBOUND_POS = new BlockPos(0, Integer.MIN_VALUE, 0);

	/**
	 * Gets where this block is bound to
	 */
	@Nullable
	BlockPos getBinding();

}
