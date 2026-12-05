/*
 * SPDX-License-Identifier: AGPL-3.0-only
 */

package com.fexl.circumnavigate.mixin.experimental.stitching;

import com.fexl.circumnavigate.core.DimensionTransformer;
import com.fexl.circumnavigate.experimental.stitching.SeamStitching;
import com.fexl.circumnavigate.storage.TransformerRequests;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.Aquifer;
import net.minecraft.world.level.levelgen.PositionalRandomFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Seam stitching (aquifers): each aquifer cell (16 x 12 x 16 blocks) picks its centre from a random seeded by the cell's
 * grid position. Seeding with the wrapped cell gives cells across the seam the same centre and water level as the
 * matching cell on the other side. The centre is still offset from the unwrapped cell, so distances stay correct.
 */
@Mixin(Aquifer.NoiseBasedAquifer.class)
public class NoiseBasedAquiferStitchingMixin {
	@WrapOperation(method = "computeSubstance", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/levelgen/PositionalRandomFactory;at(III)Lnet/minecraft/util/RandomSource;"))
	private RandomSource circumnavigate$wrapAquiferCell(PositionalRandomFactory factory, int cellX, int cellY, int cellZ, Operation<RandomSource> original) {
		DimensionTransformer transformer = TransformerRequests.noiseLevel == null ? null : TransformerRequests.noiseLevel.getTransformer();
		if(SeamStitching.aquifers(transformer)) {
			cellX = SeamStitching.wrapCellX(transformer, cellX, 4);
			cellZ = SeamStitching.wrapCellZ(transformer, cellZ, 4);
		}
		return original.call(factory, cellX, cellY, cellZ);
	}
}
