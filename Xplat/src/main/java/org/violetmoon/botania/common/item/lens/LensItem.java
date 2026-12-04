/*
 * This class is distributed as part of the Botania Mod.
 * Get the Source Code in github:
 * https://github.com/Vazkii/Botania
 *
 * Botania is Open Source and distributed under the
 * Botania License: http://botaniamod.net/license.php
 */
package org.violetmoon.botania.common.item.lens;

import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextColor;
import net.minecraft.util.Mth;
import net.minecraft.util.Unit;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;

import org.violetmoon.botania.api.internal.ManaBurst;
import org.violetmoon.botania.api.mana.BasicLensItem;
import org.violetmoon.botania.api.mana.BurstProperties;
import org.violetmoon.botania.api.mana.CompositableLensItem;
import org.violetmoon.botania.api.mana.ControlLensItem;
import org.violetmoon.botania.api.mana.ManaReceiver;
import org.violetmoon.botania.api.mana.ManaSpreader;
import org.violetmoon.botania.api.mana.TinyPlanetExempt;
import org.violetmoon.botania.common.component.BotaniaDataComponents;
import org.violetmoon.botania.common.helper.DataComponentHelper;
import org.violetmoon.botania.common.item.BotaniaItems;

import org.jetbrains.annotations.Nullable;
import org.jetbrains.annotations.UnknownNullability;

public class LensItem extends Item implements ControlLensItem, CompositableLensItem, TinyPlanetExempt {
	public static final int PROP_NONE = 0,
			PROP_POWER = 1,
			PROP_ORIENTATION = 1 << 1,
			PROP_TOUCH = 1 << 2,
			PROP_INTERACTION = 1 << 3,
			PROP_DAMAGE = 1 << 4,
			PROP_CONTROL = 1 << 5;

	private static final String TAG_COLOR = "color";
	private static final String TAG_COMPOSITE_LENS = "compositeLens";

	private final Lens lens;
	private final int props;

	public LensItem(Item.Properties builder, Lens lens, int props) {
		super(builder);
		this.lens = lens;
		this.props = props;
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> stacks, TooltipFlag flags) {
		boolean isRainbow = isLensRainbow(stack);
		DyeColor lensColor = getLensColor(stack);
		if (isRainbow || lensColor != null) {

			var colorName = Component.translatable(isRainbow ? "botania.color.rainbow" : "color.minecraft." + lensColor.getName());
			TextColor realColor = TextColor.fromRgb(getLensColor(stack, null));
			stacks.add(Component.translatable("botaniamisc.color", colorName).withStyle(s -> s.withColor(realColor)));
		}

		if (lens instanceof StormLens) {
			stacks.add(Component.translatable("botaniamisc.creative").withStyle(ChatFormatting.GRAY));
		}
	}

	@Override
	public Component getName(ItemStack stack) {
		ItemStack compositeLens = getCompositeLens(stack);
		if (compositeLens.isEmpty()) {
			return super.getName(stack);
		}
		String shortKeyA = stack.getDescriptionId() + ".short";
		String shortKeyB = compositeLens.getDescriptionId() + ".short";
		return Component.translatable("item.botania.composite_lens", Component.translatable(shortKeyA), Component.translatable(shortKeyB));
	}

	@Override
	public void apply(ItemStack stack, BurstProperties props, Level level) {
		if (isLensTinted(stack)) {
			props.color = getLensColor(stack, level);
		}

		getLens(stack).apply(stack, props);

		ItemStack compositeLens = getCompositeLens(stack);
		if (!compositeLens.isEmpty() && compositeLens.getItem() instanceof BasicLensItem basicLensItem) {
			basicLensItem.apply(compositeLens, props, level);
		}
	}

	@Override
	public boolean collideBurst(ManaBurst burst, HitResult pos, boolean isManaBlock, boolean shouldKill, ItemStack stack) {
		shouldKill = getLens(stack).collideBurst(burst, pos, isManaBlock, shouldKill, stack);

		ItemStack compositeLens = getCompositeLens(stack);
		if (!compositeLens.isEmpty() && compositeLens.getItem() instanceof BasicLensItem basicLensItem) {
			shouldKill = basicLensItem.collideBurst(burst, pos, isManaBlock, shouldKill, compositeLens);
		}

		return shouldKill;
	}

	@Override
	public void updateBurst(ManaBurst burst, ItemStack stack) {
		if (isLensRainbow(stack) && burst.entity().level().isClientSide()) {
			burst.setColor(getLensColor(stack, burst.entity().level()));
		}

		getLens(stack).updateBurst(burst, stack);

		ItemStack compositeLens = getCompositeLens(stack);
		if (!compositeLens.isEmpty() && compositeLens.getItem() instanceof BasicLensItem basicLensItem) {
			basicLensItem.updateBurst(burst, compositeLens);
		}
	}

	@Override
	public int getLensColor(ItemStack stack, @UnknownNullability Level level) {
		if (isLensRainbow(stack)) {
			//noinspection IntegerDivisionInFloatingPointContext
			return Mth.hsvToRgb(
					(level == null
							? System.currentTimeMillis() / 40
							: level.getGameTime() * 2) % 360 / 360F,
					1,
					1);
		}

		DyeColor lensColor = getLensColor(stack);

		return lensColor != null ? lensColor.getTextureDiffuseColor() : 0xFFFFFF;
	}

	public static boolean isLensTinted(ItemStack stack) {
		return stack.has(BotaniaDataComponents.LENS_TINT) || isLensRainbow(stack);
	}

	@Nullable
	public static DyeColor getLensColor(ItemStack stack) {
		return stack.get(BotaniaDataComponents.LENS_TINT);
	}

	public static boolean isLensRainbow(ItemStack stack) {
		return stack.has(BotaniaDataComponents.LENS_RAINBOW_TINT);
	}

	public static void setLensColor(ItemStack stack, DyeColor color) {
		stack.remove(BotaniaDataComponents.LENS_RAINBOW_TINT);
		stack.set(BotaniaDataComponents.LENS_TINT, color);
	}

	public static void setLensRainbow(ItemStack stack) {
		stack.remove(BotaniaDataComponents.LENS_TINT);
		stack.set(BotaniaDataComponents.LENS_RAINBOW_TINT, Unit.INSTANCE);
	}

	@Override
	public boolean doParticles(ManaBurst burst, ItemStack stack) {
		return true;
	}

	public static boolean isDisallowed(ItemStack lens1, ItemStack lens2) {
		CompositableLensItem item1 = (CompositableLensItem) lens1.getItem();
		CompositableLensItem item2 = (CompositableLensItem) lens2.getItem();
		return (item1.getProps(lens1) & item2.getProps(lens2)) != 0;
	}

	public static Lens getLens(ItemStack stack) {
		if (stack.getItem() instanceof LensItem lens) {
			return lens.lens;
		} else {
			return new Lens();
		}
	}

	@Override
	public boolean canCombineLenses(ItemStack sourceLens, ItemStack compositeLens) {
		CompositableLensItem sourceItem = (CompositableLensItem) sourceLens.getItem();
		CompositableLensItem compositeItem = (CompositableLensItem) compositeLens.getItem();
		if (sourceItem == compositeItem) {
			return false;
		}

		if (!sourceItem.isCombinable(sourceLens) || !compositeItem.isCombinable(compositeLens)) {
			return false;
		}

		return !isDisallowed(sourceLens, compositeLens);
	}

	@Override
	public ItemStack getCompositeLens(ItemStack stack) {
		return DataComponentHelper.getSingleItem(stack, BotaniaDataComponents.ATTACHED_LENS);
	}

	@Override
	public ItemStack setCompositeLens(ItemStack sourceLens, ItemStack compositeLens) {
		DataComponentHelper.setNonEmpty(sourceLens, BotaniaDataComponents.ATTACHED_LENS, compositeLens);
		return sourceLens;
	}

	@Override
	public int getManaToTransfer(ManaBurst burst, ItemStack stack, ManaReceiver receiver) {
		return getLens(stack).getManaToTransfer(burst, stack, receiver);
	}

	@Override
	public boolean shouldPull(ItemStack stack) {
		return !stack.is(BotaniaItems.STORM_LENS);
	}

	@Override
	public boolean isControlLens(ItemStack stack) {
		return (getProps(stack) & PROP_CONTROL) != 0;
	}

	@Override
	public boolean allowBurstShooting(ItemStack stack, ManaSpreader spreader, boolean redstone) {
		return getLens(stack).allowBurstShooting(stack, spreader, redstone);
	}

	@Override
	public void onControlledSpreaderTick(ItemStack stack, ManaSpreader spreader, boolean redstone) {
		getLens(stack).onControlledSpreaderTick(stack, spreader, redstone);
	}

	@Override
	public void onControlledSpreaderPulse(ItemStack stack, ManaSpreader spreader) {
		getLens(stack).onControlledSpreaderPulse(stack, spreader);
	}

	@Override
	public int getProps(ItemStack stack) {
		return props;
	}

	@Override
	public boolean isCombinable(ItemStack stack) {
		return !stack.is(BotaniaItems.MANA_LENS);
	}

}
