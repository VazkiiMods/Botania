/*
 * This class is distributed as part of the Botania Mod.
 * Get the Source Code in github:
 * https://github.com/Vazkii/Botania
 *
 * Botania is Open Source and distributed under the
 * Botania License: http://botaniamod.net/license.php
 */
package org.violetmoon.botania.common.block.entity.mana;

import java.util.ArrayList;
import java.util.List;

import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.systems.RenderSystem;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.Unit;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import org.violetmoon.botania.api.BotaniaAPIClient;
import org.violetmoon.botania.api.block.capabilities.Wandable;
import org.violetmoon.botania.api.block.state.BotaniaStateProperties;
import org.violetmoon.botania.api.client.capability.WandHUD;
import org.violetmoon.botania.api.entity.attachment.ItemSource;
import org.violetmoon.botania.api.entity.attachment.ItemSources;
import org.violetmoon.botania.api.internal.ManaChangeNotifier;
import org.violetmoon.botania.api.internal.WakeHandler;
import org.violetmoon.botania.api.item.ManaDissolvable;
import org.violetmoon.botania.api.item.capability.ManaItem;
import org.violetmoon.botania.api.mana.KeyLocked;
import org.violetmoon.botania.api.mana.ManaPool;
import org.violetmoon.botania.api.mana.capability.ManaSparkAttachable;
import org.violetmoon.botania.api.recipe.ManaInfusionRecipe;
import org.violetmoon.botania.client.core.helper.RenderHelper;
import org.violetmoon.botania.client.fx.SparkleParticleData;
import org.violetmoon.botania.client.fx.WispParticleData;
import org.violetmoon.botania.client.gui.HUDHandler;
import org.violetmoon.botania.common.block.BotaniaBlocks;
import org.violetmoon.botania.common.block.entity.BotaniaBlockEntities;
import org.violetmoon.botania.common.block.mana.ManaPoolBlock;
import org.violetmoon.botania.common.component.BotaniaDataComponents;
import org.violetmoon.botania.common.crafting.BotaniaRecipeTypes;
import org.violetmoon.botania.common.crafting.StateIngredients;
import org.violetmoon.botania.common.handler.BotaniaSounds;
import org.violetmoon.botania.common.helper.EntityHelper;
import org.violetmoon.botania.common.helper.NbtHelper;
import org.violetmoon.botania.common.item.BotaniaItems;
import org.violetmoon.botania.common.item.ManaTabletItem;
import org.violetmoon.botania.xplat.BotaniaConfig;

import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import org.apache.commons.lang3.mutable.MutableInt;
import org.jetbrains.annotations.Nullable;
import org.jetbrains.annotations.UnknownNullability;
import org.lwjgl.opengl.GL11;

public class ManaPoolBlockEntity extends BlockEntity implements ManaPool, KeyLocked, ManaSparkAttachable,
		ThrottledPacket<ManaPoolBlockEntity>, Wandable, ManaChangeNotifier {
	/** (CLAUDE) Set while there might be items to charge or drain, so the pool doesn't need to search for them. */
	private boolean mayContainItems = true;

	public static final int PARTICLE_COLOR = 0x00C6FF;
	public static final float PARTICLE_COLOR_BLUE = (PARTICLE_COLOR & 0xFF) / 255F;
	public static final float PARTICLE_COLOR_GREEN = (PARTICLE_COLOR >> 8 & 0xFF) / 255F;
	public static final float PARTICLE_COLOR_RED = (PARTICLE_COLOR >> 16 & 0xFF) / 255F;
	public static final int TRANSFER_BASE_RATE = 1000;

	private static final String TAG_MANA = "mana";
	private static final String TAG_MANA_CAP = "manaCap";
	private static final String TAG_CAN_ACCEPT = "canAccept";
	private static final String TAG_CAN_SPARE = "canSpare";
	private static final String TAG_INPUT_KEY = "inputKey";
	private static final String TAG_OUTPUT_KEY = "outputKey";
	private static final int CRAFT_EFFECT_EVENT = 0;
	private static final int CHARGE_EFFECT_EVENT = 1;
	private static final int DRAIN_EFFECT_EVENT = 2;
	private static final float CHARGING_GRAVITY = 0.003f;

	private int mana;
	private int lastSynchronizedMana;

	private int manaCap = -1;
	private boolean canAccept = true;
	private boolean canSpare = true;

	private String inputKey = "";
	private String outputKey = "";

	boolean isDoingTransfer = false;
	int ticksDoingTransfer = 0;

	private int soundTicks = 0;
	private int ticks = 0;
	private boolean markedForSync = false;
	private final Int2ObjectMap<MutableInt> chargingParticles = new Int2ObjectOpenHashMap<>();
	private final Int2ObjectMap<MutableInt> drainingParticles = new Int2ObjectOpenHashMap<>();

	public ManaPoolBlockEntity(BlockPos pos, BlockState state) {
		super(BotaniaBlockEntities.MANA_POOL, pos, state);
	}

	@Override
	public boolean isFull() {
		BlockState stateBelow = level.getBlockState(worldPosition.below());
		return !stateBelow.is(BotaniaBlocks.MANA_VOID) && getCurrentMana() >= getMaxMana();
	}

	@Override
	public void receiveMana(int mana) {
		int old = this.mana;
		this.mana = Math.max(0, Math.min(getCurrentMana() + mana, getMaxMana()));
		if (old != this.mana) {
			setChanged();
			markForPotentialSync();
			WakeHandler.manaChanged(level, worldPosition);
		}
	}

	@Override
	public void clearRemoved() {
		super.clearRemoved();
		WakeHandler.manaChanged(level, worldPosition);
	}

	/**
	 * (CLAUDE) Called whenever an item entity touches the pool. Resting items do so every few ticks.
	 */
	public void onItemInside() {
		mayContainItems = true;
	}

	public static int calculateComparatorLevel(int mana, int max) {
		int val = (int) ((double) mana / (double) max * 15.0);
		if (mana > 0) {
			val = Math.max(val, 1);
		}
		return val;
	}

	@Nullable
	public RecipeHolder<ManaInfusionRecipe> getMatchingRecipe(ItemStack stack, BlockState state) {
		List<RecipeHolder<ManaInfusionRecipe>> matchingNonCatRecipes = new ArrayList<>();
		List<RecipeHolder<ManaInfusionRecipe>> matchingCatRecipes = new ArrayList<>();

		for (var recipe : level.getRecipeManager().getAllRecipesFor(BotaniaRecipeTypes.MANA_INFUSION_TYPE)) {
			if (recipe.value().matches(stack)) {
				if (recipe.value().getRecipeCatalyst() == StateIngredients.NONE) {
					matchingNonCatRecipes.add(recipe);
				} else if (recipe.value().getRecipeCatalyst().test(state)) {
					matchingCatRecipes.add(recipe);
				}
			}
		}

		// Recipes with matching catalyst take priority above recipes with no catalyst specified
		return !matchingCatRecipes.isEmpty() ? matchingCatRecipes.getFirst() : !matchingNonCatRecipes.isEmpty() ? matchingNonCatRecipes.getFirst() : null;
	}

	public boolean collideEntityItem(ItemEntity item) {
		if (level.isClientSide() || !item.isAlive() || item.getItem().isEmpty()) {
			return false;
		}

		ItemStack stack = item.getItem();

		if (stack.getItem() instanceof ManaDissolvable dissolvable) {
			dissolvable.onDissolveTick(this, item);
		}

		if (ItemSource.HOLDER.getFor(item) == ItemSources.MANA_INFUSION) {
			return false;
		}

		RecipeHolder<ManaInfusionRecipe> recipe = getMatchingRecipe(stack, level.getBlockState(worldPosition.below()));

		if (recipe != null) {
			int mana = recipe.value().getManaToConsume();
			if (getCurrentMana() >= mana) {
				receiveMana(-mana);

				ItemStack output = recipe.value().getRecipeOutput(level.registryAccess(), stack);
				EntityHelper.shrinkItem(item);
				item.setOnGround(false); //Force entity collision update to run every tick if crafting is in progress

				ItemEntity outputItem = new ItemEntity(level, worldPosition.getX() + 0.5, worldPosition.getY() + 1.5, worldPosition.getZ() + 0.5, output);
				ItemSource.HOLDER.setFor(outputItem, ItemSources.MANA_INFUSION);
				if (item.getOwner() instanceof Player player) {
					player.triggerRecipeCrafted(recipe, List.of(output));
					output.onCraftedBy(level, player, output.getCount());
				} else {
					output.onCraftedBySystem(level);
				}
				level.addFreshEntity(outputItem);

				craftingEffect(true);
				return true;
			}
		}

		return false;
	}

	public void craftingEffect(boolean playSound) {
		if (playSound && soundTicks == 0) {
			level.playSound(null, worldPosition, BotaniaSounds.MANA_POOL_CRAFT, SoundSource.BLOCKS, 1F, 1F);
			soundTicks = 6;
		}

		level.gameEvent(null, GameEvent.BLOCK_ACTIVATE, getBlockPos());
		level.blockEvent(getBlockPos(), getBlockState().getBlock(), CRAFT_EFFECT_EVENT, 0);
	}

	@Override
	public boolean triggerEvent(int event, int param) {
		switch (event) {
			case CRAFT_EFFECT_EVENT: {
				if (level.isClientSide()) {
					for (int i = 0; i < 25; i++) {
						float red = (float) Math.random();
						float green = (float) Math.random();
						float blue = (float) Math.random();
						SparkleParticleData data = SparkleParticleData.sparkle((float) Math.random(), red, green, blue, 10);
						level.addParticle(data, worldPosition.getX() + 0.5 + Math.random() * 0.4 - 0.2, worldPosition.getY() + 0.75, worldPosition.getZ() + 0.5 + Math.random() * 0.4 - 0.2, 0, 0, 0);
					}
				}

				return true;
			}
			case CHARGE_EFFECT_EVENT: {
				if (level.isClientSide() && BotaniaConfig.common().chargingAnimationEnabled()) {
					chargingParticles.computeIfAbsent(param, i -> new MutableInt(15)).setValue(15);
				}
				return true;
			}
			case DRAIN_EFFECT_EVENT: {
				if (level.isClientSide() && BotaniaConfig.common().chargingAnimationEnabled()) {
					drainingParticles.computeIfAbsent(param, i -> new MutableInt(15)).setValue(15);
				}
				return true;
			}
			default:
				return super.triggerEvent(event, param);
		}
	}

	private void initManaCapAndNetwork() {
		if (getMaxMana() == -1) {
			manaCap = ((ManaPoolBlock) getBlockState().getBlock()).getManaCapacity();
		}
	}

	public static void clientTick(Level level, BlockPos worldPosition, BlockState state, ManaPoolBlockEntity self) {
		self.initManaCapAndNetwork();
		double particleChance = 1F - (double) self.getCurrentMana() / (double) self.getMaxMana() * 0.1;
		if (Math.random() > particleChance) {
			WispParticleData data = WispParticleData.wisp((float) Math.random() / 3F,
					PARTICLE_COLOR_RED, PARTICLE_COLOR_GREEN, PARTICLE_COLOR_BLUE, 2F);
			level.addParticle(data, worldPosition.getX() + 0.3 + Math.random() * 0.5,
					worldPosition.getY() + 0.6 + Math.random() * 0.25, worldPosition.getZ() + Math.random(),
					0, (float) Math.random() / 25F, 0);
		}

		if (self.getCurrentMana() == 0) {
			self.chargingParticles.clear();
		} else {
			displayChargingParticles(level, worldPosition, self, self.chargingParticles, true);
		}
		displayChargingParticles(level, worldPosition, self, self.drainingParticles, false);
	}

	private static void displayChargingParticles(Level level, BlockPos worldPosition, ManaPoolBlockEntity self,
			Int2ObjectMap<MutableInt> particles, boolean charging) {
		int bellowCount = charging ? getBellowCount(level, worldPosition, self) : 0;
		float relativeMana = (float) self.getCurrentMana() / self.getMaxMana();
		var particlesIterator = particles.int2ObjectEntrySet().iterator();
		while (particlesIterator.hasNext()) {
			var entry = particlesIterator.next();
			int ticksRemaining = entry.getValue().decrementAndGet();
			if (ticksRemaining % 2 == 0) {
				int encodedPos = entry.getIntKey();
				Vec3 itemPosRelBase = decodeRelativeItemPosition(encodedPos, relativeMana);
				if (charging) {
					for (int i = 0; i <= bellowCount; i++) {
						Vec3 itemPosRel = randomizeItemPos(itemPosRelBase);
						Vec3 poolPosRel = new Vec3(0.1 + 0.8 * Math.random(), 0.1 + 0.4 * relativeMana,
								0.1 + 0.8 * Math.random());
						addManaFlowParticle(level, worldPosition, poolPosRel, itemPosRel);
					}
				} else {
					Vec3 itemPosRel = randomizeItemPos(itemPosRelBase);
					Vec3 poolPosRel =
							new Vec3(0.05 + 0.9 * Math.random(), 0.35 * relativeMana, 0.05 + 0.9 * Math.random());
					addManaFlowParticle(level, worldPosition, itemPosRel, poolPosRel);
				}
			}
			if (ticksRemaining <= 0) {
				particlesIterator.remove();
			}
		}
	}

	private static Vec3 randomizeItemPos(Vec3 itemPosRelBase) {
		return itemPosRelBase.add(0.1 * Math.random() - 0.05, 0.1 * Math.random() + 0.25, 0.1 * Math.random() - 0.05);
	}

	private static int getBellowCount(Level level, BlockPos worldPosition, ManaPoolBlockEntity self) {
		int bellowCount = 0;
		for (Direction dir : Direction.Plane.HORIZONTAL) {
			BlockEntity tile = level.getBlockEntity(worldPosition.relative(dir));
			if (tile instanceof BellowsBlockEntity bellows && bellows.getLinkedTile() == self) {
				bellowCount++;
			}
		}
		return bellowCount;
	}

	private static void addManaFlowParticle(Level level, BlockPos worldPosition, Vec3 startPos, Vec3 endPos) {
		double maxHeight = Math.max(startPos.y, endPos.y) - endPos.y + 0.05 * Math.random();
		Vec3 horizontalDiff = new Vec3(endPos.x - startPos.x, 0, endPos.z - startPos.z);
		double horizontalDistance = horizontalDiff.horizontalDistance();
		Vec3 horizontalDir = horizontalDiff.scale(1 / horizontalDistance);
		double startHeight = startPos.y - endPos.y;
		double vY0Squared = 2 * CHARGING_GRAVITY * (maxHeight - startHeight);
		double vY0 = Math.sqrt(vY0Squared);
		double lifetime = (vY0 + Math.sqrt(vY0Squared + 2 * CHARGING_GRAVITY * startHeight)) / CHARGING_GRAVITY;
		double vX0 = horizontalDistance / lifetime;
		Vec3 v0 = horizontalDir.scale(vX0).with(Direction.Axis.Y, vY0);

		WispParticleData data = WispParticleData.wispNoClip(0.1f, PARTICLE_COLOR_RED, PARTICLE_COLOR_GREEN,
				PARTICLE_COLOR_BLUE, (float) (0.025 * lifetime), CHARGING_GRAVITY);
		level.addAlwaysVisibleParticle(data, worldPosition.getX() + startPos.x, worldPosition.getY() + startPos.y,
				worldPosition.getZ() + startPos.z, v0.x, v0.y, v0.z);
	}

	public static void serverTick(Level level, BlockPos worldPosition, BlockState state, ManaPoolBlockEntity self) {

		self.initManaCapAndNetwork();
		boolean wasDoingTransfer = self.isDoingTransfer;
		self.isDoingTransfer = false;

		if (self.soundTicks > 0) {
			self.soundTicks--;
		}

		self.maybeSyncNow();

		List<ItemEntity> items = self.mayContainItems
				? level.getEntitiesOfClass(ItemEntity.class, new AABB(worldPosition))
				: List.of();
		self.mayContainItems = !items.isEmpty();
		for (ItemEntity item : items) {
			if (!item.isAlive()) {
				continue;
			}

			ItemStack stack = item.getItem();
			var mana = ManaItem.LOOKUP.find(stack);
			if (!stack.isEmpty() && mana != null) {
				boolean isOutputting = self.isOutputtingPower();
				if (isOutputting && mana.canReceiveManaFromPool(self) || !isOutputting && mana.canDrainManaToPool(self)) {
					boolean didSomething = false;

					int bellowCount = isOutputting ? getBellowCount(level, worldPosition, self) : 0;
					int transfRate = TRANSFER_BASE_RATE * (bellowCount + 1);

					if (isOutputting) {
						if (self.canSpare) {
							if (self.getCurrentMana() > 0 && mana.getMana() < mana.getMaxMana()) {
								didSomething = true;
							}

							int manaVal = Math.min(transfRate, Math.min(self.getCurrentMana(), mana.getMaxMana() - mana.getMana()));
							mana.addMana(manaVal);
							self.receiveMana(-manaVal);
						}
					} else {
						if (self.canAccept) {
							if (mana.getMana() > 0 && !self.isFull()) {
								didSomething = true;
							}

							int manaVal = Math.min(transfRate, Math.min(self.getMaxMana() - self.getCurrentMana(), mana.getMana()));
							if (manaVal == 0 && self.level.getBlockState(worldPosition.below()).is(BotaniaBlocks.MANA_VOID)) {
								manaVal = Math.min(transfRate, mana.getMana());
							}
							mana.addMana(-manaVal);
							self.receiveMana(manaVal);
						}
					}

					if (didSomething) {
						if (BotaniaConfig.common().chargingAnimationEnabled() && self.ticks % 10 == 0) {
							level.blockEvent(worldPosition, state.getBlock(),
									isOutputting ? CHARGE_EFFECT_EVENT : DRAIN_EFFECT_EVENT,
									encodeRelativeItemPosition(worldPosition, item));
						}
						EntityHelper.syncItem(item);
						self.isDoingTransfer = isOutputting;
					}
				}
			}
		}

		if (self.isDoingTransfer) {
			self.ticksDoingTransfer++;
		} else {
			self.ticksDoingTransfer = 0;
			if (wasDoingTransfer) {
				level.sendBlockUpdated(worldPosition, state, state, Block.UPDATE_CLIENTS);
			}
		}

		self.ticks++;
	}

	/**
	 * Somehow squeeze a relative position within a block cube into 8 bits.
	 * This conversion reserves 2 bits (i.e. four different values) for the vertical position and two times 3 bits
	 * (i.e. eight different values per axis) for the horizontal position. The vertical position is assumed to be either
	 * on the bottom of the pool or at least about halfway up, so the four possible values are distributed accordingly.
	 */
	private static int encodeRelativeItemPosition(BlockPos worldPosition, ItemEntity item) {
		double relX = Math.clamp(item.position().x() - worldPosition.getX(), 0, 1);
		double relY = Math.clamp(0.125 + 0.875 * (item.position().y() - worldPosition.getY()), 0.125, 0.9);
		double relZ = Math.clamp(item.position().z() - worldPosition.getZ(), 0, 1);

		int compressedX = (int) Math.round(7.0 * relX);
		int compressedY = 4 - Mth.ceillog2(14 - (int) (14.0 * relY));
		int compressedZ = (int) Math.round(7.0 * relZ);

		return compressedX | compressedY << 3 | compressedZ << 5;
	}

	/**
	 * Decodes a position from the parameter that roughly matches the originally encoded one.
	 */
	private static Vec3 decodeRelativeItemPosition(int param, float relativeMana) {
		int compressedX = param & 0x7;
		int compressedY = param >> 3 & 0x3;
		int compressedZ = param >> 5 & 0x7;

		double relX = compressedX / 7.0;
		double relY = 1.0 - (14.0 / 16.0) / (1 << compressedY);
		double relZ = compressedZ / 7.0;

		return new Vec3(relX, Math.max(relY, 0.5 * relativeMana), relZ);
	}

	@Override
	protected void saveAdditional(CompoundTag cmp, HolderLookup.Provider registries) {
		cmp.putInt(TAG_MANA, getCurrentMana());

		cmp.putInt(TAG_MANA_CAP, manaCap);
		cmp.putBoolean(TAG_CAN_ACCEPT, canAccept);
		cmp.putBoolean(TAG_CAN_SPARE, canSpare);

		cmp.putString(TAG_INPUT_KEY, inputKey);
		cmp.putString(TAG_OUTPUT_KEY, outputKey);
	}

	@Override
	protected void loadAdditional(CompoundTag cmp, HolderLookup.Provider registries) {
		lastSynchronizedMana = mana = cmp.getInt(TAG_MANA);

		if (cmp.contains(TAG_MANA_CAP, Tag.TAG_ANY_NUMERIC)) {
			manaCap = cmp.getInt(TAG_MANA_CAP);
		} else {
			manaCap = -1;
		}
		canAccept = !cmp.contains(TAG_CAN_ACCEPT, Tag.TAG_ANY_NUMERIC) || cmp.getBoolean(TAG_CAN_ACCEPT);
		canSpare = !cmp.contains(TAG_CAN_SPARE, Tag.TAG_ANY_NUMERIC) || cmp.getBoolean(TAG_CAN_SPARE);
		inputKey = cmp.getString(TAG_INPUT_KEY);
		outputKey = cmp.getString(TAG_OUTPUT_KEY);
	}

	@Override
	public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
		var tag = super.getUpdateTag(registries);
		NbtHelper.putVarInt(tag, TAG_MANA, mana);
		if (manaCap != -1) {
			NbtHelper.putVarInt(tag, TAG_MANA_CAP, manaCap);
		}
		return tag;
	}

	@Override
	public Packet<ClientGamePacketListener> getUpdatePacket() {
		return ClientboundBlockEntityDataPacket.create(this);
	}

	@Override
	public boolean onUsedByWand(@Nullable Player player, ItemStack stack, Direction side) {
		if (player == null || player.isShiftKeyDown()) {
			level.setBlockAndUpdate(getBlockPos(), getBlockState().cycle(BotaniaStateProperties.OUTPUTTING));
		}
		return true;
	}

	public static class WandHud implements WandHUD {
		private final ManaPoolBlockEntity pool;

		public WandHud(ManaPoolBlockEntity pool) {
			this.pool = pool;
		}

		@Override
		public void renderHUD(GuiGraphics gui, Window window, Font font, float partialTick) {
			ItemStack poolStack = new ItemStack(pool.getBlockState().getBlock());
			String name = poolStack.getHoverName().getString();

			int centerX = window.getGuiScaledWidth() / 2;
			int centerY = window.getGuiScaledHeight() / 2;

			int width = Math.max(102, font.width(name)) + 4;

			RenderHelper.renderHUDBox(gui, centerX - width / 2, centerY + 8, centerX + width / 2, centerY + 48);

			BotaniaAPIClient.instance().drawSimpleManaHUD(gui, window, font, 0x0095FF, pool.getCurrentMana(), pool.getMaxMana(), name);

			RenderSystem.enableBlend();
			RenderSystem.blendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);

			int arrowU = pool.isOutputtingPower() ? 22 : 0;
			int arrowV = 38;
			RenderHelper.drawTexturedModalRect(gui, HUDHandler.manaBar, centerX - 11, centerY + 30, arrowU, arrowV, 22, 15);
			RenderSystem.setShaderColor(1F, 1F, 1F, 1F);

			ItemStack tablet = new ItemStack(BotaniaItems.MANA_TABLET);
			if (pool.isOutputtingPower()) {
				poolStack.set(BotaniaDataComponents.RENDER_FULL, Unit.INSTANCE);
			} else {
				ManaTabletItem.setMana(tablet, ManaTabletItem.DEFAULT_MAX_MANA);
			}

			gui.renderItem(tablet, centerX - 31, centerY + 30);
			gui.renderItem(poolStack, centerX + 15, centerY + 30);

			RenderSystem.disableBlend();
		}
	}

	@Override
	public boolean canReceiveManaFromBursts() {
		return true;
	}

	@Override
	public boolean isOutputtingPower() {
		return getBlockState().getValue(BotaniaStateProperties.OUTPUTTING);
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
		if (getBlockState().getBlock() instanceof ManaPoolBlock pool) {
			return pool.isCreative() ? getMaxMana() : mana;
		}
		return 0;
	}

	@Override
	public int getMaxMana() {
		return manaCap != -1 ? manaCap : ((ManaPoolBlock) getBlockState().getBlock()).getManaCapacity();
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
	public boolean canAttachSpark(ItemStack stack) {
		return true;
	}

	@Override
	public boolean areIncomingTransfersDone() {
		return false;
	}

	@Override
	public int getAvailableSpaceForMana() {
		int space = Math.max(0, getMaxMana() - getCurrentMana());
		if (space > 0) {
			return space;
		} else if (level.getBlockState(worldPosition.below()).is(BotaniaBlocks.MANA_VOID)) {
			return getMaxMana();
		} else {
			return 0;
		}
	}

	@Override
	public void markForImmediateSync() {
		ThrottledPacket.super.markForImmediateSync();
		lastSynchronizedMana = mana;
	}

	@Override
	public boolean mayBeRelevantForClients(Level level) {
		if ((lastSynchronizedMana == 0 ^ mana == 0
				|| getMaxMana() > 0 && (float) Math.abs(lastSynchronizedMana - mana) / getMaxMana() > 0.01f)) {
			// this is a visible change in mana level (change between empty and non-empty, or significant level change)
			Vec3 center = worldPosition.getCenter();
			for (Player player : level.players()) {
				if (player.isAlive() && player.position().closerThan(center, 64)) {
					return true;
				}
			}
		}
		return ThrottledPacket.super.mayBeRelevantForClients(level);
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
		return 13;
	}

	@Override
	public ManaPoolBlockEntity getSelf() {
		return this;
	}
}
