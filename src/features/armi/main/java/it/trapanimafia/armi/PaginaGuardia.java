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
