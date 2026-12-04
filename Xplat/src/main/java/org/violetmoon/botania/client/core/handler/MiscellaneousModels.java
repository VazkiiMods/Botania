/*
 * This class is distributed as part of the Botania Mod.
 * Get the Source Code in github:
 * https://github.com/Vazkii/Botania
 *
 * Botania is Open Source and distributed under the
 * Botania License: http://botaniamod.net/license.php
 */
package org.violetmoon.botania.client.core.handler;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelBakery;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;

import org.violetmoon.botania.api.BotaniaAPI;
import org.violetmoon.botania.client.lib.ResourcesLib;
import org.violetmoon.botania.client.model.TinyPotatoModel;
import org.violetmoon.botania.client.render.blockentity.CorporeaCrystalCubeBlockEntityRenderer;
import org.violetmoon.botania.client.render.blockentity.ManaPumpBlockEntityRenderer;
import org.violetmoon.botania.client.render.blockentity.ManaSpreaderBlockEntityRenderer;
import org.violetmoon.botania.client.xplat.ClientXplatAbstractions;
import org.violetmoon.botania.common.block.BotaniaBlocks;
import org.violetmoon.botania.common.item.equipment.bauble.FlugelTiaraItem;
import org.violetmoon.botania.common.item.equipment.bauble.ThirdEyeItem;
import org.violetmoon.botania.common.item.relic.KeyOfTheKingsLawItem;
import org.violetmoon.botania.common.lib.LibBlockNames;

import org.jetbrains.annotations.Nullable;
import org.jetbrains.annotations.UnknownNullability;

import static org.violetmoon.botania.api.BotaniaAPI.botaniaRL;

public class MiscellaneousModels {
	private static final ResourceLocation goldfishModelId = botaniaRL("icon/goldfish");
	private static final ResourceLocation phiFlowerModelId = botaniaRL("icon/phiflower");
	private static final ResourceLocation nerfBatModelId = botaniaRL("icon/nerfbat");
	private static final ResourceLocation bloodPendantChainId = botaniaRL("icon/tainted_blood_pendant_chain");
	private static final ResourceLocation bloodPendantGemId = botaniaRL("icon/tainted_blood_pendant_gem");
	private static final ResourceLocation[] kingKeyWeaponModelIds = IntStream.range(0, KeyOfTheKingsLawItem.WEAPON_TYPES)
			.mapToObj(i -> botaniaRL("icon/gate_weapon_" + i)).toArray(ResourceLocation[]::new);
	private static final ResourceLocation terrasteelHelmWillModelId = botaniaRL("icon/will_flame");
	private static final ResourceLocation[] thirdEyeLayerIds = IntStream.range(0, ThirdEyeItem.Renderer.NUM_LAYERS)
			.mapToObj(i -> botaniaRL("icon/third_eye_" + i)).toArray(ResourceLocation[]::new);
	private static final ResourceLocation pyroclastGemId = botaniaRL("icon/pyroclast_pendant_gem");
	private static final ResourceLocation crimsonGemId = botaniaRL("icon/crimson_pendant_gem");
	private static final ResourceLocation itemFinderGemId = botaniaRL("icon/the_spectator_gem");
	private static final ResourceLocation cirrusGemId = botaniaRL("icon/cirrus_amulet_gem");
	private static final ResourceLocation nimbusGemId = botaniaRL("icon/nimbus_amulet_gem");
	private static final ResourceLocation snowflakePendantGemId = botaniaRL("icon/snowflake_pendant_gem");
	private static final ResourceLocation[] tiaraWingIconIds = IntStream.range(0, FlugelTiaraItem.WING_TYPES)
			.mapToObj(i -> botaniaRL("icon/tiara_wing_" + (i + 1))).toArray(ResourceLocation[]::new);

	public static final MiscellaneousModels INSTANCE = new MiscellaneousModels();

	private final Map<ResourceLocation, Function<BakedModel, BakedModel>> afterBakeModifiers;
	private final Map<ResourceLocation, Consumer<BakedModel>> modelConsumers;

	public boolean registeredModels = false;

	public final BakedModel[] tiaraWingIcons;
	public final BakedModel[] thirdEyeLayers;

	@UnknownNullability
	public BakedModel goldfishModel,
			phiFlowerModel,
			nerfBatModel,
			bloodPendantChain,
			bloodPendantGem,
			snowflakePendantGem,
			itemFinderGem,
			pyroclastGem,
			crimsonGem,
			cirrusGem,
			nimbusGem,
			terrasteelHelmWillModel;

	public final BakedModel[] kingKeyWeaponModels;

	public void onModelRegister(ResourceManager rm, Consumer<ResourceLocation> consumer) {
		modelConsumers.keySet().forEach(consumer);

		registerTaters(rm, consumer);
		registerSpreaderComponents(consumer);
		consumer.accept(CorporeaCrystalCubeBlockEntityRenderer.CUBE_MODEL_ID);
		consumer.accept(ManaPumpBlockEntityRenderer.PUMP_HEAD_ID);

		if (!registeredModels) {
			registeredModels = true;
		}
	}

	private void registerSpreaderComponents(Consumer<ResourceLocation> consumer) {
		Stream.of(BotaniaBlocks.MANA_SPREADER, BotaniaBlocks.PULSE_MANA_SPREADER,
				BotaniaBlocks.ELVEN_MANA_SPREADER, BotaniaBlocks.GAIA_MANA_SPREADER
		)
				.flatMap(spreader -> Stream
						.of(spreader.getSpreaderModelId(), spreader.getCoreModelId(), spreader.getScaffoldingModelId()))
				.distinct()
				.forEach(consumer);
		ManaSpreaderBlockEntityRenderer.WOOL_PADDING_IDS.values().forEach(consumer);
	}

	private static void registerTaters(ResourceManager rm, Consumer<ResourceLocation> consumer) {
		for (ResourceLocation model : rm.listResources(ResourcesLib.PREFIX_MODELS + ResourcesLib.PREFIX_TINY_POTATO, s -> s.getPath().endsWith(ResourcesLib.ENDING_JSON)).keySet()) {
			if (BotaniaAPI.MODID.equals(model.getNamespace())) {
				String path = model.getPath();
				path = path.substring(ResourcesLib.PREFIX_MODELS.length(), path.length() - ResourcesLib.ENDING_JSON.length());
				consumer.accept(botaniaRL(path));
			}
		}
	}

	// NeoForge
	public void onModelBake(ModelBakery loader, Map<ModelResourceLocation, BakedModel> map) {
		if (!registeredModels) {
			BotaniaAPI.LOGGER.error("Additional models failed to register! Aborting baking models to avoid early crashing.");
			return;
		}
		afterBakeModifiers.forEach((resourceLocation, afterBakeModifier) -> map
				.computeIfPresent(new ModelResourceLocation(resourceLocation, ""),
						(resourceLoc, bakedModel) -> afterBakeModifier.apply(bakedModel)));
		modelConsumers.forEach((resourceLocation, bakedModelConsumer) -> bakedModelConsumer
				.accept(map.get(new ModelResourceLocation(resourceLocation, "standalone"))));
	}

	// Fabric
	public BakedModel modifyModelAfterbake(BakedModel bakedModel, @Nullable ResourceLocation id) {
		if (id == null) {
			return bakedModel;
		}
		modelConsumers.getOrDefault(id, model -> {}).accept(bakedModel);
		return afterBakeModifiers.getOrDefault(stripBlockPrefix(id), Function.identity()).apply(bakedModel);
	}

	private ResourceLocation stripBlockPrefix(ResourceLocation id) {
		String path = id.getPath();
		return ResourceLocation.fromNamespaceAndPath(id.getNamespace(), path.startsWith("block/") ? path.substring(6) : path);
	}

	private MiscellaneousModels() {
		afterBakeModifiers = new HashMap<>();
		afterBakeModifiers.put(botaniaRL(LibBlockNames.PLATFORM_ABSTRUSE), ClientXplatAbstractions.INSTANCE::wrapPlatformModel);
		afterBakeModifiers.put(botaniaRL(LibBlockNames.PLATFORM_SPECTRAL), ClientXplatAbstractions.INSTANCE::wrapPlatformModel);
		afterBakeModifiers.put(botaniaRL(LibBlockNames.PLATFORM_INFRANGIBLE), ClientXplatAbstractions.INSTANCE::wrapPlatformModel);
		afterBakeModifiers.put(botaniaRL(LibBlockNames.TINY_POTATO), TinyPotatoModel::new);

		modelConsumers = new HashMap<>();

		modelConsumers.put(goldfishModelId, bakedModel -> this.goldfishModel = bakedModel);
		modelConsumers.put(phiFlowerModelId, bakedModel -> this.phiFlowerModel = bakedModel);
		modelConsumers.put(nerfBatModelId, bakedModel -> this.nerfBatModel = bakedModel);
		modelConsumers.put(bloodPendantChainId, bakedModel -> this.bloodPendantChain = bakedModel);
		modelConsumers.put(bloodPendantGemId, bakedModel -> this.bloodPendantGem = bakedModel);
		modelConsumers.put(terrasteelHelmWillModelId, bakedModel -> this.terrasteelHelmWillModel = bakedModel);
		modelConsumers.put(pyroclastGemId, bakedModel -> this.pyroclastGem = bakedModel);
		modelConsumers.put(crimsonGemId, bakedModel -> this.crimsonGem = bakedModel);
		modelConsumers.put(itemFinderGemId, bakedModel -> this.itemFinderGem = bakedModel);
		modelConsumers.put(cirrusGemId, bakedModel -> this.cirrusGem = bakedModel);
		modelConsumers.put(nimbusGemId, bakedModel -> this.nimbusGem = bakedModel);
		modelConsumers.put(snowflakePendantGemId, bakedModel -> this.snowflakePendantGem = bakedModel);

		kingKeyWeaponModels = getBakedModels(modelConsumers, kingKeyWeaponModelIds);
		thirdEyeLayers = getBakedModels(modelConsumers, thirdEyeLayerIds);
		tiaraWingIcons = getBakedModels(modelConsumers, tiaraWingIconIds);
	}

	private static BakedModel[] getBakedModels(Map<ResourceLocation, Consumer<BakedModel>> consumers, ResourceLocation[] ids) {
		final BakedModel[] bakedModels = new BakedModel[ids.length];
		for (int i = 0; i < ids.length; i++) {
			int index = i;
			consumers.put(ids[index], bakedModel -> bakedModels[index] = bakedModel);
		}
		return bakedModels;
	}
}
