/*
 * This class is distributed as part of the Botania Mod.
 * Get the Source Code in github:
 * https://github.com/Vazkii/Botania
 *
 * Botania is Open Source and distributed under the
 * Botania License: http://botaniamod.net/license.php
 */
package org.violetmoon.botania.common.block.entity;

import java.util.List;
import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.Vec3i;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ThrownEnderpearl;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import org.violetmoon.botania.api.block.capabilities.PhantomInkableBlock;
import org.violetmoon.botania.api.block.capabilities.WandBindable;
import org.violetmoon.botania.api.block.entity.Bound;
import org.violetmoon.botania.client.fx.WispParticleData;
import org.violetmoon.botania.common.block.LuminizerBlock;
import org.violetmoon.botania.common.entity.LuminizerMoverEntity;
import org.violetmoon.botania.common.handler.BotaniaSounds;
import org.violetmoon.botania.common.helper.MathHelper;
import org.violetmoon.botania.common.helper.PlayerHelper;
import org.violetmoon.botania.common.helper.VecHelper;

import it.unimi.dsi.fastutil.objects.ReferenceOpenHashSet;
import org.jetbrains.annotations.Nullable;

import static org.violetmoon.botania.api.BotaniaAPI.botaniaRL;

public class LuminizerBlockEntity extends BlockEntity implements WandBindable, Bound, PhantomInkableBlock {
	public static final int MAX_DIST = 20;

	private static final String TAG_BIND_POS = "bindPos";
	private static final String TAG_NO_PARTICLE = "noParticle";

	@Nullable
	private BlockPos bindPos;
	private int ticksElapsed = 0;
	private boolean noParticle = false;

	public LuminizerBlockEntity(BlockPos pos, BlockState state) {
		super(BotaniaBlockEntities.LUMINIZER, pos, state);
	}

	public void mountEntity(Entity e) {
		if (e.isPassenger() || level.isClientSide()) {
			return;
		}
		BlockPos nextDest = getValidatedDestination();
		if (nextDest == null) {
			return;
		}

		LuminizerMoverEntity mover = new LuminizerMoverEntity(level, worldPosition, nextDest);
		if (!level.addFreshEntity(mover)) {
			return;
		}
		e.startRiding(mover);
		if (!(e instanceof ItemEntity)) {
			mover.playSound(BotaniaSounds.LUMINIZER, 1F, (float) Math.random() * 0.3F + 0.7F);
		}
		if (e instanceof ServerPlayer serverPlayer) {
			PlayerHelper.grantCriterion(serverPlayer, botaniaRL("main/luminizer_ride"), "code_triggered");
		}
	}

	public static void clientTick(Level level, BlockPos worldPosition, BlockState state, LuminizerBlockEntity self) {
		self.ticksElapsed++;

		if (self.isNoParticle()) {
			return;
		}
		BlockPos nextDest = self.getNextDestination();
		if (nextDest == null || !self.isValidDestination(nextDest)) {
			return;
		}
		Vec3 vec = self.getMovementVector(nextDest);
		double dist = 0.1;
		int size = (int) (vec.length() / dist);
		int count = 10;
		int start = self.ticksElapsed % size;

		Vec3 vecMag = vec.normalize().scale(dist);
		Vec3 vecTip = vecMag.scale(start)
				.add(worldPosition.getX() + 0.5, worldPosition.getY() + 0.5, worldPosition.getZ() + 0.5);

		double radPer = Math.PI / 16.0;
		float mul = 0.5F;
		float mulPer = 0.4F;
		float maxMul = 2;
		WispParticleData data = WispParticleData.wisp(0.1F, 0.4F, 0.4F, 1F, 1);
		for (int i = start; i < start + count; i++) {
			mul = Math.min(maxMul, mul + mulPer);
			double rad = radPer * (i + self.ticksElapsed * 0.4);
			Vec3 intermediate = vecMag.cross(VecHelper.ONE).scale(mul);
			Vec3 vecRot = VecHelper.rotate(intermediate, rad, vecMag).add(vecTip);
			level.addParticle(
					data, vecRot.x, vecRot.y, vecRot.z, (float) -vecMag.x, (float) -vecMag.y,
					(float) -vecMag.z
			);
			vecTip = vecTip.add(vecMag);
		}
	}

	public static void serverTick(Level level, BlockPos worldPosition, BlockState state, LuminizerBlockEntity self) {
		if (!self.hasValidDestination()) {
			return;
		}
		AABB aabb = MathHelper.inflateBoxAround(worldPosition, 0.3);
		List<ThrownEnderpearl> enderPearls = level.getEntitiesOfClass(ThrownEnderpearl.class, aabb);
		if (enderPearls.isEmpty()) {
			return;
		}
		BlockPos endpoint = self.getEndpoint();
		if (endpoint == null) {
			return;
		}
		Vec3i offset = endpoint.subtract(worldPosition);
		for (ThrownEnderpearl pearl : enderPearls) {
			pearl.teleportRelative(offset.getX(), offset.getY(), offset.getZ());
		}
	}

	public boolean hasValidDestination() {
		BlockPos nextDest = getNextDestination();
		return nextDest != null && isValidDestination(nextDest);
	}

	private boolean isValidDestination(BlockPos nextDest) {
		Block block = level.getBlockState(nextDest).getBlock();
		return block instanceof LuminizerBlock;
	}

	@Nullable
	public BlockPos getValidatedDestination() {
		BlockPos nextDest = getNextDestination();
		return nextDest != null && isValidDestination(nextDest) ? nextDest : null;
	}

	@Nullable
	private BlockPos getEndpoint() {
		Set<LuminizerBlockEntity> pointsPassed = new ReferenceOpenHashSet<>();
		LuminizerBlockEntity relay = this;
		BlockPos lastCoords = null;

		while (true) {
			if (!pointsPassed.add(relay)) {
				return null; // Circular path
			}

			BlockPos coords = relay.getValidatedDestination();
			if (coords == null) {
				return lastCoords;
			}

			BlockEntity tile = level.getBlockEntity(coords);
			if (tile instanceof LuminizerBlockEntity tileRelay) {
				relay = tileRelay;
			} else {
				return lastCoords;
			}

			lastCoords = coords;
		}
	}

	public void setNoParticle() {
		noParticle = true;
		if (level != null) {
			level.blockEntityChanged(worldPosition);
		}
	}

	public boolean isNoParticle() {
		return noParticle;
	}

	@Nullable
	public Vec3 getMovementVector() {
		BlockPos dest = getNextDestination();
		return dest == null ? null : getMovementVector(dest);
	}

	private Vec3 getMovementVector(BlockPos dest) {
		return new Vec3(
				dest.getX() - worldPosition.getX(),
				dest.getY() - worldPosition.getY(),
				dest.getZ() - worldPosition.getZ()
		);
	}

	@Nullable
	@Override
	public BlockPos getBinding() {
		return bindPos;
	}

	@Nullable
	public BlockPos getNextDestination() {
		BlockState state = getBlockState();
		return state.getBlock() instanceof LuminizerBlock luminizer ? luminizer.getNextDestination(level, state, getBlockPos(), this) : null;
	}

	@Override
	public boolean bindTo(Player player, ItemStack wand, BlockPos pos, Direction side) {
		if (!(player.level().getBlockState(pos).getBlock() instanceof LuminizerBlock)
				|| pos.distSqr(getBlockPos()) > MAX_DIST * MAX_DIST) {
			return false;
		}

		bindPos = pos;
		if (level != null) {
			level.blockEntityChanged(worldPosition);
			level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
		}
		return true;
	}

	@Override
	public boolean onPhantomInked(@Nullable Player player, ItemStack stack, Direction side) {
		if (isNoParticle()) {
			return false;
		}
		if (!level.isClientSide()) {
			if (player == null || !player.hasInfiniteMaterials()) {
				stack.shrink(1);
			}
			setNoParticle();
			level.gameEvent(null, GameEvent.BLOCK_CHANGE, getBlockPos());
			level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
		}
		return true;
	}

	@Override
	protected void loadAdditional(CompoundTag cmp, HolderLookup.Provider registries) {
		bindPos = NbtUtils.readBlockPos(cmp, TAG_BIND_POS)
				.filter(pos -> pos.getY() != Integer.MIN_VALUE)
				.orElse(null);
		noParticle = cmp.getBoolean(TAG_NO_PARTICLE);
	}

	@Override
	protected void saveAdditional(CompoundTag cmp, HolderLookup.Provider registries) {
		if (bindPos != null) {
			cmp.put(TAG_BIND_POS, NbtUtils.writeBlockPos(bindPos));
		}
		cmp.putBoolean(TAG_NO_PARTICLE, noParticle);
	}

	@Override
	public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
		var tag = super.getUpdateTag(registries);
		saveAdditional(tag, registries);
		return tag;
	}

	@Override
	public Packet<ClientGamePacketListener> getUpdatePacket() {
		return ClientboundBlockEntityDataPacket.create(this);
	}
}
