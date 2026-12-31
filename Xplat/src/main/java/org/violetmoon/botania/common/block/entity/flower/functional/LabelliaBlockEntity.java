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
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

import org.violetmoon.botania.api.block.entity.FunctionalFlowerBlockEntity;
import org.violetmoon.botania.api.block.entity.RadiusDescriptor;
import org.violetmoon.botania.api.entity.attachment.ItemLifetime;
import org.violetmoon.botania.api.internal.WakeHandler;
import org.violetmoon.botania.common.block.entity.BotaniaBlockEntities;
import org.violetmoon.botania.common.handler.BotaniaSounds;
import org.violetmoon.botania.common.helper.EntityHelper;
import org.violetmoon.botania.common.helper.MathHelper;
import org.violetmoon.botania.network.clientbound.FlowerTakeItemEffectPacket;
import org.violetmoon.botania.xplat.BotaniaConfig;
import org.violetmoon.botania.xplat.XplatAbstractions;

public class LabelliaBlockEntity extends FunctionalFlowerBlockEntity {
	private static final int PICKUP_RANGE = 0;
	private static final int RENAME_RANGE = 2;
	private static final int COST = 500;

	public LabelliaBlockEntity(BlockPos pos, BlockState state) {
		super(BotaniaBlockEntities.LABELLIA, pos, state);
	}

	@Override
	public int getColor() {
		return 0xFFEE83;
	}

	@Override
	protected boolean isIdle(WakeHandler.Conditions conditions) {
		return isPowered() || getMana() < COST
				|| conditions.awaitEntity(getLevel(), MathHelper.inflateBoxAround(getBlockPos(), PICKUP_RANGE, 0),
				entity -> entity instanceof ItemEntity);
	}

	@Override
	public void tickFlower() {
		super.tickFlower();

		if (level.isClientSide() || isPowered() || getMana() < COST) {
			return;
		}
		BlockPos effPos = getEffectivePos();
		BlockPos realPos = getBlockPos();

		for (ItemEntity nameTagEnt : level.getEntitiesOfClass(ItemEntity.class,
				MathHelper.inflateBoxAround(realPos, PICKUP_RANGE, 0),
				item -> item.getItem().is(Items.NAME_TAG)
						&& item.getItem().has(DataComponents.CUSTOM_NAME)
						&& ItemLifetime.canInteractWith(this, item))) {
			ItemStack nameTag = nameTagEnt.getItem();
			AABB renameArea = MathHelper.inflateBoxAround(effPos, RENAME_RANGE, 0);
			Component name = nameTag.getHoverName();
			List<LivingEntity> nameableEntities = level.getEntitiesOfClass(LivingEntity.class, renameArea,
					EntitySelector.ENTITY_STILL_ALIVE.and(e -> !name.equals(e.getCustomName()) && !(e instanceof Player)));

			List<ItemEntity> nameableItems = level.getEntitiesOfClass(ItemEntity.class, renameArea,
					i -> ItemLifetime.canInteractWith(this, i)
							&& i != nameTagEnt
							&& !name.equals(i.getItem().getHoverName()));

			if (nameableItems.isEmpty() && nameableEntities.isEmpty()) {
				continue;
			}
			for (LivingEntity e : nameableEntities) {
				// [VanillaCopy] from NameTagItem
				e.setCustomName(name);
				if (e instanceof Mob mob) {
					mob.setPersistenceRequired();
				}
			}
			for (ItemEntity itemEntity : nameableItems) {
				itemEntity.getItem().set(DataComponents.CUSTOM_NAME, name);
				EntityHelper.syncItem(itemEntity);
				((ServerLevel) level).sendParticles(ParticleTypes.INSTANT_EFFECT,
						itemEntity.getX(), itemEntity.getY(), itemEntity.getZ(),
						3, 0, 0, 0, 0);

			}
			addMana(-COST);
			if (BotaniaConfig.common().flowerItemPickupAnimations()) {
				XplatAbstractions.instance().sendToTracking(nameTagEnt,
						FlowerTakeItemEffectPacket.create(nameTagEnt.getId(), getEffectivePos(), 1));
			}
			EntityHelper.shrinkItem(nameTagEnt);
			level.playSound(null, effPos, BotaniaSounds.LABELLIA, SoundSource.BLOCKS, 1F, 1F);
			break;
		}
	}

	@Override
	public RadiusDescriptor getRadius() {
		return RadiusDescriptor.Rectangle.square(getEffectivePos(), RENAME_RANGE);
	}

	@Override
	public RadiusDescriptor getSecondaryRadius() {
		return RadiusDescriptor.Rectangle.square(getBlockPos(), PICKUP_RANGE);
	}

	@Override
	public int getMaxMana() {
		return 6000;
	}
}
