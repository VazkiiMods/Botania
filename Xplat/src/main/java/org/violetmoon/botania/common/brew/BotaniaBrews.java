/*
 * This class is distributed as part of the Botania Mod.
 * Get the Source Code in github:
 * https://github.com/Vazkii/Botania
 *
 * Botania is Open Source and distributed under the
 * Botania License: http://botaniamod.net/license.php
 */
package org.violetmoon.botania.common.brew;

import java.util.Arrays;
import java.util.function.BiConsumer;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.alchemy.PotionContents;

import org.violetmoon.botania.api.brew.Brew;
import org.violetmoon.botania.common.lib.LibBrewNames;

import static org.violetmoon.botania.api.BotaniaAPI.botaniaRL;

public class BotaniaBrews {

	public static final Brew FALLBACK = make(0).setNotBloodPendantInfusable().setNotIncenseInfusable();
	public static final Brew FLEETFEET = make(4000, new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 1800, 1));
	public static final Brew VIGOR = make(4000, new MobEffectInstance(MobEffects.DAMAGE_BOOST, 1800, 1));
	public static final Brew ADRENALINE = make(4000, new MobEffectInstance(MobEffects.DIG_SPEED, 1800, 1));
	public static final Brew MENDING = make(6000, new MobEffectInstance(MobEffects.HEAL, 1, 1));
	public static final Brew UPSURGING = make(4000, new MobEffectInstance(MobEffects.JUMP, 1800, 1));
	public static final Brew REVITALIZATION = make(7000, new MobEffectInstance(MobEffects.REGENERATION, 500, 1));
	public static final Brew RESTORATION = make(9000, new MobEffectInstance(MobEffects.REGENERATION, 2400, 0));
	public static final Brew FORTITUDE = make(4000, new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 1800, 1));
	public static final Brew MAGMASKIN = make(4000, new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 9600, 0));
	public static final Brew GILLS = make(4000, new MobEffectInstance(MobEffects.WATER_BREATHING, 9600, 0));
	public static final Brew CLOAKING = make(8000, new MobEffectInstance(MobEffects.INVISIBILITY, 9600, 0)).setNotBloodPendantInfusable();
	public static final Brew OWLSIGHT = make(4000, new MobEffectInstance(MobEffects.NIGHT_VISION, 9600, 0));
	public static final Brew SHIELDING = new Brew(0xE7CC5E, 7000, new MobEffectInstance(MobEffects.ABSORPTION, 1800, 3)).setNotBloodPendantInfusable().setNotIncenseInfusable();
	public static final Brew FEATHER_FEET = make(6000, new MobEffectInstance(MobEffects.SLOW_FALLING, 1800, 0));

	public static final Brew MARINE_ALLURE = make(2000, new MobEffectInstance(BotaniaMobEffects.ALLURE, 4800, 0));
	public static final Brew CROSSED_SOULS = make(10000, new MobEffectInstance(BotaniaMobEffects.SOUL_CROSS, 1800, 0));
	public static final Brew VANITYS_EMPTINESS = make(30000, new MobEffectInstance(BotaniaMobEffects.EMPTINESS, 7200, 0));
	public static final Brew CRIMSON_SHADE = make(20000, new MobEffectInstance(BotaniaMobEffects.BLOODTHIRST, 7200, 0));
	public static final Brew OVERLOAD = new Brew(0x47453d, 12000, new MobEffectInstance(MobEffects.DAMAGE_BOOST, 1800, 3), new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 1800, 2), new MobEffectInstance(MobEffects.WEAKNESS, 3600, 1), new MobEffectInstance(MobEffects.HUNGER, 200, 2));
	public static final Brew ABSOLUTION = make(4000, new MobEffectInstance(BotaniaMobEffects.ABSOLUTION, 0, 0));

	public static void submitRegistrations(BiConsumer<Brew, ResourceLocation> r) {
		r.accept(FALLBACK, Brew.DEFAULT_ID);
		r.accept(FLEETFEET, botaniaRL(LibBrewNames.FLEETFEET));
		r.accept(VIGOR, botaniaRL(LibBrewNames.VIGOR));
		r.accept(ADRENALINE, botaniaRL(LibBrewNames.ADRENALINE));
		r.accept(MENDING, botaniaRL(LibBrewNames.MENDING));
		r.accept(UPSURGING, botaniaRL(LibBrewNames.UPSURGING));
		r.accept(REVITALIZATION, botaniaRL(LibBrewNames.REVITALIZATION));
		r.accept(RESTORATION, botaniaRL(LibBrewNames.RESTORATION));
		r.accept(FORTITUDE, botaniaRL(LibBrewNames.FORTITUDE));
		r.accept(MAGMASKIN, botaniaRL(LibBrewNames.MAGMASKIN));
		r.accept(GILLS, botaniaRL(LibBrewNames.GILLS));
		r.accept(CLOAKING, botaniaRL(LibBrewNames.CLOAKING));
		r.accept(OWLSIGHT, botaniaRL(LibBrewNames.OWLSIGHT));
		r.accept(SHIELDING, botaniaRL(LibBrewNames.SHIELDING));
		r.accept(OVERLOAD, botaniaRL(LibBrewNames.OVERLOAD));
		r.accept(CROSSED_SOULS, botaniaRL(LibBrewNames.CROSSED_SOULS));
		r.accept(FEATHER_FEET, botaniaRL(LibBrewNames.FEATHER_FEET));
		r.accept(VANITYS_EMPTINESS, botaniaRL(LibBrewNames.VANITYS_EMPTINESS));
		r.accept(CRIMSON_SHADE, botaniaRL(LibBrewNames.CRIMSON_SHADE));
		r.accept(MARINE_ALLURE, botaniaRL(LibBrewNames.MARINE_ALLURE));
		r.accept(ABSOLUTION, botaniaRL(LibBrewNames.ABSOLUTION));
	}

	private static Brew make(int cost, MobEffectInstance... effects) {
		return new Brew(PotionContents.getColor(Arrays.asList(effects)), cost, effects);
	}

}
