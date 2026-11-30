/*
 * This class is distributed as part of the Botania Mod.
 * Get the Source Code in github:
 * https://github.com/Vazkii/Botania
 *
 * Botania is Open Source and distributed under the
 * Botania License: http://botaniamod.net/license.php
 */
package org.violetmoon.botania.api.mana.spark;

import java.util.Collection;

import net.minecraft.world.item.ItemStack;

import org.violetmoon.botania.api.entity.SparkEntity;
import org.violetmoon.botania.api.mana.ManaReceiver;
import org.violetmoon.botania.api.mana.capability.ManaSparkAttachable;

import org.jetbrains.annotations.Nullable;

/**
 * An Entity that implements this is considered a Mana Spark.
 */
public interface ManaSpark extends SparkEntity {
	/**
	 * Get the thing this spark is attached to, if any
	 */
	@Nullable
	ManaSparkAttachable getAttachedTile();

	/**
	 * @return The attached mana receiver under the spark, if available
	 */
	@Nullable
	ManaReceiver getAttachedManaReceiver();

	/**
	 * Gets a collection of all Sparks this is tranfering to.
	 */
	Collection<ManaSpark> getOutgoingTransfers();

	/**
	 * Registers the Spark passed in as a Spark meant for mana to be transfered towards.
	 */
	void registerTransfer(ManaSpark entity);

	/**
	 * Forces a check if this spark's receiver might be full.
	 */
	default void checkReceiverFull() {}

	/**
	 * Makes that spark register transfers for all relevant sparks, needs to be called whenever the connected sparks may
	 * change (setNetwork, remove and setUpgrade should already do this)
	 */
	void updateTransfers();

	ItemStack getUpgrade();

	void setUpgrade(ItemStack upgrade);

	/**
	 * See {@link ManaSparkAttachable#areIncomingTransfersDone()}
	 */
	boolean areIncomingTransfersDone();
}
