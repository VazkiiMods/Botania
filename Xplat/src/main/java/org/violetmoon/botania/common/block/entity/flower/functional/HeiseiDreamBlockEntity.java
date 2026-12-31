/*
 * This class is distributed as part of the Botania Mod.
 * Get the Source Code in github:
 * https://github.com/Vazkii/Botania
 *
 * Botania is Open Source and distributed under the
 * Botania License: http://botaniamod.net/license.php
 */
package org.violetmoon.botania.common.block.entity.flower.functional;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.block.state.BlockState;

import org.violetmoon.botania.api.block.entity.FunctionalFlowerBlockEntity;
import org.violetmoon.botania.api.block.entity.RadiusDescriptor;
import org.violetmoon.botania.api.internal.WakeHandler;
import org.violetmoon.botania.common.block.entity.BotaniaBlockEntities;
import org.violetmoon.botania.common.helper.MathHelper;
import org.violetmoon.botania.mixin.HurtByTargetGoalAccessor;
import org.violetmoon.botania.mixin.MobAccessor;

public class HeiseiDreamBlockEntity extends FunctionalFlowerBlockEntity {
	private static final int RANGE = 5;
	private static final int COST = 100;

	public HeiseiDreamBlockEntity(BlockPos pos, BlockState state) {
		super(BotaniaBlockEntities.HEISEI_DREAM, pos, state);
	}

	@Override
	protected boolean isIdle(WakeHandler.Conditions conditions) {
		return getMana() < COST
				|| conditions.awaitEntity(getLevel(), MathHelper.inflateBoxAround(getEffectivePos(), RANGE),
				entity -> entity instanceof Mob && entity instanceof Enemy);
	}

	@Override
	public void tickFlower() {
		super.tickFlower();

		if (getLevel().isClientSide() || getMana() < COST) {
			return;
		}

		List<Mob> mobs = getLevel().getEntitiesOfClass(Mob.class, MathHelper.inflateBoxAround(getEffectivePos(), RANGE),
				mob -> mob instanceof Enemy && mob.isAlive());

		if (mobs.size() <= 1) {
			return;
		}
		Collections.shuffle(mobs);
		for (Mob mob : mobs) {
			if (brainwashEntity(mob, mobs)) {
				addMana(-COST);
				break;
			}
		}
	}

	public static boolean brainwashEntity(Mob entity, List<Mob> mobs) {
		LivingEntity target = entity.getTarget();
		boolean did = false;

		if (!(target instanceof Enemy)) {
			Mob newTarget;
			do {
				newTarget = mobs.get(entity.level().getRandom().nextInt(mobs.size()));
			} while (newTarget == entity);

			entity.setTarget(null);

			// Move any HurtByTargetGoal to highest priority
			GoalSelector targetSelector = ((MobAccessor) entity).botania_getTargetSelector();
			for (WrappedGoal entry : targetSelector.getAvailableGoals()) {
				if (entry.getGoal() instanceof HurtByTargetGoal goal) {
					// Remove all ignorals. We can't actually resize or overwrite
					// the array, but we can fill it with classes that will never pass
					// the game logic's checks.
					var ignoreClasses = ((HurtByTargetGoalAccessor) goal).botania_getToIgnoreDamage();
					Arrays.fill(ignoreClasses, Void.TYPE);

					// Concurrent modification OK since we break out of the loop
					targetSelector.removeGoal(goal);
					targetSelector.addGoal(-1, goal);
					break;
				}
			}

			// Now set last hurt by, which HurtByTargetGoal will pick up
			entity.setLastHurtByMob(newTarget);
			did = true;
		}

		return did;
	}

	@Override
	public RadiusDescriptor getRadius() {
		return RadiusDescriptor.Rectangle.square(getEffectivePos(), RANGE);
	}

	@Override
	public int getColor() {
		return 0xFF219D;
	}

	@Override
	public int getMaxMana() {
		return 1000;
	}

}
