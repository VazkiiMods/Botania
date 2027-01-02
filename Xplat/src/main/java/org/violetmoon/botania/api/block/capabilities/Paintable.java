/*
 * This class is distributed as part of the Botania Mod.
 * Get the Source Code in github:
 * https://github.com/Vazkii/Botania
 *
 * Botania is Open Source and distributed under the
 * Botania License: http://botaniamod.net/license.php
 */

package org.violetmoon.botania.api.block.capabilities;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Supplier;

import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.Level;

import org.violetmoon.botania.api.capability.BlockApiWithContext;
import org.violetmoon.botania.api.capability.EntityApiNoContext;
import org.violetmoon.botania.api.internal.ManaBurst;
import org.violetmoon.botania.common.helper.ColorHelper;

import com.google.common.base.Suppliers;
import org.jetbrains.annotations.Nullable;

import static org.violetmoon.botania.api.BotaniaAPI.botaniaRL;

/**
 * A block or entity with this capability can be painted a different color by the Paintslinger Lens.
 */
public interface Paintable {

	ResourceLocation ID = botaniaRL("paintable");
	BlockApiWithContext<Paintable, Direction> BLOCK_LOOKUP = new BlockApiWithContext<>(ID, Paintable.class, Direction.class);
	EntityApiNoContext<Paintable> ENTITY_LOOKUP = new EntityApiNoContext<>(ID, Paintable.class);

	Supplier<Integer> NUM_DYE_COLORS = Suppliers.memoize(() -> (int) ColorHelper.supportedColors().count());

	/**
	 * Let a mana burst apply the specified color.
	 *
	 * @param intendedColors The intended color(s) to apply. A rainbow lens will provide a list of all colors, while any
	 *                       other dyed lens will provide only one color. <em>This list can be empty for undyed
	 *                       Paintslinger lenses!</em>
	 * @param manaBurst      The mana burst applying the color. Use this to test for available mana amount or the
	 *                       presence of
	 *                       other lens effects.
	 * @return <code>true</code> if the mana burst should stop here, or <code>false</code> to let it continue. If the
	 *         burst is supposed to continue and has caused changes, the appropriate amount of mana needs to be
	 *         subtracted from it. (Block capabilities will usually always want to return <code>true</code> here.)
	 */
	boolean applyColor(List<DyeColor> intendedColors, ManaBurst manaBurst);

	static DyeColor getColorToApply(List<DyeColor> possibleColors, Level level) {
		return possibleColors.get(level.getRandom().nextInt(possibleColors.size()));
	}

	static List<DyeColor> narrowDownList(List<DyeColor> suggestedColors, Set<@Nullable DyeColor> supportedColors) {
		if (suggestedColors.isEmpty() || suggestedColors.size() == 1 && !supportedColors.contains(suggestedColors.getFirst())) {
			return List.of();
		}

		// size-based heuristic: if both collections contain all colors (or look like they do), it's probably fine
		if (suggestedColors.size() == NUM_DYE_COLORS.get() && supportedColors.size() == NUM_DYE_COLORS.get()) {
			return suggestedColors;
		}

		var filteredColors = new ArrayList<>(suggestedColors);
		filteredColors.removeIf(color -> !supportedColors.contains(color));
		return filteredColors;
	}
}
