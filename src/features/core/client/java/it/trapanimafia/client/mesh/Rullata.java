package it.trapanimafia.client.mesh;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * How far a vehicle has gone and which way it steers, read on the screen from where it is tick after tick (phase 15 [NC3-208, NC3-213]): its wheels roll on the road as much as it moves, backwards too, those in front turn
 * before it does, and what has two wheels leans into the bend.
 */
public final class Rullata {
	private static final Map<Entity, Rullata> ALL = new WeakHashMap<>();
	/** How far the wheels turn and how much a bike leans at the most, in radians; beyond this many blocks a tick it was moved, it did not drive. */
	private static final float STEER = 0.55f, LEAN = 0.24f;
	private static final double JUMP = 4;

	private int tick = Integer.MIN_VALUE;
	private double x, z, gone, goneBefore, turned, turnedBefore;
	private float yaw, steer, steerBefore, lean, leanBefore;

	Rullata() {
	}

	/** Of a vehicle, brought up to this tick. wheelbase is the distance between its axles, in blocks. */
	public static Rullata di(Entity e, float wheelbase) {
		Rullata r = ALL.computeIfAbsent(e, k -> new Rullata());
		r.avanza(e.tickCount, e.getX(), e.getZ(), e.getYRot(), wheelbase);
		return r;
	}

	void avanza(int now, double nx, double nz, float nyaw, float wheelbase) {
		if (now == tick) {
			return;
		}
		double turn = Math.toRadians(nyaw), ahead = (nx - x) * -Math.sin(turn) + (nz - z) * Math.cos(turn);
		boolean on = tick != Integer.MIN_VALUE && now > tick && now - tick <= 5 && Math.abs(nx - x) + Math.abs(nz - z) < JUMP;
		goneBefore = on ? gone : 0;
		turnedBefore = on ? turned : 0;
		steerBefore = steer;
		leanBefore = lean;
		if (on) {
			gone += ahead;
			turned += Math.toRadians(Mth.wrapDegrees(nyaw - yaw));
			double bend = Math.toRadians(Mth.wrapDegrees(nyaw - yaw)), each = 1.0 / (now - tick);
			// at walking pace one tick says little of a bend: the wheels stay as they are
			float want = Math.abs(ahead) > 0.015 ? (float) Math.clamp(Math.atan(wheelbase * bend / ahead), -STEER, STEER) : steer * 0.96f;
			steer += (want - steer) * 0.35f;
			float falls = (float) Math.clamp(ahead * each * bend * each * 400 / 9.8 * 0.4, -LEAN, LEAN);
			lean += (falls - lean) * 0.25f;
		} else {
			gone = turned = steer = lean = steerBefore = leanBefore = 0;
		}
		tick = now;
		x = nx;
		z = nz;
		yaw = nyaw;
	}

	/** How far it has gone since one began to look, in blocks: less when it goes backwards. */
	public double strada(float partial) {
		return Mth.lerp(partial, goneBefore, gone);
	}

	/** How much it has turned since then, in radians: more than nothing to the right. */
	public double voltata(float partial) {
		return Mth.lerp(partial, turnedBefore, turned);
	}

	/** Which way the front wheels are turned, in radians: more than nothing to the right. */
	public float sterzata(float partial) {
		return Mth.lerp(partial, steerBefore, steer);
	}

	/** How much something on two wheels leans, in radians: more than nothing to the right. */
	public float piega(float partial) {
		return Mth.lerp(partial, leanBefore, lean);
	}
}
