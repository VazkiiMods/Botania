/*
 * This class is distributed as part of the Botania Mod.
 * Get the Source Code in github:
 * https://github.com/Vazkii/Botania
 *
 * Botania is Open Source and distributed under the
 * Botania License: http://botaniamod.net/license.php
 */

package org.violetmoon.botania.fabric.client.model;

import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.function.Function;

import net.minecraft.client.renderer.block.model.BlockModel;
import net.minecraft.client.renderer.block.model.ItemTransforms;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.Material;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.ModelState;
import net.minecraft.client.resources.model.UnbakedModel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;

import org.violetmoon.botania.client.model.ManaBlasterBakedModel;
import org.violetmoon.botania.client.xplat.ClientXplatAbstractions;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import org.jetbrains.annotations.Nullable;

/*
 * NB: We extend BlockModel only as an artifact of where we inject our mixin.
 * Pretty much all of the data of the superclass is ignored.
 */
public class FabricManaBlasterModel extends BlockModel {
	private final ResourceLocation gunNoClip, gunClip;

	public FabricManaBlasterModel(ResourceLocation gunNoClip, ResourceLocation gunClip) {
		super(null, Collections.emptyList(), Collections.emptyMap(), false, GuiLight.SIDE, ItemTransforms.NO_TRANSFORMS, Collections.emptyList());
		this.gunNoClip = gunNoClip;
		this.gunClip = gunClip;
	}

	@Override
	public Collection<ResourceLocation> getDependencies() {
		return List.of(this.gunNoClip, this.gunClip);
	}

	@Override
	public void resolveParents(Function<ResourceLocation, UnbakedModel> modelGetter) {
		modelGetter.apply(this.gunNoClip).resolveParents(modelGetter);
		modelGetter.apply(this.gunClip).resolveParents(modelGetter);
	}

	@Nullable
	@Override
	public BakedModel bake(ModelBaker baker, Function<Material, TextureAtlasSprite> spriteGetter,
			ModelState state) {

		return ManaBlasterBakedModel.create(
				baker,
				this.gunNoClip, this.gunClip,
				state);
	}

	@Nullable
	public static FabricManaBlasterModel hookModelLoad(JsonElement jsonElement) {
		JsonObject json = jsonElement.getAsJsonObject();
		JsonElement loader = json.get("loader");
		if (loader != null && loader.isJsonPrimitive()
				&& loader.getAsString().equals(ClientXplatAbstractions.MANA_GUN_MODEL_LOADER_ID.toString())) {
			return new FabricManaBlasterModel(
					ResourceLocation.parse(GsonHelper.getAsString(json, "mana_blaster_noclip")),
					ResourceLocation.parse(GsonHelper.getAsString(json, "mana_blaster_clip"))
			);
		}
		return null;
	}
}
