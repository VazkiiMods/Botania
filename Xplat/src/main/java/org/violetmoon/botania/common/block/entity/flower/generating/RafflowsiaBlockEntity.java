/*
 * This class is distributed as part of the Botania Mod.
 * Get the Source Code in github:
 * https://github.com/Vazkii/Botania
 *
 * Botania is Open Source and distributed under the
 * Botania License: http://botaniamod.net/license.php
 */
package org.violetmoon.botania.common.block.entity.flower.generating;

import java.util.Collections;
import java.util.LinkedList;
import java.util.List;
import java.util.ListIterator;
import java.util.Optional;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import org.violetmoon.botania.api.block.entity.GeneratingFlowerBlockEntity;
import org.violetmoon.botania.api.block.entity.RadiusDescriptor;
import org.violetmoon.botania.api.internal.WakeHandler;
import org.violetmoon.botania.common.block.BotaniaBlocks;
import org.violetmoon.botania.common.block.entity.BotaniaBlockEntities;
import org.violetmoon.botania.common.component.BotaniaDataComponents;
import org.violetmoon.botania.common.helper.MathHelper;
import org.violetmoon.botania.common.lib.BotaniaTags;

public class RafflowsiaBlockEntity extends GeneratingFlowerBlockEntity {
	public static final String TAG_LAST_FLOWERS = "lastFlowers";
	public static final String TAG_LAST_FLOWER_TIMES = "lastFlowerTimes";
	public static final String TAG_STREAK_LENGTH = "streakLength";

	private final List<ResourceLocation> lastFlowers = new LinkedList<>();
	private int streakLength = -1;
	private int lastFlowerCount = 0;
	private boolean foundFlower = true;

	private static final int RANGE = 5;

	// Below table generated from this spreadsheet:
	// https://docs.google.com/spreadsheets/d/1D5qvYRrwm6-czKnXVIEjakt93I0asICgxnPJ_q6UCc0
	// Function created from a best-fit approximation on the sorted raw mana costs of production of each flower.
	private static final int[] STREAK_OUTPUTS = { 2000, 2100, 2200, 2300, 3280, 4033, 4657, 5150, 6622, 7860, 10418, 12600, 14769, 16671, 19000, 25400, 33471, 40900, 47579, 53600, 59057, 64264, 69217, 74483, 79352, 83869, 88059, 92129, 96669, 100940, 105239, 112044, 118442, 124612, 130583, 136228, 141703, 178442, 213959, 247725, 279956, 313671, 345833, 377227, 437689, 495526, 553702, 638554 };

	public RafflowsiaBlockEntity(BlockPos pos, BlockState state) {
		super(BotaniaBlockEntities.RAFFLOWSIA, pos, state);
	}

	public static int getMaxStreak() {
		return STREAK_OUTPUTS.length - 1;
	}

	private int getValueForStreak(int index) {
		// special-case repeated first flowers
		if (index != 0) {
			lastFlowerCount = 0;
		}
		return STREAK_OUTPUTS[index] / ++lastFlowerCount;
	}

	/**
	 * Processes a flower, placing it in the appropriate place in the history.
	 * 
	 * @return the last time the flower showed up in history.
	 */
	private int processFlower(Block flower) {
		ResourceLocation flowerKey = BuiltInRegistries.BLOCK.getKey(flower);
		for (ListIterator<ResourceLocation> it = lastFlowers.listIterator(); it.hasNext();) {
			int index = it.nextIndex();
			ResourceLocation streakFlower = it.next();
			if (streakFlower.equals(flowerKey)) {
				it.remove();
				lastFlowers.addFirst(streakFlower);
				return index;
			}
		}
		lastFlowers.addFirst(flowerKey);
		if (lastFlowers.size() >= getMaxStreak()) {
			lastFlowers.removeLast();
		}
		return getMaxStreak();
	}

	@Override
	protected boolean isIdle(WakeHandler.Conditions conditions) {
		conditions.awaitBlockChange(MathHelper.inflateBoxAround(getEffectivePos(), RANGE));
		return getMaxMana() - getMana() < 2100 || !foundFlower;
	}

	@Override
	public void tickFlower() {
		super.tickFlower();

		if (getLevel().isClientSide() || getMaxMana() - this.getMana() < 2100 || !shouldUpdateThisTick()) {
			return;
		}

		Optional<BlockPos> flowerPos = BlockPos.findClosestMatch(getEffectivePos(), RANGE, RANGE,
				pos -> {
					BlockState state = getLevel().getBlockState(pos);
					return !state.is(BotaniaBlocks.RAFFLOWSIA) && state.is(BotaniaTags.Blocks.SPECIAL_FLOWERS);
				});
		foundFlower = flowerPos.isPresent();
		if (flowerPos.isPresent()) {
			BlockPos pos = flowerPos.get();

			BlockState state = getLevel().getBlockState(pos);
			streakLength = Math.min(streakLength + 1, processFlower(state.getBlock()));

			getLevel().destroyBlock(pos, false);
			addMana(getValueForStreak(streakLength));
		}
	}

	@Override
	protected int getUpdateInterval() {
		return 40;
	}

	@Override
	protected void saveAdditional(CompoundTag cmp, HolderLookup.Provider registries) {
		super.saveAdditional(cmp, registries);

		ListTag flowerList = new ListTag();
		for (ResourceLocation flower : lastFlowers) {
			flowerList.add(StringTag.valueOf(flower.toString()));
		}
		cmp.put(TAG_LAST_FLOWERS, flowerList);
		cmp.putInt(TAG_LAST_FLOWER_TIMES, lastFlowerCount);
		cmp.putInt(TAG_STREAK_LENGTH, streakLength);
	}

	@Override
	protected void loadAdditional(CompoundTag cmp, HolderLookup.Provider registries) {
		super.loadAdditional(cmp, registries);

		lastFlowers.clear();
		ListTag flowerList = cmp.getList(TAG_LAST_FLOWERS, Tag.TAG_STRING);
		for (int i = 0; i < flowerList.size(); i++) {
			ResourceLocation blockID = ResourceLocation.tryParse(flowerList.getString(i));
			if (blockID == null) {
				continue;
			}
			lastFlowers.add(blockID);
		}
		lastFlowerCount = cmp.getInt(TAG_LAST_FLOWER_TIMES);
		streakLength = cmp.getInt(TAG_STREAK_LENGTH);
	}

	@Override
	public RadiusDescriptor getRadius() {
		return RadiusDescriptor.Rectangle.square(getEffectivePos(), RANGE);
	}

	@Override
	public int getColor() {
		return 0x502C76;
	}

	@Override
	public int getMaxMana() {
		return STREAK_OUTPUTS[STREAK_OUTPUTS.length - 1];
	}

	@Override
	protected void collectImplicitComponents(DataComponentMap.Builder components) {
		if (streakLength >= 0) {
			components.set(BotaniaDataComponents.STREAK_LENGTH, streakLength);
		}
		if (lastFlowerCount > 0) {
			components.set(BotaniaDataComponents.LAST_REPEATS, lastFlowerCount);
		}
		if (!lastFlowers.isEmpty()) {
			components.set(BotaniaDataComponents.LAST_FLOWERS, lastFlowers);
		}
	}

	@Override
	protected void applyImplicitComponents(DataComponentInput componentInput) {
		streakLength = componentInput.getOrDefault(BotaniaDataComponents.STREAK_LENGTH, -1);
		lastFlowerCount = componentInput.getOrDefault(BotaniaDataComponents.LAST_REPEATS, 0);
		lastFlowers.clear();
		lastFlowers.addAll(componentInput.getOrDefault(BotaniaDataComponents.LAST_FLOWERS, Collections.emptyList()));
	}
}
