/*
 * This class is distributed as part of the Botania Mod.
 * Get the Source Code in github:
 * https://github.com/Vazkii/Botania
 *
 * Botania is Open Source and distributed under the
 * Botania License: http://botaniamod.net/license.php
 */
package org.violetmoon.botania.common.block.entity.flower.functional;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.stream.Collectors;

import com.mojang.blaze3d.platform.Window;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.ReloadableServerRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.PatrollingMonster;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TieredItem;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureSpawnOverride;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.scores.Team;

import org.violetmoon.botania.api.BotaniaAPI;
import org.violetmoon.botania.api.block.entity.FunctionalFlowerBlockEntity;
import org.violetmoon.botania.api.block.entity.RadiusDescriptor;
import org.violetmoon.botania.api.configdata.ConfigDataManager;
import org.violetmoon.botania.api.configdata.LooniumStructureConfiguration;
import org.violetmoon.botania.api.configdata.MobAttributeModifier;
import org.violetmoon.botania.api.configdata.MobEffectToApply;
import org.violetmoon.botania.api.configdata.MobSpawnData;
import org.violetmoon.botania.api.internal.WakeHandler;
import org.violetmoon.botania.common.block.entity.BotaniaBlockEntities;
import org.violetmoon.botania.common.entity.attachment.LooniumDrop;
import org.violetmoon.botania.common.entity.attachment.SlowDespawn;
import org.violetmoon.botania.common.helper.BotaniaMonsterTeam;
import org.violetmoon.botania.common.helper.MathHelper;
import org.violetmoon.botania.common.lib.BotaniaTags;
import org.violetmoon.botania.common.loot.BotaniaLootTables;

import com.google.common.base.Suppliers;
import it.unimi.dsi.fastutil.Pair;
import it.unimi.dsi.fastutil.longs.LongSet;
import it.unimi.dsi.fastutil.objects.Object2BooleanArrayMap;
import it.unimi.dsi.fastutil.objects.Object2BooleanMap;
import it.unimi.dsi.fastutil.objects.Object2BooleanRBTreeMap;
import it.unimi.dsi.fastutil.objects.ObjectArraySet;
import org.jetbrains.annotations.Nullable;

import static org.violetmoon.botania.api.BotaniaAPI.botaniaRL;

public class LooniumBlockEntity extends FunctionalFlowerBlockEntity {
	private static final int RANGE = 5;
	private static final int CHECK_RANGE = 9;
	private static final String TAG_LOOT_TABLE = "lootTable";
	private static final String TAG_RELEVANT_STRUCTURE = "relevantStructure";
	private static final String TAG_CONFIG_OVERRIDE = "configOverride";
	private static final String TAG_ATTUNE_DISPLAY_OVERRIDE = "attuneDisplayOverride";
	private static final ResourceLocation ATTRIBUTE_MODIFIER_ID = botaniaRL("loonium_modifier");
	private static final Supplier<LooniumStructureConfiguration> FALLBACK_CONFIG =
			Suppliers.memoize(() -> LooniumStructureConfiguration.builder()
					.manaCost(LooniumStructureConfiguration.DEFAULT_COST)
					.maxNearbyMobs(LooniumStructureConfiguration.DEFAULT_MAX_NEARBY_MOBS)
					.boundingBoxType(StructureSpawnOverride.BoundingBoxType.PIECE)
					.spawnedMobs(MobSpawnData.entityWeight(EntityType.ZOMBIE, 1).build())
					.attributeModifiers()
					.effectsToApply(
							MobEffectToApply.effect(MobEffects.REGENERATION).build(),
							MobEffectToApply.effect(MobEffects.FIRE_RESISTANCE).build(),
							MobEffectToApply.effect(MobEffects.DAMAGE_RESISTANCE).build(),
							MobEffectToApply.effect(MobEffects.DAMAGE_BOOST).build()
					)
					.build());

	// this should never collide with the /team command, since space is not allowed in scoreboard team names
	public static final String LOONIUM_TEAM_NAME = "Loonium Monsters";
	/**
	 * Team for Loonium-spawned mobs.
	 * 
	 * @see org.violetmoon.botania.mixin.EntityMixin
	 */
	public static final Team LOONIUM_TEAM = new BotaniaMonsterTeam(LOONIUM_TEAM_NAME);

	@Nullable
	private ResourceKey<LootTable> lootTableOverride;
	/**
	 * Serverside map of detected structures, not available on the client.
	 * Keys are structure IDs, values tell whether the flower is within any sections.
	 * Intentionally not persisted so a reload or moving the flower causes reevaluation.
	 */
	@Nullable
	private Object2BooleanMap<ResourceLocation> detectedStructures;
	/**
	 * Serverside tracking of actually relevant structure IDs. Changes trigger a data resend.
	 * Clientside this is filtered to not contain the default ID used for forced or default structure config.
	 */
	private Set<ResourceLocation> relevantStructures = Set.of();
	@Nullable
	private ResourceLocation configOverride;
	@Nullable
	private String attuneDisplayOverride;

	public LooniumBlockEntity(BlockPos pos, BlockState state) {
		super(BotaniaBlockEntities.LOONIUM, pos, state);
	}

	@Override
	protected boolean isIdle(WakeHandler.Conditions conditions) {
		return detectedStructures != null && (isPowered() || getMana() <= 0);
	}

	@Override
	public void tickFlower() {
		super.tickFlower();

		if (!(getLevel() instanceof ServerLevel world)) {
			return;
		}

		if (detectedStructures == null) {
			// Detection intentionally uses the flower position, not the effective position,
			// since the latter could change while this detection is only executed once.
			detectStructure(world);
		}

		if (isPowered() || !shouldUpdateThisTick() || world.getDifficulty() == Difficulty.PEACEFUL
		// so mobs won't spawn in unloaded or border chunks
				|| !world.isPositionEntityTicking(getEffectivePos())) {
			return;
		}

		Map<ResourceLocation, LooniumStructureConfiguration> structureConfigs =
				determineStructureConfigs(detectedStructures);
		updateRelevantStructures(structureConfigs);
		List<Pair<ResourceLocation, LootTable>> lootTables = determineLootTables(world, structureConfigs.keySet());

		if (lootTables.isEmpty()) {
			return;
		}

		Pair<ResourceLocation, LootTable> randomPick = lootTables.get(world.random.nextInt(lootTables.size()));
		LooniumStructureConfiguration pickedConfig = structureConfigs.getOrDefault(randomPick.key(),
				structureConfigs.get(LooniumStructureConfiguration.DEFAULT_CONFIG_ID));
		LootTable pickedLootTable = randomPick.value();

		if (getMana() < pickedConfig.manaCost) {
			return;
		}

		int numberOfMobsAround = countNearbyMobs(world, pickedConfig);
		if (numberOfMobsAround >= pickedConfig.maxNearbyMobs) {
			return;
		}

		MobSpawnData pickedMobType = pickedConfig.spawnedMobs.getRandom(world.random).orElse(null);
		if (pickedMobType == null) {
			return;
		}

		int numToSpawn = pickedMobType.count.sample(world.random);
		if (numToSpawn <= 0) {
			return;
		}
		boolean spawnedAny = false;
		for (int i = 0; i < numToSpawn; i++) {
			spawnedAny |= spawnMob(world, pickedMobType, pickedConfig, pickedLootTable);
		}
		if (spawnedAny) {
			addMana(-pickedConfig.manaCost);
		}
	}

	private void updateRelevantStructures(Map<ResourceLocation, LooniumStructureConfiguration> structureConfigs) {
		Set<ResourceLocation> structureIds = structureConfigs.keySet();
		if (relevantStructures.equals(structureIds)) {
			return;
		}

		// first tick, or flower was moved, or data pack reload changed Loonium configs
		switch (structureConfigs.size()) {
			case 0 -> relevantStructures = Set.of();
			case 1 -> relevantStructures = Set.of(structureIds.stream().findFirst().get());
			default -> {
				// multiple structures are a rare case, but require special handling for consistency
				ResourceLocation[] ids = structureIds.toArray(ResourceLocation[]::new);
				Arrays.sort(ids);
				relevantStructures = new ObjectArraySet<>(ids);
			}
		}

		// resend attuned structures to client
		markForImmediateSync();
	}

	@Override
	protected int getUpdateInterval() {
		return 100;
	}

	private boolean spawnMob(ServerLevel world, MobSpawnData pickedMobType,
			LooniumStructureConfiguration pickedConfig, LootTable pickedLootTable) {
		ItemStack lootStack = pickRandomLootItem(world, pickedLootTable);
		if (lootStack.isEmpty()) {
			return false;
		}

		RandomSource random = world.random;
		double x = getEffectivePos().getX() + 0.5 - RANGE + 2 * RANGE * random.nextDouble();
		double y = getEffectivePos().getY();
		double z = getEffectivePos().getZ() + 0.5 - RANGE + 2 * RANGE * random.nextDouble();

		while (!world.noCollision(pickedMobType.type.getSpawnAABB(x, y, z))) {
			y += 1.0;
			if (y >= world.getMaxBuildHeight()) {
				return false;
			}
		}

		Entity entity = pickedMobType.type.create(world);
		if (!(entity instanceof Mob mob)) {
			return false;
		}

		if (pickedMobType.nbt != null) {
			mob.readAdditionalSaveData(pickedMobType.nbt);
		}
		if (pickedMobType.spawnAsBaby != null) {
			mob.setBaby(pickedMobType.spawnAsBaby);
		}

		mob.absMoveTo(x, y, z, random.nextFloat() * 360F, 0);
		mob.setDeltaMovement(Vec3.ZERO);

		applyAttributesAndEffects(pickedMobType, pickedConfig, mob);

		SlowDespawn.MARKER.addFor(mob);
		LooniumDrop.HOLDER.setFor(mob, new LooniumDrop(lootStack));

		mob.finalizeSpawn(world, world.getCurrentDifficultyAt(mob.blockPosition()), MobSpawnType.SPAWNER, null);
		equipSpawnedMob(world, pickedMobType, mob);

		// in case the mob spawned with a vehicle or passenger(s), ensure those don't drop unexpected loot
		mob.getRootVehicle().getPassengersAndSelf().forEach(e -> {
			if (e instanceof Mob otherMob) {
				// prevent armor/weapon drops on player kill, also no nautilus shells from drowned:
				Arrays.stream(EquipmentSlot.values()).forEach(slot -> otherMob.setDropChance(slot, 0));

				if (otherMob instanceof PatrollingMonster patroller && patroller.isPatrolLeader()) {
					//  Loonium may be presenting challenges, but not that type of challenge
					patroller.setPatrolLeader(false);
					patroller.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
				}

				if (e == mob) {
					return;
				}

				Optional<MobSpawnData> mobType = pickedConfig.spawnedMobs.unwrap().stream()
						.filter(mobSpawnData -> mobSpawnData.type.tryCast(otherMob) != null).findFirst();

				ItemStack bonusLoot;
				if (mobType.isPresent()) {
					applyAttributesAndEffects(mobType.get(), pickedConfig, otherMob);
					bonusLoot = pickRandomLootItem(world, pickedLootTable);
				} else {
					bonusLoot = ItemStack.EMPTY;
				}

				SlowDespawn.MARKER.addFor(otherMob);
				LooniumDrop.HOLDER.setFor(otherMob, new LooniumDrop(bonusLoot));
			}
		});

		if (!world.tryAddFreshEntityWithPassengers(mob)) {
			return false;
		}

		mob.spawnAnim();
		world.levelEvent(LevelEvent.PARTICLES_MOBBLOCK_SPAWN, getBlockPos(), 0);
		world.gameEvent(mob, GameEvent.ENTITY_PLACE, mob.position());
		return true;
	}

	public static void equipSpawnedMob(ServerLevel world, MobSpawnData pickedMobType, Mob mob) {
		if (Boolean.FALSE.equals(pickedMobType.spawnAsBaby) && mob.isBaby()) {
			// Note: might have already affected initial equipment/attribute selection, or even caused a special
			// mob configuration (such as chicken jockey) to spawn, which may look weird when reverting to adult.
			mob.setBaby(false);
		}

		if (pickedMobType.equipmentTable != null) {
			LootTable equipmentTable = world.getServer().reloadableRegistries().getLootTable(pickedMobType.equipmentTable);
			if (equipmentTable != LootTable.EMPTY) {
				LootParams lootParams = new LootParams.Builder(world)
						.withParameter(LootContextParams.THIS_ENTITY, mob)
						.withParameter(LootContextParams.ORIGIN, mob.position())
						.create(LootContextParamSets.EQUIPMENT);
				var equippedSlots = new HashSet<EquipmentSlot>();
				equipmentTable.getRandomItems(lootParams, equipmentStack -> {
					EquipmentSlot slot = equipmentStack.is(BotaniaTags.Items.LOONIUM_OFFHAND_EQUIPMENT)
							? EquipmentSlot.OFFHAND
							: mob.getEquipmentSlotForItem(equipmentStack);
					if (equippedSlots.contains(slot)) {
						slot = equippedSlots.contains(EquipmentSlot.MAINHAND)
								&& !(equipmentStack.getItem() instanceof TieredItem)
										? EquipmentSlot.OFFHAND
										: EquipmentSlot.MAINHAND;
					}
					if (!equippedSlots.add(slot)) {
						return;
					}
					mob.setItemSlot(slot, slot.isArmor() ? equipmentStack.copyWithCount(1) : equipmentStack);
				});
			}
		}
	}

	private static void applyAttributesAndEffects(MobSpawnData pickedMobType, LooniumStructureConfiguration pickedConfig, Mob mob) {
		applyAttributesAndEffects(pickedMobType, mob, pickedConfig.attributeModifiers, pickedConfig.effectsToApply,
				ATTRIBUTE_MODIFIER_ID);
	}

	public static void applyAttributesAndEffects(MobSpawnData mobSpawnData, Mob mob,
			@Nullable List<MobAttributeModifier> fallbackAttributeModifiers,
			@Nullable List<MobEffectToApply> fallbackEffectsToApply, ResourceLocation modifierId) {
		List<MobAttributeModifier> attributeModifiers = mobSpawnData.attributeModifiers != null
				? mobSpawnData.attributeModifiers
				: fallbackAttributeModifiers;
		if (attributeModifiers != null) {
			for (MobAttributeModifier attributeModifier : attributeModifiers) {
				AttributeInstance attribute = mob.getAttribute(attributeModifier.attribute());
				if (attribute != null) {
					attribute.addPermanentModifier(attributeModifier.createAttributeModifier(modifierId));
					if (attribute.getAttribute() == Attributes.MAX_HEALTH) {
						mob.setHealth(mob.getMaxHealth());
					}
				}
			}
		}

		List<MobEffectToApply> effectsToApply = mobSpawnData.effectsToApply != null
				? mobSpawnData.effectsToApply
				: fallbackEffectsToApply;
		if (effectsToApply != null) {
			for (MobEffectToApply effectToApply : effectsToApply) {
				mob.addEffect(effectToApply.createMobEffectInstance());
			}
		}
	}

	private int countNearbyMobs(ServerLevel world, LooniumStructureConfiguration pickedConfig) {
		var setOfMobTypes = pickedConfig.spawnedMobs.unwrap().stream().map(msd -> msd.type).collect(Collectors.toSet());
		return world.getEntitiesOfClass(Mob.class, MathHelper.inflateBoxAround(getEffectivePos(), CHECK_RANGE),
				m -> setOfMobTypes.contains(m.getType())).size();
	}

	private static ItemStack pickRandomLootItem(ServerLevel world, LootTable pickedLootTable) {
		LootParams params = new LootParams.Builder(world).create(LootContextParamSets.EMPTY);
		List<ItemStack> stacks = pickedLootTable.getRandomItems(params, world.random.nextLong());
		stacks.removeIf(s -> s.isEmpty() || s.is(BotaniaTags.Items.LOONIUM_EXCLUDED));
		if (stacks.isEmpty()) {
			return ItemStack.EMPTY;
		} else {
			Collections.shuffle(stacks);
			return stacks.getFirst();
		}
	}

	private List<Pair<ResourceLocation, LootTable>> determineLootTables(ServerLevel world,
			Set<ResourceLocation> structureIds) {
		var lootTables = new ArrayList<Pair<ResourceLocation, LootTable>>();
		ReloadableServerRegistries.Holder lootData = world.getServer().reloadableRegistries();
		Supplier<LootTable> defaultLootTableSupplier = Suppliers.memoize(() -> lootData.getLootTable(
				BotaniaLootTables.LOONIUM_DEFAULT_LOOT));
		if (lootTableOverride != null) {
			LootTable lootTable = lootData.getLootTable(lootTableOverride);
			if (lootTable != LootTable.EMPTY) {
				lootTables.add(Pair.of(LooniumStructureConfiguration.DEFAULT_CONFIG_ID, lootTable));
			}
		} else {
			for (ResourceLocation structureId : structureIds) {
				if (structureId.equals(LooniumStructureConfiguration.DEFAULT_CONFIG_ID)) {
					continue;
				}
				ResourceKey<LootTable> lootTableId = ResourceKey.create(Registries.LOOT_TABLE,
						botaniaRL("loonium/%s/%s".formatted(structureId.getNamespace(), structureId.getPath())));
				LootTable lootTable = lootData.getLootTable(lootTableId);
				if (lootTable != LootTable.EMPTY) {
					lootTables.add(Pair.of(structureId, lootTable));
				} else {
					LootTable defaultLootTable = defaultLootTableSupplier.get();
					if (defaultLootTable != LootTable.EMPTY) {
						lootTables.add(Pair.of(structureId, defaultLootTable));
					}
				}
			}
		}
		if (lootTables.isEmpty()) {
			LootTable defaultLootTable = defaultLootTableSupplier.get();
			if (defaultLootTable != LootTable.EMPTY) {
				lootTables.add(Pair.of(LooniumStructureConfiguration.DEFAULT_CONFIG_ID, defaultLootTable));
			}
		}
		return lootTables;
	}

	/**
	 * Build a map of structure IDs to resolved Loonium configurations, i.e. no need to traverse any parents.
	 *
	 * @param structures Detected structures to work with.
	 * @return The map, which is guaranteed to not be empty.
	 */
	private Map<ResourceLocation, LooniumStructureConfiguration> determineStructureConfigs(
			Object2BooleanMap<ResourceLocation> structures) {
		ConfigDataManager configData = BotaniaAPI.instance().getConfigData();
		if (configOverride != null) {
			LooniumStructureConfiguration overrideConfig =
					configData.getEffectiveLooniumStructureConfiguration(configOverride);
			return Map.of(LooniumStructureConfiguration.DEFAULT_CONFIG_ID,
					overrideConfig != null ? overrideConfig : getDefaultConfig(configData));
		}

		LooniumStructureConfiguration defaultConfig = getDefaultConfig(configData);
		var structureConfigs = new HashMap<ResourceLocation, LooniumStructureConfiguration>();
		for (Object2BooleanMap.Entry<ResourceLocation> structureEntry : structures.object2BooleanEntrySet()) {
			LooniumStructureConfiguration structureSpecificConfig =
					configData.getEffectiveLooniumStructureConfiguration(structureEntry.getKey());
			LooniumStructureConfiguration structureConfig = structureSpecificConfig != null ? structureSpecificConfig : defaultConfig;
			if (structureEntry.getBooleanValue() ||
					structureConfig.boundingBoxType == StructureSpawnOverride.BoundingBoxType.STRUCTURE) {
				structureConfigs.put(structureEntry.getKey(), structureConfig);
			}
		}

		structureConfigs.put(LooniumStructureConfiguration.DEFAULT_CONFIG_ID, defaultConfig);
		return structureConfigs;
	}

	private static LooniumStructureConfiguration getDefaultConfig(ConfigDataManager configData) {
		LooniumStructureConfiguration defaultConfig = configData.getEffectiveLooniumStructureConfiguration(
				LooniumStructureConfiguration.DEFAULT_CONFIG_ID);
		return defaultConfig != null ? defaultConfig : FALLBACK_CONFIG.get();
	}

	private void detectStructure(ServerLevel world) {
		// structure ID and whether the position is inside a structure piece (false = only overall bounding box)
		var structureMap = new Object2BooleanRBTreeMap<ResourceLocation>();
		StructureManager structureManager = world.structureManager();
		BlockPos pos = getBlockPos();
		Map<Structure, LongSet> structures = structureManager.getAllStructuresAt(pos);
		for (Map.Entry<Structure, LongSet> entry : structures.entrySet()) {
			Structure structure = entry.getKey();
			StructureStart start = structureManager.getStructureAt(pos, structure);
			if (start.isValid()) {
				ResourceLocation structureId =
						world.registryAccess().registryOrThrow(Registries.STRUCTURE).getKey(structure);
				boolean insidePiece = structureManager.structureHasPieceAt(pos, start);
				if (insidePiece || !structureMap.getBoolean(structureId)) {
					structureMap.put(structureId, insidePiece);
				}
			}
		}

		detectedStructures = new Object2BooleanArrayMap<>(structureMap);

		// flower might not naturally check this any time soon, so do it manually right now already:
		Map<ResourceLocation, LooniumStructureConfiguration> structureConfigs =
				determineStructureConfigs(detectedStructures);
		updateRelevantStructures(structureConfigs);
	}

	@Override
	public int getColor() {
		return 0xC29D62;
	}

	@Override
	public int getMaxMana() {
		return LooniumStructureConfiguration.DEFAULT_COST;
	}

	@Override
	public RadiusDescriptor getRadius() {
		return RadiusDescriptor.Rectangle.square(getEffectivePos(), RANGE);
	}

	@Override
	public RadiusDescriptor getSecondaryRadius() {
		return RadiusDescriptor.Rectangle.square(getEffectivePos(), CHECK_RANGE);
	}

	@Override
	public void loadAdditional(CompoundTag cmp, HolderLookup.Provider registries) {
		super.loadAdditional(cmp, registries);
		if (cmp.contains(TAG_LOOT_TABLE)) {
			lootTableOverride = ResourceKey.create(Registries.LOOT_TABLE, ResourceLocation.parse(cmp.getString(TAG_LOOT_TABLE)));
		}
		if (cmp.contains(TAG_CONFIG_OVERRIDE)) {
			configOverride = ResourceLocation.parse(cmp.getString(TAG_CONFIG_OVERRIDE));
		}
		if (cmp.contains(TAG_ATTUNE_DISPLAY_OVERRIDE)) {
			attuneDisplayOverride = cmp.getString(TAG_ATTUNE_DISPLAY_OVERRIDE);
		}
		if (cmp.contains(TAG_RELEVANT_STRUCTURE)) {
			String rawString = cmp.getString(TAG_RELEVANT_STRUCTURE);
			if (rawString.isEmpty()) {
				relevantStructures = Set.of();
			} else {
				List<ResourceLocation> structureList = Arrays.stream(rawString.split(",")).map(ResourceLocation::parse).toList();
				// list should never contain more than a few entries, so array is fine and retains entry order
				relevantStructures = new ObjectArraySet<>(structureList);
			}
		}
	}

	@Override
	public void saveAdditional(CompoundTag cmp, HolderLookup.Provider registries) {
		super.saveAdditional(cmp, registries);
		if (lootTableOverride != null) {
			cmp.putString(TAG_LOOT_TABLE, lootTableOverride.location().toString());
		}
		if (configOverride != null) {
			cmp.putString(TAG_CONFIG_OVERRIDE, configOverride.toString());
		}
		if (attuneDisplayOverride != null) {
			cmp.putString(TAG_ATTUNE_DISPLAY_OVERRIDE, attuneDisplayOverride);
		}
	}

	@Override
	public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
		var tag = super.getUpdateTag(registries);
		if (attuneDisplayOverride != null) {
			tag.putString(TAG_ATTUNE_DISPLAY_OVERRIDE, attuneDisplayOverride);
		} else if (lootTableOverride != null) {
			tag.putString(TAG_LOOT_TABLE, lootTableOverride.location().toString());
		} else if (!relevantStructures.isEmpty()) {
			String idsString = relevantStructures.stream()
					.filter(id -> !LooniumStructureConfiguration.DEFAULT_CONFIG_ID.equals(id))
					.map(ResourceLocation::toString)
					.collect(Collectors.joining(","));
			if (!idsString.isEmpty()) {
				tag.putString(TAG_RELEVANT_STRUCTURE, idsString);
			}
		}
		return tag;
	}

	public static void dropLooniumItems(LivingEntity living, Consumer<ItemStack> consumer) {
		@Nullable
		LooniumDrop drop = LooniumDrop.HOLDER.getFor(living);
		if (drop != null) {
			consumer.accept(drop.stack());
		}
	}

	public static class WandHud extends BindableFlowerWandHud<LooniumBlockEntity> {
		public WandHud(LooniumBlockEntity flower) {
			super(flower);
		}

		@Override
		public void renderHUD(GuiGraphics gui, Window window, Font font, float partialTick) {
			String lootType;
			String structureName = "";
			if (flower.attuneDisplayOverride != null) {
				lootType = flower.attuneDisplayOverride;
			} else if (flower.lootTableOverride != null) {
				lootType = "attuned";
			} else if (flower.relevantStructures.isEmpty()) {
				lootType = "not_attuned";
			} else {
				if (flower.relevantStructures.size() == 1) {
					lootType = "attuned_one";
					structureName = flower.relevantStructures.stream().findFirst()
							.map(rl -> I18n.get("structure." + rl.getNamespace() + "." + rl.getPath().replace("/", ".")))
							.orElse("");
				} else {
					lootType = "attuned_many";
				}
			}

			String lootTypeMessage = I18n.get("botaniamisc.loonium." + lootType, structureName);
			int lootTypeWidth = font.width(lootTypeMessage);
			int lootTypeTextStart = (window.getGuiScaledWidth() - lootTypeWidth) / 2;
			int halfMinWidth = (lootTypeWidth + 4) / 2;
			int centerY = window.getGuiScaledHeight() / 2;

			super.renderHUD(gui, window, font, halfMinWidth, halfMinWidth, 40);
			gui.drawString(font, lootTypeMessage, lootTypeTextStart, centerY + 30, flower.getColor());
		}
	}
}
