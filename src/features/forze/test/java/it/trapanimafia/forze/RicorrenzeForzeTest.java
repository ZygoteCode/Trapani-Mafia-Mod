package it.trapanimafia.forze;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.provincia.Tempo;
import it.trapanimafia.forze.Cerimonia.Momento;
import it.trapanimafia.forze.Cerimonia.Parte;
import it.trapanimafia.forze.Cerimonia.Posto;
import it.trapanimafia.forze.Cerimonia.Quale;
import it.trapanimafia.personaggi.Accessorio;
import it.trapanimafia.residents.gen.CensusGenerator;
import it.trapanimafia.residents.sim.PlaceBook;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.world.CityLocator;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityDataIO;
import it.trapanimafia.world.city.CityFeatures.Tree;
import it.trapanimafia.world.CityIndex;
import it.trapanimafia.world.city.ZoneMilitari;
import it.trapanimafia.world.city.ZoneMilitari.Zona;
import it.trapanimafia.world.gen.monument.Column;
import it.trapanimafia.world.gen.monument.ZonaMilitare;
import it.trapanimafia.world.route.Closures;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The days of the year, the two ceremonies, the band that runs, the open yard, the draft (phase 28 [FA-10…FA-14, FA-16, FA-17]). */
class RicorrenzeForzeTest {
	private static final long NOVEMBRE = 28 + 24, GIUGNO = 28 + 13;
	private static CityRepository.Loaded city;
	private static Set<Long> tronchi;

	@BeforeAll
	static void load() throws Exception {
		try (InputStream in = RicorrenzeForzeTest.class.getResourceAsStream("/data/trapani_mafia/city/trapani_city.tpcd")) {
			assertNotNull(in);
			CityData data = CityDataIO.read(in);
			city = new CityRepository.Loaded(data, new CityIndex(data));
		}
		tronchi = new HashSet<>();
		for (Tree t : city.data().trees()) {
			tronchi.add(cell(Math.floorDiv(t.xDm(), 10), Math.floorDiv(t.zDm(), 10)));
		}
	}

	private static long cell(int x, int z) {
		return (long) x << 32 ^ z & 0xffffffffL;
	}

	private static boolean libero(int x, int z) {
		return CityLocator.buildingAt(city, x, z) < 0 && !tronchi.contains(cell(x, z));
	}

	@Test
	void theDaysOfTheYear() {
		Set<String> ids = new HashSet<>();
		for (Ricorrenze.Voce v : Ricorrenze.tutte()) {
			assertTrue(ids.add(v.id()), v.id());
			assertFalse(CityCalendar.solemn(v.giorno()) && v.siFa() || CityCalendar.quiet(v.giorno()), v.id() + " is not put on the day of memory");
			assertEquals(v.siFa(), v.dalle() >= 0 && v.alle() > v.dalle(), v.id());
			assertTrue(v.fonte().startsWith("https://") || !v.verificato(), v.id() + " says where its date is from");
			if (v.siFa()) {
				assertEquals(v.data()[1], Tempo.mese(v.giorno()), v.id() + " falls in its month");
			}
		}
		assertEquals(Set.of("aeronautica", "esercito", "repubblica", "marina", "bersaglieri", "unita_nazionale", "caserma_aperta"), ids);
		assertEquals(3, CityCalendar.weekday(NOVEMBRE), "a day of school: a Thursday");
		assertEquals(6, CityCalendar.weekday(GIUGNO), "a Sunday");
		assertEquals("trapani_mafia.news.special.unita_nazionale", Ricorrenze.notizia(NOVEMBRE));
		assertNull(Ricorrenze.notizia(NOVEMBRE + 1));
	}

	@Test
	void theMomentsComeOneAfterTheOther() {
		assertNull(Cerimonia.quale(NOVEMBRE - 1));
		assertEquals(Momento.NIENTE, Cerimonia.momento(NOVEMBRE, 9.3));
		assertEquals(Momento.NIENTE, Cerimonia.momento(NOVEMBRE, 11.7));
		assertEquals(Momento.NIENTE, Cerimonia.momento(NOVEMBRE + 2, 10.4));
		for (long day : new long[] {NOVEMBRE, GIUGNO}) {
			List<Momento> seen = new ArrayList<>();
			for (double h = 9; h < 13; h += 0.01) {
				Momento m = Cerimonia.momento(day, h);
				if (seen.isEmpty() || seen.getLast() != m) {
					seen.add(m);
				}
			}
			assertEquals(day == NOVEMBRE ? List.of(Momento.NIENTE, Momento.RADUNO, Momento.BANDIERA, Momento.CORONA, Momento.SILENZIO, Momento.PAROLE, Momento.FIORI, Momento.SALUTO, Momento.NIENTE)
					: List.of(Momento.NIENTE, Momento.RADUNO, Momento.BANDIERA, Momento.PAROLE, Momento.ONORI, Momento.SALUTO, Momento.NIENTE), seen);
		}
		assertEquals(0, Cerimonia.bandiera(NOVEMBRE, 9.9));
		assertEquals(1, Cerimonia.bandiera(NOVEMBRE, 10.3));
		assertEquals(0, Cerimonia.bandiera(NOVEMBRE, 19));
		assertEquals(0, Cerimonia.bandiera(NOVEMBRE + 1, 10.3));
		// all six articles are read and all seven names are called, in order
		int last = -1;
		Set<Integer> read = new HashSet<>(), called = new HashSet<>();
		for (double h = 10; h < 12; h += 0.005) {
			Momento m = Cerimonia.momento(GIUGNO, h);
			int n = Cerimonia.numero(Quale.GIUGNO, m, h);
			if (m == Momento.PAROLE) {
				read.add(n);
				assertTrue(n >= last);
				last = n;
			} else if (m == Momento.ONORI) {
				called.add(n);
			}
		}
		assertEquals(Cerimonia.ARTICOLI, read.size());
		assertEquals(Cerimonia.CHIAMATE, called.size());
		assertTrue(Cerimonia.sobria(NOVEMBRE, 10.6) && !Cerimonia.sobria(GIUGNO, 10.6));
	}

	/** Nobody stands in a tree, in the monument, in the wreath or in somebody else, at any moment of either ceremony. */
	@Test
	void everybodyInTheSquareHasTheirPlace() {
		Set<String> wrong = new java.util.TreeSet<>();
		Map<Quale, Integer> most = new EnumMap<>(Quale.class);
		for (long day : new long[] {NOVEMBRE, GIUGNO}) {
			Quale q = Cerimonia.quale(day);
			Set<Long> things = new HashSet<>();
			things.add(cell(Cerimonia.ASTA[0], Cerimonia.ASTA[1]));
			things.add(cell(Cerimonia.LEGGIO[0], Cerimonia.LEGGIO[1]));
			if (q == Quale.GIUGNO) {
				things.add(cell(Cerimonia.TAVOLO[0], Cerimonia.TAVOLO[1]));
				things.add(cell(Cerimonia.TAVOLO[0] + 1, Cerimonia.TAVOLO[1]));
			} else {
				for (int k = -3; k <= 3; k++) {
					things.add(cell(Cerimonia.CORONA[0] + k, Cerimonia.CORONA[1])); // the wreath and the flowers on its two sides
				}
				things.add(cell(Cerimonia.ATTESA[0], Cerimonia.ATTESA[1]));
			}
			for (long t : things) {
				if (!libero((int) (t >> 32), (int) t)) {
					wrong.add("a thing in a tree or a wall: " + (t >> 32) + " " + (int) t);
				}
			}
			for (double h = 9.4; h < 12.1; h += 0.01) {
				Momento m = Cerimonia.momento(day, h);
				if (m == Momento.NIENTE) {
					continue;
				}
				Set<Long> taken = new HashSet<>();
				int n = 0;
				for (Parte p : Parte.values()) {
					for (int k = 0; k < p.di(q); k++, n++) {
						Posto at = Cerimonia.posto(q, m, h, p, k);
						String who = q + " " + m + " " + p + " " + k + " at " + at.x() + " " + at.z();
						if (!taken.add(cell(at.x(), at.z()))) {
							wrong.add("two there: " + who);
						}
						if (things.contains(cell(at.x(), at.z()))) {
							wrong.add("in a thing: " + who);
						}
						if (Math.abs(at.x() - Cerimonia.MONUMENTO[0]) <= 3 && Math.abs(at.z() - Cerimonia.MONUMENTO[1]) <= 3) {
							wrong.add("on the monument: " + who);
						}
						if (!libero(at.x(), at.z())) {
							wrong.add("in a wall or a tree: " + who);
						}
						assertTrue(at.verso() >= 0 && at.verso() < 4);
						Accessorio[] hands = Cerimonia.mani(q, m, h, p, k);
						assertEquals(2, hands.length);
						if (m == Momento.SILENZIO && p != Parte.VIGILI) {
							assertEquals(Gesto.SULL_ATTENTI, Cerimonia.gesto(q, m, h, p, k), who + " keeps still");
						}
					}
				}
				most.merge(q, n, Math::max);
			}
		}
		assertTrue(wrong.isEmpty(), wrong.size() + ":\n" + String.join("\n", wrong));
		System.out.println("in the square: " + most);
		assertTrue(most.values().stream().allMatch(n -> n >= 45 && n <= 60), most.toString());
	}

	@Test
	void theWreathAndTheFlowers() {
		assertEquals(0, Cerimonia.portata(Quale.NOVEMBRE, Momento.BANDIERA, 10.1));
		assertEquals(1, Cerimonia.portata(Quale.NOVEMBRE, Momento.SILENZIO, 10.6));
		double before = 0;
		for (double h = 10.2; h < 10.5; h += 0.005) {
			double t = Cerimonia.portata(Quale.NOVEMBRE, Momento.CORONA, h);
			assertTrue(t >= before && t <= 1);
			before = t;
		}
		assertEquals(1, before, 1e-6, "it is laid before the bugle");
		Set<Integer> laid = new HashSet<>();
		for (double h = 11.2; h < 11.5; h += 0.002) {
			laid.add(Cerimonia.aiFiori(Quale.NOVEMBRE, Momento.FIORI, h));
		}
		assertEquals(Parte.CLASSE.quanti, laid.size(), "every child lays their flowers");
		// those of the barracks who are in the square are not in the yard meanwhile
		long away = java.util.stream.IntStream.range(0, 26).filter(k -> Cerimonia.inPiazza(k, NOVEMBRE, 10.3)).count();
		assertEquals(13, away);
		assertNull(InCaserma.dove(ZoneMilitari.di("giannettino"), 8, 26, NOVEMBRE, 10.3));
	}

	@Test
	void theStreetsRoundTheSquareAreShut() {
		Set<Long> legs = Closures.intorno(city, Cerimonia.MONUMENTO[0], Cerimonia.MONUMENTO[1], 40);
		assertFalse(legs.isEmpty());
		Closures.passing("cerimonia", legs);
		Closures.passing(Set.of(1L << 20 | 2));
		int road = (int) (legs.iterator().next() >> 20), point = (int) (legs.iterator().next() & 0xFFFFF);
		assertTrue(Closures.leg(road, point, point + 1) && Closures.leg(1, 2, 3), "a ceremony and a procession on one day");
		Closures.passing("cerimonia", Set.of());
		assertTrue(Closures.leg(1, 2, 3) && !Closures.leg(road, point, point + 1));
		Closures.passing(Set.of());
		assertFalse(Closures.leg(1, 2, 3));
	}

	@Test
	void sixPeopleAreThanked() {
		List<Resident> all = List.copyOf(CensusGenerator.generate(city.data(), PlaceBook.get(), 20_281L, 3600).residents());
		Set<UUID> before = new HashSet<>();
		for (long year = 0; year < 5; year++) {
			List<Onorificenze.Premiato> six = Onorificenze.scegli(all, year);
			assertEquals(6, six.size(), year + ": " + six.stream().map(Onorificenze.Premiato::motivo).toList() + " " + Onorificenze.MOTIVI.stream().map(m -> m.id() + " " + all.stream().filter(m.chi()).count()).toList());
			assertEquals(6, six.stream().map(Onorificenze.Premiato::motivo).distinct().count());
			for (Onorificenze.Premiato p : six) {
				assertTrue(before.add(p.chi().id()), "nobody twice in five years");
				assertTrue(p.chi().faction.isEmpty());
			}
			assertEquals(six, Onorificenze.scegli(all, year), "always the same ones for a year");
		}
	}

	@Test
	void theBandRunsAtEightKilometresAnHour() {
		Fanfara f = Fanfara.di(city);
		assertNotNull(f, "there is a way down the Corso");
		assertEquals(8, Fanfara.PASSO * 20 * 3.6, 1e-9);
		System.out.printf("the band: %.0f blocks, before the cathedral at %.0f, there at %.2f, gone at %.2f%n", f.via().length(), f.duomo(), f.arriva(), f.finisce());
		assertTrue(f.finisce() > 21 && f.finisce() < 23.2, "over before it is late: " + f.finisce());
		assertEquals(Ricorrenze.di("bersaglieri").alle(), f.finisce(), 0.6, "as the diary says");
		Set<Fanfara.Fase> seen = EnumSet.noneOf(Fanfara.Fase.class);
		double last = -1;
		for (double h = 18; h < 24; h += 0.001) {
			Fanfara.Fase phase = f.fase(h);
			seen.add(phase);
			if (phase == Fanfara.Fase.NIENTE) {
				continue;
			}
			double w = f.testa(h);
			assertTrue(w >= last - 1e-9 && (last < 0 || w - last <= Fanfara.PASSO + 1e-9), "never back, never faster than a run: " + h);
			assertTrue(w >= 0 && w <= f.via().length());
			if (f.fase(h - 0.001) == phase) {
				assertEquals(f.corre(h), w - last > 1e-6, "moves only when it runs: " + h);
			}
			last = w;
			double[] a = f.fila(h, 0), b = f.fila(h, 3);
			assertTrue(Math.hypot(a[0] - b[0], a[1] - b[1]) <= 3 * Fanfara.DIETRO + 0.01);
		}
		assertEquals(Fanfara.Fase.values().length, seen.size());
		Map<Accessorio, Integer> brass = new EnumMap<>(Accessorio.class);
		for (int k = 0; k < Fanfara.PERSONE; k++) {
			brass.merge(Fanfara.strumento(k), 1, Integer::sum);
		}
		assertEquals(Map.of(Accessorio.TROMBA, 7, Accessorio.TROMBONE, 3, Accessorio.FLICORNO_BASSO, 2), brass, "brass alone: nobody runs with a drum");
		int in = 0;
		Set<Long> feet = new HashSet<>();
		assertTrue(f.pubblico().size() >= 48, "somebody looks on all along it: " + f.pubblico().size());
		for (int[] at : f.pubblico()) {
			assertTrue(Math.hypot(f.via().point(f.via().nearest(at[0] + 0.5, at[1] + 0.5, 100), 0)[0] - at[0] - 0.5, f.via().point(f.via().nearest(at[0] + 0.5, at[1] + 0.5, 100), 0)[1] - at[1] - 0.5) > 1.7, "not where the band goes by");
			in += libero(at[0], at[1]) ? 0 : 1;
			assertTrue(feet.add(cell(at[0], at[1])), "two in one place");
		}
		assertTrue(in == 0, in + " of the public in a wall");
		assertFalse(Closures.intorno(city, f.fila(20, 0)[0], f.fila(20, 0)[1], 30).isEmpty(), "the cars wait");
	}

	/** From nine to five of one day: the square and not the inside; some fifty people, never two in one place, nobody in a wall. */
	@Test
	void theYardIsOpenOneDay() {
		Zona z = ZoneMilitari.di(CasermeAperte.ZONA);
		assertFalse(CasermeAperte.aperto(NOVEMBRE, 8.9) || CasermeAperte.aperto(NOVEMBRE, 17) || CasermeAperte.aperto(NOVEMBRE + 1, 11));
		assertTrue(CasermeAperte.aperto(NOVEMBRE, 9) && CasermeAperte.aperto(NOVEMBRE, 16.9));
		assertTrue(CasermeAperte.visitabile(0, 20) && !CasermeAperte.visitabile(0, 38) && !CasermeAperte.visitabile(24, 20), "never into a building");
		assertTrue(CasermeAperte.VISITE >= 40 && CasermeAperte.VISITE <= 60);
		ZonaMilitare yard = ZonaMilitare.di(z);
		Set<String> things = new HashSet<>(Set.of("-6 6", "-7 6", "-8 6", "-15 19", "-15 18", "-15 17", "-15 25", "-15 24", "-15 23", "15 15", "15 16", "15 17", "14 22", "15 22", "14 25", "15 25")), wrong = new java.util.TreeSet<>();
		int most = 0;
		for (double h = 8.9; h < 17.2; h += 0.01) {
			Set<String> taken = new HashSet<>(Set.of("-16 23", "-16 24", "-16 25", "16 24", "-16 17"));
			for (int k = 0; k < 26; k++) {
				Posti.Posto p = CasermeAperte.servizio(k);
				if (p != null) {
					taken.add(p.u() + " " + p.v());
				}
			}
			int n = 0;
			for (int k = 0; k < CasermeAperte.VISITE; k++) {
				int[] at = CasermeAperte.visita(k, h);
				if (at == null) {
					continue;
				}
				n++;
				assertTrue(CasermeAperte.aperto(NOVEMBRE, h), "nobody before nine nor after five: " + h);
				assertTrue(CasermeAperte.visitabile(at[0], at[1]));
				if (!taken.add(at[0] + " " + at[1]) && at[1] > 2) {
					wrong.add("two at " + at[0] + " " + at[1]);
				}
			}
			most = Math.max(most, n);
			taken.addAll(things);
			for (String s : taken) {
				int u = Integer.parseInt(s.split(" ")[0]), v = Integer.parseInt(s.split(" ")[1]);
				Column c = yard.plan(z.x(u, v), z.z(u, v), new Column());
				String feet = c.get(1);
				if (v > 4 && feet != null && !feet.contains("air") && !feet.contains("riga_bianca") && !feet.contains("light")) {
					wrong.add(s + " is in " + feet);
				}
			}
		}
		assertTrue(wrong.isEmpty(), String.join("\n", wrong));
		System.out.println("at most " + most + " visitors at once");
		assertTrue(most >= 8 && most <= 20, "not a crowd, not a desert: " + most);
		assertNotNull(InCaserma.dove(z, 1, 26, NOVEMBRE, 10));
		assertNull(InCaserma.dove(z, 22, 26, NOVEMBRE, 10), "who has the day off");
		assertEquals(Posti.di(10, 26, NOVEMBRE + 1, 10), InCaserma.dove(z, 10, 26, NOVEMBRE + 1, 10), "the day after everything is as always");
	}

	@Test
	void whoDidTheDraft() {
		Map<Leva.Come, Integer> men = new EnumMap<>(Leva.Come.class);
		for (int k = 0; k < 10_000; k++) {
			assertEquals(Leva.Come.MAI, Leva.di(true, 20 + k % 70, k * 7919L));
			assertEquals(Leva.Come.MAI, Leva.di(false, 40 - k % 22, k * 7919L), "born after 1985");
			men.merge(Leva.di(false, 41 + k % 30, it.trapanimafia.world.gen.CityHash.mix(k)), 1, Integer::sum);
			assertTrue(Leva.di(false, 80, k * 7919L) != Leva.Come.OBIETTORE, "there was no other way yet");
		}
		assertNull(men.get(Leva.Come.MAI), "of the men of those years nobody was forgotten");
		assertEquals(0.70, men.get(Leva.Come.SOLDATO) / 10_000.0, 0.03);
		assertEquals(0.12, men.get(Leva.Come.OBIETTORE) / 10_000.0, 0.02);
	}

	@Test
	void theBarGoesAndComes() {
		assertEquals(0, Barra.posto(0, 40));
		assertEquals(Barra.LARGA - 1, Barra.posto(20, 40));
		assertEquals(2, Barra.voto(Barra.posto(10, 40)));
		assertEquals(0, Barra.voto(0));
		for (int turn : CasermeAperte.GIRI) {
			int good = 0;
			for (int t = 0; t < turn; t++) {
				good += Barra.voto(Barra.posto(t, turn)) == 2 ? 1 : 0;
			}
			assertTrue(good >= 2 && good <= turn / 3, "one can, with some care: " + good + " of " + turn);
		}
	}
}
