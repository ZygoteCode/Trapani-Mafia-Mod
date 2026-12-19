package it.trapanimafia.events;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.DailyEvents;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.PlaceBook;
import it.trapanimafia.residents.sim.Programme;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.gen.CityHash;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

import java.util.UUID;

/**
 * The school that works (phase 16 [NC-56]): the bell rings at half past eight and at one; at one, in front of the schools, a parent of every small child
 * waits by the gate, and the street fills: the hour of the «uscita da scuola». One parent per child, always the same one.
 */
final class Scuola {
	static final double ENTRY = 8.5, EXIT = 13, WAIT_FROM = 12.75;
	static final int HEARD = 48;

	private static long rangIn = Long.MIN_VALUE, rangOut = Long.MIN_VALUE;

	private Scuola() {
	}

	static void register() {
		Programme.register(Scuola::duty);
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % 20 == 17) {
				tick(server);
			}
		});
	}

	/** Whether a day has lessons: Monday to Friday, when the schools are open. */
	static boolean lessons(long day) {
		return CityCalendar.weekday(day) < 5 && DailyEvents.school(day);
	}

	/** A child of the primary school: from six to eleven, still at school (the census counts them among the students). */
	static boolean pupil(Resident r) {
		int age = r.identity().age();
		return age >= 6 && age <= 11 && (r.profession() == Profession.STUDENTE || r.profession() == Profession.BAMBINO);
	}

	/** The parent who fetches a child: of the two, the one the hash of the child chooses. */
	static UUID fetcher(Resident child) {
		var parents = child.family().parents();
		if (parents.isEmpty()) {
			return null;
		}
		return parents.get((int) Math.floorMod(CityHash.mix(child.id().getLeastSignificantBits()), (long) parents.size()));
	}

	private static Programme.Duty duty(Resident r, long day, double hour) {
		if (hour < WAIT_FROM || hour >= EXIT + 0.1 || !lessons(day) || r.identity().age() < 20) {
			return null;
		}
		for (UUID id : r.family().children()) {
			Resident child = ResidentsFeature.resident(id);
			if (child == null || !child.alive || !pupil(child)
					|| !r.id().equals(fetcher(child)) || child.home() == null) {
				continue;
			}
			PlaceBook.Place school = PlaceBook.nearest(PlaceBook.get().schools, child.home().doorX(), child.home().doorZ());
			if (school == null) {
				return null;
			}
			long h = CityHash.mix(r.id().getLeastSignificantBits() ^ 0x5C0E1AL);
			return new Programme.Duty(Activity.PASSEGGIATA, school.x() + (int) Math.floorMod(h, 9L) - 4, school.z() + (int) Math.floorMod(h >>> 8, 7L) - 3);
		}
		return null;
	}

	private static void tick(MinecraftServer server) {
		ServerLevel city = TrapaniWorld.level(server);
		if (city == null) {
			return;
		}
		long clock = city.getOverworldClockTime(), day = CityCalendar.day(clock);
		double hour = CityCalendar.hour(clock);
		if (!lessons(day)) {
			return;
		}
		boolean in = hour >= ENTRY && hour < ENTRY + 0.1 && rangIn != day, out = hour >= EXIT && hour < EXIT + 0.1 && rangOut != day;
		if (!in && !out) {
			return;
		}
		if (in) {
			rangIn = day;
		} else {
			rangOut = day;
		}
		for (PlaceBook.Place s : PlaceBook.get().schools) {
			for (ServerPlayer p : city.players()) {
				if (Math.hypot(p.getX() - s.x(), p.getZ() - s.z()) <= HEARD) {
					double y = CityTerrain.standY(s.x(), s.z()) + 3;
					for (int k = 0; k < 3; k++) {
						city.playSound(null, s.x() + 0.5, y, s.z() + 0.5, SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.BLOCKS, 1.2f, 1.6f + k * 0.05f);
					}
					break;
				}
			}
		}
	}
}
