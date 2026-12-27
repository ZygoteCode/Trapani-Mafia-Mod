package it.trapanimafia.quotidiano.animali;

import it.trapanimafia.personaggi.fauna.AnimaleEntity;
import it.trapanimafia.personaggi.fauna.AnimaleEntity.Atto;
import it.trapanimafia.world.CityTerrain;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A small animal that goes about on its own feet (phase 32 [AD-55, AD-56]): towards a point, round what is in the way when it can, a step up or down at most. Server thread. */
final class Passo {
	final AnimaleEntity corpo;
	double x, y, z;
	private float verso;
	private int fermo;

	Passo(AnimaleEntity body, double x, double y, double z) {
		corpo = body;
		this.x = x;
		this.y = y;
		this.z = z;
		verso = body.getYRot();
	}

	/** On which height one stands at a point, from a height one is at: a block up or two down; not a number when it is shut. */
	static double suolo(ServerLevel city, double x, double y, double z) {
		for (int up = 1; up >= -2; up--) {
			BlockPos at = BlockPos.containing(x, y + up + 0.01, z), under = at.below();
			VoxelShape here = city.getBlockState(at).getCollisionShape(city, at), floor = city.getBlockState(under).getCollisionShape(city, under);
			if (here.isEmpty() && !floor.isEmpty() && floor.max(net.minecraft.core.Direction.Axis.Y) > 0.4) {
				return under.getY() + floor.max(net.minecraft.core.Direction.Axis.Y);
			}
			if (!here.isEmpty() && here.max(net.minecraft.core.Direction.Axis.Y) <= 0.6 && up <= 0) {
				return at.getY() + here.max(net.minecraft.core.Direction.Axis.Y);
			}
		}
		return Double.NaN;
	}

	/** A step towards a point. @return whether it is there */
	boolean va(ServerLevel city, double tx, double tz, double pace) {
		double dx = tx - x, dz = tz - z, far = Math.hypot(dx, dz);
		if (far < 0.15) {
			sta(null);
			return true;
		}
		double step = Math.min(pace, far);
		for (int turn : new int[] {0, 35, -35, 70, -70}) {
			double a = Math.toRadians(turn), ux = (dx * Math.cos(a) - dz * Math.sin(a)) / far, uz = (dx * Math.sin(a) + dz * Math.cos(a)) / far;
			double nx = x + ux * step, nz = z + uz * step, ny = suolo(city, nx + ux * 0.25, y, nz + uz * 0.25);
			if (!Double.isNaN(ny)) {
				x = nx;
				z = nz;
				y += Math.clamp(ny - y, -0.35, 0.35);
				verso = (float) Math.toDegrees(Math.atan2(-ux, uz));
				fermo = 0;
				corpo.act(Atto.RIPOSO);
				corpo.keep(x, y, z, verso, 24);
				return false;
			}
		}
		fermo++;
		corpo.keep(x, y, z, verso, 10);
		return fermo > 40;
	}

	/** Stays where it is, doing something; null for what it was doing. */
	void sta(Atto what) {
		if (what != null) {
			corpo.act(what);
		}
		corpo.keep(x, y, z, verso, 12);
	}

	/** Looks at a point. */
	void guarda(double tx, double tz) {
		verso = (float) Math.toDegrees(Math.atan2(-(tx - x), tz - z));
	}

	/** Is somewhere else, all at once. */
	void posa(double tx, double ty, double tz) {
		x = tx;
		y = ty;
		z = tz;
	}

	static double terra(double x, double z) {
		return CityTerrain.standY(x, z);
	}
}
