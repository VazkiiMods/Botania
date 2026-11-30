/*
 * This class is distributed as part of the Botania Mod.
 * Get the Source Code in github:
 * https://github.com/Vazkii/Botania
 *
 * Botania is Open Source and distributed under the
 * Botania License: http://botaniamod.net/license.php
 */
package org.violetmoon.botania.api.item.capability;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;

import org.violetmoon.botania.api.block.entity.SpecialFlowerBlockEntity;
import org.violetmoon.botania.api.capability.ItemApiNoContext;

import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.Nullable;

import static org.violetmoon.botania.api.BotaniaAPI.botaniaRL;

/**
 * A (non-block) Item that has this capability can be placed by a Rannuncarpus.
 */
public interface FlowerPlaceable {

	ResourceLocation ID = botaniaRL("flower_placeable");
	ItemApiNoContext<FlowerPlaceable> LOOKUP = new ItemApiNoContext<>(ID, FlowerPlaceable.class);

	/**
	 * Wraps {@link BlockItem#place(BlockPlaceContext)} as a FlowerPlaceable.
	 */
	static FlowerPlaceable forBlockItem(BlockItem item) {
		return (flower, ctx) -> item.place(ctx).consumesAction();
	}

	/**
	 * Creates a composite FlowerPlaceable, where the supplied fallback operation will be attempted if this instance's
	 * own tryPlace operation failed.
	 */
	@Contract("null -> this; !null -> new")
	default FlowerPlaceable or(@Nullable FlowerPlaceable fallback) {
		return fallback != null
				? (flower, ctx) -> this.tryPlace(flower, ctx) || fallback.tryPlace(flower, ctx)
				: this;
	}

	/**
	 * @param ctx The placement context, aiming downwards towards the downward neighbor position
	 * @return Whether the block was placed successfully
	 */
	boolean tryPlace(SpecialFlowerBlockEntity flower, BlockPlaceContext ctx);
}
