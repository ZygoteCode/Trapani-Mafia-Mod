package it.trapanimafia.armi;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import it.trapanimafia.armi.Battuta.Esito;
import it.trapanimafia.armi.Battuta.Fase;
import it.trapanimafia.armi.Cane.Modo;
import it.trapanimafia.armi.ChiPuoPortare.Perche;
import it.trapanimafia.armi.Uscite.Meta;
import it.trapanimafia.armi.Uscite.Terreno;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.economy.shop.ShopCatalog;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.realestate.compra.PagineScritte;
import it.trapanimafia.usi.cucina.Ricetta;
import net.minecraft.SharedConstants;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The morning, the bag, the kitchen, the drive in a team and the court that stops everything (phase 29 [AR-25, AR-26, AR-27, AR-43]). */
class MattinaTest {
	private static final long CYCLE = 28;

	@BeforeAll
	static void bootstrap() {
		SharedConstants.tryDetectVersion();
		Bootstrap.bootStrap();
	}

	@AfterEach
	void nobodyHasAppealed() {
		Caccia.sospesa = day -> false;
	}

	// ------------------------------------------------------------------ the bag

	@Test
	void whatIsNotInOrderHasNoName() {
		for (Perche carry : Perche.values()) {
			for (Calendario.Perche calendar : Calendario.Perche.values()) {
				for (int bits = 0; bits < 8; bits++) {
					boolean team = (bits & 1) != 0, inTeam = (bits & 2) != 0, over = (bits & 4) != 0;
					Carniere.Esito how = Carniere.esito(carry, calendar, team, inTeam, over);
					assertEquals(carry == Perche.SI && calendar == Calendario.Perche.SI && (!team || inTeam) && !over, how.bene(), carry + " " + calendar + " " + bits);
				}
			}
		}
		// what may be taken becomes a parcel, or nobody eats it; what may not has none of these words
		Set<String> parcels = new HashSet<>();
		for (String s : Calendario.specie()) {
			String p = Carniere.incarto(s);
			assertTrue(p.isEmpty() || Carniere.INCARTI.contains(p), s);
			parcels.add(p);
		}
		assertEquals(Set.of("", "coniglio_incartato", "penna_incartata", "cinghiale_incartato"), parcels);
		assertFalse(Carniere.INCARTI.contains(Carniere.SENZA_NOME));
	}

	@Test
	void theCardIsFullBeforeTheMorningIs() {
		long day = 5 * CYCLE + 20;
		for (String s : Calendario.specie()) {
			Calendario.Apertura a = Calendario.di(s);
			Tesserino card = Tesserino.BIANCO.segna(day, "tp1");
			int n = 0;
			while (!card.troppi(day, s, a)) {
				card = card.prende(day, s);
				assertTrue(++n <= Calendario.CAPI, s);
			}
			assertEquals(Math.min(a.giorno(), Calendario.CAPI), n, s + ": as many as the calendar says and not one more");
		}
		// and over the season, for those that are counted
		Calendario.Apertura rabbit = Calendario.di("coniglio");
		Tesserino card = Tesserino.BIANCO;
		int all = 0;
		for (long d = 5 * CYCLE + 19; d < 5 * CYCLE + 24; d++) {
			card = card.segna(d, "tp1");
			while (card.di(d) != null && !card.troppi(d, "coniglio", rabbit)) {
				card = card.prende(d, "coniglio");
				all++;
			}
		}
		assertTrue(all <= rabbit.stagione(), all + " rabbits");
	}

	// ------------------------------------------------------------------ the dog

	@Test
	void theDogFindsAndBringsBack() {
		assertEquals(Modo.CERCA, Cane.decide(Modo.CERCA, false, false, false, false, 10));
		assertEquals(Modo.FERMA, Cane.decide(Modo.CERCA, false, false, false, true, 10));
		assertEquals(Modo.CERCA, Cane.decide(Modo.FERMA, false, false, false, false, 10), "it has flown");
		assertEquals(Modo.CERCA, Cane.decide(Modo.CERCA, false, false, false, true, Cane.LONTANO + 1), "too far from who it is with to stop there");
		assertEquals(Modo.VA, Cane.decide(Modo.FERMA, true, false, false, true, 10));
		assertEquals(Modo.VA, Cane.decide(Modo.VA, true, false, true, false, 1));
		assertEquals(Modo.PORTA, Cane.decide(Modo.VA, true, true, false, false, 30));
		assertEquals(Modo.PORTA, Cane.decide(Modo.PORTA, true, true, false, true, 30));
		assertEquals(Modo.CERCA, Cane.decide(Modo.PORTA, true, true, true, false, 1), "at one's feet");
		assertEquals(Modo.CERCA, Cane.decide(Modo.PORTA, false, false, false, false, 30), "somebody has taken it");
		for (int bits = 0; bits < 16; bits++) {
			assertEquals(Modo.SEDUTO, Cane.decide(Modo.SEDUTO, (bits & 1) != 0, (bits & 2) != 0, (bits & 4) != 0, (bits & 8) != 0, 5), "told to sit, it sits");
		}
	}

	// ------------------------------------------------------------------ the mornings

	@Test
	void theFriendsGoWhereOneMay() {
		Set<String> towns = new HashSet<>();
		int mornings = 0;
		for (long day = 0; day < CYCLE * 12; day++) {
			Meta m = Uscite.mattina(day);
			if (m != null) {
				mornings++;
				towns.add(m.id());
				assertEquals(Calendario.Perche.SI, Calendario.giornata(day, false), "day " + day);
				assertNull(Uscite.battuta(day), "one thing a day");
			}
		}
		assertEquals(Uscite.mete().size(), towns.size(), "sooner or later every town: " + towns);
		assertTrue(mornings >= 36, mornings + " mornings in twelve years");
		StringBuilder said = new StringBuilder();
		for (Meta m : Uscite.mete()) {
			Zone.Dove post = Zone.di(m.postaX(), m.postaZ());
			assertTrue(post.libera(), m.id() + ": the place is " + post.che());
			assertNotNull(Habitat.di(m.postaX(), m.postaZ()), m.id());
			assertFalse(post.ambito().chiuso() || post.ambito().soloResidenti(), m.id());
			double way = Math.hypot(m.barX() - m.postaX(), m.barZ() - m.postaZ());
			assertTrue(way > 130 && way < 560, m.id() + ": " + way + " steps in the dark");
			List<int[]> bar = Largo.di(m.barX(), m.barZ(), 4, 26, (x, y, z) -> true);
			assertEquals(4, bar.size(), m.id() + ": room for three and for who plays");
			for (int[] a : bar) {
				assertTrue(Math.hypot(a[0] - m.barX(), a[2] - m.barZ()) < 34 && a[3] >= 0 && a[3] < 4, m.id());
				for (int[] b : bar) {
					assertTrue(a == b || Math.hypot(a[0] - b[0], a[2] - b[2]) >= 1.9, m.id());
				}
			}
			List<int[]> out = Mattina.intorno(m);
			assertEquals(3, out.size(), m.id() + ": where each of the three waits");
			for (int[] a : out) {
				assertTrue(Zone.di(a[0], a[2]).libera() && Math.hypot(a[0] - m.postaX(), a[2] - m.postaZ()) >= 60, m.id());
				for (int[] b : out) {
					assertTrue(a == b || Math.hypot(a[0] - b[0], a[2] - b[2]) >= 60, m.id() + ": they are too near each other");
				}
			}
			said.append(m.id()).append(": bar ").append(bar.getFirst()[0]).append(',').append(bar.getFirst()[2]).append(", ").append(Math.round(way)).append(" passi, ").append(Habitat.di(m.postaX(), m.postaZ())).append('\n');
		}
		System.out.println(said);
	}

	@Test
	void anInvitationDoesNotWaitForEver() {
		Uscita u = Uscita.NESSUNA.fase(40, Uscita.Fase.INVITO);
		assertEquals(Uscita.Fase.INVITO, u.passa(39, 21));
		assertEquals(Uscita.Fase.NO, u.passa(39, 22.5));
		assertEquals(Uscita.Fase.NO, u.passa(40, 5));
		u = u.fase(40, Uscita.Fase.VIENE);
		assertEquals(Uscita.Fase.VIENE, u.passa(40, 5));
		assertEquals(Uscita.Fase.NO, u.passa(40, 9), "they have gone without one");
		u = u.fase(40, Uscita.Fase.CAMPAGNA);
		assertEquals(Uscita.Fase.CAMPAGNA, u.passa(40, 11.9));
		assertEquals(Uscita.Fase.FINITA, u.passa(40, 12));
		assertEquals(Uscita.Fase.FINITA, u.passa(41, 3));
		for (int k = 0; k < Uscita.CUCCIOLO; k++) {
			assertTrue(u.mattine() < Uscita.CUCCIOLO);
			u = u.finita();
		}
		assertEquals(Uscita.CUCCIOLO, u.mattine());
		u = u.cane("Lampu").iscritto(45).firma();
		assertEquals(u, Uscita.CODEC.parse(JsonOps.INSTANCE, Uscita.CODEC.encodeStart(JsonOps.INSTANCE, u).getOrThrow()).getOrThrow());
		assertEquals(Uscita.NESSUNA, Uscita.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString("{}")).getOrThrow());
	}

	@Test
	void oneHearsTheOthersAtDawn() {
		long sunday = 6 * CYCLE + 20;
		int people = 0, squares = 0;
		for (int cx = 50; cx < 70; cx++) {
			for (int cz = 0; cz < 12; cz++) {
				Altri.Posta o = Altri.posta(cx, cz, sunday, (x, z) -> Zone.di(x, z).libera());
				squares++;
				if (o != null) {
					people++;
					assertTrue(Zone.di(o.x(), o.z()).libera() && o.quanti() >= 1 && o.quanti() <= 2);
				}
			}
		}
		assertTrue(people > squares / 6 && people < squares / 1.8, people + " of " + squares);
		int[] heard = new int[3];
		for (long s = 0; s < 50 * 200; s++) { // two hundred hours of the game, at three times of the day
			heard[0] += Altri.spara(7, s, 0.5, 9);
			heard[1] += Altri.spara(7, s, 3, 7);
			heard[2] += Altri.spara(7, s, 6.5, 4);
		}
		assertTrue(heard[0] > 200 && heard[0] < 700, "at dawn, in an hour, now and then: " + heard[0] / 200.0);
		assertTrue(heard[1] < heard[0] / 2 && heard[1] > 40, "later on, less: " + heard[1] / 200.0);
		assertEquals(0, heard[2], "at noon everybody is at table");
		assertEquals(0, Altri.spara(7, 32, -0.8, 12), "in the dark, nobody");
	}

	// ------------------------------------------------------------------ the kitchen

	@Test
	void itIsEatenOrGivenAndNeverSold() throws Exception {
		boolean[] on = {true};
		int before = Ricetta.all().size();
		Ricetta.aggiungi("cacciagione", () -> on[0]);
		List<Ricetta> more = Ricetta.all().subList(before, Ricetta.all().size());
		assertEquals(3, more.size());
		assertEquals(Tavola.PIATTI.keySet(), new java.util.LinkedHashSet<>(more.stream().map(r -> r.gives().substring(14)).toList()));
		Set<String> sold = ShopCatalog.everything(), wild = new HashSet<>();
		Carniere.INCARTI.forEach(p -> wild.add("trapani_mafia:" + p));
		for (Ricetta r : more) {
			assertEquals("fornelli", r.station());
			assertEquals(1, r.needs().stream().filter(n -> n.things().stream().anyMatch(wild::contains)).count(), r.id() + " takes one parcel");
			for (Ricetta.Serve need : r.needs()) {
				assertTrue(need.things().stream().allMatch(t -> wild.contains(t) || sold.contains(t)), r.id() + ": " + need.things());
				assertFalse(need.things().stream().anyMatch(t -> t.endsWith(Carniere.SENZA_NOME)), "a bundle with no name enters no kitchen");
			}
		}
		on[0] = false;
		assertEquals(before, Ricetta.all().size(), "with the hunting off nobody has ever heard of them");
		// no shop, no stall, no list of any data file knows them but the recipes and the presents
		List<String> never = new ArrayList<>(Carniere.INCARTI);
		never.addAll(Tavola.PIATTI.keySet());
		never.add(Carniere.SENZA_NOME);
		for (String thing : never) {
			assertFalse(sold.contains("trapani_mafia:" + thing), thing + " is for sale");
		}
		try (var files = Files.walk(Path.of("src", "features"))) {
			for (Path f : files.filter(p -> p.toString().endsWith(".json") && p.toString().contains("data" + java.io.File.separator) && !p.endsWith("cacciagione.json") && p.toFile().length() < 3_000_000).toList()) {
				String text = Files.readString(f);
				for (String thing : never) {
					assertFalse(text.contains("trapani_mafia:" + thing), f + " has " + thing);
				}
			}
		}
	}

	// ------------------------------------------------------------------ the drive

	@Test
	void theDriveKeepsEverybodyWhereTheyAre() {
		StringBuilder said = new StringBuilder();
		for (Terreno t : Uscite.terreni()) {
			assertEquals(Fauna.Stato.SQUADRA, Fauna.di(t.specie()).stato());
			long day = 4 * CYCLE + t.giorno();
			assertEquals(t, Uscite.battuta(day));
			Zone.Dove middle = Zone.di(t.x(), t.z());
			assertEquals(Calendario.Perche.SI, Calendario.consentito(t.specie(), middle.ambito(), day, 8, false), t.id());
			for (int post = -Battuta.POSTE / 2; post <= Battuta.POSTE / 2; post++) {
				int[] at = Battuta.dove(t, post);
				assertTrue(Zone.di(at[0], at[1]).libera(), t.id() + ", post " + post + ": " + Zone.di(at[0], at[1]).che());
				// nothing with a roof where one looks, as far as the law wants
				for (double a = -Battuta.SETTORE; a <= Battuta.SETTORE; a += 19) {
					for (int r = 30; r <= Calendario.VERSO_CASE; r += 30) {
						double u = post * Battuta.PASSO + r * Math.sin(Math.toRadians(a)), v = r * Math.cos(Math.toRadians(a));
						assertTrue(Zone.casa(t.px(u, v), t.pz(u, v), 24) > 14, t.id() + ", post " + post + " looks at a house");
					}
				}
				// the ribbons stand on the edges of the arc, the neighbours far outside it
				for (int[] r : Battuta.nastri(t, post)) {
					assertTrue(Math.hypot(r[0] - at[0], r[1] - at[1]) > 5.4 && Math.hypot(r[0] - at[0], r[1] - at[1]) < 8.6);
				}
				assertTrue(Battuta.settore(t, -t.uz(), t.ux()), "straight ahead");
				for (int other = -Battuta.POSTE / 2; other <= Battuta.POSTE / 2; other++) {
					if (other != post) {
						int[] there = Battuta.dove(t, other);
						assertFalse(Battuta.settore(t, there[0] - at[0], there[1] - at[1]), "one never looks at a neighbour");
						assertTrue(Math.hypot(there[0] - at[0], there[1] - at[1]) >= 46);
					}
				}
				assertFalse(Battuta.settore(t, t.px(0, -18) - at[0], t.pz(0, -18) - at[1]), "nor at the leader");
			}
			said.append(t.id()).append(' ').append(t.specie()).append(": ").append(middle.ambito().id()).append('\n');
		}
		System.out.println(said);
	}

	@Test
	void sixPeopleAtLeastAndNobodyBeforeTheHorn() {
		for (long day = 0; day < 400; day++) {
			int n = Battuta.iscritti(day) + 1;
			assertTrue(n >= Battuta.MINIMO && n <= Battuta.MASSIMO && n >= Battuta.POSTE, "day " + day + ": " + n);
			UUID who = new UUID(day * 31, day * 977);
			int post = Battuta.posta(who, day);
			assertTrue(post != 0 && Math.abs(post) <= 2);
			List<Battuta.Corsa> runs = Battuta.corse(day, post, true);
			assertEquals(3, runs.size());
			int near = 0;
			for (Battuta.Corsa c : runs) {
				assertTrue(c.ora() > Battuta.INIZIO && c.ora() + 0.4 < Battuta.FINE);
				double at = c.a() / Battuta.PASSO - Math.floor(c.a() / Battuta.PASSO);
				assertTrue(at > 0.3 && at < 0.7, "between two posts and not over one: " + at);
				near += Math.abs(c.a() - post * Battuta.PASSO) < Battuta.PASSO ? 1 : 0;
			}
			assertTrue(near >= 2, "most of it comes by who plays");
		}
		assertEquals(Fase.PRIMA, Battuta.fase(4));
		assertEquals(Fase.RITROVO, Battuta.fase(5.5));
		assertEquals(Fase.SCHIERATI, Battuta.fase(6.8));
		assertEquals(Fase.BRACCATA, Battuta.fase(8));
		assertEquals(Fase.SALUTI, Battuta.fase(9.5));
		assertEquals(Fase.FINITA, Battuta.fase(12));
		for (Fase f : Fase.values()) {
			for (int bits = 0; bits < 4; bits++) {
				assertEquals(f == Fase.BRACCATA && bits == 3 ? Esito.BENE : Esito.VIA, Battuta.sparo(f, (bits & 1) != 0, (bits & 2) != 0));
			}
			assertEquals(Esito.BENE, Battuta.posto(f, 2, 0));
			assertEquals(f == Fase.BRACCATA ? Esito.RICHIAMO : Esito.BENE, Battuta.posto(f, 20, 3));
			assertEquals(f == Fase.BRACCATA ? Esito.VIA : Esito.BENE, Battuta.posto(f, 20, 15));
		}
		assertEquals(0, Battuta.parte(0));
		assertTrue(Battuta.parte(1) == 1 && Battuta.parte(5) == 2);
		// who is sent home is out until the season is over, and not a day more
		long day = 7 * CYCLE + 24;
		Uscita out = Uscita.NESSUNA.iscritto(day).firma().esclusa(Tesserino.stagione(day));
		assertTrue(out.fuoriGioco(day + 3) && out.iscritto() < 0);
		assertTrue(out.fuoriGioco(8 * CYCLE), "January is still that season");
		assertFalse(out.fuoriGioco(8 * CYCLE + 19));
	}

	// ------------------------------------------------------------------ the court

	@Test
	void aCourtStopsItTwoYearsOutOfFive() {
		int stopped = 0, days = 0;
		for (long c = 0; c < 400; c++) {
			long[] s = Sospensione.di(c);
			if (s == null) {
				continue;
			}
			stopped++;
			assertTrue(s[1] > s[0] && s[1] - s[0] <= 2, "some weeks: two or three days of the game");
			for (long d = s[0]; d <= s[1]; d++) {
				days++;
				assertTrue(Calendario.stagione(d) && CityCalendar.cycleDay(d) > Calendario.DAL && CityCalendar.cycleDay(d) < 27);
				assertTrue(Sospensione.sospesa(d));
				assertEquals(Calendario.Perche.SOSPESA, Calendario.giornata(d, Sospensione.sospesa(d)));
			}
			assertFalse(Sospensione.sospesa(s[0] - 1) || Sospensione.sospesa(s[1] + 1));
			assertEquals("trapani_mafia.news.special.caccia_sospesa", Sospensione.notizia(s[0]));
			assertEquals("trapani_mafia.news.special.caccia_riaperta", Sospensione.notizia(s[1] + 1));
			assertNull(Sospensione.notizia(s[0] - 1));
		}
		assertTrue(stopped > 120 && stopped < 200, stopped + " in 400 years, " + days + " days");
		// while it is stopped nobody goes anywhere
		Caccia.sospesa = Sospensione::sospesa;
		for (long day = 0; day < CYCLE * 60; day++) {
			if (Sospensione.sospesa(day)) {
				assertNull(Uscite.mattina(day));
				assertNull(Uscite.battuta(day));
				assertNotEquals(day, Uscite.prossima(day));
			}
		}
	}

	// ------------------------------------------------------------------ what one reads

	private static Set<String> scritte(String language) throws Exception {
		Set<String> out = new HashSet<>();
		for (String feature : List.of("armi", "phone", "core")) {
			out.addAll(JsonParser.parseString(Files.readString(Path.of("src", "features", feature, "main", "lang", language + ".json"))).getAsJsonObject().keySet());
		}
		return out;
	}

	@Test
	void thePagesAsOneSeesThem() throws Exception {
		long day = 9 * CYCLE + 20;
		Meta m = Uscite.mattina(day);
		Tesserino card = Tesserino.BIANCO.segna(day, "tp1").prende(day, "tordo").prende(day, "tordo").prende(day, "coniglio");
		Uscita u = Uscita.NESSUNA.fase(day, Uscita.Fase.INVITO);
		Terreno t = Uscite.terreni().get(1);
		long on = 9 * CYCLE + t.giorno();
		Map<String, Pagina> shown = new LinkedHashMap<>();
		shown.put("invito", PaginaUscite.mattina(u, null, m, "", card, day - 1, 18));
		shown.put("viene", PaginaUscite.mattina(u.fase(day, Uscita.Fase.VIENE), m, null, "", card, day, 4.6));
		shown.put("caffe", PaginaUscite.caffe(m, false, ""));
		shown.put("campagna", PaginaUscite.mattina(u.fase(day, Uscita.Fase.CAMPAGNA), m, null, "", card, day, 8));
		shown.put("fine", PaginaUscite.mattina(u.finita().finita().finita(), m, null, "", card, day, 12.5));
		shown.put("nessuna", PaginaUscite.mattina(Uscita.NESSUNA.cane("Lampu"), null, null, "tesserino", card, day + 1, 12));
		shown.put("pranzo", PaginaUscite.pranzo(Component.literal("Rosalia"), 3));
		shown.put("battuta", PaginaUscite.battuta(Uscita.NESSUNA, t, on, "", 1, on - 1, 17));
		shown.put("iscritto", PaginaUscite.battuta(Uscita.NESSUNA.iscritto(on), t, on, "", 1, on - 1, 18));
		shown.put("escluso", PaginaUscite.battuta(Uscita.NESSUNA, t, on, "escluso", 1, on - 1, 18));
		shown.put("regole", PaginaUscite.regole(1, false));
		for (String language : List.of("it_it", "en_us", "scn_it")) {
			Set<String> known = scritte(language);
			for (Pagina p : shown.values()) {
				assertTrue(p.id().length() <= 32);
				p.voci().forEach(v -> {
					for (var c : List.of(v.testo(), v.valore())) {
						if (c.getContents() instanceof TranslatableContents x && x.getKey().startsWith("trapani_mafia.armi")) {
							assertTrue(known.contains(x.getKey()), language + ": " + x.getKey());
						}
					}
				});
			}
			// what is put together from pieces in the code
			for (String key : List.of("uscite.sms.invito", "uscite.sms.sotto_casa", "uscite.sms.non_venuto", "uscite.sms.fine.bene", "uscite.sms.fine.niente", "uscite.sms.cucciolo", "uscite.sms.mamma", "uscite.manca.licenza", "uscite.manca.tesserino", "uscite.manca.assicurazione",
					"battuta.sms.invito", "battuta.sms.sotto_casa", "battuta.sms.sospesa", "battuta.sms.via", "battuta.sms.non_venuto", "battuta.manca.escluso", "battuta.manca.settimana", "battuta.fine.niente", "battuta.fine.cinghiale", "battuta.fine.volpe",
					"carniere.dentro", "carniere.segnato", "carniere.altrui", "carniere.squadra_dopo", "carniere.non_si_mangia", "caccia.avviso.sospesa", "caccia.avviso.riaperta")) {
				assertTrue(known.contains("trapani_mafia.armi." + key), language + ": " + key);
			}
			for (String why : List.of("prima", "settore", "posta", "lasciata", "carico")) {
				assertTrue(known.contains("trapani_mafia.armi.battuta.via." + why), why);
			}
			for (Carniere.Esito e : Carniere.Esito.values()) {
				assertTrue(e.bene() || known.contains("trapani_mafia.armi.carniere.male." + e.name().toLowerCase(java.util.Locale.ROOT)));
			}
			for (Fase f : Fase.values()) {
				assertTrue(known.contains("trapani_mafia.armi.battuta.capo." + f.name().toLowerCase(java.util.Locale.ROOT)), f.name());
			}
			for (String dog : List.of("altrui", "seduto", "andiamo", "a_casa", "in_paese", "arriva", "nessuno", "ferma", "ecco")) {
				assertTrue(known.contains("trapani_mafia.armi.cane." + dog));
			}
			for (String[] many : new String[][] {{"uscite.campagna.", "6"}, {"uscite.posta.", "4"}, {"uscite.passante.", "3"}, {"uscite.pranzo.finito.", "3"}, {"battuta.vicino.", "3"}}) {
				for (int k = 0; k < Integer.parseInt(many[1]); k++) {
					assertTrue(known.contains("trapani_mafia.armi." + many[0] + k), many[0] + k);
				}
			}
			for (String dish : Tavola.PIATTI.keySet()) {
				assertTrue(known.contains("trapani_mafia.cucina." + dish) && known.contains("item.trapani_mafia." + dish) && known.contains("item.trapani_mafia." + dish + ".lore"), dish);
			}
		}
		PagineScritte.scrive("uscite", shown);
	}
}
