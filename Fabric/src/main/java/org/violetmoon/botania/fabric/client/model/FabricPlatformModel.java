/*
 * This class is distributed as part of the Botania Mod.
 * Get the Source Code in github:
 * https://github.com/Vazkii/Botania
 *
 * Botania is Open Source and distributed under the
 * Botania License: http://botaniamod.net/license.php
 */
package org.violetmoon.botania.fabric.client.model;

import java.util.function.Supplier;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;

import net.fabricmc.fabric.api.renderer.v1.model.ForwardingBakedModel;
import net.fabricmc.fabric.api.renderer.v1.render.RenderContext;

import org.violetmoon.botania.common.block.PlatformBlock;
import org.violetmoon.botania.common.block.entity.PlatformBlockEntity;
import org.violetmoon.botania.common.lib.BotaniaTags;

public class FabricPlatformModel extends ForwardingBakedModel {
	public FabricPlatformModel(BakedModel original) {
		this.wrapped = original;
	}

	@Override
	public boolean isVanillaAdapter() {
		return false;
	}

	@Override
	public void emitBlockQuads(BlockAndTintGetter blockView, BlockState state, BlockPos pos, Supplier<RandomSource> randomSupplier, RenderContext context) {
		if (!(state.getBlock() instanceof PlatformBlock)) {
			Minecraft.getInstance().getBlockRenderer().getBlockModelShaper().getModelManager().getMissingModel()
					.emitBlockQuads(blockView, state, pos, randomSupplier, context);
			return;
		}

		Object data = blockView.getBlockEntityRenderData(pos);
		if (data instanceof PlatformBlockEntity.PlatformData) {
			BlockPos heldPos = ((PlatformBlockEntity.PlatformData) data).pos();
			BlockState heldState = ((PlatformBlockEntity.PlatformData) data).state();

			if (heldState == null || heldState.is(BotaniaTags.Blocks.UNSUPPORTED_PLATFORM_DISGUISE)) {
				// No camo
				super.emitBlockQuads(blockView, state, pos, randomSupplier, context);
			} else {
				BakedModel model = Minecraft.getInstance().getBlockRenderer()
						.getBlockModelShaper().getBlockModel(heldState);
				// Steal camo's model
				model.emitBlockQuads(blockView, heldState, heldPos, randomSupplier, context);
			}
		}
	}

}
