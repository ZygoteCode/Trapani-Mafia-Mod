package it.trapanimafia.armi;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import it.trapanimafia.armi.ChiPuoPortare.Luogo;
import it.trapanimafia.armi.ChiPuoPortare.Perche;
import it.trapanimafia.armi.Controllo.Trovato;
import it.trapanimafia.armi.Controllo.Vista;
import it.trapanimafia.armi.Custodia.Chiuso;
import it.trapanimafia.armi.Custodia.Dove;
import it.trapanimafia.armi.Custodia.Notte;
import it.trapanimafia.armi.Custodia.Riposta;
import it.trapanimafia.armi.Nonno.Lascito;
import it.trapanimafia.armi.Nonno.Stato;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.justice.CrimeKind;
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
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Where one keeps things, the look of an officer, the grandfather's gun, the loan one says no to (phase 29 [AR-17…AR-21]). */
class CustodiaTest {
	private static final long DAY = 28 * 40;

	@BeforeAll
	static void bootstrap() {
		SharedConstants.tryDetectVersion();
		Bootstrap.bootStrap();
	}

	private static Riposta arma(String id, int number) {
		return new Riposta(id, Carica.NUOVA.matricola(number), 0);
	}

	@Test
	void whatIsLeftAboutIsNoticed() {
		for (int n = 0; n < 9; n++) {
			assertEquals(Notte.BENE, Custodia.notte(Dove.ADDOSSO, n, n));
			assertEquals(Notte.BENE, Custodia.notte(Dove.ARMADIETTO, n, n));
		}
		int gone = 0;
		for (Dove where : List.of(Dove.BAULE, Dove.FUORI)) {
			assertEquals(Notte.AVVISO, Custodia.notte(where, 1, 0), "the first night they say so");
			assertEquals(Notte.RICHIAMO, Custodia.notte(where, 2, 0), "the second they say it louder");
			for (int roll = 0; roll < 100; roll++) {
				gone += Custodia.notte(where, 3, roll) == Notte.FURTO ? 1 : 0;
			}
		}
		assertEquals(100, gone, "and from the third on it is gone half of the times");
	}

	@Test
	void whatGoesInWhat() {
		List<Riposta> three = List.of(arma("fucile_caccia", 1), arma("carabina_tiro", 2), arma("pistola_tiro", 3));
		assertTrue(Custodia.entra(Custodia.ARMADIETTO, three.subList(0, 2), three.get(2)));
		assertFalse(Custodia.entra(Custodia.ARMADIETTO, three, arma("fucile_caccia", 4)));
		assertTrue(Custodia.entra(Custodia.ARMADIETTO, three, new Riposta("scatola_caccia", Carica.NUOVA, 10)), "the boxes have their own shelf");
		assertTrue(Custodia.entra(Custodia.CASSAFORTE, List.of(), three.get(2)));
		assertFalse(Custodia.entra(Custodia.CASSAFORTE, List.of(), three.get(0)), "a long one does not go behind a picture");
		Chiuso c = new Chiuso("a", List.of()).con(three.get(0)).con(new Riposta("scatola_caccia", Carica.NUOVA, 7));
		assertTrue(c.ha(1));
		assertFalse(c.ha(7), "a box has no number");
		var json = Chiuso.CODEC.encodeStart(JsonOps.INSTANCE, c).getOrThrow();
		assertEquals(c, Chiuso.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow());
		assertFalse(c.senza(0).ha(1));
	}

	private static Perche sola(List<Trovato> all) {
		assertEquals(1, all.size());
		return all.getFirst().perche();
	}

	@Test
	void theOfficerLooksInTheBoot() {
		Documenti hunter = Documenti.NIENTE.rilascia(Documento.PORTO_CACCIA, DAY - 2).prende(130_100, "fucile_caccia", DAY - 2, "").denuncia(DAY - 1);
		Vista mine = new Vista(130_100, "fucile_caccia", true);
		assertTrue(Controllo.giudica(List.of(mine), hunter, Luogo.STRADA, false, DAY).isEmpty(), "in its case, declared, with a licence");
		assertEquals(Perche.FUORI_CUSTODIA, sola(Controllo.giudica(List.of(new Vista(130_100, "fucile_caccia", false)), hunter, Luogo.STRADA, false, DAY)));
		assertEquals(Perche.NON_TUA, sola(Controllo.giudica(List.of(new Vista(300_001, "fucile_caccia", true)), hunter, Luogo.STRADA, false, DAY)), "somebody has lent it");
		assertEquals(Perche.SENZA_LICENZA, sola(Controllo.giudica(List.of(mine), Documenti.NIENTE, Luogo.STRADA, false, DAY)));
		assertEquals(Perche.LICENZA_SOSPESA, sola(Controllo.giudica(List.of(mine), hunter.sospendi(DAY + 9), Luogo.STRADA, false, DAY)));
		Documenti late = Documenti.NIENTE.rilascia(Documento.PORTO_SPORTIVO, DAY - 9).prende(130_101, "carabina_tiro", DAY - 5, "");
		assertEquals(Perche.NON_DENUNCIATA, sola(Controllo.giudica(List.of(new Vista(130_101, "carabina_tiro", true)), late, Luogo.STRADA, false, DAY)));
		assertEquals(Perche.SENZA_TRASPORTO, sola(Controllo.giudica(List.of(new Vista(130_101, "carabina_tiro", true)), late.denuncia(DAY), Luogo.STRADA, false, DAY)));
		assertTrue(Controllo.giudica(List.of(new Vista(130_101, "carabina_tiro", true)), late.denuncia(DAY).rilascia(Documento.TRASPORTO, DAY), Luogo.STRADA, false, DAY).isEmpty());
		assertTrue(Controllo.giudica(List.of(new Vista(5, "carabina_tiro", true)), Documenti.NIENTE.prende(5, "carabina_tiro", DAY - 1, ""), Luogo.STRADA, false, DAY).isEmpty(), "just bought, on its way home");
	}

	@Test
	void whatFollows() throws Exception {
		String own = Files.readString(Path.of("src/features/armi/main/lang/it_it.json")), justice = Files.readString(Path.of("src/features/justice/main/lang/it_it.json"));
		for (Perche why : Perche.values()) {
			assertTrue(own.contains("\"" + why.key() + "\""), why.key());
			Provvedimenti.Misura m = Provvedimenti.per(why);
			if (m == null) {
				continue;
			}
			assertTrue(m.multa() >= 10_000 && m.multa() <= 100_000, why + " " + m.multa());
			if (m.reato() == null) {
				assertTrue(own.contains("\"trapani_mafia.verbali.nuovo.armi_" + why.name().toLowerCase(java.util.Locale.ROOT) + "\""), "the ticket for " + why);
			} else {
				assertTrue(m.ritira(), "what is a crime is taken away");
				assertTrue(justice.contains("\"" + m.reato().key() + "\""), m.reato().key());
			}
			assertTrue(!m.torna() || m.ritira());
		}
		assertNull(Provvedimenti.per(Perche.SI));
		assertFalse(Provvedimenti.per(Perche.SENZA_LICENZA).torna(), "without a licence it does not come back");
		assertTrue(Provvedimenti.per(Perche.NON_DENUNCIATA).torna());
		assertEquals(3, CrimeKind.PORTO_ABUSIVO.severity());
		assertEquals(3, CrimeKind.CESSIONE_ARMA.severity());
		assertEquals(1, CrimeKind.OMESSA_DENUNCIA.severity());
		assertEquals(1, CrimeKind.OMESSA_CUSTODIA.severity());
	}

	@Test
	void theFileOfTheOffices() {
		Fascicolo f = Fascicolo.VUOTO.notte(7, true).notte(7, true).notte(8, true).notte(8, false).deposita(9, "fucile_caccia", DAY, "non_denunciata", true).decreto(3, DAY + 5, 20_000).rubata(7, "pistola_tiro", DAY).guardato(DAY);
		assertEquals(Map.of(), f.notti(), "what is gone, or is back in its place, is not counted any longer");
		assertNotNull(f.in(9));
		assertTrue(f.cercata(7));
		long found = f.rubate().getFirst().ritrovata();
		assertTrue(found >= DAY + 5 && found <= DAY + 9);
		var json = Fascicolo.CODEC.encodeStart(JsonOps.INSTANCE, f.notte(4, true)).getOrThrow();
		assertEquals(f.notte(4, true), Fascicolo.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow());
		assertFalse(f.deposita(7, "pistola_tiro", DAY + 6, "ritrovata", true).cercata(7), "found again");
		assertNull(f.ritira(9).in(9));
		assertEquals(Long.MAX_VALUE, f.cerca(11, "fucile_caccia", DAY).rubate().getLast().ritrovata());
	}

	@Test
	void theGrandfathersGun() {
		Lascito l = new Lascito(new UUID(1, 2).toString(), "Peppe", false, 200_001, Stato.TROVATO, false, DAY);
		// nobody says anything: they do the right thing by themselves, a little later
		Lascito alone = l;
		Set<Stato> seen = new HashSet<>();
		for (long d = DAY; d < DAY + 30; d++) {
			Stato next = Nonno.passa(alone, d);
			if (next != alone.stato()) {
				alone = alone.in(next, false, d);
				seen.add(next);
				if (next == Stato.DENUNCIATO) {
					assertTrue(d - DAY <= Documenti.DENUNCIA, "within the three days");
				}
			}
		}
		assertEquals(Set.of(Stato.CASERMA, Stato.DENUNCIATO, Stato.ARMERIA), seen);
		// what one may say, and when
		assertEquals(Stato.CASERMA, Nonno.risposta(l, "denuncia", false));
		assertEquals(Stato.NASCOSTO, Nonno.risposta(l, "nascondi", true));
		assertNull(Nonno.risposta(l, "ceduto", true), "not before it has been declared");
		Lascito declared = l.in(Stato.DENUNCIATO, true, DAY + 1);
		assertNull(Nonno.risposta(declared, "ceduto", false), "never to who has no licence");
		assertEquals(Stato.CEDUTO, Nonno.risposta(declared, "ceduto", true));
		assertEquals(Stato.QUESTURA, Nonno.risposta(declared, "questura", false));
		assertEquals(Stato.SCOPERTO, Nonno.passa(l.in(Stato.NASCOSTO, false, DAY), DAY + 6));
		assertTrue(Stato.SCOPERTO.finito() && Stato.CEDUTO.finito() && !Stato.NASCOSTO.finito() && !Stato.DENUNCIATO.finito());
		var json = Lascito.CODEC.encodeStart(JsonOps.INSTANCE, declared).getOrThrow();
		assertEquals(declared, Lascito.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow());
		int times = 0, loans = 0;
		for (int who = 0; who < 40; who++) {
			UUID id = new UUID(who * 7919L, who * 104_729L + 3);
			for (long cycle = 0; cycle < 30; cycle++) {
				int here = 0, lent = 0;
				for (long d = cycle * 28; d < cycle * 28 + 28; d++) {
					here += Nonno.oggi(id, d) ? 1 : 0;
					lent += Prestito.oggi(id, d) ? 1 : 0;
					assertFalse(Nonno.oggi(id, d) && CityCalendar.quiet(d), "not on the day of memory");
				}
				assertTrue(here <= 1 && lent <= 1);
				times += here;
				loans += lent;
			}
		}
		assertTrue(times > 300 && times < 500, "once every three cycles: " + times + " of 1200");
		assertTrue(loans > 480 && loans < 720, "once every two: " + loans + " of 1200");
	}

	@Test
	void theSheetsAsOneSeesThem() throws Exception {
		Documenti d = Documenti.NIENTE.rilascia(Documento.PORTO_CACCIA, DAY).prende(200_010, "fucile_nonno", DAY - 2, "").rilascia(Documento.ABILITAZIONE, DAY);
		Lascito l = new Lascito(new UUID(1, 2).toString(), "Peppe", false, 234_518, Stato.TROVATO, false, DAY);
		Fascicolo f = Fascicolo.VUOTO.deposita(130_110, "fucile_caccia", DAY - 9, "ritrovata", true).deposita(300_110, "fucile_caccia", DAY - 9, "non_tua", false);
		Map<String, Pagina> shown = new LinkedHashMap<>();
		shown.put("armadietto", PaginaCustodia.dentro(Custodia.ARMADIETTO, List.of(arma("fucile_nonno", 234_518), arma("carabina_tiro", 130_104), new Riposta("scatola_caccia", Carica.NUOVA, 10), new Riposta("scatola_caccia", Carica.NUOVA, 4), new Riposta("caricatore_tiro", Carica.NUOVA, 5)), 1));
		shown.put("cassaforte", PaginaCustodia.dentro(Custodia.CASSAFORTE, List.of(), 0));
		shown.put("nonno", PaginaCustodia.nonno(l, false));
		shown.put("nonno_scelta", PaginaCustodia.nonno(l.in(Stato.DENUNCIATO, true, DAY), true));
		shown.put("nonno_fine", PaginaCustodia.nonno(l.in(Stato.ARMERIA, true, DAY), true));
		shown.put("deposito", PaginaUffici.licenze(d, Pratiche.NIENTE, f, -1, DAY));
		for (Stato s : Stato.values()) {
			shown.put("nonno_" + s, PaginaCustodia.nonno(l.in(s, true, DAY), false));
		}
		for (String language : List.of("it_it", "en_us", "scn_it")) {
			Set<String> known = new HashSet<>();
			for (String feature : List.of("armi", "arredi")) {
				known.addAll(JsonParser.parseString(Files.readString(Path.of("src", "features", feature, "main", "lang", language + ".json"))).getAsJsonObject().keySet());
			}
			for (Pagina p : shown.values()) {
				p.voci().forEach(v -> {
					for (var c : List.of(v.testo(), v.valore())) {
						if (c.getContents() instanceof TranslatableContents t && (t.getKey().startsWith("trapani_mafia.armi") || t.getKey().startsWith("block.") || t.getKey().startsWith("item."))) {
							assertTrue(known.contains(t.getKey()), language + ": " + t.getKey());
						}
					}
					assertTrue(v.azione().length() <= 64);
				});
			}
			for (Stato s : Stato.values()) {
				assertTrue(known.contains("trapani_mafia.armi.nonno.sms." + s.name().toLowerCase(java.util.Locale.ROOT)) || s == Stato.NASCOSTO, language + " " + s);
			}
		}
		PagineScritte.scrive("custodia_armi", shown);
	}
}
