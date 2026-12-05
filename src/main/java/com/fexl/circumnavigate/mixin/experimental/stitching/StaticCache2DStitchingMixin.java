/*
 * SPDX-License-Identifier: AGPL-3.0-only
 */

package com.fexl.circumnavigate.mixin.experimental.stitching;

import com.fexl.circumnavigate.core.DimensionTransformer;
import com.fexl.circumnavigate.experimental.stitching.StitchingCache;
import net.minecraft.util.StaticCache2D;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Seam stitching (features): a position outside the cache that lies inside it once unwrapped around the cache centre
 * returns that slot. Only caches created by a chunk generation task with stitching on have a transformer; every other
 * cache behaves exactly as vanilla.
 */
@Mixin(StaticCache2D.class)
public abstract class StaticCache2DStitchingMixin<T> implements StitchingCache<T> {
	@Shadow @Final private int minX;
	@Shadow @Final private int minZ;
	@Shadow @Final private int sizeX;
	@Shadow @Final private int sizeZ;
	@Shadow @Final private Object[] cache;

	@Shadow public abstract boolean contains(int x, int z);
	@Shadow public abstract T get(int x, int z);

	@Unique private DimensionTransformer circumnavigate$transformer;

	@Override
	public void circumnavigate$setTransformer(DimensionTransformer transformer) {
		this.circumnavigate$transformer = transformer;
	}

	@Override
	@SuppressWarnings("unchecked")
	public void circumnavigate$replace(Replacer<T> replacer) {
		for(int x = this.minX; x < this.minX + this.sizeX; x++) {
			for(int z = this.minZ; z < this.minZ + this.sizeZ; z++) {
				int index = (x - this.minX) * this.sizeZ + (z - this.minZ);
				this.cache[index] = replacer.replace(x, z, (T) this.cache[index]);
			}
		}
	}

	@Inject(method = "get", at = @At("HEAD"), cancellable = true)
	private void circumnavigate$getUnwrapped(int x, int z, CallbackInfoReturnable<T> cir) {
		DimensionTransformer transformer = this.circumnavigate$transformer;
		if(transformer == null || this.contains(x, z)) return;

		int unwrappedX = transformer.Chunk.X.unwrap(this.minX + this.sizeX / 2, x);
		int unwrappedZ = transformer.Chunk.Z.unwrap(this.minZ + this.sizeZ / 2, z);
		if((unwrappedX != x || unwrappedZ != z) && this.contains(unwrappedX, unwrappedZ)) cir.setReturnValue(this.get(unwrappedX, unwrappedZ));
	}
}
