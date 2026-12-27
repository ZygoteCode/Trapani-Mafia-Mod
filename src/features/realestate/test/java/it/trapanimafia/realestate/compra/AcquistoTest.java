package it.trapanimafia.realestate.compra;

import com.mojang.serialization.JsonOps;
import it.trapanimafia.realestate.compra.Acquisto.Casa;
import it.trapanimafia.realestate.compra.Acquisto.Fase;
import it.trapanimafia.realestate.compra.Immobile.Difetto;
import it.trapanimafia.realestate.compra.Immobile.Documento;
import it.trapanimafia.realestate.compra.Immobile.Raggiro;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Predicate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The road from the advertisement to the keys, and where it can end badly (phase 21). */
class AcquistoTest {
	/** Monday the 42nd of the world, at nine: the 28th is the first of January, and nobody shows a house. */
	private static final double LUNEDI = 42 * 24 + 9;

	private static Acquisto cerca(Predicate<Immobile> fit) {
		for (int n = 0; n < 60_000; n++) {
			Casa c = new Casa("lot/" + n * 104_729L + "/" + n % 5, "Via dei Prova " + (1 + n % 90), 45 + n % 110, 420_000 + n % 17 * 35_000, 1 + n % 4, n % 3 == 0, 28, 100, 200, 300, 400);
			if (fit.test(c.immobile())) {
				return Acquisto.nuovo(c);
			}
		}
		throw new AssertionError("no such home");
	}

	private static Acquisto firmata(Acquisto a, boolean entered) {
		Acquisto b = a.offre(a.immobile().prezzo(), LUNEDI).risponde(LUNEDI + Acquisto.PENSA);
		assertEquals(Fase.ACCORDO, b.fase());
		return b.preliminare(entered, LUNEDI + 4);
	}

	@Test
	void theVisit() {
		assertEquals(42 * 24 + 10, Acquisto.appuntamento(LUNEDI));
		assertEquals(42 * 24 + 16.5, Acquisto.appuntamento(LUNEDI + 0.5));
		assertEquals(29 * 24 + 10, Acquisto.appuntamento(28 * 24 + 9), "not on the first of January");
		for (int h = 0; h < 24 * 28; h++) {
			double when = Acquisto.appuntamento(LUNEDI + h);
			assertTrue(when >= LUNEDI + h + 1 && Acquisto.siVisita((long) Math.floor(when / 24), when % 24), "never on a Sunday: " + when);
		}
		Acquisto a = cerca(h -> h.raggiro() == Raggiro.NESSUNO && !h.visibili().isEmpty()).prenota(LUNEDI);
		assertFalse(a.attende(LUNEDI));
		assertTrue(a.attende(a.visita()) && a.attende(a.visita() + 2) && !a.attende(a.visita() + 3));
		assertTrue(a.noti(a.visita()).isEmpty(), "nothing is known before");
		assertEquals(a.immobile().visibili(), a.visitata().noti(a.visita()));
		assertNull(cerca(h -> h.raggiro() == Raggiro.FANTASMA).prenota(LUNEDI), "nobody shows what is not there");
	}

	@Test
	void theTricksAreFoundOutInTime() {
		for (Raggiro r : new Raggiro[] {Raggiro.FALSO_PROPRIETARIO, Raggiro.DOPPIA_VENDITA}) {
			Acquisto a = cerca(h -> h.raggiro() == r);
			assertFalse(a.smascherato(LUNEDI));
			Acquisto asked = a.chiede(r.carta, LUNEDI);
			assertFalse(asked.smascherato(LUNEDI + 1));
			assertTrue(asked.smascherato(LUNEDI + r.carta.giorni * 24));
		}
		for (Raggiro r : Raggiro.values()) {
			Acquisto a = cerca(h -> h.raggiro() == r), plain = firmata(a, false), entered = firmata(a, true);
			assertFalse(plain.scoperto(LUNEDI + 5), "not at once");
			assertEquals(r != Raggiro.NESSUNO, plain.scoperto(LUNEDI + 30));
			assertEquals(r == Raggiro.FANTASMA || r == Raggiro.FALSO_PROPRIETARIO, entered.scoperto(LUNEDI + 30), "the registers save from who sells twice");
			assertTrue(plain.recupero() < plain.caparra());
		}
	}

	@Test
	void theMoney() {
		Acquisto a = firmata(cerca(h -> h.raggiro() == Raggiro.NESSUNO && h.difetti().isEmpty() && h.agenzia().isEmpty()), true);
		long price = a.prezzo();
		assertEquals(price / 10, a.caparra());
		assertEquals(price - a.caparra() + Imposte.di(price, true, false).totale(), a.saldo(false, true));
		assertTrue(a.saldo(true, true) < a.saldo(false, true) / 2, "the bank pays most of it");
		assertTrue(a.saldo(false, false) > a.saldo(false, true), "the first home costs less");
		Acquisto veranda = firmata(cerca(h -> h.raggiro() == Raggiro.NESSUNO && h.difetti().contains(Difetto.VERANDA)), true);
		assertTrue(veranda.saldo(false, true) >= veranda.prezzo() - veranda.caparra() + veranda.immobile().sanatoria());
		assertFalse(cerca(h -> h.difetti().contains(Difetto.SOPRAELEVAZIONE)).finanziabile());
	}

	@Test
	void itIsSavedAsItIs() {
		Acquisto a = firmata(cerca(h -> h.raggiro() == Raggiro.NESSUNO), true).chiede(Documento.VISURA, LUNEDI).chiedePerizia(LUNEDI);
		assertEquals(a, Acquisto.CODEC.parse(JsonOps.INSTANCE, Acquisto.CODEC.encodeStart(JsonOps.INSTANCE, a).getOrThrow()).getOrThrow());
	}

	/** Every page there can be has its texts and never says what is not known; the ones for the preview are written down. */
	@Test
	void thePages() throws IOException {
		Map<String, Pagina> out = new LinkedHashMap<>();
		Acquisto faulty = cerca(h -> h.raggiro() == Raggiro.NESSUNO && h.visibili().size() >= 2 && h.difetti().contains(Difetto.VERANDA) && !h.agenzia().isEmpty() && h.prezzo() > 300_000);
		out.put("annuncio", PaginaAcquisto.di(faulty, LUNEDI, true));
		assertTrue(out.get("annuncio").voci().stream().noneMatch(v -> v.tipo() == Pagina.Tipo.MALE), "nothing hidden is on the page");
		Acquisto known = faulty.visitata().chiede(Documento.VISURA, LUNEDI).chiede(Documento.URBANISTICA, LUNEDI);
		double later = LUNEDI + 49;
		out.put("carte", PaginaAcquisto.di(known, later, true));
		Acquisto offered = known.offre(Trattativa.minimo(faulty.immobile(), known.noti(later)) * 94 / 100 / 1_000 * 1_000, later).risponde(later + 4);
		assertEquals(Fase.RILANCIO, offered.fase(), "the seller comes down to meet who knows");
		out.put("rilancio", PaginaAcquisto.di(offered, later + 4, true));
		Acquisto agreed = offered.accetta(later + 4);
		out.put("accordo", PaginaAcquisto.di(agreed, later + 4, true));
		Acquisto signed = agreed.preliminare(true, later + 5).chiedePerizia(later + 5);
		out.put("rogito", PaginaAcquisto.di(signed, later + 60, true));
		Acquisto ghost = cerca(h -> h.raggiro() == Raggiro.FANTASMA);
		out.put("fantasma", PaginaAcquisto.di(ghost, LUNEDI, true));
		out.put("raggirato", PaginaAcquisto.di(firmata(ghost, false).raggirato(), LUNEDI + 30, true));
		Acquisto other = cerca(h -> h.raggiro() == Raggiro.FALSO_PROPRIETARIO).chiede(Documento.VISURA, LUNEDI);
		out.put("smascherato", PaginaAcquisto.di(other, LUNEDI + 25, true));
		PagineScritte.scrive("compra", out);
		for (int n = 0; n < 3_000; n++) {
			int m = n;
			Casa c = new Casa("lot/" + m * 13L + "/0", "Via", 80, 500_000, 3, false, 28, 0, 0, 0, 0);
			Acquisto a = Acquisto.nuovo(c).visitata();
			for (Documento d : Documento.values()) {
				a = a.chiede(d, 0);
			}
			for (Pagina.Voce v : PaginaAcquisto.di(a, LUNEDI, m % 2 == 0).voci()) {
				assertNotNull(PagineScritte.testo(v.testo()));
				assertTrue(v.azione().length() <= 64);
			}
		}
	}
}
