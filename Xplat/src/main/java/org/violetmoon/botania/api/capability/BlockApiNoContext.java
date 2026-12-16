/*
 * This class is distributed as part of the Botania Mod.
 * Get the Source Code in github:
 * https://github.com/Vazkii/Botania
 *
 * Botania is Open Source and distributed under the
 * Botania License: http://botaniamod.net/license.php
 */

package org.violetmoon.botania.api.capability;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import org.violetmoon.botania.api.BotaniaAPI;

import org.jetbrains.annotations.Nullable;

/**
 * Abstract ID for a Botania block capability API without context type.
 * 
 * @param <A> Type of the API.
 */
public final class BlockApiNoContext<A> extends ApiIdBlock<A> {
	public BlockApiNoContext(ResourceLocation id, Class<A> apiClass) {
		super(id, apiClass);
	}

	@Nullable
	public A find(BlockEntity entity) {
		//noinspection DataFlowIssue
		return find(entity.getLevel(), entity.getBlockPos(), entity.getBlockState(), entity);
	}

	@Nullable
	public A find(Level level, BlockPos pos) {
		return find(level, pos, null, null);
	}

	@Nullable
	public A find(Level level, BlockPos pos, @Nullable BlockState state, @Nullable BlockEntity entity) {
		return BotaniaAPI.instance().findBlockApi(this, level, pos, state, entity);
	}

	/**
	 * Creates a cached lookup for the specified position.
	 */
	public CachedBlockApi<A> createCache(ServerLevel level, BlockPos pos) {
		return BotaniaAPI.instance().createBlockApiCache(this, level, pos);
	}

	/**
	 * Wraps an uncached lookup operation for the specified position into the block access API.
	 */
	public BlockApiAccess<A> wrapUncached(Level level, BlockPos pos) {
		return state -> BlockApiNoContext.this.find(level, pos, state, null);
	}
}
