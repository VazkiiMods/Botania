/*
 * This class is distributed as part of the Botania Mod.
 * Get the Source Code in github:
 * https://github.com/Vazkii/Botania
 *
 * Botania is Open Source and distributed under the
 * Botania License: http://botaniamod.net/license.php
 */

package org.violetmoon.botania.neoforge.client.model;

import java.util.function.Function;

import com.mojang.math.Transformation;

import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.Material;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.ModelState;
import net.minecraft.client.resources.model.UnbakedModel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;

import net.neoforged.neoforge.client.model.geometry.IGeometryBakingContext;
import net.neoforged.neoforge.client.model.geometry.IGeometryLoader;
import net.neoforged.neoforge.client.model.geometry.IUnbakedGeometry;

import org.violetmoon.botania.client.model.ManaBlasterBakedModel;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonObject;

public class NeoForgeManaBlasterModel implements IUnbakedGeometry<NeoForgeManaBlasterModel> {
	private final ResourceLocation gunNoClip, gunClip;

	public NeoForgeManaBlasterModel(ResourceLocation gunNoClip, ResourceLocation gunClip) {
		this.gunNoClip = gunNoClip;
		this.gunClip = gunClip;
	}

	@Override
	public void resolveParents(Function<ResourceLocation, UnbakedModel> modelGetter, IGeometryBakingContext context) {
		modelGetter.apply(this.gunNoClip).resolveParents(modelGetter);
		modelGetter.apply(this.gunClip).resolveParents(modelGetter);
	}

	@Override
	public BakedModel bake(IGeometryBakingContext context, ModelBaker baker, Function<Material, TextureAtlasSprite> spriteGetter,
			ModelState modelState, ItemOverrides overrides) {
		Transformation transform = context.getRootTransform();
		ModelState state = new ModelState() {
			@Override
			public Transformation getRotation() {
				return transform;
			}
		};
		return ManaBlasterBakedModel.create(baker, this.gunNoClip, this.gunClip, state);
	}

	public enum Loader implements IGeometryLoader<NeoForgeManaBlasterModel> {
		INSTANCE;

		@Override
		public NeoForgeManaBlasterModel read(JsonObject json, JsonDeserializationContext deserializationContext) {
			return new NeoForgeManaBlasterModel(
					ResourceLocation.parse(GsonHelper.getAsString(json, "mana_blaster_noclip")),
					ResourceLocation.parse(GsonHelper.getAsString(json, "mana_blaster_clip"))
			);
		}
	}

}
