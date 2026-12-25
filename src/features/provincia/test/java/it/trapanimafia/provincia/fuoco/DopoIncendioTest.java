package it.trapanimafia.provincia.fuoco;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import it.trapanimafia.provincia.fuoco.Catasto.Area;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.realestate.compra.PagineScritte;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** What comes after a fire (phase 26 [VF-12, VF-16, VF-17]): the years of the law, the cards and the hypotheses, the stakes; and the sheet of who directs. */
class DopoIncendioTest {
	private static Area area(int id, long day, boolean wood, long seed) {
		return new Area(id, "buseto_palizzolo", "Scorace", 21331, 3445, 120, 21180, 3300, 1, 21300, 3420, day, 15.2, 12.4, seed, wood);
	}

	@Test
	void theYearsOfTheLaw() {
		Area a = area(1, 40, true, 5);
		assertEquals(15, a.restano(Catasto.USO, 40));
		assertEquals(15, a.restano(Catasto.USO, 41));
		assertEquals(14, a.restano(Catasto.USO, 40 + 28));
		assertEquals(1, a.restano(Catasto.USO, 40 + 15 * 28 - 1));
		assertEquals(0, a.restano(Catasto.USO, 40 + 15 * 28));
		assertEquals(0, a.restano(Catasto.COSTRUIRE, 40 + 10 * 28));
		assertTrue(a.restano(Catasto.FONDI, 40 + 4 * 28) > 0 && a.restano(Catasto.FONDI, 40 + 5 * 28) == 0);
		List<Area> all = List.of(a, area(2, 300, true, 6));
		assertEquals(2, Catasto.su(all, 21331, 3445, 10, 310).id(), "the last that has burnt");
		assertNull(Catasto.su(all, 21331 + 400, 3445, 10, 310));
		assertNull(Catasto.su(all, 21331, 3445, 10, 300 + 15 * 28), "after fifteen years it is ground like any other");
		List<Area> many = List.of();
		for (int k = 0; k < 90; k++) {
			many = Catasto.scrivi(many, area(k, 100 + k, false, k), 100 + k);
		}
		assertEquals(Catasto.TANTE, many.size());
		assertEquals(89, many.getLast().id());
	}

	@Test
	void theCardsAreOnTheGroundForThreeDays() {
		Area a = area(3, 50, true, 5);
		assertFalse(a.cartellini(50, 16));
		assertTrue(a.cartellini(50, 17));
		assertFalse(a.cartellini(50, 21), "at night nobody inquires");
		assertTrue(a.cartellini(52, 12));
		assertFalse(a.cartellini(53, 12));
		Set<String> places = new HashSet<>();
		for (int k = 0; k < Causa.CARTELLINI; k++) {
			int[] at = DopoIncendio.cartellino(a, k);
			assertTrue(places.add(at[0] + "," + at[1]) && Math.hypot(at[0] - a.ox(), at[1] - a.oz()) < 8);
		}
		places.clear();
		for (int[] s : DopoIncendio.paletti(a)) {
			assertTrue(places.add(s[0] + "," + s[1]), "a stake for each tree");
			assertTrue(Math.hypot(s[0] - a.x(), s[1] - a.z()) < a.raggio() + 20);
		}
		assertEquals(DopoIncendio.PALETTI, places.size());
		assertEquals("piantina_tubo", DopoIncendio.albero(0));
		assertEquals("alberello_giovane", DopoIncendio.albero(DopoIncendio.GIOVANE));
		assertEquals("alberello_cresciuto", DopoIncendio.albero(200));
	}

	/** Whatever the fire, the cards show what it was, the right one is among the three, and every word is there in the three languages. */
	@Test
	void whatTheCardsSay() throws IOException {
		Map<Causa, Integer> all = new EnumMap<>(Causa.class);
		JsonObject[] words = new JsonObject[3];
		for (int k = 0; k < 3; k++) {
			words[k] = JsonParser.parseString(Files.readString(Path.of("src/features/provincia/main/lang/" + List.of("it_it", "en_us", "scn_it").get(k) + ".json"))).getAsJsonObject();
		}
		for (long seed = 0; seed < 800; seed++) {
			Causa c = Causa.di(seed);
			all.merge(c, 1, Integer::sum);
			List<String> cards = Causa.cartellini(seed);
			assertEquals(Causa.CARTELLINI, new HashSet<>(cards).size());
			assertEquals(Causa.PARLANO, cards.stream().filter(s -> s.startsWith(c.name().toLowerCase(java.util.Locale.ROOT) + ".")).count());
			for (String s : cards) {
				for (JsonObject w : words) {
					assertTrue(w.has("trapani_mafia.dopo.reperto." + s), s);
				}
			}
			List<Causa> three = Causa.ipotesi(seed);
			assertTrue(three.size() == 3 && new HashSet<>(three).size() == 3 && three.contains(c));
		}
		System.out.println("  cause su 800: " + all);
		assertEquals(Causa.values().length, all.size());
		assertTrue(all.get(Causa.QUALCUNO) < 170, "somebody's doing is the exception");
		Map<String, Pagina> pages = new TreeMap<>();
		pages.put("cartello", PaginaDopo.cartello(area(1, 40, true, 5), 44, 5, 12, false));
		pages.put("domanda", PaginaDopo.causa(area(1, 40, true, 4), null));
		pages.put("giusto", PaginaDopo.causa(area(1, 40, true, 4), 1L));
		for (long seed = 0; seed < 60; seed++) {
			PagineScritte.testo(net.minecraft.network.chat.Component.empty());
			pages.put("prova", PaginaDopo.causa(area(1, 40, true, seed), seed % 2));
		}
		PagineScritte.scrive("dopo", pages);
	}

	@Test
	void theSheetOfWhoDirects() throws IOException {
		var fronts = List.of(new PaginaDos.Fronte(64, 5.3, 1, true), new PaginaDos.Fronte(38, 2.1, 7, false), new PaginaDos.Fronte(0, 1.4, 4, false));
		PagineScritte.scrive("dos", Map.of("prima", PaginaDos.di(new PaginaDos.Stato("Bosco di Scorace", "Buseto Palizzolo", fronts, 0, 1, 2, 6, "", true, false)),
				"dopo", PaginaDos.di(new PaginaDos.Stato("Bosco di Scorace", "Buseto Palizzolo", fronts.subList(0, 1), 1, 1, 6, 6, "vedetta", false, true))));
		List<DroneBosco.Lettura> seen = java.util.Arrays.asList(new DroneBosco.Lettura(5, 210), new DroneBosco.Lettura(3, 46), null);
		Map<String, Pagina> drone = new TreeMap<>();
		for (String s : new String[] {"pronto", "vola", "pilotato", "visto", "carica", "vento"}) {
			boolean told = s.equals("visto") || s.equals("vola") || s.equals("pilotato");
			drone.put(s, PaginaDos.di(new PaginaDos.Stato("Bosco di Scorace", "Buseto Palizzolo", fronts, 0, 1, 2, 6, "", true, told, s, told ? seen : List.of())));
		}
		PagineScritte.scrive("dos_drone", drone);
		for (String l : new String[] {"it_it", "en_us", "scn_it"}) {
			JsonObject w = JsonParser.parseString(Files.readString(Path.of("src/features/provincia/main/lang/" + l + ".json"))).getAsJsonObject();
			for (Evacuazione.Perche p : Evacuazione.Perche.values()) {
				String n = p.name().toLowerCase(java.util.Locale.ROOT);
				assertTrue(w.has("trapani_mafia.grande.viene." + n) && w.has("trapani_mafia.grande.opzione." + n), l + " " + n);
				assertTrue(p == Evacuazione.Perche.SUBITO || w.has("trapani_mafia.grande.no." + n) && w.has("trapani_mafia.grande.ancora_no." + n), l + " " + n);
			}
			for (String f : new String[] {"grande_incendio", "grande_incendio_spento", "rimboschimento"}) {
				assertTrue(w.has("trapani_mafia.provincia.fatto." + f));
			}
		}
	}
}
