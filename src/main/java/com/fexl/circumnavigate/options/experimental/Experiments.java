/*
 * SPDX-License-Identifier: AGPL-3.0-only
 */

package com.fexl.circumnavigate.options.experimental;

import com.fexl.circumnavigate.core.DimensionTransformer;
import org.jetbrains.annotations.Nullable;

/**
 * Entry checks for the experimental feature groups.
 * <p>
 * Every experimental code path starts by asking one of these. A {@code null}/{@code false} answer means the group is
 * off for that dimension and the caller must fall through to the existing Circumnavigate behaviour without running any
 * experimental code.
 */
public final class Experiments {
	private Experiments() {}

	private static boolean wraps(DimensionTransformer transformer) {
		return transformer != null && transformer != DimensionTransformer.DISABLED;
	}

	/**
	 * Noise replacement settings, or {@code null} if off. Requires "Wrapped World Gen", since it replaces that noise.
	 */
	public static ExperimentalSettings.@Nullable Noise noise(@Nullable DimensionTransformer transformer) {
		if(!wraps(transformer) || !transformer.wrappingSettings.useWrappedWorldGen()) return null;
		ExperimentalSettings.Noise noise = transformer.wrappingSettings.experimental().noise();
		return noise.enabled() ? noise : null;
	}

	/**
	 * Seam stitching settings, or {@code null} if off. Works with or without wrapped world gen.
	 */
	public static ExperimentalSettings.@Nullable Stitching stitching(@Nullable DimensionTransformer transformer) {
		if(!wraps(transformer)) return null;
		ExperimentalSettings.Stitching stitching = transformer.wrappingSettings.experimental().stitching();
		return stitching.enabled() ? stitching : null;
	}

	/**
	 * Debug settings, or {@code null} if off.
	 */
	public static ExperimentalSettings.@Nullable Debug debug(@Nullable DimensionTransformer transformer) {
		if(!wraps(transformer)) return null;
		ExperimentalSettings.Debug debug = transformer.wrappingSettings.experimental().debug();
		return debug.enabled() ? debug : null;
	}
}
