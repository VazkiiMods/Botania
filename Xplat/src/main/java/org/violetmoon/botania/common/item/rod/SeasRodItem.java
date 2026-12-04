/*
 * This class is distributed as part of the Botania Mod.
 * Get the Source Code in github:
 * https://github.com/Vazkii/Botania
 *
 * Botania is Open Source and distributed under the
 * Botania License: http://botaniamod.net/license.php
 */
package org.violetmoon.botania.common.item.rod;

import java.util.function.Consumer;

import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.cauldron.CauldronInteraction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AbstractCauldronBlock;
import net.minecraft.world.level.block.LiquidBlockContainer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

import org.violetmoon.botania.api.mana.ManaItemHandler;
import org.violetmoon.botania.client.fx.SparkleParticleData;
import org.violetmoon.botania.common.item.BotaniaItems;
import org.violetmoon.botania.mixin.AbstractCauldronBlockAccessor;
import org.violetmoon.botania.xplat.XplatAbstractions;

public class SeasRodItem extends Item {

	public static final int COST = 75;

	public SeasRodItem(Properties props) {
		super(props);
	}

	// [VanillaCopy] BucketItem, placement case
	@Override
	public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand interactionHand) {
		ItemStack itemStack = player.getItemInHand(interactionHand);
		BlockHitResult blockHitResult = getPlayerPOVHitResult(level, player, ClipContext.Fluid.NONE);
		if (blockHitResult.getType() == HitResult.Type.MISS) {
			return InteractionResultHolder.pass(itemStack);
		} else if (blockHitResult.getType() != HitResult.Type.BLOCK) {
			return InteractionResultHolder.pass(itemStack);
		} else {
			BlockPos blockPos = blockHitResult.getBlockPos();
			Direction direction = blockHitResult.getDirection();
			BlockPos blockPos2 = blockPos.relative(direction);
			if (level.mayInteract(player, blockPos) && player.mayUseItemAt(blockPos2, direction, itemStack)) {
				BlockState blockState;
				blockState = level.getBlockState(blockPos);
				// Botania - consume mana, check for fillable cauldron
				boolean manaSuccess = ManaItemHandler.instance().requestManaExactForTool(itemStack, player, COST, true);
				if (manaSuccess && !player.isShiftKeyDown() && blockState.getBlock() instanceof AbstractCauldronBlock cauldronBlock) {
					// try filling cauldron with water (note: this can replace existing contents)
					CauldronInteraction interaction = ((AbstractCauldronBlockAccessor) cauldronBlock)
							.botania_getInteractions().map().get(Items.WATER_BUCKET);
					if (interaction != null) {
						var result = interaction.interact(blockState, level, blockPos, player, interactionHand, itemStack.copy());
						if (!ItemStack.matches(player.getItemInHand(interactionHand), itemStack)) {
							// don't replace with an empty bucket
							player.setItemInHand(interactionHand, itemStack);
						}
						if (result.consumesAction()) {
							spawnParticles(player, blockPos);
						}
						return new InteractionResultHolder<>(result.result(), itemStack);
					}
				}

				BlockPos blockPos3 = blockState.getBlock() instanceof LiquidBlockContainer ? blockPos : blockPos2;
				boolean success = manaSuccess && ((BucketItem) Items.WATER_BUCKET)
						.emptyContents(player, level, blockPos3, blockHitResult);
				if (success) {
					// No extra content for water buckets - this.checkExtraContent(player, level, itemStack, blockPos3);
					if (player instanceof ServerPlayer serverPlayer) {
						CriteriaTriggers.PLACED_BLOCK.trigger(serverPlayer, blockPos3, itemStack);
					}

					player.awardStat(Stats.ITEM_USED.get(this));
					// Botania - particles
					spawnParticles(player, blockPos3);
					return InteractionResultHolder.sidedSuccess(itemStack, level.isClientSide());
				}
			}
			return InteractionResultHolder.fail(itemStack);
		}
	}

	private static void spawnParticles(Player player, BlockPos blockPos3) {
		SparkleParticleData data = SparkleParticleData.sparkle(1F, 0.2F, 0.2F, 1F, 5);
		for (int i = 0; i < 6; i++) {
			player.level().addParticle(data, blockPos3.getX() + Math.random(),
					blockPos3.getY() + Math.random(), blockPos3.getZ() + Math.random(), 0, 0, 0);
		}
	}

	@Override
	public boolean overrideStackedOnOther(ItemStack seasRod, Slot slot, ClickAction action, Player player) {
		return fillItemWithWater(seasRod, action, player, slot.getItem(), slot::set);
	}

	@Override
	public boolean overrideOtherStackedOnMe(ItemStack seasRod, ItemStack other, Slot slot, ClickAction action,
			Player player, SlotAccess access) {
		return fillItemWithWater(seasRod, action, player, other, access::set);
	}

	private static boolean fillItemWithWater(ItemStack seasRod, ClickAction action, Player player,
			ItemStack stackToFill, Consumer<ItemStack> slotSetter) {
		if (action != ClickAction.SECONDARY || stackToFill.is(BotaniaItems.EXTRAPOLATED_BUCKET)
				|| !ManaItemHandler.instance().requestManaExactForTool(seasRod, player, COST, false)) {
			return false;
		}
		ItemStack filled = XplatAbstractions.instance().fillItemWithWater(stackToFill, player);
		if (!filled.isEmpty()) {
			player.level().playSound(null, player,
					filled.is(Items.POTION) ? SoundEvents.BOTTLE_FILL : SoundEvents.BUCKET_EMPTY,
					SoundSource.NEUTRAL, 0.5F, 1.0F);
			ManaItemHandler.instance().requestManaExactForTool(seasRod, player, COST, true);
			if (stackToFill.getCount() == 1) {
				slotSetter.accept(filled);
			} else {
				stackToFill.shrink(1);
				player.getInventory().placeItemBackInInventory(filled);
			}
			return true;
		}

		return false;
	}
}
