/*
 * This class is distributed as part of the Botania Mod.
 * Get the Source Code in github:
 * https://github.com/Vazkii/Botania
 *
 * Botania is Open Source and distributed under the
 * Botania License: http://botaniamod.net/license.php
 */

package org.violetmoon.botania.network.clientbound;

import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import org.violetmoon.botania.client.fx.SparkleParticleData;

import io.netty.buffer.ByteBuf;

import static org.violetmoon.botania.api.BotaniaAPI.botaniaRL;

public record PaintslingerLensBlockEffectPacket(DyeColor color, List<BlockPos> positions) implements CustomPacketPayload {

	public static final Type<PaintslingerLensBlockEffectPacket> ID = new Type<>(botaniaRL("pl"));
	public static final StreamCodec<ByteBuf, PaintslingerLensBlockEffectPacket> STREAM_CODEC = StreamCodec.composite(
			DyeColor.STREAM_CODEC, PaintslingerLensBlockEffectPacket::color,
			BlockPos.STREAM_CODEC.apply(ByteBufCodecs.list(1000)), PaintslingerLensBlockEffectPacket::positions,
			PaintslingerLensBlockEffectPacket::new
	);

	@Override
	public Type<PaintslingerLensBlockEffectPacket> type() {
		return ID;
	}

	public static class Handler {
		public static void handle(PaintslingerLensBlockEffectPacket packet, Player localPlayer) {
			int color = packet.color().getTextureDiffuseColor();
			float r = FastColor.ARGB32.red(color) / 255f;
			float g = FastColor.ARGB32.green(color) / 255f;
			float b = FastColor.ARGB32.blue(color) / 255f;
			Level level = localPlayer.level();
			RandomSource random = level.getRandom();
			int numPositions = packet.positions().size();
			int maxNumParticles = (int) Math.ceil(10 * numPositions / Math.max(1, Math.log(numPositions)));
			for (int i = 0; i < maxNumParticles; i++) {
				int posIndex = random.nextInt(numPositions);
				Vec3 pos = Vec3.atLowerCornerOf(packet.positions().get(posIndex).relative(Direction.getRandom(random)));
				int m = 4 + Mth.log2(posIndex);
				SparkleParticleData data = SparkleParticleData.sparkle(0.6f + random.nextFloat() * 0.5f, r, g, b, m);
				level.addParticle(data,
						pos.x() + random.nextDouble(),
						pos.y() + random.nextDouble(),
						pos.z() + random.nextDouble(),
						0, 0, 0);
			}
		}
	}
}
