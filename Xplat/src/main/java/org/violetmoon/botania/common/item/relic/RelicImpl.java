/*
 * This class is distributed as part of the Botania Mod.
 * Get the Source Code in github:
 * https://github.com/Vazkii/Botania
 *
 * Botania is Open Source and distributed under the
 * Botania License: http://botaniamod.net/license.php
 */

package org.violetmoon.botania.common.item.relic;

import java.util.List;
import java.util.UUID;

import net.minecraft.core.RegistryAccess;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import org.violetmoon.botania.api.item.capability.Relic;
import org.violetmoon.botania.client.core.proxy.ClientProxy;
import org.violetmoon.botania.common.BotaniaDamageTypes;
import org.violetmoon.botania.common.advancements.RelicBindTrigger;
import org.violetmoon.botania.common.component.BotaniaDataComponents;

import org.jetbrains.annotations.Nullable;

public class RelicImpl implements Relic {

	private final ItemStack stack;
	@Nullable
	private final ResourceLocation advancementId;

	public RelicImpl(ItemStack stack, @Nullable ResourceLocation advancementId) {
		this.stack = stack;
		this.advancementId = advancementId;
	}

	@Override
	public void bindToUUID(UUID uuid) {
		stack.set(BotaniaDataComponents.SOULBOUND, uuid);
	}

	@Nullable
	@Override
	public UUID getSoulbindUUID() {
		return stack.get(BotaniaDataComponents.SOULBOUND);
	}

	@Nullable
	@Override
	public ResourceLocation getAdvancement() {
		return advancementId;
	}

	@Override
	public void tickBinding(Player player) {
		if (stack.isEmpty()) {
			return;
		}

		if (getSoulbindUUID() == null) {
			bindToUUID(player.getUUID());
			if (player instanceof ServerPlayer serverPlayer) {
				RelicBindTrigger.INSTANCE.trigger(serverPlayer, stack);
			}
		} else if (!isRightPlayer(player) && player.tickCount % 10 == 0 && shouldDamageWrongPlayer()) {
			player.hurt(damageSource(player.level().registryAccess()), 2);
		}
	}

	@Override
	public boolean isRightPlayer(Player player) {
		return player.getUUID().equals(getSoulbindUUID());
	}

	private static DamageSource damageSource(RegistryAccess registryAccess) {
		return BotaniaDamageTypes.Sources.relicDamage(registryAccess);
	}

	public static void addDefaultTooltip(ItemStack stack, List<Component> tooltip) {
		var relic = Relic.LOOKUP.find(stack);
		if (relic == null) {
			return;
		}
		if (relic.getSoulbindUUID() == null) {
			tooltip.add(Component.translatable("botaniamisc.relicUnbound"));
		} else {
			var player = ClientProxy.INSTANCE.getClientPlayer();
			if (player == null || !relic.isRightPlayer(player)) {
				tooltip.add(Component.translatable("botaniamisc.notYourSagittarius"));
			} else {
				tooltip.add(Component.translatable("botaniamisc.relicSoulbound", player.getName()));
			}
		}
	}
}
