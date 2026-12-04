/*
 * This class is distributed as part of the Botania Mod.
 * Get the Source Code in github:
 * https://github.com/Vazkii/Botania
 *
 * Botania is Open Source and distributed under the
 * Botania License: http://botaniamod.net/license.php
 */
package org.violetmoon.botania.fabric.client.model;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Supplier;

import com.mojang.math.Transformation;

import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.BlockModel;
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

import net.fabricmc.fabric.api.renderer.v1.model.ForwardingBakedModel;
import net.fabricmc.fabric.api.renderer.v1.render.RenderContext;

import org.violetmoon.botania.api.BotaniaAPI;
import org.violetmoon.botania.api.block.entity.IslandType;
import org.violetmoon.botania.client.xplat.ClientXplatAbstractions;
import org.violetmoon.botania.common.block.entity.flower.BotaniaIslandTypes;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

/*
 * NB: We extend BlockModel only as an artifact of where we inject our mixin.
 * Pretty much all of the data of the superclass is ignored.
 */
public class FabricFloatingFlowerModel extends BlockModel {
	private final UnbakedModel unbakedFlower;
	private final Map<IslandType, UnbakedModel> unbakedIslands = new HashMap<>();

	private FabricFloatingFlowerModel(UnbakedModel flower) {
		super(null, Collections.emptyList(), Collections.emptyMap(), false, GuiLight.SIDE, ItemTransforms.NO_TRANSFORMS, Collections.emptyList());
		this.unbakedFlower = flower;
	}

	@Override
	public Collection<ResourceLocation> getDependencies() {
		return Collections.emptyList();
	}

	@Override
	public void resolveParents(Function<ResourceLocation, UnbakedModel> modelGetter) {
		this.unbakedFlower.resolveParents(modelGetter);
		BotaniaAPI.instance().getIslandTypeRegistry().stream().forEach(islandType -> {
			UnbakedModel islandModel = modelGetter.apply(islandType.islandModel());
			islandModel.resolveParents(modelGetter);
			this.unbakedIslands.put(islandType, islandModel);
		});
	}

	@Override
	public BakedModel bake(ModelBaker baker, BlockModel model, Function<Material, TextureAtlasSprite> spriteGetter,
			ModelState transform, boolean guiLight3d) {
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

	public static class Baked extends ForwardingBakedModel {
		private final Map<IslandType, BakedModel> islands;

		Baked(BakedModel flower, Map<IslandType, BakedModel> islands) {
			this.wrapped = flower;
			this.islands = islands;
		}

		@Override
		public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, RandomSource rand) {
			List<BakedQuad> flower = wrapped.getQuads(null, null, rand);
			List<BakedQuad> island = islands.get(BotaniaIslandTypes.GRASS).getQuads(null, null, rand);
			List<BakedQuad> ret = new ArrayList<>(flower.size() + island.size());
			ret.addAll(flower);
			ret.addAll(island);
			return ret;
		}

		@Override
		public boolean isVanillaAdapter() {
			return false;
		}

		@Override
		public void emitItemQuads(ItemStack stack, Supplier<RandomSource> randomSupplier, RenderContext context) {
			wrapped.emitItemQuads(stack, randomSupplier, context);
			islands.get(BotaniaIslandTypes.GRASS).emitItemQuads(stack, randomSupplier, context);
		}

		@Override
		public void emitBlockQuads(BlockAndTintGetter blockView, BlockState state, BlockPos pos, Supplier<RandomSource> randomSupplier, RenderContext context) {
			wrapped.emitBlockQuads(blockView, state, pos, randomSupplier, context);
			Object data = blockView.getBlockEntityRenderData(pos);
			islands.get(data instanceof IslandType type ? type : BotaniaIslandTypes.GRASS)
					.emitBlockQuads(blockView, state, pos, randomSupplier, context);
		}
	}

	@Nullable
	public static FabricFloatingFlowerModel hookModelLoad(JsonElement jsonElement, JsonDeserializationContext context) {
		JsonObject json = jsonElement.getAsJsonObject();
		JsonElement loader = json.get("loader");
		if (loader != null && loader.isJsonPrimitive()
				&& loader.getAsString().equals(ClientXplatAbstractions.FLOATING_FLOWER_MODEL_LOADER_ID.toString())) {
			BlockModel flowerModel = context.deserialize(json.getAsJsonObject("flower"), BlockModel.class);
			return new FabricFloatingFlowerModel(flowerModel);
		}
		return null;
	}
}
