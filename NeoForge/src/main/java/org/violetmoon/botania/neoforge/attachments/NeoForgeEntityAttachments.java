/*
 * This class is distributed as part of the Botania Mod.
 * Get the Source Code in github:
 * https://github.com/Vazkii/Botania
 *
 * Botania is Open Source and distributed under the
 * Botania License: http://botaniamod.net/license.php
 */

package org.violetmoon.botania.neoforge.attachments;

import java.util.Map;
import java.util.function.Supplier;

import net.minecraft.world.entity.item.PrimedTnt;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.event.entity.EntityEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import org.violetmoon.botania.api.BotaniaAPI;
import org.violetmoon.botania.api.attachment.DataIdBase;
import org.violetmoon.botania.common.entity.attachment.BotaniaDataAttachments;
import org.violetmoon.botania.common.entity.attachment.UnethicalTnt;

import it.unimi.dsi.fastutil.objects.Reference2ObjectOpenHashMap;

public final class NeoForgeEntityAttachments {
	private static final DeferredRegister<AttachmentType<?>> ATTACHMENT_TYPES =
			DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, BotaniaAPI.MODID);
	private static final Map<DataIdBase<?>, Supplier<? extends AttachmentType<?>>> FOR_ENTITIES =
			new Reference2ObjectOpenHashMap<>();

	public static <T> void register(DataIdBase<T> id) {
		if (FOR_ENTITIES.containsKey(id)) {
			throw new IllegalArgumentException("Entity capability API ID is already registered: " + id.getId());
		}
		AttachmentType.Builder<T> builder = AttachmentType.builder((Supplier<T>) () -> {
			throw new UnsupportedOperationException(
					"This data attachments must not be created implicitly. Use hasData(), getExistingData(), or getExistingDataOrNull() instead of getData() for it.");
		}).serialize(id.getCodec());
		Supplier<AttachmentType<T>> deferredHolder = ATTACHMENT_TYPES.register(id.getId().getPath(), builder::build);
		FOR_ENTITIES.put(id, deferredHolder);
	}

	public static void init(IEventBus eventBus) {
		BotaniaDataAttachments.registerDataAttachments(NeoForgeEntityAttachments::register);
		ATTACHMENT_TYPES.register(eventBus);
	}

	@SuppressWarnings("unchecked")
	public static <T> Supplier<AttachmentType<T>> getAttachmentTypeById(DataIdBase<T> id) {
		return (Supplier<AttachmentType<T>>) FOR_ENTITIES.get(id);
	}

	public static void trackTntSpawning(EntityEvent.EntityConstructing e) {
		if (e.getEntity() instanceof PrimedTnt tnt) {
			UnethicalTnt.addTrackedTntEntity(tnt);
		}
	}

	private NeoForgeEntityAttachments() {}
}
