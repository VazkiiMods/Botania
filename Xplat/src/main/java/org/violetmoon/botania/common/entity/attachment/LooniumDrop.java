/*
 * This class is distributed as part of the Botania Mod.
 * Get the Source Code in github:
 * https://github.com/Vazkii/Botania
 *
 * Botania is Open Source and distributed under the
 * Botania License: http://botaniamod.net/license.php
 */

package org.violetmoon.botania.common.entity.attachment;

import com.mojang.serialization.Codec;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import org.violetmoon.botania.api.attachment.DataHolderId;

import java.util.Objects;

import static org.violetmoon.botania.api.BotaniaAPI.botaniaRL;

/**
 * Attached to mobs when spawned by Loonium. Overrides the mob's loot table with a single (potentially empty) drop.
 */
public record LooniumDrop(ItemStack stack) {
	public static final Codec<LooniumDrop> CODEC = ItemStack.CODEC.xmap(LooniumDrop::new, LooniumDrop::stack);
	public static final ResourceLocation ID = botaniaRL("loonium_drop");
	public static final DataHolderId<LooniumDrop> HOLDER = new DataHolderId<>(ID, CODEC);

	@Override
	public boolean equals(Object obj) {
		if (!(obj instanceof LooniumDrop(ItemStack otherItem))) {
			return false;
		}
		return ItemStack.matches(stack, otherItem);
	}

	@Override
	public int hashCode() {
		return Objects.hash(Item.getId(stack.getItem()), stack.getCount(), stack.getComponentsPatch());
	}
}
