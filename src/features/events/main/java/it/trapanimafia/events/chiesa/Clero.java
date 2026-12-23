package it.trapanimafia.events.chiesa;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.events.chiesa.Parrocchie.Chiesa;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Census;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.Programme;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import it.trapanimafia.world.city.CityFeatures.Poi;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.guide.Anno;
import it.trapanimafia.world.guide.Messe;
import it.trapanimafia.world.guide.Messe.Comunita;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Few priests for many churches (phase 23 [CC-3, CC-46]): each invented priest of the census has his own church and those near it that have none, and his day goes between the masses, the office, the old
 * people who cannot come out, the confessions before the great feasts, of which one sees that he is there and nothing else. What he does at an hour depends only on the day: he is never in two places. Pure
 * but for the map; the list is worked out once for a census.
 */
public final class Clero {
	/** What a priest is doing: where, and for which of his churches. */
	public record Impegno(Cosa cosa, Chiesa chiesa, int x, int z) {
	}

	public enum Cosa {
		MESSA, CERIMONIA, CONFESSIONI, UFFICIO, VISITA;

		public String key() {
			return name().toLowerCase(java.util.Locale.ROOT);
		}
	}

	/** The office is open in the morning and in the afternoon; the visits in between. */
	static final double UFFICIO_DA = 9.5, UFFICIO_A = 11.5, SERA_DA = 17, SERA_A = 18.2, VISITE_DA = 15.5, VISITE_A = 16.9;
	/** The most churches one priest looks after, and how far they may be. */
	static final int CHIESE = 6;
	private static final double LONTANO = 2_600;

	/** For a census: the churches of each priest, his own first; the old people of each. */
	private record Elenco(Object of, int size, Map<UUID, List<Chiesa>> chiese, Map<Long, UUID> preti, Map<UUID, List<Resident>> anziani) {
	}

	private static volatile Elenco elenco;

	private Clero() {
	}

	private static Elenco elenco() {
		Census people = Programme.census();
		CityRepository.Loaded city = CityRepository.get();
		if (people == null || city == null) {
			return null;
		}
		Elenco e = elenco;
		if (e == null || e.of != people || e.size != people.size()) {
			elenco = e = fai(people, city);
		}
		return e;
	}

	static void dimentica() {
		elenco = null;
	}

	private static Elenco fai(Census people, CityRepository.Loaded city) {
		Map<UUID, List<Chiesa>> of = new HashMap<>();
		Map<Long, UUID> who = new HashMap<>();
		List<Resident> priests = people.residents().stream().filter(r -> r.alive && r.profession() == Profession.PRETE && r.work().hasPlace()).sorted(Comparator.comparing(Resident::id)).toList();
		List<Chiesa> all = new ArrayList<>();
		for (Poi p : city.data().pois()) {
			Chiesa c = p.kind() == PoiKind.PLACE_OF_WORSHIP ? Parrocchie.di(city, p) : null;
			if (c != null && c.comunita() == Comunita.PARROCCHIA) {
				all.add(c);
			}
		}
		for (Resident r : priests) { // first each his own, when it is a parish
			Chiesa own = all.stream().filter(c -> c.x() == r.work().x() && c.z() == r.work().z() && !who.containsKey(c.ref())).findFirst().orElse(null);
			List<Chiesa> his = new ArrayList<>();
			if (own != null) {
				who.put(own.ref(), r.id());
				his.add(own);
			}
			of.put(r.id(), his);
		}
		record Vicino(Chiesa c, Resident r, double far) {
		}
		List<Vicino> pairs = new ArrayList<>();
		for (Chiesa c : all) {
			for (Resident r : priests) {
				double far = Math.hypot(c.x() - r.work().x(), c.z() - r.work().z());
				if (far < LONTANO && !who.containsKey(c.ref())) {
					pairs.add(new Vicino(c, r, far * (of.get(r.id()).isEmpty() ? 0.4 : 1))); // who has a chapel or a museum has the first free parish
				}
			}
		}
		pairs.sort(Comparator.comparingDouble(Vicino::far));
		for (Vicino v : pairs) {
			if (!who.containsKey(v.c.ref()) && of.get(v.r.id()).size() < CHIESE) {
				who.put(v.c.ref(), v.r.id());
				of.get(v.r.id()).add(v.c);
			}
		}
		Map<UUID, List<Resident>> old = new HashMap<>();
		for (Resident r : people.residents()) {
			if (r.alive && r.identity().age() >= 78) {
				UUID priest = who.get(Parrocchie.di(r.habits().churchX(), r.habits().churchZ()).ref());
				if (priest != null && !priest.equals(r.id())) {
					old.computeIfAbsent(priest, k -> new ArrayList<>()).add(r);
				}
			}
		}
		return new Elenco(people, people.size(), of, who, old);
	}

	/** Who looks after a church: null where the priest comes from another place. */
	public static Resident parroco(Chiesa c) {
		Elenco e = elenco();
		UUID id = e == null ? null : e.preti.get(c.ref());
		return id == null ? null : Programme.census().get(id);
	}

	/** The churches of a priest, his own first. */
	public static List<Chiesa> chiese(Resident priest) {
		Elenco e = elenco();
		return e == null ? List.of() : e.chiese.getOrDefault(priest.id(), List.of());
	}

	/** Whether one can go to confession: on Saturday afternoon, and in the evenings before Easter and Christmas. */
	public static boolean confessioni(long day, double hour) {
		return hour >= SERA_DA - 0.2 && hour < SERA_A && (CityCalendar.weekday(day) == 5 || Anno.stagione(day) == Anno.Stagione.QUARESIMA && CityCalendar.cycleDay(day) >= 5) && Anno.momento(day) != Anno.Momento.VEGLIA;
	}

	public static boolean ufficio(long day, double hour) {
		return !Messe.festivo(day) && (hour >= UFFICIO_DA && hour < UFFICIO_A || hour >= SERA_DA && hour < SERA_A && !confessioni(day, hour));
	}

	/** What a priest does at an hour; null when he has nothing of his office to do. */
	public static Impegno impegno(Resident priest, long day, double hour) {
		List<Chiesa> his = chiese(priest);
		if (his.isEmpty()) {
			return null;
		}
		for (Chiesa c : his) {
			Messe.Cerimonia x = Messe.cerimonia(c.comunita(), c.ref(), day);
			if (x != null && hour >= x.ora() - 0.25 && hour < x.fine()) {
				return new Impegno(Cosa.CERIMONIA, c, c.x(), c.z());
			}
		}
		for (Chiesa c : his) {
			for (double h : Messe.ore(c.comunita(), c.ref(), day)) {
				if (hour >= h - 0.25 && hour < h + Messe.dura(day)) {
					return new Impegno(Cosa.MESSA, c, c.x(), c.z());
				}
			}
		}
		Chiesa own = his.getFirst();
		if (confessioni(day, hour)) {
			return new Impegno(Cosa.CONFESSIONI, own, own.x(), own.z());
		}
		if (ufficio(day, hour)) {
			return new Impegno(Cosa.UFFICIO, own, own.x(), own.z());
		}
		Elenco e = elenco();
		List<Resident> old = e.anziani.getOrDefault(priest.id(), List.of());
		if (hour >= VISITE_DA && hour < VISITE_A && !old.isEmpty() && !Messe.festivo(day)) { // two each day, one after the other
			int turn = hour < (VISITE_DA + VISITE_A) / 2 ? 0 : 1;
			Resident r = old.get((int) Math.floorMod(CityHash.mix(priest.id().getLeastSignificantBits() ^ day * 31) + turn, (long) old.size()));
			return new Impegno(Cosa.VISITA, own, r.home().doorX(), r.home().doorZ());
		}
		return null;
	}

	/** Whether a church has its priest there now, for a mass that is on the board; without him it is somebody who comes from outside the town. */
	static java.util.Set<Long> celebrate(long day, double hour) {
		java.util.Set<Long> out = new HashSet<>();
		Elenco e = elenco();
		for (UUID id : e == null ? List.<UUID>of() : List.copyOf(e.chiese.keySet())) {
			Impegno i = impegno(Programme.census().get(id), day, hour);
			if (i != null && i.cosa == Cosa.MESSA) {
				out.add(i.chiesa.ref());
			}
		}
		return out;
	}

	static Programme.Duty duty(Resident r, long day, double hour) {
		Impegno i = r.profession() != Profession.PRETE ? null : impegno(r, day, hour);
		return i == null ? null : new Programme.Duty(i.cosa == Cosa.VISITA ? Activity.VISIT : Activity.WORK, i.x, i.z);
	}
}
