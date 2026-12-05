/*
 * SPDX-License-Identifier: AGPL-3.0-only
 */

package com.fexl.circumnavigate.experimental.stitching;

import com.fexl.circumnavigate.core.DimensionTransformer;

/**
 * Implemented by {@code StaticCache2D} when seam stitching is on. A chunk generation task's cache can hold the real
 * chunk from the other side of the seam; that chunk's own generation steps then ask the cache for its real (wrapped)
 * position, which is resolved to the unwrapped slot it occupies.
 */
public interface StitchingCache {
	void circumnavigate$setTransformer(DimensionTransformer transformer);
}
