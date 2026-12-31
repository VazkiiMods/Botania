/*
 * This class is distributed as part of the Botania Mod.
 * Get the Source Code in github:
 * https://github.com/Vazkii/Botania
 *
 * Botania is Open Source and distributed under the
 * Botania License: http://botaniamod.net/license.php
 */
package org.violetmoon.botania.common.block.entity.flower.functional;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.mojang.blaze3d.platform.Window;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

import org.violetmoon.botania.api.block.capabilities.Wandable;
import org.violetmoon.botania.api.block.entity.FunctionalFlowerBlockEntity;
import org.violetmoon.botania.api.block.entity.RadiusDescriptor;
import org.violetmoon.botania.api.block.state.BotaniaStateProperties;
import org.violetmoon.botania.api.block.state.enums.HopperhockFilterType;
import org.violetmoon.botania.api.entity.attachment.ItemLifetime;
import org.violetmoon.botania.api.internal.WakeHandler;
import org.violetmoon.botania.common.block.entity.BotaniaBlockEntities;
import org.violetmoon.botania.common.helper.DataComponentHelper;
import org.violetmoon.botania.common.helper.EntityHelper;
import org.violetmoon.botania.common.helper.FilterHelper;
import org.violetmoon.botania.common.helper.MathHelper;
import org.violetmoon.botania.network.clientbound.FlowerTakeItemEffectPacket;
import org.violetmoon.botania.xplat.BlockInventoryAccess;
import org.violetmoon.botania.xplat.BotaniaConfig;
import org.violetmoon.botania.xplat.XplatAbstractions;

import it.unimi.dsi.fastutil.Hash;
import it.unimi.dsi.fastutil.objects.ObjectOpenCustomHashSet;
import org.jetbrains.annotations.Nullable;
import org.jetbrains.annotations.UnknownNullability;

public class HopperhockBlockEntity extends FunctionalFlowerBlockEntity implements Wandable {
	private static final int RANGE_MANA = 10;
	private static final int RANGE = 6;

	private static final int RANGE_MANA_MINI = 2;
	private static final int RANGE_MINI = 1;

	// similar to ItemStackLinkedSet, but we don't care about null, empty stacks, or maintaining insert order
	private static final Hash.Strategy<@Nullable ItemStack> TYPE_AND_TAG = new Hash.Strategy<>() {
		public int hashCode(@Nullable ItemStack stack) {
			return ItemStack.hashItemAndComponents(stack);
		}

		public boolean equals(@Nullable ItemStack first, @Nullable ItemStack second) {
			return first == second || first != null && second != null
					&& ItemStack.isSameItemSameComponents(first, second);
		}
	};
	public static final Direction[] DIRECTIONS = Direction.values();

	// will be non-null and fully populated on server side whenever it matters; always null on client side
	private @UnknownNullability EnumMap<Direction, BlockInventoryAccess> adjacentInventories;
	private @Nullable BlockPos cachedInventoryPosition;

	protected HopperhockBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	public HopperhockBlockEntity(BlockPos pos, BlockState state) {
		this(BotaniaBlockEntities.HOPPERHOCK, pos, state);
	}

	private void initAdjacentInventories(ServerLevel level) {
		EnumMap<Direction, BlockInventoryAccess> inventories = new EnumMap<>(Direction.class);
		XplatAbstractions xplatAbstractions = XplatAbstractions.instance();
		BlockPos effectivePos = getEffectivePos();
		for (Direction dir : DIRECTIONS) {
			BlockInventoryAccess inventoryAccess =
					xplatAbstractions.getInventoryAccess(level, effectivePos.relative(dir), dir.getOpposite(), true);
			inventories.put(dir, inventoryAccess);
		}
		this.adjacentInventories = inventories;
		this.cachedInventoryPosition = effectivePos;
	}

	@Override
	protected boolean isIdle(WakeHandler.Conditions conditions) {
		return isPowered()
				|| conditions.awaitEntity(getLevel(), MathHelper.inflateBoxAround(getBlockPos(), getRange()),
				entity -> entity instanceof ItemEntity);
	}

	@Override
	public void tickFlower() {
		super.tickFlower();

		if (!(getLevel() instanceof ServerLevel serverLevel) || isPowered()) {
			return;
		}

		int range = getRange();

		BlockPos inPos = getBlockPos();
		BlockPos outPos = getEffectivePos();

		if (!outPos.equals(cachedInventoryPosition)) {
			initAdjacentInventories(serverLevel);
		}

		List<ItemEntity> items = getLevel().getEntitiesOfClass(ItemEntity.class,
				MathHelper.inflateBoxAround(inPos, range),
				ItemLifetime.asPredicateFor(ItemLifetime::canMove, this));
		if (items.isEmpty()) {
			return;
		}

		Map<Direction, List<ItemStack>> directionFilters = new EnumMap<>(Direction.class);
		Set<Direction> unfilteredDirections = EnumSet.noneOf(Direction.class);
		findFilterDirections(outPos, unfilteredDirections, directionFilters);
		if (directionFilters.isEmpty() && unfilteredDirections.isEmpty()) {
			return;
		}

		if (moveItems(items, directionFilters, unfilteredDirections) && getMana() > 0) {
			addMana(-1);
		}
	}

	public HopperhockFilterType getFilterType() {
		return getBlockState().getOptionalValue(BotaniaStateProperties.HOPPERHOCK_FILTER)
				.orElse(HopperhockFilterType.ACCEPT_IN_FRAME);
	}

	private void findFilterDirections(BlockPos outPos, Set<Direction> unfilteredDirections,
			Map<Direction, List<ItemStack>> directionFilters) {
		for (Direction dir : DIRECTIONS) {
			BlockPos inventoryPos = outPos.relative(dir);

			if (adjacentInventories.get(dir).hasInventory()) {
				List<ItemStack> filter = getFilterType() != HopperhockFilterType.ACCEPT_ALL
						// don't bother looking for filters if the flower ignores them anyway
						? FilterHelper.getFiltersOnBlock(level, inventoryPos, true)
						: List.of();
				if (filter.isEmpty()) {
					unfilteredDirections.add(dir);
				} else {
					directionFilters.put(dir, filter);
				}
			}
		}
	}

	private boolean moveItems(List<ItemEntity> items, Map<Direction, List<ItemStack>> directionFilters,
			Set<Direction> unfilteredDirections) {
		Set<ItemStack> failedInserts = null;
		boolean pulledAny = false;
		for (Iterator<ItemEntity> iterator = items.iterator(); iterator.hasNext();) {
			ItemEntity item = iterator.next();
			ItemStack stack = item.getItem();
			if (stack.isEmpty() || failedInserts != null && failedInserts.contains(stack)) {
				continue;
			}
			ItemStack originalStack = stack;
			int originalCount = stack.getCount();

			for (Map.Entry<Direction, List<ItemStack>> entry : directionFilters.entrySet()) {
				stack = insertStack(entry.getKey(), stack, entry.getValue());
			}

			for (Direction dir : unfilteredDirections) {
				stack = insertStack(dir, stack, List.of());
			}

			if (stack.getCount() == originalCount) {
				if (iterator.hasNext()) {
					// remember item type and components so we can skip insert attempts for identical stacks entirely
					if (failedInserts == null) {
						failedInserts = new ObjectOpenCustomHashSet<>(TYPE_AND_TAG);
					}
					failedInserts.add(stack);
				}
				continue;
			}
			if (failedInserts != null) {
				// something inserting successfully might unlock other insert options
				failedInserts.clear();
			}

			if (stack.getCount() < originalCount && item.isAlive()) {
				if (BotaniaConfig.common().flowerItemPickupAnimations()) {
					XplatAbstractions.instance().sendToTracking(item,
							FlowerTakeItemEffectPacket.create(item.getId(),
									getEffectivePos(), originalCount - stack.getCount()));
				}
				if (stack == originalStack) {
					EntityHelper.syncItem(item);
				} else {
					item.setItem(stack);
				}
				pulledAny = true;
			}
		}
		return pulledAny;
	}

	private ItemStack insertStack(Direction dir, ItemStack stack, List<ItemStack> filter) {
		BlockInventoryAccess inventoryAccess = adjacentInventories.get(dir);
		return canAcceptItem(stack, filter, getFilterType()) ? inventoryAccess.insert(stack) : stack;
	}

	public static boolean canAcceptItem(ItemStack stack, List<ItemStack> filter, HopperhockFilterType filterType) {
		if (stack.isEmpty()) {
			return false;
		}

		if (filter.isEmpty() || filterType == HopperhockFilterType.ACCEPT_ALL) {
			return true;
		}

		for (ItemStack filterEntry : filter) {
			if (filterEntry.isEmpty()) {
				continue;
			}
			if (DataComponentHelper.matchTagAndManaFullness(stack, filterEntry)) {
				return filterType == HopperhockFilterType.ACCEPT_IN_FRAME;
			}
		}

		return filterType == HopperhockFilterType.ACCEPT_NOT_IN_FRAME;
	}

	@Override
	public boolean onUsedByWand(@Nullable Player player, ItemStack wand, Direction side) {
		if (player == null || player.isShiftKeyDown()) {
			level.setBlock(getBlockPos(), getBlockState().cycle(BotaniaStateProperties.HOPPERHOCK_FILTER), Block.UPDATE_CLIENTS);
			return true;
		}
		return false;
	}

	@Override
	public RadiusDescriptor getRadius() {
		return RadiusDescriptor.Rectangle.square(getEffectivePos(), getRange());
	}

	public int getRange() {
		return getMana() > 0 ? RANGE_MANA : RANGE;
	}

	public static class WandHud extends BindableFlowerWandHud<HopperhockBlockEntity> {
		public WandHud(HopperhockBlockEntity flower) {
			super(flower);
		}

		@Override
		public void renderHUD(GuiGraphics gui, Window window, Font font, float partialTick) {
			String filter = I18n.get("botaniamisc.filter." + flower.getFilterType().getSerializedName());
			int filterWidth = font.width(filter);
			int filterTextStart = (window.getGuiScaledWidth() - filterWidth) / 2;
			int halfMinWidth = (filterWidth + 4) / 2;
			int centerY = window.getGuiScaledHeight() / 2;

			super.renderHUD(gui, window, font, halfMinWidth, halfMinWidth, 40);
			gui.drawString(font, filter, filterTextStart, centerY + 30, flower.getColor());
		}
	}

	@Override
	public int getMaxMana() {
		return 20;
	}

	@Override
	public int getColor() {
		return 0x7F7F7F;
	}

	public static class Mini extends HopperhockBlockEntity {
		public Mini(BlockPos pos, BlockState state) {
			super(BotaniaBlockEntities.HOPPERHOCK_PETITE, pos, state);
		}

		@Override
		public int getRange() {
			return getMana() > 0 ? RANGE_MANA_MINI : RANGE_MINI;
		}
	}
}
