/*
 * This class is distributed as part of the Botania Mod.
 * Get the Source Code in github:
 * https://github.com/Vazkii/Botania
 *
 * Botania is Open Source and distributed under the
 * Botania License: http://botaniamod.net/license.php
 */
package org.violetmoon.botania.common.item.lens;

import java.util.Optional;

import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

import org.violetmoon.botania.api.internal.ManaBurst;
import org.violetmoon.botania.api.mana.ManaReceiver;
import org.violetmoon.botania.api.mana.ManaSpreader;
import org.violetmoon.botania.common.helper.MathHelper;

import org.jetbrains.annotations.Nullable;

public class RedirectiveLens extends Lens {

	@Override
	public boolean collideBurst(ManaBurst burst, HitResult pos, boolean isManaBlock, boolean shouldKill, ItemStack stack) {
		var burstEntity = burst.entity();
		if (!burstEntity.level().isClientSide() && !burst.isFake() && burst.isBurstSourceDimension(burstEntity.level())) {
			if (pos instanceof BlockHitResult result
					&& result.getType() != HitResult.Type.MISS
					&& !burst.isBurstSourcePosition(result.getBlockPos())) {
				handleHitBlock(burst, result);
			} else if (pos instanceof EntityHitResult result
					&& result.getEntity() != burstEntity.getOwner()) {
				handleHitEntity(burst, result);
			}
		}

		return shouldKill;
	}

	@SuppressWarnings("deprecation")
	@Nullable
	private static Vec3 getSourceVec(ManaBurst burst) {
		Projectile entity = burst.entity();
		Entity owner = entity.getOwner();
		Optional<GlobalPos> sourcePos = burst.getBurstSourcePosition();
		Level level = entity.level();
		if (sourcePos.isPresent() && burst.isBurstSourceDimension(level) && level.hasChunkAt(sourcePos.get().pos())) {
			BlockPos sourceBlockPos = sourcePos.get().pos();
			Vec3 sourceVec = Vec3.atCenterOf(sourceBlockPos);
			AABB axis;
			VoxelShape collideShape = level.getBlockState(sourceBlockPos).getCollisionShape(level, sourceBlockPos);
			if (collideShape.isEmpty()) {
				axis = new AABB(sourceBlockPos);
			} else {
				axis = collideShape.bounds().move(sourceBlockPos);
			}

			if (!axis.contains(sourceVec)) {
				sourceVec = new Vec3(axis.minX + (axis.maxX - axis.minX) / 2, axis.minY + (axis.maxY - axis.minY) / 2, axis.minZ + (axis.maxZ - axis.minZ) / 2);
			}
			return sourceVec;
		} else if (owner != null) {
			return owner.getEyePosition();
		} else {
			// No block nor entity source, should never happen but don't crash
			return null;
		}
	}

	private void handleHitEntity(ManaBurst burst, EntityHitResult result) {
		var sourceVec = getSourceVec(burst);
		if (sourceVec != null) {
			result.getEntity().lookAt(EntityAnchorArgument.Anchor.EYES, sourceVec);
		}
	}

	private void handleHitBlock(ManaBurst burst, BlockHitResult result) {
		var sourceVec = getSourceVec(burst);
		if (sourceVec == null) {
			return;
		}

		var entity = burst.entity();
		var hitPos = result.getBlockPos();
		if (!entity.mayInteract(entity.level(), hitPos)) {
			return;
		}
		var receiver = ManaReceiver.LOOKUP.find(entity.level(), hitPos, result.getDirection());
		if (receiver instanceof ManaSpreader spreader) {
			Vec3 tileVec = Vec3.atCenterOf(hitPos);
			Vec3 diffVec = sourceVec.subtract(tileVec);
			Vec3 diffVec2D = new Vec3(diffVec.x, diffVec.z, 0);
			Vec3 rotVec = new Vec3(0, 1, 0);
			double angle = MathHelper.angleBetween(rotVec, diffVec2D) / Math.PI * 180.0;

			if (sourceVec.x < tileVec.x) {
				angle = -angle;
			}

			spreader.setYRot((float) angle + 90F);

			rotVec = new Vec3(diffVec.x, 0, diffVec.z);
			angle = MathHelper.angleBetween(diffVec, rotVec) * 180F / Math.PI;
			if (sourceVec.y < tileVec.y) {
				angle = -angle;
			}
			spreader.setXRot((float) angle);

			spreader.commitRedirection();
		}
	}

}
