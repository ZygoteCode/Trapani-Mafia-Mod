package it.trapanimafia.armi;

import com.google.gson.JsonParser;
import it.trapanimafia.armi.Classifica.Gara;
import it.trapanimafia.armi.Classifica.Riga;
import it.trapanimafia.armi.FoglioTiro.Colpo;
import it.trapanimafia.armi.Vendita.Esito;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.realestate.compra.PagineScritte;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.gen.OurPlaces;
import it.trapanimafia.world.gen.interior.Trade;
import it.trapanimafia.world.gen.monument.CampoPiattelli;
import it.trapanimafia.world.gen.monument.SezioneTiro;
import it.trapanimafia.world.live.LotLife;
import net.minecraft.SharedConstants;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.Bootstrap;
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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The gunsmiths, the line where one shoots at paper, the clays, the races (phase 29 [AR-12…AR-15]). */
class LuoghiTiroTest {
	private static final long DAY = 28 * 40;

	@BeforeAll
	static void bootstrap() {
		SharedConstants.tryDetectVersion();
		Bootstrap.bootStrap();
	}

	@Test
	void theRingsAreThoseOfTheSheet() {
		for (int lane = 0; lane < SezioneTiro.CORSIE; lane++) {
			double[] c = FoglioTiro.centro(lane);
			double u = c[0], v = SezioneTiro.BANCO_V - 1.2, far = c[1] - v;
			assertEquals(lane, SezioneTiro.corsia(u), "who stands before a bench is in its lane");
			Colpo middle = FoglioTiro.colpo(u, v, 1.62, 0, 1, (FoglioTiro.ALTEZZA - 1.62) / far);
			assertNotNull(middle);
			assertEquals(10, middle.punti());
			assertEquals(lane, middle.corsia());
			int last = 11;
			for (double off = 0; off < 0.6; off += 0.01) { // the farther from the middle the less it is worth
				Colpo k = FoglioTiro.colpo(u, v, 1.62, off / far, 1, (FoglioTiro.ALTEZZA - 1.62) / far);
				assertTrue(k.punti() <= last, "at " + off);
				last = k.punti();
				assertEquals(off, k.x(), 1e-6);
			}
			assertEquals(0, last, "and beyond the paper it is worth nothing");
			if (lane > 0) { // turned towards the next lane it is that sheet, and it is told
				Colpo other = FoglioTiro.colpo(u, v, 1.62, -(double) SezioneTiro.CORSIA_PASSO / far, 1, (FoglioTiro.ALTEZZA - 1.62) / far);
				assertEquals(lane - 1, other.corsia());
				assertEquals(10, other.punti());
			}
		}
		assertNull(FoglioTiro.colpo(0, 46, 1.62, 1, 0, 0), "along the line there is no sheet");
		assertNull(FoglioTiro.colpo(0, 46, 1.62, 0, -1, 0), "nor behind");
		for (Catalogo.Arma a : Catalogo.tutte()) {
			if (a.dove().contains(Catalogo.Dove.POLIGONO)) {
				assertTrue(a.raggio() > SezioneTiro.SAGOMA_V - SezioneTiro.BANCO_V + 2, a.id() + " gets there");
			}
		}
	}

	@Test
	void aClayCanBeHitAndNeverComesBack() {
		double reach = Catalogo.arma("fucile_caccia").raggio();
		Set<Integer> machines = new HashSet<>();
		int least = 999;
		for (long series = 1; series < 200; series++) {
			for (int n = 0; n < Volo.PIATTELLI; n++) {
				Volo.Lancio l = Volo.lancio(series, n);
				machines.add(l.macchina());
				assertEquals(l, Volo.lancio(series, n), "the same on every screen");
				double plate = CampoPiattelli.PEDANE_U[Volo.pedana(n)], high = 0;
				int within = 0, down = Volo.cade(l);
				for (int t = 0; t <= down; t++) {
					double[] at = Volo.punto(l, t);
					assertTrue(at[2] >= CampoPiattelli.MACCHINE_V, "it never flies towards who shoots");
					high = Math.max(high, at[1]);
					double far = Math.sqrt(Math.pow(at[0] - plate, 2) + Math.pow(at[1] - 1.6, 2) + Math.pow(at[2] - CampoPiattelli.PEDANE_V, 2));
					within += far < reach && at[1] > 1.9 ? 1 : 0;
				}
				least = Math.min(least, within);
				assertTrue(high > 2.6 && high < 14, "as high as " + high);
				assertTrue(down > 24 && down < Volo.DURA, "in the air for " + down);
				assertTrue(Volo.attesa(series, n) >= 7 && Volo.attesa(series, n) < 27);
			}
		}
		assertEquals(3, machines.size());
		assertTrue(least >= 14, "there is time to take aim: " + least + " ticks at the worst");
		int[] by = new int[Volo.PEDANE];
		for (int n = 0; n < Volo.PIATTELLI; n++) {
			by[Volo.pedana(n)]++;
		}
		for (int n : by) {
			assertEquals(Volo.PER_PEDANA, n);
		}
	}

	@Test
	void theRacesAreForEsteem() {
		List<String> members = List.of("A", "B", "C", "D", "E", "F", "G", "H", "I");
		int first = 0;
		for (long d = DAY; d < DAY + 200; d++) {
			for (Gara g : Gara.values()) {
				List<Riga> all = Classifica.di(g, d, members, List.of(new Riga("Chi gioca", g.massimo, true)));
				assertEquals(10, all.size());
				assertEquals(1, Classifica.posto(all, "Chi gioca"), "nobody does better than all of them");
				for (int k = 1; k < all.size(); k++) {
					assertTrue(all.get(k).punti() <= all.get(k - 1).punti() && all.get(k).punti() >= 0);
				}
				List<Riga> fair = Classifica.di(g, d, members, List.of(new Riga("Chi gioca", (int) (g.massimo * 0.88), true)));
				first += Classifica.posto(fair, "Chi gioca") == 1 ? 1 : 0;
			}
		}
		assertTrue(first > 20 && first < 300, "a good day wins now and then: " + first + " of 400");
		assertEquals(0, Classifica.posto(Classifica.di(Gara.CARTA, DAY, members, List.of()), "Chi gioca"));
		assertEquals(1, Classifica.categoria(22));
		assertEquals(2, Classifica.categoria(15));
		assertEquals(3, Classifica.categoria(4));
		int paper = 0, clays = 0;
		for (long d = DAY; d < DAY + 28; d++) {
			paper += Uffici.gara(d) ? 1 : 0;
			clays += Uffici.garaPiattelli(d) ? 1 : 0;
			for (double h = 0; h < 24; h += 0.5) {
				assertFalse(Uffici.gara(d, h) && Uffici.sezione(d, h), "one thing at a time in the section");
				assertFalse(Uffici.garaPiattelli(d, h) && !Uffici.piattelli(d, h));
			}
		}
		assertTrue(paper >= 2 && paper <= 4 && clays >= 1 && clays <= 2, paper + " " + clays);
	}

	@Test
	void theGunsmithLooksAtThePapersFirst() {
		Catalogo.Arma hunting = Catalogo.arma("fucile_caccia"), pistol = Catalogo.arma("pistola_tiro");
		Documenti none = Documenti.NIENTE, hunter = none.rilascia(Documento.PORTO_CACCIA, DAY), sport = none.rilascia(Documento.PORTO_SPORTIVO, DAY), once = none.rilascia(Documento.NULLA_OSTA, DAY);
		assertEquals(Esito.SENZA_LICENZA, Vendita.arma(none, hunting, DAY));
		assertEquals(Esito.SI, Vendita.arma(hunter, hunting, DAY));
		assertEquals(Esito.SENZA_LICENZA, Vendita.arma(hunter, pistol, DAY), "the licence of who hunts is not for that");
		assertEquals(Esito.SI, Vendita.arma(sport, pistol, DAY));
		assertEquals(Esito.SI, Vendita.arma(once, pistol, DAY));
		assertEquals(Documento.NULLA_OSTA, Vendita.con(once, pistol, DAY));
		assertEquals(Documento.PORTO_SPORTIVO, Vendita.con(once.rilascia(Documento.PORTO_SPORTIVO, DAY), pistol, DAY), "the permit is kept when the licence is enough");
		assertEquals(Esito.SENZA_LICENZA, Vendita.arma(once, hunting, DAY));
		assertEquals(Esito.SOSPESA, Vendita.arma(hunter.sospendi(DAY + 5), hunting, DAY));
		assertEquals(Esito.DIVIETO, Vendita.arma(sport.revoca(DAY + 90).rilascia(Documento.NULLA_OSTA, DAY), pistol, DAY));
		Documenti late = sport.prende(5, "pistola_tiro", DAY - 6, "");
		assertEquals(Esito.DA_DENUNCIARE, Vendita.arma(late, pistol, DAY));
		assertEquals(Esito.SI, Vendita.arma(late.denuncia(DAY), pistol, DAY));
		Documenti full = sport;
		for (int k = 0; k < Vendita.TETTO_ARMI; k++) {
			full = full.prende(200 + k, "pistola_tiro", DAY, "").denuncia(DAY);
		}
		assertEquals(Esito.TROPPE, Vendita.arma(full, pistol, DAY));
		int most = Catalogo.scatola("scatola_caccia").tetto();
		assertEquals(Esito.SI, Vendita.scatola(hunter, "scatola_caccia", most - 1, DAY));
		assertEquals(Esito.TETTO, Vendita.scatola(hunter, "scatola_caccia", most, DAY));
		assertEquals(Esito.SENZA_LICENZA, Vendita.scatola(once, "scatola_tiro", 0, DAY), "the permit is for one thing and not for what goes in it");
	}

	@Test
	void theRegisterSaysWhatWasSold() {
		Vendita.Registro book = Vendita.Registro.VUOTO;
		Set<Integer> numbers = new HashSet<>();
		for (int k = 0; k < 500; k++) {
			boolean gun = k % 3 == 0;
			int number = gun ? book.prossima() : 0;
			assertTrue(!gun || numbers.add(number), "no number twice");
			assertTrue(!gun || number > Linea.DELLA_SEZIONE, "and none of those of the section");
			book = book.scrive(new Vendita.Riga(DAY + k, k % 2 == 0 ? "a" : "b", gun ? "pistola_tiro" : "scatola_tiro", number, gun ? 1 : 25, "N" + k, ""));
		}
		assertTrue(book.righe().size() <= 400);
		assertEquals(9, book.di("a", 9).size());
		assertEquals(DAY + 498, book.di("a", 9).getFirst().giorno(), "the last one first");
		var json = Vendita.Registro.CODEC.encodeStart(com.mojang.serialization.JsonOps.INSTANCE, book).getOrThrow();
		assertEquals(book, Vendita.Registro.CODEC.parse(com.mojang.serialization.JsonOps.INSTANCE, json).getOrThrow());
	}

	@Test
	void threeShopsWithTheirHoursAndADayForWhoCounts() {
		assertEquals(3, Armerie.TUTTE.size());
		assertEquals(List.of("quattro_canneti", "ginepro", "mandorlaia"), Armerie.TUTTE.stream().map(Armerie.Bottega::id).toList());
		for (Armerie.Bottega b : Armerie.TUTTE) {
			CityRepository.Loaded l = CityRepository.at(b.x(), b.z());
			OurPlaces.Place at = OurPlaces.all(l.data(), l.index()).stream().filter(p -> p.trade() == Trade.ARMERIA).findFirst().orElseThrow();
			assertEquals(b.nome(), at.name());
			assertTrue(Math.hypot(at.doorX() - b.x(), at.doorZ() - b.z()) < 120);
			int door = Armerie.porta(at), counted = 0;
			for (long d = DAY; d < DAY + 56; d++) {
				counted += Armerie.controllo(door, d) ? 1 : 0;
				if (CityCalendar.weekday(d) == 6) {
					assertFalse(Armerie.aperta(door, d, 10), "shut on Sundays");
				} else if (!Armerie.controllo(door, d) && !CityCalendar.holiday(d) && !Ricordi.chiuso(d)) {
					assertTrue(Armerie.aperta(door, d, 10) && Armerie.aperta(door, d, 17) && !Armerie.aperta(door, d, 14) && !Armerie.aperta(door, d, 20));
				}
			}
			assertEquals(1, counted, "once every two cycles");
		}
		assertEquals(4, LotLife.ORE_ARMERIA.length);
	}

	@Test
	void whoShootsHasHadEnoughWarnings() {
		Quaderno q = Quaderno.BIANCO.foglio("carabina_tiro", 62).foglio("carabina_tiro", 55).foglio("pistola_tiro", 40).piattelli(13).gara(true).gara(false);
		assertEquals(62, q.migliore("carabina_tiro"));
		assertEquals(3, q.fogli());
		assertEquals(13, q.migliore("piattelli"));
		assertEquals(2, q.gare());
		assertEquals(1, q.podi());
		assertEquals(DAY, q.fuori(DAY).fuori());
		assertEquals(1, q.fuori(DAY).note());
		var json = Quaderno.CODEC.encodeStart(com.mojang.serialization.JsonOps.INSTANCE, q.fuori(DAY)).getOrThrow();
		assertEquals(q.fuori(DAY), Quaderno.CODEC.parse(com.mojang.serialization.JsonOps.INSTANCE, json).getOrThrow());
	}

	@Test
	void nobodyStandsWhereSomebodyElseDoes() {
		for (long d = DAY; d < DAY + 28; d++) {
			for (double h = 8; h < 22; h += 0.5) {
				Set<String> at = new HashSet<>(), parts = new HashSet<>();
				for (Sezione.Posto p : Sezione.gente(d, h, true)) {
					assertTrue(at.add(p.u() + "," + p.v()), "day " + d + " at " + h + ": two at " + p.u() + "," + p.v());
					assertTrue(parts.add(p.parte()), p.parte() + " twice");
				}
				at.clear();
				for (Ventobasso.Posto p : Ventobasso.gente(d, h)) {
					assertTrue(at.add(p.u() + "," + p.v()), "at the club, day " + d + " at " + h + ": two at " + p.u() + "," + p.v());
					assertTrue(parts.add("c" + p.parte()));
				}
			}
		}
	}

	private static Set<String> scritte(String language) throws Exception {
		Set<String> out = new HashSet<>();
		for (String feature : List.of("armi", "usi", "phone", "personaggi")) {
			out.addAll(JsonParser.parseString(Files.readString(Path.of("src", "features", feature, "main", "lang", language + ".json"))).getAsJsonObject().keySet());
		}
		return out;
	}

	@Test
	void theSheetsAsOneSeesThem() throws Exception {
		Documenti d = Documenti.NIENTE.rilascia(Documento.PORTO_CACCIA, DAY).rilascia(Documento.TESSERA, DAY).rilascia(Documento.MANEGGIO, DAY);
		Quaderno q = Quaderno.BIANCO.foglio("carabina_tiro", 84).foglio("carabina_tiro", 71).piattelli(17).gara(true).fuori(DAY - 9);
		List<Colpo> shots = new ArrayList<>();
		for (int k = 0; k < 10; k++) {
			double a = k * 2.3, r = 0.05 + 0.028 * k;
			double x = Math.cos(a) * r, y = Math.sin(a) * r;
			shots.add(new Colpo(2, x, y, FoglioTiro.vale(x, y)));
		}
		List<Integer> hits = new ArrayList<>();
		for (int k = 0; k < 25; k++) {
			hits.add(k * 7 % 5 == 0 ? 0 : k % 6 == 5 ? 0 : 1);
		}
		List<Riga> race = Classifica.di(Gara.CARTA, DAY, List.of("Rosa Culcasi", "Vito Barraco", "Anna Todaro", "Nino Scuderi", "Pina Ferro", "Luca Poma", "Sara Alàimo", "Piero Cusenza", "Marta Sugamele"), List.of(new Riga("Falco", 86, true)));
		Map<String, Pagina> shown = new LinkedHashMap<>();
		shown.put("armeria", PaginaLuoghi.armeria("Armeria Quattro Canneti", d, DAY, box -> 4));
		shown.put("registro", PaginaLuoghi.registro("Armeria Quattro Canneti", List.of(new Vendita.Riga(DAY, "a", "fucile_caccia", 130_130, 1, "Falco", ""), new Vendita.Riga(DAY - 1, "a", "scatola_caccia", 0, 10, "Altri", ""), new Vendita.Riga(DAY - 4, "a", "carabina_tiro", 130_117, 1, "Altri", "")), "Falco", DAY));
		shown.put("linea", PaginaLuoghi.linea(d, q, DAY, false));
		shown.put("foglio", PaginaLuoghi.foglio(shots, "carabina_tiro", q));
		shown.put("ventobasso", PaginaLuoghi.ventobasso(d, q, DAY, false));
		shown.put("serie", PaginaLuoghi.serie(hits, q));
		shown.put("classifica", PaginaLuoghi.classifica(Gara.CARTA, DAY - 1, false, race, "Falco", q));
		shown.put("iscrizione", PaginaLuoghi.iscrizione(Gara.CARTA, d, DAY, true, false, false));
		shown.put("quaderno", PaginaLuoghi.quaderno(q));
		for (String language : List.of("it_it", "en_us", "scn_it")) {
			Set<String> known = scritte(language);
			for (Pagina p : shown.values()) {
				assertTrue(p.id().length() <= 32, p.id());
				p.voci().forEach(v -> {
					for (var c : List.of(v.testo(), v.valore())) {
						if (c.getContents() instanceof TranslatableContents t && t.getKey().startsWith("trapani_mafia.armi")) {
							assertTrue(known.contains(t.getKey()), language + ": " + t.getKey());
						}
					}
				});
			}
		}
		PagineScritte.scrive("luoghi_armi", shown);
	}
}
