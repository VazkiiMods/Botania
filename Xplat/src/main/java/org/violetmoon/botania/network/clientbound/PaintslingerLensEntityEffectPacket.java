/*
 * This class is distributed as part of the Botania Mod.
 * Get the Source Code in github:
 * https://github.com/Vazkii/Botania
 *
 * Botania is Open Source and distributed under the
 * Botania License: http://botaniamod.net/license.php
 */

package org.violetmoon.botania.network.clientbound;

import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.Level;

import org.violetmoon.botania.client.fx.SparkleParticleData;

import io.netty.buffer.ByteBuf;
import it.unimi.dsi.fastutil.ints.IntImmutableList;
import it.unimi.dsi.fastutil.ints.IntList;

import static org.violetmoon.botania.api.BotaniaAPI.botaniaRL;

public record PaintslingerLensEntityEffectPacket(DyeColor color, IntList entities) implements CustomPacketPayload {

	public static final Type<PaintslingerLensEntityEffectPacket> ID = new Type<>(botaniaRL("pe"));
	public static final StreamCodec<ByteBuf, PaintslingerLensEntityEffectPacket> STREAM_CODEC = StreamCodec.composite(
			DyeColor.STREAM_CODEC, PaintslingerLensEntityEffectPacket::color,
			ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list(1000)), PaintslingerLensEntityEffectPacket::entities,
			(color, entities) -> new PaintslingerLensEntityEffectPacket(color, new IntImmutableList(entities))
	);

	@Override
	public Type<PaintslingerLensEntityEffectPacket> type() {
		return ID;
	}

	public static class Handler {
		public static void handle(PaintslingerLensEntityEffectPacket packet, Player localPlayer) {
			int color = packet.color().getTextureDiffuseColor();
			float r = FastColor.ARGB32.red(color) / 255f;
			float g = FastColor.ARGB32.green(color) / 255f;
			float b = FastColor.ARGB32.blue(color) / 255f;
			Level level = localPlayer.level();
			RandomSource random = level.getRandom();
			int numEntities = packet.entities().size();
			int maxNumParticles = (int) Math.ceil(10 * numEntities / Math.max(1, Math.log(numEntities)));
			for (int i = 0; i < maxNumParticles; i++) {
				int posIndex = random.nextInt(numEntities);
				int entityId = packet.entities().getInt(posIndex);
				Entity entity = level.getEntity(entityId);
				if (entity == null) {
					continue;
				}
				int m = 4 + Mth.log2(posIndex);
				SparkleParticleData data = SparkleParticleData.sparkle(0.6f + random.nextFloat() * 0.5f, r, g, b, m);
				level.addParticle(data,
						entity.getRandomX(1),
						entity.getRandomY(),
						entity.getRandomZ(1),
						0, 0, 0);
			}
		}
	}
}
