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

import com.mojang.datafixers.util.Function3;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

import org.violetmoon.botania.api.block.capabilities.EdibleBlockWithEffects;
import org.violetmoon.botania.api.block.capabilities.ExoflameHeatable;
import org.violetmoon.botania.api.block.capabilities.HourglassTrigger;
import org.violetmoon.botania.api.block.capabilities.LifeAggregatorCarryable;
import org.violetmoon.botania.api.block.capabilities.Paintable;
import org.violetmoon.botania.api.block.capabilities.PhantomInkableBlock;
import org.violetmoon.botania.api.block.capabilities.RedStringDispenserTarget;
import org.violetmoon.botania.api.block.capabilities.WandBindable;
import org.violetmoon.botania.api.block.capabilities.Wandable;
import org.violetmoon.botania.api.block.entity.Bound;
import org.violetmoon.botania.api.capability.registration.ApiIdRegistration;
import org.violetmoon.botania.api.capability.registration.ApiProviderRegistration;
import org.violetmoon.botania.api.capability.registration.BlockRegistrationNoContext;
import org.violetmoon.botania.api.capability.registration.BlockRegistrationWithContext;
import org.violetmoon.botania.api.mana.ManaReceiver;
import org.violetmoon.botania.api.mana.capability.ManaCollisionGhost;
import org.violetmoon.botania.api.mana.capability.ManaSparkAttachable;
import org.violetmoon.botania.api.mana.capability.ManaTrigger;
import org.violetmoon.botania.common.block.BotaniaBlocks;
import org.violetmoon.botania.common.block.ForceRelayBlock;
import org.violetmoon.botania.common.block.ManastormChargeTrigger;
import org.violetmoon.botania.common.block.capabilities.ConventionBasedPaintableBlock;
import org.violetmoon.botania.common.block.capabilities.FurnaceExoflameHeatable;
import org.violetmoon.botania.common.block.entity.BotaniaBlockEntities;
import org.violetmoon.botania.common.block.entity.ManaEnchanterBlockEntity;
import org.violetmoon.botania.common.block.mana.DrumBlock;
import org.violetmoon.botania.common.block.mana.ManaDetectorBlock;
import org.violetmoon.botania.common.block.mana.ManaVoidBlock;
import org.violetmoon.botania.common.block.redstring.VanillaRedStringDispenserTarget;
import org.violetmoon.botania.common.handler.LifeAggregatorHandler;

import org.jetbrains.annotations.Nullable;

public final class BlockCapabilities {

	public static void registerLookups(ApiIdRegistration registration) {
		registration.register(Bound.LOOKUP);
		registration.register(EdibleBlockWithEffects.LOOKUP);
		registration.register(ExoflameHeatable.LOOKUP);
		registration.register(HourglassTrigger.LOOKUP);
		registration.register(LifeAggregatorCarryable.LOOKUP);
		registration.register(ManaCollisionGhost.LOOKUP);
		registration.register(ManaReceiver.LOOKUP);
		registration.register(ManaSparkAttachable.LOOKUP);
		registration.register(ManaTrigger.LOOKUP);
		registration.register(Paintable.BLOCK_LOOKUP);
		registration.register(PhantomInkableBlock.LOOKUP);
		registration.register(RedStringDispenserTarget.LOOKUP);
		registration.register(Wandable.LOOKUP);
		registration.register(WandBindable.LOOKUP);
	}

	@SuppressWarnings("unchecked")
	public static void registerProviders(ApiProviderRegistration registration) {
		BlockEntityType<?>[] bindableFlowers = new BlockEntityType<?>[] {
				// generating flowers
				BotaniaBlockEntities.DANDELIFEON, BotaniaBlockEntities.ENDOFLAME,
				BotaniaBlockEntities.ENTROPINNYUM, BotaniaBlockEntities.GOURMARYLLIS,
				BotaniaBlockEntities.HYDROANGEAS, BotaniaBlockEntities.KEKIMURUS,
				BotaniaBlockEntities.MUNCHDEW, BotaniaBlockEntities.NARSLIMMUS,
				BotaniaBlockEntities.RAFFLOWSIA, BotaniaBlockEntities.ROSA_ARCANA,
				BotaniaBlockEntities.SHULK_ME_NOT, BotaniaBlockEntities.SPECTROLUS,
				BotaniaBlockEntities.THERMALILY,

				// functional flowers
				BotaniaBlockEntities.AGRICARNATION, BotaniaBlockEntities.AGRICARNATION_PETITE,
				BotaniaBlockEntities.BELLETHORNE, BotaniaBlockEntities.BELLETHORNE_PETITE,
				BotaniaBlockEntities.BUBBELL, BotaniaBlockEntities.BUBBELL_PETITE,
				BotaniaBlockEntities.CLAYCONIA, BotaniaBlockEntities.CLAYCONIA_PETITE,
				BotaniaBlockEntities.DAFFOMILL, BotaniaBlockEntities.DREADTHORN,
				BotaniaBlockEntities.EXOFLAME, BotaniaBlockEntities.FALLEN_KANADE,
				BotaniaBlockEntities.HEISEI_DREAM, BotaniaBlockEntities.HOPPERHOCK,
				BotaniaBlockEntities.HOPPERHOCK_PETITE, BotaniaBlockEntities.HYACIDUS,
				BotaniaBlockEntities.JADED_AMARANTHUS, BotaniaBlockEntities.JIYUULIA,
				BotaniaBlockEntities.JIYUULIA_PETITE, BotaniaBlockEntities.LABELLIA,
				BotaniaBlockEntities.LOONIUM, BotaniaBlockEntities.MARIMORPHOSIS,
				BotaniaBlockEntities.MARIMORPHOSIS_PETITE, BotaniaBlockEntities.MEDUMONE,
				BotaniaBlockEntities.ORECHID, BotaniaBlockEntities.ORECHID_IGNEM,
				BotaniaBlockEntities.POLLIDISIAC, BotaniaBlockEntities.RANNUNCARPUS,
				BotaniaBlockEntities.RANNUNCARPUS_PETITE, BotaniaBlockEntities.SPECTRANTHEMUM,
				BotaniaBlockEntities.TANGLEBERRIE, BotaniaBlockEntities.TANGLEBERRIE_PETITE,
				BotaniaBlockEntities.TIGERSEYE, BotaniaBlockEntities.VINCULOTUS
		};

		registration.register(Bound.LOOKUP, List.of(
				blockEntityApiSelf(bindableFlowers),
				blockEntityApiSelf(
						BotaniaBlockEntities.RED_STRINGED_COMPARATOR, BotaniaBlockEntities.RED_STRINGED_CONTAINER,
						BotaniaBlockEntities.RED_STRINGED_DISPENSER, BotaniaBlockEntities.RED_STRINGED_INTERCEPTOR,
						BotaniaBlockEntities.RED_STRINGED_NUTRIFIER, BotaniaBlockEntities.RED_STRINGED_SPOOFER,
						BotaniaBlockEntities.LUMINIZER
				)
		));

		registration.register(EdibleBlockWithEffects.LOOKUP, List.of(
				blockApiSelf(BotaniaBlocks.MUTATED_GRASS_BLOCK, BotaniaBlocks.INFUSED_GRASS_BLOCK)
		));

		// for performance reasons we register the types we know, even though they would be covered by the fallback
		registration.register(ExoflameHeatable.LOOKUP, List.of(
				blockEntityApi(FurnaceExoflameHeatable::new,
						BlockEntityType.FURNACE, BlockEntityType.BLAST_FURNACE, BlockEntityType.SMOKER
				)
		));

		registration.register(HourglassTrigger.LOOKUP, List.of(
				blockEntityApiSelf(BotaniaBlockEntities.ANIMATED_TORCH)
		));

		registration.register(LifeAggregatorCarryable.LOOKUP, List.of(
				blockEntityApi(LifeAggregatorHandler.MonsterSpawnerCarryable::new, BlockEntityType.MOB_SPAWNER),
				blockEntityApi(LifeAggregatorHandler.TrialSpawnerCarryable::new, BlockEntityType.TRIAL_SPAWNER)
		));

		registration.register(ManaCollisionGhost.LOOKUP, List.of(
				blockApiSelf(
						BotaniaBlocks.ABSTRUSE_PLATFORM, BotaniaBlocks.INFRANGIBLE_PLATFORM,
						BotaniaBlocks.MANA_DETECTOR, BotaniaBlocks.MANA_PRISM,
						BotaniaBlocks.SPECTRAL_PLATFORM, BotaniaBlocks.TINY_PLANET
				)
		));

		registration.register(ManaReceiver.LOOKUP, List.of(
				blockEntityApiSelfContext(
						BotaniaBlockEntities.AVATAR, BotaniaBlockEntities.BOTANICAL_BREWERY,
						BotaniaBlockEntities.MANA_SPLITTER, BotaniaBlockEntities.MANA_ENCHANTER,
						BotaniaBlockEntities.MANA_POOL, BotaniaBlockEntities.MANA_FLUXFIELD,
						BotaniaBlockEntities.RUNIC_ALTAR, BotaniaBlockEntities.LIFE_IMBUER,
						BotaniaBlockEntities.MANA_SPREADER, BotaniaBlockEntities.TERRESTRIAL_AGGLOMERATION_PLATE
				),
				blockApiContext(ManaVoidBlock.ManaReceiverImpl::new, BotaniaBlocks.MANA_VOID)
		));

		registration.register(ManaSparkAttachable.LOOKUP, List.of(
				blockEntityApiSelf(
						BotaniaBlockEntities.MANA_ENCHANTER, BotaniaBlockEntities.MANA_POOL,
						BotaniaBlockEntities.TERRESTRIAL_AGGLOMERATION_PLATE
				)
		));

		registration.register(ManaTrigger.LOOKUP, List.of(
				blockEntityApiSelf(
						BotaniaBlockEntities.ANIMATED_TORCH, BotaniaBlockEntities.HOVERING_HOURGLASS,
						BotaniaBlockEntities.MANA_PRISM
				),
				blockApi(DrumBlock.ManaTriggerImpl::new,
						BotaniaBlocks.DRUM_OF_THE_CANOPY, BotaniaBlocks.DRUM_OF_THE_GATHERING,
						BotaniaBlocks.DRUM_OF_THE_WILD
				),
				blockApi(ManastormChargeTrigger::new, BotaniaBlocks.MANASTORM_CHARGE),
				blockApi(ManaDetectorBlock.ManaTriggerImpl::new, BotaniaBlocks.MANA_DETECTOR)
		));

		registration.register(Paintable.BLOCK_LOOKUP, ConventionBasedPaintableBlock
				.findApplicableBlockSets(ConventionBasedPaintableBlock::isKnownSupportedBlock)
				.entrySet().stream()
				.map(ConventionBasedPaintableBlock::definePaintableRegistration)
				.toList()
		);

		registration.register(PhantomInkableBlock.LOOKUP, List.of(
				blockEntityApiSelf(
						BotaniaBlockEntities.LUMINIZER, BotaniaBlockEntities.PLATFORM,
						BotaniaBlockEntities.CORPOREA_CRYSTAL_CUBE
				)
		));

		registration.register(RedStringDispenserTarget.LOOKUP, List.of(
				blockApi(VanillaRedStringDispenserTarget::new, Blocks.DISPENSER, Blocks.DROPPER, Blocks.CRAFTER)
		));

		registration.register(Wandable.LOOKUP, List.of(
				blockEntityApiSelfContext(
						BotaniaBlockEntities.ALFHEIM_PORTAL, BotaniaBlockEntities.ANIMATED_TORCH,
						BotaniaBlockEntities.CORPOREA_CRYSTAL_CUBE, BotaniaBlockEntities.CORPOREA_RETAINER,
						BotaniaBlockEntities.CRAFTY_CRATE, BotaniaBlockEntities.MANA_ENCHANTER,
						BotaniaBlockEntities.EYE_OF_THE_ANCIENTS, BotaniaBlockEntities.HOVERING_HOURGLASS,
						BotaniaBlockEntities.PLATFORM, BotaniaBlockEntities.MANA_POOL,
						BotaniaBlockEntities.RUNIC_ALTAR, BotaniaBlockEntities.MANA_SPREADER,
						BotaniaBlockEntities.SPREADER_TURNTABLE, BotaniaBlockEntities.DAFFOMILL,
						BotaniaBlockEntities.HOPPERHOCK, BotaniaBlockEntities.HOPPERHOCK_PETITE,
						BotaniaBlockEntities.POLLIDISIAC, BotaniaBlockEntities.RANNUNCARPUS,
						BotaniaBlockEntities.RANNUNCARPUS_PETITE
				),
				blockApiContext(ForceRelayBlock.ForceRelayWandable::new, BotaniaBlocks.FORCE_RELAY),
				blockApiContext(ManaEnchanterBlockEntity::createLapisBlockWandable, Blocks.LAPIS_BLOCK)
		));

		registration.register(WandBindable.LOOKUP, List.of(
				blockEntityApiSelfContext(bindableFlowers),
				blockEntityApiSelfContext(BotaniaBlockEntities.LUMINIZER, BotaniaBlockEntities.MANA_SPREADER),
				blockApiContext(ForceRelayBlock.ForceRelayBindable::new, BotaniaBlocks.FORCE_RELAY)
		));
	}

	public static void registerFallbackProviders(ApiProviderRegistration registration) {
		registration.register(ExoflameHeatable.LOOKUP, List.of(
				blockEntityApi(FurnaceExoflameHeatable::new,
						AbstractFurnaceBlockEntity.class::isInstance)
		));

		registration.register(Paintable.BLOCK_LOOKUP, ConventionBasedPaintableBlock
				.findApplicableBlockSets(ConventionBasedPaintableBlock::isThirdPartyBlock)
				.entrySet().stream()
				.map(ConventionBasedPaintableBlock::definePaintableFallbackRegistration)
				.toList()
		);
	}

	private BlockCapabilities() {}

	// helper methods

	public static <A> BlockRegistrationNoContext<A> blockApi(Function<BlockState, @Nullable A> provider,
			Block... blocks) {
		return blockApi((level, pos, state, blockEntity) -> provider.apply(state), blocks);
	}

	public static <A> BlockRegistrationNoContext<A> blockApi(Function<BlockState, @Nullable A> provider,
			Predicate<Block> predicate) {
		return blockApi((level, pos, state, blockEntity) -> provider.apply(state), predicate);
	}

	public static <A> BlockRegistrationNoContext<A> blockApi(BiFunction<Level, BlockPos, @Nullable A> provider,
			Block... blocks) {
		return blockApi((level, pos, state, blockEntity) -> provider.apply(level, pos), blocks);
	}

	public static <A> BlockRegistrationNoContext<A> blockApi(
			Function3<Level, BlockPos, BlockState, @Nullable A> provider, Block... blocks) {
		return blockApi((level, pos, state, blockEntity) -> provider.apply(level, pos, state), blocks);
	}

	public static <A> BlockRegistrationNoContext<A> blockApi(BlockRegistrationNoContext.ProviderBlock<A> provider,
			Block... blocks) {
		return BlockRegistrationNoContext.forBlocks(provider, blocks);
	}

	public static <A> BlockRegistrationNoContext<A> blockApi(BlockRegistrationNoContext.ProviderBlock<A> provider,
			Predicate<Block> predicate) {
		return BlockRegistrationNoContext.forBlockPredicate(provider, predicate);
	}

	@SuppressWarnings("unchecked")
	public static <A> BlockRegistrationNoContext<A> blockApiSelf(Block... blocks) {
		return BlockRegistrationNoContext.forBlocks((level, pos, state, blockEntity) -> (A) state.getBlock(), blocks);
	}

	@SuppressWarnings("unchecked")
	public static <A, E extends BlockEntity> BlockRegistrationNoContext<A> blockEntityApi(
			Function<E, @Nullable A> provider, BlockEntityType<? extends E>... blockEntityType) {
		return BlockRegistrationNoContext.forBlockEntities(be -> provider.apply((E) be), blockEntityType);
	}

	@SuppressWarnings("unchecked")
	public static <A, E extends BlockEntity> BlockRegistrationNoContext<A> blockEntityApi(
			Function<E, @Nullable A> provider, Predicate<BlockEntity> predicate) {
		return BlockRegistrationNoContext.forBlockEntityPredicate(be -> provider.apply((E) be), predicate);
	}

	@SuppressWarnings("unchecked")
	public static <A> BlockRegistrationNoContext<A> blockEntityApiSelf(BlockEntityType<?>... blockEntities) {
		return BlockRegistrationNoContext.forBlockEntities(be -> (A) be, blockEntities);
	}

	public static <A, C> BlockRegistrationWithContext<A, C> blockApiContext(
			BiFunction<Level, BlockPos, @Nullable A> provider, Block... blocks) {
		return blockApiContext((level, pos, state, blockEntity, context) -> provider.apply(level, pos), blocks);
	}

	public static <A, C> BlockRegistrationWithContext<A, C> blockApiContext(
			Function3<Level, BlockPos, BlockState, @Nullable A> provider, Block... blocks) {
		return blockApiContext((level, pos, state, blockEntity, context) -> provider.apply(level, pos, state), blocks);
	}

	public static <A, C> BlockRegistrationWithContext<A, C> blockApiContext(
			Function3<Level, BlockPos, BlockState, @Nullable A> provider, Predicate<Block> predicate) {
		return blockApiContext((level, pos, state, blockEntity, context) -> provider.apply(level, pos, state), predicate);
	}

	private static <A, C> BlockRegistrationWithContext<A, C> blockApiContext(
			BlockRegistrationWithContext.ProviderBlock<A, C> provider, Predicate<Block> predicate) {
		return BlockRegistrationWithContext.forBlockPredicate(provider, predicate);
	}

	public static <A, C> BlockRegistrationWithContext<A, C> blockApiContext(
			BlockRegistrationWithContext.ProviderBlock<A, C> provider, Block... blocks) {
		return BlockRegistrationWithContext.forBlocks(provider, blocks);
	}

	@SuppressWarnings("unchecked")
	public static <A, C> BlockRegistrationWithContext<A, C> blockEntityApiSelfContext(
			BlockEntityType<?>... blockEntities) {
		return BlockRegistrationWithContext.forBlockEntities((blockEntity, context) -> (A) blockEntity, blockEntities);
	}
}
