package it.trapanimafia.armi;

import it.trapanimafia.armi.Catalogo.Arma;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * The safety (phase 29 [AR-3]): as long as there is anybody before the mouth, nearer than half as far again as it reaches and not behind a wall, it is on. It is looked at when one lets one go, and at every moment while one aims, so that one knows
 * it before. Server thread, but for the geometry.
 */
final class Sicura {
	/** How wide it looks beside what is aimed at, in degrees, over what the thing opens by itself; how much farther than it reaches. */
	static final double MARGINE = 4, OLTRE = 1.5;

	private Sicura() {
	}

	/** Whether something as large as {@code radius} round a point is before the mouth: within a cone about where one looks, not farther than {@code reach}. All in blocks but the angle. Pure. */
	static boolean davanti(double[] eye, double[] look, double[] at, double radius, double reach, double degrees) {
		double dx = at[0] - eye[0], dy = at[1] - eye[1], dz = at[2] - eye[2], along = dx * look[0] + dy * look[1] + dz * look[2];
		if (along < -radius || along > reach + radius) {
			return false;
		}
		double off = Math.sqrt(Math.max(0, dx * dx + dy * dy + dz * dz - along * along));
		return off <= radius + Math.max(0, along) * Math.tan(Math.toRadians(degrees));
	}

	/** Who is before the mouth and must not be: the nearest, or null. */
	static Entity chi(ServerLevel city, ServerPlayer p, Vec3 eye, Vec3 look, Arma a, boolean people) {
		double reach = a.raggio() * OLTRE, wide = a.rosa() / 2 + MARGINE;
		double[] from = {eye.x, eye.y, eye.z}, way = {look.x, look.y, look.z};
		Entity best = null;
		double near = Double.MAX_VALUE;
		AABB box = new AABB(eye, eye.add(look.scale(reach))).inflate(2 + reach * Math.tan(Math.toRadians(wide)));
		for (Entity e : city.getEntities(p, box, e -> !e.isSpectator() && e != p.getVehicle())) {
			if (Bersaglio.esito(Bersaglio.di(e), people) != Bersaglio.Esito.BLOCCATO) {
				continue;
			}
			Vec3 mid = e.getBoundingBox().getCenter();
			double far = eye.distanceTo(mid);
			if (far < near && davanti(from, way, new double[] {mid.x, mid.y, mid.z}, Math.max(e.getBbWidth(), e.getBbHeight()) / 2, reach, wide) && siVede(city, p, eye, mid)) {
				best = e;
				near = far;
			}
		}
		return best;
	}

	/** Whether there is no wall between two points; what is less than two blocks behind the first hit counts as seen: nobody trusts the corner of a house. */
	static boolean siVede(ServerLevel city, Entity who, Vec3 from, Vec3 to) {
		HitResult hit = city.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, who));
		return hit.getType() == HitResult.Type.MISS || hit.getLocation().distanceTo(to) < 2;
	}
}
