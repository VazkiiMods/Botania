/*
 * This class is distributed as part of the Botania Mod.
 * Get the Source Code in github:
 * https://github.com/Vazkii/Botania
 *
 * Botania is Open Source and distributed under the
 * Botania License: http://botaniamod.net/license.php
 *
 */

package org.violetmoon.botania.fabric.data.xplat;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Stream;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.PackOutput;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

import net.fabricmc.fabric.api.tag.convention.v2.ConventionalBlockTags;

import org.violetmoon.botania.common.block.BotaniaBlocks;
import org.violetmoon.botania.common.helper.ColorHelper;
import org.violetmoon.botania.common.lib.BotaniaTags;
import org.violetmoon.botania.common.lib.ConventionalBotaniaTags;
import org.violetmoon.botania.common.lib.LibBlockNames;
import org.violetmoon.botania.data.BlockTagProvider;
import org.violetmoon.botania.data.util.DummyTagLookup;

import static org.violetmoon.botania.api.BotaniaAPI.botaniaRL;

public class ConventionalBlockTagProvider extends BlockTagProvider {
	private static final Set<TagKey<Block>> REQUIRED_TAGS = Set.of(
			BlockTags.BASE_STONE_OVERWORLD,
			BlockTags.CANDLES,
			BlockTags.CANDLE_CAKES,
			BlockTags.DIRT,
			BlockTags.FLOWERS,
			BlockTags.ICE,
			BlockTags.MINEABLE_WITH_PICKAXE,
			BlockTags.SAND,
			BlockTags.SHULKER_BOXES,
			BlockTags.TERRACOTTA,
			BotaniaTags.Blocks.ALL_COVERED_MANA_SPREADERS,
			BotaniaTags.Blocks.ALL_MANA_POOLS,
			BotaniaTags.Blocks.FLOATING_FLOWERS,
			BotaniaTags.Blocks.SHIMMERING_MUSHROOMS,
			ConventionalBlockTags.DYED,
			ConventionalBlockTags.GLASS_BLOCKS_COLORLESS,
			ConventionalBlockTags.GLASS_PANES_COLORLESS,
			ConventionalBlockTags.GRAVELS,
			ConventionalBlockTags.ORES
	);

	public ConventionalBlockTagProvider(PackOutput packOutput, CompletableFuture<HolderLookup.Provider> lookupProvider) {
		super(packOutput, lookupProvider, DummyTagLookup.completedFuture(REQUIRED_TAGS));
	}

	@Override
	protected void addTags(HolderLookup.Provider provider) {

		// Cobblestones
		tag(ConventionalBotaniaTags.Blocks.FUCHSITE_COBBLESTONES).add(BotaniaBlocks.COBBLED_FUCHSITE);
		tag(ConventionalBotaniaTags.Blocks.TALC_COBBLESTONES).add(BotaniaBlocks.COBBLED_TALC);
		tag(ConventionalBotaniaTags.Blocks.GNEISS_COBBLESTONES).add(BotaniaBlocks.COBBLED_GNEISS);
		tag(ConventionalBotaniaTags.Blocks.MYCELITE_COBBLESTONES).add(BotaniaBlocks.COBBLED_MYCELITE);
		tag(ConventionalBotaniaTags.Blocks.CATACLASITE_COBBLESTONES).add(BotaniaBlocks.COBBLED_CATACLASITE);
		tag(ConventionalBotaniaTags.Blocks.SOLITE_COBBLESTONES).add(BotaniaBlocks.COBBLED_SOLITE);
		tag(ConventionalBotaniaTags.Blocks.LUNITE_COBBLESTONES).add(BotaniaBlocks.COBBLED_LUNITE);
		tag(ConventionalBotaniaTags.Blocks.ROSY_TALC_COBBLESTONES).add(BotaniaBlocks.COBBLED_ROSY_TALC);

		tag(ConventionalBotaniaTags.Blocks.METAMORPHIC_COBBLESTONES)
				.addTag(ConventionalBotaniaTags.Blocks.FUCHSITE_COBBLESTONES)
				.addTag(ConventionalBotaniaTags.Blocks.TALC_COBBLESTONES)
				.addTag(ConventionalBotaniaTags.Blocks.GNEISS_COBBLESTONES)
				.addTag(ConventionalBotaniaTags.Blocks.MYCELITE_COBBLESTONES)
				.addTag(ConventionalBotaniaTags.Blocks.CATACLASITE_COBBLESTONES)
				.addTag(ConventionalBotaniaTags.Blocks.SOLITE_COBBLESTONES)
				.addTag(ConventionalBotaniaTags.Blocks.LUNITE_COBBLESTONES)
				.addTag(ConventionalBotaniaTags.Blocks.ROSY_TALC_COBBLESTONES);
		tag(ConventionalBlockTags.COBBLESTONES).addTag(ConventionalBotaniaTags.Blocks.METAMORPHIC_COBBLESTONES);
		tag(ConventionalBlockTags.STONES).add(
				BotaniaBlocks.FUCHSITE, BotaniaBlocks.TALC,
				BotaniaBlocks.GNEISS, BotaniaBlocks.MYCELITE,
				BotaniaBlocks.CATACLASITE, BotaniaBlocks.SOLITE,
				BotaniaBlocks.LUNITE, BotaniaBlocks.ROSY_TALC
		);

		// Dyed blocks
		ColorHelper.supportedColors().forEach(color -> {
			tag(TagKey.create(ConventionalBlockTags.DYED.registry(),
					ConventionalBlockTags.DYED.location().withSuffix("/" + color.getSerializedName())))
					.add(BotaniaBlocks.findOptionallyDyedBlock(BotaniaBlocks.MANA_POOL, color))
					.add(BotaniaBlocks.findOptionallyDyedBlock(BotaniaBlocks.CREATIVE_MANA_POOL, color))
					.add(BotaniaBlocks.findOptionallyDyedBlock(BotaniaBlocks.DILUTED_MANA_POOL, color))
					.add(BotaniaBlocks.findOptionallyDyedBlock(BotaniaBlocks.FABULOUS_MANA_POOL, color))
					.add(BotaniaBlocks.findOptionallyDyedBlock(BotaniaBlocks.MANA_SPREADER, color, LibBlockNames.COVERED_INFIX))
					.add(BotaniaBlocks.findOptionallyDyedBlock(BotaniaBlocks.PULSE_MANA_SPREADER, color, LibBlockNames.COVERED_INFIX))
					.add(BotaniaBlocks.findOptionallyDyedBlock(BotaniaBlocks.ELVEN_MANA_SPREADER, color, LibBlockNames.COVERED_INFIX))
					.add(BotaniaBlocks.findOptionallyDyedBlock(BotaniaBlocks.GAIA_MANA_SPREADER, color, LibBlockNames.COVERED_INFIX));
		});
		// pavements are an incomplete color set, but let's say they are dyed anyway
		Stream.of(LibBlockNames.PAVEMENT_VARIANTS).forEach(color -> {
			tag(TagKey.create(ConventionalBlockTags.DYED.registry(),
					ConventionalBlockTags.DYED.location().withSuffix("/" + color)))
					.add(BuiltInRegistries.BLOCK.get(botaniaRL(color + LibBlockNames.PAVEMENT_SUFFIX)))
					.add(BuiltInRegistries.BLOCK.get(botaniaRL(color + LibBlockNames.PAVEMENT_SUFFIX + LibBlockNames.SLAB_SUFFIX)))
					.add(BuiltInRegistries.BLOCK.get(botaniaRL(color + LibBlockNames.PAVEMENT_SUFFIX + LibBlockNames.STAIRS_SUFFIX)));
		});

		tag(BotaniaTags.Blocks.PAINTSLINGER_EXCLUDED);
		tag(BotaniaTags.Blocks.PAINTSLINGER_ALLOW_BLOCK_ENTITY)
				.addTag(BlockTags.SHULKER_BOXES)
				.addTag(BotaniaTags.Blocks.ALL_MANA_POOLS)
				.addTag(BotaniaTags.Blocks.ALL_COVERED_MANA_SPREADERS);
		var colorlessTag = tag(BotaniaTags.Blocks.PAINTSLINGER_COLORLESS);
		for (Map.Entry<String, Block> entry : List.of(
				Map.entry("stained_glass", Blocks.GLASS),
				Map.entry("stained_glass_pane", Blocks.GLASS_PANE))) {
			String suffix = entry.getKey();
			Block block = entry.getValue();
			TagKey<Block> blockSetTag = TagKey.create(
					BotaniaTags.Blocks.PAINTSLINGER_COLORLESS.registry(),
					BotaniaTags.Blocks.PAINTSLINGER_COLORLESS.location().withSuffix("/minecraft/" + suffix)
			);
			tag(blockSetTag).add(block);
			colorlessTag.addTag(blockSetTag);
		}
		tag(BotaniaTags.Blocks.PAINTSLINGER_CONVENTIONALLY_SUPPORTED)
				.addTag(ConventionalBlockTags.DYED)
				.addTag(BotaniaTags.Blocks.PAINTSLINGER_COLORLESS)
				// tags that also include colorless variants:
				.addTag(ConventionalBlockTags.GLASS_BLOCKS)
				.addTag(ConventionalBlockTags.GLASS_PANES)
				.addTag(BlockTags.CANDLES)
				.addTag(BlockTags.CANDLE_CAKES) // not actually covered by c:dyed at all
				.addTag(BlockTags.SHULKER_BOXES) // covers e.g. Iron Shulkers mod, too
				.addTag(BlockTags.TERRACOTTA)
				.addTag(BotaniaTags.Blocks.ALL_MANA_POOLS);

		// Glass blocks and panes
		tag(ConventionalBotaniaTags.Blocks.MANA_GLASS_BLOCKS).add(BotaniaBlocks.MANAGLASS, BotaniaBlocks.ALFGLASS, BotaniaBlocks.BIFROST);
		tag(ConventionalBlockTags.GLASS_BLOCKS).addTag(ConventionalBotaniaTags.Blocks.MANA_GLASS_BLOCKS);

		tag(ConventionalBotaniaTags.Blocks.MANA_GLASS_PANES).add(BotaniaBlocks.MANAGLASS_PANE, BotaniaBlocks.ALFGLASS_PANE, BotaniaBlocks.BIFROST_PANE);
		tag(ConventionalBlockTags.GLASS_PANES).addTag(ConventionalBotaniaTags.Blocks.MANA_GLASS_PANES);

		// Storage blocks
		tag(ConventionalBotaniaTags.Blocks.MANASTEEL_STORAGE_BLOCKS).add(BotaniaBlocks.MANASTEEL_BLOCK);
		tag(ConventionalBotaniaTags.Blocks.TERRASTEEL_STORAGE_BLOCKS).add(BotaniaBlocks.TERRASTEEL_BLOCK);
		tag(ConventionalBotaniaTags.Blocks.ELEMENTIUM_STORAGE_BLOCKS).add(BotaniaBlocks.ELEMENTIUM_BLOCK);
		tag(ConventionalBotaniaTags.Blocks.MANA_DIAMOND_STORAGE_BLOCKS).add(BotaniaBlocks.MANA_DIAMOND_BLOCK);
		tag(ConventionalBotaniaTags.Blocks.DRAGONSTONE_STORAGE_BLOCKS).add(BotaniaBlocks.DRAGONSTONE_BLOCK);
		tag(ConventionalBotaniaTags.Blocks.BLAZE_STORAGE_BLOCKS).add(BotaniaBlocks.BLAZE_MESH);

		ColorHelper.supportedColors().forEach(dyeColor -> {
			var tag = ConventionalBotaniaTags.Blocks.PETAL_STORAGE_BLOCKS_BY_COLOR.get(dyeColor);
			tag(tag).add(BotaniaBlocks.getPetalBlock(dyeColor));
			tag(ConventionalBotaniaTags.Blocks.PETAL_STORAGE_BLOCKS).addTag(tag);
		});
		tag(ConventionalBlockTags.STORAGE_BLOCKS)
				.addTag(ConventionalBotaniaTags.Blocks.MANASTEEL_STORAGE_BLOCKS)
				.addTag(ConventionalBotaniaTags.Blocks.TERRASTEEL_STORAGE_BLOCKS)
				.addTag(ConventionalBotaniaTags.Blocks.ELEMENTIUM_STORAGE_BLOCKS)
				.addTag(ConventionalBotaniaTags.Blocks.MANA_DIAMOND_STORAGE_BLOCKS)
				.addTag(ConventionalBotaniaTags.Blocks.DRAGONSTONE_STORAGE_BLOCKS)
				.addTag(ConventionalBotaniaTags.Blocks.BLAZE_STORAGE_BLOCKS)
				.addTag(ConventionalBotaniaTags.Blocks.PETAL_STORAGE_BLOCKS);

		// Miscellaneous
		tag(ConventionalBlockTags.SKULLS).add(BotaniaBlocks.GAIA_HEAD, BotaniaBlocks.GAIA_WALL_HEAD_BLOCK);
		tag(ConventionalBlockTags.STRIPPED_LOGS).add(
				BotaniaBlocks.STRIPPED_LIVINGWOOD_LOG, BotaniaBlocks.STRIPPED_GLIMMERING_LIVINGWOOD_LOG,
				BotaniaBlocks.STRIPPED_DREAMWOOD_LOG, BotaniaBlocks.STRIPPED_GLIMMERING_DREAMWOOD_LOG
		);
		tag(ConventionalBlockTags.STRIPPED_WOODS).add(
				BotaniaBlocks.STRIPPED_LIVINGWOOD, BotaniaBlocks.STRIPPED_GLIMMERING_LIVINGWOOD,
				BotaniaBlocks.STRIPPED_DREAMWOOD, BotaniaBlocks.STRIPPED_GLIMMERING_DREAMWOOD
		);

		tag(BotaniaTags.Blocks.TERRAFORMABLE)
				.addTag(BlockTags.BASE_STONE_OVERWORLD)
				.add(Blocks.INFESTED_STONE)
				.addTag(BlockTags.DIRT)
				.addTag(ConventionalBlockTags.GRAVELS)
				.add(Blocks.SNOW)
				.addTag(BlockTags.SAND);

		tag(BotaniaTags.Blocks.MINEABLE_WITH_VITREOUS_PICKAXE)
				.addTag(BlockTags.MINEABLE_WITH_PICKAXE)
				.addTag(ConventionalBlockTags.GLASS_BLOCKS)
				.addTag(ConventionalBlockTags.GLASS_PANES)
				// ice is a pickaxe block by default
				.add(Blocks.GLOWSTONE, Blocks.SEA_LANTERN, Blocks.REDSTONE_LAMP, Blocks.BEACON);

		tag(BotaniaTags.Blocks.VITREOUS_PICKAXE_SILKTOUCHED)
				.addTag(ConventionalBlockTags.GLASS_BLOCKS)
				.addTag(ConventionalBlockTags.GLASS_PANES)
				.addTag(BlockTags.ICE)
				// redstone lamp and beacon do not need silktouch by default
				.add(Blocks.GLOWSTONE, Blocks.SEA_LANTERN)
				// copper bulbs have higher mining level by default
				.add(
						Blocks.COPPER_BULB, Blocks.EXPOSED_COPPER_BULB,
						Blocks.WEATHERED_COPPER_BULB, Blocks.OXIDIZED_COPPER_BULB,
						Blocks.WAXED_COPPER_BULB, Blocks.WAXED_EXPOSED_COPPER_BULB,
						Blocks.WAXED_WEATHERED_COPPER_BULB, Blocks.WAXED_OXIDIZED_COPPER_BULB
				);

		tag(BotaniaTags.Blocks.MANTLE_RING_AFFECTED).addTag(BlockTags.MINEABLE_WITH_PICKAXE);
		tag(BotaniaTags.Blocks.MANTLE_RING_HARD).addTag(ConventionalBlockTags.ORES);
		tag(BotaniaTags.Blocks.ROD_OF_THE_PLENTIFUL_MANTLE_HIGHLIGHTED).addTag(ConventionalBlockTags.ORES);
	}

	@Override
	public String getName() {
		return "Conventional " + super.getName();
	}
}
