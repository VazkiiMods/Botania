/*
 * This class is distributed as part of the Botania Mod.
 * Get the Source Code in github:
 * https://github.com/Vazkii/Botania
 *
 * Botania is Open Source and distributed under the
 * Botania License: http://botaniamod.net/license.php
 */
package org.violetmoon.botania.common.handler;

import java.util.Collection;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.ToIntFunction;

import net.minecraft.core.BlockPos;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import org.violetmoon.botania.api.recipe.OrechidRecipe;
import org.violetmoon.botania.api.recipe.StateIngredient;
import org.violetmoon.botania.xplat.XplatAbstractions;

import com.google.common.collect.ImmutableMap;
import com.google.common.collect.MultimapBuilder;
import com.google.common.collect.SetMultimap;
import it.unimi.dsi.fastutil.ints.IntIntPair;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import it.unimi.dsi.fastutil.objects.Object2ReferenceOpenHashMap;
import org.jetbrains.annotations.Nullable;

import static org.violetmoon.botania.api.BotaniaAPI.botaniaRL;

public class OrechidManager implements ResourceManagerReloadListener {
	private static final Map<RecipeType<? extends OrechidRecipe>, Map<BlockState, List<? extends OrechidRecipe>>> BY_TYPE = new IdentityHashMap<>();
	private static final Map<RecipeType<? extends OrechidRecipe>, Object2IntOpenHashMap<BlockState>> TOTAL_WEIGHTS_WITHOUT_POSITION = new IdentityHashMap<>();
	private static final Map<RecipeType<? extends OrechidRecipe>, IntIntPair> MANA_COST_RANGES = new IdentityHashMap<>();

	public static void registerListener() {
		XplatAbstractions.INSTANCE.registerReloadListener(PackType.SERVER_DATA, botaniaRL("orechid"), new OrechidManager());
	}

	@Override
	public void onResourceManagerReload(ResourceManager manager) {
		BY_TYPE.clear();
		TOTAL_WEIGHTS_WITHOUT_POSITION.clear();
		MANA_COST_RANGES.clear();
	}

	private static <T extends OrechidRecipe> ImmutableMap<BlockState, List<? extends OrechidRecipe>> parseRecipes(
			RecipeManager manager, RecipeType<T> type) {

		// Step 1: Parse all recipe input block states and remember the sets of associated recipe holders per state.
		SetMultimap<BlockState, RecipeHolder<T>> byState = MultimapBuilder.hashKeys().hashSetValues().build();
		List<RecipeHolder<T>> recipeHolders = manager.getAllRecipesFor(type);
		for (RecipeHolder<T> recipeHolder : recipeHolders) {
			StateIngredient input = recipeHolder.value().getInput();
			// StateIngredients are optimized for recipe viewers, they don't necessarily list all matching states
			input.streamBlockStates()
					.map(BlockState::getBlock)
					.distinct()
					.flatMap(block -> block.getStateDefinition().getPossibleStates().stream())
					.filter(input)
					// we aren't resolving the actual recipes here yet, since holders are cleanly equatable
					.forEach(state -> byState.put(state, recipeHolder));
		}

		// Step 2: Collapse all identical sets of recipes into immutable list instances and build the immutable map.
		var canonicalRecipeLists = new Object2ReferenceOpenHashMap<Set<RecipeHolder<T>>, List<T>>();
		ImmutableMap.Builder<BlockState, List<? extends OrechidRecipe>> mapBuilder = ImmutableMap.builderWithExpectedSize(byState.size());
		for (BlockState state : byState.keySet()) {
			Set<RecipeHolder<T>> holders = byState.get(state);
			List<? extends OrechidRecipe> canonicalRecipeList = canonicalRecipeLists.computeIfAbsent(
					holders,
					(Set<RecipeHolder<T>> set) -> List.copyOf(set.stream().map(RecipeHolder::value).toList())
			);
			mapBuilder.put(state, canonicalRecipeList);
		}

		return mapBuilder.build();
	}

	public static <T extends OrechidRecipe> Collection<T> getMatchingRecipes(
			RecipeManager manager,
			RecipeType<T> type,
			BlockState state) {
		var byState = BY_TYPE.computeIfAbsent(type, t -> parseRecipes(manager, t));

		@SuppressWarnings("unchecked") // we only add T's to this list in parseRecipes
		List<T> result = (List<T>) byState.getOrDefault(state, List.of());
		return result;
	}

	public static int getTotalDisplayWeightAt(Level level, RecipeType<? extends OrechidRecipe> type, BlockState state, @Nullable BlockPos pos) {
		return pos == null
				? getCachedTotalDisplayWeightWithoutPosition(level, type, state)
				: calculateTotalDisplayWeightAtPosition(level, type, state, pos);
	}

	public static int getMinManaCost(Level level, RecipeType<? extends OrechidRecipe> type) {
		return MANA_COST_RANGES.computeIfAbsent(type, t -> calculateManaCostRange(level, t)).firstInt();
	}

	public static int getMaxManaCost(Level level, RecipeType<? extends OrechidRecipe> type) {
		return MANA_COST_RANGES.computeIfAbsent(type, t -> calculateManaCostRange(level, t)).secondInt();
	}

	private static int getCachedTotalDisplayWeightWithoutPosition(Level level, RecipeType<? extends OrechidRecipe> type, BlockState state) {
		final var byState = TOTAL_WEIGHTS_WITHOUT_POSITION.computeIfAbsent(type, t -> new Object2IntOpenHashMap<>());
		return byState.computeIfAbsent(state, s -> calculateTotalDisplayWeightAtPosition(level, type, state, null));
	}

	private static int calculateTotalDisplayWeightAtPosition(Level level, RecipeType<? extends OrechidRecipe> type, BlockState state, @Nullable BlockPos pos) {
		final var recipeList = getMatchingRecipes(level.getRecipeManager(), type, state);
		if (recipeList.isEmpty()) {
			return 0;
		}

		ToIntFunction<OrechidRecipe> weightFunction = pos != null
				? r -> r.getWeight(level, pos)
				: OrechidRecipe::getWeight;
		return recipeList.stream().mapToInt(weightFunction).sum();
	}

	private static IntIntPair calculateManaCostRange(Level level, RecipeType<? extends OrechidRecipe> type) {
		final var recipes = level.getRecipeManager().getAllRecipesFor(type);
		return IntIntPair.of(
				recipes.stream().map(RecipeHolder::value).mapToInt(OrechidRecipe::getManaCost).min().orElse(0),
				recipes.stream().map(RecipeHolder::value).mapToInt(OrechidRecipe::getManaCost).max().orElse(0));
	}

}
