/*
 * SPDX-License-Identifier: AGPL-3.0-only
 */

package com.fexl.circumnavigate.experimental.stitching;

import net.minecraft.server.level.GenerationChunkHolder;

/**
 * Implemented by {@code ChunkMap}.
 */
public interface StitchingChunkMap {
	/**
	 * For a generation neighbour past the seam: claims and returns the real chunk on the other side instead of the
	 * placeholder, releasing the placeholder's claim. Returns the placeholder unchanged if the real chunk is not loaded
	 * at least as far, so generation never waits on a chunk the ticket system has not scheduled.
	 */
	GenerationChunkHolder circumnavigate$swapForWrapped(int chunkX, int chunkZ, GenerationChunkHolder placeholder);
}
