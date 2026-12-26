package it.trapanimafia.armi;

import com.mojang.serialization.JsonOps;
import it.trapanimafia.armi.Catalogo.Arma;
import it.trapanimafia.armi.Catalogo.Famiglia;
import it.trapanimafia.armi.ChiPuoPortare.Caso;
import it.trapanimafia.armi.ChiPuoPortare.Chi;
import it.trapanimafia.armi.ChiPuoPortare.Luogo;
import it.trapanimafia.armi.ChiPuoPortare.Perche;
import it.trapanimafia.armi.Documenti.Stato;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.realestate.compra.Disegno;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.realestate.compra.PagineScritte;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The papers, how long they last, how they are taken back, and who may have what with them (phase 29 [AR-4, AR-5, AR-17, AR-19, AR-32]). */
class LicenzeTest {
	@Test
	void howLongTheyLast() {
		long day = 100;
		Documenti d = Documenti.NIENTE;
		for (Documento what : Documento.values()) {
			assertEquals(Stato.MANCA, d.stato(what, day));
			Documenti with = d.rilascia(what, day);
			assertTrue(with.ha(what, day), what + " on its first day");
			if (what.giorni > 0) {
				assertTrue(with.ha(what, day + what.giorni - 1), what + " on its last day");
				assertEquals(Stato.SCADUTO, with.stato(what, day + what.giorni));
				assertEquals(1, with.resta(what, day + what.giorni - 1));
			}
			assertEquals(with, Documenti.CODEC.parse(JsonOps.INSTANCE, Documenti.CODEC.encodeStart(JsonOps.INSTANCE, with).getOrThrow()).getOrThrow());
		}
		assertTrue(d.rilascia(Documento.ABILITAZIONE, day).ha(Documento.ABILITAZIONE, day + 100_000), "the exam is for ever");
		assertEquals(5 * CityCalendar.CYCLE, Documento.PORTO_CACCIA.giorni, "five years are five cycles");
		// renewed in its last days it goes on from the end of the old one; renewed long before, nobody gives years away
		Documenti l = d.rilascia(Documento.PORTO_CACCIA, day);
		assertEquals(day + 280, l.rilascia(Documento.PORTO_CACCIA, day + 130).carta(Documento.PORTO_CACCIA).al());
		assertEquals(day + 10 + 140, l.rilascia(Documento.PORTO_CACCIA, day + 10).carta(Documento.PORTO_CACCIA).al());
	}

	@Test
	void theCardOfTheSeason() {
		for (long day = 0; day < 84; day++) {
			long end = Documenti.fineStagione(day);
			assertTrue(end > day && end - day <= CityCalendar.CYCLE, "day " + day);
			assertEquals(1, CityCalendar.cycleDay(end), "the day after January");
			assertTrue(Documenti.NIENTE.rilascia(Documento.TESSERINO, day).ha(Documento.TESSERINO, end - 1));
		}
	}

	@Test
	void suspendedAndTakenBack() {
		long day = 50;
		Documenti d = Documenti.NIENTE;
		for (Documento what : Documento.values()) {
			d = d.rilascia(what, day);
		}
		Documenti s = d.sospendi(day + 20);
		assertEquals(Stato.SOSPESO, s.stato(Documento.PORTO_CACCIA, day + 19));
		assertEquals(Stato.VALIDO, s.stato(Documento.PORTO_CACCIA, day + 20), "and it goes on");
		assertTrue(s.ha(Documento.TESSERA, day), "the card of the section is not the Questore's");
		assertEquals(day + 20, s.sospendi(day + 5).carta(Documento.PORTO_SPORTIVO).sospesa(), "a shorter one does not shorten it");
		Documenti r = d.prende(7, "fucile_caccia", day, "").revoca(day + 60);
		assertNull(r.carta(Documento.PORTO_CACCIA));
		assertNull(r.carta(Documento.PORTO_SPORTIVO));
		assertNull(r.carta(Documento.TESSERINO));
		assertTrue(r.ha(Documento.ABILITAZIONE, day), "what one knows one knows");
		assertEquals(day + 60, r.divieto());
		assertEquals(1, r.armi().size(), "what is theirs has still to be put somewhere");
	}

	@Test
	void withinThreeDays() {
		Documenti d = Documenti.NIENTE.prende(41207, "fucile_caccia", 10, "armeria");
		assertEquals(3, d.arma(41207).resta(10));
		assertFalse(d.inRitardo(13), "the third day is still good");
		assertTrue(d.inRitardo(14));
		Documenti told = d.denuncia(12);
		assertTrue(told.daDenunciare().isEmpty());
		assertFalse(told.inRitardo(400));
		assertEquals(12, told.arma(41207).denunciata());
		assertTrue(told.lascia(41207).armi().isEmpty());
	}

	private static final long DAY = 200;

	private static Documenti con(Documento... papers) {
		Documenti d = Documenti.NIENTE;
		for (Documento p : papers) {
			d = d.rilascia(p, DAY);
		}
		return d;
	}

	private static Perche dice(Documenti d, String arma, Luogo where, boolean inCase, boolean open) {
		return ChiPuoPortare.verifica(new Caso(Chi.CIVILE, d, Catalogo.arma(arma), 41207, where, inCase, open, DAY));
	}

	@Test
	void whoMayCarryWhat() {
		Documenti hunter = con(Documento.PORTO_CACCIA, Documento.TESSERINO, Documento.ASSICURAZIONE).prende(41207, "fucile_caccia", DAY - 20, "").denuncia(DAY - 19);
		assertEquals(Perche.SI, dice(hunter, "fucile_caccia", Luogo.CACCIA, false, true));
		assertEquals(Perche.CHIUSA, dice(hunter, "fucile_caccia", Luogo.CACCIA, false, false), "a Tuesday");
		assertEquals(Perche.SI, dice(hunter, "fucile_caccia", Luogo.STRADA, true, false));
		assertEquals(Perche.FUORI_CUSTODIA, dice(hunter, "fucile_caccia", Luogo.STRADA, false, false));
		assertEquals(Perche.LUOGO_VIETATO, dice(hunter, "fucile_caccia", Luogo.VIETATO, false, true));
		assertEquals(Perche.SI, dice(hunter, "fucile_caccia", Luogo.VIETATO, true, true), "one may walk through a reserve with it in its case");
		assertEquals(Perche.SI, dice(hunter, "fucile_caccia", Luogo.PIATTELLI, false, true));
		assertEquals(Perche.SENZA_TESSERINO, dice(hunter.senza(Documento.TESSERINO), "fucile_caccia", Luogo.CACCIA, false, true));
		assertEquals(Perche.SENZA_ASSICURAZIONE, dice(hunter.senza(Documento.ASSICURAZIONE), "fucile_caccia", Luogo.CACCIA, false, true));
		assertEquals(Perche.LICENZA_SOSPESA, dice(hunter.sospendi(DAY + 5), "fucile_caccia", Luogo.CACCIA, false, true));
		assertEquals(Perche.SENZA_LICENZA, dice(hunter.revoca(DAY + 5), "fucile_caccia", Luogo.STRADA, true, true));
		assertEquals(Perche.LICENZA_SCADUTA, ChiPuoPortare.verifica(new Caso(Chi.CIVILE, hunter, Catalogo.arma("fucile_caccia"), 41207, Luogo.STRADA, true, true, DAY + 140)));
		// the licence of who shoots at paper is good for the clays, not for the country
		Documenti sport = con(Documento.PORTO_SPORTIVO, Documento.TESSERINO, Documento.ASSICURAZIONE);
		assertEquals(Perche.SI, dice(sport, "fucile_caccia", Luogo.PIATTELLI, false, true));
		assertEquals(Perche.SENZA_LICENZA, dice(sport, "fucile_caccia", Luogo.CACCIA, false, true));
		// the range answers for who has its card and its certificate
		Documenti member = con(Documento.TESSERA, Documento.MANEGGIO);
		assertEquals(Perche.SI, dice(member, "pistola_tiro", Luogo.POLIGONO, false, true));
		assertEquals(Perche.CHIUSA, dice(member, "pistola_tiro", Luogo.POLIGONO, false, false));
		assertEquals(Perche.SENZA_MANEGGIO, dice(con(Documento.TESSERA), "carabina_tiro", Luogo.POLIGONO, false, true));
		assertEquals(Perche.SENZA_TESSERA, dice(con(Documento.PORTO_SPORTIVO), "carabina_tiro", Luogo.POLIGONO, false, true));
		assertNotEquals(Perche.SI, dice(member, "fucile_caccia", Luogo.POLIGONO, false, true));
		// one's own from home to the range: the paper for the journey
		Documenti owner = con(Documento.PORTO_SPORTIVO, Documento.TESSERA, Documento.MANEGGIO).prende(41207, "carabina_tiro", DAY - 20, "").denuncia(DAY - 19);
		assertEquals(Perche.SENZA_TRASPORTO, dice(owner, "carabina_tiro", Luogo.STRADA, true, false));
		assertEquals(Perche.SI, dice(owner.rilascia(Documento.TRASPORTO, DAY), "carabina_tiro", Luogo.STRADA, true, false));
		// what has just been bought, or inherited, goes home; what was never declared does not go anywhere
		Documenti heir = Documenti.NIENTE.prende(41207, "fucile_caccia", DAY - 1, "nonno");
		assertEquals(Perche.SI, dice(heir, "fucile_caccia", Luogo.STRADA, true, false));
		assertEquals(Perche.NON_DENUNCIATA, ChiPuoPortare.verifica(new Caso(Chi.CIVILE, heir, Catalogo.arma("fucile_caccia"), 41207, Luogo.CASA, true, false, DAY + 9)));
		assertEquals(Perche.SENZA_LICENZA, dice(Documenti.NIENTE, "fucile_caccia", Luogo.STRADA, true, false), "somebody else's");
		// the one of the service
		assertEquals(Perche.DI_SERVIZIO, dice(hunter, "arma_servizio", Luogo.CASA, true, true));
		assertEquals(Perche.SI, ChiPuoPortare.verifica(new Caso(Chi.IN_DIVISA, Documenti.NIENTE, Catalogo.arma("arma_servizio"), 0, Luogo.STRADA, false, false, DAY)));
	}

	/** Whatever one has and wherever one is: ready only where it is used, at the time for it, with a valid paper. */
	@Test
	void neverReadyInTheStreet() {
		Documenti everything = con(Documento.values());
		for (Arma a : Catalogo.tutte()) {
			if (a.famiglia() == Famiglia.SERVIZIO) {
				continue;
			}
			for (Luogo where : Luogo.values()) {
				for (boolean open : new boolean[] {false, true}) {
					boolean si = dice(everything, a.id(), where, false, open).si(), use = where.dove() != null && a.dove().contains(where.dove());
					assertEquals(where == Luogo.CASA || where == Luogo.ARMERIA || use && open, si, a.id() + " " + where + " " + open);
					assertFalse(dice(Documenti.NIENTE, a.id(), where, false, open).si() && where != Luogo.CASA, a.id() + " without a paper " + where);
				}
			}
		}
	}

	@Test
	void thePages() throws Exception {
		String it = Files.readString(Path.of("src/features/armi/main/lang/it_it.json"));
		Documenti d = con(Documento.PORTO_CACCIA, Documento.ABILITAZIONE, Documento.TESSERINO).prende(41207, "fucile_caccia", DAY, "armeria").sospendi(DAY + 3);
		List<Pagina> all = new ArrayList<>(List.of(PaginaDocumenti.prima(Documenti.NIENTE, Pratiche.NIENTE, DAY, List.of(), true), PaginaDocumenti.prima(d.revoca(DAY + 9), Pratiche.NIENTE, DAY, List.of(), true), PaginaDocumenti.prima(d, Pratiche.NIENTE, DAY, List.of(), true), PaginaDocumenti.regole(),
				PaginaDocumenti.percorso("caccia", Portafoglio.caccia(d, DAY), (step, w) -> { }), PaginaDocumenti.percorso("tiro", Portafoglio.tiro(Documenti.NIENTE, DAY), (step, w) -> { }), PaginaDocumenti.percorso("caccia", Portafoglio.caccia(con(Documento.values()).prende(1, "fucile_caccia", DAY, "").denuncia(DAY), DAY), (step, w) -> { })));
		for (Documento what : Documento.values()) {
			all.add(PaginaDocumenti.carta(con(Documento.values()), what, "Tanino Scaduto", DAY, true));
		}
		var others = List.of(new PaginaDocumenti.Altro(PaginaDocumenti.t("patente"), PaginaDocumenti.t("patente.b"), true));
		Documenti good = con(Documento.PORTO_CACCIA, Documento.ABILITAZIONE, Documento.TESSERINO, Documento.ASSICURAZIONE).prende(41207, "fucile_caccia", DAY - 2, "armeria");
		java.util.Map<String, Pagina> shown = new java.util.LinkedHashMap<>();
		shown.put("prima", PaginaDocumenti.prima(good, Pratiche.NIENTE, DAY, others, true));
		shown.put("carta", PaginaDocumenti.carta(good, Documento.PORTO_CACCIA, "Tanino Scaduto", DAY, false));
		shown.put("tesserino", PaginaDocumenti.carta(good, Documento.TESSERINO, "Tanino Scaduto", DAY, false));
		shown.put("caccia", PaginaDocumenti.percorso("caccia", Portafoglio.caccia(con(Documento.ABILITAZIONE, Documento.CERTIFICATO_MEDICO), DAY), (step, w) -> { }));
		shown.put("regole", PaginaDocumenti.regole());
		PagineScritte.scrive("armi_documenti", shown);
		assertEquals(1, PaginaDocumenti.prima(d, Pratiche.NIENTE, DAY, List.of(), false).voci().stream().filter(v -> v.tipo() == Pagina.Tipo.PICCOLO).count(), "with the module off there is nothing of it");
		for (Pagina p : all) {
			assertTrue(p.voci().size() < Pagina.MASSIMO && p.id().length() <= 32, p.id());
			for (Pagina.Voce v : p.voci()) {
				assertTrue(v.azione().length() <= 64, v.azione());
				if (v.tipo() == Pagina.Tipo.DISEGNO) {
					String text = v.testo().getString();
					for (Disegno.Forma f : Disegno.legge(text)) {
						for (int k = 0; k + 1 < f.punti().length; k += 2) {
							assertTrue(f.punti()[k] >= 0 && f.punti()[k] <= Disegno.LARGO && f.punti()[k + 1] >= 0 && f.punti()[k + 1] <= Disegno.alto(text), p.id() + " " + f);
						}
					}
				} else {
					chiavi(it, v.testo());
					chiavi(it, v.valore());
				}
			}
		}
	}

	/** Every word of a line is in the language file, the ones inside it too. */
	private static void chiavi(String lang, Component c) {
		if (c.getContents() instanceof TranslatableContents t) {
			assertTrue(!t.getKey().startsWith("trapani_mafia.armi.") || lang.contains("\"" + t.getKey() + "\""), t.getKey());
			for (Object a : t.getArgs()) {
				if (a instanceof Component inner) {
					chiavi(lang, inner);
				}
			}
		}
	}
}
