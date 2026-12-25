/*
 * This class is distributed as part of the Botania Mod.
 * Get the Source Code in github:
 * https://github.com/Vazkii/Botania
 *
 * Botania is Open Source and distributed under the
 * Botania License: http://botaniamod.net/license.php
 */

package org.violetmoon.botania.common.block.capabilities;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AbstractBannerBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import org.violetmoon.botania.api.BotaniaAPI;
import org.violetmoon.botania.api.block.capabilities.Paintable;
import org.violetmoon.botania.api.capability.registration.BlockRegistrationWithContext;
import org.violetmoon.botania.common.capabilities.BlockCapabilities;
import org.violetmoon.botania.common.helper.ColorHelper;
import org.violetmoon.botania.common.lib.BotaniaTags;

import com.google.common.base.Suppliers;
import it.unimi.dsi.fastutil.objects.Reference2ReferenceOpenHashMap;
import org.jetbrains.annotations.Nullable;

/**
 * Implements a reasonably generic algorithm to figure out potentially paintable blocks based on their names.
 */
public class ConventionBasedPaintableBlock {
	// known namespaces for block type scans
	public static final Set<String> KNOWN_NAMESPACES = Set.of(ResourceLocation.DEFAULT_NAMESPACE, BotaniaAPI.MODID, "quark");
	// paths for the colorless variants of blocks where it differs from the inferred block set ID path
	public static final Map<ResourceLocation, String> COLORLESS_VARIANTS = Map.of(
			ResourceLocation.withDefaultNamespace("stained_glass"), "glass",
			ResourceLocation.withDefaultNamespace("stained_glass_pane"), "glass_pane"
	);
	private static final Supplier<Pattern> DYE_COLOR_NAME_PATTERN = Suppliers.memoize(
			ConventionBasedPaintableBlock::makeDyeColorNamePattern);
	private static final Block[] NO_BLOCKS = new Block[0];

	private static Pattern makeDyeColorNamePattern() {
		String colorsRegex = ColorHelper.supportedColors()
				.map(DyeColor::getSerializedName)
				.map(Pattern::quote)
				.collect(Collectors.joining("|"));

		return Pattern.compile("(?:^|(?<prefix>\\w+)_)(?<color>" + colorsRegex + ")(?:$|_(?<suffix>\\w+))");
	}

	public static Map<ResourceLocation, Map<DyeColor, Holder.Reference<Block>>> findApplicableBlockSets(
			Predicate<? super Holder.Reference<Block>> blockFilter) {

		Map<ResourceLocation, Map<DyeColor, Holder.Reference<Block>>> knownSuffixSets = new HashMap<>();

		// figure out blocks that appear to be dyed variants of each other, based on their naming scheme
		BuiltInRegistries.BLOCK.holders().filter(blockFilter).forEach(blockReference -> {
			var blockId = blockReference.key().location();
			Matcher matcher = DYE_COLOR_NAME_PATTERN.get().matcher(blockId.getPath());
			if (matcher.matches()) {
				DyeColor color = DyeColor.byName(matcher.group("color"), null);
				if (color != null) {
					String prefix = matcher.group("prefix");
					String suffix = matcher.group("suffix");
					String groupName = prefix != null ? suffix != null ? prefix + "_" + suffix : prefix : suffix;
					if (groupName == null) {
						// somehow the entire name is just the color!?
						return;
					}
					ResourceLocation setId = blockId.withPath(groupName);
					Map<DyeColor, Holder.Reference<Block>> suffixSet = knownSuffixSets.computeIfAbsent(setId,
							id -> new Reference2ReferenceOpenHashMap<>(Paintable.NUM_DYE_COLORS.get())
					);
					suffixSet.put(color, blockReference);
				}
			}
		});

		// filter out random single item sets, where a unique block name happens to start with a color name
		knownSuffixSets.values().removeIf(map -> map.size() < 2);

		return knownSuffixSets;
	}

	public static boolean isThirdPartyBlock(Holder.Reference<Block> blockReference) {
		return !isKnownNamespace(blockReference) && hasNoUnsupportedProperties(blockReference);
	}

	public static boolean isKnownSupportedBlock(Holder.Reference<Block> blockReference) {
		return isKnownNamespace(blockReference) && hasNoUnsupportedProperties(blockReference);
	}

	public static boolean isKnownNamespace(Holder.Reference<Block> blockReference) {
		return KNOWN_NAMESPACES.contains(blockReference.key().location().getNamespace());
	}

	public static boolean hasNoUnsupportedProperties(Holder.Reference<Block> blockReference) {
		Block block = blockReference.value();
		if (block instanceof AbstractBannerBlock) {
			// TODO: separate implementation that works on banners without additional layers
			return false;
		}
		BlockState defaultBlockState = block.defaultBlockState();
		// TODO: add support for double blocks with these properties
		return !defaultBlockState.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF)
				&& !defaultBlockState.hasProperty(BlockStateProperties.CHEST_TYPE)
				&& !defaultBlockState.hasProperty(BlockStateProperties.BED_PART);
	}

	public static BlockRegistrationWithContext<Paintable, Direction> definePaintableRegistration(
			Map.Entry<ResourceLocation, Map<DyeColor, Holder.Reference<Block>>> blockSet) {

		Block[] additional = additionalBlock(BuiltInRegistries.BLOCK.get(getColorlessVariant(blockSet.getKey())));
		CapabilityProvider capabilityProvider = defineProvider(blockSet.getValue(), true);
		return BlockCapabilities.blockApiContext(
				capabilityProvider::getCapability,
				defineBlocks(blockSet.getValue(), additional)
		);
	}

	public static BlockRegistrationWithContext<Paintable, Direction> definePaintableFallbackRegistration(
			Map.Entry<ResourceLocation, Map<DyeColor, Holder.Reference<Block>>> blockSet) {
		// try set ID as undyed block (might result in Blocks.AIR if it doesn't exist):
		Block undyedCandidate = BuiltInRegistries.BLOCK.get(blockSet.getKey());
		CapabilityProvider provider = defineProvider(blockSet.getValue(), false);
		return BlockCapabilities.blockApiContext(
				provider::getCapability,
				Set.of(defineBlocks(blockSet.getValue(), additionalBlock(undyedCandidate)))::contains
		);
	}

	public static CapabilityProvider defineProvider(Map<DyeColor, Holder.Reference<Block>> blockSet, boolean trustBlockEntities) {
		Map<DyeColor, Block> map = blockSet.entrySet().stream().collect(
				Collectors.toUnmodifiableMap(Map.Entry::getKey, entry -> entry.getValue().value()));
		return new CapabilityProvider(map, trustBlockEntities);
	}

	public static Block[] defineBlocks(Map<DyeColor, Holder.Reference<Block>> blockSet, Block... additionalBlocks) {
		Block[] blocks = Arrays.copyOf(additionalBlocks, additionalBlocks.length + blockSet.size());
		int index = additionalBlocks.length;
		for (Block block : blockSet.entrySet().stream()
				.sorted(Map.Entry.comparingByKey())
				.map(entry -> entry.getValue().value())
				.toList()) {
			blocks[index++] = block;
		}
		return blocks;
	}

	private static ResourceLocation getColorlessVariant(ResourceLocation blockSetId) {
		String colorlessVariantPath = COLORLESS_VARIANTS.get(blockSetId);
		return colorlessVariantPath != null ? blockSetId.withPath(colorlessVariantPath) : blockSetId;
	}

	private static Block[] additionalBlock(Block potentialBlock) {
		return potentialBlock != Blocks.AIR ? new Block[] { potentialBlock } : NO_BLOCKS;
	}

	public static class CapabilityProvider {
		private final Map<DyeColor, Block> dyedBlockVariants;
		private final boolean trustBlockEntities;

		public CapabilityProvider(Map<DyeColor, Block> dyedBlockVariants, boolean trustBlockEntities) {
			this.dyedBlockVariants = dyedBlockVariants;
			this.trustBlockEntities = trustBlockEntities;
		}

		public @Nullable Paintable getCapability(Level level, BlockPos pos, BlockState state) {
			return state.is(BotaniaTags.Blocks.PAINTSLINGER_CONVENTIONALLY_SUPPORTED)
					&& (trustBlockEntities || !state.hasBlockEntity()
							|| state.is(BotaniaTags.Blocks.PAINTSLINGER_ALLOW_BLOCK_ENTITY))
									? new BlockAdjacencyPaintable(level, pos, state.getBlock(), dyedBlockVariants)
									: null;
		}
	}
}
