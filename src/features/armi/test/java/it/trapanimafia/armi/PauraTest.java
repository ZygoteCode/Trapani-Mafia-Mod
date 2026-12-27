package it.trapanimafia.armi;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import it.trapanimafia.armi.Paura.Chi;
import it.trapanimafia.armi.Paura.Reazione;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.realestate.compra.PagineScritte;
import net.minecraft.SharedConstants;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.Bootstrap;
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

/** What people do, New Year's Eve, the days one remembers (phase 29 [AR-33, AR-34, AR-35]). */
class PauraTest {
	private static final long CYCLE = 28;

	@BeforeAll
	static void bootstrap() {
		SharedConstants.tryDetectVersion();
		Bootstrap.bootStrap();
	}

	private static Chi chi(int age, String... traits) {
		return new Chi(age, false, false, false, false, List.of(traits), 0);
	}

	@Test
	void everybodyDoesWhatIsInTheirCharacter() {
		assertEquals(Reazione.SCAPPA, Paura.reagisce(chi(40, "PAUROSO")));
		assertEquals(Reazione.SCAPPA, Paura.reagisce(chi(9, "CURIOSO")), "a child runs, whatever they are like");
		assertEquals(Reazione.CHIAMA, Paura.reagisce(chi(40, "ONESTO")));
		assertEquals(Reazione.CHIAMA, Paura.reagisce(chi(40)));
		assertEquals(Reazione.SI_SCOSTA, Paura.reagisce(chi(40, "OPPORTUNISTA")));
		assertEquals(Reazione.PORTA_VIA, Paura.reagisce(new Chi(34, false, false, false, true, List.of("PAUROSO"), 0)), "first the child");
		assertEquals(Reazione.CHIUDE, Paura.reagisce(new Chi(50, false, false, true, false, List.of("ONESTO"), 0)));
		assertEquals(Reazione.INTERVIENE, Paura.reagisce(new Chi(35, false, true, false, false, List.of("PAUROSO"), 0)), "an officer does not run");
		// who belongs to an organisation never calls anybody: neither do children, nor who minds their own business, nor a dear friend
		int n = 0;
		for (int bits = 0; bits < 16; bits++) {
			for (String trait : List.of("ONESTO", "PAUROSO", "OPPORTUNISTA", "PETTEGOLO", "DIFFIDENTE", "CURIOSO", "GENEROSO")) {
				for (int age : new int[] {8, 30, 75}) {
					for (int fond : new int[] {-40, 0, 80}) {
						Chi c = new Chi(age, (bits & 1) != 0, (bits & 2) != 0, (bits & 4) != 0, (bits & 8) != 0, List.of(trait), fond);
						assertNotNull(Paura.reagisce(c));
						boolean calls = Paura.telefona(c);
						assertFalse(calls && (c.organizzazione() || c.anni() < 14 || c.divisa() || fond >= 60), c.toString());
						assertFalse(Paura.reagisce(c) == Reazione.CHIAMA && !calls, c.toString());
						n++;
					}
				}
			}
		}
		assertTrue(n > 900);
		Set<Integer> when = new HashSet<>();
		for (long seed = 0; seed < 500; seed++) {
			int t = Paura.dopo(seed);
			assertTrue(t >= 60 && t <= 160, "from three to eight seconds: " + t);
			when.add(t);
		}
		assertTrue(when.size() > 60, "not all at the same moment");
	}

	@Test
	void theLastNightOfTheYear() {
		assertTrue(Capodanno.notte(27, 23.9) && Capodanno.notte(28, 0.1) && Capodanno.notte(28, 1.9));
		assertFalse(Capodanno.notte(27, 21) || Capodanno.notte(28, 2.1) || Capodanno.notte(26, 23.5) || Capodanno.notte(12, 23.5));
		for (long day = 0; day < CYCLE; day++) {
			assertEquals(day >= 26 || day == 0, Capodanno.avvisi(day), "day " + day);
		}
		assertTrue(Capodanno.DORME >= CYCLE, "until spring at least");
	}

	@Test
	void theDaysOneRemembers() throws Exception {
		// the same dates and places as the cards of the Memoria: who adds one there adds one here
		JsonArray cards = JsonParser.parseString(Files.readString(Path.of("src", "features", "memoria", "client", "resources", "assets", "trapani_mafia", "memoria", "vittime.json"))).getAsJsonObject().getAsJsonArray("entries");
		for (JsonElement e : cards) {
			JsonObject o = e.getAsJsonObject();
			String[] d = o.get("date").getAsString().split("-");
			assertTrue(Ricordi.tutti().stream().anyMatch(r -> r.anno() == Integer.parseInt(d[0]) && r.mese() == Integer.parseInt(d[1]) && r.giorno() == Integer.parseInt(d[2]) && r.luogo().equals(o.get("place").getAsString())), o.get("date") + " " + o.get("place"));
		}
		int shut = 0;
		for (long day = CYCLE; day < CYCLE * 2; day++) {
			boolean closed = Ricordi.chiuso(day);
			shut += closed ? 1 : 0;
			assertEquals(closed, Ricordi.di(day).stream().anyMatch(Ricordi.Ricordo::chiude));
			if (Ricordi.di(day).isEmpty()) {
				assertNull(Ricordi.pagina(day));
			}
			if (!closed) {
				continue;
			}
			for (double h = 0; h < 24; h += 0.25) {
				assertFalse(Uffici.sezione(day, h) || Uffici.piattelli(day, h) || Uffici.gara(day, h) || Uffici.corso(day, h), "day " + day + " at " + h);
				for (Armerie.Bottega b : Armerie.TUTTE) {
					assertFalse(Armerie.aperta(b.x() * 31 + b.z(), day, h), b.nome());
				}
			}
			assertFalse(Calendario.giornata(day, false).si(), "nobody hunts either");
			assertNull(Uscite.mattina(day));
			assertNull(Uscite.battuta(day));
		}
		assertTrue(Ricordi.chiuso(CityCalendar.MEMORIA_DAY), "the twenty-first of March");
		assertTrue(shut >= 4 && shut <= 6, shut + " days in a year");
		// no names in what the module says about them, in any language
		Set<String> names = new HashSet<>();
		for (JsonElement e : cards) {
			for (String w : e.getAsJsonObject().get("name").getAsString().split("[ ,']+")) {
				if (w.length() > 5 && Ricordi.tutti().stream().noneMatch(r -> r.luogo().toLowerCase(java.util.Locale.ROOT).contains(w.toLowerCase(java.util.Locale.ROOT)))) { // a town may be called like somebody
					names.add(w.toLowerCase(java.util.Locale.ROOT));
				}
			}
		}
		String data = Files.readString(Path.of("src", "features", "armi", "main", "resources", "data", "trapani_mafia", "armi", "ricordi.json")).toLowerCase(java.util.Locale.ROOT);
		for (String language : List.of("it_it", "en_us", "scn_it")) {
			JsonObject said = JsonParser.parseString(Files.readString(Path.of("src", "features", "armi", "main", "lang", language + ".json"))).getAsJsonObject();
			for (String key : said.keySet()) {
				if (key.startsWith("trapani_mafia.armi.ricordi.")) {
					String text = said.get(key).getAsString().toLowerCase(java.util.Locale.ROOT);
					names.forEach(w -> assertFalse(text.contains(w) || data.contains(w), key + ": " + w));
				}
			}
		}
	}

	private static Set<String> scritte(String language) throws Exception {
		return JsonParser.parseString(Files.readString(Path.of("src", "features", "armi", "main", "lang", language + ".json"))).getAsJsonObject().keySet();
	}

	@Test
	void whatOneReads() throws Exception {
		Map<String, Pagina> shown = new LinkedHashMap<>();
		shown.put("ricordo", Ricordi.pagina(CYCLE + 5));
		shown.put("nastro", Ricordi.pagina(CYCLE + 19));
		shown.put("avviso", Capodanno.avviso());
		shown.put("idea", Capodanno.idea("Totò", false));
		shown.put("detto", Capodanno.idea("Totò", true));
		for (String language : List.of("it_it", "en_us", "scn_it")) {
			Set<String> known = scritte(language);
			for (Pagina p : shown.values()) {
				p.voci().forEach(v -> {
					for (var t : List.of(v.testo(), v.valore())) {
						if (t.getContents() instanceof TranslatableContents x && x.getKey().startsWith("trapani_mafia.armi")) {
							assertTrue(known.contains(x.getKey()), language + ": " + x.getKey());
						}
					}
				});
			}
			for (Reazione r : Reazione.values()) {
				for (int k = 0; k < (r == Reazione.INTERVIENE ? 1 : 3); k++) {
					assertTrue(known.contains("trapani_mafia.armi.paura.dice." + r.name().toLowerCase(java.util.Locale.ROOT) + "." + k), r + " " + k);
				}
			}
			for (String key : List.of("paura.in_custodia", "paura.voce", "paura.posi", "paura.posi_come", "paura.grazie", "paura.gia_via", "capodanno.sms.comune", "capodanno.sms.idea", "capodanno.sms.grazie", "capodanno.sparo", "capodanno.idea.boh.dopo", "ricordi.sms", "ricordi.sms.marzo", "ricordi.oggi_no", "ricordi.mittente")) {
				assertTrue(known.contains("trapani_mafia.armi." + key), language + ": " + key);
			}
			assertTrue(known.contains("trapani_mafia.news.special.capodanno_colpi"));
		}
		PagineScritte.scrive("paura", shown);
	}
}
