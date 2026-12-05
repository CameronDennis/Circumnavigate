/*
 * SPDX-License-Identifier: AGPL-3.0-only
 */

package com.fexl.circumnavigate.mixin.experimental.stitching;

import com.fexl.circumnavigate.core.DimensionTransformer;
import com.fexl.circumnavigate.experimental.stitching.SeamStitching;
import it.unimi.dsi.fastutil.longs.Long2ObjectLinkedOpenHashMap;
import net.minecraft.server.level.ChunkHolder;
import net.minecraft.server.level.ChunkMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Seam stitching (features): when chunk generation gathers its neighbours, a neighbour beyond the wrapping bounds
 * resolves to the real chunk on the other side of the seam instead of an empty placeholder. Feature placement that
 * spills across the seam then writes into the chunk the player will actually see.
 */
@Mixin(ChunkMap.class)
public abstract class ChunkMapStitchingMixin {
	@Shadow @Final ServerLevel level;
	@Shadow @Final private Long2ObjectLinkedOpenHashMap<ChunkHolder> updatingChunkMap;

	@ModifyVariable(method = "acquireGeneration", at = @At("HEAD"), argsOnly = true)
	private long circumnavigate$wrapGenerationNeighbor(long chunkPos) {
		DimensionTransformer transformer = this.level.getTransformer();
		if(!SeamStitching.neighbors(transformer)) return chunkPos;

		int x = ChunkPos.getX(chunkPos);
		int z = ChunkPos.getZ(chunkPos);
		if(!transformer.Chunk.X.isOver(x) && !transformer.Chunk.Z.isOver(z)) return chunkPos;

		long wrapped = ChunkPos.asLong(transformer.Chunk.X.wrap(x), transformer.Chunk.Z.wrap(z));
		ChunkHolder wrappedHolder = this.updatingChunkMap.get(wrapped);
		ChunkHolder originalHolder = this.updatingChunkMap.get(chunkPos);

		//Only swap when the real chunk is loaded at least as far as the placeholder would have been, so generation
		//never waits on a chunk the ticket system has not scheduled. Otherwise keep the existing behaviour.
		if(wrappedHolder == null) return chunkPos;
		if(originalHolder != null && wrappedHolder.getTicketLevel() > originalHolder.getTicketLevel()) return chunkPos;

		SeamStitching.countNeighborSwap();
		return wrapped;
	}
}
