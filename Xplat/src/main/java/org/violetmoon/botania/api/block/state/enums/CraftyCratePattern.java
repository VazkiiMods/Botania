/*
 * This class is distributed as part of the Botania Mod.
 * Get the Source Code in github:
 * https://github.com/Vazkii/Botania
 *
 * Botania is Open Source and distributed under the
 * Botania License: http://botaniamod.net/license.php
 */
package org.violetmoon.botania.api.block.state.enums;

import java.util.List;
import java.util.Locale;

import net.minecraft.util.StringRepresentable;

import com.google.common.base.Preconditions;
import com.google.common.collect.ImmutableList;

public enum CraftyCratePattern implements StringRepresentable {
	NONE(true, true, true,
			true, true, true,
			true, true, true),
	CRAFTY_1_1(true, false, false,
			false, false, false,
			false, false, false),
	CRAFTY_2_2(true, true, false,
			true, true, false,
			false, false, false),
	CRAFTY_1_2(true, false, false,
			true, false, false,
			false, false, false),
	CRAFTY_2_1(true, true, false,
			false, false, false,
			false, false, false),
	CRAFTY_1_3(true, false, false,
			true, false, false,
			true, false, false),
	CRAFTY_3_1(true, true, true,
			false, false, false,
			false, false, false),
	CRAFTY_2_3(true, true, false,
			true, true, false,
			true, true, false),
	CRAFTY_3_2(true, true, true,
			true, true, true,
			false, false, false),
	CRAFTY_DONUT(true, true, true,
			true, false, true,
			true, true, true);

	public final List<Boolean> openSlots;

	CraftyCratePattern(Boolean... pattern) {
		this.openSlots = ImmutableList.copyOf(pattern);
		Preconditions.checkArgument(this.openSlots.size() == 9, "Malformed pattern");
	}

	@Override
	public String getSerializedName() {
		return name().toLowerCase(Locale.ROOT);
	}
}
