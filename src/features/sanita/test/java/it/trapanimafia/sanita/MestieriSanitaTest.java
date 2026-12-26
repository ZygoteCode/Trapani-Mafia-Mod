package it.trapanimafia.sanita;

import it.trapanimafia.core.ModLang;
import it.trapanimafia.sanita.Pilotaggio.Comandi;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The trades of the health service (phase 27 [OS-39…OS-42]): how one gets there, the examination, the steady hand, the helicopter that holds itself in the air. */
class MestieriSanitaTest {
	@Test
	void oneGetsEverywhereInTheEnd() {
		Curriculum c = Curriculum.VUOTO;
		Set<String> done = new HashSet<>();
		int shifts = 0;
		for (int round = 0; round < 40 && done.size() < Mestiere.tutti().size(); round++) {
			for (Mestiere m : Mestiere.tutti()) {
				while (c.lezioni(m.id()) < m.lezioni() && !c.manca(m, true, true).contains("dopo")) {
					c = c.studia(m.id(), round);
				}
				if (c.manca(m, true, true).equals(List.of("esame"))) {
					c = c.iscrive(m.id());
					for (int k = 0; k < Mestiere.regola("domande"); k++) {
						assertEquals(m.id(), c.esame());
						c = c.risponde(k != 2, round);
					}
					assertTrue(c.idoneo().contains(m.id()));
				}
				if (c.manca(m, true, true).isEmpty()) {
					c = c.assunto(m.id()).smonta(m.id(), 80, round * 24);
					done.add(m.id());
					shifts++;
				}
			}
		}
		assertEquals(Mestiere.tutti().size(), done.size(), "" + done);
		System.out.println("mestieri: tutti dopo " + shifts + " turni");
		for (Mestiere m : Mestiere.tutti()) {
			m.dopo().keySet().forEach(from -> assertNotNull(Mestiere.di(from)));
			assertTrue(m.paga(100) > m.paga(0) && m.paga(0) > 0);
			assertTrue(Curriculum.VUOTO.manca(m, false, false).contains("certificato"));
		}
		assertTrue(c.riposa(0) || c.riposo() > 0);
		assertEquals(c, Curriculum.CODEC.parse(com.mojang.serialization.JsonOps.INSTANCE, Curriculum.CODEC.encodeStart(com.mojang.serialization.JsonOps.INSTANCE, c).getOrThrow()).getOrThrow());
		Curriculum failed = Curriculum.VUOTO.iscrive("infermiere");
		for (int k = 0; k < Mestiere.regola("domande"); k++) {
			failed = failed.risponde(k < 2, 5);
		}
		assertTrue(failed.idoneo().isEmpty() && failed.prossimo() == 7 && failed.esame().isEmpty());
	}

	@Test
	void theQuestionsAreOfTheProvince() {
		for (int seed = 0; seed < 50; seed++) {
			Set<Integer> asked = new HashSet<>();
			for (int n = 0; n < Mestiere.regola("domande"); n++) {
				assertTrue(asked.add(EsameSanita.domanda("x" + seed, seed, n)), "twice the same");
			}
		}
		for (int k = 0; k < EsameSanita.quante(); k++) {
			for (String language : new String[] {ModLang.ITALIAN, ModLang.ENGLISH, ModLang.SICILIAN}) {
				String key = "trapani_mafia.mestiere.esame." + k;
				assertFalse(ModLang.text(language, key).equals(key), key);
				Set<String> answers = new HashSet<>();
				for (int a = 0; a < EsameSanita.RISPOSTE; a++) {
					String one = key + "." + a;
					assertFalse(ModLang.text(language, one).equals(one), one);
					assertTrue(answers.add(ModLang.text(language, one)));
				}
			}
			int right = k;
			assertEquals(1, java.util.stream.IntStream.range(0, 3).filter(a -> EsameSanita.giusta(right, a)).count());
		}
	}

	@Test
	void theLineCanBeFollowed() {
		for (long seed = 0; seed < 300; seed++) {
			double before = Precisione.linea(seed, 0);
			assertEquals(0.5, before, 1e-9);
			for (int t = 1; t <= Precisione.DURA; t++) {
				double y = Precisione.linea(seed, t);
				assertTrue(y > 0.1 && y < 0.9, "out of the field");
				assertTrue(Math.abs(y - before) < 0.02, "too quick for a hand: " + Math.abs(y - before));
				before = y;
			}
			int[] rings = Precisione.anelli(seed);
			for (int k = 0; k < rings.length; k++) {
				assertTrue(rings[k] < Precisione.DURA - 10 && Precisione.anello(seed, rings[k] + 3) == k);
			}
		}
		assertEquals(100, Precisione.voto(Precisione.DURA, 8));
		assertTrue(Precisione.voto(Precisione.DURA / 2, 4) > 25 && Precisione.voto(0, 0) == 0);
	}

	@Test
	void thereIsWorkInEveryWard() throws Exception {
		it.trapanimafia.arredi.GameBlocks.containers();
		Set<TurnoCorsia.Tipo> seen = new HashSet<>();
		int hospitals = 0;
		for (Presidio p : Presidio.tutti()) {
			List<Reparti.Sala> rooms = Reparti.cerca(p);
			for (String trade : new String[] {Mestiere.OSS, Mestiere.INFERMIERE}) {
				Mestiere m = Mestiere.di(trade);
				for (long seed = 0; seed < 12; seed++) {
					List<TurnoCorsia.Compito> all = TurnoCorsia.compiti(rooms, m, seed, seed % 2 == 0 ? 12 : 16);
					if (all.isEmpty()) {
						continue;
					}
					hospitals++;
					assertEquals(m.quanti(), all.size(), p.id() + " " + trade);
					assertEquals(TurnoCorsia.Tipo.CONSEGNE, all.getFirst().tipo());
					for (TurnoCorsia.Compito c : all) {
						seen.add(c.tipo());
						assertEquals(c.punti().size(), c.stanze().size());
						int[] at = c.punti().getFirst();
						int ticks = c.attesi(p.ingresso()[0], at[1], p.ingresso()[1]);
						assertTrue(ticks > 200 && ticks < 14_000, p.id() + " " + c.tipo() + " " + ticks);
						for (int[] point : c.punti()) { // inside, where one stands
							assertTrue(Math.hypot(point[0] - p.x(), point[2] - p.z()) < 150, p.id() + " " + c.tipo());
						}
					}
				}
			}
		}
		System.out.println("corsia: " + hospitals + " turni, " + seen);
		assertTrue(hospitals >= 12 * 6, "at least the three greatest: " + hospitals);
		assertEquals(TurnoCorsia.Tipo.values().length, seen.size(), "" + seen);
		assertEquals(100, TurnoCorsia.voto(500, 500, 0, 0));
		assertTrue(TurnoCorsia.voto(1_000, 500, 0, 0) < 60 && TurnoCorsia.voto(500, 500, 3, 1) < 70 && TurnoCorsia.voto(90_000, 500, 9, 9) == 20);
	}

	@Test
	void theDoctorIsJudgedByWhatWasThere() {
		for (int level = 1; level <= 5; level++) {
			int best = -1, right = 0;
			for (int choice = 0; choice < 3; choice++) {
				int worth = TurnoMezzo.giudizio(level, choice);
				if (worth > best) {
					best = worth;
					right = choice;
				}
			}
			assertEquals(100, best);
			assertEquals(level <= 2 ? 2 : level == 3 ? 0 : 1, right);
			if (level <= 3) {
				assertTrue(TurnoMezzo.giudizio(level, 1) < 20, "to send home who is ill");
			}
		}
		int grave = 0, graveDoctor = 0;
		for (long seed = 0; seed < 4_000; seed++) {
			Condizione driver = Condizione.di(TurnoMezzo.cosa(false, seed, seed % 28)), doctor = Condizione.di(TurnoMezzo.cosa(true, seed, seed % 28));
			assertNotNull(driver);
			assertNotNull(doctor);
			grave += driver.livello() <= 3 ? 1 : 0;
			graveDoctor += doctor.livello() <= 3 ? 1 : 0;
		}
		System.out.println("chiamate serie: ambulanza " + grave / 40 + "%, medico " + graveDoctor / 40 + "%");
		assertTrue(grave > graveDoctor + 400 && graveDoctor > 1_200);
		assertEquals(100, TurnoMezzo.voto(400, 500, 0));
		assertTrue(TurnoMezzo.voto(1_000, 500, 0) < 40 && TurnoMezzo.voto(400, 500, 5) == 75);
		assertTrue(TurnoMezzo.tempo(0, 0, 600, 300) > 60 * 20 && TurnoMezzo.tempo(0, 0, 600, 300) < 240 * 20);
	}

	@Test
	void everythingHasItsWords() {
		String k = "trapani_mafia.mestiere.";
		Set<String> keys = new HashSet<>();
		for (Mestiere m : Mestiere.tutti()) {
			keys.addAll(List.of(m.key(), m.key() + ".che", k + "assunto.messaggio." + m.id()));
		}
		for (TurnoCorsia.Tipo t : TurnoCorsia.Tipo.values()) {
			keys.add(k + "compito." + t.key());
			for (int n = 0; n < 3 && t != TurnoCorsia.Tipo.ACCOGLIENZA; n++) {
				keys.add(k + "dice." + t.key() + "." + n);
			}
		}
		for (int q = 0; q < TurnoCorsia.DOMANDE.length; q++) {
			keys.add(k + "accoglienza." + q);
			for (var s : TurnoCorsia.DOMANDE[q]) {
				keys.add("trapani_mafia.ospedale.luogo." + s.name().toLowerCase(java.util.Locale.ROOT));
			}
		}
		for (int n = 0; n < 3; n++) {
			for (String s : new String[] {"barella.urto.", "accoglienza.giusto.", "mezzo.piano.", "mezzo.collega.", "mezzo.consegnato.", "medico.scelta.", "medico.esito.giusto.", "sala.bene.", "volo.sceso.", "volo.malato."}) {
				keys.add(k + s + n);
			}
			for (String s : new String[] {"grave", "serio", "lieve"}) {
				keys.addAll(List.of(k + "medico.segno." + s + "." + n, k + "medico.dice." + s + "." + n));
			}
		}
		for (Condizione.Voce v : Condizione.Voce.values()) {
			keys.add(k + "voce." + v.name().toLowerCase(java.util.Locale.ROOT));
		}
		for (var w : it.trapanimafia.core.CityWeather.Wind.values()) {
			keys.addAll(List.of(k + "volo.vento." + w.name().toLowerCase(java.util.Locale.ROOT), k + "volo.manica." + w.name().toLowerCase(java.util.Locale.ROOT)));
		}
		for (int n = 0; n < 4; n++) {
			keys.add(k + "volo.forza." + n);
		}
		for (String s : new String[] {"nessuno", "in_corso", "riposo", "malato", "ora", "luogo.corsia", "luogo.strada", "luogo.volo", "luogo.sala", "mezzo"}) {
			keys.add(k + "no." + s);
		}
		for (String s : new String[] {"dopo", "certificato", "patente", "lezioni", "esame"}) {
			keys.add(k + "manca." + s);
		}
		for (String s : new String[] {"fine.bene", "fine.giusto", "fine.male", "medico.esito.prudente", "medico.esito.leggero", "corsia.sali", "corsia.scendi", "volo.giu", "volo.guida", "volo.giro", "volo.tratta", "volo.scuola.bene", "volo.scuola.male", "volo.scuola.vento", "studio.bene", "studio.male", "esame.giusta", "esame.sbagliata", "compito.bene", "compito.fatto"}) {
			keys.add(k + s);
		}
		for (String key : keys) {
			for (String language : new String[] {ModLang.ITALIAN, ModLang.ENGLISH, ModLang.SICILIAN}) {
				assertFalse(ModLang.text(language, key).equals(key), key + " in " + language);
			}
		}
	}

	@Test
	void thePages() throws Exception {
		java.util.Map<String, it.trapanimafia.realestate.compra.Pagina> all = new java.util.LinkedHashMap<>();
		Curriculum none = Curriculum.VUOTO, some = none.assunto("soccorritore").smonta("soccorritore", 90, 10).smonta("soccorritore", 80, 30).smonta("soccorritore", 95, 60).smonta("oss", 70, 90);
		all.put("nuovo", PaginaCura.lavoro(none, Mestiere.tutti().stream().map(m -> none.manca(m, false, true)).toList(), "nessuno", false, 0));
		all.put("autista", PaginaCura.lavoro(some, Mestiere.tutti().stream().map(m -> some.manca(m, true, true)).toList(), null, false, 0));
		all.put("riposo", PaginaCura.lavoro(some, Mestiere.tutti().stream().map(m -> some.manca(m, true, true)).toList(), "riposo", false, 6));
		it.trapanimafia.realestate.compra.PagineScritte.scrive("mestieri", all);
	}

	/** Somebody who has never flown leans it towards the pad, lets go, and comes down: it must be enough. */
	@Test
	void anybodyCanLandIt() {
		for (int k = 0; k < 24; k++) {
			double a = Math.PI * 2 * k / 24, wx = 0.3 * Math.cos(k), wz = 0.3 * Math.sin(k * 2.0);
			Pilotaggio p = Pilotaggio.fermo(320 * Math.cos(a), 50, 320 * Math.sin(a), 30 * k);
			int ticks = 0;
			double hard = 0;
			for (; ticks < 4_000; ticks++) {
				double dx = -p.x(), dz = -p.z(), far = Math.hypot(dx, dz), want = Math.toDegrees(Math.atan2(-dx, dz)), off = ((want - p.yaw()) % 360 + 540) % 360 - 180;
				double ahead = far < 2 ? 0 : Math.abs(off) > 40 ? 0 : Math.clamp(far / 40, 0.25, 1), turn = far < 2 ? 0 : Math.clamp(off / 25, -1, 1), up = far > 60 ? p.y() > 24 ? -0.6 : 0 : far > 3 ? p.y() > 12 ? -1 : p.y() < 5 ? 0.5 : 0 : -0.8;
				double fell = -p.vy();
				p = p.passo(new Comandi(ahead, turn, up), 0, wx, wz);
				if (p.y() <= 0) {
					hard = fell;
					break;
				}
			}
			double far = Math.hypot(p.x(), p.z());
			assertTrue(p.y() <= 0 && far < Pilotaggio.SULLA_H, "from side " + k + " it ends " + far + " away at " + p.y());
			assertTrue(hard < Pilotaggio.DOLCE + 0.05, "it falls " + hard);
			assertTrue(ticks < 2_400, "it takes " + ticks);
			assertTrue(Pilotaggio.voto(far, hard, 0) > 35, "" + Pilotaggio.voto(far, hard, 0));
		}
		Pilotaggio up = Pilotaggio.fermo(0, 0, 0, 0);
		for (int t = 0; t < 2_000; t++) {
			up = up.passo(new Comandi(1, 0, 1), 0, 0, 0);
		}
		assertTrue(up.y() < Pilotaggio.TETTO + 1 && up.passo() <= Pilotaggio.AVANTI + 0.01);
		for (int t = 0; t < 200; t++) {
			up = up.passo(Comandi.NIENTE, 0, 0, 0);
		}
		assertTrue(up.passo() < 0.01 && Math.abs(up.vy()) < 0.01, "it stops by itself");
	}
}
