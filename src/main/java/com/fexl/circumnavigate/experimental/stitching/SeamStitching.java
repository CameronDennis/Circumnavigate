/*
 * SPDX-License-Identifier: AGPL-3.0-only
 */

package com.fexl.circumnavigate.experimental.stitching;

import com.fexl.circumnavigate.core.CoordinateConstants;
import com.fexl.circumnavigate.core.DimensionTransformer;
import com.fexl.circumnavigate.options.DimensionWrappingSettings;
import com.fexl.circumnavigate.options.experimental.ExperimentalSettings;
import com.fexl.circumnavigate.options.experimental.Experiments;
import org.jetbrains.annotations.Nullable;

import java.util.concurrent.atomic.AtomicLong;

/**
 * Shared checks and coordinate helpers for the seam stitching experiment.
 * Every method returns the input unchanged (or {@code false}) when the corresponding toggle is off.
 */
public final class SeamStitching {
	private SeamStitching() {}

	//Counters reported by the debug seam log. Cheap enough to keep unconditionally while a group is on.
	public static final AtomicLong NEIGHBOR_SWAPS = new AtomicLong();
	public static final AtomicLong WRAPPED_WRITES = new AtomicLong();
	public static final AtomicLong CARVER_SEEDS = new AtomicLong();
	public static final AtomicLong STRUCTURES_SKIPPED = new AtomicLong();

	public static void countNeighborSwap() { NEIGHBOR_SWAPS.incrementAndGet(); }
	public static void countWrappedWrite() { WRAPPED_WRITES.incrementAndGet(); }
	public static void countCarverSeed() { CARVER_SEEDS.incrementAndGet(); }
	public static void countStructureSkipped() { STRUCTURES_SKIPPED.incrementAndGet(); }

	/** Totals since start-up, across all levels. */
	public static String summary() {
		return NEIGHBOR_SWAPS.get() + " neighbour swaps, " + WRAPPED_WRITES.get() + " wrapped writes, " + CARVER_SEEDS.get() + " carver seeds, " + STRUCTURES_SKIPPED.get() + " structures kept off the seam";
	}

	public static boolean neighbors(@Nullable DimensionTransformer transformer) {
		ExperimentalSettings.Stitching s = Experiments.stitching(transformer);
		return s != null && s.neighbors();
	}

	public static boolean carvers(@Nullable DimensionTransformer transformer) {
		ExperimentalSettings.Stitching s = Experiments.stitching(transformer);
		return s != null && s.carvers();
	}

	public static boolean biomeFuzz(@Nullable DimensionTransformer transformer) {
		ExperimentalSettings.Stitching s = Experiments.stitching(transformer);
		return s != null && s.biomeFuzz();
	}

	public static boolean aquifers(@Nullable DimensionTransformer transformer) {
		ExperimentalSettings.Stitching s = Experiments.stitching(transformer);
		return s != null && s.aquifers();
	}

	public static boolean wrapsX(DimensionTransformer transformer) {
		DimensionWrappingSettings s = transformer.wrappingSettings;
		return s.xChunkBoundMin() != -CoordinateConstants.DISABLING_CHUNK_POS && s.xChunkBoundMax() != CoordinateConstants.DISABLING_CHUNK_POS;
	}

	public static boolean wrapsZ(DimensionTransformer transformer) {
		DimensionWrappingSettings s = transformer.wrappingSettings;
		return s.zChunkBoundMin() != -CoordinateConstants.DISABLING_CHUNK_POS && s.zChunkBoundMax() != CoordinateConstants.DISABLING_CHUNK_POS;
	}

	/**
	 * Wraps a coordinate measured in cells of {@code cellSize} blocks (e.g. 4 for biome quarts, 16 for aquifer cells).
	 * The world width is a whole number of chunks, so it is always a whole number of these cells.
	 */
	public static int wrapCellX(DimensionTransformer transformer, int cell, int cellShift) {
		if(!wrapsX(transformer)) return cell;
		return transformer.Coord.X.wrap(cell << cellShift) >> cellShift;
	}

	public static int wrapCellZ(DimensionTransformer transformer, int cell, int cellShift) {
		if(!wrapsZ(transformer)) return cell;
		return transformer.Coord.Z.wrap(cell << cellShift) >> cellShift;
	}

	/**
	 * Distance in chunks from a chunk to the nearest seam on any wrapping axis, or {@link Integer#MAX_VALUE} if neither axis wraps.
	 */
	public static int chunksToSeam(DimensionTransformer transformer, int chunkX, int chunkZ) {
		DimensionWrappingSettings s = transformer.wrappingSettings;
		int distance = Integer.MAX_VALUE;
		if(wrapsX(transformer)) {
			int x = transformer.Chunk.X.wrap(chunkX);
			distance = Math.min(distance, Math.min(x - s.xChunkBoundMin(), s.xChunkBoundMax() - 1 - x));
		}
		if(wrapsZ(transformer)) {
			int z = transformer.Chunk.Z.wrap(chunkZ);
			distance = Math.min(distance, Math.min(z - s.zChunkBoundMin(), s.zChunkBoundMax() - 1 - z));
		}
		return distance;
	}
}
