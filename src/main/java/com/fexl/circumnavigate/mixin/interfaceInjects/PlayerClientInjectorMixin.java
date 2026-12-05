/*
 * SPDX-License-Identifier: AGPL-3.0-only
 */

package com.fexl.circumnavigate.mixin.interfaceInjects;

import com.fexl.circumnavigate.injected.ServerPlayerInjector;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(ServerPlayer.class)
public class PlayerClientInjectorMixin implements ServerPlayerInjector {
	/*
	 * The position the client believes it is at (which may lie outside the wrapping bounds).
	 * Until a value has been recorded (login, respawn), the player's server-side position is used. The server constructs
	 * a player at world spawn before loading its saved position, so a value captured during construction is stale.
	 */
	@Unique
	private double clientX;
	@Unique
	private double clientZ;
	@Unique
	private boolean hasClientX = false;
	@Unique
	private boolean hasClientZ = false;

	@Unique
	private ServerPlayer thiz() {
		return (ServerPlayer)(Object)this;
	}

	@Override
	public double getClientX() { return hasClientX ? clientX : thiz().getX(); }

	@Override
	public double getClientZ() { return hasClientZ ? clientZ : thiz().getZ(); }

	@Override
	public ChunkPos getClientChunk() {
		//Floor rather than truncate so negative coordinates land in the correct chunk.
		return new ChunkPos(SectionPos.blockToSectionCoord(getClientX()), SectionPos.blockToSectionCoord(getClientZ()));
	}

	@Override
	public BlockPos getClientBlock() { return new BlockPos(Mth.floor(getClientX()), thiz().blockPosition().getY(), Mth.floor(getClientZ())); }

	@Override
	public Vec3 getClientPosition() { return new Vec3(getClientX(), thiz().position().y, getClientZ()); }

	@Override
	public void setClientX(double clientX) {
		this.clientX = clientX;
		this.hasClientX = true;
	}

	@Override
	public void setClientZ(double clientZ) {
		this.clientZ = clientZ;
		this.hasClientZ = true;
	}

}
