/*
 * This class is distributed as part of the Botania Mod.
 * Get the Source Code in github:
 * https://github.com/Vazkii/Botania
 *
 * Botania is Open Source and distributed under the
 * Botania License: http://botaniamod.net/license.php
 */
package org.violetmoon.botania.common.integration.corporea;

import java.util.ArrayDeque;
import java.util.Deque;

import net.minecraft.Util;
import net.minecraft.world.level.Level;

import org.violetmoon.botania.api.corporea.CorporeaNode;
import org.violetmoon.botania.api.corporea.CorporeaNodeDetector;
import org.violetmoon.botania.api.corporea.CorporeaSpark;
import org.violetmoon.botania.common.impl.corporea.DummyCorporeaNode;

/**
 * Responsible for taking a world position and trying to produce an
 * {@link CorporeaNode} from it.
 */
public class CorporeaNodeDetectors {
	// List of detectors, which will be called from left to right. The first nonnull result will be taken as the overall result.
	private static final Deque<CorporeaNodeDetector> DETECTORS = Util.make(new ArrayDeque<>(), d -> {
		d.addLast(new VanillaNodeDetector());
	});

	public static synchronized void register(CorporeaNodeDetector detector) {
		DETECTORS.addFirst(detector);
	}

	public static CorporeaNode findNode(Level world, CorporeaSpark spark) {
		for (CorporeaNodeDetector detector : DETECTORS) {
			CorporeaNode node = detector.getNode(world, spark);
			if (node != null) {
				return node;
			}
		}
		return new DummyCorporeaNode(world, spark.getAttachPos(), spark);
	}
}
