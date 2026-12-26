package it.trapanimafia.sanita;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import it.trapanimafia.sanita.Personale.Addetto;
import it.trapanimafia.sanita.Personale.Ruolo;
import it.trapanimafia.world.gen.interior.Ospedale.Stanza;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** From the door of the hospital to the chemist's (phase 27 [OS-7…OS-12]): there is a word for everything that may happen, somebody at every place at the hours it is open, and the pages of the telephone. */
class AccoglienzaTest {
	private static Map<String, String> lang(String name) throws Exception {
		JsonObject o = JsonParser.parseString(Files.readString(Path.of("src/features/sanita/main/lang", name + ".json"))).getAsJsonObject();
		Map<String, String> out = new LinkedHashMap<>();
		o.entrySet().forEach(e -> out.put(e.getKey(), e.getValue().getAsString()));
		return out;
	}

	@Test
	void thereAreWordsForEverythingThatMayHappen() throws Exception {
		List<String> want = new ArrayList<>();
		String k = "trapani_mafia.ospedale.";
		for (Condizione c : Condizione.tutte()) {
			want.add(c.key());
			want.add(c.referto());
			want.add(k + "esito." + c.esito().key());
			want.add(k + "esito.nome." + c.esito().key());
			if (c.tutti() || c.id().equals("controllo")) {
				want.add(k + "visita." + c.id());
			}
			if (!c.cura().isEmpty()) {
				want.add(k + "cura." + c.cura());
			}
			c.esami().forEach(e -> want.addAll(List.of(k + "esame." + e.key(), k + "esame." + e.key() + ".0", k + "esame." + e.key() + ".1")));
		}
		for (Percorso.Fase f : Percorso.Fase.values()) {
			want.add(k + "tappa." + f.name().toLowerCase(java.util.Locale.ROOT));
		}
		for (Ruolo r : Ruolo.values()) {
			want.add(k + "ruolo." + r.key());
		}
		for (Storie s : Storie.values()) {
			want.add(s.key(0));
			want.add(s.key(1));
		}
		for (Presidio p : Presidio.tutti()) {
			p.reparti().forEach(w -> want.add("trapani_mafia.reparto." + w));
		}
		for (Tutela t : Tutela.values()) {
			want.add(t.key());
		}
		for (int n = 1; n <= 5; n++) {
			want.add(k + "colore." + TriageSala.NOMI[n]);
			want.add(k + "triage.codice." + n);
		}
		// whatever the code names in full, and what it puts together with a number at the end
		Map<String, Integer> many = Map.ofEntries(Map.entry("reparto.mattina.", 3), Map.entry("reparto.giro.", 3), Map.entry("reparto.pranzo.", 3), Map.entry("reparto.vicino.", 4), Map.entry("reparto.sera.", 3), Map.entry("reparto.visita.famiglia.", 2),
				Map.entry("reparto.visita.amico.", 4), Map.entry("caffe.", 3), Map.entry("come_va.", 5), Map.entry("acqua.", 3), Map.entry("degente.", 6), Map.entry("non_e_niente.", 3), Map.entry("osservazione.", 3), Map.entry("sala.", 4));
		many.forEach((key, n) -> {
			for (int i = 0; i < n; i++) {
				want.add(k + key + i);
			}
		});
		for (String name : List.of("it_it", "en_us", "scn_it")) {
			Map<String, String> all = lang(name);
			List<String> missing = want.stream().filter(w -> !all.containsKey(w)).toList();
			assertTrue(missing.isEmpty(), name + ": " + missing);
		}
	}

	@Test
	void somebodyIsAtEveryPlaceAtTheHoursItIsOpen() {
		for (Presidio p : Presidio.tutti()) {
			List<Addetto> all = Personale.tutti(Reparti.cerca(p));
			assertFalse(all.isEmpty(), p.id());
			Set<String> names = new HashSet<>();
			for (Addetto a : all) {
				assertTrue(names.add(a.chiave(p.id(), 0)), "two with the name " + a.chiave(p.id(), 0));
			}
			for (int hour = 0; hour < 24; hour++) {
				for (int weekday = 0; weekday < 7; weekday++) {
					int h = hour, w = weekday;
					List<Addetto> now = all.stream().filter(a -> a.ruolo().diTurno(a.numero(), h, w)).toList();
					assertTrue(now.stream().anyMatch(a -> a.ruolo() == Ruolo.TRIAGE), "nobody at the triage of " + p.id() + " at " + hour);
					assertTrue(now.stream().anyMatch(a -> a.ruolo() == Ruolo.VISITA), "no doctor at " + p.id() + " at " + hour);
				}
			}
			Map<Ruolo, Integer> count = new LinkedHashMap<>();
			all.forEach(a -> count.merge(a.ruolo(), 1, Integer::sum));
			System.out.println(p.id() + ": " + all.size() + " places " + count);
			assertTrue(count.containsKey(Ruolo.PORTINERIA), p.id());
		}
	}

	@Test
	void everyStepHasARoomInTheGreatHospitals() {
		for (String id : List.of(Presidio.TRAPANI, Presidio.MARSALA)) {
			Presidio p = Presidio.di(id);
			List<Reparti.Sala> rooms = Reparti.cerca(p);
			for (Stanza s : List.of(Stanza.TRIAGE, Stanza.ATTESA_PS, Stanza.VISITA, Stanza.CODICE_ROSSO, Stanza.RADIOLOGIA, Stanza.ECOGRAFIA, Stanza.TAC, Stanza.OSSERVAZIONE, Stanza.DEGENZA, Stanza.SALA_OPERATORIA)) {
				assertTrue(rooms.stream().anyMatch(r -> r.stanza() == s), id + " has no " + s);
			}
			for (Condizione c : Condizione.tutte()) {
				if (c.giorni() > 0 && p.reti().contains(c.rete())) {
					String ward = Percorso.reparto(c, p);
					assertTrue(rooms.stream().anyMatch(r -> r.stanza() == Stanza.DEGENZA && r.reparto().equals(ward) && !r.pezzi("letto_ospedale").isEmpty()), id + ": no bed in " + ward + " for " + c.id());
				}
			}
		}
	}

	@Test
	void aWeekEachForTheChemists() {
		assertEquals(0, Farmacia.turno(3, 0));
		assertEquals(1, Farmacia.turno(3, 7));
		assertEquals(1, Farmacia.turno(3, 13));
		assertEquals(0, Farmacia.turno(3, 21));
		assertTrue(Farmacia.notte(22) && Farmacia.notte(3) && !Farmacia.notte(12));
	}

	@Test
	void thePagesOfTheHealth() throws Exception {
		Salute s = Salute.SANA.ammala("frattura", 100).curata(104).prescritta("dolore", 4)
				.ricorda(new Salute.Episodio(1, 11.5, Presidio.MARSALA, "medusa", 5, "dimissione", List.of(), 2_500)).ricorda(new Salute.Episodio(4, 18.25, Presidio.TRAPANI, "frattura", 3, "dimissione", List.of("radiografia"), 0));
		Map<String, it.trapanimafia.realestate.compra.Pagina> pages = new LinkedHashMap<>();
		pages.put("salute", PaginaSalute.casa(s, null, "Farmacia della Marina", true));
		pages.put("salute/grave", PaginaSalute.casa(Salute.SANA.ammala("dolore_al_petto", 100), null, "", false));
		pages.put("salute/episodi", PaginaSalute.episodi(s, 5));
		pages.put("salute/ep/0", PaginaSalute.episodio(s.episodi().getFirst(), 0, 5, false));
		pages.put("salute/lettera", PaginaSalute.lettera(s.episodi().getFirst(), s, 4, PaginaSalute.LETTERA));
		pages.put("salute/tessera", PaginaSalute.tesseraApp("Giocatore", "TS-GIOCO-1A2B3C4D", false));
		pages.put("salute/visite", PaginaSalute.visite());
		pages.put("salute/tutele", PaginaSalute.tutele(s.sceglie(Tutela.SENZA_SIRENE, true)));
		pages.values().forEach(p -> assertNotNull(p));
		it.trapanimafia.realestate.compra.PagineScritte.scrive("salute", pages);
	}
}
