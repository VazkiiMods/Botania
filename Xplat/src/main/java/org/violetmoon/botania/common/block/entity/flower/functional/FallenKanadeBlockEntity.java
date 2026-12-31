/*
 * This class is distributed as part of the Botania Mod.
 * Get the Source Code in github:
 * https://github.com/Vazkii/Botania
 *
 * Botania is Open Source and distributed under the
 * Botania License: http://botaniamod.net/license.php
 */
package org.violetmoon.botania.common.block.entity.flower.functional;

import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;

import org.violetmoon.botania.api.block.entity.FunctionalFlowerBlockEntity;
import org.violetmoon.botania.api.block.entity.RadiusDescriptor;
import org.violetmoon.botania.api.internal.WakeHandler;
import org.violetmoon.botania.common.block.entity.BotaniaBlockEntities;
import org.violetmoon.botania.common.helper.MathHelper;

public class FallenKanadeBlockEntity extends FunctionalFlowerBlockEntity {
	private static final int RANGE = 2;
	private static final int COST = 120;

	public FallenKanadeBlockEntity(BlockPos pos, BlockState state) {
		super(BotaniaBlockEntities.FALLEN_KANADE, pos, state);
	}

	@Override
	protected boolean isIdle(WakeHandler.Conditions conditions) {
		return getMana() < COST
				|| conditions.awaitEntity(getLevel(), MathHelper.inflateBoxAround(getEffectivePos(), RANGE),
				entity -> entity instanceof LivingEntity);
	}

	@Override
	public void tickFlower() {
		super.tickFlower();

		if (getLevel().isClientSide() || getMana() < COST) {
			return;
		}
		List<LivingEntity> entities = getLevel().getEntitiesOfClass(LivingEntity.class,
				MathHelper.inflateBoxAround(getEffectivePos(), RANGE),
				e -> canHeal(e) && e.getEffect(MobEffects.REGENERATION) == null);
		for (LivingEntity toHeal : entities) {
			toHeal.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 59, 2, true, true));
			addMana(-COST);
			if (getMana() < COST) {
				break;
			}
		}
	}

	private static boolean canHeal(LivingEntity e) {
		// Don't try to heal anything dead
		if (!e.isAlive()) {
			return false;
		}
		// heal pets and non-spectating players
		return e instanceof Player player && !player.isSpectator() || e instanceof TamableAnimal animal && animal.isTame() || e instanceof AbstractHorse horse && horse.isTamed();
	}

	@Override
	public RadiusDescriptor getRadius() {
		return RadiusDescriptor.Rectangle.square(getEffectivePos(), RANGE);
	}

	@Override
	public int getColor() {
		return 0xFFFF00;
	}

	@Override
	public int getMaxMana() {
		return 900;
	}

}
