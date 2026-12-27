package it.trapanimafia.sanita;

import com.mojang.serialization.JsonOps;
import it.trapanimafia.core.ModLang;
import it.trapanimafia.sanita.CentraleOperativa.Assegnazione;
import it.trapanimafia.sanita.CentraleOperativa.Codice;
import it.trapanimafia.sanita.Condizione.Esito;
import it.trapanimafia.sanita.Condizione.Sintomo;
import it.trapanimafia.sanita.Condizione.Voce;
import it.trapanimafia.sanita.ModelloSalute.Causa;
import org.junit.jupiter.api.Test;

import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The rules of the health service, without the game (phase 27 [OS-1...OS-6, OS-28], [NC2-18, NC2-19]). */
class SanitaTest {
	@Test
	void theTableHoldsTogether() {
		Set<String> ids = new HashSet<>(), nets = new HashSet<>();
		Presidio.tutti().forEach(p -> nets.addAll(p.reti()));
		for (Condizione c : Condizione.tutte()) {
			assertTrue(ids.add(c.id()), c.id());
			assertTrue(c.livello() >= 1 && c.livello() <= 5, c.id());
			assertTrue(nets.contains(c.rete()), c.id() + ": some hospital looks after it");
			assertTrue(c.diventa().isEmpty() || Condizione.di(c.diventa()) != null && c.dopo() > 0, c.id());
			assertTrue(c.ore() > 0 || c.livello() < 5, c.id() + ": what can wait goes by itself");
			assertEquals(c.esito() == Esito.RICOVERO || c.esito() == Esito.OPERAZIONE || c.esito() == Esito.NASCITA, c.giorni() > 0, c.id());
			for (String code : List.of(ModLang.ITALIAN, ModLang.ENGLISH, ModLang.SICILIAN)) {
				for (String key : List.of(c.key(), c.referto())) {
					assertNotNull(ModLang.raw(code, key), key + " " + code);
				}
				if (c.tutti()) {
					assertNotNull(ModLang.raw(code, "trapani_mafia.sanita.senti." + c.id()), c.id());
				}
			}
		}
		assertTrue(Condizione.tutte().stream().map(Condizione::voce).distinct().count() == Voce.values().length, "every answer on the telephone is somebody's");
		assertFalse(Condizione.di("travaglio").tutti());
	}

	@Test
	void aBlowLeavesSomething() {
		assertNull(ModelloSalute.daColpo(Causa.CADUTA, 2, false, false));
		assertEquals("botta", ModelloSalute.daColpo(Causa.CADUTA, 4, false, false));
		assertEquals("frattura", ModelloSalute.daColpo(Causa.CADUTA, 9, false, false));
		assertEquals("botta", ModelloSalute.daColpo(Causa.URTO, 9, false, true), "the helmet counts");
		assertEquals("trauma", ModelloSalute.daColpo(Causa.URTO, 18, true, false));
		assertEquals("frattura", ModelloSalute.daColpo(Causa.URTO, 18, true, true));
		for (Causa c : Causa.values()) {
			assertNotNull(Condizione.di(ModelloSalute.daColpo(c, 20, true, false)), c + ": whoever faints has something");
		}
		assertEquals("trauma", ModelloSalute.peggiore("botta", "trauma"));
		assertEquals("botta", ModelloSalute.peggiore("botta", ""));
	}

	@Test
	void theHoursGoBy() {
		assertEquals("botta", ModelloSalute.aOra("botta", 10, 12, false));
		assertEquals("", ModelloSalute.aOra("botta", 10, 18, false));
		assertEquals("colpo_di_calore", ModelloSalute.aOra("colpo_di_calore", 10, 12.9, false));
		assertEquals("svenimento", ModelloSalute.aOra("colpo_di_calore", 10, 13, false));
		assertEquals("", ModelloSalute.aOra("colpo_di_calore", 10, 13.1, true), "looked after it goes, and gets no worse");
		assertEquals("frattura", ModelloSalute.aOra("frattura", 0, 1_000, false), "a bone does not mend by itself in the game");
		// nobody is ever left with something that has no way out: it passes, it is looked after, or one faints and somebody comes
		for (Condizione c : Condizione.tutte()) {
			assertEquals("", ModelloSalute.aOra(c.id(), 0, 200, true), c.id());
		}
		assertTrue(ModelloSalute.passo(Condizione.di("frattura"), false) < ModelloSalute.passo(Condizione.di("frattura"), true));
		for (Condizione c : Condizione.tutte()) {
			for (Sintomo s : Sintomo.values()) {
				float k = ModelloSalute.quanto(c, s, false);
				assertTrue(k >= 0 && k <= 1 && k > 0 == c.sintomi().contains(s));
			}
		}
	}

	@Test
	void whatIsKeptComesBack() {
		Salute s = Salute.SANA.ammala("botta", 5).ammala("frattura", 6);
		assertEquals("frattura", s.condizione());
		assertEquals("frattura", s.ammala("botta", 7).condizione(), "the graver one counts");
		s = s.vuota(3).vuota(3).prescritta("dolore", 3).sceglie(Tutela.SENZA_SIRENE, true);
		assertEquals(2, s.vuote(3));
		assertEquals(0, s.vuote(4));
		for (int k = 0; k < 60; k++) {
			s = s.ricorda(new Salute.Episodio(k, 10.5, Presidio.TRAPANI, "botta", 5, "dimissione", List.of("radiografia"), 2_500));
		}
		assertEquals(Salute.RICORDATI, s.episodi().size());
		assertEquals(59, s.episodi().getFirst().giorno());
		var json = Salute.CODEC.encodeStart(JsonOps.INSTANCE, s).getOrThrow();
		assertEquals(s, Salute.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow());
		assertEquals(Salute.SANA.condizione(), Salute.CODEC.parse(JsonOps.INSTANCE, new com.google.gson.JsonObject()).getOrThrow().condizione(), "a player of before");
	}

	@Test
	void theCentreSendsWhoIsNeeded() {
		Assegnazione red = CentraleOperativa.assegna(0, 200, 1, Set.of(), 12, 11), white = CentraleOperativa.assegna(0, 200, 5, Set.of(), 12, 11);
		assertEquals(Codice.ROSSO, red.codice());
		assertTrue(red.codice().sirena() && !white.codice().sirena());
		assertTrue(red.medico() || red.automedica(), "a red code in the city has a doctor, one way or the other");
		assertTrue(red.minuti() >= 3 && red.minuti() <= 14, "" + red);
		// one after the other they are all out, and then one waits
		Set<String> out = new HashSet<>();
		int n = 0;
		for (Assegnazione a; (a = CentraleOperativa.assegna(0, 200, 2, out, 12, 11)) != null; n++) {
			assertTrue(out.add(a.mezzo()));
			assertFalse(a.da().isola(), "nobody comes from an island");
		}
		assertEquals(Postazione.tutte().stream().filter(p -> !p.isola()).mapToInt(p -> p.sigle().size()).sum(), n);
		Assegnazione island = CentraleOperativa.assegna(-54_224, 129_805, 2, Set.of(), 12, 11);
		assertEquals("pantelleria", island.da().comune());
		assertEquals("pantelleria", CentraleOperativa.assegna(-54_456, 129_888, 1, Set.of(), 5, 11).da().comune(), "on the pier of an island one is still on the island");
		for (long day = 0; day < 120; day++) {
			for (GeneratoreCasi.Caso c : GeneratoreCasi.giorno(day)) {
				Assegnazione a = CentraleOperativa.assegna(c.x(), c.z(), c.cosa().livello(), Set.of(), day, c.ora());
				assertTrue(a.minuti() <= 40, "no ambulance crosses the sea: " + c + " " + a);
			}
		}
		// how often a doctor is missing: more in summer
		Map<Boolean, int[]> missing = new TreeMap<>();
		for (long day = 0; day < 28 * 40; day++) {
			int month = it.trapanimafia.core.provincia.Tempo.mese(day);
			for (Postazione p : Postazione.tutte()) {
				for (int k = 0; k < p.sigle().size(); k++) {
					if (p.medici().get(k)) {
						int[] c = missing.computeIfAbsent(month >= 6 && month <= 9, q -> new int[2]);
						c[0]++;
						c[1] += p.declassata(k, day, 12) ? 1 : 0;
					}
				}
			}
		}
		double winter = missing.get(false)[1] / (double) missing.get(false)[0], summer = missing.get(true)[1] / (double) missing.get(true)[0];
		System.out.printf("  senza medico: %.0f%% dei turni d'inverno, %.0f%% d'estate%n", winter * 100, summer * 100);
		assertTrue(winter > 0.1 && winter < 0.22 && summer > 0.27 && summer < 0.41);
		// what the operator says, all over the province
		int all = 0, sum = 0, most = 0;
		for (var c : it.trapanimafia.core.provincia.Comuni.all()) {
			int[] at = it.trapanimafia.provincia.Piazze.centro(c.id());
			Assegnazione a = CentraleOperativa.assegna(at[0], at[1], 2, Set.of(), 12, 11);
			assertNotNull(a, c.id());
			all++;
			sum += a.minuti();
			most = Math.max(most, a.minuti());
			assertTrue(a.secondi() >= 14 && a.secondi() <= 58);
		}
		System.out.println("  tempo dichiarato: medio " + sum / all + " minuti, il più lungo " + most + " (obiettivo 20)");
		assertTrue(sum / all <= 14 && most <= 25);
	}

	@Test
	void whereOneIsTaken() {
		int turned = 0, palermo = 0, all = 0;
		for (long day = 0; day < 200; day++) {
			for (var c : it.trapanimafia.core.provincia.Comuni.all()) {
				int[] at = it.trapanimafia.provincia.Piazze.centro(c.id());
				for (Condizione k : Condizione.tutte()) {
					Destinazione.Scelta s = Destinazione.scegli(k, at[0], at[1], day);
					assertTrue(s.verso().reti().contains(k.rete()), k.id() + " " + c.id());
					assertTrue(s.ripiego() == null || Destinazione.fermo(s.ripiego(), k.rete(), day) && s.ripiego() != s.verso());
					all++;
					turned += s.ripiego() != null ? 1 : 0;
					palermo += s.palermo() ? 1 : 0;
				}
			}
		}
		System.out.println("  destinazioni: " + all + ", altrove per lavori " + turned + ", poi a Palermo " + palermo);
		assertTrue(turned > all / 100 && turned < all / 5);
		assertEquals("bernardo_nagar", Destinazione.scegli(Condizione.di("botta"), -54_224, 129_805, 3).verso().id());
		assertEquals("bernardo_nagar", Destinazione.scegli(Condizione.di("ferita_seria"), -54_224, 129_805, 3).verso().id(), "there are surgeons on the island");
		// at Salemi there is a territorial post: a knock, not somebody in danger
		assertEquals("vittorio_emanuele_iii", Destinazione.scegli(Condizione.di("botta"), 24_960, 21_640, 3).verso().id());
		assertEquals("vittorio_emanuele_iii", Destinazione.da_solo(null, 24_960, 21_640, 3).id());
		assertFalse(Destinazione.da_solo(Condizione.di("svenimento"), 24_960, 21_640, 3).pte(), "the telephone does not send there who is about to faint");
		for (long day = 0; day < 60; day++) {
			for (Condizione c : Condizione.tutte()) {
				Presidio to = Destinazione.scegli(c, 24_960, 21_640, day).verso();
				assertTrue(c.livello() > 2 || !to.pte(), c.id() + " on day " + day);
				Presidio born = Destinazione.scegli(Condizione.di("travaglio"), -54_224, 129_805, day).verso();
				assertTrue(List.of(Presidio.TRAPANI, Presidio.MARSALA, "abele_ajello").contains(born.id()), "nobody is born on the island, nor in Castelvetrano: " + born.id());
			}
		}
		assertEquals(Presidio.TRAPANI, Destinazione.scegli(Condizione.di("ictus"), -7_534, 24_318, 3).verso().id(), "the stroke unit is in Trapani");
		assertEquals(Presidio.MARSALA, Destinazione.scegli(Condizione.di("botta"), -7_534, 24_318, 3).verso().id());
	}

	/** A street that goes north, the vehicle on it, a wall on its left. */
	@Test
	void whoGetsOffByWhichDoor() {
		Discesa.Suolo open = (x, z) -> true, wall = (x, z) -> x < 3 || x > 3 || z == 40;
		Discesa.Piano p = Discesa.scegli(0, 0, 180, 3, 8, 6, false, open);
		assertEquals(3, p.scende().size());
		assertTrue(p.resta().isEmpty() && !p.ripiego());
		assertEquals(Discesa.Porta.DIETRO, p.barella());
		int[] last = p.cammino().getLast();
		assertTrue(Math.max(Math.abs(last[0] - 8), Math.abs(last[1] - 6)) <= 1, "the stretcher is beside who waits");
		assertEquals(List.of(0), Discesa.scegli(0, 0, 180, 3, 8, 6, true, open).resta(), "in a narrow street who drives stays at the wheel");
		assertEquals(2, Discesa.scegli(0, 0, 180, 2, 8, 6, true, open).scende().size(), "a stretcher takes two");
		// a wall along the street, open only far away: one goes round it
		Discesa.Piano round = Discesa.scegli(0, 0, 180, 2, 6, 0, false, wall);
		assertTrue(round.passi() > 60, "" + round.passi());
		// shut in on all sides: there is always a way out
		Discesa.Piano shut = Discesa.scegli(0, 0, 180, 2, 6, 0, false, (x, z) -> Math.abs(x - 6) <= 1 && Math.abs(z) <= 1);
		assertTrue(shut.ripiego() && !shut.cammino().isEmpty() && shut.scende().size() == 2);
		Discesa.Piano nowhere = Discesa.scegli(0, 0, 180, 2, 6, 0, false, (x, z) -> false);
		assertTrue(nowhere.ripiego() && !nowhere.cammino().isEmpty());
		// the doors behind against a wall: by the side
		Discesa.Piano side = Discesa.scegli(0, 0, 180, 2, 8, 0, false, (x, z) -> z < 2);
		assertEquals(Discesa.Porta.LATO, side.barella());
		for (int k = 1; k < p.cammino().size(); k++) {
			int[] a = p.cammino().get(k - 1), b = p.cammino().get(k);
			assertTrue(Math.max(Math.abs(a[0] - b[0]), Math.abs(a[1] - b[1])) == 1, "step by step");
			assertFalse(Discesa.sotto(0, 0, 180, b[0], b[1]), "not through the ambulance");
		}
	}

	@Test
	void theRoad() {
		assertEquals(0, Trasporto.stacco(Trasporto.di(700, true, true), false), "near: one sees all of it");
		Trasporto.Viaggio far = Trasporto.di(9_000, true, true), other = Trasporto.di(22_000, false, true);
		assertEquals(Trasporto.OCCHI, Trasporto.stacco(far, false));
		assertEquals(0, Trasporto.stacco(far, true), "one may refuse");
		assertEquals(Trasporto.SVEGLIO, Trasporto.stacco(other, true));
		assertTrue(Trasporto.di(9_000, true, false).minuti() > far.minuti());
	}

	@Test
	void theCall() {
		assertEquals(Chiamata118.Vuota.RICHIAMO, Chiamata118.vuota(2));
		assertEquals(Chiamata118.Vuota.ATTESA, Chiamata118.vuota(3));
		assertEquals(1, Chiamata118.livello(Condizione.di("trauma"), Voce.CIBO), "whoever is unwell is believed, whatever they say");
		assertTrue(Svenimento.chiama(true) < Svenimento.chiama(false) && Svenimento.chiama(false) <= 60 * 20);
		assertTrue(Svenimento.buio(24, false) > 0.95 && Svenimento.buio(200, false) < 0.7 && Svenimento.buio(200, true) < Svenimento.buio(200, false));
		Map<Codice, Integer> codes = new EnumMap<>(Codice.class);
		for (int k = 1; k <= 5; k++) {
			codes.merge(Codice.di(k), 1, Integer::sum);
		}
		assertEquals(4, codes.size());
	}

	/** From when one falls to when one is at the hospital, with an ambulance in the next street. */
	@Test
	void howLongItTakes() {
		Condizione c = Condizione.di("frattura");
		int walk = 9, all = Svenimento.VISTO + CentraleOperativa.secondi(2) * 20 + 14 * 20;
		for (Intervento.Fase f : Intervento.Fase.values()) {
			all += Intervento.ticks(f, walk, true, c);
		}
		System.out.println("  dal malore alla porta dell'ospedale: circa " + all / 20 + " secondi più la strada");
		assertTrue(all / 20 < 120, "" + all / 20);
	}
}
