package com.fexl.circumnavigate.mixin.light;

import com.fexl.circumnavigate.core.DimensionTransformer;
import com.fexl.circumnavigate.processing.LightWrapping;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.LightChunk;
import net.minecraft.world.level.chunk.LightChunkGetter;
import net.minecraft.world.level.lighting.SkyLightEngine;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Sky light across the seam.
 * <p>
 * The chunks just past the bounds are empty placeholders that are never generated, so as far as the light engine can
 * tell they are open to the sky all the way down. Without wrapping, the sky light in them spread sideways into the real
 * chunks along the seam at every depth, lighting up caves there as if they were open to the air.
 * Every position and neighbouring column the sky light engine looks at is wrapped to the real chunk instead.
 */
@Mixin(SkyLightEngine.class)
public class SkyLightEngineMixin {
	@Unique private DimensionTransformer circumnavigate$transformer;
	@Unique private boolean circumnavigate$resolved = false;

	@Unique
	private DimensionTransformer circumnavigate$transformer() {
		if(!circumnavigate$resolved) {
			LightChunkGetter chunkSource = ((LightEngineAccessor) this).getChunkSource();
			circumnavigate$transformer = LightWrapping.resolve(chunkSource);
			circumnavigate$resolved = LightWrapping.isFinal(chunkSource);
		}
		return circumnavigate$transformer;
	}

	@ModifyVariable(method = {"propagateIncrease", "propagateDecrease"}, at = @At("HEAD"), index = 1, argsOnly = true)
	private long wrapBlockPosLong(long pos) {
		DimensionTransformer transformer = circumnavigate$transformer();
		return transformer == null ? pos : transformer.Block.wrap(pos);
	}

	@Redirect(method = {"propagateIncrease", "propagateDecrease"}, at = @At(value = "INVOKE", target = "Lnet/minecraft/core/BlockPos;offset(JLnet/minecraft/core/Direction;)J"))
	private long wrapBlockPosOffsets(long pos, Direction direction) {
		DimensionTransformer transformer = circumnavigate$transformer();
		long offset = BlockPos.offset(pos, direction);
		return transformer == null ? offset : transformer.Block.wrap(offset);
	}

	/**
	 * Neighbouring columns (sky light sources) of a chunk at the seam come from the real chunk on the other side.
	 */
	@WrapOperation(method = "getChunkSources", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/chunk/LightChunkGetter;getChunkForLighting(II)Lnet/minecraft/world/level/chunk/LightChunk;"))
	private LightChunk wrapChunkSources(LightChunkGetter chunkSource, int chunkX, int chunkZ, Operation<LightChunk> original) {
		DimensionTransformer transformer = circumnavigate$transformer();
		if(transformer == null) return original.call(chunkSource, chunkX, chunkZ);
		return original.call(chunkSource, transformer.Chunk.X.wrap(chunkX), transformer.Chunk.Z.wrap(chunkZ));
	}

	/**
	 * Don't light the placeholder chunks past the bounds: they would seed full sky light down their whole height.
	 * Their light is never used once lookups are wrapped, but the light they would push into the real chunks is.
	 */
	@Inject(method = "propagateLightSources", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/lighting/SkyLightSectionStorage;setLightEnabled(JZ)V", shift = At.Shift.AFTER), cancellable = true)
	private void skipPlaceholderChunks(ChunkPos chunkPos, CallbackInfo ci) {
		DimensionTransformer transformer = circumnavigate$transformer();
		if(transformer != null && transformer.Chunk.isOver(chunkPos)) ci.cancel();
	}
}
