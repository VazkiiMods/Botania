/*
 * This class is distributed as part of the Botania Mod.
 * Get the Source Code in github:
 * https://github.com/Vazkii/Botania
 *
 * Botania is Open Source and distributed under the
 * Botania License: http://botaniamod.net/license.php
 */
package org.violetmoon.botania.common.impl.corporea;

import java.util.Iterator;
import java.util.NoSuchElementException;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import org.violetmoon.botania.api.corporea.CorporeaSpark;

import it.unimi.dsi.fastutil.ints.IntReferencePair;

public class SidedVanillaCorporeaNode extends VanillaCorporeaNode {
	private final Direction side;

	public SidedVanillaCorporeaNode(Level world, BlockPos pos, CorporeaSpark spark, WorldlyContainer inv, Direction side) {
		super(world, pos, spark, inv);
		this.side = side;
	}

	@Override
	protected Iterable<IntReferencePair<ItemStack>> getContainerIterable() {
		WorldlyContainer worldlyContainer = (WorldlyContainer) inv;

		return () -> new Iterator<>() {
			final int[] slots = worldlyContainer.getSlotsForFace(side);
			int index = 0;

			{
				// find initial valid slot
				skipInvalidSlots();
			}

			private void skipInvalidSlots() {
				while (index < slots.length) {
					ItemStack stack = inv.getItem(slots[index]);
					if (worldlyContainer.canTakeItemThroughFace(index, stack, side)) {
						break;
					}

					index++;
				}
			}

			@Override
			public boolean hasNext() {
				return index < slots.length;
			}

			@Override
			public IntReferencePair<ItemStack> next() {
				if (index >= slots.length) {
					throw new NoSuchElementException();
				}

				int slot = slots[index++];
				skipInvalidSlots();
				return IntReferencePair.of(slot, inv.getItem(slot));
			}
		};
	}
}
