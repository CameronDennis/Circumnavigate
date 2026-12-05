/*
 * SPDX-License-Identifier: AGPL-3.0-only
 */

package com.fexl.circumnavigate.mixin.experimental.stitching;

import com.fexl.circumnavigate.core.DimensionTransformer;
import com.fexl.circumnavigate.experimental.stitching.SeamStitching;
import com.fexl.circumnavigate.experimental.stitching.StitchingTickAccess;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.ticks.WorldGenTickAccess;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Seam stitching (features): lets a generation region work on both sides of the seam.
 * <ul>
 *     <li>Chunk lookups accept a position on either side of the seam and use the copy nearest the chunk being generated.
 *     With {@link ChunkMapStitchingMixin}, the cached neighbour past the seam is the real chunk on the other side.</li>
 *     <li>Anything a chunk stores with an absolute position (block entities, their pending NBT, entities, scheduled ticks)
 *     is given the wrapped position, so it ends up inside the chunk's own bounds.</li>
 * </ul>
 * Feature code keeps working in unwrapped coordinates; the chunk-local block storage is unaffected because the world
 * width is a whole number of chunks.
 */
@Mixin(WorldGenRegion.class)
public abstract class WorldGenRegionStitchingMixin {
	@Shadow @Final private ChunkAccess center;
	@Shadow @Final private WorldGenTickAccess<Block> blockTicks;
	@Shadow @Final private WorldGenTickAccess<Fluid> fluidTicks;

	@Unique
	private DimensionTransformer circumnavigate$stitchingTransformer() {
		DimensionTransformer transformer = ((WorldGenRegion) (Object) this).getTransformer();
		return SeamStitching.neighbors(transformer) ? transformer : null;
	}

	@Inject(method = "<init>", at = @At("RETURN"))
	private void circumnavigate$linkTickAccess(CallbackInfo ci) {
		WorldGenRegion region = (WorldGenRegion) (Object) this;
		((StitchingTickAccess) this.blockTicks).circumnavigate$setRegion(region);
		((StitchingTickAccess) this.fluidTicks).circumnavigate$setRegion(region);
	}

	//---- Lookups: accept either side of the seam ----

	@ModifyVariable(method = "getChunk(IILnet/minecraft/world/level/chunk/status/ChunkStatus;Z)Lnet/minecraft/world/level/chunk/ChunkAccess;", at = @At("HEAD"), argsOnly = true, ordinal = 0)
	private int circumnavigate$nearestChunkX(int chunkX) {
		DimensionTransformer transformer = circumnavigate$stitchingTransformer();
		return transformer == null ? chunkX : transformer.Chunk.X.unwrap(this.center.getPos().x, chunkX);
	}

	@ModifyVariable(method = "getChunk(IILnet/minecraft/world/level/chunk/status/ChunkStatus;Z)Lnet/minecraft/world/level/chunk/ChunkAccess;", at = @At("HEAD"), argsOnly = true, ordinal = 1)
	private int circumnavigate$nearestChunkZ(int chunkZ) {
		DimensionTransformer transformer = circumnavigate$stitchingTransformer();
		return transformer == null ? chunkZ : transformer.Chunk.Z.unwrap(this.center.getPos().z, chunkZ);
	}

	@ModifyVariable(method = "hasChunk", at = @At("HEAD"), argsOnly = true, ordinal = 0)
	private int circumnavigate$hasChunkX(int chunkX) {
		DimensionTransformer transformer = circumnavigate$stitchingTransformer();
		return transformer == null ? chunkX : transformer.Chunk.X.unwrap(this.center.getPos().x, chunkX);
	}

	@ModifyVariable(method = "hasChunk", at = @At("HEAD"), argsOnly = true, ordinal = 1)
	private int circumnavigate$hasChunkZ(int chunkZ) {
		DimensionTransformer transformer = circumnavigate$stitchingTransformer();
		return transformer == null ? chunkZ : transformer.Chunk.Z.unwrap(this.center.getPos().z, chunkZ);
	}

	/**
	 * The write-radius check measures from the chunk being generated, so it needs the copy of the position nearest to it.
	 */
	@ModifyVariable(method = "ensureCanWrite", at = @At("HEAD"), argsOnly = true)
	private BlockPos circumnavigate$nearestWritePos(BlockPos pos) {
		DimensionTransformer transformer = circumnavigate$stitchingTransformer();
		return transformer == null ? pos : transformer.Block.unwrap(this.center.getPos().getWorldPosition(), pos);
	}

	//---- Stored positions: wrap ----

	@ModifyVariable(method = "setBlock", at = @At("HEAD"), argsOnly = true)
	private BlockPos circumnavigate$wrapSetBlock(BlockPos pos) {
		DimensionTransformer transformer = circumnavigate$stitchingTransformer();
		if(transformer == null || !transformer.Block.isOver(pos)) return pos;
		SeamStitching.countWrappedWrite();
		return transformer.Block.wrap(pos);
	}

	@ModifyVariable(method = "getBlockEntity", at = @At("HEAD"), argsOnly = true)
	private BlockPos circumnavigate$wrapBlockEntity(BlockPos pos) {
		DimensionTransformer transformer = circumnavigate$stitchingTransformer();
		return transformer == null || !transformer.Block.isOver(pos) ? pos : transformer.Block.wrap(pos);
	}

	@Inject(method = "addFreshEntity", at = @At("HEAD"))
	private void circumnavigate$wrapEntity(Entity entity, CallbackInfoReturnable<Boolean> cir) {
		DimensionTransformer transformer = circumnavigate$stitchingTransformer();
		if(transformer == null || !transformer.Vector3D.isOver(entity.position())) return;
		entity.setPos(transformer.Vector3D.wrap(entity.position()));
	}
}
