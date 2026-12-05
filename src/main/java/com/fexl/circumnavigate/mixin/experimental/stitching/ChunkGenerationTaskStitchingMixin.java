/*
 * SPDX-License-Identifier: AGPL-3.0-only
 */

package com.fexl.circumnavigate.mixin.experimental.stitching;

import com.fexl.circumnavigate.core.DimensionTransformer;
import com.fexl.circumnavigate.experimental.stitching.SeamStitching;
import com.fexl.circumnavigate.experimental.stitching.StitchingCache;
import com.fexl.circumnavigate.experimental.stitching.StitchingChunkMap;
import net.minecraft.server.level.ChunkGenerationTask;
import net.minecraft.server.level.ChunkMap;
import net.minecraft.server.level.GenerationChunkHolder;
import net.minecraft.server.level.GeneratingChunkMap;
import net.minecraft.util.StaticCache2D;
import net.minecraft.world.level.ChunkPos;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Seam stitching (features): for a chunk inside the world, neighbour slots past the seam are swapped for the real
 * chunks on the other side. The task's own chunk is never swapped, and tasks for placeholder chunks past the seam are
 * left exactly as vanilla, so every chunk's own generation still completes.
 * <p>
 * Vanilla runs each neighbour's earlier generation steps through this cache, so it is also told how to map a swapped
 * neighbour's real position back to its slot (see {@link StaticCache2DStitchingMixin}).
 */
@Mixin(ChunkGenerationTask.class)
public class ChunkGenerationTaskStitchingMixin {
	@Shadow @Final private GeneratingChunkMap chunkMap;
	@Shadow @Final private ChunkPos pos;
	@Shadow @Final private StaticCache2D<GenerationChunkHolder> cache;

	@Inject(method = "<init>", at = @At("RETURN"))
	@SuppressWarnings("unchecked")
	private void circumnavigate$stitchNeighbours(CallbackInfo ci) {
		if(!(this.chunkMap instanceof ChunkMap map)) return;
		DimensionTransformer transformer = map.level.getTransformer();
		if(!SeamStitching.neighbors(transformer) || transformer.Chunk.isOver(this.pos)) return;

		StitchingCache<GenerationChunkHolder> stitchingCache = (StitchingCache<GenerationChunkHolder>) (Object) this.cache;
		StitchingChunkMap stitchingMap = (StitchingChunkMap) map;
		stitchingCache.circumnavigate$setTransformer(transformer);
		stitchingCache.circumnavigate$replace((x, z, holder) -> {
			if(!transformer.Chunk.X.isOver(x) && !transformer.Chunk.Z.isOver(z)) return holder;
			return stitchingMap.circumnavigate$swapForWrapped(x, z, holder);
		});
	}
}
