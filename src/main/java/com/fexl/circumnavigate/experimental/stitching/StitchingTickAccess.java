/*
 * SPDX-License-Identifier: AGPL-3.0-only
 */

package com.fexl.circumnavigate.experimental.stitching;

import net.minecraft.world.level.BlockGetter;

/**
 * Implemented on {@code WorldGenTickAccess} so it can find the wrapping settings of the region that owns it.
 */
public interface StitchingTickAccess {
	void circumnavigate$setRegion(BlockGetter region);
}
