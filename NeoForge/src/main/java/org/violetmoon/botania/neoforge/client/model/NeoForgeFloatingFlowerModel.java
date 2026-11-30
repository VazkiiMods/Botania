/*
 * This class is distributed as part of the Botania Mod.
 * Get the Source Code in github:
 * https://github.com/Vazkii/Botania
 *
 * Botania is Open Source and distributed under the
 * Botania License: http://botaniamod.net/license.php
 */

package org.violetmoon.botania.neoforge.client.model;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

import com.mojang.math.Transformation;

import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.BlockModel;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.block.model.ItemTransforms;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.Material;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.ModelState;
import net.minecraft.client.resources.model.UnbakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;

import net.neoforged.neoforge.client.ChunkRenderTypeSet;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.client.model.data.ModelProperty;
import net.neoforged.neoforge.client.model.geometry.IGeometryBakingContext;
import net.neoforged.neoforge.client.model.geometry.IGeometryLoader;
import net.neoforged.neoforge.client.model.geometry.IUnbakedGeometry;

import org.violetmoon.botania.api.BotaniaAPI;
import org.violetmoon.botania.api.block.entity.FloatingFlower;
import org.violetmoon.botania.api.block.entity.IslandType;
import org.violetmoon.botania.api.block.entity.SpecialFlowerBlockEntity;
import org.violetmoon.botania.common.block.entity.flower.BotaniaIslandTypes;
import org.violetmoon.botania.common.block.entity.flower.FloatingFlowerBlockEntity;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonObject;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

public class NeoForgeFloatingFlowerModel implements IUnbakedGeometry<NeoForgeFloatingFlowerModel> {
	public static final ModelProperty<FloatingFlower> FLOATING_PROPERTY = new ModelProperty<>();
	private final UnbakedModel unbakedFlower;
	private final Map<IslandType, UnbakedModel> unbakedIslands = new HashMap<>();

	private NeoForgeFloatingFlowerModel(UnbakedModel flower) {
		this.unbakedFlower = flower;
	}

	@Override
	public void resolveParents(Function<ResourceLocation, UnbakedModel> modelGetter, IGeometryBakingContext context) {
		this.unbakedFlower.resolveParents(modelGetter);
		BotaniaAPI.instance().getIslandTypeRegistry().stream().forEach(islandType -> {
			UnbakedModel islandModel = modelGetter.apply(islandType.islandModel());
			islandModel.resolveParents(modelGetter);
			this.unbakedIslands.put(islandType, islandModel);
		});
	}

	@Override
	public BakedModel bake(IGeometryBakingContext context, ModelBaker baker, Function<Material, TextureAtlasSprite> spriteGetter,
			ModelState transform, ItemOverrides overrides) {
		final Transformation moveFlower = new Transformation(new Vector3f(0F, 0.2F, 0F), null, new Vector3f(0.5F, 0.5F, 0.5F), null);
		Transformation mul = moveFlower.compose(transform.getRotation());
		ModelState newTransform = new ModelState() {
			@Override
			public Transformation getRotation() {
				return mul;
			}

			@Override
			public boolean isUvLocked() {
				return transform.isUvLocked();
			}
		};
		BakedModel bakedFlower = unbakedFlower.bake(baker, spriteGetter, newTransform);

		Map<IslandType, BakedModel> bakedIslands = new HashMap<>();
		for (Map.Entry<IslandType, UnbakedModel> e : unbakedIslands.entrySet()) {
			BakedModel bakedIsland = e.getValue().bake(baker, spriteGetter, transform);
			bakedIslands.put(e.getKey(), bakedIsland);
		}
		return new Baked(bakedFlower, bakedIslands);
	}

	@SuppressWarnings("deprecation") // shut up forge
	public static class Baked implements BakedModel {
		private final BakedModel flower;
		private final Map<IslandType, BakedModel> islands;

		Baked(BakedModel flower, Map<IslandType, BakedModel> islands) {
			this.flower = flower;
			this.islands = islands;
		}

		@Override
		public boolean useAmbientOcclusion() {
			return flower.useAmbientOcclusion();
		}

		@Override
		public boolean isGui3d() {
			return flower.isGui3d();
		}

		@Override
		public boolean usesBlockLight() {
			return flower.usesBlockLight();
		}

		@Override
		public boolean isCustomRenderer() {
			return false;
		}

		@Override
		public TextureAtlasSprite getParticleIcon() {
			return flower.getParticleIcon();
		}

		@Override
		public ItemOverrides getOverrides() {
			return flower.getOverrides();
		}

		@Override
		public ItemTransforms getTransforms() {
			return flower.getTransforms();
		}

		@Override
		public ModelData getModelData(BlockAndTintGetter level, BlockPos pos, BlockState state, ModelData modelData) {
			var be = level.getBlockEntity(pos);
			if (be instanceof FloatingFlowerBlockEntity floating) {
				return ModelData.builder()
						.with(FLOATING_PROPERTY, floating.getFloatingData())
						.build();
			} else if (be instanceof SpecialFlowerBlockEntity special && special.isFloating()) {
				return ModelData.builder()
						.with(FLOATING_PROPERTY, special.getFloatingData())
						.build();
			}
			return modelData;
		}

		@Override
		public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, RandomSource rand) {
			// This shouldn't be called from anywhere on forge (blocks use the other overload,
			// items call getRenderPasses), but implement a default just in case
			return getQuads(state, side, rand, ModelData.EMPTY, RenderType.cutout());
		}

		@Override
		public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side,
				RandomSource rand, ModelData extraData, @Nullable RenderType renderType) {
			IslandType type = BotaniaIslandTypes.GRASS;
			if (extraData.has(FLOATING_PROPERTY)) {
				type = extraData.get(FLOATING_PROPERTY).getIslandType();
			}

			if (renderType != null && state != null && !this.flower.getRenderTypes(state, rand, extraData).contains(renderType)) {
				return islands.get(type).getQuads(state, side, rand, ModelData.EMPTY, renderType);
			}
			List<BakedQuad> flower = this.flower.getQuads(state, side, rand, ModelData.EMPTY, renderType);
			List<BakedQuad> island = islands.get(type).getQuads(state, side, rand, ModelData.EMPTY, renderType);
			List<BakedQuad> ret = new ArrayList<>(flower.size() + island.size());
			ret.addAll(flower);
			ret.addAll(island);
			return ret;
		}

		@Override
		public List<BakedModel> getRenderPasses(ItemStack stack, boolean fabulous) {
			return List.of(flower, islands.get(BotaniaIslandTypes.GRASS));
		}

		@Override
		public ChunkRenderTypeSet getRenderTypes(BlockState state, RandomSource rand, ModelData data) {
			return ChunkRenderTypeSet.union(BakedModel.super.getRenderTypes(state, rand, data), this.flower.getRenderTypes(state, rand, data));
		}
	}

	public enum Loader implements IGeometryLoader<NeoForgeFloatingFlowerModel> {
		INSTANCE;

		@Override
		public NeoForgeFloatingFlowerModel read(JsonObject model, JsonDeserializationContext ctx) {
			BlockModel flower = ctx.deserialize(model.getAsJsonObject("flower"), BlockModel.class);
			return new NeoForgeFloatingFlowerModel(flower);
		}
	}
}
