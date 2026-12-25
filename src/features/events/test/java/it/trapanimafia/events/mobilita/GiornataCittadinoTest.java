package it.trapanimafia.events.mobilita;

import it.trapanimafia.events.mobilita.GiornataCittadino.Mezzo;
import it.trapanimafia.events.mobilita.GiornataCittadino.Momento;
import it.trapanimafia.events.mobilita.GiornataCittadino.Pezzo;
import it.trapanimafia.residents.gen.CensusGenerator;
import it.trapanimafia.residents.sim.PlaceBook;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Census;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.RoutinePlanner;
import it.trapanimafia.vehicles.ProfiloTraffico;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.route.StreetGraph;
import it.trapanimafia.world.signals.Linee;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The day of a citizen of phase 19 [UL-45], on the real town, its census and its bus lines. */
class GiornataCittadinoTest {
	private static final long DAY = 1;
	private static Census census;

	@BeforeAll
	static void people() {
		census = CensusGenerator.generate(CityRepository.get().data(), PlaceBook.get(), 42L, 2000);
	}

	private static double streets(double ax, double az, double bx, double bz) {
		StreetGraph.Path p = StreetGraph.of(CityRepository.get().data(), CityRepository.get().index()).walk(ax, az, bx, bz);
		return p == null ? Math.hypot(ax - bx, az - bz) * 1.3 : p.metres();
	}

	static List<Pezzo> day(Resident r) {
		List<Momento> moments = GiornataCittadino.moments(minute -> {
			long clock = DAY * 24_000 - 6_000 + Math.round(minute * 1000 / 60.0);
			Activity a = RoutinePlanner.activity(r, clock);
			int[] at = RoutinePlanner.target(r, a, PlaceBook.get(), census);
			return new Momento(minute, a.name(), at[0], at[1]);
		}, 10);
		return GiornataCittadino.build(moments, r.identity().age(), r.id().getLeastSignificantBits() & Long.MAX_VALUE, DAY, Linee.all(), GiornataCittadinoTest::streets,
				h -> ProfiloTraffico.factor(DAY, h, "", false));
	}

	@Test
	void theDayHasNoHolesAndNoOverlaps() {
		Map<Mezzo, Integer> means = new EnumMap<>(Mezzo.class);
		int people = 0, travellers = 0;
		for (int k = 0; k < census.residents().size(); k += 25) {
			List<Pezzo> day = day(census.residents().get(k));
			people++;
			assertEquals(0, day.getFirst().from());
			assertEquals(GiornataCittadino.DAY, day.getLast().to());
			for (int i = 1; i < day.size(); i++) {
				assertEquals(day.get(i - 1).to(), day.get(i).from(), "one piece after the other");
			}
			for (Pezzo p : day) {
				assertTrue(p.minutes() > 0 && p.queue() >= 0 && p.queue() <= p.minutes(), "a piece lasts, and the queue is part of it: " + p);
				if (p.mezzo() != null) {
					means.merge(p.mezzo(), 1, Integer::sum);
					assertTrue(p.mezzo() != Mezzo.AUTOBUS || !p.line().isEmpty() && p.stops() >= 1 && !p.up().equals(p.down()), "a bus has its line and its stops: " + p);
				}
			}
			GiornataCittadino.Conto c = GiornataCittadino.count(day);
			travellers += c.travel() > 0 ? 1 : 0;
			assertTrue(c.travel() < 8 * 60, "nobody spends the day on the way: " + c + " " + census.residents().get(k).profession() + " " + day);
		}
		assertTrue(travellers > people / 2, "most people go somewhere on a working day: " + travellers + " of " + people);
		assertTrue(means.getOrDefault(Mezzo.A_PIEDI, 0) > 0 && means.getOrDefault(Mezzo.AUTO, 0) > 0 && means.getOrDefault(Mezzo.AUTOBUS, 0) > 0 && means.getOrDefault(Mezzo.MOTORINO, 0) > 0,
				"all the ways of going are used: " + means);
	}

	@Test
	void nearOnFootAndSlowerInTheRushHour() {
		GiornataCittadino.Viaggio near = GiornataCittadino.trip(45, false, true, false, DAY, 480, 0, 0, 400, 0, 450, List.of(), h -> 1);
		assertEquals(Mezzo.A_PIEDI, near.mezzo(), "four hundred metres are walked, car or not");
		assertEquals(Mezzo.AUTO, GiornataCittadino.trip(45, false, true, true, DAY, 480, 400, 0, 0, 0, 450, List.of(), h -> 1).mezzo(), "but the car left there comes home");
		GiornataCittadino.Viaggio rush = GiornataCittadino.trip(45, false, true, false, DAY, 480, 0, 0, 3000, 0, 3600, List.of(), h -> 1),
				night = GiornataCittadino.trip(45, false, true, false, DAY, 180, 0, 0, 3000, 0, 3600, List.of(), h -> 0);
		assertEquals(Mezzo.AUTO, rush.mezzo());
		assertEquals(Mezzo.PASSAGGIO, GiornataCittadino.trip(45, false, false, false, DAY, 480, 0, 0, 9000, 0, 12_000, List.of(), h -> 0.5).mezzo(), "twelve kilometres are not walked: somebody picks one up");
		assertTrue(rush.minutes() > night.minutes() && rush.queue() > 0 && night.queue() == 0, "at eight one stands in a queue, at three one does not");
	}

	@Test
	void theOldTakeTheRealBus() {
		Linee.Linea line = Linee.all().stream().filter(l -> !l.coach && !l.small && l.stops.size() > 12 && l.departures(DAY).length > 5).findFirst().orElseThrow();
		Linee.Fermata a = line.stops.get(2), b = line.stops.get(line.stops.size() / 2);
		int minute = line.departures(DAY)[2] + (int) Math.round(line.minutes * a.way() / line.length) - 3;
		GiornataCittadino.Viaggio v = GiornataCittadino.bus(Linee.all(), DAY, minute, a.x(), a.z(), b.x(), b.z());
		assertNotNull(v, "a line passes by both ends");
		assertTrue(v.stops() >= 1 && v.minutes() <= line.minutes + GiornataCittadino.ATTESA + 12, "with its stops: " + v);
		GiornataCittadino.Viaggio old = GiornataCittadino.trip(78, false, false, false, DAY, minute, a.x(), a.z(), b.x(), b.z(), Math.hypot(a.x() - b.x(), a.z() - b.z()) * 1.3, Linee.all(), h -> 0.6);
		assertEquals(Mezzo.AUTOBUS, old.mezzo(), "who is old and has no car takes it");
	}

	/** The car and the moped are where they were left: nobody drives off with a car that stayed at home, and at night they are home again. */
	@Test
	void theCarIsWhereItWasLeft() {
		int trips = 0;
		for (int k = 3; k < census.residents().size(); k += 40) {
			List<Pezzo> day = day(census.residents().get(k));
			int away = 0; // how many times a vehicle has left home and come back: never two ways out without a way back by the same means
			Mezzo out = null;
			for (Pezzo p : day) {
				if (p.mezzo() == Mezzo.AUTO || p.mezzo() == Mezzo.MOTORINO) {
					trips++;
					assertTrue(out == null || out == p.mezzo(), "one vehicle at a time in the street: " + day);
					out = p.what().equals("HOME") || p.what().equals("LUNCH") || p.what().equals("SLEEP") ? null : p.mezzo();
					away++;
				}
			}
			assertTrue(away == 0 || away > 1, "who drives off drives back: " + day);
		}
		assertTrue(trips > 10, "somebody drives: " + trips);
	}

	/** For tools/grafico_giornata.py, when TRAPANI_GIORNATE says where: the day of five people of the town. */
	@Test
	void writesFiveDaysForTheChart() throws Exception {
		String target = System.getenv("TRAPANI_GIORNATE");
		if (target == null) {
			return;
		}
		StringBuilder json = new StringBuilder("[");
		for (Profession wanted : new Profession[] {Profession.PANETTIERE, Profession.STUDENTE, Profession.IMPIEGATO, Profession.PESCATORE, Profession.PENSIONATO}) {
			Resident best = null;
			int most = -1;
			for (Resident r : census.residents()) {
				if (r.profession() == wanted && r.alive) {
					List<Pezzo> d = day(r);
					GiornataCittadino.Conto c = GiornataCittadino.count(d);
					int worth = (int) d.stream().map(Pezzo::mezzo).filter(java.util.Objects::nonNull).distinct().count() * 100 + Math.min(90, c.stops() * 3) + Math.min(60, c.travel() / 2);
					if (worth > most) {
						most = worth;
						best = r;
					}
				}
			}
			if (best == null) {
				continue;
			}
			json.append(json.length() > 1 ? "," : "").append("{\"nome\":\"").append(best.identity().firstName()).append("\",\"eta\":").append(best.identity().age()).append(",\"mestiere\":\"")
					.append(wanted.name()).append("\",\"pezzi\":[");
			boolean first = true;
			for (Pezzo p : day(best)) {
				json.append(first ? "" : ",").append("[").append(p.from()).append(",").append(p.to()).append(",\"").append(p.what()).append("\",\"").append(p.mezzo() == null ? "" : p.mezzo().name())
						.append("\",").append(p.metres()).append(",").append(p.queue()).append(",\"").append(p.line()).append("\",\"").append(p.up().replace("\"", "'")).append("\",\"")
						.append(p.down().replace("\"", "'")).append("\",").append(p.stops()).append("]");
				first = false;
			}
			json.append("]}");
		}
		Path out = Path.of(target);
		Files.createDirectories(out.getParent());
		Files.writeString(out, json.append("]").toString());
	}
}
