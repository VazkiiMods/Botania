/*
 * This class is distributed as part of the Botania Mod.
 * Get the Source Code in github:
 * https://github.com/Vazkii/Botania
 *
 * Botania is Open Source and distributed under the
 * Botania License: http://botaniamod.net/license.php
 */
package org.violetmoon.botania.common.impl.mana;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.Container;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;

import org.violetmoon.botania.api.BotaniaAPI;
import org.violetmoon.botania.api.item.capability.ManaDiscountArmor;
import org.violetmoon.botania.api.item.capability.ManaItem;
import org.violetmoon.botania.api.item.capability.ManaProficiencyArmor;
import org.violetmoon.botania.api.mana.ManaItemHandler;
import org.violetmoon.botania.xplat.XplatAbstractions;

import com.google.common.collect.Iterables;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;

public class ManaItemHandlerImpl implements ManaItemHandler {
	@Override
	public List<ItemStack> getManaItems(Player player) {
		if (player == null) {
			return Collections.emptyList();
		}

		List<ItemStack> toReturn = new ArrayList<>();

		for (ItemStack stackInSlot : Iterables.concat(player.getInventory().items, player.getInventory().offhand)) {
			if (!stackInSlot.isEmpty() && ManaItem.LOOKUP.find(stackInSlot) != null) {
				toReturn.add(stackInSlot);
			}
		}

		XplatAbstractions.INSTANCE.fireManaItemEvent(player, toReturn);
		return toReturn;
	}

	@Override
	public List<ItemStack> getManaAccesories(Player player) {
		if (player == null) {
			return Collections.emptyList();
		}

		Container acc = BotaniaAPI.instance().getAccessoriesInventory(player);

		List<ItemStack> toReturn = new ArrayList<>(acc.getContainerSize());

		for (int slot = 0; slot < acc.getContainerSize(); slot++) {
			ItemStack stackInSlot = acc.getItem(slot);

			if (!stackInSlot.isEmpty() && ManaItem.LOOKUP.find(stackInSlot) != null) {
				toReturn.add(stackInSlot);
			}
		}

		return toReturn;
	}

	@Override
	public int requestMana(ItemStack stack, Player player, int manaToGet, boolean remove) {
		if (stack.isEmpty()) {
			return 0;
		}

		List<ItemStack> items = getManaItems(player);
		List<ItemStack> acc = getManaAccesories(player);
		int manaReceived = 0;
		for (ItemStack stackInSlot : Iterables.concat(items, acc)) {
			if (stackInSlot == stack) {
				continue;
			}
			var manaItem = ManaItem.LOOKUP.find(stackInSlot);
			if (manaItem.canSendRequestedManaToItem(stack) && manaItem.getMana() > 0) {
				var requestor = ManaItem.LOOKUP.find(stack);
				if (requestor != null && requestor.refuseRequestedManaFromItem(stackInSlot)) {
					continue;
				}

				int mana = Math.min(manaToGet - manaReceived, manaItem.getMana());

				if (remove) {
					manaItem.addMana(-mana);
				}

				manaReceived += mana;

				if (manaReceived >= manaToGet) {
					break;
				}
			}
		}

		return manaReceived;
	}

	@Override
	public boolean requestManaExact(ItemStack stack, Player player, int manaToGet, boolean remove) {
		if (stack.isEmpty()) {
			return false;
		}

		List<ItemStack> items = getManaItems(player);
		List<ItemStack> acc = getManaAccesories(player);
		int manaReceived = 0;
		Object2IntMap<ManaItem> manaToRemove = new Object2IntOpenHashMap<>();
		for (ItemStack stackInSlot : Iterables.concat(items, acc)) {
			if (stackInSlot == stack) {
				continue;
			}
			var manaItemSlot = ManaItem.LOOKUP.find(stackInSlot);
			if (manaItemSlot.canSendRequestedManaToItem(stack)) {
				var manaItem = ManaItem.LOOKUP.find(stack);
				if (manaItem != null && manaItem.refuseRequestedManaFromItem(stackInSlot)) {
					continue;
				}

				int mana = Math.min(manaToGet - manaReceived, manaItemSlot.getMana());

				if (remove) {
					manaToRemove.put(manaItemSlot, mana);
				}

				manaReceived += mana;

				if (manaReceived >= manaToGet) {
					break;
				}
			}
		}

		if (manaReceived == manaToGet) {
			for (var e : manaToRemove.object2IntEntrySet()) {
				e.getKey().addMana(-e.getIntValue());
			}
			return true;
		}

		return false;
	}

	@Override
	public int dispatchMana(ItemStack stack, Player player, int manaToSend, boolean add) {
		if (stack.isEmpty()) {
			return 0;
		}

		List<ItemStack> items = getManaItems(player);
		List<ItemStack> acc = getManaAccesories(player);
		for (ItemStack stackInSlot : Iterables.concat(items, acc)) {
			if (stackInSlot == stack) {
				continue;
			}
			ManaItem manaItemSlot = ManaItem.LOOKUP.find(stackInSlot);
			if (manaItemSlot.acceptDispatchedManaFromItem(stack)) {
				var manaItem = ManaItem.LOOKUP.find(stack);
				if (manaItem != null && !manaItem.canSendRequestedManaToItem(stackInSlot)) {
					continue;
				}

				int received;
				if (manaItemSlot.getMana() + manaToSend <= manaItemSlot.getMaxMana()) {
					received = manaToSend;
				} else {
					received = manaToSend - (manaItemSlot.getMana() + manaToSend - manaItemSlot.getMaxMana());
				}

				if (add) {
					manaItemSlot.addMana(manaToSend);
				}

				return received;
			}
		}

		return 0;
	}

	@Override
	public boolean dispatchManaExact(ItemStack stack, Player player, int manaToSend, boolean add) {
		if (stack.isEmpty()) {
			return false;
		}

		List<ItemStack> items = getManaItems(player);
		List<ItemStack> acc = getManaAccesories(player);
		for (ItemStack stackInSlot : Iterables.concat(items, acc)) {
			if (stackInSlot == stack) {
				continue;
			}
			ManaItem manaItemSlot = ManaItem.LOOKUP.find(stackInSlot);
			if (manaItemSlot.getMana() + manaToSend <= manaItemSlot.getMaxMana() && manaItemSlot.acceptDispatchedManaFromItem(stack)) {
				var manaItem = ManaItem.LOOKUP.find(stack);
				if (manaItem != null && !manaItem.canSendRequestedManaToItem(stackInSlot)) {
					continue;
				}

				if (add) {
					manaItemSlot.addMana(manaToSend);
				}

				return true;
			}
		}

		return false;
	}

	private int discountManaForTool(ItemStack stack, Player player, int inCost) {
		float multiplier = Math.max(0F, 1F - getFullDiscountForTools(player, stack));
		return (int) (inCost * multiplier);
	}

	@Override
	public int requestManaForTool(ItemStack stack, Player player, int manaToGet, boolean remove) {
		int cost = discountManaForTool(stack, player, manaToGet);
		return requestMana(stack, player, cost, remove);
	}

	@Override
	public boolean requestManaExactForTool(ItemStack stack, Player player, int manaToGet, boolean remove) {
		int cost = discountManaForTool(stack, player, manaToGet);
		return requestManaExact(stack, player, cost, remove);
	}

	@Override
	public int getInvocationCountForTool(ItemStack stack, Player player, int manaToGet) {
		if (stack.isEmpty()) {
			return 0;
		}

		int cost = discountManaForTool(stack, player, manaToGet);
		int invocations = 0;

		List<ItemStack> items = getManaItems(player);
		List<ItemStack> acc = getManaAccesories(player);
		for (ItemStack stackInSlot : Iterables.concat(items, acc)) {
			if (stackInSlot == stack) {
				continue;
			}
			ManaItem manaItemSlot = ManaItem.LOOKUP.find(stackInSlot);
			int availableMana = manaItemSlot.getMana();
			if (manaItemSlot.canSendRequestedManaToItem(stack) && availableMana > cost) {
				var manaItem = ManaItem.LOOKUP.find(stack);
				if (manaItem != null && !manaItem.acceptDispatchedManaFromItem(stackInSlot)) {
					continue;
				}

				invocations += availableMana / cost;
			}
		}

		return invocations;
	}

	@Override
	public float getFullDiscountForTools(Player player, ItemStack tool) {
		float discount = 0F;
		for (int i = 0; i < player.getInventory().armor.size(); i++) {
			ItemStack armor = player.getInventory().armor.get(i);
			ManaDiscountArmor discountArmor = ManaDiscountArmor.LOOKUP.find(armor);
			if (discountArmor != null) {
				discount += discountArmor.getDiscount(armor, i, player, tool);
			}
		}

		int unbreaking = EnchantmentHelper.getItemEnchantmentLevel(player.level().holderLookup(Registries.ENCHANTMENT).getOrThrow(Enchantments.UNBREAKING), tool);
		discount += unbreaking * 0.05F;
		discount = XplatAbstractions.INSTANCE.fireManaDiscountEvent(player, discount, tool);

		return discount;
	}

	@Override
	public boolean hasProficiency(Player player, ItemStack manaItem) {
		return XplatAbstractions.INSTANCE.fireManaProficiencyEvent(player, manaItem, isProficient(player, manaItem));
	}

	private static boolean isProficient(Player player, ItemStack manaItem) {
		for (EquipmentSlot e : EquipmentSlot.values()) {
			if (e.getType() != EquipmentSlot.Type.HUMANOID_ARMOR) {
				continue;
			}
			ItemStack stack = player.getItemBySlot(e);
			if (!stack.isEmpty()) {
				ManaProficiencyArmor armor = ManaProficiencyArmor.LOOKUP.find(stack);
				if (armor != null && armor.shouldGiveProficiency(stack, e, player, manaItem)) {
					return true;
				}
			}
		}
		return false;
	}
}
