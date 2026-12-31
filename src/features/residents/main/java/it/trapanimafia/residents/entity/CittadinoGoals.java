package it.trapanimafia.residents.entity;

import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.sim.PlaceBook;
import it.trapanimafia.world.geo.TrapaniGrid;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;

/** AI goals of citizens: reach the place of the current activity, roam there, flee when attacked. */
final class CittadinoGoals {
	private CittadinoGoals() {
	}

	/** Walks to the activity target. Long trips go through intermediate steps of ~24 blocks. */
	static final class WalkToTarget extends Goal {
		private final CittadinoEntity npc;
		private int repath;
		private Vec3 lastPos = Vec3.ZERO;
		private int sinceMove;

		WalkToTarget(CittadinoEntity npc) {
			this.npc = npc;
			setFlags(EnumSet.of(Flag.MOVE));
		}

		@Override
		public boolean canUse() {
			return npc.panicTicks <= 0 && !npc.ascolta() && !npc.atTarget(npc.place() == null ? 2 : TakePlace.NEAR);
		}

		@Override
		public boolean canContinueToUse() {
			return npc.panicTicks <= 0 && !npc.ascolta() && !npc.atTarget(npc.place() == null ? 0.5 : TakePlace.NEAR - 4);
		}

		@Override
		public void start() {
			repath = 0;
			path();
		}

		@Override
		public void tick() {
			if (--repath <= 0 || npc.getNavigation().isDone()) {
				path();
			}
			if (npc.position().distanceToSqr(lastPos) < 0.25) {
				if (++sinceMove > 100) {
					npc.stuckTicks += 100;
					sinceMove = 0;
				}
			} else {
				sinceMove = 0;
				npc.stuckTicks = 0;
				lastPos = npc.position();
			}
		}

		private void path() {
			repath = 40;
			double tx = npc.target().getX() + 0.5, tz = npc.target().getZ() + 0.5;
			double dx = tx - npc.getX(), dz = tz - npc.getZ();
			double dist = Math.sqrt(dx * dx + dz * dz);
			double speed = npc.activity() == Activity.PASSEGGIATA ? 0.75 : 1.0;
			if (dist > 40) {
				tx = npc.getX() + dx / dist * 24;
				tz = npc.getZ() + dz / dist * 24;
			}
			int y = dist > 40 || npc.place() == null ? it.trapanimafia.world.CityTerrain.standY(tx, tz) : npc.target().getY();
			if (!npc.getNavigation().moveTo(tx, y, tz, speed)) {
				npc.stuckTicks += 20;
			}
		}

		@Override
		public void stop() {
			npc.getNavigation().stop();
		}
	}

	/** Roams around the place: strolls between nearby passeggiata spots, chats at the bar, shops at the market. */
	static final class Roam extends Goal {
		private final CittadinoEntity npc;
		private int cooldown;

		Roam(CittadinoEntity npc) {
			this.npc = npc;
			setFlags(EnumSet.of(Flag.MOVE));
		}

		@Override
		public boolean canUse() {
			if (npc.panicTicks > 0 || npc.place() != null || !npc.atTarget(1) || npc.speaking() || npc.ascolta()) {
				return false;
			}
			if (--cooldown > 0) {
				return false;
			}
			cooldown = 80 + npc.getRandom().nextInt(140);
			return npc.getRandom().nextInt(3) != 0;
		}

		@Override
		public void start() {
			double tx, tz;
			it.trapanimafia.residents.sim.Paesani.Gente home = it.trapanimafia.residents.sim.Paesani.of(npc.getUUID());
			if (npc.activity() == Activity.PASSEGGIATA && npc.getRandom().nextBoolean()) {
				PlaceBook.Place next = PlaceBook.nearAmong((home == null ? PlaceBook.get() : home.places()).strollSpots, npc.getBlockX(), npc.getBlockZ(), 4,
						npc.getRandom().nextInt(4));
				if (next != null && next.distanceSq(npc.target().getX(), npc.target().getZ()) < 30 * 30) {
					tx = next.x() + 0.5;
					tz = next.z() + 0.5;
				} else {
					tx = npc.target().getX() + 0.5 + npc.getRandom().nextInt(npc.roam() * 2 + 1) - npc.roam();
					tz = npc.target().getZ() + 0.5 + npc.getRandom().nextInt(npc.roam() * 2 + 1) - npc.roam();
				}
			} else {
				tx = npc.target().getX() + 0.5 + npc.getRandom().nextInt(npc.roam() * 2 + 1) - npc.roam();
				tz = npc.target().getZ() + 0.5 + npc.getRandom().nextInt(npc.roam() * 2 + 1) - npc.roam();
			}
			npc.getNavigation().moveTo(tx, it.trapanimafia.world.CityTerrain.standY(tx, tz), tz, 0.6);
		}

		@Override
		public boolean canContinueToUse() {
			return npc.panicTicks <= 0 && !npc.getNavigation().isDone();
		}
	}

	/**
	 * Goes to its own place indoors and keeps it: behind the counter, looking at who comes; at a table, at a desk, on a bench of the
	 * church, sitting.
	 */
	static final class TakePlace extends Goal {
		/** From how far it looks for the way to the place itself; farther off it walks towards it ({@link WalkToTarget}). */
		static final double NEAR = 26;
		private final CittadinoEntity npc;
		private int repath, tries;

		TakePlace(CittadinoEntity npc) {
			this.npc = npc;
			setFlags(EnumSet.of(Flag.MOVE, Flag.JUMP));
		}

		@Override
		public boolean canUse() {
			return npc.place() != null && npc.panicTicks <= 0 && npc.following() == null && npc.atTarget(NEAR);
		}

		@Override
		public boolean canContinueToUse() {
			return canUse();
		}

		@Override
		public void start() {
			repath = 0;
			tries = 0;
		}

		@Override
		public boolean requiresUpdateEveryTick() {
			return true;
		}

		@Override
		public void tick() {
			var place = npc.place();
			if (place == null) { // given up since the last look: whether to go on is asked only every other tick
				npc.getNavigation().stop();
				return;
			}
			if (npc.ascolta() && !npc.inPlace()) {
				npc.getNavigation().stop(); // the counter can wait: somebody is asking for something
				return;
			}
			if (npc.inPlace()) {
				npc.stuckTicks = 0;
				if (!npc.seated()) {
					npc.getNavigation().stop();
					float way = npc.standing(place.yaw());
					npc.setYRot(way);
					npc.setYBodyRot(way);
				}
				return;
			}
			double dx = npc.getX() - (place.x() + 0.5), dz = npc.getZ() - (place.z() + 0.5), d = dx * dx + dz * dz;
			if (npc.carrozzina() && d < 1.7 * 1.7) {
				npc.giveUpPlace(); // beside the chair or the counter: who has their own seat needs no other
				return;
			}
			if (place.seat() && d < 1.7 * 1.7) {
				if (!npc.sitInPlace() && ++tries > 3) {
					npc.giveUpPlace(); // the chair is gone, or somebody has it
				}
				return;
			}
			if (!place.seat() && d < 1.1) {
				// the last step is a straight one
				npc.getNavigation().stop();
				if (npc.getY() > place.y() + 0.9 && ++tries > 20) { // on top of the counter they have climbed over: they get down behind it
					npc.snapTo(place.x() + 0.5, place.y(), place.z() + 0.5, npc.getYRot(), 0f);
					tries = 0;
				}
				npc.getMoveControl().setWantedPosition(place.x() + 0.5, place.y(), place.z() + 0.5, 0.6);
				return;
			}
			if (--repath <= 0 || npc.getNavigation().isDone()) {
				repath = 40;
				if (!npc.getNavigation().moveTo(place.x() + 0.5, place.y(), place.z() + 0.5, 0.8)) {
					npc.stuckTicks += 40;
				}
			}
		}

		@Override
		public void stop() {
			if (npc.seated()) {
				npc.standUp();
			}
			npc.getNavigation().stop();
		}
	}

	/**
	 * Sits on a bench near the place of the walk for a while, mostly the elderly (the old men in the square): walks to
	 * a free seat, sits facing the street, stands up when the time is over, the activity changes or something happens.
	 */
	static final class SitOnBench extends Goal {
		/** Seats taken or being reached: seat key -> citizen. */
		private static final java.util.Map<Long, java.util.UUID> TAKEN = new java.util.HashMap<>();
		private final CittadinoEntity npc;
		private int cooldown;
		/** Whether they have sat down, by themselves or because somebody has asked them to. */
		private boolean settled;
		private it.trapanimafia.world.signals.Benches.Bench bench;
		private int seat;
		private int approach;
		private int sitting;

		SitOnBench(CittadinoEntity npc) {
			this.npc = npc;
			this.cooldown = 100 + npc.getRandom().nextInt(300);
			setFlags(EnumSet.of(Flag.MOVE, Flag.JUMP));
		}

		private static long key(int x, int z) {
			return ((long) x << 32) ^ (z & 0xFFFFFFFFL);
		}

		private boolean free(net.minecraft.server.level.ServerLevel level, int x, int z) {
			java.util.UUID who = TAKEN.get(key(x, z));
			if (who == null) {
				return true;
			}
			var e = level.getEntity(who);
			if (e == null || e.isRemoved()) {
				TAKEN.remove(key(x, z));
				return true;
			}
			return false;
		}

		@Override
		public boolean canUse() {
			if (npc.panicTicks > 0 || npc.following() != null || npc.isPassenger() || npc.place() != null || npc.carrozzina() || npc.activity() != Activity.PASSEGGIATA) {
				return false;
			}
			if (--cooldown > 0) {
				return false;
			}
			cooldown = 300 + npc.getRandom().nextInt(500);
			var resident = npc.resident();
			if (resident == null || !npc.atTarget(6) || !(npc.level() instanceof net.minecraft.server.level.ServerLevel level)) {
				return false;
			}
			if (npc.getRandom().nextInt(100) >= (resident.identity().age() >= 60 ? 60 : 15)) {
				return false;
			}
			var city = it.trapanimafia.world.CityRepository.at(npc.getBlockX(), npc.getBlockZ());
			if (city == null) {
				return false;
			}
			var near = it.trapanimafia.world.signals.Benches.nearest(it.trapanimafia.world.signals.Benches.of(city.data(), city.index()),
					npc.getX(), npc.getZ(), 18);
			if (near == null) {
				return false;
			}
			for (int s = 0; s < 2; s++) {
				int x = near.seatX(s), z = near.seatZ(s);
				if (free(level, x, z) && it.trapanimafia.world.signals.Benches.seat(level.getBlockState(new net.minecraft.core.BlockPos(x, it.trapanimafia.world.CityTerrain.streetStandY(x, z), z)))) {
					bench = near;
					seat = s;
					TAKEN.put(key(x, z), npc.getUUID());
					return true;
				}
			}
			return false;
		}

		@Override
		public void start() {
			approach = 0;
			sitting = 0;
			settled = false;
			walk();
		}

		private void walk() {
			npc.getNavigation().moveTo(bench.seatX(seat) + 0.5 + bench.fx(), it.trapanimafia.world.CityTerrain.streetStandY(bench.seatX(seat) + 0.5 + bench.fx(), bench.seatZ(seat) + 0.5 + bench.fz()), bench.seatZ(seat) + 0.5 + bench.fz(), 0.6);
		}

		@Override
		public boolean canContinueToUse() {
			if (bench == null || npc.panicTicks > 0 || npc.following() != null || npc.activity() != Activity.PASSEGGIATA) {
				return false;
			}
			if (npc.seated() && !settled) { // somebody else has made them sit, on their way here: they stay (phase 33)
				settled = true;
				sitting = 600;
			}
			return npc.seated() ? sitting > 0 : approach < 400;
		}

		@Override
		public void tick() {
			if (npc.seated()) {
				sitting--;
				return;
			}
			approach++;
			double dx = npc.getX() - (bench.seatX(seat) + 0.5), dz = npc.getZ() - (bench.seatZ(seat) + 0.5);
			if (dx * dx + dz * dz < 2.2 * 2.2) {
				if (npc.sitOn(bench, seat)) {
					settled = true;
					sitting = 600 + npc.getRandom().nextInt(1400);
				} else {
					approach = Integer.MAX_VALUE; // the bench is gone: give up
				}
			} else if (approach % 40 == 0 || npc.getNavigation().isDone()) {
				walk();
			}
		}

		@Override
		public void stop() {
			npc.standUp();
			if (bench != null) {
				TAKEN.remove(key(bench.seatX(seat), bench.seatZ(seat)));
			}
			bench = null;
			cooldown = 600 + npc.getRandom().nextInt(1200);
		}
	}

	/** Walks after the entity given by {@link CittadinoEntity#follow}: chases, escorts. */
	static final class Follow extends Goal {
		private final CittadinoEntity npc;
		private int repath;

		Follow(CittadinoEntity npc) {
			this.npc = npc;
			setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
		}

		@Override
		public boolean canUse() {
			return npc.following() != null;
		}

		@Override
		public boolean canContinueToUse() {
			return npc.following() != null;
		}

		@Override
		public void start() {
			repath = 0;
		}

		@Override
		public void tick() {
			var target = npc.following();
			if (target == null) {
				return;
			}
			npc.getLookControl().setLookAt(target, 30f, 30f);
			double d2 = npc.distanceToSqr(target);
			if (d2 < 1.6 * 1.6) {
				npc.getNavigation().stop();
				return;
			}
			if (--repath <= 0 || npc.getNavigation().isDone()) {
				repath = 10;
				if (!npc.getNavigation().moveTo(target, npc.followSpeed())) {
					npc.stuckTicks += 10;
				}
			}
		}

		@Override
		public void stop() {
			npc.getNavigation().stop();
		}
	}

	/** Looks at whom it is talking with ({@link CittadinoEntity#face}), and turns to them when standing. */
	static final class Face extends Goal {
		private final CittadinoEntity npc;

		Face(CittadinoEntity npc) {
			this.npc = npc;
			setFlags(EnumSet.of(Flag.LOOK));
		}

		@Override
		public boolean canUse() {
			return npc.facing() != null && npc.getNavigation().isDone();
		}

		@Override
		public boolean canContinueToUse() {
			return canUse();
		}

		@Override
		public boolean requiresUpdateEveryTick() {
			return true;
		}

		@Override
		public void tick() {
			var other = npc.facing();
			if (other == null) {
				return;
			}
			npc.getLookControl().setLookAt(other, 20f, 20f);
			if (!npc.isPassenger()) {
				float want = (float) (net.minecraft.util.Mth.atan2(other.getZ() - npc.getZ(), other.getX() - npc.getX()) * net.minecraft.util.Mth.RAD_TO_DEG) - 90f;
				npc.setYRot(net.minecraft.util.Mth.approachDegrees(npc.getYRot(), want, 8f));
				npc.setYBodyRot(npc.getYRot());
			}
		}
	}

	/** Runs away from an aggressor for a few seconds. */
	static final class Panic extends Goal {
		private final CittadinoEntity npc;

		Panic(CittadinoEntity npc) {
			this.npc = npc;
			setFlags(EnumSet.of(Flag.MOVE));
		}

		@Override
		public boolean canUse() {
			return npc.panicTicks > 0;
		}

		@Override
		public void start() {
			flee();
		}

		@Override
		public void tick() {
			npc.panicTicks--;
			if (npc.getNavigation().isDone()) {
				flee();
			}
		}

		private void flee() {
			Vec3 away = npc.position().subtract(npc.panicFrom);
			if (away.lengthSqr() < 1e-4) {
				away = new Vec3(1, 0, 0);
			}
			away = away.normalize().scale(10);
			npc.getNavigation().moveTo(npc.getX() + away.x, it.trapanimafia.world.CityTerrain.standY(npc.getX() + away.x, npc.getZ() + away.z), npc.getZ() + away.z, 1.35);
		}

		@Override
		public boolean canContinueToUse() {
			return npc.panicTicks > 0;
		}
	}
}
