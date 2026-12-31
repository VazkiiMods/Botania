/*
 * This class is distributed as part of the Botania Mod.
 * Get the Source Code in github:
 * https://github.com/Vazkii/Botania
 *
 * Botania is Open Source and distributed under the
 * Botania License: http://botaniamod.net/license.php
 */
package org.violetmoon.botania.common.block.entity.flower.functional;

import java.util.ArrayList;
import java.util.List;

import com.mojang.blaze3d.platform.Window;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import org.violetmoon.botania.api.block.capabilities.Wandable;
import org.violetmoon.botania.api.block.entity.FunctionalFlowerBlockEntity;
import org.violetmoon.botania.api.block.entity.RadiusDescriptor;
import org.violetmoon.botania.api.block.state.BotaniaStateProperties;
import org.violetmoon.botania.api.block.state.enums.HopperhockFilterType;
import org.violetmoon.botania.api.block.state.enums.RannuncarpusMode;
import org.violetmoon.botania.api.entity.attachment.ItemLifetime;
import org.violetmoon.botania.api.internal.WakeHandler;
import org.violetmoon.botania.api.item.capability.FlowerPlaceable;
import org.violetmoon.botania.client.core.helper.RenderHelper;
import org.violetmoon.botania.common.block.entity.BotaniaBlockEntities;
import org.violetmoon.botania.common.helper.EntityHelper;
import org.violetmoon.botania.common.helper.FilterHelper;
import org.violetmoon.botania.common.helper.MathHelper;
import org.violetmoon.botania.network.clientbound.FlowerTakeItemEffectPacket;
import org.violetmoon.botania.xplat.BotaniaConfig;
import org.violetmoon.botania.xplat.XplatAbstractions;

import com.google.common.collect.ImmutableList;
import org.jetbrains.annotations.Nullable;

public class RannuncarpusBlockEntity extends FunctionalFlowerBlockEntity implements Wandable {
	private static final int PICKUP_RANGE = 2;
	private static final int PICKUP_RANGE_Y = 3;
	private static final int RANGE_PLACE_MANA = 8;
	private static final int RANGE_PLACE = 6;
	private static final int RANGE_PLACE_Y = 6;

	private static final int RANGE_PLACE_MANA_MINI = 3;
	private static final int RANGE_PLACE_MINI = 2;
	private static final int RANGE_PLACE_Y_MINI = 2;
	public static final int PLACE_INTERVAL_TICKS = 10;

	protected RannuncarpusBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	public RannuncarpusBlockEntity(BlockPos pos, BlockState state) {
		this(BotaniaBlockEntities.RANNUNCARPUS, pos, state);
	}

	@Override
	protected boolean isIdle(WakeHandler.Conditions conditions) {
		return isPowered()
				|| conditions.awaitEntity(getLevel(), MathHelper.inflateBoxAround(getBlockPos(), PICKUP_RANGE, PICKUP_RANGE_Y),
				entity -> entity instanceof ItemEntity);
	}

	@Override
	public void tickFlower() {
		super.tickFlower();

		if (getLevel().isClientSide() || isPowered() || !shouldUpdateThisTick()) {
			return;
		}

		List<ItemEntity> items = getLevel().getEntitiesOfClass(ItemEntity.class,
				MathHelper.inflateBoxAround(getBlockPos(), PICKUP_RANGE, PICKUP_RANGE_Y),
				itemEntity -> ItemLifetime.canInteractWith(this, itemEntity));

		List<ItemStack> filter = FilterHelper.getFiltersOnBlock(getLevel(), getFilterPos(), false);

		for (ItemEntity item : items) {
			ItemStack stack = item.getItem();
			if (!HopperhockBlockEntity.canAcceptItem(stack, filter, HopperhockFilterType.ACCEPT_IN_FRAME)) {
				continue;
			}

			Item stackItem = stack.getItem();
			ResourceLocation id = BuiltInRegistries.ITEM.getKey(stackItem);
			if (BotaniaConfig.common().rannuncarpusExcludedMods().contains(id.getNamespace())
					|| BotaniaConfig.common().rannuncarpusIgnoredItems().contains(id.toString())) {
				continue;
			}

			FlowerPlaceable flowerPlaceable = getFlowerPlaceable(stack);
			if (flowerPlaceable != null) {
				BlockPos coords = getCandidatePosition(getLevel().getRandom(), stack);
				if (coords == null) {
					continue;
				}
				int prevCount = stack.getCount();
				BlockPlaceContext ctx = getBlockPlaceContext(stack, coords);

				if (!flowerPlaceable.tryPlace(this, ctx)) {
					continue;
				}

				if (BotaniaConfig.common().flowerItemPickupAnimations() && prevCount > stack.getCount()) {
					XplatAbstractions.instance().sendToTracking(item,
							FlowerTakeItemEffectPacket.create(item.getId(),
									getEffectivePos(), prevCount - stack.getCount()));
				}
				if (BotaniaConfig.common().blockBreakParticles()) {
					BlockState state = getLevel().getBlockState(ctx.getClickedPos());
					getLevel().levelEvent(LevelEvent.PARTICLES_DESTROY_BLOCK, coords, Block.getId(state));
				}
				if (getMana() > 1) {
					addMana(-1);
				}
				EntityHelper.syncItem(item);
				return;
			}
		}
	}

	private static @Nullable FlowerPlaceable getFlowerPlaceable(ItemStack stack) {
		FlowerPlaceable flowerPlaceable = FlowerPlaceable.LOOKUP.find(stack);
		if (stack.getItem() instanceof BlockItem blockItem) {
			FlowerPlaceable blockItemPlaceable = FlowerPlaceable.forBlockItem(blockItem);
			return flowerPlaceable != null ? flowerPlaceable.or(blockItemPlaceable) : blockItemPlaceable;
		}
		return flowerPlaceable;
	}

	@Override
	protected int getUpdateInterval() {
		return PLACE_INTERVAL_TICKS;
	}

	public RannuncarpusMode getFilterType() {
		return getBlockState().getOptionalValue(BotaniaStateProperties.RANNUNCARPUS_MODE)
				.orElse(RannuncarpusMode.STATE_INSENSITIVE);
	}

	private BlockPlaceContext getBlockPlaceContext(ItemStack stack, BlockPos coords) {
		BlockHitResult ray = new BlockHitResult(new Vec3(coords.getX() + 0.5, coords.getY() + 1, coords.getZ() + 0.5), Direction.UP,
				coords, false);
		return new RannuncarpusPlaceContext(getLevel(), stack, ray, worldPosition);
	}

	private BlockPos getFilterPos() {
		return getBlockPos().below(isFloating() ? 1 : 2);
	}

	public BlockState getUnderlyingBlock() {
		return getLevel().getBlockState(getFilterPos());
	}

	@Nullable
	private BlockPos getCandidatePosition(RandomSource rand, ItemStack stack) {
		int rangePlace = getPlaceRange();
		int rangePlaceY = getVerticalPlaceRange();
		BlockPos center = getEffectivePos();
		BlockState filter = getUnderlyingBlock();
		List<BlockPos> emptyPositions = new ArrayList<>();
		List<BlockPos> additivePositions = new ArrayList<>();

		BlockPos.MutableBlockPos placementPos = new BlockPos.MutableBlockPos();
		for (BlockPos pos : MathHelper.aroundPosClosed(center, rangePlace, rangePlaceY)) {
			BlockState state = getLevel().getBlockState(pos);
			placementPos.setWithOffset(pos, 0, 1, 0);
			BlockState up = getLevel().getBlockState(placementPos);

			boolean matches;
			if (getFilterType() == RannuncarpusMode.STATE_SENSITIVE) {
				matches = state == filter;
			} else {
				matches = state.is(filter.getBlock());
			}

			if (matches) {
				if (isAirOrDifferentReplaceableBlock(up, stack)) {
					emptyPositions.add(pos.immutable());
				} else if (up.canBeReplaced(getBlockPlaceContext(stack, placementPos))) {
					// same block type, but can still place more
					additivePositions.add(pos.immutable());
				}
			}
		}

		return !emptyPositions.isEmpty() ? emptyPositions.get(rand.nextInt(emptyPositions.size()))
				: !additivePositions.isEmpty() ? additivePositions.get(rand.nextInt(additivePositions.size())) : null;
	}

	private static boolean isAirOrDifferentReplaceableBlock(BlockState state, ItemStack stack) {
		return state.isAir() || state.canBeReplaced() && !stack.is(state.getBlock().asItem());
	}

	@Override
	public boolean onUsedByWand(@Nullable Player player, ItemStack wand, Direction side) {
		if (player == null || player.isShiftKeyDown()) {
			level.setBlock(getBlockPos(), getBlockState().cycle(BotaniaStateProperties.RANNUNCARPUS_MODE), Block.UPDATE_CLIENTS);
			return true;
		}
		return false;
	}

	public static class WandHud extends BindableFlowerWandHud<RannuncarpusBlockEntity> {
		public WandHud(RannuncarpusBlockEntity flower) {
			super(flower);
		}

		@Override
		public void renderHUD(GuiGraphics gui, Window window, Font font, float partialTick) {
			ItemStack filterStack = new ItemStack(flower.getUnderlyingBlock().getBlock());
			int color = flower.getColor();
			String mode = I18n.get("botaniamisc.rannuncarpus." + flower.getFilterType().getSerializedName());
			int centerY = window.getGuiScaledHeight() / 2;
			int modeWidth = font.width(mode);
			int modeTextStart = (window.getGuiScaledWidth() - modeWidth) / 2;
			int minWidth = Math.max(RenderHelper.itemWithNameWidth(filterStack, font), modeWidth) + 4;

			super.renderHUD(gui, window, font, minWidth / 2, minWidth / 2, filterStack.isEmpty() ? 40 : 60);
			gui.drawString(font, mode, modeTextStart, centerY + 30, color);
			RenderHelper.renderItemWithNameCentered(gui, window, font, filterStack, centerY + 40, color);
		}
	}

	@Override
	public RadiusDescriptor getRadius() {
		return RadiusDescriptor.Rectangle.square(getEffectivePos(), getPlaceRange());
	}

	@Nullable
	@Override
	public RadiusDescriptor getSecondaryRadius() {
		if (getPlaceRange() == PICKUP_RANGE && getEffectivePos().equals(getBlockPos())) {
			return null;
		}
		return RadiusDescriptor.Rectangle.square(getBlockPos(), PICKUP_RANGE);
	}

	public int getPlaceRange() {
		return getMana() > 0 ? RANGE_PLACE_MANA : RANGE_PLACE;
	}

	public int getVerticalPlaceRange() {
		return RANGE_PLACE_Y;
	}

	@Override
	public int getMaxMana() {
		return 20;
	}

	@Override
	public int getColor() {
		return 0xFFB27F;
	}

	public static class Mini extends RannuncarpusBlockEntity {
		public Mini(BlockPos pos, BlockState state) {
			super(BotaniaBlockEntities.RANNUNCARPUS_PETITE, pos, state);
		}

		@Override
		public int getPlaceRange() {
			return getMana() > 0 ? RANGE_PLACE_MANA_MINI : RANGE_PLACE_MINI;
		}

		@Override
		public int getVerticalPlaceRange() {
			return RANGE_PLACE_Y_MINI;
		}
	}

	// BlockItemUseContext uses a nullable player field without checking it -.-
	private static class RannuncarpusPlaceContext extends BlockPlaceContext {
		private final Direction[] lookDirs;
		private final float placementYaw;

		public RannuncarpusPlaceContext(Level world, ItemStack stack, BlockHitResult rtr, BlockPos flowerPos) {
			super(world, null, InteractionHand.MAIN_HAND, stack, rtr);
			int dx = rtr.getBlockPos().getX() - flowerPos.getX();
			int dy = rtr.getBlockPos().getY() - flowerPos.getY();
			int dz = rtr.getBlockPos().getZ() - flowerPos.getZ();

			Direction xClosest = dx >= 0 ? Direction.EAST : Direction.WEST;
			Direction yClosest = dy >= 0 ? Direction.UP : Direction.DOWN;
			Direction zClosest = dz >= 0 ? Direction.SOUTH : Direction.NORTH;

			List<Direction> directions = sortThree(xClosest, yClosest, zClosest, Math.abs(dx), Math.abs(dy), Math.abs(dz));

			Direction first = directions.get(0);
			Direction second = directions.get(1);
			Direction third = directions.get(2);

			lookDirs = new Direction[] {
					first,
					second,
					third,
					third.getOpposite(),
					second.getOpposite(),
					first.getOpposite()
			};

			placementYaw = (float) (-Mth.atan2(dx, dz) * 180 / Math.PI);
		}

		/**
		 * Arrange a, b and c such that their corresponding ints (a -> aInt) are in descending order.
		 */
		private static <T> List<T> sortThree(T a, T b, T c, int aInt, int bInt, int cInt) {
			if (aInt >= bInt) {
				if (bInt >= cInt) {
					return ImmutableList.of(a, b, c);
				} else {
					return cInt >= aInt ? ImmutableList.of(c, a, b) : ImmutableList.of(a, c, b);
				}
			} else if (bInt >= cInt) {
				return cInt >= aInt ? ImmutableList.of(b, c, a) : ImmutableList.of(b, a, c);
			} else {
				return ImmutableList.of(c, b, a);
			}
		}

		@Override
		public Direction getNearestLookingDirection() {
			return getNearestLookingDirections()[0];
		}

		@Override
		public Direction[] getNearestLookingDirections() {
			return lookDirs;
		}

		@Override
		public Direction getHorizontalDirection() {
			return getNearestLookingDirection().getAxis().isHorizontal() ? getNearestLookingDirection() : getNearestLookingDirections()[1];
		}

		@Override
		public float getRotation() {
			return placementYaw;
		}
	}

}
