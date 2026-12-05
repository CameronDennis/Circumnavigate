/* SPDX-License-Identifier: AGPL-3.0-only */

package com.fexl.circumnavigate.processing;

import com.fexl.circumnavigate.core.DimensionTransformer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.chunk.LightChunkGetter;
import org.jetbrains.annotations.Nullable;

/**
 * Resolves the transformer a light engine should wrap positions with.
 * <p>
 * Only server light engines wrap: the client keeps every chunk at its unwrapped (client copy) position, so its
 * neighbours are already the right ones.
 */
public final class LightWrapping {
	private LightWrapping() {}

	/**
	 * The server level's transformer if it wraps, otherwise {@code null}. Returns {@code null} too while the level has
	 * no transformer yet, so callers should not cache that answer.
	 */
	public static @Nullable DimensionTransformer resolve(LightChunkGetter chunkSource) {
		BlockGetter level = chunkSource.getLevel();
		if(!(level instanceof ServerLevel serverLevel)) return null;
		DimensionTransformer transformer = serverLevel.getTransformer();
		return transformer != null && transformer.isWrapped() ? transformer : null;
	}

	/** Whether the answer for this chunk source can never change (it is not a server level, or its transformer is set). */
	public static boolean isFinal(LightChunkGetter chunkSource) {
		return !(chunkSource.getLevel() instanceof ServerLevel serverLevel) || serverLevel.getTransformer() != null;
	}
}
