/*
 * SPDX-License-Identifier: AGPL-3.0-only
 */

package com.fexl.circumnavigate.options.experimental;

import com.fexl.circumnavigate.options.experimental.ExperimentalSettings.GridFit;
import com.fexl.circumnavigate.options.experimental.ExperimentalSettings.StructureMode;
import org.jetbrains.annotations.Nullable;

/**
 * Starting points for testing the experimental features. Used by the settings screen and by the development world
 * properties ({@code -Dcircumnavigate.dev.preset}).
 */
public enum ExperimentalPresets {
	CUSTOM("Custom", "Your own combination.", null),
	OFF("All off (0.7)", "Every experimental feature off: generation is exactly 0.7's.", ExperimentalSettings.DEFAULT),
	SAFE("Safe", "Periodic noise and seam stitching, with structures kept away from the seam.",
		new ExperimentalSettings(
			ExperimentalSettings.Noise.DEFAULT.withEnabled(true),
			ExperimentalSettings.Stitching.DEFAULT.withEnabled(true),
			ExperimentalSettings.Debug.DEFAULT)),
	SEAMLESS("Seamless", "Periodic noise and full seam stitching, including structures that cross the seam.",
		new ExperimentalSettings(
			ExperimentalSettings.Noise.DEFAULT.withEnabled(true),
			new ExperimentalSettings.Stitching(true, true, true, true, true, StructureMode.WRAPPED, 0, GridFit.CHECK_WRAPPED),
			ExperimentalSettings.Debug.DEFAULT)),
	TESTING("Testing", "Seamless, plus all debug tools.",
		new ExperimentalSettings(
			ExperimentalSettings.Noise.DEFAULT.withEnabled(true),
			new ExperimentalSettings.Stitching(true, true, true, true, true, StructureMode.WRAPPED, 0, GridFit.CHECK_WRAPPED),
			new ExperimentalSettings.Debug(true, true, true, true)));

	public final String label;
	public final String description;
	@Nullable public final ExperimentalSettings settings;

	ExperimentalPresets(String label, String description, @Nullable ExperimentalSettings settings) {
		this.label = label;
		this.description = description;
		this.settings = settings;
	}

	public static ExperimentalPresets match(ExperimentalSettings settings) {
		for(ExperimentalPresets preset : values()) {
			if(preset.settings != null && preset.settings.equals(settings)) return preset;
		}
		return CUSTOM;
	}
}
