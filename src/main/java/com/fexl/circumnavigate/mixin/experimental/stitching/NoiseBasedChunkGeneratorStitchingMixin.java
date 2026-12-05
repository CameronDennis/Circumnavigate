/*
 * SPDX-License-Identifier: AGPL-3.0-only
 */

package com.fexl.circumnavigate.mixin.experimental.stitching;

import com.fexl.circumnavigate.core.DimensionTransformer;
import com.fexl.circumnavigate.experimental.stitching.SeamStitching;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.WorldgenRandom;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Seam stitching (caves): carvers are started from every chunk within 8 chunks of the one being carved, each seeded by
 * its origin chunk. An origin past the seam is seeded with its wrapped position, so it produces the same cave as the
 * real chunk on the other side. The carve itself still uses the unwrapped origin, so the cave lands in the right place
 * relative to the chunk being generated.
 */
@Mixin(NoiseBasedChunkGenerator.class)
public class NoiseBasedChunkGeneratorStitchingMixin {
	@WrapOperation(method = "applyCarvers", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/levelgen/WorldgenRandom;setLargeFeatureSeed(JII)V"))
	private void circumnavigate$wrapCarverSeed(WorldgenRandom random, long seed, int chunkX, int chunkZ, Operation<Void> original, @Local(argsOnly = true) WorldGenRegion level) {
		DimensionTransformer transformer = level.getTransformer();
		if(SeamStitching.carvers(transformer) && (transformer.Chunk.X.isOver(chunkX) || transformer.Chunk.Z.isOver(chunkZ))) {
			SeamStitching.countCarverSeed();
			chunkX = transformer.Chunk.X.wrap(chunkX);
			chunkZ = transformer.Chunk.Z.wrap(chunkZ);
		}
		original.call(random, seed, chunkX, chunkZ);
	}
}
