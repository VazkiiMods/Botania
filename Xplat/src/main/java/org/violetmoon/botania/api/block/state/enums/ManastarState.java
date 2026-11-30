/*
 * This class is distributed as part of the Botania Mod.
 * Get the Source Code in github:
 * https://github.com/Vazkii/Botania
 *
 * Botania is Open Source and distributed under the
 * Botania License: http://botaniamod.net/license.php
 */

package org.violetmoon.botania.api.block.state.enums;

import net.minecraft.util.StringRepresentable;

public enum ManastarState implements StringRepresentable {
	NEUTRAL("neutral"),
	DECREASING("decreasing"),
	INCREASING("increasing");

	private final String state;

	ManastarState(String state) {
		this.state = state;
	}

	@Override
	public String getSerializedName() {
		return state;
	}
}
