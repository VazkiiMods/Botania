/*
 * This class is distributed as part of the Botania Mod.
 * Get the Source Code in github:
 * https://github.com/Vazkii/Botania
 *
 * Botania is Open Source and distributed under the
 * Botania License: http://botaniamod.net/license.php
 */
package org.violetmoon.botania.common.item.relic;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;

import org.violetmoon.botania.api.item.capability.Relic;
import org.violetmoon.botania.client.gui.TooltipHandler;
import org.violetmoon.botania.common.handler.BotaniaSounds;
import org.violetmoon.botania.common.helper.PlayerHelper;
import org.violetmoon.botania.common.item.BotaniaItems;
import org.violetmoon.botania.common.loot.BotaniaLootTables;
import org.violetmoon.botania.xplat.BotaniaConfig;

import com.google.common.base.Suppliers;

public class DiceOfFateItem extends RelicItem {
	public DiceOfFateItem(Properties props) {
		super(props);
	}

	public static final Supplier<List<ItemStack>> RELIC_STACKS = Suppliers.memoize(() -> List.of(
			new ItemStack(BotaniaItems.FRUIT_OF_GRISAIA),
			new ItemStack(BotaniaItems.KEY_OF_THE_KINGS_LAW),
			new ItemStack(BotaniaItems.EYE_OF_THE_FLUGEL),
			new ItemStack(BotaniaItems.RING_OF_THOR),
			new ItemStack(BotaniaItems.RING_OF_ODIN),
			new ItemStack(BotaniaItems.RING_OF_LOKI)
	)
	);

	@Override
	public InteractionResultHolder<ItemStack> use(Level world, Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		var relic = Relic.LOOKUP.find(stack);

		if (relic != null && relic.isRightPlayer(player)) {
			if (world.isClientSide) {
				return InteractionResultHolder.success(stack);
			}

			world.playSound(null, player.getX(), player.getY(), player.getZ(), BotaniaSounds.DICE_OF_FATE, SoundSource.PLAYERS, 1F, 0.4F / (world.random.nextFloat() * 0.4F + 0.8F));

			List<Integer> possible = new ArrayList<>();
			for (int i = 0; i < 6; i++) {
				if (!hasRelicAlready(player, i)) {
					possible.add(i);
				}
			}

			if (!possible.isEmpty()) {
				int relicIdx = possible.get(world.random.nextInt(possible.size()));
				player.sendSystemMessage(Component.translatable("botaniamisc.diceRoll", relicIdx + 1).withStyle(ChatFormatting.DARK_GREEN));
				var toGive = RELIC_STACKS.get().get(relicIdx).copy();
				return InteractionResultHolder.consume(toGive);
			} else {
				int roll = world.random.nextInt(6) + 1;
				LootTable table = world.getServer().reloadableRegistries().getLootTable(BotaniaLootTables.getDiceRollTable(roll));
				LootParams context = new LootParams.Builder((ServerLevel) world)
						.withParameter(LootContextParams.THIS_ENTITY, player)
						.withParameter(LootContextParams.ORIGIN, player.position())
						.withLuck(player.getLuck())
						.create(LootContextParamSets.GIFT);

				List<ItemStack> generated = table.getRandomItems(context);
				for (ItemStack drop : generated) {
					player.getInventory().placeItemBackInInventory(drop);
				}
				String langKey = generated.isEmpty() ? "botaniamisc.dudDiceRoll" : "botaniamisc.diceRoll";
				player.sendSystemMessage(Component.translatable(langKey, roll).withStyle(ChatFormatting.DARK_GREEN));

				stack.shrink(1);
				return InteractionResultHolder.consume(stack);
			}
		}

		return InteractionResultHolder.pass(stack);
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext tooltipContext, List<Component> tooltip, TooltipFlag flags) {
		super.appendHoverText(stack, tooltipContext, tooltip, flags);
		tooltip.add(Component.literal(""));
		TooltipHandler.addOnShift(tooltip, flags, () -> {
			String name = stack.getDescriptionId() + ".poem";
			for (int i = 0; i < 4; i++) {
				tooltip.add(Component.translatable(name + i).withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
			}
		});
	}

	public static Relic makeRelic(ItemStack stack) {
		return new RelicImpl(stack, null) {
			@Override
			public boolean shouldDamageWrongPlayer() {
				return false;
			}
		};
	}

	private boolean hasRelicAlready(Player player, int relicId) {
		if (relicId < 0 || relicId > 6 || !(player instanceof ServerPlayer mpPlayer)
				|| !BotaniaConfig.common().relicsEnabled()) {
			return true;
		}

		var stack = RELIC_STACKS.get().get(relicId);
		var relic = Relic.LOOKUP.find(stack);

		if (relic != null && relic.getAdvancement() != null) {
			return PlayerHelper.hasAdvancement(mpPlayer, relic.getAdvancement());
		}

		return false;
	}

}
