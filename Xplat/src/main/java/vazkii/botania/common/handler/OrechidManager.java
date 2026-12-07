/*
 * This class is distributed as part of the Botania Mod.
 * Get the Source Code in github:
 * https://github.com/Vazkii/Botania
 *
 * Botania is Open Source and distributed under the
 * Botania License: http://botaniamod.net/license.php
 */
package vazkii.botania.common.handler;

import com.google.common.collect.ImmutableMap;
import com.google.common.collect.MultimapBuilder;
import com.google.common.collect.SetMultimap;

import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import it.unimi.dsi.fastutil.objects.Object2ReferenceOpenHashMap;

import net.minecraft.core.BlockPos;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import vazkii.botania.api.recipe.OrechidRecipe;
import vazkii.botania.api.recipe.StateIngredient;
import vazkii.botania.xplat.XplatAbstractions;

import java.util.*;
import java.util.function.ToIntFunction;

import static vazkii.botania.common.lib.ResourceLocationHelper.prefix;

public class OrechidManager implements ResourceManagerReloadListener {
	private static final Map<RecipeType<? extends OrechidRecipe>, Map<BlockState, List<? extends OrechidRecipe>>> BY_TYPE = new IdentityHashMap<>();
	private static final Map<RecipeType<? extends OrechidRecipe>, Object2IntOpenHashMap<BlockState>> TOTAL_WEIGHTS_WITHOUT_POSITION = new IdentityHashMap<>();

	public static void registerListener() {
		XplatAbstractions.INSTANCE.registerReloadListener(PackType.SERVER_DATA, prefix("orechid"), new OrechidManager());
	}

	@Override
	public void onResourceManagerReload(@NotNull ResourceManager manager) {
		BY_TYPE.clear();
		TOTAL_WEIGHTS_WITHOUT_POSITION.clear();
	}

	private static <T extends OrechidRecipe> ImmutableMap<BlockState, List<? extends OrechidRecipe>> parseRecipes(
			RecipeManager manager, RecipeType<T> type) {

		// Step 1: Parse all recipe input block states and remember the sets of associated recipe holders per state.
		SetMultimap<BlockState, T> byState = MultimapBuilder.hashKeys().hashSetValues().build();
		List<T> recipes = manager.getAllRecipesFor(type);
		for (T recipe : recipes) {
			StateIngredient input = recipe.getInput();
			// StateIngredients are optimized for recipe viewers, they don't necessarily list all matching states
			for (BlockState inputState : input.getDisplayed()) {
				inputState.getBlock().getStateDefinition().getPossibleStates().stream()
						.filter(input)
						.forEach(state -> byState.put(state, recipe));
			}
		}

		// Step 2: Collapse all identical sets of recipes into immutable list instances and build the immutable map.
		var canonicalRecipeLists = new Object2ReferenceOpenHashMap<Set<T>, List<T>>();
		@SuppressWarnings("UnstableApiUsage")
		ImmutableMap.Builder<BlockState, List<? extends OrechidRecipe>> mapBuilder = ImmutableMap.builderWithExpectedSize(byState.size());
		for (BlockState state : byState.keySet()) {
			Set<T> holders = byState.get(state);
			List<? extends OrechidRecipe> canonicalRecipeList = canonicalRecipeLists.computeIfAbsent(
					holders,
					(Set<T> set) -> List.copyOf(set)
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

}
