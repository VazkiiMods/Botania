/*
 * This class is distributed as part of the Botania Mod.
 * Get the Source Code in github:
 * https://github.com/Vazkii/Botania
 *
 * Botania is Open Source and distributed under the
 * Botania License: http://botaniamod.net/license.php
 */
package org.violetmoon.botania.common.entity;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

import com.mojang.blaze3d.platform.Window;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

import org.violetmoon.botania.api.BotaniaAPI;
import org.violetmoon.botania.api.client.capability.WandHUD;
import org.violetmoon.botania.api.item.capability.ManaItem;
import org.violetmoon.botania.api.mana.ManaPool;
import org.violetmoon.botania.api.mana.ManaReceiver;
import org.violetmoon.botania.api.mana.capability.ManaSparkAttachable;
import org.violetmoon.botania.api.mana.spark.ManaSpark;
import org.violetmoon.botania.api.mana.spark.ManaSparkHelper;
import org.violetmoon.botania.client.core.helper.RenderHelper;
import org.violetmoon.botania.common.helper.ColorHelper;
import org.violetmoon.botania.common.helper.PlayerHelper;
import org.violetmoon.botania.common.helper.VecHelper;
import org.violetmoon.botania.common.item.BotaniaItems;
import org.violetmoon.botania.common.item.WandOfTheForestItem;
import org.violetmoon.botania.common.lib.BotaniaTags;
import org.violetmoon.botania.network.clientbound.SparkManaFlowEffectPacket;
import org.violetmoon.botania.network.clientbound.SparkNetIndicatorEffectPacket;
import org.violetmoon.botania.xplat.XplatAbstractions;

import org.jetbrains.annotations.Nullable;

public class ManaSparkEntity extends SparkBaseEntity implements ManaSpark {
	private static final int TRANSFER_RATE = 1000;
	private static final String TAG_UPGRADE = "upgrade";
	private static final EntityDataAccessor<ItemStack> UPGRADE = SynchedEntityData.defineId(ManaSparkEntity.class, EntityDataSerializers.ITEM_STACK);

	private final Set<ManaSpark> outgoingTransfers = Collections.newSetFromMap(new WeakHashMap<>());

	private final ArrayList<ManaSpark> inboundTransfers = new ArrayList<>();

	private boolean shouldFilterTransfers = true;
	private boolean receiverWasFull = true;
	private boolean firstTick = true;

	public ManaSparkEntity(EntityType<ManaSparkEntity> type, Level world) {
		super(type, world);
	}

	public ManaSparkEntity(Level world) {
		this(BotaniaEntities.MANA_SPARK, world);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(UPGRADE, ItemStack.EMPTY);
	}

	@Override
	public ItemStack getPickResult() {
		return new ItemStack(getSparkItem());
	}

	@Override
	public void tick() {
		if (level().isClientSide()) {
			return;
		}

		// When loaded, initialize transfers
		if (firstTick) {
			updateTransfers();
		}

		ManaSparkAttachable tile = getAttachedTile();
		if (tile == null) {
			dropAndKill();
			return;
		}
		var receiver = getAttachedManaReceiver();

		ItemStack upgrade = getUpgrade();
		Collection<ManaSpark> outgoingTransfers = getOutgoingTransfers();

		if (upgrade.is(BotaniaItems.SPARK_AUGMENT_DISPERSIVE)) {
			AABB aabb = VecHelper.boxForRange(
					this.position().with(Direction.Axis.Y, getY() + (getBbHeight() / 2.0)),
					ManaSparkHelper.SPARK_SCAN_RANGE);
			List<Player> players = level().getEntitiesOfClass(Player.class, aabb, EntitySelector.ENTITY_STILL_ALIVE);

			Map<Player, Map<ManaItem, Integer>> receivingPlayers = new HashMap<>();

			ItemStack input = new ItemStack(getSparkItem());
			for (Player player : players) {
				List<ItemStack> stacks = new ArrayList<>();
				stacks.addAll(player.getInventory().items);
				stacks.addAll(player.getInventory().armor);

				Container inv = BotaniaAPI.instance().getAccessoriesInventory(player);
				for (int i = 0; i < inv.getContainerSize(); i++) {
					stacks.add(inv.getItem(i));
				}

				for (ItemStack stack : stacks) {
					var manaItem = ManaItem.LOOKUP.find(stack);
					if (stack.isEmpty() || manaItem == null) {
						continue;
					}

					if (manaItem.acceptDispatchedManaFromItem(input)) {
						Map<ManaItem, Integer> receivingStacks;
						boolean add = false;
						if (!receivingPlayers.containsKey(player)) {
							add = true;
							receivingStacks = new HashMap<>();
						} else {
							receivingStacks = receivingPlayers.get(player);
						}

						int recv = Math.min(receiver.getCurrentMana(), Math.min(TRANSFER_RATE, manaItem.getMaxMana() - manaItem.getMana()));
						if (recv > 0) {
							receivingStacks.put(manaItem, recv);
							if (add) {
								receivingPlayers.put(player, receivingStacks);
							}
						}
					}
				}
			}

			if (!receivingPlayers.isEmpty()) {
				List<Player> keys = new ArrayList<>(receivingPlayers.keySet());
				Collections.shuffle(keys);
				Player player = keys.getFirst();

				Map<ManaItem, Integer> items = receivingPlayers.get(player);
				var e = items.entrySet().iterator().next();
				ManaItem manaItem = e.getKey();
				int cost = e.getValue();
				int manaToPut = Math.min(receiver.getCurrentMana(), cost);
				manaItem.addMana(manaToPut);
				receiver.receiveMana(-manaToPut);
				if (manaToPut > 0) {
					particlesTowards(player);
				}
			}

			if (receiverWasFull && !receiver.isFull()) {
				notifyOthers(getNetwork());
			}
		} else if (upgrade.is(BotaniaItems.SPARK_AUGMENT_DOMINANT)) {
			if (!receiver.isFull()) {
				updateTransfers();
			}
		}
		// Recessive does not need to be handled because recessive sparks get notified in all relevant cases
		else {
			if (receiverWasFull && !receiver.isFull()) {
				notifyOthers(getNetwork());
			}
		}

		checkReceiverFull();

		if (!outgoingTransfers.isEmpty()) {
			int manaTotal = Math.min(TRANSFER_RATE * outgoingTransfers.size(), receiver.getCurrentMana());
			int count = outgoingTransfers.size();
			int manaSpent = 0;

			if (manaTotal > 0) {
				if (shouldFilterTransfers) {
					filterTransfers();
					shouldFilterTransfers = false;
				}

				for (ManaSpark spark : outgoingTransfers) {
					count--;
					ManaSparkAttachable attached = spark.getAttachedTile();
					var attachedReceiver = spark.getAttachedManaReceiver();
					if (attached == null || attachedReceiver == null || attachedReceiver.isFull() || spark.areIncomingTransfersDone()) {
						shouldFilterTransfers = true;
						continue;
					}

					int spend = Math.min(attached.getAvailableSpaceForMana(), (manaTotal - manaSpent) / (count + 1));
					attachedReceiver.receiveMana(spend);
					manaSpent += spend;
					spark.checkReceiverFull();

					if (spend > 0) {
						particlesTowards(spark.entity());
					}
				}
				receiver.receiveMana(-manaSpent);
			}
		}
		if (!inboundTransfers.isEmpty()) {
			int manaNeeded = Math.min(TRANSFER_RATE * inboundTransfers.size(), tile.getAvailableSpaceForMana());
			int count = inboundTransfers.size();
			int manaRecieved = 0;

			if (manaNeeded > 0) {
				if (shouldFilterTransfers) {
					filterTransfers();
					shouldFilterTransfers = false;
				}

				inboundTransfers.sort(Comparator.comparingInt(s -> s.getAttachedManaReceiver().getCurrentMana()));
				for (ManaSpark spark : inboundTransfers) {
					count--;
					ManaSparkAttachable attached = spark.getAttachedTile();
					var attachedReceiver = spark.getAttachedManaReceiver();
					if (attached == null || attachedReceiver == null) {
						shouldFilterTransfers = true;
						continue;
					}

					int gained = Math.min(attachedReceiver.getCurrentMana(), (manaNeeded - manaRecieved) / (count + 1));
					attachedReceiver.receiveMana(-gained);
					manaRecieved += gained;

					if (gained > 0) {
						particlesFrom(spark.entity());
					}
				}
				receiver.receiveMana(manaRecieved);
			}
		}

		firstTick = false;
	}

	@Override
	public void checkReceiverFull() {
		var receiver = getAttachedManaReceiver();
		if (receiver != null) {
			receiverWasFull = receiver.isFull();
		} else {
			receiverWasFull = true;
		}
	}

	@Override
	public void updateTransfers() {
		inboundTransfers.clear();
		outgoingTransfers.clear();
		if (isRemoved()) {
			return;
		}
		ItemStack upgrade = getUpgrade();
		if (upgrade.is(BotaniaItems.SPARK_AUGMENT_RECESSIVE)) {
			var otherSparks = ManaSparkHelper.getSparksAround(level(), getX(), getY() + (getBbHeight() / 2), getZ(), getNetwork());
			Collections.shuffle(otherSparks);
			for (var otherSpark : otherSparks) {
				ItemStack otherUpgrade = otherSpark.getUpgrade();
				if (otherSpark != this && otherUpgrade.is(BotaniaTags.Items.RECESSIVE_SPARK_PUSH_TARGET)) {
					outgoingTransfers.add(otherSpark);
				}
			}
		} else if (upgrade.is(BotaniaItems.SPARK_AUGMENT_DOMINANT)) {
			List<ManaSpark> validSparks = ManaSparkHelper.getSparksAround(level(), getX(), getY() + (getBbHeight() / 2), getZ(), getNetwork());
			Collections.shuffle(validSparks);
			for (var spark : validSparks) {
				ItemStack otherUpgrade = spark.getUpgrade();
				if (spark != this && otherUpgrade.is(BotaniaTags.Items.DOMINANT_SPARK_PULL_SOURCE)
						&& spark.getAttachedManaReceiver() instanceof ManaPool) {
					inboundTransfers.add(spark);
				}
			}
		}
		filterTransfers();
	}

	/**
	 * Each flow packet only spawns one wisp on the client, and it used to be sent for every
	 * transfer pair on every tick. A pair now sends one packet every {@link #FLOW_PARTICLE_INTERVAL} ticks, with
	 * pairs spread over different ticks, and callers skip transfers that moved no mana.
	 * Visual change only: fewer flow wisps. The packet format is unchanged, so unmodified clients still work.
	 */
	private static final int FLOW_PARTICLE_INTERVAL = 4;

	private boolean shouldSendFlowParticle(Entity other) {
		return Math.floorMod(level().getGameTime() + getId() + other.getId(), FLOW_PARTICLE_INTERVAL) == 0;
	}

	private void particlesTowards(Entity e) {
		if (shouldSendFlowParticle(e)) {
			XplatAbstractions.INSTANCE.sendToTracking(this,
					new SparkManaFlowEffectPacket(getId(), e.getId(), getNetwork()));
		}
	}

	private void particlesFrom(Entity e) {
		if (shouldSendFlowParticle(e)) {
			XplatAbstractions.INSTANCE.sendToTracking(this,
					new SparkManaFlowEffectPacket(e.getId(), getId(), getNetwork()));
		}
	}

	public static void particleBeam(Player player, @Nullable Entity e1, @Nullable Entity e2) {
		if (e1 != null && e2 != null && !e1.level().isClientSide()) {
			XplatAbstractions.INSTANCE.sendToPlayer(player, new SparkNetIndicatorEffectPacket(e1.getId(), e2.getId()));
		}
	}

	protected Item getSparkItem() {
		return BotaniaItems.MANA_SPARK;
	}

	private void dropAndKill() {
		ItemStack upgrade = getUpgrade();
		spawnAtLocation(new ItemStack(getSparkItem()), 0F);
		if (!upgrade.isEmpty()) {
			spawnAtLocation(upgrade, 0F);
		}
		discard();
	}

	@Override
	public void remove(RemovalReason removalReason) {
		super.remove(removalReason);
		notifyOthers(getNetwork());
	}

	@Override
	public InteractionResult interact(Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		if (isAlive() && !stack.isEmpty()) {
			ItemStack upgrade = getUpgrade();
			if (stack.getItem() instanceof WandOfTheForestItem) {
				if (!level().isClientSide()) {
					if (player.isShiftKeyDown() || !PlayerHelper.isTruePlayer(player)) {
						if (!upgrade.isEmpty()) {
							spawnAtLocation(upgrade, 0F);
							setUpgrade(ItemStack.EMPTY);

							// Recalculate transfers, recessive and dominant will register the proper transfers
							outgoingTransfers.clear();
							inboundTransfers.clear();
							notifyOthers(getNetwork());
						} else {
							dropAndKill();
						}
					} else {
						ManaSparkHelper.getSparksAround(level(), getX(), getY() + (getBbHeight() / 2), getZ(), getNetwork())
								.forEach(spark -> particleBeam(player, this, spark.entity()));
					}
				}

				return InteractionResult.sidedSuccess(level().isClientSide());
			} else if (stack.is(BotaniaTags.Items.MANA_SPARK_AUGMENTS) && upgrade.isEmpty()) {
				if (!level().isClientSide()) {
					setUpgrade(stack.split(1));
				}
				return InteractionResult.sidedSuccess(level().isClientSide());
			} else if (stack.is(BotaniaItems.PHANTOM_INK)) {
				if (!level().isClientSide()) {
					setInvisible(true);
				}
				return InteractionResult.sidedSuccess(level().isClientSide());
			} else if (stack.getItem() instanceof DyeItem dye) {
				DyeColor color = dye.getDyeColor();
				if (color != getNetwork()) {
					if (!level().isClientSide()) {
						setNetwork(color);
						stack.shrink(1);
					}
					return InteractionResult.sidedSuccess(level().isClientSide());
				}
			}
		}

		return InteractionResult.PASS;
	}

	@Override
	protected void readAdditionalSaveData(CompoundTag compoundTag) {
		super.readAdditionalSaveData(compoundTag);
		if (compoundTag.contains(TAG_UPGRADE, Tag.TAG_COMPOUND)) {
			setUpgrade(ItemStack.parseOptional(registryAccess(), compoundTag.getCompound(TAG_UPGRADE)));
		}
	}

	@Override
	protected void addAdditionalSaveData(CompoundTag compoundTag) {
		super.addAdditionalSaveData(compoundTag);
		ItemStack upgrade = getUpgrade();
		if (!upgrade.isEmpty()) {
			compoundTag.put(TAG_UPGRADE, upgrade.save(registryAccess()));
		}
	}

	@Nullable
	@Override
	public ManaSparkAttachable getAttachedTile() {
		return ManaSparkAttachable.LOOKUP.find(level(), getAttachPos());
	}

	@Nullable
	@Override
	public ManaReceiver getAttachedManaReceiver() {
		return ManaReceiver.LOOKUP.find(level(), getAttachPos(), Direction.UP);
	}

	private void filterTransfers() {
		ItemStack upgr = getUpgrade();
		Iterator<ManaSpark> iter = outgoingTransfers.iterator();
		while (iter.hasNext()) {
			ManaSpark spark = iter.next();
			ItemStack supgr = spark.getUpgrade();
			ManaReceiver arecv = spark.getAttachedManaReceiver();

			if (spark == this
					|| !((Entity) spark).isAlive()
					|| spark.areIncomingTransfersDone()
					|| getNetwork() != spark.getNetwork()
					|| arecv == null
					|| arecv.isFull()
					|| !(supgr.is(BotaniaItems.SPARK_AUGMENT_DOMINANT) && upgr.is(BotaniaTags.Items.DOMINANT_SPARK_PULL_SOURCE)
							|| upgr.is(BotaniaItems.SPARK_AUGMENT_RECESSIVE) && supgr.is(BotaniaTags.Items.RECESSIVE_SPARK_PUSH_TARGET)
							|| !(arecv instanceof ManaPool))) {
				iter.remove();
			}
		}

		Iterator<ManaSpark> iter2 = inboundTransfers.iterator();
		while (iter2.hasNext()) {
			ManaSpark spark = iter2.next();
			ItemStack supgr = spark.getUpgrade();
			ManaReceiver otherManaReceiver = spark.getAttachedManaReceiver();
			ManaReceiver myManaReceiver = getAttachedManaReceiver();

			if (spark == this
					|| !((Entity) spark).isAlive()
					|| getNetwork() != spark.getNetwork()
					|| otherManaReceiver == null
					|| otherManaReceiver.getCurrentMana() == 0
					|| myManaReceiver == null
					|| myManaReceiver.isFull()
					|| !(upgr.is(BotaniaItems.SPARK_AUGMENT_DOMINANT) && supgr.is(BotaniaTags.Items.DOMINANT_SPARK_PULL_SOURCE)
							|| !(otherManaReceiver instanceof ManaPool))) {
				iter2.remove();
			}
		}
	}

	@Override
	public Collection<ManaSpark> getOutgoingTransfers() {
		return outgoingTransfers;
	}

	private boolean hasTransfer(ManaSpark entity) {
		return outgoingTransfers.contains(entity);
	}

	@Override
	public void registerTransfer(ManaSpark entity) {
		if (isRemoved() || hasTransfer(entity)) {
			return;
		}
		outgoingTransfers.add(entity);
		filterTransfers();
	}

	private void notifyOthers(DyeColor network) {
		for (var spark : ManaSparkHelper.getSparksAround(level(), getX(), getY() + (getBbHeight() / 2), getZ(), network)) {
			spark.updateTransfers();
		}
	}

	@Override
	public ItemStack getUpgrade() {
		return entityData.get(UPGRADE);
	}

	@Override
	public void setUpgrade(ItemStack upgrade) {
		entityData.set(UPGRADE, upgrade);
		updateTransfers();
		notifyOthers(getNetwork());
	}

	@Override
	public void setNetwork(DyeColor color) {
		// The previous network needs to filter this spark out
		var previousNetwork = getNetwork();
		super.setNetwork(color);
		updateTransfers();
		notifyOthers(color);
		notifyOthers(previousNetwork);
	}

	@Override
	public boolean areIncomingTransfersDone() {
		if (getAttachedManaReceiver() instanceof ManaPool) {
			return false;
		}

		ManaSparkAttachable attachable = getAttachedTile();
		return attachable != null && attachable.areIncomingTransfersDone();
	}

	public record WandHud(ManaSparkEntity entity) implements WandHUD {
		@Override
		public void renderHUD(GuiGraphics gui, Window window, Font font, float partialTick) {
			ItemStack sparkStack = new ItemStack(entity.getSparkItem());
			ItemStack augmentStack = entity.getUpgrade();
			DyeColor networkColor = entity.getNetwork();
			Component networkColorName = Component.translatable("color.minecraft." + networkColor.getName())
					.withStyle(ChatFormatting.ITALIC);
			int textColor = ColorHelper.getColorLegibleOnGrayBackground(networkColor);

			int width = 4 + Collections.max(Arrays.asList(
					font.width(networkColorName),
					RenderHelper.itemWithNameWidth(sparkStack, font),
					RenderHelper.itemWithNameWidth(augmentStack, font)
			));
			int height = augmentStack.isEmpty() ? 30 : 50;
			int networkColorTextStart = font.width(networkColorName) / 2;

			int centerX = window.getGuiScaledWidth() / 2;
			int centerY = window.getGuiScaledHeight() / 2;

			RenderHelper.renderHUDBox(gui, centerX - width / 2, centerY + 8, centerX + width / 2, centerY + 8 + height);

			RenderHelper.renderItemWithNameCentered(gui, window, font, sparkStack, centerY + 10, textColor);
			RenderHelper.renderItemWithNameCentered(gui, window, font, augmentStack, centerY + 28, textColor);
			gui.drawString(font, networkColorName, centerX - networkColorTextStart, centerY + (augmentStack.isEmpty() ? 28 : 46), textColor);
		}
	}
}
