/*
 * This class is distributed as part of the Botania Mod.
 * Get the Source Code in github:
 * https://github.com/Vazkii/Botania
 *
 * Botania is Open Source and distributed under the
 * Botania License: http://botaniamod.net/license.php
 */
package org.violetmoon.botania.api.internal;

import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import it.unimi.dsi.fastutil.objects.Reference2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ReferenceOpenHashSet;

import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;

/**
 * (CLAUDE) Per-level registry of block entities that wait for something to happen instead of polling for it every tick.
 * It is only available on the server and must only be used from the server thread.
 */
public final class WakeHandler {
	/** (CLAUDE) Entity lookups also consider sections this close to the search box, see vanilla's EntitySectionStorage. */
	private static final int ENTITY_SECTION_MARGIN = 2;

	private final Long2ObjectMap<Set<Sleeper>> entitySections = new Long2ObjectOpenHashMap<>();
	private final Long2ObjectMap<Set<Sleeper>> blockSections = new Long2ObjectOpenHashMap<>();
	private final Long2ObjectMap<Set<Sleeper>> manaPositions = new Long2ObjectOpenHashMap<>();
	private final Map<Sleeper, Conditions> subscriptions = new Reference2ObjectOpenHashMap<>();

	public static @Nullable WakeHandler get(@Nullable Level level) {
		return level instanceof Holder holder ? holder.botania_getWakeHandler() : null;
	}

	public static void manaChanged(@Nullable Level level, BlockPos pos) {
		WakeHandler handler = get(level);
		if (handler != null) {
			wakeAll(handler.manaPositions, pos.asLong(), null);
		}
	}

	public void entityEntered(Entity entity) {
		if (!entitySections.isEmpty()) {
			wakeAll(entitySections, SectionPos.asLong(entity.blockPosition()), entity);
		}
	}

	public void blockChanged(BlockPos pos) {
		if (!blockSections.isEmpty()) {
			wakeAll(blockSections, SectionPos.asLong(pos), null);
		}
	}

	/**
	 * (CLAUDE) Replaces any previous subscription of the sleeper.
	 */
	public void subscribe(Sleeper sleeper, Conditions conditions) {
		unsubscribe(sleeper);
		subscriptions.put(sleeper, conditions);
		add(entitySections, conditions.entitySections, sleeper);
		add(blockSections, conditions.blockSections, sleeper);
		add(manaPositions, conditions.manaPositions, sleeper);
	}

	public void unsubscribe(Sleeper sleeper) {
		Conditions conditions = subscriptions.remove(sleeper);
		if (conditions != null) {
			remove(entitySections, conditions.entitySections, sleeper);
			remove(blockSections, conditions.blockSections, sleeper);
			remove(manaPositions, conditions.manaPositions, sleeper);
		}
	}

	private static void add(Long2ObjectMap<Set<Sleeper>> map, LongSet keys, Sleeper sleeper) {
		keys.forEach(key -> map.computeIfAbsent(key, k -> new ReferenceOpenHashSet<>()).add(sleeper));
	}

	private static void remove(Long2ObjectMap<Set<Sleeper>> map, LongSet keys, Sleeper sleeper) {
		keys.forEach(key -> {
			Set<Sleeper> sleepers = map.get(key);
			if (sleepers != null && sleepers.remove(sleeper) && sleepers.isEmpty()) {
				map.remove(key);
			}
		});
	}

	private static void wakeAll(Long2ObjectMap<Set<Sleeper>> map, long key, @Nullable Entity entity) {
		Set<Sleeper> sleepers = map.get(key);
		if (sleepers == null) {
			return;
		}
		// (CLAUDE) copy, because sleepers usually unsubscribe while being woken up
		for (Sleeper sleeper : sleepers.toArray(new Sleeper[0])) {
			if (entity == null || sleeper.isWokenBy(entity)) {
				sleeper.wakeUp();
			}
		}
	}

	public interface Sleeper {
		void wakeUp();

		default boolean isWokenBy(Entity entity) {
			return true;
		}
	}

	/** (CLAUDE) Implemented by server levels via mixin, so that the data goes away together with its level. */
	public interface Holder {
		WakeHandler botania_getWakeHandler();
	}

	/**
	 * (CLAUDE) Collects the events a block entity wants to be woken by.
	 */
	public static final class Conditions {
		private final LongSet entitySections = new LongOpenHashSet();
		private final LongSet blockSections = new LongOpenHashSet();
		private final LongSet manaPositions = new LongOpenHashSet();
		private @Nullable Predicate<Entity> entityFilter;

		/**
		 * (CLAUDE) Requests waking up when a matching entity enters any chunk section relevant for searching the given
		 * area. May only be used once per set of conditions.
		 *
		 * @return Whether these sections are currently free of matching entities. Movement within a section is not
		 *         an event, so it's not safe to sleep otherwise.
		 */
		public boolean awaitEntity(Level level, AABB area, Predicate<Entity> filter) {
			if (entityFilter != null) {
				throw new IllegalStateException("Already waiting for entities");
			}
			entityFilter = filter;
			AABB sections = addSections(entitySections, area.inflate(ENTITY_SECTION_MARGIN));
			return level.getEntities((Entity) null, sections, filter).isEmpty();
		}

		/** (CLAUDE) Requests waking up when any block state changes in the chunk sections touching the given area. */
		public void awaitBlockChange(AABB area) {
			addSections(blockSections, area);
		}

		/** (CLAUDE) Requests waking up when the mana block at the given position changes or appears. */
		public void awaitMana(BlockPos pos) {
			manaPositions.add(pos.asLong());
		}

		public boolean matches(Entity entity) {
			return entityFilter == null || entityFilter.test(entity);
		}

		private static AABB addSections(LongSet target, AABB area) {
			int minX = SectionPos.blockToSectionCoord(Mth.floor(area.minX));
			int minY = SectionPos.blockToSectionCoord(Mth.floor(area.minY));
			int minZ = SectionPos.blockToSectionCoord(Mth.floor(area.minZ));
			int maxX = SectionPos.blockToSectionCoord(Mth.floor(area.maxX));
			int maxY = SectionPos.blockToSectionCoord(Mth.floor(area.maxY));
			int maxZ = SectionPos.blockToSectionCoord(Mth.floor(area.maxZ));
			for (int x = minX; x <= maxX; x++) {
				for (int y = minY; y <= maxY; y++) {
					for (int z = minZ; z <= maxZ; z++) {
						target.add(SectionPos.asLong(x, y, z));
					}
				}
			}
			return new AABB(SectionPos.sectionToBlockCoord(minX), SectionPos.sectionToBlockCoord(minY),
					SectionPos.sectionToBlockCoord(minZ), SectionPos.sectionToBlockCoord(maxX + 1),
					SectionPos.sectionToBlockCoord(maxY + 1), SectionPos.sectionToBlockCoord(maxZ + 1));
		}
	}
}
