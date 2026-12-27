package it.trapanimafia.ombre;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import it.trapanimafia.arredi.GameBlocks;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.ombre.Amico.Passo;
import it.trapanimafia.ombre.Comunita.Momento;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.realestate.compra.PagineScritte;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.city.Telaio;
import it.trapanimafia.world.gen.monument.CasaMaestrale;
import it.trapanimafia.world.gen.monument.Column;
import it.trapanimafia.world.gen.monument.Monument;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The house in the country, work again, those at home, a friend (phase 30 [DD-21, DD-24, DD-25]). */
class RitornoTest {
	@BeforeAll
	static void blocks() throws Exception {
		GameBlocks.containers();
	}

	// ------------------------------------------------------------------ Casa Maestrale

	private static Comunita giorno(Comunita c, long day, int things) {
		c = c.passa(day);
		for (int k = 0; k < things; k++) {
			c = c.presente(Momento.values()[k], day);
		}
		return c;
	}

	/** Three weeks, six, three months: a day there is worth four, for whoever is there for all of it; the figures of the study, a day in five minutes. */
	@Test
	void howLongItIs() {
		int[] days = new int[Comunita.DURATE.length];
		for (int which = 0; which < days.length; which++) {
			Comunita c = Comunita.FUORI.entra(Comunita.DURATE[which], 100);
			for (long d = 100; c.dentro(); d++) {
				c = giorno(c, d, 2);
				boolean last = c.ultima();
				c = c.presente(Momento.TAVOLA, d);
				if (last) {
					c = c.conclude(d);
				}
				days[which]++;
				assertTrue(days[which] < 60, c + "");
			}
			assertTrue(c.finiti() == 1 && !c.dentro(), c + "");
		}
		assertEquals(List.of(6, 11, 23), java.util.Arrays.stream(days).boxed().toList(), "of the town");
	}

	@Test
	void oneMayGo() {
		Comunita c = Comunita.FUORI.entra(42, 100);
		assertEquals(c, c.entra(21, 101), "one is already there");
		assertFalse(c.passa(101).saltati() > 0, "the day on which one arrives nobody expects anything");
		c = giorno(c, 101, 1);
		c = c.passa(102);
		assertEquals(2, c.giorni());
		assertEquals(c, c.presente(Momento.LAVORO, 101), "yesterday is over");
		c = c.passa(103);
		assertTrue(c.dentro() && c.saltati() == 1);
		c = c.passa(104);
		assertTrue(!c.dentro() && c.giorni() == 0 && c.uscito() == 104 && c.finiti() == 0, "after two empty days the bed goes to somebody else: " + c);
		Comunita far = Comunita.FUORI.entra(21, 100).passa(400);
		assertTrue(far.dentro(), "a town that has gone on without one is not held against one");
		var json = Comunita.CODEC.encodeStart(JsonOps.INSTANCE, c).getOrThrow();
		assertEquals(c, Comunita.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow());
	}

	private static CasaMaestrale casa() {
		Telaio t = Maestrale.telaio();
		CityRepository.Loaded l = CityRepository.at(t.gateX(), t.gateZ());
		return (CasaMaestrale) Monument.all(l.data()).stream().filter(m -> m instanceof CasaMaestrale).findFirst().orElseThrow();
	}

	/** At every hour each of them has somewhere to stand, or a seat, with room for their head, and nobody is where somebody else is. */
	@Test
	void theyHaveRoom() {
		CasaMaestrale house = casa();
		Telaio t = Maestrale.telaio();
		Set<String> shut = new HashSet<>();
		for (double hour = 0; hour < 24; hour += 0.25) {
			Set<Long> taken = new HashSet<>();
			for (int k = 0; k < 6; k++) {
				Maestrale.Posto at = Maestrale.dove(k, hour);
				assertEquals(hour >= 6.8 && hour < 22.8, at != null);
				if (at == null) {
					continue;
				}
				assertTrue(taken.add((long) at.u() << 32 | at.v() & 0xFFFFFFFFL), hour + ": two in one place, " + at);
				Column c = house.plan(t.x(at.u(), at.v()), t.z(at.u(), at.v()), new Column());
				String feet = c.get(1), head = c.get(2);
				if (feet != null && !feet.equals("minecraft:air") && !feet.contains("sedia_") && !feet.contains("panca_sagra") && !feet.contains("panchina_villa") || head != null && !head.equals("minecraft:air")) {
					shut.add(k + " at " + at + ": " + feet + " / " + head);
				}
				assertNotNull(c.get(0), "a floor");
			}
		}
		assertEquals(Set.of(), shut);
		for (int[] w : Maestrale.LAVORI) {
			assertEquals(CityTerrain.standY(t.x(0, 6), t.z(0, 6)), CityTerrain.standY(t.x(w[0], w[1]), t.z(w[0], w[1])), "the ground is level");
		}
	}

	/** The ninth hook: whoever finishes finds the shelf where the server looks for it. */
	@Test
	void theShelfIsThere() {
		CasaMaestrale house = casa();
		Telaio t = Maestrale.telaio();
		int found = 0;
		for (int u = -4; u <= -2; u++) {
			for (int v = 21; v <= 24; v++) {
				String s = house.plan(t.x(u, v), t.z(u, v), new Column()).get(2);
				found += s != null && s.startsWith("trapani_mafia:scaffale_tazze[") ? 1 : 0;
			}
		}
		assertEquals(2, found, "both its halves");
	}

	// ------------------------------------------------------------------ work again

	@Test
	void theGrant() {
		assertFalse(Borsa.NESSUNA.aspetta() || Borsa.NESSUNA.attiva());
		Borsa b = Borsa.NESSUNA.offre(50);
		assertTrue(b.aspetta() && b.accetta(60).attiva());
		b = b.accetta(60);
		assertEquals(b, b.offre(70), "one at a time");
		assertEquals(b, b.passa(89, 0));
		int kept = 0;
		for (int k = 0; k < 14; k++) {
			b = b.turno();
		}
		assertEquals(Borsa.RESTA, b.probabile());
		for (long chance = 0; chance < 1_000; chance++) {
			kept += b.passa(90, chance).esito() == 1 ? 1 : 0;
		}
		assertEquals(800, kept);
		assertEquals(0, new Borsa(50, 60, 0, 0).probabile(), "whoever has never been there is not kept");
		Borsa no = new Borsa(50, 60, 6, 0).passa(90, 99);
		assertTrue(no.esito() == 2 && no.offre(200).aspetta(), "and may be asked again");
	}

	// ------------------------------------------------------------------ those at home

	@Test
	void fourSmallStories() {
		Vicino v = Vicino.MAI;
		assertEquals(v, v.avanti(), "first one says something");
		for (int k = 0; k < Vicino.SCENE; k++) {
			v = v.dice(k % 3);
			assertEquals(v, v.dice(1), "what is said is said");
			v = v.avanti();
		}
		assertTrue(v.finito() && v.volte() == 1 && v.coperte() == 2 && v.vicino() == 1 && v.daCapo().scena() == 0 && v.daCapo().volte() == 1, v + "");
	}

	// ------------------------------------------------------------------ the friend

	/** All fifty-nine thousand ways through it, and those of whoever is never there: every one of them ends at that table. */
	@Test
	void everyWayEndsAtTheTable() {
		int scenes = Passo.FINITO.ordinal() - 1, ways = 0, head = 0;
		long longest = 0;
		for (int code = 0; code < Math.pow(3, scenes); code++) {
			Amico a = Amico.NIENTE.visto(10).comincia("x", "Vito", 20);
			int c = code, asked = 0;
			while (a.aperto()) {
				assertTrue(a.giorno() >= 20 && a.giorno() < 140, a + "");
				int answer = c % 3;
				Passo was = a.passo();
				a = a.detto().risponde(answer, a.giorno());
				if (a.passo() == was) {
					assertTrue(was == Passo.DOMANDA && ++asked <= 2, "only that question comes back, and not for ever");
				} else {
					c /= 3;
				}
			}
			ways++;
			head += a.capotavola() ? 1 : 0;
			longest = Math.max(longest, a.giorno());
		}
		assertTrue(head > ways / 3 && head < ways * 9 / 10, head + " of " + ways);
		System.out.println("la storia dell'amico: " + ways + " strade, a capotavola " + head + ", al piu' " + (longest - 20) + " giorni");
		Amico never = Amico.NIENTE.visto(10).comincia("x", "Vito", 20);
		for (long d = 20; never.aperto(); d++) {
			never = d >= never.giorno() ? never.scritto() ? never.passa(d) : never.detto() : never;
			assertTrue(d < 200, never + "");
		}
		assertTrue(never.mancate() == scenes && !never.capotavola(), never + "");
	}

	@Test
	void whenItIs() {
		assertFalse(Amico.NIENTE.puoCominciare(100), "one has not been seen yet");
		Amico a = Amico.NIENTE.visto(30);
		assertTrue(!a.puoCominciare(37) && a.puoCominciare(38) && a.equals(a.visto(35)));
		a = a.comincia("x", "Vito", 40);
		Map<Passo, Long> on = new LinkedHashMap<>();
		while (a.aperto()) {
			on.put(a.passo(), a.giorno());
			assertTrue(a.ora(a.giorno(), a.passo().da()) && !a.ora(a.giorno() - 1, a.passo().da()) && !a.ora(a.giorno(), a.passo().a()));
			a = a.detto().risponde(1, a.giorno());
		}
		assertEquals(6, CityCalendar.weekday(on.get(Passo.VISITA)), "one visits on a Sunday");
		assertEquals(5, CityCalendar.weekday(on.get(Passo.TAVOLA)), "one dines on a Saturday");
		assertTrue(CityCalendar.weekday(on.get(Passo.PORTA)) < 5, "a door that is open");
		assertTrue(on.get(Passo.INCIAMPO) - on.get(Passo.CANCELLO) > 10);
		var json = Amico.CODEC.encodeStart(JsonOps.INSTANCE, a).getOrThrow();
		assertEquals(a, Amico.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow());
		assertEquals(Amico.NIENTE, Amico.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString("{}")).getOrThrow());
	}

	// ------------------------------------------------------------------ what one reads

	@Test
	void whatIsSaidIsWritten() throws Exception {
		Set<String> keys = new HashSet<>();
		for (Passo s : Passo.values()) {
			if (s != Passo.NIENTE && s != Passo.FINITO) {
				keys.add(PaginaAmico.T + "sms." + s.id());
				if (!s.telefono()) {
					keys.addAll(List.of(PaginaAmico.T + "agenda." + s.id(), PaginaAmico.T + "opzione." + s.id(), PaginaAmico.T + "dice." + s.id()));
				}
			}
		}
		for (String k : List.of("mamma", "sconosciuto", "mancata", "mancata.panchina", "sms.olivi", "non_basta", "sedia")) {
			keys.add(PaginaAmico.T + k);
		}
		String m = PaginaMaestrale.T;
		for (String k : List.of("sms.ciao", "sms.benvenuto", "sms.sedia", "sms.manchi", "sms.tazza", "campana", "si_mangia", "opzione.chiede", "opzione.cerchio", "opzione.oggi", "opzione.dove", "opzione.ospite", "dice.scelta", "dice.cerchio", "dice.oggi", "dice.dove.0", "dice.dove.1")) {
			keys.add(m + k);
		}
		for (int k = 0; k < 6; k++) {
			keys.add(m + "dice.ospite." + k);
			keys.add(m + "accanto." + k / 2 + "." + k % 2);
		}
		for (String k : List.of("mittente", "sms.offerta", "sms.inizio", "sms.assunto", "sms.non_ancora")) {
			keys.add(Reinserimento.T + k);
		}
		keys.addAll(List.of(Familiari.T + "opzione", Familiari.T + "dice", "trapani_mafia.ledger.prestato_amico"));
		for (String lang : List.of("it_it", "en_us", "scn_it")) {
			JsonObject o = JsonParser.parseString(Files.readString(Path.of("src/features/ombre/main/lang/" + lang + ".json"))).getAsJsonObject();
			keys.forEach(k -> assertTrue(o.has(k), lang + ": " + k));
		}
	}

	@Test
	void thePages() throws Exception {
		Map<String, Pagina> all = new LinkedHashMap<>();
		all.put("scelta", PaginaMaestrale.scelta());
		Comunita c = giorno(Comunita.FUORI.entra(42, 100), 101, 2);
		c = giorno(c.passa(102), 102, 3).passa(103);
		all.put("oggi_mattina", PaginaMaestrale.oggi(c, 9.5, -1));
		all.put("oggi_orto", PaginaMaestrale.oggi(c, 9.5, 0));
		all.put("oggi_cerchio", PaginaMaestrale.oggi(c.presente(Momento.LAVORO, 103), 15.5, -1));
		all.put("oggi_tavola", PaginaMaestrale.oggi(c.presente(Momento.LAVORO, 103).presente(Momento.CERCHIO, 103), 19.6, -1));
		for (double h : new double[] {7, 13, 18, 22}) {
			all.put("oggi_" + (int) h, PaginaMaestrale.oggi(c, h, -1));
		}
		all.put("oggi_ospite", PaginaMaestrale.oggi(Comunita.FUORI, 10, -1));
		all.put("via", PaginaMaestrale.via());
		all.put("arrivo", PaginaMaestrale.scena("arrivo"));
		for (int j = 0; j < 3; j++) {
			for (int k = 0; k < PaginaMaestrale.OPERE; k++) {
				all.put("lavoro_" + j + "_" + k, PaginaMaestrale.scena("lavoro/" + j + "/" + k));
			}
		}
		for (int k = 0; k < PaginaMaestrale.GIRI; k++) {
			all.put("carrubo_" + k, PaginaMaestrale.cerchio(k, -1));
			all.put("carrubo_eco_" + k, PaginaMaestrale.scena("eco/" + k + "/7"));
		}
		for (int k = 0; k < PaginaMaestrale.TAVOLE; k++) {
			all.put("tavola_" + k, PaginaMaestrale.scena("tavola/" + k));
		}
		all.put("fine", PaginaMaestrale.scena("fine"));
		all.put("borsa_offre", Reinserimento.pagina(Borsa.NESSUNA.offre(10)));
		all.put("borsa_corso", Reinserimento.pagina(Borsa.NESSUNA.offre(10).accetta(12).turno().turno()));
		all.put("borsa_assunto", Reinserimento.pagina(new Borsa(10, 12, 12, 1)));
		all.put("borsa_no", Reinserimento.pagina(new Borsa(10, 12, 2, 2)));
		Vicino v = Vicino.MAI;
		for (int k = 0; k < Vicino.SCENE; k++) {
			all.put("familiari_" + k, Familiari.pagina(v));
			for (int a = 0; a < 3; a++) {
				all.put("familiari_" + k + "_" + a, Familiari.pagina(v.dice(a)));
			}
			v = v.dice(k % 3).avanti();
		}
		all.put("familiari_fine", Familiari.pagina(v));
		all.put("amica_porta", PaginaAmico.di(Passo.PORTA, "Giusy", true));
		for (Passo s : Passo.values()) {
			if (s == Passo.NIENTE || s == Passo.FINITO) {
				continue;
			}
			all.put("amico_" + s.id(), PaginaAmico.di(s, "Vito", false));
			for (int a = 0; a < 3; a++) {
				all.put("amico_" + s.id() + "_" + a, PaginaAmico.dopo(s, a, "Vito", false, a == 0));
			}
		}
		assertNull(Momento.ora(13));
		all.forEach((name, x) -> assertTrue(x.id().length() <= 32 && x.voci().size() < Pagina.MASSIMO && x.voci().stream().allMatch(w -> w.azione().length() <= 64), name));
		PagineScritte.scrive("ombre_ritorno", all);
	}
}
