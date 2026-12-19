package it.trapanimafia.events;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.TrapaniSounds;
import it.trapanimafia.phone.NewsDesk;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.Programme;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.city.CityFeatures.Road;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.signals.Premises;
import it.trapanimafia.world.signals.Premises.Spot;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;

import java.util.ArrayList;
import java.util.List;

/**
 * The opera of July in the theatre of Villa Margherita (phase 9 [13]; the Luglio Musicale Trapanese, born in 1948): on the summer nights of the season three singers
 * on the stage, the town on the benches in their arcs, the music heard from the avenues of the Villa, the people who go home late. The music is ours, made from
 * nothing (tools/gen_suoni.py): no aria of anybody.
 */
final class Opera {
	/** The avenue that goes round the theatre (TeatroVilla). */
	private static final long ROUND = 424273378L;
	/** The nights of the season in the cycle of the town: July. */
	private static final int[] NIGHTS = {14, 15};
	static final double STARTS = 21.25, ENDS = 23.6;
	/** How long one piece of music lasts, in ticks: between two the singers bow and the town claps. */
	private static final int PIECE = 520;
	static final SoundEvent ARIA = TrapaniSounds.register("opera_aria");
	private static double[] theatre;
	private static Object of;

	private Opera() {
	}

	static void register() {
		Premises.open(Opera::at);
		Programme.register(Opera::duty);
		NewsDesk.addSpecial(day -> night(day) ? "trapani_mafia.news.special.opera"
				: CityCalendar.cycleDay(day) == it.trapanimafia.world.live.Fairs.COMIX_DAY ? "trapani_mafia.news.special.comix" : null);
		ServerTickEvents.END_LEVEL_TICK.register(level -> {
			if (level.dimension() == it.trapanimafia.world.TrapaniWorld.LEVEL && level.getGameTime() % PIECE == 0) {
				sing(level);
			}
		});
	}

	static boolean night(long day) {
		int cycle = CityCalendar.cycleDay(day);
		for (int n : NIGHTS) {
			if (n == cycle) {
				return true;
			}
		}
		return false;
	}

	static boolean playing(long day, double hour) {
		return night(day) && hour >= STARTS && hour < ENDS;
	}

	/** {the middle x, z, the radius, the floor} of the theatre, from the avenue round it. */
	private static synchronized double[] theatre() {
		CityRepository.Loaded city = CityRepository.get();
		if (city == null || of == city.data()) {
			return theatre;
		}
		of = city.data();
		theatre = null;
		for (Road r : city.data().roads()) {
			if (r.osmRef() == ROUND) {
				double cx = (r.line().minX + r.line().maxX) / 20.0, cz = (r.line().minZ + r.line().maxZ) / 20.0, radius = (r.line().maxX - r.line().minX) / 20.0 - 1.6;
				theatre = new double[] {cx, cz, radius, CityTerrain.streetY((int) Math.floor(cx), (int) Math.floor(cz - radius - 1.6))};
			}
		}
		return theatre;
	}

	/** The key of the stage and the one of the benches: two columns of the middle line of the theatre. */
	private static int[] stage() {
		double[] t = theatre();
		return t == null ? null : new int[] {(int) Math.floor(t[0]), (int) Math.floor(t[1]) + 13};
	}

	private static int[] benches() {
		double[] t = theatre();
		return t == null ? null : new int[] {(int) Math.floor(t[0]), (int) Math.floor(t[1])};
	}

	private static Premises.Place at(int x, int z) {
		int[] s = stage(), b = benches();
		if (s == null) {
			return null;
		}
		double[] t = theatre();
		int y = (int) t[3] + 1;
		if (x == s[0] && z == s[1]) {
			return new Premises.Place(0, List.of(new Spot(s[0], y + 1, s[1], 0, false), new Spot(s[0] - 4, y + 1, s[1] + 1, 0, false), new Spot(s[0] + 4, y + 1, s[1] + 1, 0, false)), List.of());
		}
		if (x == b[0] && z == b[1]) {
			// the benches as the theatre has them: arcs round the stage, every third block, between the aisles
			List<Spot> seats = new ArrayList<>();
			int ox = (int) Math.floor(t[0]), oz = (int) Math.floor(t[1]);
			for (int dz = -(int) t[2]; dz <= 10; dz++) {
				for (int dx = -(int) t[2]; dx <= (int) t[2]; dx++) {
					double far = Math.hypot(dx, dz - 11), angle = Math.toDegrees(Math.atan2(dx, 11 - dz));
					int row = (int) Math.round(far), ax = Math.abs(dx);
					boolean aisle = ax <= 1 || Math.abs(Math.abs(angle) - 34) * far * Math.PI / 180 < 1.2;
					if (row >= 7 && row <= 31 && row % 3 == 1 && Math.abs(angle) < 45 && !aisle && Math.hypot(dx + 0.5, dz + 0.5) < t[2] - 2) {
						seats.add(new Spot(ox + dx, y, oz + dz, 2, true));
					}
				}
			}
			return new Premises.Place(0, List.of(), seats);
		}
		return null;
	}

	/** Three singers chosen for the season; the town that likes it, older people more, as far as it lives. */
	private static Programme.Duty duty(Resident r, long day, double hour) {
		if (!night(day) || hour < STARTS - 0.6 || hour >= ENDS + 0.25) {
			return null;
		}
		int age = r.identity().age();
		long h = CityHash.mix(r.id().getLeastSignificantBits() ^ 0x4F504552L);
		int[] s = stage(), b = benches();
		if (s == null) {
			return null;
		}
		Profession.Schedule shift = r.profession().schedule();
		if (age >= 24 && age <= 62 && Math.floorMod(h, 1000L) < 3 && shift != Profession.Schedule.SHIFT && shift != Profession.Schedule.BAKERY && shift != Profession.Schedule.FISHING) {
			return new Programme.Duty(Activity.WORK, s[0], s[1]);
		}
		int likes = age < 12 ? 3 : age < 30 ? 8 : age < 55 ? 14 : 22;
		if (Math.floorMod(h >>> 12, 100L) < likes && hour >= STARTS - 0.4 + Math.floorMod(h >>> 20, 30L) / 100.0) {
			return new Programme.Duty(Activity.PASSEGGIATA, b[0], b[1]);
		}
		return null;
	}

	/** A piece of music from the stage, heard as far as the avenues of the Villa and beyond. */
	private static void sing(ServerLevel level) {
		long clock = level.getOverworldClockTime();
		int[] s = stage();
		if (s == null || !playing(CityCalendar.day(clock), CityCalendar.hour(clock)) || level.players().isEmpty()) {
			return;
		}
		double[] t = theatre();
		level.playSound(null, s[0] + 0.5, t[3] + 3, s[1] + 0.5, ARIA, SoundSource.RECORDS, 3f, 1f);
	}
}
