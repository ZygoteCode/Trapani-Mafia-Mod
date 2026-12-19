package it.trapanimafia.personaggi.capi;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.TrapaniConfig;
import it.trapanimafia.core.TrapaniScheduler;
import it.trapanimafia.personaggi.PersonaggiFeature;
import it.trapanimafia.personaggi.PescivendoloKeeper;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.TrapaniWorld;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.phys.Vec3;

import java.util.EnumMap;
import java.util.Map;

/**
 * Brings the bosses to the streets and takes them away: their walks ({@link GiroDeiCapi}), the evening of the meeting ({@link Riunione}), the scenes that the missions ask for. There is
 * one of each at most, only near a player, never in school mode, and never saved with the world. Server thread only.
 */
public final class Capi {
	private static final int PERIOD = 40;
	/** A boss comes when a player is so near, and goes when nobody is any more; not before the eyes of anybody nearer than the last one. */
	private static final double COMES = 72, GOES = 104, SEEN = 34;

	private static final Map<Capo, CapoEntity> ABOUT = new EnumMap<>(Capo.class);
	/** Until when a boss is kept by a scene, in game ticks. */
	private static final Map<Capo, Long> KEPT = new EnumMap<>(Capo.class);
	/** How far the meeting has got; -1 when there is none. */
	private static int said = -1;
	private static long nextLine;
	private static int[] meeting;
	private static long meetingUntil;

	private Capi() {
	}

	/** The bosses who are no longer in the streets: on the run, or in prison under the 41-bis (phase 13). Set by investigation. */
	public static volatile java.util.function.Predicate<Capo> gone = who -> false;

	public static boolean allowed() {
		return !TrapaniConfig.get().gameplay.schoolMode;
	}

	/** The boss who is about, or null. */
	public static CapoEntity about(Capo who) {
		CapoEntity e = ABOUT.get(who);
		return e == null || e.isRemoved() ? null : e;
	}

	public static void clear() {
		ABOUT.clear();
		KEPT.clear();
		said = -1;
		meeting = null;
	}

	/** Puts a boss there, looking towards {@code yaw}: the one who is about already comes from where he was. Null in school mode. */
	public static CapoEntity summon(ServerLevel level, Capo who, Vec3 at, float yaw) {
		if (!allowed()) {
			return null;
		}
		CapoEntity old = about(who);
		if (old != null) {
			old.discard();
		}
		CapoEntity e = PersonaggiFeature.capo(who).create(level, EntitySpawnReason.EVENT);
		if (e == null) {
			return null;
		}
		e.snapTo(at.x, at.y, at.z, yaw, 0f);
		e.setYHeadRot(yaw);
		e.setYBodyRot(yaw);
		e.setHomeTo(BlockPos.containing(at), 7);
		if (!level.addFreshEntity(e)) {
			return null;
		}
		ABOUT.put(who, e);
		return e;
	}

	/** A boss has a part in a scene at a place for so many ticks: he comes if there is room, and stays. Null when he cannot. */
	public static CapoEntity appear(ServerLevel level, Capo who, double x, double z, double towardsX, double towardsZ, int ticks) {
		KEPT.put(who, level.getGameTime() + ticks);
		CapoEntity there = about(who);
		if (there != null && there.level() == level && there.distanceToSqr(x, there.getY(), z) < 6 * 6) {
			return there;
		}
		BlockPos want = BlockPos.containing(x, CityTerrain.standY(x, z), z);
		if (!level.isPositionEntityTicking(want)) {
			return null;
		}
		BlockPos stand = PescivendoloKeeper.freeStand(level, want);
		if (stand == null) {
			return null;
		}
		return summon(level, who, Vec3.atBottomCenterOf(stand), yaw(towardsX - x, towardsZ - z));
	}

	private static float yaw(double dx, double dz) {
		return (float) (Mth.atan2(-dx, dz) * Mth.RAD_TO_DEG);
	}

	/** The families meet there now, for a while, whatever the day is (a mission, an operator). */
	public static boolean meet(ServerLevel level, int x, int z, int ticks) {
		if (!allowed()) {
			return false;
		}
		if (meeting == null || said < 0 || Math.hypot(meeting[0] - x, meeting[1] - z) > 24) {
			said = 0;
			nextLine = level.getGameTime() + 60;
		}
		meeting = new int[] {x, z};
		meetingUntil = level.getGameTime() + ticks;
		return true;
	}

	/** Whether the families are at their table now. */
	public static boolean meeting() {
		return meeting != null && said >= 0;
	}

	public static void tick(MinecraftServer server) {
		ServerLevel city = TrapaniWorld.level(server);
		if (city == null) {
			return;
		}
		if (meeting != null && server.getTickCount() % 4 == 0) {
			talk(city);
		}
		if (server.getTickCount() % PERIOD != 33) {
			return;
		}
		CityRepository.Loaded data = CityRepository.get();
		if (data == null || !allowed()) {
			return;
		}
		long clock = city.getOverworldClockTime(), day = CityCalendar.day(clock);
		double hour = CityCalendar.hour(clock);
		int[] table = Riunione.on(day) && hour >= Riunione.FROM && hour < Riunione.TO ? Riunione.place(data) : null;
		if (table != null && nearest(city, table[0], table[1]) < COMES) {
			meet(city, table[0], table[1], PERIOD * 2);
		}
		Map<Capo, GiroDeiCapi.Uscita> now = new EnumMap<>(Capo.class);
		for (GiroDeiCapi.Uscita u : GiroDeiCapi.of(data, day)) {
			if (u.at(hour)) {
				now.put(u.who(), u);
			}
		}
		now.forEach((who, u) -> {
			if (gone.test(who)) {
				return;
			}
			if (about(who) == null && !(meeting() && !who.province()) && nearest(city, u.x(), u.z()) < COMES && city.isPositionEntityTicking(new BlockPos(u.x(), CityTerrain.standY(u.x(), u.z()), u.z()))) {
				BlockPos stand = PescivendoloKeeper.freeStand(city, new BlockPos(u.x(), CityTerrain.standY(u.x(), u.z()), u.z()));
				if (stand != null) {
					summon(city, who, Vec3.atBottomCenterOf(stand), (who.ordinal() * 97 + day * 41) % 360);
				}
			}
		});
		ABOUT.values().removeIf(e -> {
			if (e.isRemoved()) {
				return true;
			}
			double near = nearest(city, e.getX(), e.getZ());
			boolean wanted = (now.containsKey(e.who()) || KEPT.getOrDefault(e.who(), 0L) > city.getGameTime()) && !gone.test(e.who());
			if (near > GOES || !wanted && near > SEEN) {
				e.discard();
				return true;
			}
			return false;
		});
	}

	private static double nearest(ServerLevel city, double x, double z) {
		double best = Double.MAX_VALUE;
		for (ServerPlayer p : city.players()) {
			best = Math.min(best, Math.hypot(p.getX() - x, p.getZ() - z));
		}
		return best;
	}

	// ------------------------------------------------------------------ the meeting

	private static void talk(ServerLevel city) {
		long now = city.getGameTime();
		if (now > meetingUntil || nearest(city, meeting[0], meeting[1]) > GOES) {
			said = -1;
			meeting = null;
			return;
		}
		for (Capo who : new Capo[] {Capo.GERLANDO, Capo.SARO, Capo.NINNI, Capo.CONCETTA}) {
			double[] off = Riunione.stand(who);
			CapoEntity e = appear(city, who, meeting[0] + 0.5 + off[0], meeting[1] + 0.5 + off[1], meeting[0] + 0.5, meeting[1] + 0.5, 80);
			if (e == null) {
				return; // the ground is not there yet
			}
			e.busy(12);
		}
		if (now < nextLine || said < 0) {
			return;
		}
		int line = said % Riunione.SCRIPT.size();
		Riunione.Battuta b = Riunione.SCRIPT.get(line);
		CapoEntity speaker = about(b.who());
		if (speaker != null) {
			speaker.say("riunione." + line);
			if (b.gesture() >= 0) {
				speaker.gesture(b.gesture());
			}
			for (CapoEntity other : ABOUT.values()) {
				if (other != speaker && other.distanceToSqr(speaker) < 8 * 8) {
					other.getLookControl().setLookAt(speaker);
				}
			}
		}
		said++;
		nextLine = now + (line == Riunione.SCRIPT.size() - 1 ? 400 : Riunione.PACE);
	}

	/** What the boss of an organisation does when the career of one of his ends: he says something about it, then goes his way. */
	public static void epilogue(ServerLevel city, Capo who, double x, double z, ServerPlayer player, String ending) {
		CapoEntity e = appear(city, who, x, z, player.getX(), player.getZ(), 400);
		if (e != null) {
			e.busy(200);
			e.getLookControl().setLookAt(player);
			TrapaniScheduler.later(30, server -> {
				if (!e.isRemoved()) {
					e.say("finale." + ending);
					e.gesture(0);
				}
			});
		}
	}
}
