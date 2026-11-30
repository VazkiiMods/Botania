/*
 * This class is distributed as part of the Botania Mod.
 * Get the Source Code in github:
 * https://github.com/Vazkii/Botania
 *
 * Botania is Open Source and distributed under the
 * Botania License: http://botaniamod.net/license.php
 */

package org.violetmoon.botania.mixin;

import net.minecraft.core.NonNullList;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;

import org.violetmoon.botania.api.item.capability.BlockProvider;
import org.violetmoon.botania.common.lib.BotaniaTags;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Inventory.class)
public class InventoryMixin {
	@Shadow
	@Final
	public Player player;

	@Shadow
	@Final
	public NonNullList<ItemStack> items;

	/**
	 * Also look for block providers when picking a block, if the actual block item could not be found.
	 */
	@Inject(method = "findSlotMatchingItem", at = @At("RETURN"), cancellable = true)
	private void findBlockProviderItem(ItemStack searchStack, CallbackInfoReturnable<Integer> cir) {
		if (this.player.hasInfiniteMaterials() || cir.getReturnValue() != -1
				|| !(searchStack.getItem() instanceof BlockItem blockItem)) {
			// skip when in creative mode, when an exact match was already found, or when not looking for a block item
			return;
		}

		Block block = blockItem.getBlock();
		for (int i = 0; i < this.items.size(); ++i) {
			ItemStack invStack = this.items.get(i);
			if (!invStack.is(BotaniaTags.Items.PICKABLE_BLOCK_PROVIDER)) {
				continue;
			}
			var provider = BlockProvider.LOOKUP.find(invStack, this.player);
			if (provider != null && provider.provideBlock(block, false)) {
				cir.setReturnValue(i);
				return;
			}
		}
	}
}
