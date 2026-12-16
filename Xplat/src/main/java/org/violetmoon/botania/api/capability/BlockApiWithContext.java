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
 * Abstract ID for a Botania block capability API with a context type.
 * 
 * @param <A> Type of the API.
 * @param <C> Type of the context.
 */
public final class BlockApiWithContext<A, C> extends ApiIdBlock<A> {
	private final Class<C> contextClass;

	public BlockApiWithContext(ResourceLocation id, Class<A> apiClass, Class<C> contextClass) {
		super(id, apiClass);
		this.contextClass = contextClass;
	}

	@Nullable
	public A find(BlockEntity entity, @Nullable C context) {
		//noinspection DataFlowIssue
		return find(entity.getLevel(), entity.getBlockPos(), entity.getBlockState(), entity, context);
	}

	@Nullable
	public A find(Level level, BlockPos pos, @Nullable C context) {
		return find(level, pos, null, null, context);
	}

	@Nullable
	public A find(Level level, BlockPos pos, @Nullable BlockState state, @Nullable BlockEntity entity, @Nullable C context) {
		return BotaniaAPI.instance().findBlockApi(this, level, pos, state, entity, context);
	}

	/**
	 * Creates a cached lookup for the specified position that attempts a lookup with the exact supplied context.
	 */
	public CachedBlockApi<A> createCache(ServerLevel level, BlockPos pos, @Nullable C context) {
		return BotaniaAPI.instance().createBlockApiCache(this, level, pos, context);
	}

	/**
	 * Creates a cached lookup for the specified position that is supplied a context,
	 * but will attempt a lookup with an empty context as fallback.
	 */
	public CachedBlockApi<A> createCacheOptionalContext(ServerLevel level, BlockPos pos, C context) {
		return BotaniaAPI.instance().createBlockApiCacheOptionalContext(this, level, pos, context);
	}

	/**
	 * Wraps an uncached lookup operation for the specified parameters into the block access API.
	 */
	public BlockApiAccess<A> wrapUncached(Level level, BlockPos pos, @Nullable C context) {
		return state -> BlockApiWithContext.this.find(level, pos, state, null, context);
	}

	public Class<C> getContextClass() {
		return contextClass;
	}
}
