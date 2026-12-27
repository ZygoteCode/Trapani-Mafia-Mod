package it.trapanimafia.ombre;

import it.trapanimafia.arredi.GameBlocks;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.DailyEvents;
import it.trapanimafia.core.ModLang;
import it.trapanimafia.ombre.Prevenzione.Cortile;
import it.trapanimafia.ombre.Prevenzione.Giro;
import it.trapanimafia.ombre.Prevenzione.Sosta;
import it.trapanimafia.ombre.SeraCorso.Lezione;
import it.trapanimafia.ombre.Uscita.Bisogno;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.realestate.compra.PagineScritte;
import it.trapanimafia.sanita.Serd;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import it.trapanimafia.world.gen.monument.ServizioDipendenze;
import it.trapanimafia.world.live.OpenGround;
import it.trapanimafia.world.live.SetUps;
import net.minecraft.core.BlockPos;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The van, the schools, the posters, the evenings on foot, the course, the armchair (phase 30 [DD-27…DD-33]). */
class PrevenzioneTest {
	private static final long YEARS = 28 * 12;

	@BeforeAll
	static void blocks() throws Exception {
		GameBlocks.containers();
	}

	// ------------------------------------------------------------------ the days

	@Test
	void theVanGoesEverywhere() {
		Map<String, Integer> where = new HashMap<>();
		for (long day = 0; day < YEARS; day++) {
			Sosta s = Prevenzione.camper(day);
			if (s == null) {
				continue;
			}
			assertTrue(s.alle() - s.dalle() >= 3 && s.alle() <= 21, s.id() + ": some hours, never at night");
			assertEquals(s.giornata(), Prevenzione.giornata(day));
			if (s.giornata()) {
				assertEquals(5, CityCalendar.weekday(day), "a Saturday");
				assertEquals(6, Prevenzione.mese(day));
				assertTrue(s.ora(Prevenzione.messaggio()));
				continue;
			}
			assertFalse(CityCalendar.solemn(day) || CityCalendar.quiet(day) || CityCalendar.holiday(day), "nothing else is put on a day that has something of its own");
			where.merge(s.id(), 1, Integer::sum);
		}
		assertEquals(Prevenzione.soste().size(), where.size(), "every place has its turn: " + where);
		int least = 999, most = 0;
		for (Sosta s : Prevenzione.soste()) {
			if (s.dalle() < 12) {
				least = Math.min(least, where.get(s.id()));
				most = Math.max(most, where.get(s.id()));
			}
		}
		assertTrue(most - least <= 1, "the four towns alike: " + where);
		System.out.println("camper in " + YEARS / 28 + " anni: " + where);
	}

	@Test
	void theYear() {
		Map<String, Integer> schools = new HashMap<>();
		int mornings = 0, walks = 0, courses = 0;
		Set<Integer> themes = new HashSet<>();
		for (long day = 0; day < YEARS; day++) {
			Cortile c = Prevenzione.scuola(day);
			if (c != null) {
				assertTrue(CityCalendar.weekday(day) < 5 && DailyEvents.school(day), "there are lessons");
				assertTrue(Set.of(2, 6, 10).contains(Prevenzione.mese(day)), "in October, in February, before the summer: " + Prevenzione.mese(day));
				schools.merge(c.id(), 1, Integer::sum);
				mornings++;
			}
			Giro g = Prevenzione.giro(day);
			if (g != null) {
				assertTrue(CityCalendar.weekday(day) == 4 || CityCalendar.weekday(day) == 5);
				assertEquals(Uscita.SERA + 1, g.posti().size());
				walks++;
			}
			if (Prevenzione.corso(day)) {
				assertEquals(1, CityCalendar.weekday(day));
				assertFalse(Serd.gruppo(day, 18.5) || Serd.familiari(day, 18.5), "the room is free");
				courses++;
			}
			int theme = Prevenzione.tema(day);
			assertTrue(theme >= 0 && theme < 4);
			themes.add(theme);
		}
		assertEquals(YEARS / 28 * 3, mornings);
		assertEquals(Prevenzione.cortili().size(), schools.size());
		assertTrue(schools.values().stream().allMatch(n -> Math.abs(n - YEARS / 28 * 3.0 / schools.size()) <= 1), "" + schools);
		assertEquals(4, themes.size());
		assertTrue(walks >= YEARS / 28 * 4 && courses >= YEARS / 28 * 2, walks + " walks, " + courses + " evenings of the course");
		for (int m = 6; m <= 8; m++) {
			int month = m;
			long d = Prevenzione.quando(0, x -> Prevenzione.mese(x) == month);
			assertEquals(m == 6 ? 0 : 1, Prevenzione.tema(d), "the end of the school, then the summer");
		}
	}

	@Test
	void whatTheGazzettaSays() {
		Set<String> said = new HashSet<>();
		int days = 0;
		for (long day = 0; day < 28; day++) {
			String n = Campagna.notizia(day);
			if (n == null) {
				continue;
			}
			days++;
			String[] parts = n.split("\\|");
			said.add(parts[0]);
			for (String key : parts) {
				scritto(key);
			}
		}
		String n = "trapani_mafia.news.special.ombre_";
		assertTrue(said.containsAll(List.of(n + "giornata", n + "scuola", n + "camper", n + "manifesti")), "" + said);
		assertTrue(days <= 16, "it is not in the news every day: " + days);
	}

	// ------------------------------------------------------------------ the places

	private static boolean libero(int x, int z) {
		CityRepository.Loaded l = CityRepository.at(x, z);
		return OpenGround.free(l.data(), l.index(), x, z, OpenGround.Where.ANYWHERE);
	}

	/** The columns a thing takes; all on free ground, all at one height. */
	private static Set<Long> colonne(SetUps.SetUp s, int y) {
		Set<Long> out = new HashSet<>();
		int low = s.blocks().get().keySet().stream().mapToInt(BlockPos::getY).min().orElseThrow();
		assertEquals(y, low, s.id());
		for (BlockPos p : s.blocks().get().keySet()) {
			out.add(BlockPos.asLong(p.getX(), 0, p.getZ()));
		}
		return out;
	}

	private static long colonna(double[] at) {
		return BlockPos.asLong((int) Math.floor(at[0]), 0, (int) Math.floor(at[1]));
	}

	/** The columns under the van. */
	private static Set<Long> sotto(Sosta s) {
		Set<Long> out = new HashSet<>();
		for (double a = -3.7; a <= 3.0; a += 0.25) {
			for (double b = -1.1; b <= 1.1; b += 0.275) {
				out.add(colonna(s.accanto(b, -a)));
			}
		}
		return out;
	}

	private static void prende(Set<Long> taken, long column, int y, String what) {
		int x = BlockPos.getX(column), z = BlockPos.getZ(column);
		assertTrue(taken.add(column), what + ": somebody is there already, " + x + " " + z);
		assertTrue(libero(x, z), what + ": it is not free ground, " + x + " " + z);
		assertEquals(y, CityTerrain.standY(x, z), what + ": not on one level, " + x + " " + z);
	}

	@Test
	void whereTheVanStands() {
		List<Sosta> all = new ArrayList<>(Prevenzione.soste());
		for (Sosta s : all) { // out in the province, on Saturdays, it is a short walk from the service of that town
			Serd.Sede near = Serd.vicina(s.x(), s.z());
			assertTrue(near.grande() || Math.hypot(near.x() - s.x(), near.z() - s.z()) < 130, s.id());
		}
		all.add(Prevenzione.camper(Prevenzione.quando(0, Prevenzione::giornata)));
		for (Sosta s : all) {
			int y = CityTerrain.standY((int) Math.floor(s.x()), (int) Math.floor(s.z()));
			Set<Long> taken = new HashSet<>();
			for (long c : sotto(s)) {
				prende(taken, c, y, s.id() + " van");
			}
			for (SetUps.SetUp p : Camper.banco(s)) {
				for (long c : colonne(p, y)) {
					prende(taken, c, y, p.id());
				}
			}
			for (double[] at : new double[][] {s.accanto(2.3, -1.6), s.accanto(3.4, 3.3)}) {
				prende(taken, colonna(at), y, s.id() + " who works there");
			}
			for (int k = 0; k < Camper.RAGAZZI; k++) {
				prende(taken, colonna(s.accanto(5.2 + 0.7 * (k % 2), 0.2 + 1.2 * k)), y, s.id() + " young " + k);
			}
			if (s.giornata()) {
				for (int k = 0; k < Camper.BANDA; k++) {
					prende(taken, colonna(Camper.banda(s, k)), y, "band " + k);
				}
				for (int k = 0; k < Camper.PUBBLICO; k++) {
					prende(taken, colonna(Camper.pubblico(s, k)), y, "public " + k);
				}
				prende(taken, colonna(Camper.voce(s)), y, "voice");
			}
			for (Serd.Sede o : Serd.sedi()) { // the door of the service is not shut by it
				assertTrue(!taken.contains(BlockPos.asLong(o.x(), 0, o.z())), s.id());
			}
		}
	}

	@Test
	void theYards() {
		for (Cortile c : Prevenzione.cortili()) {
			int y = CityTerrain.standY(c.x(), c.z());
			Set<Long> taken = new HashSet<>();
			for (long k : colonne(Laboratorio.lavagna(c), y)) {
				prende(taken, k, y, c.id() + " board");
			}
			int mid = c.x() + c.largo() / 2;
			for (int[] at : new int[][] {{mid - 3, c.z() + 1}, {mid + 2, c.z() + 1}, {c.x() + c.largo() - 1, c.z() + 4}}) {
				prende(taken, BlockPos.asLong(at[0], 0, at[1]), y, c.id() + " grown-up");
			}
			List<int[]> all = Laboratorio.classe(c);
			assertTrue(all.size() >= 10, "a class");
			for (int[] at : all) {
				prende(taken, BlockPos.asLong(at[0], 0, at[1]), y, c.id() + " pupil");
				assertTrue(at[0] >= c.x() && at[0] < c.x() + c.largo() && at[1] >= c.z() && at[1] < c.z() + c.fondo());
			}
			CityRepository.Loaded l = CityRepository.get();
			assertTrue(l.data().pois().stream().anyMatch(p -> p.kind() == PoiKind.SCHOOL && Math.hypot(p.blockX() - mid, p.blockZ() - c.z()) < 45), c.id() + ": there is a school there");
		}
	}

	@Test
	void postersAndBenches() {
		CityRepository.Loaded l = CityRepository.get();
		for (long day : new long[] {0, 13, 21}) {
			List<SetUps.SetUp> all = Campagna.manifesti(day);
			assertEquals(Prevenzione.manifesti().size(), all.size());
			for (SetUps.SetUp s : all) {
				int y = CityTerrain.standY(s.x(), s.z());
				Set<Long> taken = new HashSet<>();
				for (long c : colonne(s, y)) {
					prende(taken, c, y, s.id());
				}
				assertTrue(l.data().pois().stream().anyMatch(p -> p.kind() == PoiKind.BUS_STOP && Math.hypot(p.blockX() - s.x(), p.blockZ() - s.z()) < 11), s.id() + ": by a stop");
				assertEquals("[Block{trapani_mafia:totem_campagna_" + Prevenzione.tema(day) + "}]", s.blocks().get().values().stream().map(b -> b.getBlock().toString()).distinct().toList().toString());
			}
		}
		for (long day = 0; day < 28; day++) {
			Giro g = Prevenzione.giro(day);
			if (g == null) {
				assertTrue(Passo.panchine(day).isEmpty());
				continue;
			}
			int y0 = CityTerrain.standY(g.via()[0], g.via()[1]);
			prende(new HashSet<>(), BlockPos.asLong(g.via()[0], 0, g.via()[1]), y0, g.id());
			prende(new HashSet<>(), BlockPos.asLong(g.via()[0] + 1, 0, g.via()[1] + 1), y0, g.id());
			for (int k = 1; k <= Uscita.SERA; k++) {
				int[] at = g.posti().get(k), before = g.posti().get(k - 1);
				prende(new HashSet<>(), BlockPos.asLong(at[0], 0, at[1]), CityTerrain.standY(at[0], at[1]), g.id() + " " + k);
				double far = Math.hypot(at[0] - before[0], at[1] - before[1]);
				assertTrue(far > 20 && far < 70, "a few steps: " + far);
			}
			List<Integer> tonight = Uscita.stasera(day);
			assertEquals(tonight.stream().filter(Uscita::siede).count(), Passo.panchine(day).size(), "a bench for each of those who sit");
			for (int b = 0; b < Uscita.SERA; b++) { // there is room for it wherever they happen to be
				SetUps.SetUp s = Passo.panchina(g, b);
				int y = CityTerrain.standY(s.x(), s.z());
				Set<Long> taken = new HashSet<>();
				for (long c : colonne(s, y)) {
					prende(taken, c, y, s.id());
				}
				assertTrue(taken.contains(BlockPos.asLong(s.x(), 0, s.z())), "one sits on it");
			}
		}
	}

	/** The dummy lies in the middle of the ring: no chair under it, room for who teaches. */
	@Test
	void theRoomOfTheCourse() {
		long day = Prevenzione.quando(0, Prevenzione::corso);
		List<SetUps.SetUp> all = SeraCorso.manichino(day);
		assertEquals(1, all.size());
		assertTrue(SeraCorso.manichino(day + 1).isEmpty());
		Set<Long> taken = new HashSet<>();
		for (BlockPos p : all.getFirst().blocks().get().keySet()) {
			taken.add(BlockPos.asLong(p.getX(), 0, p.getZ()));
		}
		List<int[]> others = new ArrayList<>();
		for (int[] s : ServizioDipendenze.SEDIE) {
			others.add(Serd.punto(new int[] {ServizioDipendenze.CERCHIO[0] + s[0], ServizioDipendenze.CERCHIO[1] + s[1], 0}));
		}
		others.add(Serd.punto(new int[] {ServizioDipendenze.CERCHIO[0], ServizioDipendenze.CERCHIO[1] - 1, 0}));
		for (int[] at : others) {
			assertTrue(taken.add(BlockPos.asLong(at[0], 0, at[1])), "it lies on a chair, or on who teaches: " + at[0] + " " + at[1]);
		}
	}

	// ------------------------------------------------------------------ the wheel, the three ways

	@Test
	void theWheel() {
		SplittableRandom rng = new SplittableRandom(3028);
		int[] asked = new int[Ruota.DOMANDE], rows = new int[3];
		for (int n = 0; n < 6_000; n++) {
			long who = rng.nextLong(), day = rng.nextInt(4_000);
			Ruota r = Ruota.nuova(day);
			Set<Integer> seen = new HashSet<>();
			while (!r.finita()) {
				int q = Ruota.domanda(who, day, r.turno());
				assertTrue(seen.add(q), "twice the same question");
				asked[q]++;
				assertSame(r, r.gira(), "one answers first");
				Ruota said = r.risponde(rng.nextInt(3));
				assertSame(said, said.risponde(0), "one answers once");
				r = said.gira();
			}
			assertEquals(Ruota.GIRI, seen.size());
		}
		for (int q = 0; q < Ruota.DOMANDE; q++) {
			assertTrue(asked[q] > 6_000 * 5 / 12 * 0.7, "question " + q + " comes up: " + asked[q]);
			Set<Integer> lines = new HashSet<>();
			for (int k = 0; k < 3; k++) {
				lines.add(Ruota.riga(q, k));
				rows[k] += Ruota.buona(q, Ruota.riga(q, k)) ? 1 : 0;
			}
			assertEquals(3, lines.size());
			int question = q;
			assertEquals(1, java.util.stream.IntStream.range(0, 3).filter(a -> Ruota.buona(question, a)).count());
		}
		assertTrue(rows[0] >= 3 && rows[1] >= 3 && rows[2] >= 3, "the good answer is not always the same line");
	}

	@Test
	void threeWays() {
		for (long day = 0; day < 400; day++) {
			Set<Integer> what = new HashSet<>();
			TreNo n = TreNo.nuovo(day);
			for (int k = 0; k < TreNo.RAGAZZI; k++) {
				assertTrue(what.add(TreNo.situazione(day, k)));
				assertSame(n, n.avanti(), "something is said first");
				TreNo said = n.dice((int) (day + k) % 3);
				assertSame(said, said.dice(1));
				n = said.avanti();
			}
			assertTrue(n.finito() && n.tutti());
			assertSame(n, n.dice(0));
		}
		assertFalse(TreNo.nuovo(1).dice(0).avanti().dice(0).avanti().dice(0).avanti().tutti());
	}

	// ------------------------------------------------------------------ the evenings

	@Test
	void anEveningOnFoot() {
		int crews = 0;
		Map<Integer, Integer> met = new HashMap<>();
		for (long day = 0; day < 6_000; day++) {
			List<Integer> all = Uscita.stasera(day);
			assertEquals(Uscita.SERA, all.size());
			assertEquals(Uscita.SERA, new HashSet<>(all).size());
			assertEquals(all, Uscita.stasera(day));
			Set<Bisogno> needs = new HashSet<>();
			for (int who : all) {
				assertTrue(needs.add(Uscita.serve(who)), "two who need the same");
				assertTrue(Uscita.basta(who, Uscita.serve(who)));
				assertTrue(java.util.Arrays.stream(Bisogno.values()).filter(b -> Uscita.basta(who, b)).count() <= 2);
				met.merge(who, 1, Integer::sum);
			}
			assertTrue(needs.contains(Bisogno.ASCOLTO), "there is always somebody who only wants to talk");
			int unwell = -1;
			for (int k = 0; k < all.size(); k++) {
				unwell = Uscita.serve(all.get(k)) == Bisogno.SOCCORSO ? k : unwell;
			}
			assertTrue(unwell == -1 || unwell == 2, "never first, never last: " + unwell);
			crews += unwell > 0 ? 1 : 0;
		}
		assertEquals(33.3, crews / 60.0, 2.5, "one evening out of three");
		assertEquals(Uscita.INCONTRI, met.size());
		Uscita.Diario d = Uscita.Diario.MAI.torna(5, 4).torna(11, 3);
		assertEquals(7, d.persone());
		assertEquals(2, d.volte());
		assertEquals(d, Uscita.Diario.CODEC.parse(com.mojang.serialization.JsonOps.INSTANCE, Uscita.Diario.CODEC.encodeStart(com.mojang.serialization.JsonOps.INSTANCE, d).getOrThrow()).getOrThrow());
	}

	// ------------------------------------------------------------------ the course

	@Test
	void twoTuesdays() {
		assertEquals(2, Corso.tutte());
		Corso c = Corso.MAI;
		assertFalse(c.fatto());
		c = c.sera(1);
		assertSame(c, c.sera(1), "one evening is one evening");
		assertFalse(c.fatto());
		c = c.sera(15);
		assertTrue(c.fatto());
		assertSame(c, c.sera(22));
		assertEquals(c, Corso.CODEC.parse(com.mojang.serialization.JsonOps.INSTANCE, Corso.CODEC.encodeStart(com.mojang.serialization.JsonOps.INSTANCE, c).getOrThrow()).getOrThrow());
		assertTrue(Allarme.segni(true) > Allarme.segni(false) && Allarme.tardi(true) > Allarme.tardi(false));
		assertEquals(Allarme.SEGNI, Allarme.segni(false));
		SplittableRandom rng = new SplittableRandom(33);
		int most = 0;
		for (int n = 0; n < 4_000; n++) { // whoever touches at random gets there too
			Lezione l = new Lezione(1, n % 2, 0, -1);
			int touches = 0;
			while (!l.finita()) {
				l = SeraCorso.passa(l, rng.nextInt(5) == 4 ? "avanti" : Integer.toString(rng.nextInt(4)));
				assertTrue(++touches < 6_000);
			}
			most = Math.max(most, touches);
			assertSame(l, SeraCorso.passa(l, "0"));
		}
		Lezione l = new Lezione(1, 1, 0, -1);
		l = SeraCorso.passa(SeraCorso.passa(l, "0"), "1");
		assertEquals(2, l.n());
		l = SeraCorso.passa(l, "3");
		assertEquals(0, l.n(), "out of order: from the beginning");
		assertEquals(3, l.detto());
		for (long s = 0; s < 90; s++) {
			int[] mixed = Corso.sparsi(s);
			assertEquals(Set.of(0, 1, 2, 3), Set.of(mixed[0], mixed[1], mixed[2], mixed[3]));
			assertNotEquals(0, mixed[0], "not already in their order");
		}
	}

	// ------------------------------------------------------------------ the armchair

	private static final int[] TEMPI = {30, 60, 90};

	@Test
	void fourHours() {
		SplittableRandom rng = new SplittableRandom(3032);
		Set<Integer> met = new HashSet<>();
		double[] random = new double[5];
		for (int many = 2; many <= 4; many++) {
			int all = 3_000;
			for (int n = 0; n < all; n++) {
				long who = rng.nextLong(), day = rng.nextInt(3_000);
				Colloqui c = Colloqui.nuovo(who, day, many);
				assertEquals(many, c.casi().size());
				assertEquals(many, new HashSet<>(c.casi()).size());
				met.addAll(c.casi());
				// whoever understands each of them does all of it in four hours
				Colloqui best = c;
				while (!best.finito()) {
					int one = best.caso(), minutes = 0, after = 0;
					for (int t : TEMPI) {
						for (int d = 0; d < Colloqui.DOPO; d++) {
							if (Colloqui.voto(one, t, d) == 100) {
								minutes = t;
								after = d;
							}
						}
					}
					assertTrue(minutes > 0, "there is an answer for " + one);
					assertTrue(best.puo(minutes), "and time for it");
					best = best.da(minutes).dopo(after);
					assertEquals(2, best.come());
					best = best.avanti();
				}
				assertEquals(100, best.voto());
				// whoever does as they like never does harm, and never gets stuck
				Colloqui any = c;
				while (!any.finito()) {
					assertSame(any, any.dopo(1), "first the time");
					any = any.da(TEMPI[rng.nextInt(3)]);
					assertTrue(any.minuti() >= 0 && any.dati() >= 15);
					if (rng.nextInt(6) == 0) {
						any = any.interrotto(rng.nextInt(any.dati()));
						assertTrue(any.minuti() <= Colloqui.TURNO);
					}
					assertSame(any, any.avanti(), "then what comes after");
					any = any.dopo(rng.nextInt(Colloqui.DOPO)).avanti();
				}
				assertTrue(any.voto() >= 30 && any.voto() <= 100, "" + any.voto());
				random[many] += any.voto() / (double) all;
			}
			assertTrue(random[many] > 45 && random[many] < 72, "listening counts: at random " + random[many]);
		}
		assertEquals(Colloqui.CASI, met.size());
		System.out.printf("colloqui a caso: %.0f con due, %.0f con tre, %.0f con quattro%n", random[2], random[3], random[4]);
	}

	/** They are three trades like the others of the health service, and the pay is of the health service. */
	@Test
	void theTrades() throws Exception {
		int n = 0;
		for (it.trapanimafia.sanita.Mestiere m : it.trapanimafia.sanita.Mestiere.tutti()) {
			if (m.servizio()) {
				assertEquals(new int[] {2, 3, 4}[n++], m.quanti(), m.id());
				assertFalse(m.corsia() || m.strada() || m.volo());
				assertTrue(m.dalle() >= 8 && m.alle() <= 17);
			}
		}
		assertEquals(3, n, "three steps");
	}

	// ------------------------------------------------------------------ the words

	private static void scritto(String key) {
		for (String language : new String[] {ModLang.ITALIAN, ModLang.ENGLISH, ModLang.SICILIAN}) {
			assertNotEquals(key, ModLang.text(language, key), key + " in " + language);
		}
	}

	@Test
	void whatIsSaidIsWritten() {
		List<String> all = new ArrayList<>();
		String c = PaginaPrevenzione.T, s = Laboratorio.T, p = Passo.T, o = SeraCorso.T, t = TurnoServizio.T;
		for (int k = 0; k < Camper.RIGHE; k++) {
			all.add(c + "messaggio." + k);
		}
		for (int k = 0; k < 3; k++) {
			all.addAll(List.of(c + "dice.chi." + k, p + "chi." + k, p + "avanti." + k));
		}
		for (int k = 0; k < 4; k++) {
			all.addAll(List.of("trapani_mafia.ombre.campagna.tv." + k, "trapani_mafia.ombre.campagna.radio." + k));
		}
		for (String x : new String[] {"opzione.ruota", "opzione.chi", "opzione.dove", "dice.ruota", "dice.dove"}) {
			all.add(c + x);
		}
		for (String x : new String[] {"opzione", "opzione.ancora", "dai", "gia"}) {
			all.add(s + x);
		}
		for (String x : new String[] {"opzione.vengo", "opzione.chi", "opzione.casa", "opzione.parla", "vieni", "vieni.ancora", "casa", "basta", "fine", "fine.uno", "mestiere", "mittente", "prossimo", "malato", "malato.chiamato", "malato.altri"}) {
			all.add(p + x);
		}
		for (int k = 0; k < Uscita.INCONTRI; k++) {
			all.addAll(List.of(p + "incontro." + k + ".voce", p + "incontro." + k + ".grazie"));
		}
		for (String x : new String[] {"opzione.resto", "opzione.torno", "dice.prima", "dice.seconda", "dice.ripasso", "dice.gia", "mittente", "sms.prima", "sms.fatto"}) {
			all.add(o + x);
		}
		for (String x : new String[] {"occupato", "comincia", "smette", "minuti", "alzato"}) {
			all.add(t + x);
		}
		for (int k = 0; k < Colloqui.CASI; k++) {
			for (int j = 0; j < 3; j++) {
				all.add(t + "caso." + k + ".dice." + j);
			}
		}
		for (Sosta x : Prevenzione.soste()) {
			all.add(x.nome());
		}
		all.add("trapani_mafia.casi.chiara");
		all.add("subtitles.trapani_mafia.ruota_domande");
		all.forEach(PrevenzioneTest::scritto);
		assertTrue(ModLang.text(ModLang.ITALIAN, c + "messaggio.0").contains("Giornata internazionale contro l'abuso e il traffico illecito di droga"), "the day has its own name");
	}

	/** Every page, in every state one may find it in. */
	@Test
	void thePages() throws Exception {
		Map<String, Pagina> all = new LinkedHashMap<>();
		long day = Prevenzione.quando(0, Prevenzione::giornata);
		all.put("camper", PaginaPrevenzione.camper(Prevenzione.soste().getFirst(), false));
		all.put("giornata", PaginaPrevenzione.camper(Prevenzione.camper(day), true));
		all.put("camper_via", PaginaPrevenzione.camper(null, false));
		all.put("dove", PaginaPrevenzione.dove(1));
		for (int q = 0; q < Ruota.DOMANDE; q++) {
			all.put("ruota" + q, PaginaPrevenzione.ruota(new Ruota(1, q % 5, -1), q));
			for (int a = 0; a < 3; a++) {
				all.put("ruota" + q + "_" + a, PaginaPrevenzione.ruota(new Ruota(1, q % 5, a), q));
			}
		}
		all.put("ruota_fine", PaginaPrevenzione.fine());
		for (long d = 0; d < 6; d++) {
			for (int k = 0; k < 3; k++) {
				all.put("no" + d + "_" + k, PaginaPrevenzione.treNo(new TreNo(d, k, -1, 0, 0, 0)));
				for (int m = 0; m < 3; m++) {
					all.put("no" + d + "_" + k + "_" + m, PaginaPrevenzione.treNo(new TreNo(d, k, m, 1, 0, 0)));
				}
			}
		}
		all.put("no_tutti", PaginaPrevenzione.treNo(new TreNo(1, 3, -1, 1, 1, 1)));
		all.put("no_fine", PaginaPrevenzione.treNo(new TreNo(1, 3, -1, 3, 0, 0)));
		for (long d = 0; d < 28; d++) {
			all.put("giro" + d, PaginaPrevenzione.inGiro(d, d % 2 == 0));
		}
		for (int who = 0; who < Uscita.INCONTRI; who++) {
			all.put("passo" + who, PaginaStrada.incontro(who, who % 4, null, false));
			all.put("passo" + who + "_ok", PaginaStrada.incontro(who, who % 4, null, true));
		}
		for (Bisogno b : Bisogno.values()) {
			all.put("passo_no_" + b.id(), PaginaStrada.incontro(2, 1, b, false));
		}
		for (int n = 0; n <= Corso.COSE; n++) {
			for (int a = -1; a < 3; a++) {
				all.put("corso_prima" + n + "_" + a, PaginaStrada.corso(new Lezione(1, 0, n, a), Corso.sparsi(4)));
			}
		}
		for (int n = 0; n <= Corso.PASSI; n++) {
			for (int a = -1; a < 4; a++) {
				all.put("corso_seconda" + n + "_" + a, PaginaStrada.corso(new Lezione(1, 1, n, a), Corso.sparsi(5)));
			}
		}
		for (int one = 0; one < Colloqui.CASI; one++) {
			Colloqui c = new Colloqui(List.of(one, (one + 1) % Colloqui.CASI), 0, 240, 0, -1, 0);
			all.put("turno" + one, PaginaStrada.turno(c));
			all.put("turno" + one + "_dopo", PaginaStrada.turno(c.da(60)));
			for (int d = 0; d < Colloqui.DOPO; d++) {
				for (int m : TEMPI) {
					all.put("turno" + one + "_" + d + "_" + m, PaginaStrada.turno(c.da(m).dopo(d)));
				}
			}
			all.put("turno" + one + "_tardi", PaginaStrada.turno(new Colloqui(List.of(one), 0, 10, 0, -1, 0)));
		}
		all.put("aiuto", PaginaAiuto.indice(false, false));
		all.put("amico", PaginaMalore.amico(Corso.MAI));
		all.put("amico_meta", PaginaMalore.amico(Corso.MAI.sera(1)));
		all.put("amico_fatto", PaginaMalore.amico(Corso.MAI.sera(1).sera(8)));
		PagineScritte.scrive("ombre_prevenzione", all);
		for (Livello l : Livello.values()) {
			assertTrue(Regole.permesso(l, Regole.Cosa.PREVENZIONE), "at every level");
		}
		assertNull(Prevenzione.scuola(day));
		assertNotNull(Prevenzione.camper(day));
	}
}
