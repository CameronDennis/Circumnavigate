/*
 * SPDX-License-Identifier: AGPL-3.0-only
 */

package com.fexl.circumnavigate.options.experimental;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * Opt-in experimental world generation features, stored per dimension alongside the wrapping settings.
 * <p>
 * Each group (noise, seam stitching, debug) has a master toggle. When a group is disabled, none of its code runs and
 * the existing Circumnavigate behaviour is used unchanged. Missing fields decode to {@link #DEFAULT} (everything off),
 * so worlds created before these settings existed load exactly as before.
 */
public record ExperimentalSettings(Noise noise, Stitching stitching, Debug debug) {
	public static final ExperimentalSettings DEFAULT = new ExperimentalSettings(Noise.DEFAULT, Stitching.DEFAULT, Debug.DEFAULT);

	public static final Codec<ExperimentalSettings> CODEC = RecordCodecBuilder.create(instance -> instance.group(
			Noise.CODEC.optionalFieldOf("Noise", Noise.DEFAULT).forGetter(ExperimentalSettings::noise),
			Stitching.CODEC.optionalFieldOf("SeamStitching", Stitching.DEFAULT).forGetter(ExperimentalSettings::stitching),
			Debug.CODEC.optionalFieldOf("Debug", Debug.DEFAULT).forGetter(ExperimentalSettings::debug)
		).apply(instance, ExperimentalSettings::new));

	public ExperimentalSettings withNoise(Noise noise) { return new ExperimentalSettings(noise, stitching, debug); }
	public ExperimentalSettings withStitching(Stitching stitching) { return new ExperimentalSettings(noise, stitching, debug); }
	public ExperimentalSettings withDebug(Debug debug) { return new ExperimentalSettings(noise, stitching, debug); }

	/**
	 * Replacement noise generation. Only takes effect when "Wrapped World Gen" is also on.
	 *
	 * @param enabled         master toggle
	 * @param mode            how horizontally periodic noise is produced
	 * @param terrainScale    multiplier on the horizontal frequency of terrain detail noise
	 * @param climateScale    multiplier on the horizontal frequency of climate (biome) noise
	 * @param minRepeats      minimum number of times any octave repeats across the world
	 * @param rounding        how an octave's frequency is adjusted to fit a whole number of periods into the world
	 * @param domainWarp      keep vanilla's horizontal domain warping (shifted noise)
	 * @param warpStrength    multiplier on the domain warp offset
	 * @param verticalBlend   torus modes only: weight of the vertical noise term (0.7 used 0.5)
	 */
	public record Noise(boolean enabled, NoiseMode mode, double terrainScale, double climateScale, int minRepeats, PeriodRounding rounding, boolean domainWarp, double warpStrength, double verticalBlend) {
		public static final Noise DEFAULT = new Noise(false, NoiseMode.PERIODIC_LATTICE, 1.0, 1.0, 1, PeriodRounding.NEAREST, true, 1.0, 0.5);

		public static final Codec<Noise> CODEC = RecordCodecBuilder.create(instance -> instance.group(
				Codec.BOOL.optionalFieldOf("Enabled", DEFAULT.enabled).forGetter(Noise::enabled),
				SettingsEnum.codec(NoiseMode.class, DEFAULT.mode).optionalFieldOf("Mode", DEFAULT.mode).forGetter(Noise::mode),
				Codec.DOUBLE.optionalFieldOf("TerrainScale", DEFAULT.terrainScale).forGetter(Noise::terrainScale),
				Codec.DOUBLE.optionalFieldOf("ClimateScale", DEFAULT.climateScale).forGetter(Noise::climateScale),
				Codec.INT.optionalFieldOf("MinRepeats", DEFAULT.minRepeats).forGetter(Noise::minRepeats),
				SettingsEnum.codec(PeriodRounding.class, DEFAULT.rounding).optionalFieldOf("PeriodRounding", DEFAULT.rounding).forGetter(Noise::rounding),
				Codec.BOOL.optionalFieldOf("DomainWarp", DEFAULT.domainWarp).forGetter(Noise::domainWarp),
				Codec.DOUBLE.optionalFieldOf("WarpStrength", DEFAULT.warpStrength).forGetter(Noise::warpStrength),
				Codec.DOUBLE.optionalFieldOf("VerticalBlend", DEFAULT.verticalBlend).forGetter(Noise::verticalBlend)
			).apply(instance, Noise::new));

		public Noise withEnabled(boolean enabled) {
			return new Noise(enabled, mode, terrainScale, climateScale, minRepeats, rounding, domainWarp, warpStrength, verticalBlend);
		}
	}

	/**
	 * Makes generation steps that span several chunks continue across the wrap seam.
	 *
	 * @param enabled          master toggle
	 * @param neighbors        wrap neighbouring chunk access during generation (trees, ores, other features)
	 * @param carvers          wrap cave and canyon carvers that start in chunks across the seam
	 * @param biomeFuzz        wrap the coordinate hash used to jitter biome borders
	 * @param aquifers         wrap the coordinate hash used to place aquifer centres (ore veins are per-block random and need no stitching)
	 * @param structures       how structures near the seam are handled
	 * @param seamExclusion    chunks from the seam within which structures may not start (AVOID_SEAM)
	 * @param gridFit          how structure placement grids are fitted to the world width
	 */
	public record Stitching(boolean enabled, boolean neighbors, boolean carvers, boolean biomeFuzz, boolean aquifers, StructureMode structures, int seamExclusion, GridFit gridFit) {
		public static final Stitching DEFAULT = new Stitching(false, true, true, true, true, StructureMode.AVOID_SEAM, 4, GridFit.CHECK_WRAPPED);

		public static final Codec<Stitching> CODEC = RecordCodecBuilder.create(instance -> instance.group(
				Codec.BOOL.optionalFieldOf("Enabled", DEFAULT.enabled).forGetter(Stitching::enabled),
				Codec.BOOL.optionalFieldOf("Neighbors", DEFAULT.neighbors).forGetter(Stitching::neighbors),
				Codec.BOOL.optionalFieldOf("Carvers", DEFAULT.carvers).forGetter(Stitching::carvers),
				Codec.BOOL.optionalFieldOf("BiomeFuzz", DEFAULT.biomeFuzz).forGetter(Stitching::biomeFuzz),
				Codec.BOOL.optionalFieldOf("Aquifers", DEFAULT.aquifers).forGetter(Stitching::aquifers),
				SettingsEnum.codec(StructureMode.class, DEFAULT.structures).optionalFieldOf("Structures", DEFAULT.structures).forGetter(Stitching::structures),
				Codec.INT.optionalFieldOf("SeamExclusion", DEFAULT.seamExclusion).forGetter(Stitching::seamExclusion),
				SettingsEnum.codec(GridFit.class, DEFAULT.gridFit).optionalFieldOf("GridFit", DEFAULT.gridFit).forGetter(Stitching::gridFit)
			).apply(instance, Stitching::new));

		public Stitching withEnabled(boolean enabled) {
			return new Stitching(enabled, neighbors, carvers, biomeFuzz, aquifers, structures, seamExclusion, gridFit);
		}
	}

	/**
	 * Diagnostics for testing the seam. These never change generated terrain.
	 *
	 * @param enabled      master toggle
	 * @param seamMarkers  draw a particle line along the seam (client)
	 * @param f3Info       extra noise/seam lines on the F3 screen (client)
	 * @param seamLog      log wrapped neighbour lookups and structures placed across the seam (server)
	 */
	public record Debug(boolean enabled, boolean seamMarkers, boolean f3Info, boolean seamLog) {
		public static final Debug DEFAULT = new Debug(false, true, true, false);

		public static final Codec<Debug> CODEC = RecordCodecBuilder.create(instance -> instance.group(
				Codec.BOOL.optionalFieldOf("Enabled", DEFAULT.enabled).forGetter(Debug::enabled),
				Codec.BOOL.optionalFieldOf("SeamMarkers", DEFAULT.seamMarkers).forGetter(Debug::seamMarkers),
				Codec.BOOL.optionalFieldOf("F3Info", DEFAULT.f3Info).forGetter(Debug::f3Info),
				Codec.BOOL.optionalFieldOf("SeamLog", DEFAULT.seamLog).forGetter(Debug::seamLog)
			).apply(instance, Debug::new));

		public Debug withEnabled(boolean enabled) {
			return new Debug(enabled, seamMarkers, f3Info, seamLog);
		}
	}

	public enum NoiseMode implements SettingsEnum {
		/** Noise lattice indices wrap modulo a per-octave period: true 3D noise with vanilla frequencies. */
		PERIODIC_LATTICE("Periodic lattice"),
		/** 0.7's 4D torus, with the torus radius scaled per octave so feature sizes match vanilla. */
		TORUS_SCALED("Torus, scaled");

		private final String label;
		NoiseMode(String label) { this.label = label; }
		@Override public String label() { return label; }
	}

	public enum PeriodRounding implements SettingsEnum {
		NEAREST("Nearest"), UP("Up"), DOWN("Down");

		private final String label;
		PeriodRounding(String label) { this.label = label; }
		@Override public String label() { return label; }
	}

	public enum StructureMode implements SettingsEnum {
		/** Structures behave as in 0.7. */
		OFF("Unchanged"),
		/** No structure may start within {@code seamExclusion} chunks of the seam. */
		AVOID_SEAM("Keep away from seam"),
		/** Structures may cross the seam; pieces are placed on both sides. */
		WRAPPED("Wrapped (not yet built)");

		private final String label;
		StructureMode(String label) { this.label = label; }
		@Override public String label() { return label; }
	}

	public enum GridFit implements SettingsEnum {
		IGNORE("Ignore (not yet built)"),
		SNAP_SPACING("Snap spacing (not yet built)"),
		CHECK_WRAPPED("Check wrapped cells (not yet built)");

		private final String label;
		GridFit(String label) { this.label = label; }
		@Override public String label() { return label; }
	}
}
