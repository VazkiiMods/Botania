/*
 * This class is distributed as part of the Botania Mod.
 * Get the Source Code in github:
 * https://github.com/Vazkii/Botania
 *
 * Botania is Open Source and distributed under the
 * Botania License: http://botaniamod.net/license.php
 */
package org.violetmoon.botania.api.block.state;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

import org.violetmoon.botania.api.block.state.enums.AlfheimPortalState;
import org.violetmoon.botania.api.block.state.enums.AnimalMode;
import org.violetmoon.botania.api.block.state.enums.CraftyCratePattern;
import org.violetmoon.botania.api.block.state.enums.HopperhockFilterType;
import org.violetmoon.botania.api.block.state.enums.ManastarState;
import org.violetmoon.botania.api.block.state.enums.RannuncarpusMode;
import org.violetmoon.botania.api.block.state.enums.TerraPlateState;
import org.violetmoon.botania.api.block.state.enums.TorchMode;

/**
 * Holds all Botania block state properties. Use these to set botania blockstates
 */
public final class BotaniaStateProperties {

	// AlfheimPortalBlock
	public static final EnumProperty<AlfheimPortalState> ALFPORTAL_STATE = EnumProperty.create("state", AlfheimPortalState.class);

	// ManaEnchanterBlock
	public static final EnumProperty<Direction.Axis> ENCHANTER_DIRECTION = EnumProperty.create("facing", Direction.Axis.class, a -> a != Direction.Axis.Y);

	// CraftyCrateBlock
	public static final EnumProperty<CraftyCratePattern> CRATE_PATTERN = EnumProperty.create("pattern", CraftyCratePattern.class);

	// ManaPrismBlock
	public static final BooleanProperty HAS_LENS = BooleanProperty.create("has_lens");

	// ManaSpreaderBlock
	public static final BooleanProperty HAS_SCAFFOLDING = BooleanProperty.create("has_scaffolding");

	// LifeImbuerBlock, ManaPumpBlock, Hourglass
	public static final BooleanProperty ACTIVE = BooleanProperty.create("active");
	public static final BooleanProperty FLIPPED = BooleanProperty.create("flipped");

	// SpreaderTurntableBlock
	public static final BooleanProperty BACKWARDS = BooleanProperty.create("backwards");
	public static final IntegerProperty SPEED = IntegerProperty.create("speed", 1, 6);

	// ManaPoolBlock
	public static final BooleanProperty OUTPUTTING = BooleanProperty.create("outputting");

	// TerrestrialAgglomerationPlateBlock
	public static final EnumProperty<TerraPlateState> TERRA_PLATE_STATE = EnumProperty.create("state", TerraPlateState.class);

	// Corporea Retainer
	public static final BooleanProperty RETAIN_MISSING = BooleanProperty.create("retain_missing");

	// Corporea Crystal Cube
	public static final BooleanProperty HIDDEN = BooleanProperty.create("hidden");

	// various flowers
	public static final BooleanProperty DIMMED = BooleanProperty.create("dimmed");
	public static final BooleanProperty GENERATING = BooleanProperty.create("generating");
	public static final BooleanProperty ON_COOLDOWN = BooleanProperty.create("on_cooldown");
	public static final EnumProperty<ManastarState> MANASTAR_STATE = EnumProperty.create("state", ManastarState.class);
	public static final EnumProperty<HopperhockFilterType> HOPPERHOCK_FILTER = EnumProperty.create("filter_type", HopperhockFilterType.class);
	public static final EnumProperty<RannuncarpusMode> RANNUNCARPUS_MODE = EnumProperty.create("mode", RannuncarpusMode.class);

	// Pollidisiac and Eye of the Ancients
	public static final EnumProperty<AnimalMode> ANIMAL_MODE = EnumProperty.create("mode", AnimalMode.class);

	// Animated Torch
	public static final EnumProperty<TorchMode> TORCH_MODE = EnumProperty.create("mode", TorchMode.class);

	private BotaniaStateProperties() {}

}
