/*
 * This class is distributed as part of the Botania Mod.
 * Get the Source Code in github:
 * https://github.com/Vazkii/Botania
 *
 * Botania is Open Source and distributed under the
 * Botania License: http://botaniamod.net/license.php
 */

package org.violetmoon.botania.neoforge;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.stream.Stream;

import com.mojang.brigadier.CommandDispatcher;

import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FlowerPotBlock;

import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.fml.event.lifecycle.InterModEnqueueEvent;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.event.AnvilUpdateEvent;
import net.neoforged.neoforge.event.BlockEntityTypeAddBlocksEvent;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeModificationEvent;
import net.neoforged.neoforge.event.entity.EntityEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.EntityTeleportEvent;
import net.neoforged.neoforge.event.entity.item.ItemTossEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.living.LivingEvent;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.CanPlayerSleepEvent;
import net.neoforged.neoforge.event.entity.player.CriticalHitEvent;
import net.neoforged.neoforge.event.entity.player.ItemEntityPickupEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.ExplosionEvent;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.items.wrapper.SidedInvWrapper;
import net.neoforged.neoforge.registries.RegisterEvent;

import org.violetmoon.botania.api.BotaniaAPI;
import org.violetmoon.botania.api.BotaniaRegistries;
import org.violetmoon.botania.api.corporea.CorporeaHelper;
import org.violetmoon.botania.api.entity.attachment.ItemSources;
import org.violetmoon.botania.api.mana.ManaItemHandler;
import org.violetmoon.botania.api.neoforge.BotaniaNeoForgeCapabilities;
import org.violetmoon.botania.api.neoforge.mana.ManaNetworkEvent;
import org.violetmoon.botania.client.fx.BotaniaParticles;
import org.violetmoon.botania.common.BotaniaStats;
import org.violetmoon.botania.common.PlayerAccess;
import org.violetmoon.botania.common.advancements.BotaniaCriteriaTriggers;
import org.violetmoon.botania.common.block.BotaniaBlockFlammability;
import org.violetmoon.botania.common.block.BotaniaBlocks;
import org.violetmoon.botania.common.block.capabilities.FurnaceExoflameHeatable;
import org.violetmoon.botania.common.block.entity.BotaniaBlockEntities;
import org.violetmoon.botania.common.block.entity.CraftyCrateBlockEntity;
import org.violetmoon.botania.common.block.entity.EnderOverseerBlockEntity;
import org.violetmoon.botania.common.block.entity.corporea.CorporeaIndexBlockEntity;
import org.violetmoon.botania.common.block.entity.flower.BotaniaIslandTypes;
import org.violetmoon.botania.common.block.entity.flower.functional.LooniumBlockEntity;
import org.violetmoon.botania.common.block.entity.flower.functional.TigerseyeBlockEntity;
import org.violetmoon.botania.common.block.entity.flower.functional.VinculotusBlockEntity;
import org.violetmoon.botania.common.block.entity.mana.ManaFluxfieldBlockEntity;
import org.violetmoon.botania.common.block.redstring.RedStringInterceptorBlock;
import org.violetmoon.botania.common.brew.BotaniaBrews;
import org.violetmoon.botania.common.brew.BotaniaMobEffects;
import org.violetmoon.botania.common.brew.effect.SoulCrossMobEffect;
import org.violetmoon.botania.common.capabilities.BotaniaCapabilities;
import org.violetmoon.botania.common.command.SkyblockCommand;
import org.violetmoon.botania.common.config.ConfigDataManagerImpl;
import org.violetmoon.botania.common.crafting.BotaniaRecipeTypes;
import org.violetmoon.botania.common.crafting.StateIngredients;
import org.violetmoon.botania.common.entity.BotaniaEntities;
import org.violetmoon.botania.common.entity.GaiaGuardianEntity;
import org.violetmoon.botania.common.handler.BotaniaRecipeIngredientsCache;
import org.violetmoon.botania.common.handler.BotaniaSounds;
import org.violetmoon.botania.common.handler.CommonTickHandler;
import org.violetmoon.botania.common.handler.ContributorList;
import org.violetmoon.botania.common.handler.EquipmentHandler;
import org.violetmoon.botania.common.handler.ManaNetworkHandler;
import org.violetmoon.botania.common.handler.OrechidManager;
import org.violetmoon.botania.common.handler.PaintableBlocksManager;
import org.violetmoon.botania.common.handler.PaintableData;
import org.violetmoon.botania.common.handler.PixieHandler;
import org.violetmoon.botania.common.handler.SleepingHandler;
import org.violetmoon.botania.common.helper.PlayerHelper;
import org.violetmoon.botania.common.impl.BotaniaAPIImpl;
import org.violetmoon.botania.common.impl.corporea.DefaultCorporeaMatchers;
import org.violetmoon.botania.common.integration.corporea.CorporeaNodeDetectors;
import org.violetmoon.botania.common.item.AssemblyHaloItem;
import org.violetmoon.botania.common.item.BotaniaArmorMaterials;
import org.violetmoon.botania.common.item.BotaniaItems;
import org.violetmoon.botania.common.item.ColoredContentsPouchItem;
import org.violetmoon.botania.common.item.CustomCreativeTabContents;
import org.violetmoon.botania.common.item.GrassSeedsItem;
import org.violetmoon.botania.common.item.ResoluteIvyItem;
import org.violetmoon.botania.common.item.SpellbindingClothItem;
import org.violetmoon.botania.common.item.equipment.armor.TerrasteelHelmItem;
import org.violetmoon.botania.common.item.equipment.bauble.BaubleItem;
import org.violetmoon.botania.common.item.equipment.bauble.BenevolentGoddessCharmItem;
import org.violetmoon.botania.common.item.equipment.bauble.CharmOfTheDivaItem;
import org.violetmoon.botania.common.item.equipment.bauble.CloakOfVirtueItem;
import org.violetmoon.botania.common.item.equipment.bauble.FlugelTiaraItem;
import org.violetmoon.botania.common.item.equipment.bauble.RingOfMagnetizationItem;
import org.violetmoon.botania.common.item.equipment.bauble.SojournersSashItem;
import org.violetmoon.botania.common.item.equipment.tool.TerraBladeItem;
import org.violetmoon.botania.common.item.equipment.tool.TerraTruncatorItem;
import org.violetmoon.botania.common.item.relic.RingOfLokiItem;
import org.violetmoon.botania.common.item.rod.ShiftingCrustRodItem;
import org.violetmoon.botania.common.loot.BotaniaLootModifiers;
import org.violetmoon.botania.common.world.BotaniaFeatures;
import org.violetmoon.botania.common.world.SkyblockChunkGenerator;
import org.violetmoon.botania.common.world.SkyblockWorldEvents;
import org.violetmoon.botania.neoforge.attachments.NeoForgeEntityAttachments;
import org.violetmoon.botania.neoforge.block.entity.NeoForgeRedStringContainerBlockEntity;
import org.violetmoon.botania.neoforge.integration.InventorySorterIntegration;
import org.violetmoon.botania.neoforge.integration.corporea.NeoForgeCapCorporeaNodeDetector;
import org.violetmoon.botania.neoforge.integration.curios.CurioIntegration;
import org.violetmoon.botania.neoforge.item.BotaniaNeoforgeDataComponents;
import org.violetmoon.botania.neoforge.item.ExtrapolatedBucketFluidHandler;
import org.violetmoon.botania.neoforge.item.WaterBowlFluidHandler;
import org.violetmoon.botania.neoforge.network.NeoForgePacketHandler;
import org.violetmoon.botania.network.clientbound.ItemLifeTimePacket;
import org.violetmoon.botania.xplat.XplatAbstractions;

import vazkii.patchouli.api.PatchouliAPI;

import static org.violetmoon.botania.api.BotaniaAPI.botaniaRL;

@Mod(BotaniaAPI.MODID)
public class NeoForgeCommonInitializer {
	public NeoForgeCommonInitializer(IEventBus modBus, ModContainer modContainer) {
		// ensure API implementations are loaded
		BotaniaAPI.LOGGER.debug("API instances: {}",
				List.of(BotaniaAPI.instance(), XplatAbstractions.instance(),
						CorporeaHelper.instance(), ManaItemHandler.instance()));

		NeoForgeBotaniaConfig.setup(modContainer);
		EquipmentHandler.init();
		modBus.register(this);
		modBus.addListener(NeoForgePacketHandler::registerPayloadHandlers);
		NeoForgeEntityAttachments.init(modBus);
	}

	@SubscribeEvent
	public void commonSetup(FMLCommonSetupEvent evt) {
		registerEvents();

		evt.enqueueWork(BotaniaBlocks::addDispenserBehaviours);
		evt.enqueueWork(() -> {
			BiConsumer<ResourceLocation, Supplier<? extends Block>> consumer = (resourceLocation, blockSupplier) -> ((FlowerPotBlock) Blocks.FLOWER_POT).addPlant(resourceLocation, blockSupplier);
			BotaniaBlocks.registerFlowerPotPlants(consumer);
		});
		BotaniaItems.registerCauldronInteractions();
		PaintableData.init();
		DefaultCorporeaMatchers.init();
		PlayerHelper.setFakePlayerClass(FakePlayer.class);

		PatchouliAPI.get().registerMultiblock(botaniaRL("alfheim_portal"), org.violetmoon.botania.common.block.entity.AlfheimPortalBlockEntity.MULTIBLOCK.get());
		PatchouliAPI.get().registerMultiblock(BuiltInRegistries.BLOCK.getKey(BotaniaBlocks.TERRESTRIAL_AGGLOMERATION_PLATE), org.violetmoon.botania.common.block.entity.TerrestrialAgglomerationPlateBlockEntity.MULTIBLOCK.get());
		PatchouliAPI.get().registerMultiblock(BuiltInRegistries.BLOCK.getKey(BotaniaBlocks.MANA_ENCHANTER), org.violetmoon.botania.common.block.entity.ManaEnchanterBlockEntity.MULTIBLOCK.get());
		PatchouliAPI.get().registerMultiblock(botaniaRL("gaia_ritual"), GaiaGuardianEntity.ARENA_MULTIBLOCK.get());

		OrechidManager.registerListener();
		PaintableBlocksManager.registerListener();
		BotaniaRecipeIngredientsCache.registerListener();
		ConfigDataManagerImpl.registerListener();
		CraftyCrateBlockEntity.registerListener();
		FurnaceExoflameHeatable.registerListener();
		CorporeaNodeDetectors.register(new NeoForgeCapCorporeaNodeDetector());
	}

	@SubscribeEvent
	private void sendInterModCommunication(InterModEnqueueEvent evt) {
		InventorySorterIntegration.sendImc();
	}

	@SubscribeEvent
	private void createAttributes(EntityAttributeCreationEvent e) {
		BotaniaEntities.registerAttributes((type, builder) -> e.put(type, builder.build()));
	}

	@SubscribeEvent
	private void modifyAttributes(EntityAttributeModificationEvent e) {
		e.add(EntityType.PLAYER, PixieHandler.PIXIE_SPAWN_CHANCE);
	}

	@SubscribeEvent
	private void registryInit(RegisterEvent event) {
		// Core item/block/BE
		runRegistration(event, Registries.SOUND_EVENT, BotaniaSounds::init);
		runRegistration(event, Registries.ARMOR_MATERIAL, BotaniaArmorMaterials::registerArmorMaterials);
		bind(event, Registries.DATA_COMPONENT_TYPE, BotaniaNeoforgeDataComponents::registerComponents);
		bind(event, Registries.BLOCK, consumer -> {
			BotaniaBlocks.registerBlocks(consumer);
			BotaniaBlockFlammability.register();
		});
		bindForItems(event, BotaniaBlocks::registerItemBlocks);
		bind(event, Registries.BLOCK_ENTITY_TYPE, BotaniaBlockEntities::registerTiles);
		bindForItems(event, BotaniaItems::registerItems);

		// GUI and Recipe
		bind(event, Registries.MENU, BotaniaItems::registerMenuTypes);
		bind(event, BotaniaRegistries.STATE_INGREDIENT_TYPE, StateIngredients::submitRegistrations);
		bind(event, Registries.RECIPE_TYPE, BotaniaRecipeTypes::submitRecipeTypes);
		bind(event, Registries.RECIPE_SERIALIZER, BotaniaRecipeTypes::submitRecipeSerializers);

		// Entities
		bind(event, Registries.ENTITY_TYPE, BotaniaEntities::registerEntities);
		runRegistration(event, Registries.ATTRIBUTE, PixieHandler::registerAttribute);
		bind(event, BotaniaRegistries.ITEM_SOURCE, ItemSources::submitRegistrations);

		// Potions
		runRegistration(event, Registries.MOB_EFFECT, BotaniaMobEffects::registerPotions);
		bind(event, BotaniaRegistries.BREWS, BotaniaBrews::submitRegistrations);

		// Worldgen
		bind(event, Registries.FEATURE, BotaniaFeatures::registerFeatures);
		bind(event, Registries.CHUNK_GENERATOR, SkyblockChunkGenerator::submitRegistration);

		// Rest
		bind(event, BotaniaRegistries.ISLAND_TYPES, BotaniaIslandTypes::registerIslandTypes);
		bind(event, Registries.TRIGGER_TYPE, BotaniaCriteriaTriggers::init);
		bind(event, Registries.PARTICLE_TYPE, BotaniaParticles::registerParticles);

		bind(event, Registries.LOOT_CONDITION_TYPE, BotaniaLootModifiers::submitLootConditions);
		bind(event, Registries.LOOT_FUNCTION_TYPE, BotaniaLootModifiers::submitLootFunctions);
		// Vanilla's stat constructor does the registration too, so we use this
		// event only for timing, not for registering
		if (event.getRegistryKey().equals(Registries.CUSTOM_STAT)) {
			// TODO: maybe actually do this the way NeoForge intended
			BotaniaStats.init();
		}

		bind(event, Registries.CREATIVE_MODE_TAB, consumer -> consumer.accept(
				CreativeModeTab.builder()
						.title(Component.translatable("itemGroup.botania").withStyle(style -> style.withColor(ChatFormatting.WHITE)))
						.icon(() -> new ItemStack(BotaniaItems.LEXICA_BOTANIA))
						.withTabsBefore(CreativeModeTabs.SPAWN_EGGS)
						.backgroundTexture(botaniaRL("textures/gui/tab_botania.png"))
						.withSearchBar()
						.build(),
				BotaniaRegistries.BOTANIA_TAB_KEY.location()));
	}

	@SubscribeEvent
	private void registerAdditionalBlockEntityBlocks(BlockEntityTypeAddBlocksEvent event) {
		BotaniaBlockEntities.registerAdditionalBlocks(event::modify);
	}

	private static <T> void runRegistration(RegisterEvent event, ResourceKey<Registry<T>> registryKey, Consumer<Registry<T>> source) {
		Registry<T> registry = event.getRegistry(registryKey);
		if (registry != null) {
			source.accept(registry);
		}
	}

	private static <T> void bind(RegisterEvent event, ResourceKey<Registry<T>> registryKey, Consumer<BiConsumer<T, ResourceLocation>> source) {
		Registry<T> registry = event.getRegistry(registryKey);
		if (registry != null) {
			source.accept((t, rl) -> Registry.register(registry, rl, t));
		}
	}

	private final Set<Item> itemsToAddToCreativeTab = new LinkedHashSet<>();

	private void bindForItems(RegisterEvent event, Consumer<BiConsumer<Item, ResourceLocation>> source) {
		Registry<Item> registry = event.getRegistry(Registries.ITEM);
		if (registry != null) {
			source.accept((t, rl) -> {
				itemsToAddToCreativeTab.add(t);
				Registry.register(registry, rl, t);
			});
		}
	}

	private void registerEvents() {
		IEventBus bus = NeoForge.EVENT_BUS;

		if (XplatAbstractions.INSTANCE.gogLoaded()) {
			bus.addListener((PlayerInteractEvent.RightClickBlock e) -> {
				InteractionResult result = SkyblockWorldEvents.onPlayerInteract(e.getEntity(), e.getLevel(), e.getHand(), e.getHitVec());
				if (result == InteractionResult.SUCCESS) {
					e.setCanceled(true);
					e.setCancellationResult(InteractionResult.SUCCESS);
				}
			});
		}
		bus.addListener((PlayerInteractEvent.LeftClickBlock e) -> ((ShiftingCrustRodItem) BotaniaItems.ROD_OF_THE_SHIFTING_CRUST).onLeftClick(
				e.getEntity(), e.getLevel(), e.getHand(), e.getPos(), e.getFace()));
		bus.addListener((PlayerInteractEvent.LeftClickEmpty e) -> TerraBladeItem.leftClick(e.getItemStack()));
		bus.addListener((AttackEntityEvent e) -> TerraBladeItem.attackEntity(
				e.getEntity(), e.getEntity().level(), InteractionHand.MAIN_HAND, e.getTarget(), null));
		bus.addListener((RegisterCommandsEvent e) -> this.registerCommands(
				e.getDispatcher(), e.getCommandSelection() == Commands.CommandSelection.DEDICATED));
		bus.addListener((CanPlayerSleepEvent e) -> {
			Player.BedSleepingProblem problem = SleepingHandler.trySleep(e.getEntity(), e.getPos());
			if (problem != null) {
				e.setProblem(problem);
			}
		});
		bus.addListener((PlayerEvent.StartTracking e) -> ItemLifeTimePacket.onItemTrack(e.getTarget(), (ServerPlayer) e.getEntity()));
		bus.addListener((ManaNetworkEvent e) -> ManaNetworkHandler.instance.onNetworkEvent(e.getReceiver(), e.getType(), e.getAction()));
		bus.addListener((EntityJoinLevelEvent e) -> {
			if (!e.getLevel().isClientSide()) {
				TigerseyeBlockEntity.pacifyAfterLoad(e.getEntity(), (ServerLevel) e.getLevel());
			}
		});

		bus.addListener((ServerAboutToStartEvent e) -> this.serverAboutToStart(e.getServer()));
		bus.addListener((ServerStoppingEvent e) -> this.serverStopping(e.getServer()));
		bus.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> FlugelTiaraItem.playerLoggedOut((ServerPlayer) e.getEntity()));
		bus.addListener((PlayerEvent.Clone e) -> ResoluteIvyItem.onPlayerRespawn(e.getOriginal(), e.getEntity(), !e.isWasDeath()));
		bus.addListener((LevelTickEvent.Post e) -> {
			if (e.getLevel() instanceof ServerLevel level) {
				CommonTickHandler.onTick(level);
				GrassSeedsItem.onTickEnd(level);
				TerraTruncatorItem.onTickEnd(level);
			}
		});
		bus.addListener((PlayerInteractEvent.RightClickBlock e) -> {
			RedStringInterceptorBlock.onInteract(e.getEntity(), e.getLevel(), e.getHand(), e.getHitVec());
			RingOfLokiItem.onPlayerInteract(e.getEntity(), e.getLevel(), e.getHand(), e.getHitVec());
		});

		bus.addListener(EntityEvent.EntityConstructing.class, NeoForgeEntityAttachments::trackTntSpawning);

		// Below here are events implemented via Mixins on the Fabric side, ordered by Mixin name
		// FabricMixinAnvilMenu
		bus.addListener((AnvilUpdateEvent e) -> {
			if (SpellbindingClothItem.shouldDenyAnvil(e.getLeft(), e.getRight())) {
				e.setCanceled(true);
			}
		});
		// FabricMixinEnderMan
		bus.addListener((EntityTeleportEvent.EnderEntity e) -> {
			if (e.getEntityLiving() instanceof EnderMan em) {
				var newPos = VinculotusBlockEntity.onEndermanTeleport(em, e.getTargetX(), e.getTargetY(), e.getTargetZ());
				if (newPos != null) {
					e.setTargetX(newPos.x());
					e.setTargetY(newPos.y());
					e.setTargetZ(newPos.z());
				}
			}
		});
		// FabricMixinExplosion
		bus.addListener((ExplosionEvent.Detonate e) -> {
			if (BenevolentGoddessCharmItem.shouldProtectExplosion(e.getLevel(), e.getExplosion().center())) {
				e.getExplosion().clearToBlow();
			}
		});
		// FabricMixinItemEntity
		bus.addListener((ItemEntityPickupEvent.Pre e) -> {
			ItemEntity entity = e.getItemEntity();
			if (!entity.hasPickUpDelay() && (entity.getOwner() == null || entity.getOwner() == e.getPlayer())
					&& ColoredContentsPouchItem.onPickupItem(entity, e.getPlayer())) {
				e.setCanPickup(TriState.FALSE);
			}
		});
		// FabricMixinLivingEntity
		{
			bus.addListener((LivingDropsEvent e) -> {
				var living = e.getEntity();
				LooniumBlockEntity.dropLooniumItems(living, stack -> {
					e.getDrops().clear();
					if (!stack.isEmpty()) {
						var ent = new ItemEntity(living.level(), living.getX(), living.getY(), living.getZ(), stack);
						ent.setDefaultPickUpDelay();
						e.getDrops().add(ent);
					}
				});
			});
			bus.addListener((LivingDeathEvent e) -> {
				if (e.getSource().getEntity() instanceof LivingEntity killer) {
					SoulCrossMobEffect.onEntityKill(e.getEntity(), killer);
				}
			});
			bus.addListener((LivingEvent.LivingJumpEvent e) -> SojournersSashItem.onPlayerJump(e.getEntity()));
		}
		// FabricMixinPlayer
		{
			bus.addListener((ItemTossEvent e) -> RingOfMagnetizationItem.onTossItem(e.getPlayer()));
			// TODO parity: Fabric mixes into super.hurt() call in Player::hurt instead
			bus.addListener((LivingIncomingDamageEvent e) -> {
				if (e.getEntity() instanceof Player player) {
					Container worn = EquipmentHandler.getAllWorn(player);
					for (int i = 0; i < worn.getContainerSize(); i++) {
						ItemStack stack = worn.getItem(i);
						if (stack.getItem() instanceof CloakOfVirtueItem cloak) {
							e.setAmount(cloak.onPlayerDamage(player, e.getSource(), e.getAmount()));
						}
					}

					PixieHandler.onDamageTaken(player, e.getSource());
				}
				if (e.getSource().getDirectEntity() instanceof Player player) {
					CharmOfTheDivaItem.onEntityDamaged(player, e.getEntity());
				}
			});
			bus.addListener((PlayerTickEvent.Pre e) -> {
				Player player = e.getEntity();
				FlugelTiaraItem.updatePlayerFlyStatus(player);
				SojournersSashItem.tickBelt(player);
				if (!player.level().isClientSide()) {
					EnderOverseerBlockEntity.checkLookingAtEnderOverseer(player);
				}
			});
			bus.addListener((LivingFallEvent e) -> {
				if (e.getEntity() instanceof Player player) {
					e.setDistance(SojournersSashItem.onPlayerFall(player, e.getDistance()));
				}
			});
			bus.addListener(EventPriority.LOW, (CriticalHitEvent e) -> {
				if (e.getEntity().level().isClientSide()
						|| !e.isCriticalHit()
						|| !TerrasteelHelmItem.hasTerraArmorSet(e.getEntity())
						|| !(e.getTarget() instanceof LivingEntity target)) {
					return;
				}
				e.setDamageMultiplier(e.getDamageMultiplier() * TerrasteelHelmItem.getCritDamageMult(e.getEntity()));
				((PlayerAccess) e.getEntity()).botania$setCritTarget(target);
			});

		}
		// FabricMixinResultSlot
		bus.addListener((PlayerEvent.ItemCraftedEvent e) -> AssemblyHaloItem.onItemCrafted(e.getEntity(), e.getInventory()));
	}

	@SubscribeEvent(priority = EventPriority.HIGHEST)
	private void createCapabilities(RegisterCapabilitiesEvent e) {
		BotaniaCapabilities.registerCapabilityTypes(BotaniaNeoForgeCapabilities.getRegistration());
	}

	@SubscribeEvent(priority = EventPriority.LOWEST)
	private void attachFallbackCapabilities(RegisterCapabilitiesEvent e) {
		BotaniaCapabilities.registerCapabilityFallbackProviders(BotaniaNeoForgeCapabilities.getProviderRegistration(e));
	}

	@SubscribeEvent
	private void attachCapabilities(RegisterCapabilitiesEvent e) {
		BotaniaCapabilities.registerCapabilityProviders(BotaniaNeoForgeCapabilities.getProviderRegistration(e));

		// NeoForge-specific implementations
		if (EquipmentHandler.instance instanceof CurioIntegration ci) {
			Item[] baubleItems = BuiltInRegistries.ITEM.stream()
					.filter(item -> item instanceof BaubleItem)
					.toArray(Item[]::new);
			ci.initCapability(e, baubleItems);
		}

		e.registerItem(Capabilities.FluidHandler.ITEM,
				(stack, context) -> new WaterBowlFluidHandler(stack),
				BotaniaItems.WATER_BOWL
		);
		e.registerItem(Capabilities.FluidHandler.ITEM,
				(stack, context) -> new ExtrapolatedBucketFluidHandler(stack),
				BotaniaItems.EXTRAPOLATED_BUCKET
		);

		Stream.of(BotaniaBlockEntities.RED_STRINGED_CONTAINER, BotaniaBlockEntities.RED_STRINGED_DISPENSER)
				.forEach(blockEntityType -> e.registerBlockEntity(
						Capabilities.ItemHandler.BLOCK, blockEntityType,
						NeoForgeRedStringContainerBlockEntity::getItemHandler));

		// apparently NeoForge needs a hint that these have automation-accessible storage
		Stream.of(
				BotaniaBlockEntities.MANA_PRISM, BotaniaBlockEntities.MANA_SPREADER,
				BotaniaBlockEntities.HOVERING_HOURGLASS, BotaniaBlockEntities.INCENSE_PLATE,
				BotaniaBlockEntities.OPEN_CRATE, BotaniaBlockEntities.SPARK_TINKERER, BotaniaBlockEntities.TINY_POTATO
		).forEach(blockEntityType -> e.registerBlockEntity(
				Capabilities.ItemHandler.BLOCK, blockEntityType, SidedInvWrapper::new));

		e.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, BotaniaBlockEntities.MANA_FLUXFIELD,
				// we only provide a view of the energy level, no interaction allowed
				(gen, context) -> new IEnergyStorage() {
					@Override
					public int getEnergyStored() {
						return gen.getEnergy();
					}

					@Override
					public int getMaxEnergyStored() {
						return ManaFluxfieldBlockEntity.MAX_ENERGY;
					}

					@Override
					public boolean canExtract() {
						return false;
					}

					@Override
					public int extractEnergy(int maxExtract, boolean simulate) {
						return 0;
					}

					@Override
					public int receiveEnergy(int maxReceive, boolean simulate) {
						return 0;
					}

					@Override
					public boolean canReceive() {
						return false;
					}
				});
	}

	private void serverAboutToStart(MinecraftServer server) {
		if (BotaniaAPI.instance().getClass() != BotaniaAPIImpl.class) {
			String clname = BotaniaAPI.instance().getClass().getName();
			throw new IllegalAccessError("The Botania API has been overriden. "
					+ "This will cause crashes and compatibility issues, and that's why it's marked as"
					+ " \"Do not Override\". Whoever had the brilliant idea of overriding it needs to go"
					+ " back to elementary school and learn to read. (Actual classname: " + clname + ")");
		}

		if (server.isDedicatedServer()) {
			ContributorList.firstStart();
		}
	}

	private void registerCommands(CommandDispatcher<CommandSourceStack> dispatcher, boolean dedicated) {
		if (XplatAbstractions.INSTANCE.gogLoaded()) {
			SkyblockCommand.register(dispatcher);
		}
	}

	private void serverStopping(MinecraftServer server) {
		CorporeaIndexBlockEntity.clearIndexCache();
	}

	@SubscribeEvent
	private void addItemsToCreativeTab(BuildCreativeModeTabContentsEvent e) {
		if (e.getTabKey() == BotaniaRegistries.BOTANIA_TAB_KEY) {
			for (Item item : this.itemsToAddToCreativeTab) {
				if (item instanceof CustomCreativeTabContents cc) {
					cc.addToCreativeTab(item, e);
				} else if (item instanceof BlockItem bi && bi.getBlock() instanceof CustomCreativeTabContents cc) {
					cc.addToCreativeTab(item, e);
				} else {
					e.accept(item);
				}
			}
		}
	}
}
