/*
 * This class is distributed as part of the Botania Mod.
 * Get the Source Code in github:
 * https://github.com/Vazkii/Botania
 *
 * Botania is Open Source and distributed under the
 * Botania License: http://botaniamod.net/license.php
 */
package org.violetmoon.botania.common.block.mana;

import java.util.Optional;
import java.util.function.Supplier;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.data.models.model.ModelLocationUtils;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import org.violetmoon.botania.api.block.RedstoneSensitiveBlock;
import org.violetmoon.botania.api.block.state.BotaniaStateProperties;
import org.violetmoon.botania.api.internal.OptionallyColored;
import org.violetmoon.botania.api.mana.BasicLensItem;
import org.violetmoon.botania.api.mana.BurstProperties;
import org.violetmoon.botania.common.block.BotaniaBlocks;
import org.violetmoon.botania.common.block.BotaniaWaterloggedEntityBlock;
import org.violetmoon.botania.common.block.entity.BotaniaBlockEntities;
import org.violetmoon.botania.common.block.entity.mana.ManaSpreaderBlockEntity;
import org.violetmoon.botania.common.handler.BotaniaSounds;
import org.violetmoon.botania.common.helper.ColorHelper;
import org.violetmoon.botania.common.item.CustomCreativeTabContents;
import org.violetmoon.botania.common.item.WandOfTheForestItem;
import org.violetmoon.botania.common.lib.LibBlockNames;

import com.google.common.base.Suppliers;
import org.jetbrains.annotations.Nullable;

public class ManaSpreaderBlock extends BotaniaWaterloggedEntityBlock
		implements OptionallyColored, CustomCreativeTabContents {
	private static final VoxelShape SHAPE = box(2, 2, 2, 14, 14, 14);
	private static final VoxelShape SHAPE_PADDING = box(1, 1, 1, 15, 15, 15);
	private static final VoxelShape SHAPE_SCAFFOLDING = box(0, 0, 0, 16, 16, 16);
	public static final BooleanProperty HAS_SCAFFOLDING = BotaniaStateProperties.HAS_SCAFFOLDING;

	public record SpreaderParameters(int capacity, boolean redstoneTriggered,
			Supplier<BurstProperties> burstPropertiesSupplier, boolean rainbowRendered, int hudColor) {
	}

	public static final int BURST_SIZE_DEFAULT = 160;
	public static final int BURST_SIZE_ELVEN = (int) (1.5 * BURST_SIZE_DEFAULT);
	public static final int BURST_SIZE_GAIA = 4 * BURST_SIZE_DEFAULT;
	public static final int SPREADER_CAPACITY_DEFAULT = 1000;
	public static final int SPREADER_CAPACITY_GAIA = 10 * BURST_SIZE_GAIA;

	public static final SpreaderParameters DEFAULT_SPREADER_PARAMETERS = new SpreaderParameters(SPREADER_CAPACITY_DEFAULT, false,
			() -> new BurstProperties(BURST_SIZE_DEFAULT, 60, 4f, 0f, 1f, 0x20FF20),
			false, 0x00FF00);
	public static final SpreaderParameters PULSE_SPREADER_PARAMETERS = new SpreaderParameters(SPREADER_CAPACITY_DEFAULT, true,
			() -> new BurstProperties(BURST_SIZE_DEFAULT, 60, 4f, 0f, 1f, 0xFF2020),
			false, 0xFF0000);
	public static final SpreaderParameters ELVEN_SPREADER_PARAMETERS = new SpreaderParameters(SPREADER_CAPACITY_DEFAULT, false,
			() -> new BurstProperties(BURST_SIZE_ELVEN, 80, 4f, 0f, 1.25f, 0xFF45C4),
			false, 0xFF00AE);
	public static final SpreaderParameters GAIA_SPREADER_PARAMETERS = new SpreaderParameters(SPREADER_CAPACITY_GAIA, false,
			() -> new BurstProperties(BURST_SIZE_GAIA, 120, 20f, 0f, 2f, 0x20FF20),
			true, 0x00FF00);

	private final SpreaderParameters spreaderParameters;
	@Nullable
	private final DyeColor coverColor;
	@SuppressWarnings("ThisEscapedInObjectConstruction")
	private final Supplier<ResourceLocation> spreaderModelIdSupplier = Suppliers.memoize(
			() -> ModelLocationUtils.getModelLocation(getBaseBlock(this)));
	@SuppressWarnings("ThisEscapedInObjectConstruction")
	private final Supplier<ResourceLocation> coreModelIdSupplier = Suppliers.memoize(
			() -> ModelLocationUtils.getModelLocation(getBaseBlock(this), "_core"));
	@SuppressWarnings("ThisEscapedInObjectConstruction")
	private final Supplier<ResourceLocation> scaffoldingModelIdSupplier = Suppliers.memoize(
			() -> ModelLocationUtils.getModelLocation(getBaseBlock(this), "_scaffolding"));

	public ManaSpreaderBlock(SpreaderParameters spreaderParameters, @Nullable DyeColor coverColor, Properties properties) {
		super(properties);
		this.spreaderParameters = spreaderParameters;
		this.coverColor = coverColor;
		registerDefaultState(defaultBlockState()
				.setValue(HAS_SCAFFOLDING, false)
				.setValue(BlockStateProperties.POWERED, false));
	}

	public static ManaSpreaderBlock getBaseBlock(ManaSpreaderBlock potentiallyCoveredBlock) {
		return BotaniaBlocks.findOptionallyDyedBlock(potentiallyCoveredBlock, null, LibBlockNames.COVERED_INFIX);
	}

	@Override
	public void addToCreativeTab(Item me, CreativeModeTab.Output output) {
		if (me instanceof BlockItem blockItem && blockItem.getBlock() instanceof ManaSpreaderBlock block
				&& block.getCoverColor() != null) {
			// don't add covered spreaders to creative inventory or recipe viewer lists
			return;
		}
		output.accept(me);
	}

	@Override
	public Optional<DyeColor> getOptionalColor() {
		return Optional.ofNullable(coverColor);
	}

	public boolean isCovered() {
		return coverColor != null;
	}

	@Nullable
	public DyeColor getCoverColor() {
		return coverColor;
	}

	// variant value definitions
	public boolean isRedstoneTriggered() {
		return spreaderParameters.redstoneTriggered;
	}

	public boolean isRainbowRendered() {
		return spreaderParameters.rainbowRendered;
	}

	public BurstProperties getDefaultBurstProperties() {
		return spreaderParameters.burstPropertiesSupplier.get();
	}

	public int getManaCapacity() {
		return spreaderParameters.capacity;
	}

	public int getHudColor() {
		return spreaderParameters.hudColor;
	}

	public ResourceLocation getSpreaderModelId() {
		return spreaderModelIdSupplier.get();
	}

	public ResourceLocation getCoreModelId() {
		return coreModelIdSupplier.get();
	}

	public ResourceLocation getScaffoldingModelId() {
		return scaffoldingModelIdSupplier.get();
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder);
		builder.add(HAS_SCAFFOLDING, BlockStateProperties.POWERED);
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		return RedstoneSensitiveBlock.getPoweredStateForPlacement(super.getStateForPlacement(context), context);
	}

	@Override
	public void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighborBlock, BlockPos neighborPos, boolean movedByPiston) {
		RedstoneSensitiveBlock.updateRedstonePower(state, level, pos);
		if (level.getBlockEntity(pos) instanceof ManaSpreaderBlockEntity spreader) {
			spreader.wakeUp();
		}
	}

	@Override
	public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		if (state.getValue(HAS_SCAFFOLDING)) {
			return SHAPE_SCAFFOLDING;
		}
		return coverColor != null ? SHAPE_PADDING : SHAPE;
	}

	@Override
	public VoxelShape getOcclusionShape(BlockState state, BlockGetter level, BlockPos pos) {
		return SHAPE;
	}

	@Override
	public float getShadeBrightness(BlockState state, BlockGetter level, BlockPos pos) {
		return 1.0F;
	}

	@Override
	public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
		// TODO: apply something similar to CrafterBlock placement logic
		Direction orientation = placer == null ? Direction.WEST : Direction.orderedByNearest(placer)[0].getOpposite();
		if (!(level.getBlockEntity(pos) instanceof ManaSpreaderBlockEntity spreader)) {
			return;
		}
		switch (orientation) {
			case DOWN:
				spreader.setXRot(90);
				break;
			case UP:
				spreader.setXRot(-90);
				break;
			case NORTH:
				spreader.setYRot(180);
				break;
			case SOUTH:
				spreader.setYRot(0);
				break;
			case WEST:
				spreader.setYRot(90);
				break;
			case EAST:
				spreader.setYRot(270);
				break;
		}
	}

	@Override
	public RenderShape getRenderShape(BlockState state) {
		return RenderShape.ENTITYBLOCK_ANIMATED;
	}

	@Override
	protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
			Player player, InteractionHand hand, BlockHitResult hitResult) {
		if (!(level.getBlockEntity(pos) instanceof ManaSpreaderBlockEntity spreader)) {
			return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
		}

		if (stack.getItem() instanceof WandOfTheForestItem) {
			return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
		}
		boolean mainHandEmpty = player.getMainHandItem().isEmpty();

		ItemStack lens = spreader.getItemHandler().getItem(0);
		boolean playerHasLens = stack.getItem() instanceof BasicLensItem;
		boolean lensIsSame = playerHasLens && ItemStack.isSameItemSameComponents(stack, lens);
		DyeColor playerWoolColor = ColorHelper.getWoolColor(stack.getItem());
		boolean woolIsSame = playerWoolColor == coverColor;
		boolean playerHasScaffolding = stack.is(Items.SCAFFOLDING);
		boolean shouldInsert = (playerHasLens && !lensIsSame)
				|| (playerWoolColor != null && !woolIsSame)
				|| (playerHasScaffolding && !state.getValue(HAS_SCAFFOLDING));

		if (shouldInsert) {
			if (playerHasLens) {
				ItemStack toInsert = stack.copyWithCount(1);
				if (!lens.isEmpty()) {
					player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player, lens));
				} else if (!player.hasInfiniteMaterials()) {
					stack.shrink(1);
				}
				spreader.getItemHandler().setItem(0, toInsert);
				level.playSound(player, pos, BotaniaSounds.SPREADER_ADD_LENS, SoundSource.BLOCKS, 1F, 1F);
			} else if (playerWoolColor != null) {
				if (coverColor != null) {
					player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player, new ItemStack(ColorHelper.WOOL_MAP.apply(coverColor))));
				} else if (!player.hasInfiniteMaterials()) {
					stack.shrink(1);
				}
				level.setBlockAndUpdate(pos,
						BotaniaBlocks.findOptionallyDyedBlock(this, playerWoolColor, "_covered_")
								.withPropertiesOf(state));
				// need to do this as the client unfortunately deletes its copy of the block entity on block type change
				level.blockEntityChanged(pos);
				level.playSound(player, pos, BotaniaSounds.SPREADER_COVER, SoundSource.BLOCKS, 1F, 1F);
			} else { // playerHasScaffolding
				level.setBlockAndUpdate(pos, state.setValue(HAS_SCAFFOLDING, true));
				level.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));

				if (!player.hasInfiniteMaterials()) {
					stack.shrink(1);
				}

				level.playSound(player, pos, BotaniaSounds.SPREADER_SCAFFOLD, SoundSource.BLOCKS, 1F, 1F);
			}
			return ItemInteractionResult.sidedSuccess(level.isClientSide());
		}

		if (state.getValue(HAS_SCAFFOLDING) && player.isSecondaryUseActive()) {
			ItemStack scaffolding = new ItemStack(Items.SCAFFOLDING);
			if (!player.hasInfiniteMaterials() || !player.getInventory().contains(scaffolding)) {
				player.getInventory().placeItemBackInInventory(scaffolding);
			}
			level.setBlockAndUpdate(pos, state.setValue(HAS_SCAFFOLDING, false));
			level.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));

			level.playSound(player, pos, BotaniaSounds.SPREADER_UN_SCAFFOLD, SoundSource.BLOCKS, 1F, 1F);

			return ItemInteractionResult.sidedSuccess(level.isClientSide());
		}
		if (!lens.isEmpty() && (mainHandEmpty || lensIsSame)) {
			if (!player.hasInfiniteMaterials() || !player.getInventory().contains(lens)) {
				player.getInventory().placeItemBackInInventory(lens);
			}
			spreader.getItemHandler().setItem(0, ItemStack.EMPTY);

			level.playSound(player, pos, BotaniaSounds.SPREADER_REMOVE_LENS, SoundSource.BLOCKS, 1F, 1F);

			return ItemInteractionResult.sidedSuccess(level.isClientSide());
		}
		if (coverColor != null && (mainHandEmpty || woolIsSame)) {
			ItemStack wool = new ItemStack(ColorHelper.WOOL_MAP.apply(coverColor));
			player.getInventory().placeItemBackInInventory(wool);
			level.setBlockAndUpdate(pos,
					BotaniaBlocks.findOptionallyDyedBlock(this, null, "_covered_")
							.withPropertiesOf(state));
			level.blockEntityChanged(pos);
			level.playSound(player, pos, BotaniaSounds.SPREADER_UNCOVER, SoundSource.BLOCKS, 1F, 1F);

			return ItemInteractionResult.sidedSuccess(level.isClientSide());
		}

		return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
	}

	@Override
	public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
		if (state.getBlock() instanceof ManaSpreaderBlock oldBlock
				&& newState.getBlock() instanceof ManaSpreaderBlock newBlock
				&& ManaSpreaderBlock.getBaseBlock(oldBlock) == ManaSpreaderBlock.getBaseBlock(newBlock)) {
			// don't delete block entity if it's the same spreader type
			return;
		}
		Containers.dropContentsOnDestroy(state, newState, level, pos);
		super.onRemove(state, level, pos, newState, movedByPiston);
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new ManaSpreaderBlockEntity(pos, state);
	}

	@Nullable
	@Override
	public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
		return createTickerHelper(type, BotaniaBlockEntities.MANA_SPREADER, ManaSpreaderBlockEntity::commonTick);
	}
}
