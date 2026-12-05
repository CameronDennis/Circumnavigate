/*
 * SPDX-License-Identifier: AGPL-3.0-only
 */

package com.fexl.circumnavigate.experimental.stitching;

import com.fexl.circumnavigate.core.DimensionTransformer;

/**
 * Implemented by {@code StaticCache2D}. Used only when seam stitching is on, for chunk generation task caches.
 */
public interface StitchingCache<T> {
	/**
	 * A neighbour slot can hold the real chunk from the other side of the seam; that chunk's own generation steps then
	 * ask the cache for its real (wrapped) position, which this transformer maps back to the slot.
	 */
	void circumnavigate$setTransformer(DimensionTransformer transformer);

	/** Replaces cache entries in place. */
	void circumnavigate$replace(Replacer<T> replacer);

	@FunctionalInterface
	interface Replacer<T> {
		T replace(int x, int z, T value);
	}
}
