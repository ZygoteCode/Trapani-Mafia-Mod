package it.trapanimafia.world.client;

import it.trapanimafia.core.TrapaniConfig;
import it.trapanimafia.world.Pendio;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.gen.Linea;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.QuadEmitter;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.ShadeMode;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

import java.util.function.Predicate;

/** Draws the streets that climb as slopes (phase 32-bis [NC2-13]): the top of a paving leans on its corners, the paint with it, and the wall beside shows what the paving no longer hides. */
final class Pendii {
	private Pendii() {
	}

	/** Whoever puts out the faces of a block. */
	@FunctionalInterface
	interface Modello {
		void facce(QuadEmitter out, BlockState state, Predicate<Direction> culled);
	}

	private static boolean here() {
		ClientLevel level = Minecraft.getInstance().level;
		return level != null && level.dimension() == TrapaniWorld.LEVEL && Pendio.dove() != Linea.Dove.NO && !"no".equals(TrapaniConfig.get().graphics.trueSlopes);
	}

	/** Wheels stand on the slope and not on the box of its highest point. */
	static void ruote() {
		it.trapanimafia.client.mesh.Assetto.suolo((level, pos, state, x, z) -> {
			if (Pendio.puo(state)) {
				return Pendio.sotto(level, x, pos.getY(), z, state);
			}
			var shape = state.getCollisionShape(level, pos);
			return shape.isEmpty() ? Double.NaN : shape.max(Direction.Axis.Y);
		});
	}

	static boolean tocca(BlockAndTintGetter level, BlockPos pos, BlockState state) {
		return here() && (Pendio.puo(state) && Pendio.angoli(level, pos.getX(), pos.getY(), pos.getZ(), state) != null || Pendio.steso(state) && Pendio.scarti(level, pos.getX(), pos.getY(), pos.getZ()) != null);
	}

	/** Draws a block of a street that climbs, or one beside it; false when it is to be drawn as always. */
	static boolean disegna(Modello model, QuadEmitter out, BlockAndTintGetter level, BlockPos pos, BlockState state, Predicate<Direction> culled) {
		if (!here()) {
			return false;
		}
		int x = pos.getX(), y = pos.getY(), z = pos.getZ();
		boolean flat = Pendio.steso(state);
		float[] c = flat ? Pendio.scarti(level, x, y, z) : Pendio.puo(state) ? Pendio.angoli(level, x, y, z, state) : null;
		if (c == null && (flat || !state.canOcclude())) {
			return false;
		}
		int bare = 0;
		for (Direction side : Direction.Plane.HORIZONTAL) {
			bare |= !flat && Pendio.scopre(level, x, y, z, side) ? 1 << side.ordinal() : 0;
		}
		if (c == null && bare == 0) {
			return false;
		}
		int open = bare;
		float high = c == null || flat ? 1 : (float) Pendio.alto(state);
		out.pushTransform(q -> {
			Direction side = q.cullFace();
			if (side != null && (open >> side.ordinal() & 1) == 1) {
				q.cullFace(null);
			}
			if (c != null) {
				for (int i = 0; i < 4; i++) {
					float h = Pendio.tra(c, q.x(i), q.z(i));
					q.pos(i, q.x(i), flat ? q.y(i) + h : q.y(i) / high * h, q.z(i));
				}
				q.shadeMode(ShadeMode.ENHANCED);
			}
			return true;
		});
		try {
			model.facce(out, state, side -> (side == null || (open >> side.ordinal() & 1) == 0) && culled.test(side));
		} finally {
			out.popTransform();
		}
		return true;
	}
}
