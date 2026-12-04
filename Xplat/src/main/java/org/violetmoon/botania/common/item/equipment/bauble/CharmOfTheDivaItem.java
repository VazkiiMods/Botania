/*
 * This class is distributed as part of the Botania Mod.
 * Get the Source Code in github:
 * https://github.com/Vazkii/Botania
 *
 * Botania is Open Source and distributed under the
 * Botania License: http://botaniamod.net/license.php
 */
package org.violetmoon.botania.common.item.equipment.bauble;

import java.util.List;
import java.util.function.Predicate;

import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.TickTask;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;

import org.violetmoon.botania.api.mana.ManaItemHandler;
import org.violetmoon.botania.client.render.AccessoryRenderRegistry;
import org.violetmoon.botania.client.render.AccessoryRenderer;
import org.violetmoon.botania.common.block.entity.flower.functional.HeiseiDreamBlockEntity;
import org.violetmoon.botania.common.handler.BotaniaSounds;
import org.violetmoon.botania.common.handler.EquipmentHandler;
import org.violetmoon.botania.common.item.BotaniaItems;
import org.violetmoon.botania.common.lib.BotaniaTags;
import org.violetmoon.botania.common.proxy.Proxy;
import org.violetmoon.botania.mixin.CreeperAccessor;
import org.violetmoon.botania.mixin.EntityAccessor;
import org.violetmoon.botania.network.clientbound.DivaCharmEffectPacket;
import org.violetmoon.botania.xplat.XplatAbstractions;

public class CharmOfTheDivaItem extends BaubleItem {
	public static final int MANA_COST = 250;
	public static final int CHARM_RANGE = 20;

	public CharmOfTheDivaItem(Properties properties) {
		super(properties);
		Proxy.INSTANCE.runOnClient(() -> () -> AccessoryRenderRegistry.register(this, new Renderer()));
	}

	private static Predicate<Mob> getCharmTargetPredicate(Player player, Mob mobToCharm) {
		return mob -> mob != mobToCharm && mob.isAlive() && mob.canBeSeenAsEnemy() && !mob.isPassengerOfSameVehicle(mobToCharm)
				&& (!(mob instanceof TamableAnimal tamable) || !tamable.isOwnedBy(player))
				&& (mob instanceof Enemy || mob instanceof NeutralMob neutralMob && (neutralMob.isAngryAt(player)
						|| mob.getTarget() instanceof TamableAnimal targetTamable && targetTamable.isOwnedBy(player)));
	}

	private static void charmMobs(ItemStack amulet, Player player, Mob target) {
		if (!ManaItemHandler.instance().requestManaExact(amulet, player, MANA_COST, false)) {
			return;
		}
		if (target.isAlive()
				&& (target instanceof Enemy || target instanceof NeutralMob)
				// don't encourage being a bad pet owner
				&& (!(target instanceof TamableAnimal tamable) || !tamable.isOwnedBy(player))
				// check that target is still nearby, since it was marked some time earlier
				&& player.position().closerThan(target.position(), CHARM_RANGE)) {
			List<Mob> potentialTargets = player.level().getEntitiesOfClass(Mob.class,
					AABB.ofSize(target.position(), 2 * CHARM_RANGE, 2 * CHARM_RANGE, 2 * CHARM_RANGE),
					getCharmTargetPredicate(player, target));
			if (!potentialTargets.isEmpty() && HeiseiDreamBlockEntity.brainwashEntity(target, potentialTargets)) {
				target.heal(target.getMaxHealth());
				((EntityAccessor) target).botania_unsetRemoved();
				if (target instanceof Creeper) {
					((CreeperAccessor) target).botania_setSwell(2);
				}

				ManaItemHandler.instance().requestManaExact(amulet, player, MANA_COST, true);
				player.level().playSound(null, player.getX(), player.getY(), player.getZ(), BotaniaSounds.CHARM_OF_THE_DIVA, SoundSource.PLAYERS, 1F, 1F);
				XplatAbstractions.INSTANCE.sendToTracking(target, new DivaCharmEffectPacket(target.getId()));
			}
		}
	}

	public static void onEntityDamaged(Player player, LivingEntity entity) {
		if (entity instanceof Mob target
				&& !target.level().isClientSide()
				&& !target.getType().is(BotaniaTags.Entities.NOT_CHARMABLE)
				&& Math.random() < 0.6) {
			MinecraftServer server = player.level().getServer();
			ItemStack amulet = EquipmentHandler.findOrEmpty(BotaniaItems.CHARM_OF_THE_DIVA, player);

			if (server != null && !amulet.isEmpty()) {
				// schedule for immediate execution after everything else in this tick
				server.tell(new TickTask(0, () -> charmMobs(amulet, player, target)));
			}
		}
	}

	public static class Renderer implements AccessoryRenderer {
		@Override
		public void doRender(HumanoidModel<?> bipedModel, ItemStack stack, LivingEntity living, PoseStack ms, MultiBufferSource buffers, int light, float limbSwing, float limbSwingAmount, float partialTicks, float ageInTicks, float netHeadYaw, float headPitch) {
			bipedModel.head.translateAndRotate(ms);
			ms.translate(0.15, -0.42, -0.35);
			ms.scale(0.4F, -0.4F, -0.4F);
			Minecraft.getInstance().getItemRenderer().renderStatic(stack, ItemDisplayContext.NONE,
					light, OverlayTexture.NO_OVERLAY, ms, buffers, living.level(), living.getId());
		}
	}
}
