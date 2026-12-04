/*
 * This class is distributed as part of the Botania Mod.
 * Get the Source Code in github:
 * https://github.com/Vazkii/Botania
 *
 * Botania is Open Source and distributed under the
 * Botania License: http://botaniamod.net/license.php
 */
package org.violetmoon.botania.common.brew;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;

import org.violetmoon.botania.common.brew.effect.AbsolutionMobEffect;
import org.violetmoon.botania.common.brew.effect.AllureMobEffect;
import org.violetmoon.botania.common.brew.effect.BloodthirstMobEffect;
import org.violetmoon.botania.common.brew.effect.EmptinessMobEffect;
import org.violetmoon.botania.common.brew.effect.SoulCrossMobEffect;
import org.violetmoon.botania.common.helper.RegistryHelper;

import static org.violetmoon.botania.api.BotaniaAPI.botaniaRL;

public class BotaniaMobEffects {
	private static final List<RegistryHelper.HolderProxy<MobEffect>> TO_REGISTER = new ArrayList<>();

	public static final Holder<MobEffect> SOUL_CROSS = create("soul_cross", new SoulCrossMobEffect());
	public static final Holder<MobEffect> EMPTINESS = create("emptiness", new EmptinessMobEffect());
	public static final Holder<MobEffect> BLOODTHIRST = create("bloodthirst", new BloodthirstMobEffect());
	public static final Holder<MobEffect> ALLURE = create("allure", new AllureMobEffect());
	public static final Holder<MobEffect> ABSOLUTION = create("absolution", new AbsolutionMobEffect());

	private static Holder<MobEffect> create(String name, MobEffect effect) {
		ResourceLocation id = botaniaRL(name);
		RegistryHelper.HolderProxy<MobEffect> proxy = RegistryHelper.holderProxy(Registries.MOB_EFFECT, id, effect);
		TO_REGISTER.add(proxy);
		return proxy;
	}

	public static void registerPotions(Registry<MobEffect> registry) {
		TO_REGISTER.forEach(proxy -> proxy.register(registry));
	}
}
