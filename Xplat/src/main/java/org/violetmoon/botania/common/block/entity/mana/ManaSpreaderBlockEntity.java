/*
 * This class is distributed as part of the Botania Mod.
 * Get the Source Code in github:
 * https://github.com/Vazkii/Botania
 *
 * Botania is Open Source and distributed under the
 * Botania License: http://botaniamod.net/license.php
 */
package org.violetmoon.botania.common.block.entity.mana;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

import com.mojang.blaze3d.platform.Window;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntArrayTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

import org.violetmoon.botania.api.BotaniaAPI;
import org.violetmoon.botania.api.BotaniaAPIClient;
import org.violetmoon.botania.api.block.capabilities.WandBindable;
import org.violetmoon.botania.api.block.capabilities.Wandable;
import org.violetmoon.botania.api.block.entity.Bound;
import org.violetmoon.botania.api.client.capability.WandHUD;
import org.violetmoon.botania.api.internal.ManaBurst;
import org.violetmoon.botania.api.internal.ManaChangeNotifier;
import org.violetmoon.botania.api.internal.WakeHandler;
import org.violetmoon.botania.api.mana.BasicLensItem;
import org.violetmoon.botania.api.mana.BurstProperties;
import org.violetmoon.botania.api.mana.ControlLensItem;
import org.violetmoon.botania.api.mana.KeyLocked;
import org.violetmoon.botania.api.mana.LensEffectItem;
import org.violetmoon.botania.api.mana.ManaBlockType;
import org.violetmoon.botania.api.mana.ManaNetworkAction;
import org.violetmoon.botania.api.mana.ManaPool;
import org.violetmoon.botania.api.mana.ManaReceiver;
import org.violetmoon.botania.api.mana.ManaSpreader;
import org.violetmoon.botania.client.core.helper.RenderHelper;
import org.violetmoon.botania.common.block.entity.BotaniaBlockEntities;
import org.violetmoon.botania.common.block.entity.ExposedSimpleInventoryBlockEntity;
import org.violetmoon.botania.common.block.mana.ManaSpreaderBlock;
import org.violetmoon.botania.common.entity.ManaBurstEntity;
import org.violetmoon.botania.common.entity.ManaBurstEntity.PositionProperties;
import org.violetmoon.botania.common.handler.BotaniaSounds;
import org.violetmoon.botania.common.handler.ManaNetworkHandler;
import org.violetmoon.botania.common.item.LexicaBotaniaItem;
import org.violetmoon.botania.xplat.BotaniaConfig;

import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.Nullable;
import org.jetbrains.annotations.UnknownNullability;

public class ManaSpreaderBlockEntity extends ExposedSimpleInventoryBlockEntity
		implements WandBindable, Bound, KeyLocked, ThrottledPacket<ManaSpreaderBlockEntity>, ManaSpreader, Wandable,
		ManaChangeNotifier, WakeHandler.Sleeper {
	/** (CLAUDE) Safety net for changes to adjacent pools that didn't cause any event. */
	private static final int POOL_CHECK_INTERVAL = 40;
	private boolean waitingForPools;
	private boolean shouldCheckPools = true;

	private static final int TICKS_ALLOWED_WITHOUT_PINGBACK = 20;
	private static final double PINGBACK_EXPIRED_SEARCH_DISTANCE = 0.5;

	private static final String TAG_UUID = "uuid";
	private static final String TAG_MANA = "mana";
	private static final String TAG_REQUEST_UPDATE = "requestUpdate";
	private static final String TAG_ROTATION_X = "rotationX";
	private static final String TAG_ROTATION_Y = "rotationY";
	private static final String TAG_CAN_SHOOT_BURST = "canShootBurst";
	private static final String TAG_PINGBACK_TICKS = "pingbackTicks";
	private static final String TAG_LAST_PINGBACK_X = "lastPingbackX";
	private static final String TAG_LAST_PINGBACK_Y = "lastPingbackY";
	private static final String TAG_LAST_PINGBACK_Z = "lastPingbackZ";

	private static final String TAG_FORCE_CLIENT_BINDING_POS = "forceClientBindingPos";

	// Map Maker Tags

	private static final String TAG_INPUT_KEY = "inputKey";
	private static final String TAG_OUTPUT_KEY = "outputKey";

	private static final String TAG_MAPMAKER_OVERRIDE = "mapmakerOverrideEnabled";
	private static final String TAG_FORCED_COLOR = "mmForcedColor";
	private static final String TAG_FORCED_MANA_PAYLOAD = "mmForcedManaPayload";
	private static final String TAG_FORCED_TICKS_BEFORE_MANA_LOSS = "mmForcedTicksBeforeManaLoss";
	private static final String TAG_FORCED_MANA_LOSS_PER_TICK = "mmForcedManaLossPerTick";
	private static final String TAG_FORCED_GRAVITY = "mmForcedGravity";
	private static final String TAG_FORCED_VELOCITY_MULTIPLIER = "mmForcedVelocityMultiplier";

	private boolean mapmakerOverride = false;
	private int mmForcedColor = 0x20FF20;
	private int mmForcedManaPayload = 160;
	private int mmForcedTicksBeforeManaLoss = 60;
	private float mmForcedManaLossPerTick = 4F;
	private float mmForcedGravity = 0F;
	private float mmForcedVelocityMultiplier = 1F;

	private String inputKey = "";
	private String outputKey = "";

	// End Map Maker Tags

	private UUID identity = UUID.randomUUID();

	private int mana;
	private float yRot, xRot;

	private boolean requestsClientUpdate;
	private boolean hasReceivedInitialPacket;
	private boolean markedForSync;
	private boolean firstTick = true;

	@Nullable
	private ManaReceiver receiver = null;
	@Nullable
	private ManaReceiver receiverLastTick = null;

	private boolean poweredLastTick = true;
	public boolean canShootBurst = true;
	public int lastBurstDeathTick = -1;
	public int burstParticleTick = 0;

	public int pingbackTicks = 0;
	public double lastPingbackX = 0;
	public double lastPingbackY = Integer.MIN_VALUE;
	public double lastPingbackZ = 0;

	@Nullable
	private List<PositionProperties> lastTentativeBurst;
	private boolean invalidTentativeBurst;

	private boolean redstoneRecheck = false;

	public ManaSpreaderBlockEntity(BlockPos pos, BlockState state) {
		super(BotaniaBlockEntities.MANA_SPREADER, pos, state, true);
	}

	@Override
	public boolean isFull() {
		return mana >= getMaxMana();
	}

	@Override
	public void receiveMana(int mana) {
		int oldMana = this.mana;
		this.mana = Math.min(this.mana + mana, getMaxMana());
		if (this.mana < oldMana) {
			shouldCheckPools = true;
		}
		if (this.mana != oldMana) {
			WakeHandler.manaChanged(level, worldPosition);
		}
		markForPersisting();
		markForPotentialSync();
	}

	@Override
	public void setRemoved() {
		super.setRemoved();
		WakeHandler handler = WakeHandler.get(level);
		if (handler != null) {
			handler.unsubscribe(this);
			waitingForPools = false;
		}
		if (getLevel().isClientSide()) {
			BotaniaAPI.instance().getManaNetworkInstance().fireManaNetworkEvent(this, ManaBlockType.COLLECTOR, ManaNetworkAction.REMOVE);
		}
	}

	@Override
	public void clearRemoved() {
		super.clearRemoved();
		WakeHandler.manaChanged(level, worldPosition);
	}

	@Override
	public void wakeUp() {
		shouldCheckPools = true;
	}

	private void awaitPoolChanges(Level level, BlockPos worldPosition) {
		WakeHandler handler = WakeHandler.get(level);
		if (!waitingForPools && handler != null) {
			WakeHandler.Conditions conditions = new WakeHandler.Conditions();
			for (Direction dir : Direction.values()) {
				conditions.awaitMana(worldPosition.relative(dir));
			}
			handler.subscribe(this, conditions);
			waitingForPools = true;
		}
	}

	private void takeManaFromPools(Level level, BlockPos worldPosition) {
		for (Direction dir : Direction.values()) {
			var relPos = worldPosition.relative(dir);
			if (level.hasChunkAt(relPos)) {
				var receiverAt = ManaReceiver.LOOKUP.find(level, relPos, dir.getOpposite());
				if (receiverAt instanceof ManaPool pool) {
					if (!(pool instanceof ManaChangeNotifier)) {
						// (CLAUDE) this pool won't tell us about changes
						shouldCheckPools = true;
					}
					if (pool != receiver || getSpreaderBlock().isRedstoneTriggered()) {
						if (pool instanceof KeyLocked locked && !locked.getOutputKey().equals(getInputKey())) {
							continue;
						}

						int manaInPool = pool.getCurrentMana();
						if (manaInPool > 0 && !isFull()) {
							int manaMissing = getMaxMana() - mana;
							int manaToRemove = Math.min(manaInPool, manaMissing);
							pool.receiveMana(-manaToRemove);
							receiveMana(manaToRemove);
						}
					}
				}
			}
		}
	}

	public static void commonTick(Level level, BlockPos worldPosition, BlockState state, ManaSpreaderBlockEntity self) {
		if (level.isClientSide()) {
			boolean inNetwork = ManaNetworkHandler.instance.isCollectorIn(level, self);
			if (!inNetwork && !self.isRemoved()) {
				BotaniaAPI.instance().getManaNetworkInstance()
						.fireManaNetworkEvent(self, ManaBlockType.COLLECTOR, ManaNetworkAction.ADD);
			}
		}

		if (self.redstoneRecheck) {
			if (level.hasNeighborSignal(worldPosition)) {
				level.setBlock(
						worldPosition,
						state.setValue(BlockStateProperties.POWERED, true),
						Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE
				);
				state = level.getBlockState(worldPosition);
			}
			self.redstoneRecheck = false;
			level.blockEntityChanged(worldPosition);
		}

		if (level.isClientSide() || self.shouldCheckPools || self.receiverLastTick != self.receiver
				|| (level.getGameTime() + state.getSeed(worldPosition)) % POOL_CHECK_INTERVAL == 0) {
			self.awaitPoolChanges(level, worldPosition);
			// (CLAUDE) needs to be reset first, since taking mana from a pool causes another check in the next tick
			self.shouldCheckPools = false;
			self.takeManaFromPools(level, worldPosition);
		}

		if (self.firstTick || self.needsNewBurstSimulation()) {
			self.checkForReceiver();
			self.firstTick = false;
		}

		if (!self.canShootBurst) {
			if (self.pingbackTicks <= 0) {
				double x = self.lastPingbackX;
				double y = self.lastPingbackY;
				double z = self.lastPingbackZ;
				AABB aabb = new AABB(x, y, z, x, y, z).inflate(PINGBACK_EXPIRED_SEARCH_DISTANCE, PINGBACK_EXPIRED_SEARCH_DISTANCE, PINGBACK_EXPIRED_SEARCH_DISTANCE);
				@SuppressWarnings("unchecked")
				List<ManaBurst> bursts = (List<ManaBurst>) (List<?>) level.getEntitiesOfClass(ThrowableProjectile.class, aabb, ManaBurst.class::isInstance);
				ManaBurst found = null;
				UUID identity = self.getIdentifier();
				for (ManaBurst burst : bursts) {
					if (identity.equals(burst.getShooterUUID())) {
						found = burst;
						break;
					}
				}

				if (found != null) {
					found.ping();
				} else {
					self.setCanShoot(true);
				}
			} else {
				self.pingbackTicks--;
			}
		}

		boolean powered = state.getValue(BlockStateProperties.POWERED);
		boolean shouldShoot = !powered;

		boolean redstoneSpreader = self.getSpreaderBlock().isRedstoneTriggered();
		if (redstoneSpreader) {
			shouldShoot = powered && !self.poweredLastTick;
		}

		if (shouldShoot && self.receiver instanceof KeyLocked locked) {
			shouldShoot = locked.getInputKey().equals(self.getOutputKey());
		}

		ItemStack lens = self.getItemHandler().getItem(0);
		ControlLensItem control = self.getLensController(lens);
		if (control != null) {
			if (redstoneSpreader) {
				if (shouldShoot) {
					control.onControlledSpreaderPulse(lens, self);
				}
			} else {
				control.onControlledSpreaderTick(lens, self, powered);
			}

			shouldShoot = shouldShoot && control.allowBurstShooting(lens, self, powered);
		}

		if (shouldShoot) {
			self.tryShootBurst();
		}

		if (!level.isClientSide()) {
			if (self.receiverLastTick != self.receiver) {
				self.requestsClientUpdate = true;
				self.markForImmediateSync();
			} else {
				self.maybeSyncNow();
			}
		}

		self.poweredLastTick = powered;
		self.receiverLastTick = self.receiver;
	}

	@Override
	protected void saveAdditional(CompoundTag cmp, HolderLookup.Provider registries) {
		super.saveAdditional(cmp, registries);

		cmp.putUUID(TAG_UUID, getIdentifier());

		cmp.putInt(TAG_MANA, mana);
		cmp.putFloat(TAG_ROTATION_Y, yRot);
		cmp.putFloat(TAG_ROTATION_X, xRot);
		cmp.putBoolean(TAG_REQUEST_UPDATE, requestsClientUpdate);
		cmp.putBoolean(TAG_CAN_SHOOT_BURST, canShootBurst);

		cmp.putInt(TAG_PINGBACK_TICKS, pingbackTicks);
		cmp.putDouble(TAG_LAST_PINGBACK_X, lastPingbackX);
		cmp.putDouble(TAG_LAST_PINGBACK_Y, lastPingbackY);
		cmp.putDouble(TAG_LAST_PINGBACK_Z, lastPingbackZ);

		cmp.putString(TAG_INPUT_KEY, inputKey);
		cmp.putString(TAG_OUTPUT_KEY, outputKey);

		cmp.put(TAG_FORCE_CLIENT_BINDING_POS,
				receiver == null ? new IntArrayTag(new int[0]) : NbtUtils.writeBlockPos(receiver.getManaReceiverPos()));

		cmp.putBoolean(TAG_MAPMAKER_OVERRIDE, mapmakerOverride);
		cmp.putInt(TAG_FORCED_COLOR, mmForcedColor);
		cmp.putInt(TAG_FORCED_MANA_PAYLOAD, mmForcedManaPayload);
		cmp.putInt(TAG_FORCED_TICKS_BEFORE_MANA_LOSS, mmForcedTicksBeforeManaLoss);
		cmp.putFloat(TAG_FORCED_MANA_LOSS_PER_TICK, mmForcedManaLossPerTick);
		cmp.putFloat(TAG_FORCED_GRAVITY, mmForcedGravity);
		cmp.putFloat(TAG_FORCED_VELOCITY_MULTIPLIER, mmForcedVelocityMultiplier);
	}

	@Override
	protected void loadAdditional(CompoundTag cmp, HolderLookup.Provider registries) {
		super.loadAdditional(cmp, registries);

		if (cmp.hasUUID(TAG_UUID)) {
			identity = cmp.getUUID(TAG_UUID);
		}

		mana = cmp.getInt(TAG_MANA);
		yRot = cmp.getFloat(TAG_ROTATION_Y);
		xRot = cmp.getFloat(TAG_ROTATION_X);
		requestsClientUpdate = cmp.getBoolean(TAG_REQUEST_UPDATE);

		inputKey = cmp.getString(TAG_INPUT_KEY);
		outputKey = cmp.getString(TAG_OUTPUT_KEY);

		mapmakerOverride = cmp.getBoolean(TAG_MAPMAKER_OVERRIDE);
		mmForcedColor = cmp.getInt(TAG_FORCED_COLOR);
		mmForcedManaPayload = cmp.getInt(TAG_FORCED_MANA_PAYLOAD);
		mmForcedTicksBeforeManaLoss = cmp.getInt(TAG_FORCED_TICKS_BEFORE_MANA_LOSS);
		mmForcedManaLossPerTick = cmp.getFloat(TAG_FORCED_MANA_LOSS_PER_TICK);
		mmForcedGravity = cmp.getFloat(TAG_FORCED_GRAVITY);
		mmForcedVelocityMultiplier = cmp.getFloat(TAG_FORCED_VELOCITY_MULTIPLIER);

		canShootBurst = !cmp.contains(TAG_CAN_SHOOT_BURST) || cmp.getBoolean(TAG_CAN_SHOOT_BURST);

		pingbackTicks = cmp.getInt(TAG_PINGBACK_TICKS);
		lastPingbackX = cmp.getDouble(TAG_LAST_PINGBACK_X);
		lastPingbackY = cmp.getDouble(TAG_LAST_PINGBACK_Y);
		lastPingbackZ = cmp.getDouble(TAG_LAST_PINGBACK_Z);

		if (requestsClientUpdate && level != null) {
			NbtUtils.readBlockPos(cmp, TAG_FORCE_CLIENT_BINDING_POS).ifPresentOrElse(
					pos -> ManaReceiver.LOOKUP.find(level, pos, null),
					() -> receiver = null
			);
		}

		if (level != null && level.isClientSide()) {
			hasReceivedInitialPacket = true;
		}

		if (cmp.contains("redstoneRecheck")) {
			redstoneRecheck = true;
		}
	}

	@Override
	public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
		var tag = new CompoundTag();
		// FIXME: figure this out separately
		saveAdditional(tag, registries);

		requestsClientUpdate = false;
		return tag;
	}

	@Override
	public boolean canReceiveManaFromBursts() {
		return true;
	}

	@Override
	@UnknownNullability
	public Level getManaReceiverLevel() {
		return getLevel();
	}

	@Override
	public BlockPos getManaReceiverPos() {
		return getBlockPos();
	}

	@Override
	public int getCurrentMana() {
		return mana;
	}

	@Override
	public boolean onUsedByWand(@Nullable Player player, ItemStack wand, Direction side) {
		if (player == null) {
			// TODO allow wand in dispenser to rotate spreader
			return false;
		}

		if (!player.isShiftKeyDown()) {
			level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_ALL);
		} else {
			BlockHitResult bpos = LexicaBotaniaItem.doRayTrace(level, player, ClipContext.Fluid.NONE);
			if (!level.isClientSide()) {
				double x = bpos.getLocation().x - getBlockPos().getX() - 0.5;
				double y = bpos.getLocation().y - getBlockPos().getY() - 0.5;
				double z = bpos.getLocation().z - getBlockPos().getZ() - 0.5;

				if (bpos.getDirection() != Direction.DOWN && bpos.getDirection() != Direction.UP) {
					Vec3 clickVector = new Vec3(x, 0, z);
					Vec3 relative = new Vec3(-0.5, 0, 0);
					double angle = Math.acos(clickVector.dot(relative) / (relative.length() * clickVector.length())) * 180D / Math.PI;

					yRot = (float) angle + 180F;
					if (clickVector.z < 0) {
						yRot = 360 - yRot;
					}
				}

				double angle = y * 180;
				xRot = -(float) angle;

				level.blockEntityChanged(worldPosition);
				requestsClientUpdate = true;
			}
		}
		return true;
	}

	private boolean needsNewBurstSimulation() {
		if (level.isClientSide() && !hasReceivedInitialPacket) {
			return false;
		}

		if (lastTentativeBurst == null) {
			return true;
		}

		for (PositionProperties props : lastTentativeBurst) {
			if (!props.contentsEqual(level)) {
				invalidTentativeBurst = props.isInvalidIn(level);
				return !invalidTentativeBurst;
			}
		}

		return false;
	}

	private void tryShootBurst() {
		boolean redstone = getSpreaderBlock().isRedstoneTriggered();
		if ((receiver != null || redstone) && !invalidTentativeBurst) {
			if (canShootBurst && (redstone || receiver.canReceiveManaFromBursts() && !receiver.isFull())) {
				ManaBurstEntity burst = getBurst(false);
				if (burst != null) {
					if (!level.isClientSide()) {
						this.receiveMana(-burst.getStartingMana());
						burst.setShooterUUID(getIdentifier());
						level.addFreshEntity(burst);
						burst.ping();
						if (!BotaniaConfig.common().silentSpreaders()) {
							level.playSound(null, worldPosition, BotaniaSounds.SPREADER_FIRE, SoundSource.BLOCKS, 0.05F * (getSpreaderBlock().isCovered() ? 0.2F : 1F), 0.7F + 0.3F * (float) Math.random());
						}
					}
				}
			}
		}
	}

	public ManaSpreaderBlock getSpreaderBlock() {
		return (ManaSpreaderBlock) getBlockState().getBlock();
	}

	// Should only be called on server
	public void checkForReceiver() {
		ItemStack stack = getItemHandler().getItem(0);
		ControlLensItem control = getLensController(stack);
		if (control != null && !control.allowBurstShooting(stack, this, false)) {
			return;
		}

		ManaBurstEntity fakeBurst = getBurst(true);
		fakeBurst.setScanBeam();
		ManaReceiver receiver = fakeBurst.getCollidedTile(true);

		if (receiver != null && receiver.getManaReceiverLevel().hasChunkAt(receiver.getManaReceiverPos())) {
			this.receiver = receiver;
		} else {
			this.receiver = null;
		}
		lastTentativeBurst = fakeBurst.propsList;
	}

	@Override
	public ManaBurst runBurstSimulation() {
		ManaBurstEntity fakeBurst = getBurst(true);
		fakeBurst.setScanBeam();
		fakeBurst.getCollidedTile(true);
		return fakeBurst;
	}

	@Nullable
	@Contract("true -> !null")
	private ManaBurstEntity getBurst(boolean fake) {
		BurstProperties props = getSpreaderBlock().getDefaultBurstProperties();

		ItemStack lens = getItemHandler().getItem(0);
		if (!lens.isEmpty() && lens.getItem() instanceof LensEffectItem lensEffectItem) {
			lensEffectItem.apply(lens, props, level);
		}

		if (getCurrentMana() >= props.maxMana || fake) {
			ManaBurstEntity burst = new ManaBurstEntity(getLevel(), getBlockPos(), getYRot(), getXRot(), fake);
			burst.setSourceLens(lens);

			if (mapmakerOverride) {
				burst.setColor(mmForcedColor);
				burst.setMana(mmForcedManaPayload);
				burst.setStartingMana(mmForcedManaPayload);
				burst.setMinManaLoss(mmForcedTicksBeforeManaLoss);
				burst.setManaLossPerTick(mmForcedManaLossPerTick);
				burst.setGravity(mmForcedGravity);
				burst.setDeltaMovement(burst.getDeltaMovement().scale(mmForcedVelocityMultiplier));
			} else {
				burst.setColor(props.color);
				burst.setMana(props.maxMana);
				burst.setStartingMana(props.maxMana);
				burst.setMinManaLoss(props.ticksBeforeManaLoss);
				burst.setManaLossPerTick(props.manaLossPerTick);
				burst.setGravity(props.gravity);
				burst.setDeltaMovement(burst.getDeltaMovement().scale(props.motionModifier));
			}

			return burst;
		}
		return null;
	}

	@Nullable
	public ControlLensItem getLensController(ItemStack stack) {
		if (!stack.isEmpty() && stack.getItem() instanceof ControlLensItem control) {
			if (control.isControlLens(stack)) {
				return control;
			}
		}

		return null;
	}

	public static class WandHud implements WandHUD {
		private final ManaSpreaderBlockEntity spreader;

		public WandHud(ManaSpreaderBlockEntity spreader) {
			this.spreader = spreader;
		}

		@Override
		public void renderHUD(GuiGraphics gui, Window window, Font font, float partialTick) {
			String spreaderName = new ItemStack(spreader.getBlockState().getBlock()).getHoverName().getString();

			ItemStack lensStack = spreader.getItemHandler().getItem(0);
			ItemStack recieverStack = spreader.receiver == null ? ItemStack.EMPTY : new ItemStack(spreader.level.getBlockState(spreader.receiver.getManaReceiverPos()).getBlock());

			int width = 4 + Collections.max(Arrays.asList(
					102, // Mana bar width
					font.width(spreaderName),
					RenderHelper.itemWithNameWidth(lensStack, font),
					RenderHelper.itemWithNameWidth(recieverStack, font)
			));
			int height = 22 + (lensStack.isEmpty() ? 0 : 18) + (recieverStack.isEmpty() ? 0 : 18);

			int centerX = window.getGuiScaledWidth() / 2;
			int centerY = window.getGuiScaledHeight() / 2;
			RenderHelper.renderHUDBox(gui, centerX - width / 2, centerY + 8, centerX + width / 2, centerY + 8 + height);

			int color = spreader.getSpreaderBlock().getHudColor();
			BotaniaAPIClient.instance().drawSimpleManaHUD(gui, window, font, color, spreader.getCurrentMana(), spreader.getMaxMana(), spreaderName);
			RenderHelper.renderItemWithNameCentered(gui, window, font, recieverStack, centerY + 30, color);
			RenderHelper.renderItemWithNameCentered(gui, window, font,
					lensStack, centerY + (recieverStack.isEmpty() ? 30 : 48), color
			);
		}
	}

	@Override
	public void onClientDisplayTick() {
		if (level != null) {
			ManaBurstEntity burst = getBurst(true);
			burst.getCollidedTile(false);
		}
	}

	@Override
	public float getManaYieldMultiplier(ManaBurst burst) {
		return 1F;
	}

	@Override
	protected SimpleContainer createItemHandler() {
		return new SimpleContainer(1) {
			@Override
			public int getMaxStackSize() {
				return 1;
			}

			@Override
			public boolean canPlaceItem(int index, ItemStack stack) {
				return !stack.isEmpty() && stack.getItem() instanceof BasicLensItem;
			}
		};
	}

	@Override
	public void setChanged() {
		super.setChanged();
		if (level != null) {
			if (!level.isClientSide()) {
				checkForReceiver();
			}
		}
	}

	@Nullable
	@Override
	public BlockPos getBinding() {
		if (receiver == null) {
			return null;
		}

		return receiver.getManaReceiverPos();
	}

	@Override
	public int getMaxMana() {
		return getSpreaderBlock().getManaCapacity();
	}

	@Override
	public String getInputKey() {
		return inputKey;
	}

	@Override
	public String getOutputKey() {
		return outputKey;
	}

	@Override
	public boolean bindTo(Player player, ItemStack wand, BlockPos pos, Direction side) {
		Vec3 thisVec = Vec3.atCenterOf(getBlockPos());
		Vec3 blockVec = getBlockCenter(pos, player.level());

		// [VanillaCopy] LookControl::getXRotD() and getYRotD()
		double xd = blockVec.x - thisVec.x;
		double yd = blockVec.y - thisVec.y;
		double zd = blockVec.z - thisVec.z;
		double sd = Math.sqrt(xd * xd + zd * zd);

		yRot = (float) (Mth.atan2(zd, xd) * 180 / Math.PI) - 90;
		xRot = (float) -(Mth.atan2(yd, sd) * 180 / Math.PI);

		markForPersisting();
		markForImmediateSync();
		checkForReceiver();
		return true;
	}

	private static Vec3 getBlockCenter(BlockPos pos, Level level) {
		VoxelShape shape = level.getBlockState(pos).getShape(level, pos);
		if (shape.isEmpty()) {
			return pos.getCenter();
		}
		return new Vec3(
				pos.getX() + (shape.min(Direction.Axis.X) + shape.max(Direction.Axis.X)) / 2,
				pos.getY() + (shape.min(Direction.Axis.Y) + shape.max(Direction.Axis.Y)) / 2,
				pos.getZ() + (shape.min(Direction.Axis.Z) + shape.max(Direction.Axis.Z)) / 2);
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
		return 11;
	}

	@Override
	public ManaSpreaderBlockEntity getSelf() {
		return this;
	}

	@Override
	public float getYRot() {
		return yRot;
	}

	@Override
	public float getXRot() {
		return xRot;
	}

	@Override
	public void setYRot(float rot) {
		yRot = rot;
	}

	@Override
	public void setXRot(float rot) {
		xRot = rot;
	}

	public void addYRot(float angle) {
		yRot += angle;
		if (yRot >= 360) {
			yRot -= 360;
		} else if (yRot < 0) {
			yRot += 360;
		}
		if (!level.isClientSide()) {
			checkForReceiver();
		}
	}

	public void rotate(Rotation rotation) {
		switch (rotation) {
			case CLOCKWISE_90 -> addYRot(270);
			case CLOCKWISE_180 -> addYRot(180);
			case COUNTERCLOCKWISE_90 -> addYRot(90);
			case NONE -> {
			}
		}
	}

	public void mirror(Mirror mirror) {
		switch (mirror) {
			case LEFT_RIGHT -> yRot = 360 - yRot;
			case FRONT_BACK -> yRot = 180 - yRot;
			case NONE -> {
			}
		}
		if (!level.isClientSide()) {
			checkForReceiver();
		}
	}

	@Override
	public void commitRedirection() {
		if (level != null && !level.isClientSide()) {
			level.blockEntityChanged(worldPosition);
			markForImmediateSync();
		}
	}

	@Override
	public void setCanShoot(boolean canShoot) {
		canShootBurst = canShoot;
	}

	@Override
	public int getBurstParticleTick() {
		return burstParticleTick;
	}

	@Override
	public void setBurstParticleTick(int i) {
		burstParticleTick = i;
	}

	@Override
	public int getLastBurstDeathTick() {
		return lastBurstDeathTick;
	}

	@Override
	public void setLastBurstDeathTick(int i) {
		lastBurstDeathTick = i;
	}

	@Override
	public void pingback(ManaBurst burst, UUID expectedIdentity) {
		if (getIdentifier().equals(expectedIdentity)) {
			pingbackTicks = TICKS_ALLOWED_WITHOUT_PINGBACK;
			Entity e = burst.entity();
			lastPingbackX = e.getX();
			lastPingbackY = e.getY();
			lastPingbackZ = e.getZ();
			setCanShoot(false);
		}
	}

	@Override
	public UUID getIdentifier() {
		return identity;
	}

}
