/*
 * SPDX-License-Identifier: AGPL-3.0-only
 */

package com.fexl.circumnavigate.mixin.experimental.stitching;

import com.fexl.circumnavigate.core.DimensionTransformer;
import com.fexl.circumnavigate.experimental.stitching.SeamStitching;
import com.fexl.circumnavigate.injected.DimensionTransformerInjector;
import com.fexl.circumnavigate.storage.TransformerRequests;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.biome.BiomeManager;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * Seam stitching (biome edges): biome borders are jittered by a hash of the 4-block biome cell coordinates. Hashing the
 * wrapped cell makes the jitter identical on both sides of the seam. Only the hash input changes; the biome lookup
 * still uses the real position.
 */
@Mixin(BiomeManager.class)
public class BiomeManagerStitchingMixin {
	@Shadow @Final private BiomeManager.NoiseBiomeSource noiseBiomeSource;

	@Unique
	private DimensionTransformer circumnavigate$fuzzTransformer() {
		// Loom's injected interfaces only exist at compile time: at runtime only the classes our mixins target (Level,
		// WorldGenRegion, ...) really implement DimensionTransformerInjector. Calling getTransformer() through
		// BlockGetter on anything else (a ProtoChunk during world generation) throws NoSuchMethodError.
		DimensionTransformer transformer = null;
		if(this.noiseBiomeSource instanceof DimensionTransformerInjector injector) {
			transformer = injector.getTransformer();
		}
		else if(this.noiseBiomeSource instanceof ChunkAccess && TransformerRequests.noiseLevel != null) {
			transformer = TransformerRequests.noiseLevel.getTransformer();
		}
		if(transformer == null) return null;
		return SeamStitching.biomeFuzz(transformer) ? transformer : null;
	}

	@ModifyArg(method = "getBiome", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/biome/BiomeManager;getFiddledDistance(JIIIDDD)D"), index = 1)
	private int circumnavigate$wrapFuzzX(int quartX) {
		DimensionTransformer transformer = circumnavigate$fuzzTransformer();
		return transformer == null ? quartX : SeamStitching.wrapCellX(transformer, quartX, 2);
	}

	@ModifyArg(method = "getBiome", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/biome/BiomeManager;getFiddledDistance(JIIIDDD)D"), index = 3)
	private int circumnavigate$wrapFuzzZ(int quartZ) {
		DimensionTransformer transformer = circumnavigate$fuzzTransformer();
		return transformer == null ? quartZ : SeamStitching.wrapCellZ(transformer, quartZ, 2);
	}
}
