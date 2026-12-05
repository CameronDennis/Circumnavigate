/*
 * SPDX-License-Identifier: AGPL-3.0-only
 */

package com.fexl.circumnavigate.mixin.experimental.stitching;

import com.fexl.circumnavigate.core.DimensionTransformer;
import com.fexl.circumnavigate.experimental.debug.SeamDebug;
import com.fexl.circumnavigate.experimental.debug.SeamDebug;
import com.fexl.circumnavigate.experimental.stitching.SeamStitching;
import com.fexl.circumnavigate.options.experimental.ExperimentalSettings;
import com.fexl.circumnavigate.options.experimental.Experiments;
import com.fexl.circumnavigate.storage.TransformerRequests;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ChunkGenerator;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Seam stitching (structures, "Keep away from seam"): no structure may start within the configured number of chunks of
 * the seam, so no structure is cut off by it.
 */
@Mixin(ChunkGenerator.class)
public class ChunkGeneratorStitchingMixin {
	@Inject(method = "tryGenerateStructure", at = @At("HEAD"), cancellable = true)
	private void circumnavigate$avoidSeam(CallbackInfoReturnable<Boolean> cir, @Local(argsOnly = true) ChunkPos chunkPos) {
		if(TransformerRequests.noiseLevel == null) return;
		DimensionTransformer transformer = TransformerRequests.noiseLevel.getTransformer();
		ExperimentalSettings.Stitching stitching = Experiments.stitching(transformer);
		if(stitching == null || stitching.structures() != ExperimentalSettings.StructureMode.AVOID_SEAM) return;

		if(SeamStitching.chunksToSeam(transformer, chunkPos.x, chunkPos.z) < stitching.seamExclusion()) {
			SeamStitching.countStructureSkipped();
			if(SeamDebug.seamLog(transformer)) SeamDebug.LOGGER.info("[Seam] Kept a structure start off the seam at chunk {}", chunkPos);
			cir.setReturnValue(false);
		}
	}
}
