package com.fexl.circumnavigate.mixin.light;

import com.fexl.circumnavigate.core.DimensionTransformer;
import com.fexl.circumnavigate.processing.LightWrapping;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.chunk.LightChunkGetter;
import net.minecraft.world.level.lighting.BlockLightEngine;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Block light across the seam: positions and neighbours are wrapped to the real chunk, so light from a torch next to
 * the seam reaches the other side instead of the empty placeholder chunk past the bounds.
 */
@Mixin(BlockLightEngine.class)
public class BlockLightEngineMixin {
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
}
