package it.trapanimafia.armi;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import it.trapanimafia.armi.Garzone.Cliente;
import it.trapanimafia.armi.Garzone.Perche;
import it.trapanimafia.armi.Porta.Caso;
import it.trapanimafia.armi.Porta.Esito;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.realestate.compra.PagineScritte;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Two jobs of phase 29: the shop-boy of a gunsmith, who reads papers [AR-40]; who stands at the door of a bank, who greets and watches [AR-41]. */
class GuardiaGiurataTest {
	private static final long DAY = 28 * 30 + 9;

	private static JsonObject lang(String which) throws IOException {
		return JsonParser.parseString(Files.readString(Path.of("src/features/armi/main/lang/" + which + ".json"), StandardCharsets.UTF_8)).getAsJsonObject();
	}

	// ------------------------------------------------------------------ the counter

	/** Every reason comes up; the right answer agrees with the paper on the counter and with what the shop itself would say; without a paper nothing that takes one is sold. */
	@Test
	void whoComesToTheCounter() {
		Map<Perche, Integer> seen = new EnumMap<>(Perche.class);
		for (long seed = 0; seed < 4_000; seed++) {
			Cliente c = Garzone.cliente(seed, DAY);
			assertEquals(c, Garzone.cliente(seed, DAY));
			seen.merge(c.giusto(), 1, Integer::sum);
			boolean needs = c.aRegistro(), valid = c.carta() != null && c.scade() > DAY && c.intestata().equals(c.nome());
			boolean kind = c.cosa().equals("scatola_tiro") ? c.carta() == Documento.PORTO_SPORTIVO : c.carta() == Documento.PORTO_SPORTIVO || c.carta() == Documento.PORTO_CACCIA;
			assertEquals(c.giusto() == Perche.SI, !needs || valid && kind, c.toString());
			if (c.giusto() == Perche.SI && needs) { // the same the shop says to who plays
				Documenti d = Documenti.NIENTE.rilascia(c.carta(), DAY);
				assertEquals(Vendita.Esito.SI, Vendita.scatola(d, c.cosa(), 0, DAY));
			}
			assertEquals(c.giusto() == Perche.SENZA, needs && c.carta() == null, c.toString());
			List<Perche> three = Garzone.risposte(c, seed);
			assertEquals(3, new HashSet<>(three).size(), "three different answers");
			assertTrue(three.contains(c.giusto()) && three.getFirst() == Perche.SI, three + " for " + c);
			List<String[]> lines = Garzone.righe(c, seed);
			assertEquals(3, lines.size());
			String[] right = lines.get(Garzone.giusta(seed));
			assertTrue(right[0].equals(c.nome()) && right[1].equals(c.cosa()));
			for (int k = 0; k < 3; k++) {
				assertTrue(k == Garzone.giusta(seed) || !(lines.get(k)[0].equals(c.nome()) && lines.get(k)[1].equals(c.cosa())), "only one is right");
			}
		}
		assertEquals(Perche.values().length, seen.size(), "" + seen);
		assertTrue(seen.get(Perche.SI) > 1_600 && seen.get(Perche.SI) < 2_800, "about half may have it: " + seen);
		assertTrue(Garzone.quanti("clienti") * Garzone.quanti("vale") < 2_000, "however quick one is, the rest of the shift is spent there");
	}

	// ------------------------------------------------------------------ the door

	/** Twelve cases, three answers each: one is both kind and careful, no other is; words and answers in three languages; nobody in any of them touches the holster. */
	@Test
	void whoComesToTheDoor() throws IOException {
		Set<String> ids = new HashSet<>();
		for (Caso c : Porta.casi()) {
			assertTrue(ids.add(c.id()) && c.da() < c.a() && c.voti().length == 3, c.id());
			int best = 0;
			for (int[] v : c.voti()) {
				assertTrue(v[0] >= 0 && v[0] <= 2 && v[1] >= 0 && v[1] <= 2);
				best += v[0] == 2 && v[1] == 2 ? 1 : 0;
			}
			assertEquals(1, best, c.id());
			Set<String> orders = new HashSet<>();
			for (long seed = 0; seed < 60; seed++) {
				int[] order = Porta.ordine(c, seed);
				assertEquals(Set.of(0, 1, 2), Set.of(order[0], order[1], order[2]));
				orders.add(order[0] + "" + order[1] + order[2]);
			}
			assertTrue(orders.size() >= 4, "the good one is not always in the same place");
		}
		assertTrue(ids.size() >= 2 * Porta.n("persone"), "one does not see the same people every day");
		for (String l : List.of("it_it", "en_us", "scn_it")) {
			JsonObject words = lang(l);
			for (Caso c : Porta.casi()) {
				for (String end : List.of("", ".0", ".1", ".2", ".0.dopo", ".1.dopo", ".2.dopo")) {
					String text = words.get(c.key() + end).getAsString().toLowerCase(java.util.Locale.ROOT);
					for (String never : List.of("fondina", "pistol", "holster", "spar", "shoot", "estra")) {
						assertFalse(text.contains(never), l + " " + c.id() + end + ": " + never);
					}
				}
			}
		}
	}

	/** A morning has as many as the figures say, all different; two days are not the same. */
	@Test
	void aMorning() {
		Set<String> mornings = new HashSet<>();
		for (long seed = 0; seed < 40; seed++) {
			List<Caso> all = Porta.mattina(seed);
			assertEquals(Porta.n("persone"), all.size());
			assertEquals(all.size(), all.stream().map(Caso::id).distinct().count());
			mornings.add(all.stream().map(Caso::id).toList().toString());
		}
		assertTrue(mornings.size() > 35);
		for (long d = 0; d < 56; d++) {
			assertFalse(Porta.aperta(d, 7) || Porta.aperta(d, 15));
			assertEquals(Porta.giorno(d), Porta.aperta(d, 10));
			assertTrue(!Porta.giorno(d) || CityCalendar.weekday(d) < 5 && !CityCalendar.holiday(d));
		}
	}

	/** What comes of it depends on how kind and how careful one has been, and on an honest report; a shift is paid whatever comes of it, and more as one goes on. */
	@Test
	void whatComesOfIt() {
		int most = 2 * Porta.n("persone");
		assertEquals(Esito.BENE, Porta.esito(most, most, Porta.VISTO));
		assertEquals(Esito.FUMO, Porta.esito(most, most, Porta.GRAVISSIMO), "an attempt at something: two cars for a moth");
		assertEquals(Esito.NIENTE, Porta.esito(most, most, Porta.TRANQUILLA));
		assertEquals(Esito.MALE, Porta.esito(most, 1, Porta.VISTO), "kind and blind");
		assertEquals(Esito.MALE, Porta.esito(1, most, Porta.VISTO), "careful and rude");
		assertEquals(Esito.COSI, Porta.esito(most / 2 + 1, most / 2 + 1, Porta.VISTO));
		long before = 0;
		for (int shifts : new int[] {0, 4, 12}) {
			long pay = Porta.paga(shifts, Esito.MALE);
			assertTrue(pay > before && Porta.paga(shifts, Esito.BENE) > pay && Porta.paga(shifts, Esito.COSI) == pay);
			before = pay;
		}
		assertEquals(before, Porta.paga(400, Esito.MALE));
		Giurato g = Giurato.NESSUNO.chiede(DAY).senzaDomanda().comincia(DAY + 2).finisce(10, 9, false).comincia(DAY + 3).finisce(3, 8, true);
		assertTrue(g.turni() == 2 && g.cortesia() == 13 && g.controllo() == 17 && g.reclami() == 1 && g.ultimo() == DAY + 3 && g.domanda() == -1);
		assertFalse(Documento.DECRETO_GUARDIA.licenza(), "it is no licence");
		Documenti d = Documenti.NIENTE.rilascia(Documento.DECRETO_GUARDIA, DAY);
		assertTrue(d.ha(Documento.DECRETO_GUARDIA, DAY + 55) && !d.ha(Documento.DECRETO_GUARDIA, DAY + 56));
		for (Catalogo.Arma a : Catalogo.tutte()) {
			assertNotEquals(Vendita.Esito.SI, Vendita.arma(d, a, DAY), "with it nobody buys anything");
		}
	}

	/** In Trapani there are doors to stand at: the leaf in a wall, the pavement before it, room beside it for a guard and in front for who comes. */
	@Test
	void theDoors() {
		CityRepository.Loaded city = CityRepository.at(250, 40);
		int doors = 0, level = 0;
		for (var p : it.trapanimafia.world.guide.Luoghi.vicini(city, 250, 40, 2_400, k -> k == PoiKind.BANK || k == PoiKind.JEWELRY)) {
			Giurata.Uscio u = Giurata.uscio(city, p);
			if (u == null) {
				continue;
			}
			doors++;
			assertEquals(1, Math.abs(u.outX() - u.x()) + Math.abs(u.outZ() - u.z()), "one step out");
			assertFalse(CityTerrain.built(city.data(), city.index(), u.outX(), u.outZ()), "the pavement is in the open");
			int[] side = u.fianco((x, z) -> CityTerrain.standY(x, z));
			assertTrue(Math.abs(side[0] - u.outX()) <= 1 && Math.abs(side[1] - u.outZ()) <= 1, "beside it");
			level += Math.abs(CityTerrain.standY(side[0], side[1]) - CityTerrain.standY(u.outX(), u.outZ())) < 0.6 ? 1 : 0;
			assertTrue(side[0] != u.davanti()[0] || side[1] != u.davanti()[1], "nobody stands on anybody's feet");
		}
		assertTrue(doors >= 8 && level * 10 >= doors * 9, level + " of " + doors + " doors with level ground beside them");
	}

	@Test
	void theSheets() throws IOException {
		Map<String, Pagina> pages = new LinkedHashMap<>();
		Documenti d = Documenti.NIENTE.rilascia(Documento.DECRETO_GUARDIA, DAY);
		pages.put("inizio", PaginaGiurata.prima(Giurato.NESSUNO, Documenti.NIENTE, DAY, false, false, false, -1));
		pages.put("turno", PaginaGiurata.prima(new Giurato(-1, 6, 58, 51, 1, DAY - 1), d, DAY, false, true, true, -1));
		Caso c = Porta.casi().stream().filter(k -> k.id().equals("amico")).findFirst().orElseThrow();
		pages.put("porta", PaginaGiurata.porta(c, 5));
		pages.put("dopo", PaginaGiurata.dopo(c, 0));
		pages.put("rapporto", PaginaGiurata.rapporto(11, 9));
		long seed = 0;
		while (Garzone.cliente(seed, DAY).giusto() != Perche.ALTRUI) {
			seed++;
		}
		pages.put("banco", Garzone.banco(Garzone.cliente(seed, DAY), seed, DAY, ""));
		while (Garzone.cliente(seed, DAY).giusto() != Perche.SI || !Garzone.cliente(seed, DAY).aRegistro()) {
			seed++;
		}
		pages.put("registro", Garzone.libro(Garzone.cliente(seed, DAY), seed));
		PagineScritte.scrive("giurata", pages);
	}
}
