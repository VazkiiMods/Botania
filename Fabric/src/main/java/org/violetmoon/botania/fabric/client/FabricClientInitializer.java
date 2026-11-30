/*
 * This class is distributed as part of the Botania Mod.
 * Get the Source Code in github:
 * https://github.com/Vazkii/Botania
 *
 * Botania is Open Source and distributed under the
 * Botania License: http://botaniamod.net/license.php
 */

package org.violetmoon.botania.fabric.client;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.Item;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.fabricmc.fabric.api.client.particle.v1.ParticleFactoryRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.ArmorRenderer;
import net.fabricmc.fabric.api.client.rendering.v1.BuiltinItemRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.ColorProviderRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.CoreShaderRegistrationCallback;
import net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback;
import net.fabricmc.fabric.api.client.rendering.v1.TooltipComponentCallback;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;

import org.violetmoon.botania.api.BotaniaAPI;
import org.violetmoon.botania.api.BotaniaAPIClient;
import org.violetmoon.botania.api.fabric.BotaniaFabricCapabilities;
import org.violetmoon.botania.client.BotaniaClientCapabilities;
import org.violetmoon.botania.client.BotaniaItemProperties;
import org.violetmoon.botania.client.core.handler.ClientTickHandler;
import org.violetmoon.botania.client.core.handler.CorporeaInputHandler;
import org.violetmoon.botania.client.core.handler.KonamiHandler;
import org.violetmoon.botania.client.core.handler.MiscellaneousModels;
import org.violetmoon.botania.client.core.helper.CoreShaders;
import org.violetmoon.botania.client.core.proxy.ClientProxy;
import org.violetmoon.botania.client.fx.BotaniaParticles;
import org.violetmoon.botania.client.gui.HUDHandler;
import org.violetmoon.botania.client.gui.ManaBarTooltipComponent;
import org.violetmoon.botania.client.gui.TooltipHandler;
import org.violetmoon.botania.client.gui.bag.ColoredContentsPouchScreen;
import org.violetmoon.botania.client.gui.box.TrinketCaseScreen;
import org.violetmoon.botania.client.gui.enderhand.HandOfEnderScreen;
import org.violetmoon.botania.client.integration.ears.EarsIntegration;
import org.violetmoon.botania.client.model.BotaniaLayerDefinitions;
import org.violetmoon.botania.client.model.armor.ArmorModels;
import org.violetmoon.botania.client.render.BlockRenderLayers;
import org.violetmoon.botania.client.render.ColorHandler;
import org.violetmoon.botania.client.render.entity.EntityRenderers;
import org.violetmoon.botania.client.xplat.ClientXplatAbstractions;
import org.violetmoon.botania.common.item.BotaniaItems;
import org.violetmoon.botania.common.item.equipment.armor.ManasteelArmorItem;
import org.violetmoon.botania.fabric.network.FabricPacketHandler;
import org.violetmoon.botania.xplat.XplatAbstractions;

import vazkii.patchouli.api.BookDrawScreenCallback;

public class FabricClientInitializer implements ClientModInitializer {

	public FabricClientInitializer() {
		// This happens before all mods' client initializations.
		// It doesn't involve "real" registries, so doing this here should hopefully be fine.
		BotaniaClientCapabilities.registerCapabilityTypes(BotaniaFabricCapabilities.getLookupRegistration());
	}

	@Override
	public void onInitializeClient() {
		// ensure API implementations are loaded
		BotaniaAPI.LOGGER.debug("Client API instances: {}",
				List.of(BotaniaAPIClient.instance(), ClientXplatAbstractions.instance()));

		CoreShaderRegistrationCallback.EVENT.register(ctx -> CoreShaders.init((id, vertexFormat, onLoaded) -> {
			try {
				ctx.register(id, vertexFormat, onLoaded);
			} catch (IOException e) {
				throw new UncheckedIOException(e);
			}
		}
		));
		FabricPacketHandler.initClient();

		// Guis
		MenuScreens.register(BotaniaItems.COLORED_CONTENTS_POUCH_MENU_TYPE, ColoredContentsPouchScreen::new);
		MenuScreens.register(BotaniaItems.TRINKET_CASE_MENU_TYPE, TrinketCaseScreen::new);
		MenuScreens.register(BotaniaItems.HAND_OF_ENDER_MENU_TYPE, HandOfEnderScreen::new);

		// Blocks and Items
		ModelLoadingPlugin.register(pluginContext -> {
			MiscellaneousModels.INSTANCE.onModelRegister(Minecraft.getInstance().getResourceManager(), pluginContext::addModels);
			pluginContext.modifyModelAfterBake().register((bakedModel, context) -> MiscellaneousModels.INSTANCE.modifyModelAfterbake(bakedModel, context.resourceId()));
		});
		BlockRenderLayers.init(BlockRenderLayerMap.INSTANCE::putBlock);
		BotaniaItemProperties.init(ItemProperties::register);

		// BE/Entity Renderer
		BotaniaLayerDefinitions.init((loc, supplier) -> EntityModelLayerRegistry.registerModelLayer(loc, supplier::get));
		EntityRenderers.registerBlockEntityRenderers(BlockEntityRenderers::register);
		for (var pair : EntityRenderers.BE_ITEM_RENDERER_FACTORIES.entrySet()) {
			var block = pair.getKey();
			var renderer = pair.getValue().apply(block);
			BuiltinItemRendererRegistry.INSTANCE.register(block, renderer::render);
		}
		EntityRenderers.registerEntityRenderers(EntityRendererRegistry::register);
		LivingEntityFeatureRendererRegistrationCallback.EVENT.register(this::initAuxiliaryRender);

		BotaniaParticles.FactoryHandler.registerFactories(new BotaniaParticles.FactoryHandler.Consumer() {
			@Override
			public <T extends ParticleOptions> void register(ParticleType<T> type, Function<SpriteSet, ParticleProvider<T>> constructor) {
				ParticleFactoryRegistry.getInstance().register(type, constructor::apply);
			}
		});

		// Events
		BookDrawScreenCallback.EVENT.register(KonamiHandler::renderBook);
		ClientLifecycleEvents.CLIENT_STARTED.register(this::loadComplete);
		ClientTickEvents.END_CLIENT_TICK.register(ClientTickHandler::clientTickEnd);
		ClientTickEvents.END_CLIENT_TICK.register(KonamiHandler::clientTick);
		HudRenderCallback.EVENT.register(HUDHandler::onDrawExperienceBarPost);
		HudRenderCallback.EVENT.register(HUDHandler::onDrawAirLevelPost);
		ItemTooltipCallback.EVENT.register(TooltipHandler::onTooltipEvent);
		ScreenEvents.AFTER_INIT.register((client, screen, scaledWidth, scaledHeight) -> ScreenKeyboardEvents.beforeKeyPress(screen)
				.register((screen2, key, scancode, modifiers) -> CorporeaInputHandler.buttonPressed(key, scancode)));
		TooltipComponentCallback.EVENT.register(ManaBarTooltipComponent::tryConvert);

		// Etc
		ClientProxy.initSeasonal();
		ClientProxy.initKeybindings(KeyBindingHelper::registerKeyBinding);

		registerArmors();
		registerCapabilities();

		if (XplatAbstractions.INSTANCE.isModLoaded("ears")) {
			EarsIntegration.register();
		}
	}

	private static void registerCapabilities() {
		BotaniaClientCapabilities.registerCapabilityProviders(BotaniaFabricCapabilities.getProviderRegistration());
		BotaniaClientCapabilities.registerCapabilityFallbackProviders(BotaniaFabricCapabilities.getProviderRegistration());
	}

	private static void registerArmors() {
		Map<Item, ArmorMaterial.Layer> armors = new LinkedHashMap<>();
		for (var entry : BuiltInRegistries.ITEM.entrySet()) {
			Item item = entry.getValue();
			ResourceLocation id = entry.getKey().location();
			if (item instanceof ManasteelArmorItem armor
					&& id.getNamespace().equals(BotaniaAPI.MODID)) {
				armors.put(armor, armor.getMaterial().value().layers().getFirst());
			}
		}

		ArmorRenderer renderer = (matrices, vertexConsumers, stack, entity, slot, light, contextModel) -> {
			ManasteelArmorItem armor = (ManasteelArmorItem) stack.getItem();
			var model = ArmorModels.get(stack);
			var texture = armor.getArmorTexture(stack, entity, slot, armors.get(stack.getItem()), false);
			if (model != null) {
				contextModel.copyPropertiesTo(model);
				ArmorRenderer.renderPart(matrices, vertexConsumers, light, stack, model, texture);
			}
		};
		ArmorRenderer.register(renderer, armors.keySet().toArray(Item[]::new));
	}

	private void loadComplete(Minecraft mc) {
		ColorHandler.submitBlocks(ColorProviderRegistry.BLOCK::register);
		ColorHandler.submitItems(ColorProviderRegistry.ITEM::register);
	}

	private void initAuxiliaryRender(EntityType<? extends LivingEntity> type, LivingEntityRenderer<?, ?> renderer,
			LivingEntityFeatureRendererRegistrationCallback.RegistrationHelper helper, EntityRendererProvider.Context ctx) {
		if (type == EntityType.PLAYER && renderer instanceof PlayerRenderer playerRenderer) {
			EntityRenderers.addAuxiliaryPlayerRenders(playerRenderer, helper::register);
		}
	}
}
