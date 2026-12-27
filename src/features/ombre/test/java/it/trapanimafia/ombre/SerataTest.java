package it.trapanimafia.ombre;

import com.mojang.serialization.JsonOps;
import it.trapanimafia.arredi.GameBlocks;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.Lucidita.Esito;
import it.trapanimafia.ombre.Catalogo.Involucro;
import it.trapanimafia.ombre.Serata.No;
import it.trapanimafia.ombre.Serata.Offerte;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.realestate.compra.PagineScritte;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.city.CityEnums.AreaKind;
import it.trapanimafia.world.city.CityEnums.BuildingKind;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The evenings and the noes, the money that is missing, the master, those at home, what is found by a bench (phase 30 [DD-5, DD-7, DD-8, DD-9, DD-10]). */
class SerataTest {
	private static final long GIORNO = 24_000, ORA = 1_000;

	@BeforeAll
	static void blocks() throws Exception {
		GameBlocks.containers();
	}

	/** A thousand evenings of a thousand people: hardly ever, never on a day that is of something else, never before ten, never on a Tuesday. */
	@Test
	void hardlyEver() {
		int evenings = 0, offers = 0;
		for (int who = 0; who < 40; who++) {
			UUID id = new UUID(who * 0x9E3779B97F4A7C15L, who * 31L + 7);
			for (long day = 7; day < 7 + 28 * 13; day++) {
				boolean evening = Serata.ora(day, 23, false);
				int week = CityCalendar.weekday(day);
				if (evening) {
					evenings++;
					offers += Serata.tocca(id, day, Serata.quanto(Offerte.NESSUNA, Stato.MAI, day)) ? 1 : 0;
					assertTrue(week == 4 || week == 5);
					assertFalse(CityCalendar.solemn(day) || CityCalendar.quiet(day) || CityCalendar.cycleDay(day) == CityCalendar.MORTI_DAY);
					double when = Serata.quando(id, day, false);
					assertTrue(when >= 22 && when < 23.5, when + "");
				}
				assertFalse(Serata.ora(day, 21.9, false) || Serata.ora(day, 3, false) || Serata.ora(day, 17, true));
			}
		}
		assertTrue(evenings > 1_000, evenings + "");
		double share = 100.0 * offers / evenings;
		assertTrue(share > 6 && share < 10, "out of a hundred evenings: " + share);
	}

	/** Whoever says yes is looked for, more and more; every no halves it, and after three nobody comes. */
	@Test
	void whoSaysYesIsLookedFor() {
		Stato s = Stato.MAI;
		int before = Serata.OTTO;
		for (int n = 1; n <= 6; n++) {
			s = s.passa((20 + n) * GIORNO, 20 + n, false).usa(Catalogo.di("luna_storta"), (20 + n) * GIORNO, 20 + n);
			int now = Serata.quanto(Offerte.NESSUNA, s, 20 + n);
			assertTrue(now > before || now == Serata.MASSIMO, n + ": " + now);
			before = now;
		}
		assertTrue(Serata.cercato(Offerte.NESSUNA, s, 26) && Serata.ora(22, 21.5, true) && !Serata.ora(22, 21.5, false), "on any evening");
		Offerte o = new Offerte("x", 26, 0, 0, "");
		int last = before;
		for (int n = 0; n < Serata.BASTA; n++) {
			o = o.dettoNo(No.values()[n]);
			int now = Serata.quanto(o, s, 26);
			assertTrue(now <= last / 2 + 1, now + " " + last);
			last = now;
		}
		assertFalse(Serata.cercato(o, s, 26));
		assertEquals(Serata.OTTO, Serata.quanto(o, s, 26), "as anybody else");
		assertFalse(Serata.cercato(Offerte.NESSUNA, s, 60), "after some time nobody remembers");
		assertEquals(3, o.detti());
		assertEquals(o, Offerte.CODEC.parse(JsonOps.INSTANCE, Offerte.CODEC.encodeStart(JsonOps.INSTANCE, o).getOrThrow()).getOrThrow());
		// only after somebody has said that they are afraid does the other think it over, and not every time
		int thought = 0;
		for (int k = 0; k < 300; k++) {
			Offerte one = Offerte.NESSUNA.offre("r" + k, 30);
			assertFalse(one.dettoNo(No.SECCO).ciHaPensato(31) || one.dettoNo(No.IRONICO).ciHaPensato(31) || one.dettoSi().ciHaPensato(31) || one.dettoNo(No.SINCERO).ciHaPensato(30));
			thought += one.dettoNo(No.SINCERO).ciHaPensato(31) ? 1 : 0;
		}
		assertTrue(thought > 70 && thought < 130, thought + "");
	}

	/** From tenths of a metre to blocks. */
	private static double[] centro(double[] c) {
		return new double[] {c[0] / 10, c[1] / 10};
	}

	/** Never in a church nor before one, never by a school, where children play, where somebody is ill or at rest: looked at on the map of the town. */
	@Test
	void whereNever() {
		CityRepository.Loaded l = CityRepository.get();
		assertNotNull(l);
		int looked = 0;
		for (var b : l.data().buildings()) {
			if (b.kind() == BuildingKind.CHURCH || b.kind() == BuildingKind.SCHOOL || b.kind() == BuildingKind.HOSPITAL) {
				double[] c = centro(b.shape().centroid());
				if (b.shape().containsBlock((int) Math.floor(c[0]), (int) Math.floor(c[1])) && looked++ < 120) {
					assertTrue(Serata.vietato(l, c[0], c[1]), b.kind() + " " + c[0] + " " + c[1]);
				}
			}
		}
		int play = 0;
		for (var a : l.data().areas()) {
			if (a.kind() == AreaKind.PLAYGROUND || a.kind() == AreaKind.CEMETERY) {
				double[] c = centro(a.shape().centroid());
				if (a.shape().containsBlock((int) Math.floor(c[0]), (int) Math.floor(c[1]))) {
					play++;
					assertTrue(Serata.vietato(l, c[0], c[1]) && Serata.vietato(l, c[0] + 6, c[1]), a.kind() + "");
				}
			}
		}
		assertTrue(looked > 20 && play > 2, looked + " " + play);
		int[] sea = l.streetMidpoint("Lungomare Dante Alighieri");
		assertFalse(Serata.vietato(l, sea[0], sea[1]), "the sea front is for everybody");
	}

	/** On the ground, on the mornings after, one or two; never where children are, and not always in the same place. */
	@Test
	void whatIsForgotten() {
		CityRepository.Loaded l = CityRepository.get();
		int all = 0;
		java.util.Set<Involucro> in = new java.util.HashSet<>();
		java.util.Set<Integer> places = new java.util.HashSet<>();
		for (long day = 7; day < 7 + 28 * 3; day++) {
			List<Ritrovati.Trovato> some = Ritrovati.del(day, l);
			int week = CityCalendar.weekday(day);
			assertTrue(some.size() <= 2 && (some.isEmpty() || week == 5 || week == 6), day + ": " + some.size());
			assertEquals(some, Ritrovati.del(day, l), "the same every time");
			for (Ritrovati.Trovato t : some) {
				all++;
				in.add(t.in());
				places.add(t.x() / 8 * 10_000 + t.z() / 8);
				assertFalse(Serata.vietato(l, t.x() + 0.5, t.z() + 0.5), t + "");
				if (all <= 6) {
					System.out.println(day + " " + t);
				}
			}
		}
		assertTrue(all >= 8 && in.size() == 3 && places.size() >= all * 2 / 3, all + " " + in + " " + places.size());
		Tasca t = Tasca.VUOTA.prende(40);
		assertEquals(40, t.prende(43).da(), "since the first of them");
		assertFalse(t.prende(41).prende(41).troppi());
		assertTrue(t.prende(41).prende(41).prende(41).troppi());
	}

	@Test
	void theMoney() {
		long sum = 0;
		for (int n = 1; n <= 40; n++) {
			long least = Long.MAX_VALUE, most = 0;
			for (int seed = 0; seed < 200; seed++) {
				long c = Conti.manca(n, seed * 977L);
				least = Math.min(least, c);
				most = Math.max(most, c);
			}
			if (n == 1) {
				assertEquals(0, most, "the first time nobody asks for anything: that is how it begins");
				continue;
			}
			assertTrue(least >= 2_000 && most <= 9_000, n + ": " + least + " " + most);
			sum += n <= 31 ? (least + most) / 2 : 0;
		}
		assertTrue(sum > 30 * 1_700 * 2, "in thirty days more than twice what the best paid of the trades gives: " + sum);
		Conti c = Conti.NIENTE.domani(31, 4_000);
		assertTrue(!c.mattina(30) && c.mattina(31));
		Conti paid = c.trovato(4_000, "a", 31);
		assertTrue(paid.debito() == 0 && paid.chi().isEmpty() && paid.scrive(90) == 0);
		Conti owes = c.trovato(1_500, "a", 31);
		assertTrue(owes.debito() == 2_500 && owes.chi().equals("a") && owes.entro() == 34);
		assertEquals(0, owes.scrive(33));
		assertEquals(1, owes.scrive(34));
		owes = owes.chiesto();
		assertEquals(0, owes.scrive(36));
		assertEquals(2, owes.scrive(37));
		owes = owes.chiesto();
		assertEquals(0, owes.scrive(200), "then nobody asks any more: they would rather lose the money");
		assertEquals(Conti.NIENTE.debito(), owes.restituito().debito());
		assertTrue(owes.restituito().scrive(300) == 0);
	}

	@Test
	void theMaster() {
		Richiami r = Richiami.NESSUNO;
		assertEquals(Esito.BENE, r.esito(40));
		r = r.sbaglia(40).sbaglia(40);
		assertEquals(1, r.recenti(40), "once a day");
		assertEquals(Esito.RICHIAMO, r.esito(40));
		assertFalse(r.aCasa(41));
		r = r.sbaglia(43);
		assertEquals(Esito.SOSPESO, r.esito(43));
		assertTrue(r.aCasa(44) && !r.aCasa(45), "today and tomorrow");
		assertEquals(Esito.VIA, r.sbaglia(48).esito(48));
		// far enough from each other they are never three
		Richiami slow = Richiami.NESSUNO;
		for (int d = 40; d < 200; d += 6) {
			slow = slow.sbaglia(d);
			assertTrue(slow.esito(d) != Esito.VIA, d + "");
		}
		Richiami out = r.perde("mestiere:barista:7", 48);
		assertTrue(out.fuori() && out.mancano(0) == 14 && out.mancano(13) == 1 && out.mancano(14) == 0 && out.mancano(60) == 0);
		assertFalse(out.torna().fuori());
		assertEquals(out, Richiami.CODEC.parse(JsonOps.INSTANCE, Richiami.CODEC.encodeStart(JsonOps.INSTANCE, out).getOrThrow()).getOrThrow());
	}

	@Test
	void thoseAtHome() {
		assertEquals(0, Pensieri.daQuanto(List.of(), 40));
		assertEquals(0, Pensieri.daQuanto(List.of(30L), 40), "it is over");
		assertEquals(1, Pensieri.daQuanto(List.of(40L), 40));
		assertEquals(12, Pensieri.daQuanto(List.of(10L, 29L, 33L, 38L), 40));
		int[] first = new int[5];
		Pensieri t = Pensieri.NESSUNO;
		java.util.ArrayList<Long> when = new java.util.ArrayList<>();
		for (long d = 50; d < 90; d++) {
			if (d % 3 == 2) {
				when.add(d);
			}
			int days = Pensieri.daQuanto(when, d);
			if (t.tocca(days, d)) {
				t = t.avanti(d);
				first[t.passo()] = days;
				assertFalse(t.tocca(days, d), "one thing a day");
			}
		}
		assertEquals(3, first[1]);
		assertEquals(7, first[2]);
		assertEquals(14, first[3]);
		assertEquals(21, first[4]);
		assertEquals(t.giorno() + 1, t.sera());
		assertEquals(0, t.respira().passo());
		// none of them leaves one without a hand
		for (int said = 0; said < 2; said++) {
			for (Pagina p : List.of(PaginaCasa.chiede(said), PaginaCasa.porta(said), PaginaCasa.tavola(3, said, "", true))) {
				assertTrue(p.voci().getLast().testo().getContents().toString().contains("casa.aiuto"), p.id());
			}
		}
	}

	/** Nothing can be earned by it, anywhere: the module never gives money, and what is found is no thing one could sell. */
	@Test
	void nobodyEarns() throws Exception {
		try (var own = Files.walk(Path.of("src", "features", "ombre", "main", "java"))) {
			for (Path p : (Iterable<Path>) own.filter(f -> f.toString().endsWith(".java"))::iterator) {
				String text = Files.readString(p);
				assertFalse(text.contains("EconomyService.earn") || text.contains("TrapaniItems.register(\"involucro"), p.getFileName() + "");
			}
		}
		try (var all = Files.walk(Path.of("src", "features"))) {
			for (Path p : (Iterable<Path>) all.filter(f -> f.toString().endsWith(".json") && f.toString().replace('\\', '/').contains("/data/trapani_mafia/") && (f.toString().contains("mission") || f.toString().contains("negozi") || f.toString().contains("shop")
					|| f.toString().contains("prezz") || f.toString().contains("listin")))::iterator) {
				assertFalse(Files.readString(p).contains("involucro"), p + "");
			}
		}
	}

	@Test
	void thePages() throws Exception {
		Map<String, Pagina> all = new LinkedHashMap<>();
		all.put("offerta", PaginaSerata.offerta("Vito", 0, false, null));
		all.put("offerta_film", PaginaSerata.offerta("Vito", 2, false, "Velo di tufo"));
		all.put("ancora", PaginaSerata.offerta("Vito", 1, true, "Velo di tufo"));
		for (No n : No.values()) {
			all.put("dopo_" + n.id(), PaginaSerata.dopo("Vito", n, 1 + n.ordinal()));
		}
		for (int k = 1; k <= 3; k++) {
			all.put("richiamo_" + k, Mastro.lettera(k, "barista"));
		}
		all.put("mamma", PaginaCasa.chiede(-1));
		all.put("mamma_vero", PaginaCasa.chiede(0));
		all.put("porta", PaginaCasa.porta(-1));
		all.put("porta_sale", PaginaCasa.porta(0));
		for (int k = 0; k < 4; k++) {
			all.put("tavola_" + k, PaginaCasa.tavola(k, -1, k == 3 ? "Rosalia" : "", k != 1));
		}
		all.put("tavola_resto", PaginaCasa.tavola(3, 0, "", true));
		all.put("tavola_via", PaginaCasa.tavola(3, 1, "", true));
		for (Involucro in : Involucro.values()) {
			all.put("ritrovato_" + in.id(), Ritrovati.foglio(in, in == Involucro.LATTA));
		}
		Stato s = Stato.MAI;
		for (int d = 60; d < 66; d++) {
			s = s.passa(d * GIORNO, d, false).usa(Catalogo.di("zagara_nera"), d * GIORNO, d);
		}
		Conti owed = Conti.NIENTE.domani(66, 5_200).trovato(1_100, "a", 66);
		all.put("come_mai", PaginaAiuto.comeStai(Stato.MAI, Offerte.NESSUNA.dettoNo(No.SECCO).dettoNo(No.IRONICO), Conti.NIENTE, Tasca.VUOTA, "", 0, 60));
		all.put("come_effetto", PaginaAiuto.comeStai(s, Offerte.NESSUNA, owed, Tasca.VUOTA.prende(65), "Vito", 65 * GIORNO + 900, 65));
		Stato later = s.passa(66 * GIORNO + 6 * ORA, 66, false);
		all.put("come_manca", PaginaAiuto.comeStai(later, Offerte.NESSUNA, Conti.NIENTE, new Tasca(4, 60), "", 66 * GIORNO + 6 * ORA, 66));
		Stato well = later.passa(86 * GIORNO, 86, true).aiuta(20, 14);
		all.put("come_bene", PaginaAiuto.comeStai(well, Offerte.NESSUNA.dettoNo(No.SINCERO), Conti.NIENTE, Tasca.VUOTA, "", 86 * GIORNO, 86));
		all.forEach((name, p) -> assertTrue(p.id().length() <= 32 && p.voci().size() < Pagina.MASSIMO && p.voci().stream().allMatch(v -> v.azione().length() <= 64), name));
		PagineScritte.scrive("ombre", all);
	}
}
