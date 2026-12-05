/*
 * SPDX-License-Identifier: AGPL-3.0-only
 */

package com.fexl.circumnavigate.client.debug;

import com.fexl.circumnavigate.core.DimensionTransformer;
import com.fexl.circumnavigate.experimental.debug.SeamDebug;
import com.fexl.circumnavigate.experimental.stitching.SeamStitching;
import com.fexl.circumnavigate.options.DimensionWrappingSettings;
import com.fexl.circumnavigate.options.experimental.ExperimentalSettings;
import com.fexl.circumnavigate.options.experimental.Experiments;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.particles.ParticleTypes;

/**
 * Debug group, "Seam Markers": while the player is near a seam, draws a curtain of particles along it.
 * Client coordinates are not wrapped, so the seam lines are at the lower bound plus any whole number of world widths.
 */
public final class SeamMarkers {
	private SeamMarkers() {}

	private static final int INTERVAL_TICKS = 4;
	private static final double SHOW_WITHIN = 48;
	private static final int HALF_LENGTH = 24;
	private static final int STEP = 2;
	private static final int[] HEIGHTS = {0, 2};

	private static int tick = 0;

	public static void register() {
		ClientTickEvents.END_CLIENT_TICK.register(SeamMarkers::tick);
	}

	private static void tick(Minecraft minecraft) {
		if(++tick < INTERVAL_TICKS) return;
		tick = 0;

		ClientLevel level = minecraft.level;
		LocalPlayer player = minecraft.player;
		if(level == null || player == null || minecraft.isPaused()) return;

		DimensionTransformer transformer = level.getTransformer();
		ExperimentalSettings.Debug debug = Experiments.debug(transformer);
		if(debug == null || !debug.seamMarkers()) return;

		DimensionWrappingSettings settings = transformer.wrappingSettings;
		double x = player.getX(), y = player.getY(), z = player.getZ();

		if(SeamStitching.wrapsX(transformer)) {
			double seamX = SeamDebug.nearestSeamX(settings, x);
			if(Math.abs(x - seamX) <= SHOW_WITHIN) {
				for(int offset = -HALF_LENGTH; offset <= HALF_LENGTH; offset += STEP) {
					for(int height : HEIGHTS) level.addParticle(ParticleTypes.END_ROD, seamX, y + height, Math.floor(z) + offset + 0.5, 0, 0, 0);
				}
			}
		}

		if(SeamStitching.wrapsZ(transformer)) {
			double seamZ = SeamDebug.nearestSeamZ(settings, z);
			if(Math.abs(z - seamZ) <= SHOW_WITHIN) {
				for(int offset = -HALF_LENGTH; offset <= HALF_LENGTH; offset += STEP) {
					for(int height : HEIGHTS) level.addParticle(ParticleTypes.END_ROD, Math.floor(x) + offset + 0.5, y + height, seamZ, 0, 0, 0);
				}
			}
		}
	}
}
