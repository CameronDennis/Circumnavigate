/*
 * SPDX-License-Identifier: AGPL-3.0-only
 */

package com.fexl.circumnavigate.mixin.experimental.stitching;

import com.fexl.circumnavigate.core.DimensionTransformer;
import com.fexl.circumnavigate.experimental.stitching.SeamStitching;
import com.fexl.circumnavigate.experimental.stitching.StitchingChunkMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectLinkedOpenHashMap;
import net.minecraft.server.level.ChunkHolder;
import net.minecraft.server.level.ChunkMap;
import net.minecraft.server.level.GenerationChunkHolder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

/**
 * Seam stitching (features): when a chunk inside the world gathers its generation neighbours, a neighbour beyond the
 * wrapping bounds resolves to the real chunk on the other side of the seam instead of an empty placeholder (see
 * {@link ChunkGenerationTaskStitchingMixin}). Feature placement that spills across the seam then writes into the
 * chunk the player will actually see.
 */
@Mixin(ChunkMap.class)
public abstract class ChunkMapStitchingMixin implements StitchingChunkMap {
	@Shadow @Final ServerLevel level;
	@Shadow @Final private Long2ObjectLinkedOpenHashMap<ChunkHolder> updatingChunkMap;

	@Shadow public abstract GenerationChunkHolder acquireGeneration(long chunkPos);
	@Shadow public abstract void releaseGeneration(GenerationChunkHolder holder);

	@Override
	public GenerationChunkHolder circumnavigate$swapForWrapped(int chunkX, int chunkZ, GenerationChunkHolder placeholder) {
		DimensionTransformer transformer = this.level.getTransformer();
		long wrapped = ChunkPos.asLong(transformer.Chunk.X.wrap(chunkX), transformer.Chunk.Z.wrap(chunkZ));
		ChunkHolder wrappedHolder = this.updatingChunkMap.get(wrapped);
		if(wrappedHolder == null || wrappedHolder == placeholder || wrappedHolder.getTicketLevel() > placeholder.getTicketLevel()) return placeholder;

		GenerationChunkHolder claimed = this.acquireGeneration(wrapped);
		this.releaseGeneration(placeholder);
		SeamStitching.countNeighborSwap();
		return claimed;
	}
}
