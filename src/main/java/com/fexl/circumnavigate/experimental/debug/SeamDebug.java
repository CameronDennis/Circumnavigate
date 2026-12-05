/*
 * SPDX-License-Identifier: AGPL-3.0-only
 */

package com.fexl.circumnavigate.experimental.debug;

import com.fexl.circumnavigate.core.DimensionTransformer;
import com.fexl.circumnavigate.experimental.stitching.SeamStitching;
import com.fexl.circumnavigate.options.DimensionWrappingSettings;
import com.fexl.circumnavigate.options.experimental.ExperimentalSettings;
import com.fexl.circumnavigate.options.experimental.Experiments;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.levelgen.Heightmap;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;

/**
 * The experimental Debug group: diagnostics for testing the seam. Never changes terrain.
 * <ul>
 *     <li>{@code /circumnavigate seamcheck}: reports where the player is relative to the seam and compares the terrain on
 *     both sides of it.</li>
 *     <li>Seam log: logs the stitching counters every minute while they change, and each structure kept off the seam.</li>
 * </ul>
 * The client half (seam markers, F3 lines) lives in the client source set.
 */
public final class SeamDebug {
	private SeamDebug() {}

	public static final Logger LOGGER = LogManager.getLogger("Circumnavigate Seam");

	private static final int LOG_INTERVAL_TICKS = 20 * 60;
	private static final int COMPARE_HALF_LENGTH = 16;

	private static int tickCounter = 0;
	private static String lastSummary = null;

	public static void register() {
		CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> registerCommand(dispatcher));
		ServerTickEvents.END_SERVER_TICK.register(SeamDebug::tickSeamLog);
	}

	/** Whether the seam log is on for this dimension. */
	public static boolean seamLog(@Nullable DimensionTransformer transformer) {
		ExperimentalSettings.Debug debug = Experiments.debug(transformer);
		return debug != null && debug.seamLog();
	}

	/**
	 * The seam line on the X axis nearest to a (possibly unwrapped, client-side) X block coordinate. Seam lines are at
	 * the lower bound plus any whole number of world widths.
	 */
	public static double nearestSeamX(DimensionWrappingSettings settings, double x) {
		return nearestSeam(settings.xChunkBoundMin() * 16, (settings.xChunkBoundMax() - settings.xChunkBoundMin()) * 16, x);
	}

	public static double nearestSeamZ(DimensionWrappingSettings settings, double z) {
		return nearestSeam(settings.zChunkBoundMin() * 16, (settings.zChunkBoundMax() - settings.zChunkBoundMin()) * 16, z);
	}

	private static double nearestSeam(int min, int width, double coord) {
		return min + Math.round((coord - min) / width) * (double) width;
	}

	private static void tickSeamLog(MinecraftServer server) {
		if(++tickCounter < LOG_INTERVAL_TICKS) return;
		tickCounter = 0;

		boolean on = false;
		for(ServerLevel level : server.getAllLevels()) {
			if(seamLog(level.getTransformer())) { on = true; break; }
		}
		if(!on) return;

		String summary = SeamStitching.summary();
		if(summary.equals(lastSummary)) return;
		lastSummary = summary;
		LOGGER.info("[Seam] Stitching since start-up: {}", summary);
	}

	private static void registerCommand(CommandDispatcher<CommandSourceStack> dispatcher) {
		dispatcher.register(Commands.literal("circumnavigate")
			.requires(source -> source.hasPermission(2))
			.then(Commands.literal("seamcheck").executes(SeamDebug::seamCheck)));
	}

	private static int seamCheck(CommandContext<CommandSourceStack> context) {
		CommandSourceStack source = context.getSource();
		//Uses the command's position, so it also works from the console with "execute positioned ... run".
		ServerLevel level = source.getLevel();
		DimensionTransformer transformer = level.getTransformer();

		if(Experiments.debug(transformer) == null) {
			source.sendFailure(Component.literal("Seam debug is off in " + level.dimension().location() + ". Turn on the Debug group under World Wrapping > Experimental when creating the world."));
			return 0;
		}

		DimensionWrappingSettings settings = transformer.wrappingSettings;
		boolean wrapsX = SeamStitching.wrapsX(transformer);
		boolean wrapsZ = SeamStitching.wrapsZ(transformer);
		BlockPos raw = BlockPos.containing(source.getPosition());
		BlockPos pos = new BlockPos(transformer.Coord.X.wrap(raw.getX()), raw.getY(), transformer.Coord.Z.wrap(raw.getZ()));

		say(source, "Seam check in " + level.dimension().location());
		say(source, "Bounds: X " + (wrapsX ? range(settings.xChunkBoundMin(), settings.xChunkBoundMax()) : "not wrapped")
			+ ", Z " + (wrapsZ ? range(settings.zChunkBoundMin(), settings.zChunkBoundMax()) : "not wrapped"));
		say(source, String.format(Locale.ROOT, "You: block %d %d %d, chunk %d %d", pos.getX(), pos.getY(), pos.getZ(), pos.getX() >> 4, pos.getZ() >> 4));

		int xLow = settings.xChunkBoundMin() * 16, xHigh = settings.xChunkBoundMax() * 16;
		int zLow = settings.zChunkBoundMin() * 16, zHigh = settings.zChunkBoundMax() * 16;
		int toX = wrapsX ? Math.min(pos.getX() - xLow, xHigh - pos.getX()) : Integer.MAX_VALUE;
		int toZ = wrapsZ ? Math.min(pos.getZ() - zLow, zHigh - pos.getZ()) : Integer.MAX_VALUE;
		say(source, "Distance to seam: X " + (wrapsX ? toX + " blocks" : "-") + ", Z " + (wrapsZ ? toZ + " blocks" : "-"));

		ExperimentalSettings.Stitching stitching = Experiments.stitching(transformer);
		if(stitching == null) say(source, "Stitching: off");
		else say(source, "Stitching: on (neighbours " + onOff(stitching.neighbors()) + ", carvers " + onOff(stitching.carvers())
			+ ", biome fuzz " + onOff(stitching.biomeFuzz()) + ", aquifers " + onOff(stitching.aquifers()) + ", structures " + stitching.structures() + ")");
		say(source, "Counters: " + SeamStitching.summary());

		if(!wrapsX && !wrapsZ) return 1;

		//Compare the columns on either side of the nearest seam, along the seam, centred on the player.
		boolean alongZ = toX <= toZ;
		int matched = 0, differentTop = 0, maxDiff = 0, sumDiff = 0;
		BlockPos worst = null;
		int[] seamSky = new int[3], innerSky = new int[3];
		for(int offset = -COMPARE_HALF_LENGTH; offset <= COMPARE_HALF_LENGTH; offset++) {
			BlockPos a, b;
			if(alongZ) {
				int z = wrapsZ ? transformer.Coord.Z.wrap(pos.getZ() + offset) : pos.getZ() + offset;
				a = new BlockPos(xHigh - 1, 0, z);
				b = new BlockPos(xLow, 0, z);
			}
			else {
				int x = wrapsX ? transformer.Coord.X.wrap(pos.getX() + offset) : pos.getX() + offset;
				a = new BlockPos(x, 0, zHigh - 1);
				b = new BlockPos(x, 0, zLow);
			}
			if(!loaded(level, a) || !loaded(level, b)) continue;

			int heightA = level.getHeight(Heightmap.Types.WORLD_SURFACE, a.getX(), a.getZ());
			int heightB = level.getHeight(Heightmap.Types.WORLD_SURFACE, b.getX(), b.getZ());
			int diff = Math.abs(heightA - heightB);
			Block topA = level.getBlockState(a.atY(heightA - 1)).getBlock();
			Block topB = level.getBlockState(b.atY(heightB - 1)).getBlock();

			matched++;
			sumDiff += diff;
			if(topA != topB) differentTop++;
			if(worst == null || diff > maxDiff) {
				maxDiff = diff;
				worst = a.atY(heightA);
			}

			//Sky light in air pockets well below the surface, at the seam and 8 blocks in from it on both sides.
			int in = 8;
			addSkyLight(level, a, heightA, seamSky);
			addSkyLight(level, b, heightB, seamSky);
			addSkyLight(level, alongZ ? a.offset(-in, 0, 0) : a.offset(0, 0, -in), -1, innerSky);
			addSkyLight(level, alongZ ? b.offset(in, 0, 0) : b.offset(0, 0, in), -1, innerSky);
		}

		String seam = alongZ ? "X seam (x " + (xHigh - 1) + " | " + xLow + ")" : "Z seam (z " + (zHigh - 1) + " | " + zLow + ")";
		if(matched == 0) {
			say(source, "Terrain across the " + seam + ": no loaded columns within " + COMPARE_HALF_LENGTH + " blocks of you along it. Move closer to the seam.");
			return 1;
		}
		say(source, String.format(Locale.ROOT, "Terrain across the %s, %d columns: surface height difference mean %.1f, max %d (at %d %d %d); top block differs in %d",
			seam, matched, sumDiff / (double) matched, maxDiff, worst.getX(), worst.getY(), worst.getZ(), differentTop));
		say(source, "Underground sky light (air at least 8 below the surface): " + skyLine("at the seam", seamSky) + "; " + skyLine("8 blocks in", innerSky));
		return 1;
	}

	/** Adds the sky light of the air blocks in a column, from the bottom to 8 blocks below the surface, to {count, sum, at 10 or more}. */
	private static void addSkyLight(ServerLevel level, BlockPos column, int surface, int[] acc) {
		if(surface < 0) surface = level.getHeight(Heightmap.Types.WORLD_SURFACE, column.getX(), column.getZ());
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(column.getX(), 0, column.getZ());
		for(int y = level.getMinBuildHeight(); y < surface - 8; y++) {
			pos.setY(y);
			if(!level.getBlockState(pos).isAir()) continue;
			int light = level.getBrightness(LightLayer.SKY, pos);
			acc[0]++;
			acc[1] += light;
			if(light >= 10) acc[2]++;
		}
	}

	private static String skyLine(String label, int[] acc) {
		if(acc[0] == 0) return label + " no air blocks";
		return String.format(Locale.ROOT, "%s %d air blocks, mean %.1f, %d at 10+", label, acc[0], acc[1] / (double) acc[0], acc[2]);
	}

	private static boolean loaded(ServerLevel level, BlockPos pos) {
		return level.getChunkSource().hasChunk(pos.getX() >> 4, pos.getZ() >> 4);
	}

	private static String range(int minChunk, int maxChunk) {
		return (minChunk * 16) + " to " + (maxChunk * 16) + " (" + ((maxChunk - minChunk) * 16) + " blocks)";
	}

	private static String onOff(boolean value) {
		return value ? "on" : "off";
	}

	private static void say(CommandSourceStack source, String text) {
		source.sendSuccess(() -> Component.literal(text), false);
	}
}
