package it.trapanimafia.sanita;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.Paesani;
import it.trapanimafia.residents.sim.Programme;
import it.trapanimafia.sanita.Reparti.Posto;
import it.trapanimafia.sanita.Reparti.Sala;
import it.trapanimafia.world.gen.interior.Ospedale.Stanza;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The mornings of who goes to the hospital again and again (phase 27 [OS-37]): each in an armchair of the dialysis or of the day hospital, one of the family beside some of them, a book, the clock on the wall. It is not told what for, and
 * nobody jokes about it. Server thread.
 */
final class Poltrone {
	/** Who comes to a hospital on a day. */
	private record Mattina(long giorno, List<Resident> dialisi, List<Resident> cure) {
	}

	private static final Map<String, Mattina> OGGI = new HashMap<>();
	/** Where each of them goes today. */
	private static final Map<UUID, String> DOVE = new HashMap<>();
	private static long di = Long.MIN_VALUE;

	private Poltrone() {
	}

	static void register() {
		Programme.register(Poltrone::giornata);
		Paesani.register(Poltrone::giornata);
	}

	static void clear() {
		OGGI.clear();
		DOVE.clear();
		di = Long.MIN_VALUE;
	}

	/** On their mornings they are nowhere else. */
	private static Programme.Duty giornata(Resident r, long day, double hour) {
		String where = day == di && TerapiaPeriodica.ora(hour) ? DOVE.get(r.id()) : null;
		Presidio p = where == null ? null : Presidio.di(where);
		return p == null ? null : new Programme.Duty(Activity.VISIT, p.ingresso()[0], p.ingresso()[1]);
	}

	/** Those of a hospital on a day: found once. */
	private static Mattina mattina(Presidio p, long day) {
		if (di != day) {
			OGGI.clear();
			DOVE.clear();
			di = day;
		}
		Mattina known = OGGI.get(p.id());
		if (known != null) {
			return known;
		}
		List<Resident> dialysis = new ArrayList<>(), cures = new ArrayList<>();
		for (Resident r : Paesani.neighbours(p.x(), p.z(), Territorio.numero("terapie", "attorno"), o -> o.alive && TerapiaPeriodica.di(o.id(), o.identity().age()) != null, 200)) {
			TerapiaPeriodica t = TerapiaPeriodica.di(r.id(), r.identity().age());
			if (t.oggi(day) && Ricoveri.di(r.id()) == null) {
				(t.tipo() == TerapiaPeriodica.Tipo.DIALISI ? dialysis : cures).add(r);
				DOVE.put(r.id(), p.id());
			}
		}
		dialysis.sort(Comparator.comparing(Resident::id));
		cures.sort(Comparator.comparing(Resident::id));
		Mattina out = new Mattina(day, List.copyOf(dialysis), List.copyOf(cures));
		OGGI.put(p.id(), out);
		return out;
	}

	/** Everybody who has a treatment in a hospital today. */
	static List<Resident> oggi(Presidio p, long day) {
		Mattina m = mattina(p, day);
		List<Resident> out = new ArrayList<>(m.dialisi);
		out.addAll(m.cure);
		return out;
	}

	/** Every two seconds, for a hospital with a player near. */
	static void tick(ServerLevel city, Presidio p, List<ServerPlayer> near, long day, double hour) {
		if (!TerapiaPeriodica.ora(hour)) {
			return;
		}
		for (Stanza what : new Stanza[] {Stanza.DIALISI, Stanza.DAY_HOSPITAL}) {
			List<Resident> who = null;
			int k = 0;
			for (Sala room : Reparti.per(p, what, p.x(), p.z())) {
				if (near.stream().noneMatch(q -> Math.abs(q.getY() - room.y()) < 5 && Math.hypot(q.getX() - room.x(), q.getZ() - room.z()) < 34)) {
					k += room.pezzi("poltrona_prelievi").size();
					continue;
				}
				who = who == null ? what == Stanza.DIALISI ? mattina(p, day).dialisi : mattina(p, day).cure : who;
				for (Posto chair : room.pezzi("poltrona_prelievi")) {
					if (k >= who.size()) {
						return;
					}
					Resident r = who.get(k);
					Gesto habit = k % 3 == 0 ? Gesto.LEGGE : k % 3 == 1 ? null : Gesto.CHIACCHIERA;
					Custodi.tieni(city, "terapia/" + p.id() + "/" + what + "/" + k, r, chair.x(), chair.y(), chair.z(), chair.way(), null, null, null, habit);
					if (k % 2 == 0) { // somebody has come along, and stands by the arm of the chair
						int[] by = chair.davanti(1);
						parente(city, "parente/" + p.id() + "/" + what + "/" + k, r, by[0], chair.y(), by[1], chair.way() + 2 & 3);
					}
					k++;
				}
			}
		}
	}

	/** One of the family, grown up; or a neighbour. */
	private static void parente(ServerLevel city, String key, Resident of, int x, double y, int z, int way) {
		if (Custodi.chi(key) == null) {
			for (UUID id : of.family().children()) {
				Resident son = Paesani.get(id);
				if (son != null && son.alive && son.identity().age() >= 18 && ResidentsFeature.director().entityOf(id) == null) {
					CittadinoEntity e = Custodi.tieni(city, key, son, x, y, z, way, null, null, null, Gesto.MANI_DIETRO);
					if (e != null) {
						return;
					}
				}
			}
		}
		Custodi.tiene(city, key, 3_000, r -> Custodi.ADULTI.test(r) && r.identity().age() < 60, x, y, z, way, null, null, null, Gesto.MANI_DIETRO);
	}

	/** How long until the morning is over for them, in hours. */
	static double manca(double hour) {
		return Territorio.numero("terapie", "alle") - hour;
	}

	static boolean oggi(UUID who, long day) {
		return day == di && DOVE.containsKey(who);
	}

	static Presidio dove(UUID who) {
		return DOVE.containsKey(who) ? Presidio.di(DOVE.get(who)) : null;
	}

	static int settimana(long day) {
		return CityCalendar.weekday(day);
	}
}
