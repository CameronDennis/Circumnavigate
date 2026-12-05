/*
 * SPDX-License-Identifier: AGPL-3.0-only
 */

package com.fexl.circumnavigate.options.experimental;

import com.fexl.circumnavigate.options.DimensionWrappingSettings;
import com.fexl.circumnavigate.options.WorldWrappingSettings;
import com.fexl.circumnavigate.options.WrappingOptions;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.Map;

/**
 * Development/testing only: wrapping settings for a new world from system properties, so a dedicated server (e.g. the
 * CI smoke test) can create a wrapped world without the client world creation screen. Does nothing unless
 * {@code circumnavigate.dev.width} is set.
 * <ul>
 *     <li>{@code circumnavigate.dev.width}: world width in chunks (both axes)</li>
 *     <li>{@code circumnavigate.dev.offset}: chunk offset of the world centre (default 0). Setting it to half the width
 *     puts the seam through the spawn area.</li>
 *     <li>{@code circumnavigate.dev.preset}: an {@link ExperimentalPresets} name (default OFF)</li>
 * </ul>
 */
public final class DevWorldSettings {
	private DevWorldSettings() {}

	public static @Nullable WorldWrappingSettings fromSystemProperties() {
		String width = System.getProperty("circumnavigate.dev.width");
		if(width == null) return null;

		int halfWidth = Integer.parseInt(width) / 2;
		int offset = Integer.getInteger("circumnavigate.dev.offset", 0);
		ExperimentalPresets preset = ExperimentalPresets.valueOf(System.getProperty("circumnavigate.dev.preset", "OFF"));
		ExperimentalSettings experimental = preset.settings == null ? ExperimentalSettings.DEFAULT : preset.settings;

		DimensionWrappingSettings overworld = new DimensionWrappingSettings(offset - halfWidth, offset + halfWidth, offset - halfWidth, offset + halfWidth,
			DimensionWrappingSettings.Axis.X, 0, true, experimental);
		Map<ResourceKey<Level>, DimensionWrappingSettings> dimensions = Map.of(Level.OVERWORLD, overworld);
		return new WorldWrappingSettings(new WrappingOptions(1), dimensions);
	}
}
