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
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import org.violetmoon.botania.api.block.entity.FunctionalFlowerBlockEntity;
import org.violetmoon.botania.api.block.entity.RadiusDescriptor;
import org.violetmoon.botania.api.entity.attachment.ItemLifetime;
import org.violetmoon.botania.api.internal.WakeHandler;
import org.violetmoon.botania.api.item.capability.ManaItem;
import org.violetmoon.botania.common.block.entity.BotaniaBlockEntities;
import org.violetmoon.botania.common.helper.EntityHelper;
import org.violetmoon.botania.common.helper.MathHelper;
import org.violetmoon.botania.common.proxy.Proxy;
import org.violetmoon.botania.network.clientbound.ItemSmokeEffectPacket;
import org.violetmoon.botania.xplat.XplatAbstractions;

import org.jetbrains.annotations.Nullable;

public class SpectranthemumBlockEntity extends FunctionalFlowerBlockEntity {
	private static final String TAG_BIND_POS = "bindPos";

	private static final int BASE_COST = 2;
	private static final int RANGE = 2;

	@Nullable
	private BlockPos bindPos;

	public SpectranthemumBlockEntity(BlockPos pos, BlockState state) {
		super(BotaniaBlockEntities.SPECTRANTHEMUM, pos, state);
	}

	@Override
	protected boolean isIdle(WakeHandler.Conditions conditions) {
		return bindPos == null || isPowered()
				|| conditions.awaitEntity(getLevel(), MathHelper.inflateBoxAround(getEffectivePos(), RANGE),
				entity -> entity instanceof ItemEntity);
	}

	@Override
	public void tickFlower() {
		super.tickFlower();

		if (getLevel().isClientSide() || bindPos == null || isPowered() || !getLevel().hasChunkAt(bindPos)) {
			return;
		}

		List<ItemEntity> items = getLevel().getEntitiesOfClass(ItemEntity.class,
				MathHelper.inflateBoxAround(getEffectivePos(), RANGE),
				ItemLifetime.asPredicateFor(ItemLifetime::canMove, this));

		for (ItemEntity item : items) {
			ItemStack stack = item.getItem();
			if (ManaItem.LOOKUP.find(stack) != null) {
				continue;
			}

			// TODO: maybe teleport fewer items if the cost is too much?
			double cost = BASE_COST * stack.getCount() * Math.sqrt(bindPos.distToCenterSqr(item.position()));
			if (getMana() >= cost) {
				spawnExplosionParticles(item, 10);
				BlockPos sourcePos = item.blockPosition();
				item.setPos(bindPos.getX() + 0.5, bindPos.getY() + 1.5, bindPos.getZ() + 0.5);
				EntityHelper.addTeleportTicketIfFarAway(item, sourcePos);
				item.setDeltaMovement(Vec3.ZERO);
				spawnExplosionParticles(item, 10);
				addMana(-(int) cost);
			}
		}
	}

	static void spawnExplosionParticles(Entity item, int p) {
		XplatAbstractions.INSTANCE.sendToTracking(item, new ItemSmokeEffectPacket(item.position(), item.getId(), p));
	}

	@Override
	public RadiusDescriptor getRadius() {
		return RadiusDescriptor.Rectangle.square(getEffectivePos(), RANGE);
	}

	@Override
	public void saveAdditional(CompoundTag cmp, HolderLookup.Provider registries) {
		super.saveAdditional(cmp, registries);
		if (bindPos != null) {
			cmp.put(TAG_BIND_POS, NbtUtils.writeBlockPos(bindPos));
		}
	}

	@Override
	public void loadAdditional(CompoundTag cmp, HolderLookup.Provider registries) {
		super.loadAdditional(cmp, registries);
		bindPos = NbtUtils.readBlockPos(cmp, TAG_BIND_POS).orElse(null);
	}

	@Override
	public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
		var tag = super.getUpdateTag(registries);
		if (bindPos != null) {
			tag.put(TAG_BIND_POS, NbtUtils.writeBlockPos(bindPos));
		}
		return tag;
	}

	@Override
	public int getColor() {
		return 0x98BCFF;
	}

	@Override
	public int getMaxMana() {
		return 5000;
	}

	@Override
	public boolean bindTo(Player player, ItemStack wand, BlockPos pos, Direction side) {
		boolean bound = super.bindTo(player, wand, pos, side);

		if (!bound && !pos.equals(bindPos) && !pos.equals(getEffectivePos())) {
			bindPos = pos;
			wakeUp();
			if (level != null) {
				level.blockEntityChanged(worldPosition);
				markForImmediateSync();
			}

			return true;
		}

		return bound;
	}

	@Nullable
	@Override
	public BlockPos getBinding() {
		return Proxy.INSTANCE.getClientPlayer().isShiftKeyDown() && bindPos != null ? bindPos : super.getBinding();
	}

}
