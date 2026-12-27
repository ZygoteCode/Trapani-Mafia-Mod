package it.trapanimafia.ombre;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import it.trapanimafia.arredi.GameBlocks;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.justice.CrimeKind;
import it.trapanimafia.ombre.Casse.Dentro;
import it.trapanimafia.ombre.Fiuto.Dove;
import it.trapanimafia.ombre.Fiuto.Turno;
import it.trapanimafia.ombre.Procedimento.Fase;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.realestate.compra.PagineScritte;
import it.trapanimafia.vehicles.PostoDiBlocco;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import net.minecraft.core.BlockPos;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The dog, the Prefecture, the quay, the case (phase 30 [DD-14, DD-15, DD-17, DD-39, DD-40]). */
class ControlliTest {
	@BeforeAll
	static void blocks() throws Exception {
		GameBlocks.containers();
	}

	// ------------------------------------------------------------------ the dog

	@Test
	void howOftenSheIsRight() {
		Map<Dove, Integer> risk = Map.of(Dove.PORTO, 40, Dove.AUTOSTAZIONE, 40, Dove.BLOCCO, 15, Dove.STRADA, 3, Dove.BANCHINA, 40);
		for (Dove d : Dove.values()) {
			assertEquals(risk.get(d), d.rischio, d.name());
			int n = 0, all = 40_000;
			for (int k = 0; k < all; k++) {
				long who = k * 0x9E3779B97F4A7C15L, day = k % 211;
				boolean yes = Fiuto.sente(who, day, d);
				assertEquals(yes, Fiuto.sente(who, day, d), "the same day and the same place: she does not change her mind");
				n += yes ? 1 : 0;
			}
			assertEquals(d.rischio, 100.0 * n / all, 0.8, d.name());
		}
	}

	@Test
	void whenSheWorks() {
		Map<Dove, Set<Integer>> days = new EnumMap<>(Dove.class);
		Map<Dove, Double> hours = new EnumMap<>(Dove.class);
		int weeks = 0;
		for (long day = 0; day < 28 * 8; day++) {
			weeks += CityCalendar.weekday(day) == 0 ? 1 : 0;
			boolean feast = CityCalendar.solemn(day) || CityCalendar.quiet(day) || CityCalendar.holiday(day);
			double worked = 0;
			for (double h = 0; h < 24; h += 0.25) {
				Turno t = Fiuto.turno(day, h);
				if (t == null) {
					continue;
				}
				assertFalse(feast, "on a feast she sleeps: " + day);
				assertTrue(h >= t.da() && h < t.a());
				days.computeIfAbsent(t.dove(), k -> new HashSet<>()).add(CityCalendar.weekday(day));
				hours.merge(t.dove(), 0.25, Double::sum);
				worked += 0.25;
				if (t.dove() == Dove.BLOCCO) {
					assertTrue(PostoDiBlocco.on(day, h), "where there is a road block, and only then: " + day + " " + h);
				}
			}
			assertTrue(worked <= 7, "she is a dog: " + worked);
		}
		assertEquals(Set.of(0, 4, 5), days.get(Dove.PORTO));
		assertEquals(Set.of(2, 6), days.get(Dove.AUTOSTAZIONE));
		assertEquals(Set.of(1, 3), days.get(Dove.BANCHINA));
		assertEquals(Set.of(1, 5), days.get(Dove.BLOCCO));
		assertEquals(Set.of(3), days.get(Dove.STRADA));
		assertTrue(hours.get(Dove.STRADA) / weeks <= 2);
	}

	// ------------------------------------------------------------------ the letter

	/** The day after which nothing is open any more, with whatever one does. */
	private static Procedimento avanti(Procedimento q, long from, long to) {
		for (long d = from; d <= to; d++) {
			q = q.passa(d);
		}
		return q;
	}

	@Test
	void theFirstTimeItIsAWord() {
		for (long seed = 0; seed < 200; seed++) {
			long day = 100 + seed % 28;
			Procedimento q = Procedimento.NESSUNO.apre(day, seed, true);
			assertTrue(q.fase() == Fase.SPEDITA && q.giorno() >= day + 3 && q.giorno() <= day + 7, q + "");
			assertFalse(q.senzaPatente(day), "nothing is taken away before anybody has listened");
			q = avanti(q, day + 1, q.giorno());
			assertEquals(Fase.CONVOCATO, q.fase());
			for (long d : new long[] {q.giorno(), q.scade()}) {
				assertTrue(CityCalendar.weekday(d) < 5 && !CityCalendar.solemn(d) && !CityCalendar.holiday(d) && !CityCalendar.quiet(d) && Prefettura.aperta(d, 9.5), "an office is open on that day: " + d);
			}
			assertTrue(q.giorno() - day <= 7 + Procedimento.PREAVVISO + 6 && q.atteso(q.giorno()) && !q.atteso(q.giorno() - 1));
			// straight at once, and once more: it is over; round about: two ways
			assertEquals(Fase.NIENTE, q.risponde(1, q.giorno()).risponde(0, q.giorno()).risponde(2, q.giorno()).fase());
			assertEquals(Fase.SCELTA, q.risponde(1, q.giorno()).risponde(1, q.giorno()).risponde(2, q.giorno()).fase());
			Procedimento denied = Procedimento.NESSUNO.apre(day, seed, false);
			denied = avanti(denied, day + 1, denied.giorno());
			assertEquals(Fase.SCELTA, denied.risponde(0, denied.giorno()).risponde(1, denied.giorno()).risponde(1, denied.giorno()).fase());
			assertEquals(Fase.NIENTE, denied.risponde(0, denied.giorno()).risponde(0, denied.giorno()).risponde(1, denied.giorno()).fase());
		}
	}

	private static Procedimento scelta(int times, long day) {
		Procedimento q = Procedimento.NESSUNO;
		for (int k = 0; k < times; k++) {
			q = q.apre(day, 1, true);
		}
		q = avanti(q, day + 1, q.giorno());
		return q.risponde(0, q.giorno()).risponde(0, q.giorno()).risponde(0, q.giorno());
	}

	@Test
	void theSecondTimeThereAreTwoWays() {
		Procedimento q = scelta(2, 200);
		assertTrue(q.fase() == Fase.SCELTA && q.volte() == 2, q + "");
		long d = q.giorno();
		// one leaves the licence
		Procedimento left = q.sceglie(false, d);
		assertTrue(left.senzaPatente(d) && left.senzaPatente(d + Procedimento.SOSPENSIONE) && !left.senzaPatente(d + Procedimento.SOSPENSIONE + 1));
		assertEquals(Fase.NIENTE, avanti(left, d + 1, d + Procedimento.SOSPENSIONE + 1).fase());
		// one goes, and gets it back
		Procedimento goes = q.sceglie(true, d);
		assertTrue(goes.senzaPatente(d + 1));
		for (int k = 1; k <= Procedimento.PRESENZE; k++) {
			assertEquals(Fase.PROGRAMMA, goes.fase());
			goes = goes.passa(d + 2 * k).presente(d + 2 * k);
			assertEquals(goes, goes.presente(d + 2 * k), "twice on one day is once");
		}
		assertTrue(goes.fase() == Fase.NIENTE && !goes.senzaPatente(d + 2 * Procedimento.PRESENZE), goes + "");
		// one goes once and then no more: the licence is away from then on, and it ends too
		Procedimento stops = q.sceglie(true, d).presente(d + 1);
		long at = d + 1;
		while (stops.fase() == Fase.PROGRAMMA) {
			stops = stops.passa(++at);
		}
		assertTrue(stops.fase() == Fase.SOSPESO && at == d + 1 + Procedimento.LONTANE + 1 && stops.senzaPatente(at + Procedimento.SOSPENSIONE), at - d + " " + stops);
		assertEquals(Fase.NIENTE, avanti(stops, at + 1, at + Procedimento.SOSPENSIONE + 1).fase());
		// nobody turns up
		Procedimento none = Procedimento.NESSUNO.apre(200, 1, true);
		none = avanti(none, 201, none.giorno());
		long last = none.scade();
		none = avanti(none, 201, last);
		assertEquals(Fase.CONVOCATO, none.fase());
		none = none.passa(last + 1);
		assertTrue(none.fase() == Fase.SOSPESO && none.sospesa() == last + 1 + Procedimento.ASSENTE);
	}

	/** Whatever one does, for two hundred days: it always ends, the licence always comes back, there is no judge and no cell in it. */
	@Test
	void itAlwaysEnds() {
		int[] seen = new int[Fase.values().length];
		for (int who = 0; who < 400; who++) {
			SplittableRandom r = new SplittableRandom(9_000 + who);
			Procedimento q = Procedimento.NESSUNO;
			int out = 0, longest = 0;
			for (long d = 50; d < 250; d++) {
				q = q.passa(d);
				seen[q.fase().ordinal()]++;
				if (r.nextInt(40) == 0) {
					q = q.apre(d, r.nextLong(), r.nextBoolean());
				}
				if (r.nextInt(90) == 0) {
					q = q.sospendi(d + Procedimento.SOSPENSIONE);
				}
				if (q.atteso(d) && r.nextInt(3) > 0) {
					while (q.fase() == Fase.CONVOCATO) {
						q = q.risponde(r.nextInt(3), d);
					}
					q = r.nextInt(3) > 0 ? q.sceglie(r.nextBoolean(), d) : q; // one may think it over for a night
				}
				if (q.fase() == Fase.PROGRAMMA && r.nextInt(2) == 0) {
					q = q.presente(d);
				}
				var json = Procedimento.CODEC.encodeStart(JsonOps.INSTANCE, q).getOrThrow();
				assertEquals(q, Procedimento.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow());
				out = q.senzaPatente(d) ? out + 1 : 0;
				longest = Math.max(longest, out);
			}
			q = avanti(q, 250, 330);
			assertTrue(!q.aperto() && !q.senzaPatente(330), who + ": " + q);
			assertTrue(longest < 90, who + ": " + longest);
		}
		for (Fase f : Fase.values()) {
			assertTrue(seen[f.ordinal()] > 50, f + " " + seen[f.ordinal()]);
		}
		assertEquals(Procedimento.NESSUNO, Procedimento.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString("{}")).getOrThrow());
	}

	@Test
	void soManyIsACrime() {
		assertTrue(CrimeKind.DETENZIONE.severity() >= 3 && CrimeKind.GUIDA_ALTERATA.severity() == 2);
		Tasca t = Tasca.VUOTA;
		for (int k = 1; k <= 5; k++) {
			t = t.prende(10);
			assertEquals(k > Tasca.SOGLIA, t.troppi());
		}
	}

	// ------------------------------------------------------------------ the quay

	@Test
	void theCrates() {
		int found = 0, days = 2_000;
		int[] where = new int[Casse.QUANTE], cheese = new int[Casse.QUANTE], words = new int[3];
		for (long d = 0; d < days; d++) {
			int c = Casse.formaggio(d), t = Casse.trovata(d);
			assertTrue(c >= 0 && c < Casse.QUANTE && t < Casse.QUANTE && c != t, d + "");
			cheese[c]++;
			if (t >= 0) {
				found++;
				where[t]++;
			}
			int trovate = 0;
			for (int k = 0; k < Casse.QUANTE; k++) {
				Dentro in = Casse.dentro(d, k);
				trovate += in == Dentro.TROVATA ? 1 : 0;
				assertEquals(k == c, in == Dentro.FORMAGGIO);
				words[Casse.scritta(d, k)]++;
			}
			assertEquals(t >= 0 ? 1 : 0, trovate);
		}
		assertEquals(55, 100.0 * found / days, 4);
		for (int k = 0; k < Casse.QUANTE; k++) {
			assertTrue(where[k] > found / Casse.QUANTE / 2 && cheese[k] > days / Casse.QUANTE / 2, k + ": " + where[k] + " " + cheese[k]);
		}
		assertTrue(words[0] > 0 && words[1] > 0 && words[2] > 0);
	}

	/** What is put up on the quay stands on the quay: on land, out of the buildings, all level, one thing never in another. */
	@Test
	void theQuayHasRoom() {
		CityRepository.Loaded l = CityRepository.get();
		assertNotNull(l);
		List<int[]> round = Banchina.giro();
		assertEquals(1 + Casse.QUANTE, round.size());
		for (int[] at : round) {
			assertTrue(l.data().landMask().isLand(at[0], at[2]) && !CityTerrain.built(l.data(), l.index(), at[0], at[2]), at[0] + " " + at[2]);
			assertEquals(round.getFirst()[1], at[1], "all of it is level");
		}
		int mornings = 0;
		for (long day = 0; day < 28; day++) {
			var up = Banchina.roba(day);
			if (up.isEmpty()) {
				continue;
			}
			mornings++;
			Set<BlockPos> taken = new HashSet<>();
			for (var s : up) {
				assertEquals(round.getFirst()[1], s.blocks().get().keySet().stream().mapToInt(BlockPos::getY).min().orElse(0), s.id() + " is on the same ground");
				for (BlockPos b : s.blocks().get().keySet()) {
					assertTrue(taken.add(b), day + " " + s.id() + ": two things in one place, " + b);
					assertTrue(l.data().landMask().isLand(b.getX(), b.getZ()) && !CityTerrain.built(l.data(), l.index(), b.getX(), b.getZ()), s.id() + " " + b);
				}
			}
			for (int[] at : round) {
				assertTrue(taken.stream().noneMatch(p -> p.getX() == at[0] && p.getZ() == at[2]), "she has room before each of them");
			}
		}
		assertTrue(mornings >= 6 && mornings <= 8, mornings + " in a year of the town");
	}

	// ------------------------------------------------------------------ what one reads

	@Test
	void theCaseHasItsWords() throws Exception {
		for (String lang : List.of("it_it", "en_us", "scn_it")) {
			var o = JsonParser.parseString(Files.readString(Path.of("src/features/investigation/main/lang/" + lang + ".json"))).getAsJsonObject();
			assertTrue(o.has("trapani_mafia.case.traffico"), lang);
			for (String lead : List.of("sesso_eta", "mestiere", "via_casa", "iniziali", "bar")) {
				assertTrue(o.has("trapani_mafia.case.lead." + lead + ".traffico"), lang + " " + lead);
			}
		}
	}

	@Test
	void thePages() throws Exception {
		Map<String, Pagina> all = new LinkedHashMap<>();
		for (Dove d : Dove.values()) {
			all.put("seduta_" + d.id(), PaginaControlli.seduta(d, -1, d == Dove.BANCHINA));
		}
		for (int k = 0; k < 3; k++) {
			all.put("dopo_" + k, PaginaControlli.seduta(Dove.PORTO, k, false));
		}
		all.put("volante", PaginaControlli.alVolante(-1));
		all.put("volante_si", PaginaControlli.alVolante(0));
		all.put("volante_no", PaginaControlli.alVolante(1));
		all.put("cassa", PaginaControlli.cassa(2, 0, null, false));
		all.put("cassa_niente", PaginaControlli.cassa(0, 1, Dentro.NIENTE, false));
		all.put("cassa_formaggio", PaginaControlli.cassa(3, 2, Dentro.FORMAGGIO, false));
		all.put("cassa_trovata", PaginaControlli.cassa(4, 0, Dentro.TROVATA, true));
		for (Dentro in : Dentro.values()) {
			all.put("aperta_" + in.id(), PaginaControlli.aperta(1, in, in == Dentro.NIENTE));
		}
		Procedimento q = Procedimento.NESSUNO.apre(200, 1, true);
		q = avanti(q, 201, q.giorno());
		all.put("lettera", Prefettura.lettera(q));
		Procedimento asked = q;
		for (int k = 0; k < Procedimento.DOMANDE; k++) {
			all.put("colloquio_" + k, Prefettura.domanda(asked));
			asked = asked.risponde(0, asked.giorno());
		}
		all.put("fine_invito", Prefettura.fine(asked));
		all.put("scelta", Prefettura.scelta());
		Procedimento two = scelta(2, 200);
		all.put("fine_programma", Prefettura.fine(two.sceglie(true, two.giorno())));
		all.put("fine_sospeso", Prefettura.fine(two.sceglie(false, two.giorno())));
		all.put("aiuto_lettera", PaginaAiuto.indice(false, false, q));
		all.put("aiuto_patente", PaginaAiuto.comeStai(Stato.MAI, Serata.Offerte.NESSUNA, Conti.NIENTE, Tasca.VUOTA, "", two.sceglie(true, two.giorno()).presente(two.giorno() + 1), 0, two.giorno() + 1));
		assertTrue(PaginaAiuto.indice(true, false, q).voci().stream().noneMatch(v -> v.azione().equals("aiuto:lettera")), "at school there is nothing about oneself");
		assertNull(Fiuto.turno(0, 3));
		all.forEach((name, p) -> assertTrue(p.id().length() <= 32 && p.voci().size() < Pagina.MASSIMO && p.voci().stream().allMatch(v -> v.azione().length() <= 64), name));
		PagineScritte.scrive("ombre_controlli", all);
	}
}
