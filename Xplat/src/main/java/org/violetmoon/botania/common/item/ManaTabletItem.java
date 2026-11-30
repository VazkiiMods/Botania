/*
 * This class is distributed as part of the Botania Mod.
 * Get the Source Code in github:
 * https://github.com/Vazkii/Botania
 *
 * Botania is Open Source and distributed under the
 * Botania License: http://botaniamod.net/license.php
 */
package org.violetmoon.botania.common.item;

import java.util.List;
import java.util.Optional;

import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Unit;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;

import org.violetmoon.botania.api.item.capability.ManaItem;
import org.violetmoon.botania.api.mana.ManaBarTooltip;
import org.violetmoon.botania.common.annotations.SoftImplement;
import org.violetmoon.botania.common.component.BotaniaDataComponents;
import org.violetmoon.botania.common.helper.DataComponentHelper;
import org.violetmoon.botania.common.impl.mana.DefaultManaItemImpl;

public class ManaTabletItem extends Item implements CustomCreativeTabContents {

	public static final int DEFAULT_MAX_MANA = 500000;

	public ManaTabletItem(Properties props) {
		super(props);
	}

	@Override
	public void addToCreativeTab(Item me, CreativeModeTab.Output output) {
		output.accept(me);

		// TODO: maybe use DataComponentPatch
		ItemStack fullPower = new ItemStack(me);
		setMana(fullPower, DEFAULT_MAX_MANA);
		output.accept(fullPower);

		ItemStack creative = new ItemStack(me);
		setMana(creative, DEFAULT_MAX_MANA);
		setStackCreative(creative);
		output.accept(creative);
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> stacks, TooltipFlag flags) {
		if (isStackCreative(stack)) {
			stacks.add(Component.translatable("botaniamisc.creative").withStyle(ChatFormatting.GRAY));
		}
	}

	@Override
	public Optional<TooltipComponent> getTooltipImage(ItemStack stack) {
		return Optional.of(ManaBarTooltip.fromManaItem(stack));
	}

	protected static void setMana(ItemStack stack, int mana) {
		DataComponentHelper.setIntNonZero(stack, BotaniaDataComponents.MANA, mana);
	}

	public static void setStackCreative(ItemStack stack) {
		stack.set(BotaniaDataComponents.CREATIVE_MANA, Unit.INSTANCE);
		stack.set(DataComponents.RARITY, Rarity.EPIC);
		stack.remove(BotaniaDataComponents.CAN_ACCEPT_MANA_FROM_ITEMS);
	}

	public static boolean isStackCreative(ItemStack stack) {
		return stack.has(BotaniaDataComponents.CREATIVE_MANA);
	}

	@Override
	public boolean isBarVisible(ItemStack stack) {
		return ManaItem.LOOKUP.find(stack) != null;
	}

	@Override
	public int getBarWidth(ItemStack stack) {
		return DefaultManaItemImpl.getManaItemBarWidth(stack);
	}

	@Override
	public int getBarColor(ItemStack stack) {
		return DefaultManaItemImpl.getManaItemBarColor(stack);
	}

	@SoftImplement("IItemExtension")
	public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
		return slotChanged;
	}

	@SoftImplement("FabricItem")
	public boolean allowComponentsUpdateAnimation(Player player, InteractionHand hand, ItemStack oldStack, ItemStack newStack) {
		return false;
	}
}
