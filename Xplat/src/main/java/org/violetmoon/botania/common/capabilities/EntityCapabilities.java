/*
 * This class is distributed as part of the Botania Mod.
 * Get the Source Code in github:
 * https://github.com/Vazkii/Botania
 *
 * Botania is Open Source and distributed under the
 * Botania License: http://botaniamod.net/license.php
 */

package org.violetmoon.botania.common.capabilities;

import java.util.List;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.function.Predicate;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;

import org.violetmoon.botania.api.block.capabilities.Paintable;
import org.violetmoon.botania.api.capability.registration.ApiIdRegistration;
import org.violetmoon.botania.api.capability.registration.ApiProviderRegistration;
import org.violetmoon.botania.api.capability.registration.EntityRegistrationNoContext;
import org.violetmoon.botania.api.capability.registration.EntityRegistrationWithContext;
import org.violetmoon.botania.common.entity.BotaniaEntities;
import org.violetmoon.botania.common.entity.capabilities.SheepPaintable;
import org.violetmoon.botania.common.entity.capabilities.ShulkerPaintable;
import org.violetmoon.botania.common.entity.capabilities.SparkPaintable;

import org.jetbrains.annotations.Nullable;

public final class EntityCapabilities {

	public static void registerLookups(ApiIdRegistration registration) {
		registration.register(Paintable.ENTITY_LOOKUP);
	}

	@SuppressWarnings("unchecked")
	public static void registerProviders(ApiProviderRegistration registration) {
		registration.register(Paintable.ENTITY_LOOKUP, List.of(
				entityApi(SparkPaintable::new, BotaniaEntities.CORPOREA_SPARK, BotaniaEntities.MANA_SPARK),
				entityApi(SheepPaintable::new, EntityType.SHEEP),
				entityApi(ShulkerPaintable::new, EntityType.SHULKER)
		));
	}

	private EntityCapabilities() {}

	// helper methods

	@SuppressWarnings("unchecked")
	public static <A, E extends Entity> EntityRegistrationNoContext<A> entityApi(Function<E, @Nullable A> provider,
			EntityType<? extends E>... entityType) {
		return EntityRegistrationNoContext.forEntities(entity -> provider.apply((E) entity), entityType);
	}

	@SuppressWarnings("unchecked")
	public static <A, E extends Entity> EntityRegistrationNoContext<A> entityFallbackApi(
			Function<E, @Nullable A> provider, Predicate<Entity> predicate) {
		return EntityRegistrationNoContext.forEntityPredicate(entity -> provider.apply((E) entity), predicate);
	}

	@SuppressWarnings("unchecked")
	public static <A, E extends Entity> EntityRegistrationNoContext<A> entityFallbackApi(
			Function<E, @Nullable A> provider) {
		return EntityRegistrationNoContext.forAllEntities(entity -> provider.apply((E) entity));
	}

	@SuppressWarnings("unchecked")
	public static <A, C, E extends Entity> EntityRegistrationWithContext<A, C> entityApiContext(
			BiFunction<E, C, @Nullable A> provider, EntityType<? extends E>... entityType) {
		return EntityRegistrationWithContext.forEntities((entity, context) -> provider.apply((E) entity, context), entityType);
	}

	@SuppressWarnings("unchecked")
	public static <A, C, E extends Entity> EntityRegistrationWithContext<A, C> entityFallbackApiContext(
			BiFunction<E, C, @Nullable A> provider, Predicate<Entity> predicate) {
		return EntityRegistrationWithContext.forEntityPredicate((entity, context) -> provider.apply((E) entity, context), predicate);
	}

	@SuppressWarnings("unchecked")
	public static <A, C, E extends Entity> EntityRegistrationWithContext<A, C> entityFallbackApiContext(
			BiFunction<E, C, @Nullable A> provider) {
		return EntityRegistrationWithContext.forAllEntities((entity, context) -> provider.apply((E) entity, context));
	}
}
