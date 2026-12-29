/*
 * This class is distributed as part of the Botania Mod.
 * Get the Source Code in github:
 * https://github.com/Vazkii/Botania
 *
 * Botania is Open Source and distributed under the
 * Botania License: http://botaniamod.net/license.php
 */

package org.violetmoon.botania.common.handler;

import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import net.minecraft.core.Holder;
import net.minecraft.core.Holder.Reference;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

import org.violetmoon.botania.api.BotaniaAPI;
import org.violetmoon.botania.common.helper.ColorHelper;
import org.violetmoon.botania.common.lib.BotaniaTags;
import org.violetmoon.botania.xplat.XplatAbstractions;

import it.unimi.dsi.fastutil.objects.Object2ReferenceOpenHashMap;
import it.unimi.dsi.fastutil.objects.Reference2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.Reference2ReferenceOpenHashMap;
import it.unimi.dsi.fastutil.objects.ReferenceOpenHashSet;
import org.jetbrains.annotations.Nullable;
import org.jetbrains.annotations.Unmodifiable;

import static org.violetmoon.botania.api.BotaniaAPI.botaniaRL;

/**
 * Keeps track of potentially paintable block types based on their registration ID and tags.
 */
public class PaintableBlocksManager {
	// Scan results based on registered block IDs; should be treated as read-only
	private static final Map<ResourceLocation, Map<@Nullable DyeColor, Block>> SCANNED_BLOCK_SET_CANDIDATES = new Object2ReferenceOpenHashMap<>();
	private static final Map<Block, ResourceLocation> SCANNED_BLOCK_SET_IDS = new Reference2ObjectOpenHashMap<>();

	/**
	 * Lookups for block set IDs based on tagged blocks. (Cleared on data pack reload.)
	 */
	private static final Map<@Nullable Block, @Nullable ResourceLocation> TAGGED_COLORLESS_BLOCKS = new Reference2ObjectOpenHashMap<>();
	private static final Map<ResourceLocation, Block> COLORLESS_BLOCK_FOR_BLOCK_SETS = new Object2ReferenceOpenHashMap<>();
	/**
	 * Block types we inspected before. If it's here, the lookup in {@link #PAINTABLE_BLOCK_SETS} can be trusted.
	 * (Cleared on data pack reload.)
	 */
	private static final Set<Block> INSPECTED_BLOCKS = new ReferenceOpenHashSet<>();
	/**
	 * Map of blocks that have associated painting information. (Cleared on data pack reload.)
	 */
	private static final Map<Block, @Unmodifiable Map<@Nullable DyeColor, Block>> PAINTABLE_BLOCK_SETS = new Reference2ObjectOpenHashMap<>();

	public static void registerListener() {
		XplatAbstractions.INSTANCE.registerReloadListener(PackType.SERVER_DATA, botaniaRL("paintable"),
				(ResourceManagerReloadListener) PaintableBlocksManager::onResourceManagerReload
		);
	}

	private static void onResourceManagerReload(ResourceManager resourceManager) {
		TAGGED_COLORLESS_BLOCKS.clear();
		INSPECTED_BLOCKS.clear();
		PAINTABLE_BLOCK_SETS.clear();
	}

	public static @Unmodifiable Map<@Nullable DyeColor, Block> findBlockSet(Block originalBlock) {
		ensureBlockWasInspected(originalBlock);
		return PAINTABLE_BLOCK_SETS.getOrDefault(originalBlock, Map.of());
	}

	private static void ensureBlockWasInspected(Block block) {
		if (INSPECTED_BLOCKS.contains(block)) {
			return;
		}
		if (SCANNED_BLOCK_SET_CANDIDATES.isEmpty()) {
			determineBlockSetCandidates();
		}
		if (TAGGED_COLORLESS_BLOCKS.isEmpty()) {
			determineTagsForColorlessBlocks();
		}

		determineIfBlockIsPaintable(block);
	}

	private static void determineIfBlockIsPaintable(Block originalBlock) {
		ResourceLocation blockSetId = determineBlockSetId(originalBlock);
		if (blockSetId != null) {
			Block taggedColorlessBlock = COLORLESS_BLOCK_FOR_BLOCK_SETS.get(blockSetId);
			Map<@Nullable DyeColor, Block> candidateBlockSet = SCANNED_BLOCK_SET_CANDIDATES.get(blockSetId);
			Map<@Nullable DyeColor, Block> finalizedBlockSet;
			if (taggedColorlessBlock == null || candidateBlockSet.get(null) == taggedColorlessBlock) {
				// presumably this is the more common case (no override, or override is redundant)
				finalizedBlockSet = Collections.unmodifiableMap(candidateBlockSet);
			} else {
				// colorless override exists and differs from the name-based scan result
				var newMap = new Reference2ReferenceOpenHashMap<>(candidateBlockSet);
				newMap.put(null, taggedColorlessBlock);
				finalizedBlockSet = Collections.unmodifiableMap(newMap);
			}
			// a block set is considered paintable if there's a colorless override, or any of its blocks are supported
			boolean isPaintableBlockSet = taggedColorlessBlock != null
					|| finalizedBlockSet.values().stream().anyMatch(block -> block.defaultBlockState()
							.is(BotaniaTags.Blocks.PAINTSLINGER_CONVENTIONALLY_SUPPORTED));
			for (Block block : finalizedBlockSet.values()) {
				if (isPaintableBlockSet) {
					PAINTABLE_BLOCK_SETS.put(block, finalizedBlockSet);
				}
				INSPECTED_BLOCKS.add(block);
			}
		}
		// even if we processed a block set, the original block might not be part of it (due to an override tag)
		INSPECTED_BLOCKS.add(originalBlock);
	}

	private static @Nullable ResourceLocation determineBlockSetId(Block block) {
		ResourceLocation idByColorlessTag = TAGGED_COLORLESS_BLOCKS.get(block);
		return idByColorlessTag != null ? idByColorlessTag : SCANNED_BLOCK_SET_IDS.get(block);
	}

	private static void determineTagsForColorlessBlocks() {
		var allColorlessBlocks = BuiltInRegistries.BLOCK.getOrCreateTag(BotaniaTags.Blocks.PAINTSLINGER_COLORLESS);
		// putting this here so the map is definitely not empty until a reload happens
		TAGGED_COLORLESS_BLOCKS.put(null, null);

		if (allColorlessBlocks.stream().findAny().isPresent()) {
			for (ResourceLocation blockSetId : SCANNED_BLOCK_SET_CANDIDATES.keySet()) {
				TagKey<Block> tagKey = TagKey.create(
						Registries.BLOCK,
						BotaniaTags.Blocks.PAINTSLINGER_COLORLESS.location()
								.withSuffix("/" + blockSetId.getNamespace() + "/" + blockSetId.getPath())
				);
				BuiltInRegistries.BLOCK.getTag(tagKey).ifPresent(holder -> {
					if (holder.size() == 1) {
						//noinspection OptionalGetWithoutIsPresent (we know this has an entry)
						Block block = holder.stream().findFirst().map(Holder::value).get();
						TAGGED_COLORLESS_BLOCKS.put(block, blockSetId);
						COLORLESS_BLOCK_FOR_BLOCK_SETS.put(blockSetId, block);
					} else if (holder.size() > 1) {
						//noinspection OptionalGetWithoutIsPresent (it's a named reference, so it has a key)
						BotaniaAPI.LOGGER.warn(
								"More than one block tagged as #{}, tag will be ignored for paintable blocks.",
								holder.unwrapKey().get().location());
					}
				});
			}
		}
	}

	private static void determineBlockSetCandidates() {
		Map<ResourceLocation, Map<DyeColor, Reference<Block>>> foundBlockSets = inspectBlockNames();

		// filter out random single block sets, where a unique block name happens to start with a color name
		foundBlockSets.values().removeIf(entry -> entry.size() < 2);

		storeBlockSetCandidates(foundBlockSets);
	}

	private static Map<ResourceLocation, Map<DyeColor, Reference<Block>>> inspectBlockNames() {
		String colorsRegex = ColorHelper.supportedColors()
				.map(DyeColor::getSerializedName)
				.map(Pattern::quote)
				.collect(Collectors.joining("|"));
		Pattern namePattern = Pattern.compile("(?:^|(?<prefix>\\w+)_)(?<color>" + colorsRegex + ")(?:$|_(?<suffix>\\w+))");

		Map<ResourceLocation, Map<DyeColor, Reference<Block>>> foundBlockSets = new HashMap<>();
		BuiltInRegistries.BLOCK.holders().forEach(blockReference -> {
			var blockId = blockReference.key().location();
			Matcher matcher = namePattern.matcher(blockId.getPath());
			if (matcher.matches()) {
				DyeColor color = DyeColor.byName(matcher.group("color"), null);
				if (color == null) {
					return;
				}
				String prefix = matcher.group("prefix");
				String suffix = matcher.group("suffix");
				String groupName = prefix != null ? suffix != null ? prefix + "_" + suffix : prefix : suffix;
				if (groupName == null) {
					// somehow the entire name is just the color!?
					return;
				}
				ResourceLocation setId = blockId.withPath(groupName);
				Map<DyeColor, Reference<Block>> blockSet = foundBlockSets
						.computeIfAbsent(setId, id -> new EnumMap<>(DyeColor.class));
				blockSet.put(color, blockReference);
			}
		});
		return foundBlockSets;
	}

	private static void storeBlockSetCandidates(Map<ResourceLocation, Map<DyeColor, Reference<Block>>> foundBlockSets) {
		for (Map.Entry<ResourceLocation, Map<DyeColor, Reference<Block>>> e : foundBlockSets.entrySet()) {
			ResourceLocation blockSetId = e.getKey();
			Map<DyeColor, Reference<Block>> referenceMap = e.getValue();
			Block colorlessBlock = BuiltInRegistries.BLOCK.get(blockSetId);

			Map<@Nullable DyeColor, Block> colorBlockMap;
			if (colorlessBlock != Blocks.AIR) {
				colorBlockMap = new Reference2ReferenceOpenHashMap<>(referenceMap.size() + 1);
				colorBlockMap.put(null, colorlessBlock);
				SCANNED_BLOCK_SET_IDS.put(colorlessBlock, blockSetId);
			} else {
				// EnumMap is efficient and has null-save get/contains operations, it just can't map to a null key
				colorBlockMap = new EnumMap<>(DyeColor.class);
			}
			for (Map.Entry<DyeColor, Reference<Block>> entry : referenceMap.entrySet()) {
				Block dyedBlock = entry.getValue().value();
				colorBlockMap.put(entry.getKey(), dyedBlock);
				SCANNED_BLOCK_SET_IDS.put(dyedBlock, blockSetId);
			}

			SCANNED_BLOCK_SET_CANDIDATES.put(blockSetId, colorBlockMap);
		}
	}
}
