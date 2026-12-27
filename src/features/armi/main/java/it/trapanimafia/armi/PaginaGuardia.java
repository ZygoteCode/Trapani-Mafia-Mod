package it.trapanimafia.armi;

import it.trapanimafia.armi.Reati.Violazione;
import it.trapanimafia.economy.Money;
import it.trapanimafia.phone.Agenda;
import it.trapanimafia.realestate.compra.Disegno;
import it.trapanimafia.realestate.compra.Pagina;
import net.minecraft.network.chat.Component;

import java.util.List;
import java.util.Map;

/** What one reads when somebody checks (phase 29 [AR-28, AR-29, AR-31]): the wardens' notebook, the papers of who hunts in the hands of a volunteer, the magistrate's sheet, the box in the stubble. Pure. */
final class PaginaGuardia {
	private static final String T = "trapani_mafia.armi.";

	private PaginaGuardia() {
	}

	private static Component t(String key, Object... args) {
		return Component.translatable(T + key, args);
	}

	/** The check of the two wardens: a line for each thing they look at, what they had been told, what they write. {@code done} once it has been read out. */
	static Pagina controllo(List<Reati.Voce> seen, List<String> told, List<Violazione> wrong, boolean done) {
		Pagina.Penna w = new Pagina.Penna().titolo(t("guardia.titolo")).testo(t(wrong.isEmpty() ? "guardia.testo" : "guardia.testo.male"));
		for (Reati.Voce v : seen) {
			w.dato(t("guardia.voce." + v.cosa()), v.bene() ? t("guardia.ok") : t("violazione." + v.male()), v.bene() ? 0x2E7A3C : 0xB0342C);
		}
		if (!told.isEmpty()) {
			w.riga().avviso(t("guardia.segnalato"));
			for (String one : told) {
				w.testo(t("violazione." + one));
			}
		}
		if (!wrong.isEmpty()) {
			w.riga().male(t("guardia.scrivono"));
			for (Violazione v : wrong) {
				w.dato(v.penale() ? Component.translatable(v.reato().key()) : t("violazione." + v.id()), v.penale() ? t("guardia.al_giudice") : Component.literal(Money.format(v.multa())));
			}
			w.piccolo(t("guardia.nota"));
		}
		if (!done) {
			w.tasto(t(wrong.isEmpty() ? "guardia.saluta" : "guardia.firma"), "guardia:bene");
		}
		return w.pagina("guardia/controllo");
	}

	/** What the box in the stubble is, and what one does with it. */
	static Pagina richiamo() {
		Disegno d = new Disegno(60);
		int w = Disegno.LARGO;
		d.pieno(0, 0, w, 60, 0x10182A).poligono(0x182236, 0, 30, 40, 22, 96, 31, 150, 20, w, 27, w, 60, 0, 60).pieno(0, 46, w, 60, 0x2C2A1E);
		for (int k = 0; k < 40; k++) { // stubble
			int x = (k * 47 + 9) % w, h = 4 + k * 7 % 6;
			d.linea(k % 3 == 0 ? 0x8A7A46 : 0x6A5E36, x, 48, x + k % 3 - 1, 48 - h);
		}
		d.pieno(74, 30, 106, 50, 0x3E4634).cornice(74, 30, 105, 49, 0x22281C).pieno(78, 34, 90, 46, 0x1A1D18).pieno(80, 36, 88, 44, 0x4E5646).pieno(94, 34, 102, 36, 0xC24A3A).pieno(94, 40, 98, 44, 0x9AA08C).pieno(100, 40, 103, 44, 0x9AA08C).linea(0x22281C, 104, 48, 118, 53, 128, 52);
		for (int k = 0; k < 3; k++) { // what it says
			int r = 8 + 7 * k;
			d.linea(0xE8D8A0, 74 - r, 40 - r / 2, 70 - r, 40, 74 - r, 40 + r / 2);
		}
		return new Pagina.Penna().titolo(t("frodo.titolo")).disegno(d).testo(t("frodo.testo")).tasto(t("frodo.spegni"), "guardia:spegni").tasto(t("frodo.prendi"), "guardia:prendi").pagina("guardia/richiamo");
	}

	/** What the helicopter went round [AR-44], as it is in its picture: the field from above, the thing in the middle; and what one does about it. {@code told} once the 1515 knows. */
	static Pagina dallalto(VoloForestale.Visto what, boolean told, boolean warden) {
		Disegno d = new Disegno(76);
		int w = Disegno.LARGO, cx = w / 2, cy = 39;
		d.pieno(0, 0, w, 76, 0xB79F64).poligono(0x8FA15A, 0, 0, 58, 0, 44, 30, 0, 38).poligono(0x9A7B4C, 118, 0, w, 0, w, 34, 128, 26).poligono(0xA9B06A, 0, 58, 40, 50, 66, 76, 0, 76).poligono(0x87694A, 132, 50, w, 44, w, 76, 120, 76);
		for (int k = 0; k < 9; k++) { // what has been ploughed
			d.linea(0x8A6C42, 122 + 6 * k, 1, 130 + 6 * k, 24 + k);
		}
		d.linea(0xE0D2A4, 0, 46, 34, 42, 70, 52, 108, 62, 140, 58, w, 66).linea(0xD2C392, 0, 47, 34, 43, 70, 53, 108, 63, 140, 59, w, 67); // the track
		int[] trees = {33, 6, 48, 13, 40, 24, 9, 30, 63, 5, 103, 12, 112, 27, 24, 62, 50, 58, 57, 68, 14, 66, 118, 42, 163, 40, 171, 49, 150, 66, 98, 69};
		for (int k = 0; k < trees.length; k += 2) { // trees, each with its shadow, some larger than others
			int x = trees[k], y = trees[k + 1], big = 5 + k * 7 % 3;
			d.pieno(x + 2, y + 2, x + big + 2, y + big + 1, 0x6E6236).pieno(x, y, x + big, y + big, k % 3 == 0 ? 0x4C6B34 : 0x5E7C3E).pieno(x + 1, y + 1, x + 3, y + 3, 0x7C9A54);
		}
		switch (what) {
			case RETE -> {
				d.linea(0x7A6A3C, cx - 13, cy + 5, cx + 15, cy - 3);
				for (int k = 0; k < 9; k++) {
					d.linea(0x4A5232, cx - 14 + 3 * k, cy + 3 - k, cx - 12 + 3 * k, cy + 2 - k);
				}
				d.pieno(cx - 16, cy + 2, cx - 13, cy + 5, 0x6A4A2A).pieno(cx + 12, cy - 7, cx + 15, cy - 4, 0x6A4A2A);
			}
			case CAPANNO -> d.pieno(cx - 10, cy + 3, cx + 13, cy + 7, 0x7A6A3C).pieno(cx - 12, cy - 4, cx + 11, cy + 4, 0x7C8A44).pieno(cx - 12, cy - 4, cx + 11, cy - 2, 0xC9BE93).pieno(cx - 8, cy, cx - 3, cy + 2, 0x55662E).pieno(cx + 2, cy + 1, cx + 7, cy + 3, 0x55662E)
					.pieno(cx - 2, cy + 6, cx + 3, cy + 10, 0x8A6238).pieno(cx + 6, cy + 7, cx + 8, cy + 9, 0xB4382E);
			default -> {
				d.poligono(0x9C8850, cx - 15, cy - 2, cx - 4, cy - 9, cx + 12, cy - 6, cx + 16, cy + 4, cx + 2, cy + 9, cx - 11, cy + 6);
				int[] shells = {-9, 0, -4, 4, 1, -5, 5, 3, 9, -2}, feathers = {-6, -4, 3, 6, 7, -4, -1, 1};
				for (int k = 0; k < shells.length; k += 2) {
					d.pieno(cx + shells[k], cy + shells[k + 1], cx + shells[k] + 3, cy + shells[k + 1] + 1, 0xC2362C);
				}
				for (int k = 0; k < feathers.length; k += 2) {
					d.pieno(cx + feathers[k], cy + feathers[k + 1], cx + feathers[k] + 2, cy + feathers[k + 1] + 1, 0xE8E2D0);
				}
			}
		}
		int white = 0xF7F4EA; // what the camera writes over it
		d.linea(white, cx - 26, cy - 10, cx - 26, cy - 17, cx - 19, cy - 17).linea(white, cx + 19, cy - 17, cx + 26, cy - 17, cx + 26, cy - 10).linea(white, cx - 26, cy + 10, cx - 26, cy + 17, cx - 19, cy + 17).linea(white, cx + 19, cy + 17, cx + 26, cy + 17, cx + 26, cy + 10);
		d.scritta(16, 8, "1515", white).scritta(w - 10, 8, "N", white).linea(white, w - 10, 22, w - 10, 14).linea(white, w - 13, 17, w - 10, 14, w - 7, 17);
		Pagina.Penna page = new Pagina.Penna().titolo(t("dallalto.titolo." + what.id())).disegno(d).testo(t("dallalto.testo." + what.id()));
		if (told) {
			page.buono(t("dallalto.detto"));
		} else {
			if (warden) {
				page.avviso(t("dallalto.tuo"));
			}
			page.tasto(t("dallalto.segnala"), "guardia:segnala");
		}
		return page.piccolo(t("dallalto.nota")).pagina("guardia/dallalto");
	}

	/** The magistrate's sheet and what two officers write under it. */
	static Pagina decreto(List<Perquisizione.Cosa> things, Vigilato v, int loose, boolean lawyer, long day) {
		Pagina.Penna w = new Pagina.Penna().titolo(t("perquisizione.titolo")).piccolo(Agenda.data(day)).testo(t("perquisizione.testo", Math.max(v.validi(day), Vigilato.BASTANO)));
		for (String one : v.elementi().stream().map(Vigilato.Elemento::che).distinct().toList()) {
			w.dato(t("perquisizione.elemento"), t("violazione." + one));
		}
		w.riga().avviso(t("perquisizione.guardano"));
		if (things.isEmpty()) {
			w.piccolo(t("perquisizione.vuoto"));
		}
		for (Perquisizione.Cosa c : things) {
			Perquisizione.Esito e = Perquisizione.guarda(c);
			w.dato(Component.translatable("item.trapani_mafia." + c.arma()), t("perquisizione.esito." + e.name().toLowerCase(java.util.Locale.ROOT)), e == Perquisizione.Esito.BENE ? 0x2E7A3C : 0xB0342C);
		}
		if (loose > 0) {
			w.dato(t("perquisizione.altro"), Component.literal(String.valueOf(loose)), 0xB0342C);
		}
		w.piccolo(t("perquisizione.diritti"));
		if (!lawyer) {
			w.tasto(t("perquisizione.chiama"), "guardia:avvocato");
		} else {
			w.buono(t("perquisizione.chiamato"));
		}
		return w.tasto(t("perquisizione.firma"), "guardia:firma").pagina("guardia/decreto");
	}

	/** The page of the volunteers: how one becomes one, the morning that is on, what one has done. {@code missing} the end of the key of what is in the way. */
	static Pagina vigilanza(Vigile v, Vigilato mine, String missing, boolean open, long day) {
		Pagina.Penna w = new Pagina.Penna().titolo(t("volontari.titolo")).testo(t("volontari.testo"));
		if (v.decreto() >= 0) {
			w.buono(t("volontari.decreto", Agenda.data(v.decreto())));
			if (v.inTurno(day)) {
				w.dato(t("volontari.controlli"), Component.literal(v.fatti() + "/" + Vigile.CONTROLLI)).tasto(t("volontari.prossimo"), "caccia:vigila/prossimo");
			} else if (v.turno() == day) {
				w.piccolo(t("volontari.finito"));
			} else if (open) {
				w.tasto(t("volontari.turno"), "caccia:vigila/turno");
			} else {
				w.piccolo(t("volontari.quando", PaginaCaccia.ora(Vigile.DALLE), PaginaCaccia.ora(Vigile.ALLE)));
			}
			w.dato(t("volontari.servizi"), Component.literal(String.valueOf(v.servizi()))).dato(t("volontari.giusti"), Component.literal(v.giusti() + "/" + (v.giusti() + v.sbagliati())));
		} else if (v.domanda() >= 0) {
			w.avviso(t("volontari.attesa", Math.max(1, v.domanda() + Vigile.ATTESA - day)));
		} else if (missing.isEmpty()) {
			w.tasto(t("volontari.chiedi"), "caccia:vigila/chiedi");
		} else {
			w.piccolo(t("volontari.manca." + missing));
		}
		w.riga().dato(t("volontari.segnalazioni"), Component.literal(String.valueOf(v.segnalazioni()))).dato(t("volontari.controllato"), Component.literal(mine.bene() + "/" + mine.controlli()));
		return w.piccolo(t("volontari.1515")).tasto(t("caccia.tasto.indietro"), "caccia:vai/").pagina("caccia/vigilanza");
	}

	/** A day as it is written on a card: the day, the month and the year, or nobody would know whether it has gone by. */
	private static Component data(long day) {
		return t("verifica.data", Agenda.breve(day), Math.floorDiv(day, (long) it.trapanimafia.core.CityCalendar.CYCLE) + 1);
	}

	/** The papers of somebody, and what a volunteer may say about them. */
	static Pagina verifica(Volontari.Fermo f, long day) {
		Verifica.Cacciatore c = f.carte();
		Pagina.Penna w = new Pagina.Penna().titolo(t("verifica.titolo")).testo(t("verifica.testo", f.nome())).piccolo(t("verifica.oggi", data(day)));
		w.dato(t("verifica.licenza_fino"), data(c.licenza())).dato(t("verifica.polizza_fino"), data(c.polizza())).dato(t("verifica.crocetta"), t(c.segnata() ? "verifica.si" : "verifica.no")).dato(t("verifica.uscite"), Component.literal(c.settimana() + "/" + Calendario.A_SETTIMANA));
		if (c.capi().isEmpty()) {
			w.dato(t("verifica.carniere_"), t("verifica.vuoto"));
		}
		for (Map.Entry<String, Integer> e : c.capi().entrySet()) {
			w.dato(Component.translatable("trapani_mafia.armi.fauna." + e.getKey()), Component.literal(String.valueOf(e.getValue())));
		}
		w.dato(t("verifica.case"), t("verifica.passi", c.case_())).dato(t("verifica.strada"), t("verifica.passi", c.strada())).riga().avviso(t("verifica.dici"));
		for (Verifica.Esito e : Verifica.Esito.values()) {
			w.tasto(Component.translatable(e.key()), "caccia:vigila/dice/" + e.name().toLowerCase(java.util.Locale.ROOT));
		}
		return w.piccolo(t("verifica.nota")).pagina("caccia/verifica");
	}
}
