/*
 * This class is distributed as part of the Botania Mod.
 * Get the Source Code in github:
 * https://github.com/Vazkii/Botania
 *
 * Botania is Open Source and distributed under the
 * Botania License: http://botaniamod.net/license.php
 */
package org.violetmoon.botania.common.block.entity;

import java.util.ArrayList;
import java.util.List;

import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import org.violetmoon.botania.api.block.capabilities.Wandable;
import org.violetmoon.botania.api.entity.attachment.ItemSource;
import org.violetmoon.botania.api.entity.attachment.ItemSources;
import org.violetmoon.botania.api.mana.ManaReceiver;
import org.violetmoon.botania.api.recipe.RunicAltarRecipe;
import org.violetmoon.botania.client.core.helper.RenderHelper;
import org.violetmoon.botania.client.fx.SparkleParticleData;
import org.violetmoon.botania.client.fx.WispParticleData;
import org.violetmoon.botania.client.gui.HUDHandler;
import org.violetmoon.botania.common.block.BotaniaBlocks;
import org.violetmoon.botania.common.block.entity.mana.ThrottledPacket;
import org.violetmoon.botania.common.crafting.BotaniaRecipeTypes;
import org.violetmoon.botania.common.handler.BotaniaSounds;
import org.violetmoon.botania.common.helper.EntityHelper;
import org.violetmoon.botania.common.helper.InventoryHelper;
import org.violetmoon.botania.common.helper.NbtHelper;
import org.violetmoon.botania.common.helper.PlayerHelper;
import org.violetmoon.botania.common.item.BotaniaItems;
import org.violetmoon.botania.common.item.WandOfTheForestItem;
import org.violetmoon.botania.common.proxy.Proxy;

import org.jetbrains.annotations.Nullable;
import org.jetbrains.annotations.UnknownNullability;
import org.lwjgl.opengl.GL11;

public class RunicAltarBlockEntity extends SimpleInventoryBlockEntity implements ManaReceiver, Wandable,
		ThrottledPacket<RunicAltarBlockEntity> {
	private static final String TAG_MANA = "mana";
	private static final String TAG_MANA_TO_GET = "mana_to_get";
	private static final int SET_KEEP_TICKS_EVENT = 0;
	private static final int SET_COOLDOWN_EVENT = 1;
	private static final int CRAFT_EFFECT_EVENT = 2;

	@Nullable
	private RecipeHolder<RunicAltarRecipe> currentRecipe;

	public int manaToGet = 0;
	private int mana = 0;
	private int cooldown = 0;
	public int signal = 0;
	private boolean markedForSync = false;

	@Nullable
	private List<ItemStack> lastRecipe = null;
	private int recipeKeepTicks = 0;

	public RunicAltarBlockEntity(BlockPos pos, BlockState state) {
		super(BotaniaBlockEntities.RUNIC_ALTAR, pos, state, true);
	}

	public boolean addItem(@Nullable Player player, ItemStack stack, @Nullable InteractionHand hand) {
		if (cooldown > 0 || stack.getItem() instanceof WandOfTheForestItem || stack.is(BotaniaItems.LEXICA_BOTANIA)) {
			return false;
		}

		if (currentRecipe != null && currentRecipe.value().getReagent().test(stack)) {
			if (!level.isClientSide()) {
				ItemStack toSpawn = player != null && player.hasInfiniteMaterials() ? stack.copy().split(1) : stack.split(1);
				ItemEntity item = new ItemEntity(level, getBlockPos().getX() + 0.5, getBlockPos().getY() + 1, getBlockPos().getZ() + 0.5, toSpawn);
				item.setPickUpDelay(40);
				item.setDeltaMovement(Vec3.ZERO);
				level.addFreshEntity(item);
			}

			return true;
		}

		if (manaToGet != 0) {
			return false;
		}

		boolean did = false;

		for (int i = 0; i < inventorySize(); i++) {
			if (getItemHandler().getItem(i).isEmpty()) {
				did = true;
				ItemStack stackToAdd = stack.copyWithCount(1);
				getItemHandler().setItem(i, stackToAdd);

				if (player == null || !player.hasInfiniteMaterials()) {
					stack.shrink(1);
				}

				break;
			}
		}

		if (did) {
			level.gameEvent(null, GameEvent.BLOCK_CHANGE, getBlockPos());
			markForImmediateSync();
		}

		return true;
	}

	@Override
	public boolean triggerEvent(int id, int param) {
		switch (id) {
			case SET_KEEP_TICKS_EVENT:
				recipeKeepTicks = param;
				return true;
			case SET_COOLDOWN_EVENT:
				cooldown = param;
				return true;
			case CRAFT_EFFECT_EVENT: {
				if (level.isClientSide()) {
					for (int i = 0; i < 25; i++) {
						float red = (float) Math.random();
						float green = (float) Math.random();
						float blue = (float) Math.random();
						SparkleParticleData data = SparkleParticleData.sparkle((float) Math.random(), red, green, blue, 10);
						level.addParticle(data, worldPosition.getX() + 0.5 + Math.random() * 0.4 - 0.2, worldPosition.getY() + 1, worldPosition.getZ() + 0.5 + Math.random() * 0.4 - 0.2, 0, 0, 0);
					}
					level.playLocalSound(worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(), BotaniaSounds.RUNIC_ALTAR_CRAFT, SoundSource.BLOCKS, 1F, 1F, false);
				}
				return true;
			}
			default:
				return super.triggerEvent(id, param);
		}
	}

	private void tickCooldown() {
		if (cooldown > 0) {
			cooldown--;
		}

		if (recipeKeepTicks > 0) {
			--recipeKeepTicks;
		} else {
			lastRecipe = null;
		}
	}

	public static void serverTick(Level level, BlockPos worldPosition, BlockState state, RunicAltarBlockEntity self) {
		if (self.manaToGet == 0) {
			List<ItemEntity> items = level.getEntitiesOfClass(ItemEntity.class, new AABB(worldPosition));
			for (ItemEntity item : items) {
				if (item.isAlive() && !item.getItem().isEmpty() && !item.getItem().is(BotaniaBlocks.LIVINGROCK.asItem())
						&& ItemSource.HOLDER.getFor(item) != ItemSources.RUNIC_ALTAR) {
					ItemStack stack = item.getItem();
					if (self.addItem(null, stack, null)) {
						EntityHelper.syncItem(item);
					}
				}
			}
		}

		int newSignal = 0;
		if (self.manaToGet > 0) {
			newSignal++;
			if (self.mana >= self.manaToGet) {
				newSignal++;
			}
		}

		if (newSignal != self.signal) {
			self.signal = newSignal;
			level.updateNeighbourForOutputSignal(worldPosition, state.getBlock());
		}

		self.updateRecipe();
		self.tickCooldown();
		self.maybeSyncNow();
	}

	public static void clientTick(Level level, BlockPos worldPosition, BlockState state, RunicAltarBlockEntity self) {
		self.updateRecipe();
		if (self.manaToGet > 0 && self.mana >= self.manaToGet && level.getRandom().nextInt(20) == 0) {
			Vec3 vec = Vec3.atCenterOf(self.getBlockPos());
			Vec3 endVec = vec.add(0, 2.5, 0);
			Proxy.INSTANCE.lightningFX(level, vec, endVec, 2F, 0x00948B, 0x00E4D7);
		}

		if (self.cooldown > 0) {
			WispParticleData data = WispParticleData.wisp(0.2F, 0.2F, 0.2F, 0.2F, 1);
			level.addParticle(data, worldPosition.getX() + Math.random(), worldPosition.getY() + 0.8, worldPosition.getZ() + Math.random(), 0, - -0.025F, 0);
		}
		self.tickCooldown();
	}

	private void updateRecipe() {
		int oldManaToGet = this.manaToGet;

		if (currentRecipe != null && currentRecipe.value().matches(getRecipeInput(), level)) {
			this.manaToGet = currentRecipe.value().getMana();
		} else {
			level.getRecipeManager().getRecipeFor(BotaniaRecipeTypes.RUNIC_ALTAR_TYPE, getRecipeInput(), level).ifPresentOrElse(
					holder -> {
						currentRecipe = holder;
						manaToGet = currentRecipe.value().getMana();
					},
					() -> {
						currentRecipe = null;
						manaToGet = 0;
					}
			);
		}

		if (oldManaToGet != this.manaToGet && level instanceof ServerLevel) {
			level.playSound(null, worldPosition, BotaniaSounds.RUNIC_ALTAR_START, SoundSource.BLOCKS, 1F, 1F);
			markForImmediateSync();
		}
	}

	private void saveLastRecipe() {
		var recipe = new ArrayList<ItemStack>();
		for (int i = 0; i < inventorySize(); i++) {
			ItemStack stack = getItemHandler().getItem(i);
			if (stack.isEmpty()) {
				break;
			}
			recipe.add(stack.copy());
		}
		lastRecipe = recipe;
		recipeKeepTicks = 400;
		level.blockEvent(getBlockPos(), getBlockState().getBlock(), SET_KEEP_TICKS_EVENT, 400);
	}

	public ItemInteractionResult trySetLastRecipe(Player player) {
		// lastRecipe is not synced. If we're calling this method we already checked that
		// the altar has no items, so just optimistically assume success on the client.
		if (player.level().isClientSide()) {
			return ItemInteractionResult.sidedSuccess(true);
		}
		boolean success = InventoryHelper.tryToSetLastRecipe(player, getItemHandler(), lastRecipe, null);
		if (success) {
			level.gameEvent(null, GameEvent.BLOCK_CHANGE, getBlockPos());
			markForImmediateSync();
		}
		return success
				? ItemInteractionResult.sidedSuccess(false)
				: ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
	}

	@Override
	public boolean onUsedByWand(@Nullable Player player, ItemStack wand, Direction side) {
		if (level.isClientSide()) {
			return true;
		}

		RecipeHolder<RunicAltarRecipe> recipe = currentRecipe;

		if (recipe != null && manaToGet > 0 && mana >= manaToGet) {
			List<ItemEntity> items = level.getEntitiesOfClass(ItemEntity.class, new AABB(worldPosition));
			ItemEntity reagent = null;
			for (ItemEntity item : items) {
				if (item.isAlive() && !item.getItem().isEmpty() && recipe.value().getReagent().test(item.getItem())) {
					reagent = item;
					break;
				}
			}

			if (reagent != null) {
				int mana = recipe.value().getMana();
				receiveMana(-mana);
				ItemStack output = recipe.value().assemble(getRecipeInput(), getLevel().registryAccess());
				ItemEntity outputItem = new ItemEntity(level, worldPosition.getX() + 0.5, worldPosition.getY() + 1.5, worldPosition.getZ() + 0.5, output);
				ItemSource.HOLDER.setFor(outputItem, ItemSources.RUNIC_ALTAR);
				if (player != null) {
					player.triggerRecipeCrafted(recipe, List.of(output));
					output.onCraftedBy(level, player, output.getCount());
				} else {
					output.onCraftedBySystem(level);
				}
				level.addFreshEntity(outputItem);
				currentRecipe = null;
				level.gameEvent(null, GameEvent.BLOCK_ACTIVATE, getBlockPos());
				level.blockEvent(getBlockPos(), BotaniaBlocks.RUNIC_ALTAR, SET_COOLDOWN_EVENT, 60);
				level.blockEvent(getBlockPos(), BotaniaBlocks.RUNIC_ALTAR, CRAFT_EFFECT_EVENT, 0);

				saveLastRecipe();
				for (ItemStack remainingStack : recipe.value().getRemainingItems(getRecipeInput())) {
					if (remainingStack.isEmpty()) {
						continue;
					}
					ItemEntity remainder = new ItemEntity(level, getBlockPos().getX() + 0.5, getBlockPos().getY() + 1.5, getBlockPos().getZ() + 0.5, remainingStack.copy());
					ItemSource.HOLDER.setFor(remainder, ItemSources.RUNIC_ALTAR);
					level.addFreshEntity(remainder);
				}
				getItemHandler().clearContent();
				EntityHelper.shrinkItem(reagent);
			}
		}

		return true;
	}

	public boolean isEmpty() {
		for (int i = 0; i < inventorySize(); i++) {
			if (!getItemHandler().getItem(i).isEmpty()) {
				return false;
			}
		}

		return true;
	}

	@Override
	protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
		super.saveAdditional(tag, registries);

		tag.putInt(TAG_MANA, mana);
		tag.putInt(TAG_MANA_TO_GET, manaToGet);
	}

	@Override
	protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
		super.loadAdditional(tag, registries);

		mana = tag.getInt(TAG_MANA);
		manaToGet = tag.getInt(TAG_MANA_TO_GET);
	}

	@Override
	public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
		var tag = super.getUpdateTag(registries);
		NbtHelper.putVarInt(tag, TAG_MANA, mana);
		NbtHelper.putVarInt(tag, TAG_MANA_TO_GET, manaToGet);
		return tag;
	}

	@Override
	protected SimpleContainer createItemHandler() {
		return new SimpleContainer(16) {
			@Override
			public int getMaxStackSize() {
				return 1;
			}
		};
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
	public boolean isFull() {
		return mana >= manaToGet;
	}

	@Override
	public void receiveMana(int mana) {
		this.mana = Math.min(this.mana + mana, manaToGet);
		markForPotentialSync();
	}

	@Override
	public boolean canReceiveManaFromBursts() {
		return !isFull();
	}

	public boolean canAddLastRecipe() {
		return this.isEmpty();
	}

	@Override
	public boolean isRelevantWithoutWand() {
		return true;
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
	public RunicAltarBlockEntity getSelf() {
		return this;
	}

	public static class Hud {
		public static void render(RunicAltarBlockEntity altar, GuiGraphics gui, Window window, Font font, LocalPlayer player, float partialTick) {
			PoseStack ms = gui.pose();
			int xc = window.getGuiScaledWidth() / 2;
			int yc = window.getGuiScaledHeight() / 2;

			float angle = -90;
			int radius = 24;
			int amt = 0;
			for (int i = 0; i < altar.inventorySize(); i++) {
				if (altar.getItemHandler().getItem(i).isEmpty()) {
					break;
				}
				amt++;
			}

			if (amt > 0 && altar.manaToGet > 0) {
				float anglePer = 360F / amt;
				if (altar.currentRecipe != null) {
					RenderSystem.enableBlend();
					RenderSystem.blendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);

					float progress = (float) altar.mana / (float) altar.manaToGet;

					RenderSystem.setShaderColor(1F, 1F, 1F, 1F);
					RenderHelper.drawTexturedModalRect(gui, HUDHandler.manaBar, xc + radius + 9, yc - 8, progress == 1F ? 0 : 22, 8, 22, 15);

					if (progress == 1F) {
						ItemStack[] reagents = altar.currentRecipe.value().getReagent().getItems();
						ItemStack reagent;
						if (reagents.length == 0) {
							reagent = new ItemStack(Items.BARRIER);
						} else {
							int idx = (int) ((altar.level.getGameTime() / 20) % reagents.length);
							reagent = reagents[idx];
						}
						gui.renderFakeItem(reagent, xc + radius + 16, yc + 8);
						ms.pushPose();
						ms.translate(0, 0, 100);
						// If the player is holding a WandOfTheForestItem or has one in their inventory, render that instead of a generic twigWand
						ItemStack playerWand = PlayerHelper.getFirstHeldItemClass(player, WandOfTheForestItem.class);
						if (playerWand.isEmpty()) {
							playerWand = PlayerHelper.getItemClassFromInventory(player, WandOfTheForestItem.class);
						}
						ItemStack wandToRender = playerWand.isEmpty() ? new ItemStack(BotaniaItems.WAND_OF_THE_FOREST) : playerWand;
						gui.renderFakeItem(wandToRender, xc + radius + 24, yc + 8);
						ms.popPose();
					}

					RenderHelper.renderProgressPie(gui, partialTick, xc + radius + 32, yc - 8, progress,
							altar.currentRecipe.value().assemble(altar.getRecipeInput(), altar.getLevel().registryAccess())
					);

					if (progress == 1F) {
						gui.drawString(font, "+", xc + radius + 14, yc + 12, 0xFFFFFF, false);
					}
				}

				for (int i = 0; i < amt; i++) {
					double xPos = xc + Math.cos(angle * Math.PI / 180D) * radius - 8;
					double yPos = yc + Math.sin(angle * Math.PI / 180D) * radius - 8;
					ms.pushPose();
					ms.translate(xPos, yPos, 0);
					gui.renderFakeItem(altar.getItemHandler().getItem(i), 0, 0);
					ms.popPose();

					angle += anglePer;
				}
			}
			if (altar.recipeKeepTicks > 0 && altar.canAddLastRecipe()) {
				String s = I18n.get("botaniamisc.altarRefill0");
				gui.drawString(font, s, xc - font.width(s) / 2, yc + 10, 0xFFFFFF);
				s = I18n.get("botaniamisc.altarRefill1");
				gui.drawString(font, s, xc - font.width(s) / 2, yc + 20, 0xFFFFFF);
			}
		}
	}

	public int getTargetMana() {
		return manaToGet;
	}

}
