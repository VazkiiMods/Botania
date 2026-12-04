/*
 * This class is distributed as part of the Botania Mod.
 * Get the Source Code in github:
 * https://github.com/Vazkii/Botania
 *
 * Botania is Open Source and distributed under the
 * Botania License: http://botaniamod.net/license.php
 */
package org.violetmoon.botania.test.block;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;

import org.violetmoon.botania.api.block.entity.FunctionalFlowerBlockEntity;
import org.violetmoon.botania.api.block.entity.GeneratingFlowerBlockEntity;
import org.violetmoon.botania.common.block.BotaniaBlocks;
import org.violetmoon.botania.common.item.BotaniaItems;
import org.violetmoon.botania.test.TestingUtil;

import org.jetbrains.annotations.Nullable;

public class BindingTest {
	//Empty 33x33x33 structure
	private static final String TEMPLATE = "botania:block/flower_binding_arena";

	@GameTest(template = TEMPLATE)
	public void functionalFlowerAutoBindTest(GameTestHelper helper) {
		autobindTest(helper, BotaniaBlocks.CREATIVE_MANA_POOL, BotaniaBlocks.FLOATING_CLAYCONIA, 10);
	}

	@GameTest(template = TEMPLATE)
	public void generatingFlowerAutoBindTest(GameTestHelper helper) {
		autobindTest(helper, BotaniaBlocks.MANA_SPREADER, BotaniaBlocks.FLOATING_ENDOFLAME, 6);
	}

	private void autobindTest(GameTestHelper helper, Block bindTargetBlock, Block flower, int maxDistance) {
		BlockPos middle = new BlockPos(16, 16, 16);
		helper.setBlock(middle, bindTargetBlock);
		BlockPos absoluteBindTarget = helper.getBlockEntity(middle).getBlockPos();

		List<BlockPos> justCloseEnough = placeAxialFlowers(helper, middle, flower, maxDistance);
		List<BlockPos> tooFarAway = placeAxialFlowers(helper, middle, flower, maxDistance + 1);

		helper.runAfterDelay(1L, () -> {
			justCloseEnough.forEach(pos -> assertFlowerBoundTo(helper, pos, absoluteBindTarget));
			tooFarAway.forEach(pos -> assertFlowerBoundTo(helper, pos, null));
			helper.succeed();
		});
	}

	@GameTest(template = TEMPLATE)
	public void functionalFlowerManualBindTest(GameTestHelper helper) {
		manualBindTest(helper, BotaniaBlocks.CREATIVE_MANA_POOL, BotaniaBlocks.FLOATING_CLAYCONIA, 10);
	}

	@GameTest(template = TEMPLATE)
	public void generatingFlowerManualBindTest(GameTestHelper helper) {
		manualBindTest(helper, BotaniaBlocks.MANA_SPREADER, BotaniaBlocks.FLOATING_ENDOFLAME, 6);
	}

	private void manualBindTest(GameTestHelper helper, Block bindTargetBlock, Block flower, int maxDistance) {
		BlockPos middle = new BlockPos(16, 16, 16);

		//Place flowers first so they can't automatically bind
		List<BlockPos> justCloseEnough = placeAxialFlowers(helper, middle, flower, maxDistance);
		List<BlockPos> tooFarAway = placeAxialFlowers(helper, middle, flower, maxDistance + 1);

		helper.setBlock(middle, bindTargetBlock);
		BlockPos absoluteBindTarget = helper.getBlockEntity(middle).getBlockPos();

		//Bind each flower with the Wand of the Forest. (before doing any assertions, so you can examine the result in-game)
		justCloseEnough.forEach(pos -> TestingUtil.bindWithWandOfTheForest(helper, pos, middle));
		tooFarAway.forEach(pos -> TestingUtil.bindWithWandOfTheForest(helper, pos, middle));

		//Close-enough ones should bind, far away ones should not.
		justCloseEnough.forEach(pos -> assertFlowerBoundTo(helper, pos, absoluteBindTarget));
		tooFarAway.forEach(pos -> assertFlowerBoundTo(helper, pos, null));

		helper.succeed();
	}

	@GameTest(template = TEMPLATE)
	public void functionalFlowerObedienceStick(GameTestHelper helper) {
		obedienceStickTest(helper, BotaniaBlocks.CREATIVE_MANA_POOL, BotaniaBlocks.FLOATING_CLAYCONIA, 10);
	}

	@GameTest(template = TEMPLATE)
	public void generatingFlowerObedienceStick(GameTestHelper helper) {
		obedienceStickTest(helper, BotaniaBlocks.MANA_SPREADER, BotaniaBlocks.FLOATING_ENDOFLAME, 6);
	}

	private void obedienceStickTest(GameTestHelper helper, Block bindTargetBlock, Block flower, int maxDistance) {
		BlockPos middle = new BlockPos(16, 16, 16);

		//Place flowers first so they can't automatically bind
		List<BlockPos> justCloseEnough = placeAxialFlowers(helper, middle, flower, maxDistance);
		List<BlockPos> tooFarAway = placeAxialFlowers(helper, middle, flower, maxDistance + 1);

		helper.setBlock(middle, bindTargetBlock);
		BlockPos absoluteBindTarget = helper.getBlockEntity(middle).getBlockPos();

		//Use a Floral Obedience Stick on the pool
		Player player = helper.makeMockPlayer(GameType.CREATIVE);
		player.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(BotaniaItems.FLORAL_OBEDIENCE_STICK));
		TestingUtil.useItemOn(helper, player, InteractionHand.MAIN_HAND, middle);

		//All close-enough flowers should bind, all far-away ones should not
		justCloseEnough.forEach(pos -> assertFlowerBoundTo(helper, pos, absoluteBindTarget));
		tooFarAway.forEach(pos -> assertFlowerBoundTo(helper, pos, null));

		helper.succeed();
	}

	private static List<BlockPos> placeAxialFlowers(GameTestHelper helper, BlockPos center, Block flower, int distance) {
		return Arrays.stream(Direction.values())
				.map(dir -> center.relative(dir, distance))
				.peek(pos -> helper.setBlock(pos, flower))
				.collect(Collectors.toList());
	}

	private static void assertFlowerBoundTo(GameTestHelper helper, BlockPos relativePos, @Nullable BlockPos absoluteBindTarget) {
		String message = absoluteBindTarget == null ? "Flower should not have bound" : "Flower should have bound to " + absoluteBindTarget;

		BlockEntity be = helper.getBlockEntity(relativePos);
		if (be instanceof GeneratingFlowerBlockEntity tege) {
			TestingUtil.assertEqualsAt(helper, relativePos, tege.getBinding(), absoluteBindTarget, () -> message);
		} else if (be instanceof FunctionalFlowerBlockEntity tefe) {
			TestingUtil.assertEqualsAt(helper, relativePos, tefe.getBinding(), absoluteBindTarget, () -> message);
		} else {
			TestingUtil.throwPositionedAssertion(helper, relativePos, () -> "Expected a flower here");
		}
	}
}
