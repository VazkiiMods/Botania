/*
 * This class is distributed as part of the Botania Mod.
 * Get the Source Code in github:
 * https://github.com/Vazkii/Botania
 *
 * Botania is Open Source and distributed under the
 * Botania License: http://botaniamod.net/license.php
 */
package org.violetmoon.botania.api.block.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;

import org.violetmoon.botania.api.BotaniaAPI;
import org.violetmoon.botania.api.block.RedstoneSensitiveBlock;
import org.violetmoon.botania.api.capability.BlockApiAccess;
import org.violetmoon.botania.api.internal.WakeHandler;
import org.violetmoon.botania.common.annotations.SoftImplement;
import org.violetmoon.botania.common.block.entity.mana.ThrottledPacket;
import org.violetmoon.botania.common.block.flower.FloatingSpecialFlowerBlock;
import org.violetmoon.botania.common.lib.BotaniaTags;

import org.jetbrains.annotations.Nullable;

/**
 * Common superclass of all magical flower block entities
 */
public abstract class SpecialFlowerBlockEntity extends BlockEntity
		implements FloatingFlowerProvider, ThrottledPacket<SpecialFlowerBlockEntity>, WakeHandler.Sleeper {
	public static final int PODZOL_DELAY = 5;
	public static final int MYCELIUM_DELAY = 10;
	/** Block state seeds are 48 bit values, but appear to potentially fill the higher bits with ones */
	public static final long SEED_MASK = 0x0000_FFFF_FFFF_FFFFL;

	private final FloatingFlower floatingData = new FloatingFlowerImpl();

	private @Nullable BlockApiAccess<Bound> spooferCache;
	private @Nullable BlockPos positionOverride;
	private boolean isFloating;
	private long cachedSeed;
	private boolean markedForSync;
	private boolean redstoneRecheck = false;

	/** (CLAUDE) How often awake flowers check whether there's still something to do. */
	private static final int SLEEP_CHECK_INTERVAL = 20;
	/** (CLAUDE) Safety net for changes that don't cause any event, e.g. blocks replaced directly by other mods. */
	private static final int MAX_SLEEP_TICKS = 200;
	private WakeHandler.@Nullable Conditions wakeConditions;
	private long sleepUntil;
	private long awakeSince = -1;

	private static final String TAG_FLOATING_DATA = "floating";

	public SpecialFlowerBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
		this.cachedSeed = state.getSeed(pos) & SEED_MASK;
	}

	@SuppressWarnings("deprecation")
	@Override
	public void setBlockState(BlockState state) {
		super.setBlockState(state);
		this.cachedSeed = state.getSeed(getBlockPos()) & SEED_MASK;
		wakeUp();
	}

	@Nullable
	protected Bound getSpoofer() {
		if (level == null) {
			return null;
		}

		BlockPos below = worldPosition.below();
		BlockState belowState = level.getBlockState(below);
		if (!belowState.is(BotaniaTags.Blocks.FLOWER_POSITION_SPOOFERS)) {
			return null;
		}

		if (spooferCache == null) {
			spooferCache = level instanceof ServerLevel serverLevel
					? Bound.LOOKUP.createCache(serverLevel, below)
					: Bound.LOOKUP.wrapUncached(level, below);
		}

		return spooferCache.find(belowState);
	}

	public static void commonTick(Level level, BlockPos worldPosition, BlockState state, SpecialFlowerBlockEntity self) {
		if (self.isAsleep()) {
			self.maybeSyncNow();
			if (level.getGameTime() < self.sleepUntil) {
				return;
			}
			self.wakeUp();
		}

		if (self.isFloating != state.is(BotaniaTags.Blocks.FLOATING_FLOWERS)) {
			BotaniaAPI.LOGGER.error("Special flower changed floating state, this is not supported!", new Throwable());
			self.isFloating = !self.isFloating;
		}
		Bound spoofer = self.getSpoofer();
		self.positionOverride = spoofer != null ? spoofer.getBinding() : null;

		if (self.redstoneRecheck) {
			if (level.hasNeighborSignal(worldPosition) && state.hasProperty(BlockStateProperties.POWERED)) {
				level.setBlock(
						worldPosition,
						state.setValue(BlockStateProperties.POWERED, true),
						Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE
				);
			}
			self.redstoneRecheck = false;
			level.blockEntityChanged(worldPosition);
		}

		self.tickFlower();
		self.maybeSyncNow();
		self.trySleep(level);
	}

	public final boolean isAsleep() {
		return wakeConditions != null;
	}

	/**
	 * (CLAUDE) Resumes ticking. Needs to be called for any change from outside that could give the flower work to do.
	 */
	@Override
	public final void wakeUp() {
		if (wakeConditions != null) {
			wakeConditions = null;
			awakeSince = -1;
			WakeHandler handler = WakeHandler.get(level);
			if (handler != null) {
				handler.unsubscribe(this);
			}
		}
	}

	@Override
	public final boolean isWokenBy(Entity entity) {
		return wakeConditions != null && wakeConditions.matches(entity);
	}

	private void trySleep(Level level) {
		WakeHandler handler = WakeHandler.get(level);
		if (handler == null || isRemoved()) {
			return;
		}
		long time = level.getGameTime();
		if (awakeSince < 0) {
			awakeSince = time;
		}
		// (CLAUDE) stay awake long enough for flowers with a longer update interval to actually look for work
		if (time - awakeSince <= getUpdateInterval() || !shouldTick(time, SLEEP_CHECK_INTERVAL)
				// (CLAUDE) a spoofer can change its binding at any time
				|| positionOverride != null) {
			return;
		}
		WakeHandler.Conditions conditions = new WakeHandler.Conditions();
		if (canSleep(conditions)) {
			wakeConditions = conditions;
			sleepUntil = time + MAX_SLEEP_TICKS;
			handler.subscribe(this, conditions);
		}
	}

	/**
	 * (CLAUDE) Decides whether this flower can stop ticking on the server until something happens.
	 * Changes to the flower's own block state always wake it up, everything else needs to be added to the conditions.
	 * Flowers with running timers must not sleep.
	 *
	 * @param conditions Receives the events that should wake up the flower.
	 * @return Whether ticking the flower would have no effect until one of these events occurs.
	 */
	protected boolean canSleep(WakeHandler.Conditions conditions) {
		return false;
	}

	@Override
	public void setRemoved() {
		wakeUp();
		super.setRemoved();
	}

	public boolean isPowered() {
		BlockState state = getBlockState();
		if (!(state.getBlock() instanceof RedstoneSensitiveBlock powered)) {
			throw new IllegalStateException(state + " should support redstone power");
		}
		return powered.isPowered(state);
	}

	@Nullable
	@Override
	public FloatingFlower getFloatingData() {
		if (hasLevel() && isFloating()) {
			return floatingData;
		}
		return null;
	}

	public final boolean isFloating() {
		return this.isFloating;
	}

	/**
	 * WARNING: This should only be called during or soon after construction.
	 * Switching between nonfloating/floating at play time is not supported and a fresh
	 * Block Entity should be created instead.
	 */
	public final void setFloating(boolean floating) {
		this.isFloating = floating;
	}

	/**
	 * @return Where this flower's effects are centered at. This can differ from the true TE location due to
	 *         red string spoofers.
	 */
	public final BlockPos getEffectivePos() {
		return positionOverride != null ? positionOverride : getBlockPos();
	}

	protected void tickFlower() {}

	protected int getUpdateInterval() {
		return 1;
	}

	public boolean shouldUpdateThisTick() {
		return shouldTick(level.getGameTime(), getUpdateInterval());
	}

	protected boolean shouldTick(long gameTime, int interval) {
		if (interval <= 1) {
			return true;
		}
		return (int) ((gameTime + cachedSeed) % interval) == 0;
	}

	@Override
	protected void loadAdditional(CompoundTag cmp, HolderLookup.Provider registries) {
		if (getBlockState().getBlock() instanceof FloatingSpecialFlowerBlock) {
			setFloating(true);
		}

		IslandType oldType = floatingData.getIslandType();
		if (cmp.contains(TAG_FLOATING_DATA)) {
			floatingData.readNBT(cmp.getCompound(TAG_FLOATING_DATA), registries);
		}
		if (isFloating() && oldType != floatingData.getIslandType() && level != null && level.isClientSide()) {
			level.sendBlockUpdated(getBlockPos(), getBlockState(), getBlockState(), 0);
		}

		if (cmp.contains("redstoneRecheck")) {
			redstoneRecheck = true;
		}
	}

	@Override
	protected void saveAdditional(CompoundTag cmp, HolderLookup.Provider registries) {
		if (isFloating()) {
			cmp.put(TAG_FLOATING_DATA, floatingData.writeNBT(registries));
		}
	}

	@Override
	public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
		var tag = super.getUpdateTag(registries);
		if (isFloating()) {
			tag.put(TAG_FLOATING_DATA, floatingData.writeNBT(registries));
		}
		return tag;
	}

	@Nullable
	@Override
	public Packet<ClientGamePacketListener> getUpdatePacket() {
		return isFloating() ? ClientboundBlockEntityDataPacket.create(this) : null;
	}

	@Override
	public boolean isMarkedForSync() {
		return markedForSync;
	}

	@Override
	public void setMarkedForSync(boolean markedForSync) {
		this.markedForSync = markedForSync;
	}

	@Override
	public int getSyncInterval() {
		return 17;
	}

	@Override
	public SpecialFlowerBlockEntity getSelf() {
		return this;
	}

	/**
	 * Called when this sub tile is placed in the world (by an entity).
	 */
	public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {}

	/**
	 * Returns a descriptor for the radius of this sub tile. This is called while a player
	 * is looking at the block with a Manaseer Monocle.
	 */
	@Nullable
	public abstract RadiusDescriptor getRadius();

	/**
	 * Returns a descriptor for this flower's secondary radius.
	 * Use for e.g. when a flower has different ranges for picking up and using dropped items.
	 * Called when the player is looking at the block with a Manaseer Monocle.
	 */
	@Nullable
	public RadiusDescriptor getSecondaryRadius() {
		return null;
	}

	/**
	 * Returns the additional delay in ticks that an item must be on the ground before this flower will act on it.
	 */
	public int getModulatedDelay() {
		if (isFloating()) {
			IslandType type = floatingData.getIslandType();
			return type.modulatedDelay();
		}

		// TODO: should be synced with island types somehow
		BlockState below = level.getBlockState(getBlockPos().below());
		if (below.is(Blocks.MYCELIUM)) {
			return MYCELIUM_DELAY;
		}

		if (below.is(Blocks.PODZOL)) {
			return PODZOL_DELAY;
		}

		return 0;
	}

	@SoftImplement("RenderDataBlockEntity")
	@Nullable
	public Object getRenderData() {
		if (isFloating()) {
			return floatingData.getIslandType();
		}
		return null;
	}

	public void emitParticle(ParticleOptions options, double xOffset, double yOffset, double zOffset, double xSpeed, double ySpeed, double zSpeed) {
		if (!level.isClientSide()) {
			return;
		}
		Vec3 offset = level.getBlockState(getEffectivePos()).getOffset(level, getEffectivePos());
		level.addAlwaysVisibleParticle(options,
				getEffectivePos().getX() + offset.x + xOffset,
				getEffectivePos().getY() + offset.y + yOffset,
				getEffectivePos().getZ() + offset.z + zOffset,
				xSpeed, ySpeed, zSpeed
		);
	}
}
