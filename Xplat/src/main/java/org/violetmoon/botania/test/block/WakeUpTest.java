/*
 * This class is distributed as part of the Botania Mod.
 * Get the Source Code in github:
 * https://github.com/Vazkii/Botania
 *
 * Botania is Open Source and distributed under the
 * Botania License: http://botaniamod.net/license.php
 */
package org.violetmoon.botania.test.block;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;

import org.violetmoon.botania.api.block.entity.BindableSpecialFlowerBlockEntity;
import org.violetmoon.botania.api.block.entity.SpecialFlowerBlockEntity;
import org.violetmoon.botania.api.item.capability.ManaItem;
import org.violetmoon.botania.api.mana.ManaReceiver;
import org.violetmoon.botania.common.block.BotaniaBlocks;
import org.violetmoon.botania.common.block.entity.mana.ManaPoolBlockEntity;
import org.violetmoon.botania.common.block.entity.mana.ManaSpreaderBlockEntity;
import org.violetmoon.botania.common.item.BotaniaItems;

/**
 * (CLAUDE) Checks that things stop ticking while there's nothing to do and react to events afterwards.
 */
public class WakeUpTest {
	private static final String TEMPLATE = "botania:block/flower_binding_arena";
	private static final BlockPos POS = new BlockPos(16, 16, 16);
	private static final BlockPos TARGET = POS.east(3);
	/** (CLAUDE) Less than the maximum sleep time, so only events can be the reason for waking up. */
	private static final int REACTION_TIME = 25;
	/** (CLAUDE) Functional flowers ignore items that were dropped just now. */
	private static final int ITEM_PICKUP_TIME = 100;

	@SuppressWarnings("unchecked")
	private static <T extends BlockEntity> T place(GameTestHelper helper, BlockPos pos, Block block) {
		helper.setBlock(pos.below(), Blocks.GRASS_BLOCK);
		helper.setBlock(pos, block);
		return (T) helper.getBlockEntity(pos);
	}

	private static void bind(GameTestHelper helper, BindableSpecialFlowerBlockEntity<?> flower, BlockPos pos) {
		flower.setBindingPos(helper.absolutePos(pos));
	}

	private static void assertAsleep(GameTestHelper helper, SpecialFlowerBlockEntity flower) {
		helper.assertTrue(flower.isAsleep(), "Flower should be asleep");
	}

	@GameTest(template = TEMPLATE, timeoutTicks = 300)
	public void testItemWakesFlower(GameTestHelper helper) {
		SpecialFlowerBlockEntity flower = place(helper, POS, BotaniaBlocks.HOPPERHOCK);
		helper.setBlock(POS.south(), Blocks.CHEST);
		helper.setBlock(POS.east(2).below(), Blocks.STONE);
		helper.startSequence()
				.thenWaitUntil(() -> assertAsleep(helper, flower))
				.thenExecute(() -> helper.spawnItem(Items.STICK, POS.east(2).getBottomCenter()))
				.thenExecuteAfter(1, () -> helper.assertFalse(flower.isAsleep(), "Flower should be awake"))
				.thenExecuteAfter(ITEM_PICKUP_TIME, () -> helper.assertContainerContains(POS.south(), Items.STICK))
				.thenSucceed();
	}

	@GameTest(template = TEMPLATE, timeoutTicks = 200)
	public void testPoolManaWakesFlower(GameTestHelper helper) {
		ManaPoolBlockEntity pool = place(helper, TARGET, BotaniaBlocks.MANA_POOL);
		BindableSpecialFlowerBlockEntity<?> flower = place(helper, POS, BotaniaBlocks.CLAYCONIA);
		bind(helper, flower, TARGET);
		helper.startSequence()
				.thenWaitUntil(() -> assertAsleep(helper, flower))
				.thenExecute(() -> pool.receiveMana(10000))
				.thenExecuteAfter(2, () -> helper.assertTrue(flower.getMana() == flower.getMaxMana(), "Should be full"))
				.thenSucceed();
	}

	@GameTest(template = TEMPLATE, timeoutTicks = 200)
	public void testSpreaderSpaceWakesFlower(GameTestHelper helper) {
		ManaSpreaderBlockEntity spreader = place(helper, TARGET, BotaniaBlocks.MANA_SPREADER);
		spreader.receiveMana(spreader.getMaxMana());
		BindableSpecialFlowerBlockEntity<?> flower = place(helper, POS, BotaniaBlocks.ENDOFLAME);
		bind(helper, flower, TARGET);
		flower.addMana(100);
		helper.startSequence()
				.thenWaitUntil(() -> assertAsleep(helper, flower))
				.thenExecute(() -> {
					helper.assertTrue(flower.getMana() == 100, "Mana should not have moved yet");
					spreader.receiveMana(-500);
				})
				.thenExecuteAfter(2, () -> helper.assertTrue(flower.getMana() == 0, "Mana should have moved"))
				.thenSucceed();
	}

	@GameTest(template = TEMPLATE, timeoutTicks = 300)
	public void testCakeWakesFlower(GameTestHelper helper) {
		BindableSpecialFlowerBlockEntity<?> flower = place(helper, POS, BotaniaBlocks.KEKIMURUS);
		helper.setBlock(POS.east(2).below(), Blocks.STONE);
		helper.startSequence()
				.thenWaitUntil(() -> assertAsleep(helper, flower))
				.thenExecute(() -> helper.setBlock(POS.east(2), Blocks.CAKE))
				.thenExecuteAfter(85, () -> helper.assertTrue(flower.getMana() > 0,
						"Should have eaten cake, asleep: " + flower.isAsleep() + ", found: " + helper.getBlockState(POS.east(2))))
				.thenSucceed();
	}

	@GameTest(template = TEMPLATE, timeoutTicks = 200)
	public void testSpreaderTakesManaLater(GameTestHelper helper) {
		ManaSpreaderBlockEntity spreader = place(helper, POS, BotaniaBlocks.MANA_SPREADER);
		helper.setBlock(POS.below(), BotaniaBlocks.MANA_POOL);
		ManaPoolBlockEntity pool = (ManaPoolBlockEntity) helper.getBlockEntity(POS.below());
		helper.startSequence()
				.thenIdle(50)
				.thenExecute(() -> pool.receiveMana(300))
				.thenExecuteAfter(2, () -> {
					helper.assertTrue(spreader.getCurrentMana() == 300, "Spreader should have taken the mana");
					helper.assertTrue(pool.getCurrentMana() == 0, "Pool should be empty");
				})
				.thenSucceed();
	}

	@GameTest(template = TEMPLATE)
	public void testSplitter(GameTestHelper helper) {
		ManaPoolBlockEntity first = place(helper, POS.east(), BotaniaBlocks.MANA_POOL);
		ManaPoolBlockEntity second = place(helper, POS.west(), BotaniaBlocks.MANA_POOL);
		helper.setBlock(POS, BotaniaBlocks.MANA_SPLITTER);
		var splitter = (ManaReceiver) helper.getBlockEntity(POS);
		helper.assertFalse(splitter.isFull(), "Splitter should accept mana");
		splitter.receiveMana(200);
		helper.assertTrue(first.getCurrentMana() == 100 && second.getCurrentMana() == 100, "Mana should be split");
		first.receiveMana(first.getMaxMana());
		second.receiveMana(second.getMaxMana());
		helper.assertTrue(splitter.isFull(), "Splitter should be full");
		helper.succeed();
	}

	@GameTest(template = TEMPLATE, timeoutTicks = 200)
	public void testPoolDrainsItemLater(GameTestHelper helper) {
		ManaPoolBlockEntity pool = place(helper, POS, BotaniaBlocks.MANA_POOL);
		ItemStack tablet = new ItemStack(BotaniaItems.MANA_TABLET);
		ManaItem.LOOKUP.find(tablet).addMana(5000);
		helper.startSequence()
				.thenIdle(30)
				.thenExecute(() -> {
					BlockPos pos = helper.absolutePos(POS);
					ItemEntity item = new ItemEntity(helper.getLevel(),
							pos.getX() + 0.5, pos.getY() + 0.6, pos.getZ() + 0.5, tablet, 0, 0, 0);
					helper.getLevel().addFreshEntity(item);
				})
				.thenExecuteAfter(REACTION_TIME, () -> helper.assertTrue(pool.getCurrentMana() == 5000,
						"Pool should have drained the tablet, but contains " + pool.getCurrentMana()))
				.thenSucceed();
	}
}
