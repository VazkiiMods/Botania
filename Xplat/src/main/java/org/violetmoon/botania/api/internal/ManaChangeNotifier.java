/*
 * This class is distributed as part of the Botania Mod.
 * Get the Source Code in github:
 * https://github.com/Vazkii/Botania
 *
 * Botania is Open Source and distributed under the
 * Botania License: http://botaniamod.net/license.php
 */
package org.violetmoon.botania.api.internal;

/**
 * (CLAUDE) Marks mana blocks that call {@link WakeHandler#manaChanged} whenever their mana changes or they are loaded.
 * Anything that waits for mana may only sleep next to blocks that implement this; others still have to be polled.
 */
public interface ManaChangeNotifier {}
