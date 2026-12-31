/*
 * This class is distributed as part of the Botania Mod.
 * Get the Source Code in github:
 * https://github.com/Vazkii/Botania
 *
 * Botania is Open Source and distributed under the
 * Botania License: http://botaniamod.net/license.php
 */
package org.violetmoon.botania.common.block.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import org.violetmoon.botania.api.entity.attachment.ItemLifetime;

import org.jetbrains.annotations.Nullable;

public class OpenCrateBlockEntity extends ExposedSimpleInventoryBlockEntity {
	public OpenCrateBlockEntity(BlockPos pos, BlockState state) {
		this(BotaniaBlockEntities.OPEN_CRATE, pos, state, false);
	}

	protected OpenCrateBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state, boolean synchronize) {
		super(type, pos, state, synchronize);
	}

	@Override
	protected SimpleContainer createItemHandler() {
		return new SimpleContainer(1);
	}

	@Override
	public void setChanged() {
		super.setChanged();
		scheduleProcessing();
	}

	/**
	 * (CLAUDE) Crates only do something after their contents or surroundings changed, instead of ticking all the time.
	 */
	public void scheduleProcessing() {
		if (level != null && !level.isClientSide()) {
			level.scheduleTick(worldPosition, getBlockState().getBlock(), 1);
		}
	}

	public void process(Level level, BlockState state) {
		ItemStack stack = getItemHandler().getItem(0);
		if (stack.isEmpty()) {
			return;
		}
		if (canEject()) {
			eject(stack, state.getValue(BlockStateProperties.POWERED));
		} else {
			// (CLAUDE) could also be blocked by an entity, so keep trying while there is an item left
			scheduleProcessing();
		}
	}


	public boolean canEject() {
		float width = EntityType.ITEM.getWidth();
		float height = EntityType.ITEM.getHeight();

		double ejectX = worldPosition.getX() + 0.5;
		double ejectY = worldPosition.getY() - height;
		double ejectZ = worldPosition.getZ() + 0.5;
		AABB itemBB = new AABB(ejectX - width / 2, ejectY, ejectZ - width / 2, ejectX + width / 2, ejectY + height, ejectZ + width / 2);
		return level.noCollision(itemBB);
	}

	public void eject(ItemStack stack, boolean redstone) {
		double ejectY = worldPosition.getY() - EntityType.ITEM.getHeight();
		ItemEntity item = new ItemEntity(level, worldPosition.getX() + 0.5, ejectY, worldPosition.getZ() + 0.5, stack);
		item.setDeltaMovement(Vec3.ZERO);
		if (redstone) {
			ItemLifetime.set(item, -200);
		}

		getItemHandler().setItem(0, ItemStack.EMPTY);
		level.addFreshEntity(item);
	}

	@Override
	public boolean canTakeItemThroughFace(int index, ItemStack stack, @Nullable Direction direction) {
		return false;
	}
}
