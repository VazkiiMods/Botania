/*
 * This class is distributed as part of the Botania Mod.
 * Get the Source Code in github:
 * https://github.com/Vazkii/Botania
 *
 * Botania is Open Source and distributed under the
 * Botania License: http://botaniamod.net/license.php
 */
package org.violetmoon.botania.common.block.block_entity.corporea;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.random.WeightedRandomList;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import org.jetbrains.annotations.Nullable;
import org.jetbrains.annotations.UnknownNullability;
import org.violetmoon.botania.api.corporea.CorporeaHelper;
import org.violetmoon.botania.api.corporea.CorporeaRequestMatcher;
import org.violetmoon.botania.api.corporea.CorporeaRequestor;
import org.violetmoon.botania.api.corporea.CorporeaSpark;
import org.violetmoon.botania.common.block.block_entity.BotaniaBlockEntities;
import org.violetmoon.botania.common.helper.FilterHelper;
import org.violetmoon.botania.xplat.BlockInventoryAccess;
import org.violetmoon.botania.xplat.XplatAbstractions;

import java.util.List;

public class CorporeaFunnelBlockEntity extends BaseCorporeaBlockEntity implements CorporeaRequestor {
	private static final int[] ROTATION_TO_STACK_SIZE = { 1, 2, 4, 8, 16, 32, 48, 64 };

	// will be both non-null on server side whenever it matters; always null on client side
	private @UnknownNullability BlockInventoryAccess oneBelowAccess;
	private @UnknownNullability BlockInventoryAccess twoBelowAccess;

	public CorporeaFunnelBlockEntity(BlockPos pos, BlockState state) {
		super(BotaniaBlockEntities.CORPOREA_FUNNEL, pos, state);
	}

	@Override
	public void setLevel(Level level) {
		super.setLevel(level);
		if (level instanceof ServerLevel serverLevel) {
			initAdjacentInventories(serverLevel);
		}
	}

	private void initAdjacentInventories(ServerLevel level) {
		XplatAbstractions xplatAbstractions = XplatAbstractions.instance();
		BlockPos below = getBlockPos().below();
		oneBelowAccess = xplatAbstractions.getInventoryAccess(level, below, Direction.UP, true);
		twoBelowAccess = xplatAbstractions.getInventoryAccess(level, below.below(), Direction.UP, true);
	}

	public void doRequest() {
		CorporeaSpark spark = getSpark();
		if (spark != null && spark.getMaster() != null) {
			WeightedRandomList<FilterHelper.WeightedItemStack> filter = FilterHelper.getWeightedFiltersOnBlock(level, getBlockPos(),
					(itemFrame, stack) -> stack.copyWithCount(ROTATION_TO_STACK_SIZE[itemFrame.getRotation()]),
					(itemFrame, stack) -> stack.getCount());
			if (!filter.isEmpty()) {
				ItemStack stack = filter.getRandom(level.getRandom())
						.map(FilterHelper.WeightedItemStack::stack)
						.orElse(ItemStack.EMPTY);

				if (!stack.isEmpty()) {
					var matcher = CorporeaHelper.instance().createMatcher(stack, true);
					doCorporeaRequest(matcher, stack.getCount(), spark, null);
				}
			}
		}
	}

	@Override
	public void doCorporeaRequest(CorporeaRequestMatcher request, int count, CorporeaSpark spark, @Nullable LivingEntity entity) {

		List<ItemStack> stacks = CorporeaHelper.instance().requestItem(request, count, spark, entity, true).stacks();
		spark.onItemsRequested(stacks);
		for (ItemStack reqStack : stacks) {
			if ((!oneBelowAccess.hasInventory() || !oneBelowAccess.insertEntirely(reqStack))
					&& (!twoBelowAccess.hasInventory() || !twoBelowAccess.insertEntirely(reqStack))) {
				ItemEntity item = new ItemEntity(level, spark.entity().getX(), spark.entity().getY(), spark.entity().getZ(), reqStack);
				level.addFreshEntity(item);
			}
		}
	}

}
