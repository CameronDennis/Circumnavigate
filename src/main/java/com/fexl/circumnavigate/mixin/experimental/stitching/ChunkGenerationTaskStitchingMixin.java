/*
 * SPDX-License-Identifier: AGPL-3.0-only
 */

package com.fexl.circumnavigate.mixin.experimental.stitching;

import com.fexl.circumnavigate.core.DimensionTransformer;
import com.fexl.circumnavigate.experimental.stitching.SeamStitching;
import com.fexl.circumnavigate.experimental.stitching.StitchingCache;
import net.minecraft.server.level.ChunkGenerationTask;
import net.minecraft.server.level.ChunkMap;
import net.minecraft.server.level.GenerationChunkHolder;
import net.minecraft.server.level.GeneratingChunkMap;
import net.minecraft.util.StaticCache2D;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Seam stitching (features): vanilla runs the earlier steps of each neighbour through the centre chunk's cache. With
 * {@link ChunkMapStitchingMixin} a neighbour can be the real chunk from the other side of the seam, so its lookups use
 * its real position; the cache is told how to map those back (see {@link StaticCache2DStitchingMixin}).
 */
@Mixin(ChunkGenerationTask.class)
public class ChunkGenerationTaskStitchingMixin {
	@Shadow @Final private GeneratingChunkMap chunkMap;
	@Shadow @Final private StaticCache2D<GenerationChunkHolder> cache;

	@Inject(method = "<init>", at = @At("RETURN"))
	private void circumnavigate$stitchCache(CallbackInfo ci) {
		if(!(this.chunkMap instanceof ChunkMap map)) return;
		DimensionTransformer transformer = map.level.getTransformer();
		if(SeamStitching.neighbors(transformer)) ((StitchingCache) (Object) this.cache).circumnavigate$setTransformer(transformer);
	}
}
