/*
 * SPDX-License-Identifier: AGPL-3.0-only
 */

package com.fexl.circumnavigate.mixin.experimental.stitching;

import com.fexl.circumnavigate.core.DimensionTransformer;
import com.fexl.circumnavigate.experimental.stitching.SeamStitching;
import com.fexl.circumnavigate.experimental.stitching.StitchingTickAccess;
import com.fexl.circumnavigate.injected.DimensionTransformerInjector;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.ticks.ScheduledTick;
import net.minecraft.world.ticks.WorldGenTickAccess;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Seam stitching (features): ticks scheduled during generation past the seam (springs, lava pools, etc.) are stored
 * at the wrapped position, inside the chunk that holds the block.
 */
@Mixin(WorldGenTickAccess.class)
public class WorldGenTickAccessStitchingMixin<T> implements StitchingTickAccess {
	@Unique
	private BlockGetter circumnavigate$region;

	@Override
	public void circumnavigate$setRegion(BlockGetter region) {
		this.circumnavigate$region = region;
	}

	@ModifyVariable(method = "schedule", at = @At("HEAD"), argsOnly = true)
	private ScheduledTick<T> circumnavigate$wrapTick(ScheduledTick<T> tick) {
		// Not through BlockGetter: Loom's injected interfaces don't exist at runtime, only our mixin on WorldGenRegion does.
		if(!(this.circumnavigate$region instanceof DimensionTransformerInjector injector)) return tick;
		DimensionTransformer transformer = injector.getTransformer();
		if(!SeamStitching.neighbors(transformer) || !transformer.Block.isOver(tick.pos())) return tick;
		return new ScheduledTick<>(tick.type(), transformer.Block.wrap(tick.pos()), tick.triggerTick(), tick.priority(), tick.subTickOrder());
	}
}
