/*
 * This class is distributed as part of the Botania Mod.
 * Get the Source Code in github:
 * https://github.com/Vazkii/Botania
 *
 * Botania is Open Source and distributed under the
 * Botania License: http://botaniamod.net/license.php
 */

package org.violetmoon.botania.common.helper;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.BiFunction;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.function.ToIntBiFunction;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.util.random.Weight;
import net.minecraft.util.random.WeightedEntry;
import net.minecraft.util.random.WeightedRandomList;
import net.minecraft.world.entity.decoration.GlowItemFrame;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BundleContents;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

import com.google.common.base.Suppliers;
import org.jetbrains.annotations.Nullable;

public class FilterHelper {

	public static List<ItemStack> getFiltersOnBlock(Level level, BlockPos pos, boolean includeOtherHalfOfChests) {
		List<ItemStack> filter = new ArrayList<>();

		Consumer<ItemFrame> addToFilterList = frame -> filter.addAll(getFilterItems(frame));
		if (includeOtherHalfOfChests) {
			var otherPos = getOtherChestHalf(level, pos);
			if (otherPos.isPresent()) {
				populateFiltersAroundPosition(level, otherPos.get(), addToFilterList);
			}
		}

		populateFiltersAroundPosition(level, pos, addToFilterList);

		return filter;
	}

	private static Optional<BlockPos> getOtherChestHalf(Level level, BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		if (state.getOptionalValue(ChestBlock.TYPE).orElse(ChestType.SINGLE) == ChestType.SINGLE) {
			return Optional.empty();
		}
		Direction connectedDirection = ChestBlock.getConnectedDirection(state);
		BlockPos other = pos.relative(connectedDirection);
		BlockState otherState = level.getBlockState(other);
		return otherState.is(state.getBlock()) && otherState.hasProperty(ChestBlock.TYPE)
				&& ChestBlock.getConnectedDirection(otherState) == connectedDirection.getOpposite()
						? Optional.of(other)
						: Optional.empty();
	}

	public static WeightedRandomList<WeightedItemStack> getWeightedFiltersOnBlock(Level level, BlockPos pos,
			BiFunction<ItemFrame, ItemStack, ItemStack> stackTransform,
			ToIntBiFunction<ItemFrame, ItemStack> weightFunction) {
		List<FilterHelper.WeightedItemStack> filter = new ArrayList<>();

		populateFiltersAroundPosition(level, pos, frame -> {
			List<ItemStack> filterStacks = FilterHelper.getFilterItems(frame);
			if (!filterStacks.isEmpty()) {
				filterStacks.stream()
						.map(s -> FilterHelper.WeightedItemStack.of(stackTransform.apply(frame, s),
								weightFunction.applyAsInt(frame, s)))
						.forEach(filter::add);
			}
		});

		return WeightedRandomList.create(filter);
	}

	private static void populateFiltersAroundPosition(Level level, BlockPos pos, Consumer<ItemFrame> filterConsumer) {
		// shape center is only relevant if we run into Offgrid-attached frame with very off-center block shape
		Supplier<@Nullable Vec3> shapeCenterGetter = Suppliers.memoize(
				() -> {
					BlockState blockState = level.getBlockState(pos);
					if (blockState.isCollisionShapeFullBlock(level, pos)) {
						// we already assumed that before at this point
						return null;
					}
					VoxelShape shape = blockState.getCollisionShape(level, pos);
					if (shape.isEmpty()) {
						// can't really attach to an empty collision shape
						return null;
					}
					AABB shapeBounds = shape.bounds();
					if (shapeBounds.contains(0.5, 0.5, 0.5)) {
						// shape encloses block center, testing against shape center wouldn't give a different result
						return null;
					}
					return shapeBounds.getCenter().add(pos.getX(), pos.getY(), pos.getZ());
				});
		AABB searchBounds = new AABB(pos).inflate(0.05);
		Vec3 centerPos = pos.getCenter();
		for (ItemFrame filterFrame : level.getEntitiesOfClass(ItemFrame.class, searchBounds,
				frame -> frame.blockPosition().equals(pos.relative(frame.getDirection()))
						// support for mods like Offgrid:
						|| frame.blockPosition().equals(pos)
								&& isRelevantItemFrameInsideSameBlock(frame, centerPos, shapeCenterGetter))) {
			filterConsumer.accept(filterFrame);
		}
	}

	private static boolean isRelevantItemFrameInsideSameBlock(ItemFrame itemFrame, Vec3 centerPos,
			Supplier<@Nullable Vec3> shapeCenterGetter) {
		Direction dir = itemFrame.getDirection();
		Vec3 normal = new Vec3(dir.getStepX(), dir.getStepY(), dir.getStepZ());
		Vec3 centerPosOffset = itemFrame.position().subtract(centerPos);
		double distAwayFromCenter = centerPosOffset.dot(normal);
		if (distAwayFromCenter > 0) {
			// frame is sitting inside the block, but is clearly facing away from the block at this position
			return true;
		}
		if (distAwayFromCenter < -0.45) {
			// frame is very likely attached to a neighboring block
			return false;
		}
		// maybe attached to the inside of a very off-center block?
		Vec3 shapeCenter = shapeCenterGetter.get();
		if (shapeCenter == null) {
			return false;
		}
		Vec3 shapePosDiff = itemFrame.position().subtract(shapeCenter);
		return shapePosDiff.dot(normal) > 0;
	}

	public static List<ItemStack> getFilterItems(ItemFrame filterFrame) {
		ItemStack filterStack = filterFrame.getItem();
		if (filterStack.isEmpty()) {
			return List.of();
		}
		return filterFrame instanceof GlowItemFrame ? getFilterStacks(filterStack) : List.of(filterStack);
	}

	/**
	 * Expands the given filter item into the list of filter items it represents. This is NOT recursive.
	 * Non-empty container items stand for their contents, not for themselves.
	 */
	public static List<ItemStack> getFilterStacks(ItemStack filterStack) {
		BundleContents bundleContents = filterStack.get(DataComponents.BUNDLE_CONTENTS);
		if (bundleContents != null && !bundleContents.isEmpty()) {
			return bundleContents.itemCopyStream().toList();
		}

		ItemContainerContents containerContents = filterStack.get(DataComponents.CONTAINER);
		if (containerContents != null) {
			List<ItemStack> items = containerContents.nonEmptyStream().toList();
			if (!items.isEmpty()) {
				return items;
			}
		}
		return List.of(filterStack);
	}

	public record WeightedItemStack(ItemStack stack, Weight weight) implements WeightedEntry {
		public static WeightedItemStack of(ItemStack stack, int weight) {
			return new WeightedItemStack(stack, Weight.of(weight));
		}

		@Override
		public Weight getWeight() {
			return weight;
		}
	}
}
