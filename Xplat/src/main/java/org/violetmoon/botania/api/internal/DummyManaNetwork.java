/*
 * This class is distributed as part of the Botania Mod.
 * Get the Source Code in github:
 * https://github.com/Vazkii/Botania
 *
 * Botania is Open Source and distributed under the
 * Botania License: http://botaniamod.net/license.php
 */
package org.violetmoon.botania.api.internal;

import java.util.Collections;
import java.util.Set;

import net.minecraft.world.level.Level;

import org.violetmoon.botania.api.mana.ManaBlockType;
import org.violetmoon.botania.api.mana.ManaCollector;
import org.violetmoon.botania.api.mana.ManaNetworkAction;
import org.violetmoon.botania.api.mana.ManaReceiver;

public class DummyManaNetwork implements ManaNetwork {

	public static final DummyManaNetwork instance = new DummyManaNetwork();

	@Override
	public void clear() {}

	@Override
	public Set<ManaCollector> getAllCollectorsInWorld(Level world) {
		return Collections.emptySet();
	}

	@Override
	public void fireManaNetworkEvent(ManaReceiver thing, ManaBlockType type, ManaNetworkAction action) {

	}

}
