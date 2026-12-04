/*
 * This class is distributed as part of the Botania Mod.
 * Get the Source Code in github:
 * https://github.com/Vazkii/Botania
 *
 * Botania is Open Source and distributed under the
 * Botania License: http://botaniamod.net/license.php
 */
package org.violetmoon.botania.client.core.proxy;

import java.time.LocalDateTime;
import java.time.Month;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.Supplier;

import net.minecraft.client.Camera;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import org.violetmoon.botania.client.core.handler.BossBarHandler;
import org.violetmoon.botania.client.fx.BoltParticleOptions;
import org.violetmoon.botania.client.fx.BoltRenderer;
import org.violetmoon.botania.common.entity.GaiaGuardianEntity;
import org.violetmoon.botania.common.item.SextantItem;
import org.violetmoon.botania.common.proxy.Proxy;
import org.violetmoon.botania.mixin.client.MultiblockVisualizationHandlerMixin;
import org.violetmoon.botania.xplat.BotaniaConfig;

import vazkii.patchouli.api.IMultiblock;
import vazkii.patchouli.api.PatchouliAPI;
import vazkii.patchouli.client.handler.MultiblockVisualizationHandler;

import org.jetbrains.annotations.Nullable;
import org.jetbrains.annotations.UnknownNullability;
import org.lwjgl.glfw.GLFW;

public class ClientProxy implements Proxy {
	private static boolean initialized;
	public static boolean jingleTheBells = false;
	public static boolean dootDoot = false;

	@UnknownNullability
	public static KeyMapping CORPOREA_REQUEST;

	public static void initKeybindings(Consumer<KeyMapping> consumer) {
		CORPOREA_REQUEST = new KeyMapping("key.botania_corporea_request", GLFW.GLFW_KEY_C, "key.categories.botania");
		consumer.accept(CORPOREA_REQUEST);
	}

	public static void initSeasonal() {
		if (!initialized && BotaniaConfig.client().enableSeasonalFeatures()) {
			LocalDateTime now = LocalDateTime.now();
			if (now.getMonth() == Month.DECEMBER && now.getDayOfMonth() >= 16 || now.getMonth() == Month.JANUARY && now.getDayOfMonth() <= 2) {
				ClientProxy.jingleTheBells = true;
			}
			if (now.getMonth() == Month.OCTOBER) {
				ClientProxy.dootDoot = true;
			}
		}
		initialized = true;
	}

	@Override
	public void runOnClient(Supplier<Runnable> s) {
		s.get().run();
	}

	@UnknownNullability
	@Override
	public Player getClientPlayer() {
		return Minecraft.getInstance().player;
	}

	@Override
	public void lightningFX(Level level, Vec3 vectorStart, Vec3 vectorEnd, float ticksPerMeter, long seed, int colorOuter, int colorInner) {
		// todo wip, params are ignored
		BoltRenderer.INSTANCE.add(level, new BoltParticleOptions(vectorStart, vectorEnd).size(0.08F),
				Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(false));
	}

	@Override
	public void addBoss(GaiaGuardianEntity boss) {
		BossBarHandler.bosses.add(boss);
	}

	@Override
	public void removeBoss(GaiaGuardianEntity boss) {
		BossBarHandler.bosses.remove(boss);
	}

	@Override
	public int getClientRenderDistance() {
		return Minecraft.getInstance().options.renderDistance().get();
	}

	@Override
	public void addParticleForceNear(Level world, ParticleOptions particleData, double x, double y, double z, double xSpeed, double ySpeed, double zSpeed) {
		Camera info = Minecraft.getInstance().gameRenderer.getMainCamera();
		if (info.isInitialized() && info.getPosition().distanceToSqr(x, y, z) <= 1024.0D) {
			world.addParticle(particleData, true, x, y, z, xSpeed, ySpeed, zSpeed);
		}
	}

	@Override
	public void showMultiblock(IMultiblock mb, Component name, BlockPos anchor, Rotation rot) {
		PatchouliAPI.get().showMultiblock(mb, name, anchor, rot);
	}

	@Override
	public void clearSextantMultiblock() {
		IMultiblock mb = PatchouliAPI.get().getCurrentMultiblock();
		if (mb != null && mb.getID().equals(SextantItem.MULTIBLOCK_ID)) {
			PatchouliAPI.get().clearMultiblock();
		}
	}

	@Override
	public BlockPos getMultiblockAnchor() {
		return MultiblockVisualizationHandlerMixin.botania_getPos();
	}

	@Override
	public void setMultiblockAnchor(BlockPos anchor) {
		MultiblockVisualizationHandler.anchorTo(anchor, Rotation.NONE);
	}

	@Nullable
	@Override
	public HitResult getClientHit() {
		return Minecraft.getInstance().hitResult;
	}

	@Override
	public Locale getLocale() {
		final String languageCode = Minecraft.getInstance().getLanguageManager().getSelected();
		final var parts = languageCode.split("_", 3);
		return parts.length > 2
				? Locale.of(parts[0], parts[1], parts[2])
				: parts.length == 2 ? Locale.of(parts[0], parts[1]) : Locale.of(languageCode);
	}

	@Override
	public boolean hasShiftDown() {
		return Screen.hasShiftDown();
	}
}
