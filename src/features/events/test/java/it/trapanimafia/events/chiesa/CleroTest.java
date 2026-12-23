package it.trapanimafia.events.chiesa;

import com.mojang.serialization.JsonOps;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.events.chiesa.Parrocchie.Chiesa;
import it.trapanimafia.residents.gen.CensusGenerator;
import it.trapanimafia.residents.model.Census;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.PlaceBook;
import it.trapanimafia.residents.sim.Programme;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import it.trapanimafia.world.guide.Anno;
import it.trapanimafia.world.guide.Messe;
import it.trapanimafia.world.guide.Messe.Comunita;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The priests, the year of the churches, the sexton, the feasts of the quarters (phase 23). */
class CleroTest {
	private static Census people;
	private static final List<Chiesa> PARISHES = new ArrayList<>();

	@BeforeAll
	static void census() {
		CityRepository.Loaded city = CityRepository.get();
		people = CensusGenerator.generate(city.data(), PlaceBook.get(), 42L, 2500);
		Programme.census(() -> people);
		for (var p : city.data().pois()) {
			Chiesa c = p.kind() == PoiKind.PLACE_OF_WORSHIP ? Parrocchie.di(city, p) : null;
			if (c != null && c.comunita() == Comunita.PARROCCHIA) {
				PARISHES.add(c);
			}
		}
	}

	@AfterAll
	static void back() {
		Programme.census(() -> null);
		Clero.dimentica();
	}

	@Test
	void fewPriestsManyChurches() {
		int with = 0;
		Map<Clero.Cosa, Integer> doing = new EnumMap<>(Clero.Cosa.class);
		for (Chiesa c : PARISHES) {
			with += Clero.parroco(c) != null ? 1 : 0;
		}
		int priests = 0, visits = 0;
		for (Resident r : people.residents()) {
			if (r.profession() != Profession.PRETE) {
				assertNull(Clero.duty(r, 30, 10));
				continue;
			}
			priests++;
			List<Chiesa> his = Clero.chiese(r);
			assertTrue(his.size() <= Clero.CHIESE);
			for (long d = 28; d < 56 && !his.isEmpty(); d++) {
				Set<String> seen = new HashSet<>();
				for (double h = 6; h < 24; h += 0.25) {
					Clero.Impegno i = Clero.impegno(r, d, h);
					if (i == null) {
						continue;
					}
					doing.merge(i.cosa(), 1, Integer::sum);
					if (i.cosa() == Clero.Cosa.VISITA && seen.add(i.x() + "," + i.z())) {
						visits++;
					}
					if (i.cosa() == Clero.Cosa.MESSA) {
						assertTrue(his.contains(i.chiesa()));
					}
				}
			}
		}
		System.out.println("  " + priests + " preti, " + PARISHES.size() + " chiese, con un parroco della citta " + with + "; " + doing + "; visite in un ciclo " + visits);
		assertTrue(with > priests && with <= priests * Clero.CHIESE);
		assertEquals(Clero.Cosa.values().length, doing.size(), "every kind of thing is done: " + doing);
		// most masses of the churches that have a priest are said by him
		int said = 0, all = 0;
		for (long d = 28; d < 35; d++) {
			for (Chiesa c : PARISHES) {
				if (Clero.parroco(c) == null) {
					continue;
				}
				for (double h : Messe.ore(c.comunita(), c.ref(), d)) {
					all++;
					said += Clero.celebrate(d, h + 0.3).contains(c.ref()) ? 1 : 0;
				}
			}
		}
		System.out.println("  messe dette dal parroco " + said + " su " + all);
		assertTrue(said > all / 3);
	}

	@Test
	void theYear() {
		long start = 28;
		Set<Anno.Momento> seen = new HashSet<>();
		for (long d = start; d < start + 28; d++) {
			Anno.Momento m = Anno.momento(d);
			if (m != null) {
				assertTrue(seen.add(m), m + " twice");
			}
			for (Chiesa c : PARISHES) {
				double[] hours = Messe.ore(c.comunita(), c.ref(), d);
				for (int k = 0; k + 1 < hours.length; k++) {
					assertTrue(hours[k] + Messe.dura(d) < hours[k + 1]);
				}
				assertTrue(hours.length == 0 || hours[hours.length - 1] + Messe.dura(d) <= 24);
			}
		}
		assertEquals(Anno.Momento.values().length, seen.size(), "" + seen);
		assertEquals(Anno.Stagione.QUARESIMA, Anno.stagione(start + Anno.CENERI));
		assertTrue(Messe.fedeli(50, start + Anno.CENERI) > Messe.fedeli(50, start + Anno.CENERI + 1));
		assertEquals(Anno.VEGLIA, Messe.ore(Comunita.PARROCCHIA, 5, start + CityCalendar.MISTERI_DAY + 1)[0]);
	}

	@Test
	void theFeastsOfTheQuarters() {
		int feasts = 0;
		int[] sizes = new int[4];
		StringBuilder list = new StringBuilder();
		for (Chiesa c : PARISHES) {
			long on = -1;
			for (long d = 28; d < 56; d++) {
				long next = Rione.prossima(c, d);
				if (next == d) {
					assertEquals(-1, on, "once a cycle");
					on = d;
					assertFalse(CityCalendar.solemn(d) || Messe.quaresima(d), c.nome());
					long raised = Rione.raccolta(c, d, d);
					sizes[Rione.livello(raised)]++;
					assertTrue(Rione.raccolta(c, d, d - 5) < raised);
				}
			}
			if (on > 0) {
				feasts++;
				list.append(c.nome()).append(" ").append(CityCalendar.cycleDay(on)).append("; ");
			}
		}
		System.out.println("  feste di rione " + feasts + " " + java.util.Arrays.toString(sizes) + ": " + list);
		assertTrue(feasts >= 12 && sizes[0] > 0 && sizes[1] > 0 && sizes[2] > 0 && sizes[3] == 0, "without the players there are no rockets");
		assertEquals(3, Rione.livello(Rione.COSTO));
	}

	@Test
	void theSexton() {
		Sacrestia s = Sacrestia.nuova(77, 30);
		assertTrue(s.ora(Sacrestia.Compito.APRIRE, 7) && !s.ora(Sacrestia.Compito.CHIUDERE, 7));
		double mass = Messe.ore(Comunita.PARROCCHIA, 77, 30)[0];
		assertTrue(s.ora(Sacrestia.Compito.CAMPANE, mass - 0.3) && !s.ora(Sacrestia.Compito.CAMPANE, mass + 0.1));
		s = s.con(Sacrestia.Compito.APRIRE).con(Sacrestia.Compito.APRIRE).spazza().spazza();
		assertFalse(s.fatto(Sacrestia.Compito.SPAZZARE));
		s = s.spazza();
		assertTrue(s.fatto(Sacrestia.Compito.SPAZZARE));
		assertEquals(2 * Sacrestia.COMPENSO, s.compenso());
		assertEquals(s, Sacrestia.CODEC.parse(JsonOps.INSTANCE, Sacrestia.CODEC.encodeStart(JsonOps.INSTANCE, s).getOrThrow()).getOrThrow());
		for (Sacrestia.Compito c : Sacrestia.Compito.values()) {
			s = s.con(c);
		}
		assertTrue(s.compenso() < 6_000, "it is not a trade to get rich with");
	}
}
