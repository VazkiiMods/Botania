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
import java.util.List;
import java.util.NoSuchElementException;

import net.minecraft.core.BlockPos;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import org.violetmoon.botania.api.corporea.CorporeaRequest;
import org.violetmoon.botania.api.corporea.CorporeaSpark;

import com.google.common.collect.ImmutableList;
import it.unimi.dsi.fastutil.ints.IntReferencePair;

public class VanillaCorporeaNode extends AbstractCorporeaNode {

	protected final Container inv;

	public VanillaCorporeaNode(Level world, BlockPos pos, CorporeaSpark spark, Container inv) {
		super(world, pos, spark);
		this.inv = inv;
	}

	@Override
	public List<ItemStack> countItems(CorporeaRequest request) {
		return iterateOverSlots(request, false);
	}

	@Override
	public List<ItemStack> extractItems(CorporeaRequest request) {
		return iterateOverSlots(request, true);
	}

	protected Iterable<IntReferencePair<ItemStack>> getContainerIterable() {
		return () -> new Iterator<>() {
			final int numSlots = inv.getContainerSize();
			int slot = 0;

			@Override
			public boolean hasNext() {
				return slot < numSlots;
			}

			@Override
			public IntReferencePair<ItemStack> next() {
				if (slot >= numSlots) {
					throw new NoSuchElementException();
				}

				IntReferencePair<ItemStack> result = IntReferencePair.of(slot, inv.getItem(slot));
				slot++;
				return result;
			}
		};
	}

	protected List<ItemStack> iterateOverSlots(CorporeaRequest request, boolean doit) {
		ImmutableList.Builder<ItemStack> builder = ImmutableList.builder();

		for (IntReferencePair<ItemStack> slotRef : getContainerIterable()) {
			ItemStack stack = slotRef.second();
			if (!request.getMatcher().test(stack)) {
				continue;
			}
			request.trackFound(stack.getCount());

			int rem = Math.min(stack.getCount(), request.getStillNeeded() == -1 ? stack.getCount() : request.getStillNeeded());
			if (rem <= 0) {
				continue;
			}
			request.trackSatisfied(rem);

			ItemStack copy = stack.copyWithCount(rem);
			if (doit) {
				if (getSpark().isCreative()) {
					builder.add(copy);
				} else {
					builder.addAll(breakDownBigStack(inv.removeItem(slotRef.firstInt(), rem)));
					inv.setChanged();
				}
				getSpark().onItemExtracted(copy);
				request.trackExtracted(rem);
			} else {
				builder.add(copy);
			}
		}

		return builder.build();
	}
}
