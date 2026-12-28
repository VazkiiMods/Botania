/*
 * This class is distributed as part of the Botania Mod.
 * Get the Source Code in github:
 * https://github.com/Vazkii/Botania
 *
 * Botania is Open Source and distributed under the
 * Botania License: http://botaniamod.net/license.php
 *
 */

package org.violetmoon.botania.common.block.mana;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Shearable;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.animal.Bucketable;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.entity.animal.MushroomCow;
import net.minecraft.world.entity.animal.armadillo.Armadillo;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import org.violetmoon.botania.common.block.entity.flower.misc.BergamuteBlockEntity;
import org.violetmoon.botania.common.helper.EntityHelper;
import org.violetmoon.botania.common.lib.BotaniaTags;
import org.violetmoon.botania.mixin.ArmadilloAccessor;
import org.violetmoon.botania.mixin.LivingEntityAccessor;
import org.violetmoon.botania.mixin.MushroomCowAccessor;

public class DrumOfTheGatheringBlock extends DrumBlock {

	public static final int MAX_NUM_SHEARED = 4;
	public static final int GATHER_RANGE = 10;
	public static final int MINIMUM_REMAINING_EGG_TIME = 600;
	public static final int STARTLED_EGG_TIME = 200;
	public static final int MINIMUM_ARMADILLO_STARTLED_TIME = 50;

	public DrumOfTheGatheringBlock(Properties builder) {
		super(builder);
	}

	@Override
	public void activate(Level level, BlockPos pos) {
		List<Mob> mobs = level.getEntitiesOfClass(Mob.class, new AABB(pos).inflate(GATHER_RANGE),
				mob -> mob.isAlive() && !BergamuteBlockEntity.isBergamuteNearby(level, mob.getX(), mob.getY(), mob.getZ()));
		List<Shearable> shearables = new ArrayList<>();

		for (Mob mob : mobs) {
			if (mob instanceof Chicken chicken && !chicken.isBaby() && !chicken.isChickenJockey()) {
				speedUpEggLaying(chicken);
			}
			if (mob instanceof Armadillo armadillo) {
				speedUpScuteDropping(armadillo);
			}
			if (mob.getType().is(BotaniaTags.Entities.DRUM_MILKABLE) && !mob.isBaby()) {
				convertNearby(mob, Items.BUCKET, Items.MILK_BUCKET);
			}
			if (mob instanceof MushroomCow mooshroom && !mooshroom.isBaby()) {
				if (mooshroom.getVariant() == MushroomCow.MushroomType.BROWN) {
					fillBowlSuspiciously(mooshroom);
				}
				convertNearby(mob, Items.BOWL, Items.MUSHROOM_STEW);
			}
			if (mob instanceof Shearable shearable && !mob.getType().is(BotaniaTags.Entities.DRUM_NO_SHEARING) && shearable.readyForShearing()) {
				shearables.add(shearable);
			}
			if (mob instanceof Bucketable bucketable) {
				jumpIntoNearbyBucket(bucketable, mob);
			}
		}

		Collections.shuffle(shearables);
		int sheared = 0;

		for (Shearable shearable : shearables) {
			if (sheared > MAX_NUM_SHEARED) {
				break;
			}

			shearable.shear(SoundSource.BLOCKS);
			++sheared;
		}
	}

	private static void speedUpEggLaying(Chicken chicken) {
		if (chicken.eggTime > MINIMUM_REMAINING_EGG_TIME) {
			chicken.eggTime = Math.max(MINIMUM_REMAINING_EGG_TIME, chicken.eggTime / 2);
		} else if (chicken.eggTime < STARTLED_EGG_TIME && chicken.eggTime > 1) {
			chicken.eggTime = 1;
			((LivingEntityAccessor) chicken).botania_playHurtSound(chicken.damageSources().magic());
		}
	}

	private static void speedUpScuteDropping(Armadillo armadillo) {
		// some adult armadillos might eventually get used to it
		boolean startle = armadillo.isBaby() || armadillo.tickCount > 10
				&& (Math.abs(armadillo.getUUID().getMostSignificantBits()) % 11) / Math.log(armadillo.tickCount) < 1;
		if (!armadillo.isBaby()) {
			int scuteTime = Math.max(((ArmadilloAccessor) armadillo).botania_getScuteTime() / 2 - 20,
					armadillo.isScared() || !startle ? 0 : 5);
			((ArmadilloAccessor) armadillo).botania_setScuteTime(scuteTime);
		}
		if (startle && armadillo.getBrain().getTimeUntilExpiry(MemoryModuleType.DANGER_DETECTED_RECENTLY) < MINIMUM_ARMADILLO_STARTLED_TIME) {
			long startleTimeModifier = (int) Math.abs(armadillo.getUUID().getMostSignificantBits()) % 20;
			armadillo.getBrain().setMemoryWithExpiry(MemoryModuleType.DANGER_DETECTED_RECENTLY, true,
					MINIMUM_ARMADILLO_STARTLED_TIME + startleTimeModifier);
		}
	}

	private static void convertNearby(Mob mob, Item from, Item to) {
		Level world = mob.level();
		List<ItemEntity> fromEntities = world.getEntitiesOfClass(ItemEntity.class, mob.getBoundingBox(),
				itemEntity -> itemEntity.isAlive() && itemEntity.getItem().is(from));
		for (ItemEntity fromEntity : fromEntities) {
			ItemStack fromStack = fromEntity.getItem();
			for (int i = fromStack.getCount(); i > 0; i--) {
				spawnItem(mob, new ItemStack(to));
			}
			fromEntity.discard();
		}
	}

	private static void spawnItem(Mob mob, ItemStack to) {
		Level level = mob.level();
		ItemEntity ent = mob.spawnAtLocation(to, 1.0F);
		if (ent != null) {
			ent.setDeltaMovement(ent.getDeltaMovement().add(
					(level.random.nextDouble() - level.random.nextDouble()) * 0.1,
					level.random.nextDouble() * 0.05,
					(level.random.nextDouble() - level.random.nextDouble()) * 0.1
			));
		}
	}

	private static void fillBowlSuspiciously(MushroomCow mushroomCow) {
		MushroomCowAccessor mushroomCowAccessor = (MushroomCowAccessor) mushroomCow;
		var stewEffects = mushroomCowAccessor.botania_getStewEffects();
		if (stewEffects == null) {
			return;
		}

		Level world = mushroomCow.level();
		List<ItemEntity> bowlItemEntities = world.getEntitiesOfClass(ItemEntity.class, mushroomCow.getBoundingBox(),
				itemEntity -> itemEntity.getItem().is(Items.BOWL) && !itemEntity.getItem().isEmpty());
		for (ItemEntity bowlItemEntity : bowlItemEntities) {
			ItemStack bowlItem = bowlItemEntity.getItem();
			ItemStack stewItem = new ItemStack(Items.SUSPICIOUS_STEW);
			stewItem.set(DataComponents.SUSPICIOUS_STEW_EFFECTS, mushroomCowAccessor.botania_getStewEffects());
			spawnItem(mushroomCow, stewItem);

			EntityHelper.shrinkItem(bowlItemEntity);
			if (bowlItem.getCount() == 0) {
				bowlItemEntity.discard();
			}

			// only one suspicious stew per flower fed
			mushroomCowAccessor.botania_setStewEffects(null);
			break;
		}
	}

	private static void jumpIntoNearbyBucket(Bucketable bucketable, Mob mob) {
		Level level = mob.level();
		AABB mobBounds = mob.getBoundingBox();

		List<ItemEntity> bucketItemEntities = level.getEntitiesOfClass(ItemEntity.class,
				// assume limited mobility out of water
				mob.isInWater() ? mobBounds.inflate(1) : mobBounds,
				itemEntity -> itemEntity.getItem().is(Items.WATER_BUCKET) && !itemEntity.getItem().isEmpty()
				// check line-of-sight if not touching to ensure it's not behind a block
						&& (mobBounds.intersects(itemEntity.getBoundingBox()) || mob.hasLineOfSight(itemEntity)));
		if (!bucketItemEntities.isEmpty()) {
			// [VanillaCopy] Bucketable::bucketMobPickup without all the player interaction logic
			mob.playSound(bucketable.getPickupSound());
			ItemStack mobBucket = bucketable.getBucketItemStack();
			bucketable.saveToBucketTag(mobBucket);
			mob.discard();

			// find nearest of the water buckets
			bucketItemEntities.sort(Comparator.comparing(mob::distanceToSqr));
			ItemEntity waterBucketEntity = bucketItemEntities.getFirst();
			ItemEntity mobBucketEntity;
			if (waterBucketEntity.getItem().getCount() > 1) {
				// unstack this (somehow) stacked water bucket
				mobBucketEntity = waterBucketEntity.copy();
				EntityHelper.shrinkItem(waterBucketEntity);
			} else {
				mobBucketEntity = waterBucketEntity;
			}
			// worth noting: even if we split off a new entity, it did inherit the original bucket's despawn timer
			mobBucketEntity.setItem(mobBucket);
			Vec3 vDiff = waterBucketEntity.position().subtract(mob.position()).scale(0.1)
					.offsetRandom(level.getRandom(), 0.05f);
			mobBucketEntity.addDeltaMovement(vDiff);
		}
	}
}
