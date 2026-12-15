/*
 * This class is distributed as part of the Botania Mod.
 * Get the Source Code in github:
 * https://github.com/Vazkii/Botania
 *
 * Botania is Open Source and distributed under the
 * Botania License: http://botaniamod.net/license.php
 */
package org.violetmoon.botania.common.item;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

import org.violetmoon.botania.api.block.entity.BindableSpecialFlowerBlockEntity;
import org.violetmoon.botania.api.block.entity.FunctionalFlowerBlockEntity;
import org.violetmoon.botania.api.block.entity.GeneratingFlowerBlockEntity;
import org.violetmoon.botania.api.mana.ManaCollector;
import org.violetmoon.botania.api.mana.ManaPool;
import org.violetmoon.botania.api.mana.ManaReceiver;
import org.violetmoon.botania.common.helper.BlockEntityHelper;

public class FloralObedienceStickItem extends Item {

	public FloralObedienceStickItem(Properties props) {
		super(props);
	}

	@Override
	public InteractionResult useOn(UseOnContext ctx) {
		Level world = ctx.getLevel();
		BlockPos pos = ctx.getClickedPos();
		return applyStick(world, pos)
				? InteractionResult.sidedSuccess(world.isClientSide())
				: InteractionResult.PASS;
	}

	public static boolean applyStick(Level world, BlockPos pos) {
		var receiver = ManaReceiver.LOOKUP.find(world, pos, null);
		if (receiver instanceof ManaPool || receiver instanceof ManaCollector) {
			int range = receiver instanceof ManaPool
					? FunctionalFlowerBlockEntity.LINK_RANGE
					: GeneratingFlowerBlockEntity.LINK_RANGE;

			BlockEntityHelper.scanChunkBlockEntities(world,
					BlockEntityHelper.chunksOverlappingCircle(pos, range),
					BlockEntityHelper.radiusSphere(pos, range),
					blockEntity -> blockEntity instanceof BindableSpecialFlowerBlockEntity<?> bindable
							&& bindable.wouldBeValidBinding(pos) ? bindable : null
			).forEach(bindable -> {
				bindable.setBindingPos(pos);
				WandOfTheForestItem.doParticleBeamWithOffset(world, bindable.getBlockPos(), pos);
			});

			return true;
		}
		if (world.getBlockEntity(pos) instanceof BindableSpecialFlowerBlockEntity<?> bindableFlower) {
			if (bindableFlower.getBindingPos() == null) {
				bindableFlower.attemptAutoBinding();
			} else {
				bindableFlower.setBindingPos(null);
			}
			return true;
		}

		return false;
	}
}
