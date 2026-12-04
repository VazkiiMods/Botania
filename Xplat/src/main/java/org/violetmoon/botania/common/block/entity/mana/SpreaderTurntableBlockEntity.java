/*
 * This class is distributed as part of the Botania Mod.
 * Get the Source Code in github:
 * https://github.com/Vazkii/Botania
 *
 * Botania is Open Source and distributed under the
 * Botania License: http://botaniamod.net/license.php
 */
package org.violetmoon.botania.common.block.entity.mana;

import com.mojang.blaze3d.platform.Window;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import org.violetmoon.botania.api.block.capabilities.Wandable;
import org.violetmoon.botania.api.block.state.BotaniaStateProperties;
import org.violetmoon.botania.api.client.capability.WandHUD;
import org.violetmoon.botania.client.core.helper.RenderHelper;
import org.violetmoon.botania.common.block.entity.BotaniaBlockEntities;

import org.apache.commons.lang3.StringUtils;
import org.jetbrains.annotations.Nullable;

public class SpreaderTurntableBlockEntity extends BlockEntity implements Wandable {
	// cached state properties
	private boolean powered;
	private int speed;

	public SpreaderTurntableBlockEntity(BlockPos pos, BlockState blockState) {
		super(BotaniaBlockEntities.SPREADER_TURNTABLE, pos, blockState);
		cacheStateProperties(blockState);
	}

	@Override
	@SuppressWarnings("deprecation")
	public void setBlockState(BlockState blockState) {
		super.setBlockState(blockState);
		cacheStateProperties(blockState);
	}

	private void cacheStateProperties(BlockState blockState) {
		powered = blockState.getValue(BlockStateProperties.POWERED);
		speed = blockState.getValue(BotaniaStateProperties.SPEED)
				* (blockState.getValue(BotaniaStateProperties.BACKWARDS) ? -1 : 1);
	}

	public static void commonTick(Level level, BlockPos worldPosition, BlockState state, SpreaderTurntableBlockEntity self) {
		if (self.powered) {
			return;
		}
		BlockEntity tile = level.getBlockEntity(worldPosition.above());
		if (tile instanceof ManaSpreaderBlockEntity spreader) {
			spreader.addYRot(self.speed);
		}
	}

	@Override
	public boolean onUsedByWand(@Nullable Player player, ItemStack wand, Direction side) {
		if ((player != null && player.isSecondaryUseActive()) || (player == null && side == Direction.DOWN)) {
			level.setBlockAndUpdate(getBlockPos(), getBlockState().cycle(BotaniaStateProperties.BACKWARDS));
		} else {
			level.setBlockAndUpdate(getBlockPos(), getBlockState().cycle(BotaniaStateProperties.SPEED));
		}
		return true;
	}

	public static class WandHud implements WandHUD {
		private final SpreaderTurntableBlockEntity turntable;

		public WandHud(SpreaderTurntableBlockEntity turntable) {
			this.turntable = turntable;
		}

		@Override
		public void renderHUD(GuiGraphics gui, Window window, Font font, float partialTick) {
			Component speed = Component
					.literal(StringUtils.repeat(
							turntable.getBlockState().getValue(BotaniaStateProperties.BACKWARDS) ? '<' : '>',
							turntable.getBlockState().getValue(BotaniaStateProperties.SPEED)))
					.withStyle(ChatFormatting.BOLD).withStyle(ChatFormatting.WHITE);

			int strWidth = font.width(speed);
			int x = (window.getGuiScaledWidth() - strWidth) / 2;
			int y = window.getGuiScaledHeight() / 2 + 8;

			RenderHelper.renderHUDBox(gui, x - 2, y, x + strWidth + 2, y + 12);
			gui.drawString(font, speed, x, y + 2, 0xFFFFFF);
		}
	}

}
