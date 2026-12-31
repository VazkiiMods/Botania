/*
 * This class is distributed as part of the Botania Mod.
 * Get the Source Code in github:
 * https://github.com/Vazkii/Botania
 *
 * Botania is Open Source and distributed under the
 * Botania License: http://botaniamod.net/license.php
 */
package org.violetmoon.botania.common.block.entity;

import java.util.ArrayDeque;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.Queue;
import java.util.Set;
import java.util.WeakHashMap;

import com.mojang.blaze3d.platform.Window;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import org.violetmoon.botania.api.block.capabilities.Wandable;
import org.violetmoon.botania.api.block.state.BotaniaStateProperties;
import org.violetmoon.botania.api.block.state.enums.CraftyCratePattern;
import org.violetmoon.botania.api.client.capability.WandHUD;
import org.violetmoon.botania.client.core.helper.RenderHelper;
import org.violetmoon.botania.common.block.BotaniaBlocks;
import org.violetmoon.botania.common.crafting.BotaniaRecipeTypes;
import org.violetmoon.botania.common.item.BotaniaItems;
import org.violetmoon.botania.xplat.XplatAbstractions;

import org.jetbrains.annotations.Nullable;

import static org.violetmoon.botania.api.BotaniaAPI.botaniaRL;

public class CraftyCrateBlockEntity extends OpenCrateBlockEntity implements Wandable {
	private static final String TAG_CRAFTING_RESULT = "craft_result";

	private static int recipeEpoch = 0;
	/** (CLAUDE) Full crates without a matching recipe, which need to try again when recipes are reloaded. */
	private static final Set<CraftyCrateBlockEntity> WAITING_FOR_RELOAD =
			Collections.newSetFromMap(new WeakHashMap<>());


	private int signal = 0;
	// not meant to be persisted, as it's always immediately ejected
	private ItemStack craftResult = ItemStack.EMPTY;

	private final Queue<ResourceLocation> lastRecipes = new ArrayDeque<>();
	private boolean dirty;
	private boolean matchFailed;
	private int lastRecipeEpoch = recipeEpoch;

	public static void registerListener() {
		XplatAbstractions.INSTANCE.registerReloadListener(PackType.SERVER_DATA, botaniaRL("craft_crate_epoch_counter"),
				(ResourceManagerReloadListener) mgr -> {
					recipeEpoch++;
					List<CraftyCrateBlockEntity> waiting = List.copyOf(WAITING_FOR_RELOAD);
					WAITING_FOR_RELOAD.clear();
					for (CraftyCrateBlockEntity crate : waiting) {
						if (!crate.isRemoved()) {
							crate.scheduleProcessing();
						}
					}
				});
	}

	public CraftyCrateBlockEntity(BlockPos pos, BlockState state) {
		super(BotaniaBlockEntities.CRAFTY_CRATE, pos, state, true);
	}

	@Override
	protected SimpleContainer createItemHandler() {
		return new SimpleContainer(9) {
			@Override
			public int getMaxStackSize() {
				return 1;
			}

			@Override
			public boolean canPlaceItem(int slot, ItemStack stack) {
				return !isLocked(slot);
			}
		};
	}

	public CraftyCratePattern getPattern() {
		BlockState state = getBlockState();
		if (!state.is(BotaniaBlocks.CRAFTY_CRATE)) {
			return CraftyCratePattern.NONE;
		}
		return state.getValue(BotaniaStateProperties.CRATE_PATTERN);
	}

	private boolean isLocked(int slot) {
		return !getPattern().openSlots.get(slot);
	}

	@Override
	public void process(Level level, BlockState state) {
		if (recipeEpoch != lastRecipeEpoch) {
			lastRecipeEpoch = recipeEpoch;
			matchFailed = false;
		}

		if (!matchFailed && isFull()) {
			if (!canEject()) {
				// (CLAUDE) could also be blocked by an entity, so keep trying
				scheduleProcessing();
			} else if (craft(true, null)) {
				ejectAll();
			} else {
				WAITING_FOR_RELOAD.add(this);
			}
		}

		int newSignal = calculateSignal();
		if (newSignal != signal) {
			signal = newSignal;
			level.updateNeighbourForOutputSignal(worldPosition, state.getBlock());
		}

		if (dirty) {
			dirty = false;
			level.sendBlockUpdated(worldPosition, state, state, Block.UPDATE_CLIENTS);
		}
	}

	private int calculateSignal() {
		int newSignal = 0;
		for (; newSignal < 9; newSignal++) // dis for loop be derpy
		{
			if (!isLocked(newSignal) && getItemHandler().getItem(newSignal).isEmpty()) {
				break;
			}
		}
		return newSignal;
	}


	private boolean craft(boolean fullCheck, @Nullable Player player) {
		level.getProfiler().push("craft");
		if (fullCheck && !isFull()) {
			return false;
		}

		CraftingContainer craft = new TransientCraftingContainer(new AbstractContainerMenu(MenuType.CRAFTING, -1) {
			@Override
			public ItemStack quickMoveStack(Player player, int i) {
				return ItemStack.EMPTY;
			}

			@Override
			public boolean stillValid(Player player) {
				return false;
			}
		}, 3, 3);
		for (int i = 0; i < craft.getContainerSize(); i++) {
			ItemStack stack = getItemHandler().getItem(i);

			if (stack.isEmpty() || isLocked(i) || stack.is(BotaniaItems.CRAFTING_PLACEHOLDER)) {
				continue;
			}

			craft.setItem(i, stack);
		}

		Optional<RecipeHolder<CraftingRecipe>> matchingRecipe = getMatchingRecipe(craft);
		matchingRecipe.ifPresent(recipe -> {
			CraftingInput.Positioned positioned = CraftingInput.ofPositioned(craft.getWidth(), craft.getHeight(), craft.getItems());
			CraftingInput input = positioned.input();
			ItemStack result = recipe.value().assemble(input, this.getLevel().registryAccess());

			// Given some mods can return air by a bad implementation of their recipe handler,
			// check for air before continuing on.
			if (result.isEmpty()) {
				// We have air, do not continue.
				matchFailed = true;
				return;
			}

			if (player != null) {
				player.triggerRecipeCrafted(recipe, List.of(result));
				result.onCraftedBy(level, player, result.getCount());
			} else {
				result.onCraftedBySystem(level);
			}
			Container handler = getItemHandler();
			List<ItemStack> remainders = recipe.value().getRemainingItems(input);

			// Remainders are aligned to the trimmed crafting input, so map them back into the 3x3 crate slots.
			for (int row = 0; row < input.height(); row++) {
				for (int col = 0; col < input.width(); col++) {
					int remainderIndex = col + row * input.width();
					int slot = positioned.left() + col + (positioned.top() + row) * craft.getWidth();
					ItemStack s = remainders.get(remainderIndex);
					ItemStack inSlot = handler.getItem(slot);
					if ((inSlot.isEmpty() && s.isEmpty())
							|| (!inSlot.isEmpty() && inSlot.is(BotaniaItems.CRAFTING_PLACEHOLDER))) {
						continue;
					}
					handler.setItem(slot, s);
				}
			}

			craftResult = result;
		});
		if (matchingRecipe.isEmpty()) {
			matchFailed = true;
		}

		level.getProfiler().pop();
		// Return only if present and not air.
		return matchingRecipe.isPresent() && !craftResult.isEmpty();
	}

	private Optional<RecipeHolder<CraftingRecipe>> getMatchingRecipe(CraftingContainer craft) {
		CraftingInput input = CraftingInput.of(craft.getWidth(), craft.getHeight(), craft.getItems());
		for (ResourceLocation currentRecipe : lastRecipes) {
			var holder = BotaniaRecipeTypes.getRecipe(level, currentRecipe, RecipeType.CRAFTING);
			if (holder.isPresent() && holder.get().value().matches(input, level)) {
				return holder;
			}
		}
		Optional<RecipeHolder<CraftingRecipe>> recipe = level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level);
		if (recipe.isPresent()) {
			if (lastRecipes.size() >= 8) {
				lastRecipes.remove();
			}
			lastRecipes.add(recipe.get().id());
			return recipe;
		}
		return Optional.empty();
	}

	boolean isFull() {
		for (int i = 0; i < getItemHandler().getContainerSize(); i++) {
			if (!isLocked(i) && getItemHandler().getItem(i).isEmpty()) {
				return false;
			}
		}

		return true;
	}

	private void ejectAll() {
		for (int i = 0; i < inventorySize(); ++i) {
			ItemStack stack = getItemHandler().getItem(i);
			if (!stack.isEmpty()) {
				eject(stack, false);
				getItemHandler().setItem(i, ItemStack.EMPTY);
			}
		}
		if (!craftResult.isEmpty()) {
			eject(craftResult, false);
			craftResult = ItemStack.EMPTY;
		}
	}

	public void ejectLocked() {
		for (int i = 0; i < inventorySize(); ++i) {
			if (!isLocked(i)) {
				continue;
			}
			ItemStack stack = getItemHandler().getItem(i);
			if (!stack.isEmpty()) {
				eject(stack, false);
				getItemHandler().setItem(i, ItemStack.EMPTY);
			}
		}
	}

	@Override
	public boolean onUsedByWand(@Nullable Player player, ItemStack stack, Direction side) {
		if (!getLevel().isClientSide() && canEject()) {
			craft(false, player);
			ejectAll();
		}
		return true;
	}

	@Override
	public void setChanged() {
		super.setChanged();
		if (level != null && !level.isClientSide()) {
			this.dirty = true;
			this.matchFailed = false;
		}
	}

	public int getSignal() {
		return calculateSignal();
	}

	public static class WandHud implements WandHUD {
		private final CraftyCrateBlockEntity crate;

		public WandHud(CraftyCrateBlockEntity crate) {
			this.crate = crate;
		}

		@Override
		public void renderHUD(GuiGraphics gui, Window window, Font font, float partialTick) {
			int width = 52;
			int height = 52;
			int xc = window.getGuiScaledWidth() / 2 + 12;
			int yc = window.getGuiScaledHeight() / 2 - height / 2;

			RenderHelper.renderHUDBox(gui, xc - 4, yc - 4, xc + width + 4, yc + height + 4);

			for (int i = 0; i < 3; i++) {
				for (int j = 0; j < 3; j++) {
					int index = i * 3 + j;
					int xp = xc + j * 18;
					int yp = yc + i * 18;

					boolean enabled = true;
					if (crate.getPattern() != CraftyCratePattern.NONE) {
						enabled = crate.getPattern().openSlots.get(index);
					}

					gui.fill(xp, yp, xp + 16, yp + 16, enabled ? 0x22FFFFFF : 0x22FF0000);

					ItemStack item = crate.getItemHandler().getItem(index);
					gui.renderItem(item, xp, yp);
				}
			}
		}
	}
}
