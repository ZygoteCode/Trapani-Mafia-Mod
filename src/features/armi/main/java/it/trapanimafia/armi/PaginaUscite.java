package it.trapanimafia.armi;

import it.trapanimafia.armi.Uscita.Fase;
import it.trapanimafia.armi.Uscite.Meta;
import it.trapanimafia.armi.Uscite.Terreno;
import it.trapanimafia.economy.Money;
import it.trapanimafia.phone.Agenda;
import it.trapanimafia.realestate.compra.Disegno;
import it.trapanimafia.realestate.compra.Pagina;
import net.minecraft.network.chat.Component;

/** What one reads of the mornings and of the drives (phase 29 [AR-25, AR-27]): the invitation, the coffee before dawn, the plan of the posts, the five rules, lunch. Pure. */
final class PaginaUscite {
	private static final String T = "trapani_mafia.armi.uscite.", B = "trapani_mafia.armi.battuta.";

	private PaginaUscite() {
	}

	private static Component t(String key, Object... args) {
		return Component.translatable(T + key, args);
	}

	private static Component b(String key, Object... args) {
		return Component.translatable(B + key, args);
	}

	/** The morning with the friends, wherever it has got to. {@code missing} the end of the key of the paper that is missing for tomorrow, or nothing. */
	static Pagina mattina(Uscita u, Meta today, Meta tomorrow, String missing, Tesserino card, long day, double hour) {
		Pagina.Penna w = new Pagina.Penna().titolo(t("titolo")).piccolo(Agenda.data(day));
		boolean now = u.giorno() == day && today != null, then = u.giorno() == day + 1 && tomorrow != null;
		if (then && u.fase() == Fase.INVITO) {
			w.testo(t("invito", tomorrow.nome())).dato(t("ritrovo"), t("ritrovo.ora")).riga().tasto(t("si"), "caccia:esco/si").tasto(t("no"), "caccia:esco/no");
		} else if (then && u.fase() == Fase.VIENE) {
			w.buono(t("domattina", tomorrow.nome())).dato(t("ritrovo"), t("ritrovo.ora")).piccolo(t("portare"));
		} else if (now && u.fase() == Fase.VIENE) {
			w.testo(t("oggi", today.nome()));
			if (hour >= Uscita.SOTTO_CASA && hour < Uscita.PARTENZA) {
				w.tasto(t("sali"), "caccia:esco/sali");
			}
		} else if (now && u.fase() == Fase.BAR) {
			w.testo(t("bar"));
		} else if (now && u.fase() == Fase.CAMPAGNA) {
			w.testo(t("campagna")).dato(Component.translatable("trapani_mafia.armi.caccia.capi"), Component.literal((card.di(day) == null ? 0 : card.di(day).tutti()) + "/" + Calendario.CAPI));
			if (card.di(day) == null) {
				w.avviso(Component.translatable("trapani_mafia.armi.caccia.perche.segna"));
			}
			w.tasto(t("tasto.posta"), "caccia:esco/posta").tasto(t("tasto.basta"), "caccia:esco/basta");
		} else if (now && u.fase() == Fase.FINITA) {
			int taken = card.di(day) == null ? 0 : card.di(day).tutti();
			w.buono(t(taken == 0 ? "fine.niente" : "fine.bene", taken));
			if (hour < 14) {
				w.tasto(t("tasto.riporta"), "caccia:esco/riporta");
			}
		} else {
			w.testo(t("nessuna"));
			if (!missing.isEmpty()) {
				w.piccolo(t("manca." + missing));
			}
		}
		if (u.mattine() >= Uscita.CUCCIOLO && u.cane().isEmpty()) {
			w.riga().avviso(t("cucciolo")).testo(t("cucciolo.testo", Mattina.SAITTA));
			for (String name : Mattina.NOMI) {
				w.tasto(Component.literal(name), "caccia:esco/cucciolo/" + name);
			}
		}
		w.riga().dato(t("insieme"), Component.literal(String.valueOf(u.mattine())));
		if (!u.cane().isEmpty()) {
			w.dato(t("il_cane"), Component.literal(u.cane()));
		}
		return w.tasto(t("tasto.battuta"), "caccia:vai/battuta").tasto(Component.translatable("trapani_mafia.armi.caccia.tasto.indietro"), "caccia:vai/").pagina("caccia/mattina");
	}

	/** Half past five in a village: one window lit, four cups on the zinc. */
	static Disegno caffe() {
		Disegno d = new Disegno(74);
		int w = Disegno.LARGO;
		d.pieno(0, 0, w, 74, 0x141C30).pieno(0, 30, w, 56, 0x1B2338);
		for (int[] star : new int[][] {{12, 6}, {29, 14}, {47, 5}, {66, 11}, {118, 8}, {139, 15}, {158, 5}, {171, 18}, {92, 4}}) {
			d.pieno(star[0], star[1], star[0] + 1, star[1] + 1, 0xDCE4F4);
		}
		d.poligono(0x0E1424, 0, 34, 24, 24, 52, 31, 84, 21, 128, 32, 180, 23, 180, 40, 0, 40); // the hills
		d.pieno(34, 20, 146, 60, 0x3A3F52).pieno(34, 18, 146, 21, 0x545A70).pieno(42, 27, 138, 58, 0xF2C46A).pieno(42, 27, 138, 30, 0xFBE3A8); // the bar and its light
		d.pieno(60, 21, 120, 26, 0x8C2F2A).scritta(90, 24, "BAR", 0xFBF1DC);
		d.pieno(48, 33, 62, 47, 0x9C6B38).pieno(50, 35, 60, 38, 0x6A4522).pieno(50, 41, 60, 44, 0x6A4522); // shelves
		d.pieno(118, 32, 132, 48, 0xB9BFC4).pieno(120, 35, 130, 39, 0x5B636B).pieno(122, 41, 124, 47, 0x7D868E).pieno(127, 41, 129, 47, 0x7D868E); // the machine
		for (int[] man : new int[][] {{72, 0}, {88, 1}, {105, 0}}) { // three of them, their backs to the cold
			d.pieno(man[0] - 4, 37, man[0] + 4, 58, man[1] == 0 ? 0x5B5E40 : 0x4C5038).pieno(man[0] - 4, 40, man[0] + 4, 45, 0xE67A28).pieno(man[0] - 3, 31, man[0] + 3, 37, 0xC79A78).pieno(man[0] - 4, 29, man[0] + 4, 32, 0x4A443A);
		}
		d.pieno(40, 50, 140, 54, 0xA7AEB4).pieno(40, 54, 140, 60, 0x6E4A2A); // the zinc
		for (int x : new int[] {64, 80, 97, 113}) {
			d.pieno(x, 46, x + 5, 50, 0xF8F4EA).pieno(x + 1, 46, x + 4, 47, 0x4A2A18).linea(0xE8E4DA, x + 2, 44, x + 3, 42, x + 2, 40);
		}
		d.pieno(0, 60, w, 74, 0x2A2E3A).poligono(0x6A5A3A, 42, 60, 138, 60, 156, 74, 24, 74); // the light on the ground
		d.pieno(20, 63, 30, 67, 0xB9763F).pieno(28, 60, 33, 65, 0xB9763F).pieno(29, 57, 30, 60, 0xB9763F).pieno(31, 57, 32, 60, 0xB9763F).pieno(19, 67, 31, 69, 0x8E5528).pieno(32, 63, 35, 65, 0xF0E4D2); // Saitta, lying
		return d;
	}

	static Pagina caffe(Meta m, boolean offered, String dog) {
		Pagina.Penna w = new Pagina.Penna().titolo(t("caffe", m.nome())).disegno(caffe()).testo(t("caffe.testo", dog.isEmpty() ? Mattina.SAITTA : dog));
		if (offered) {
			w.piccolo(t("caffe.offerto"));
		} else {
			w.tasto(t("caffe.offri", Money.format(Mattina.GIRO)), "caccia:esco/offri");
		}
		return w.tasto(t("caffe.andiamo"), "caccia:esco/andiamo").pagina("caccia/caffe");
	}

	/** The line of the posts seen from above: the ribbons of each, the scrub in front, those who come through it; {@code post} one's own, or something else for none. */
	static Disegno piano(int post) {
		Disegno d = new Disegno(84);
		int w = Disegno.LARGO, y = 62, step = 19;
		d.pieno(0, 0, w, 84, 0xE9E3CC).pieno(0, 0, w, y - 6, 0xC9D3A2);
		for (int k = 0; k < 46; k++) { // the scrub
			int x = (k * 37 + 11) % w, z = (k * 23 + 5) % 44;
			d.pieno(x, z + 3, x + 4, z + 6, k % 3 == 0 ? 0x7C9458 : 0x8FA768);
		}
		for (int k = 0; k < 4; k++) { // those with the dogs
			int x = 36 + k * 36;
			d.pieno(x - 2, 6, x + 2, 11, 0xE67A28).pieno(x - 1, 3, x + 1, 6, 0x8A5A3A).linea(0x8A7A5A, x, 14, x, 22).linea(0x8A7A5A, x - 2, 20, x, 22, x + 2, 20);
		}
		double a = Math.toRadians(Battuta.SETTORE);
		for (int k = -Battuta.POSTE / 2; k <= Battuta.POSTE / 2; k++) {
			int x = w / 2 + k * step, r = k == post ? 25 : 12;
			if (k == post) {
				d.poligono(0xF6D9A8, x, y, x - (int) Math.round(r * Math.sin(a)), y - (int) Math.round(r * Math.cos(a)), x + (int) Math.round(r * Math.sin(a)), y - (int) Math.round(r * Math.cos(a)));
			}
			d.linea(0xE0701E, x, y, x - (int) Math.round(r * Math.sin(a)), y - (int) Math.round(r * Math.cos(a))).linea(0xE0701E, x, y, x + (int) Math.round(r * Math.sin(a)), y - (int) Math.round(r * Math.cos(a)));
			d.pieno(x - 3, y - 3, x + 3, y + 3, k == post ? 0xC2453A : 0x4A4F3A).scritta(x, y + 9, String.valueOf(k + Battuta.POSTE / 2 + 1), k == post ? 0xC2453A : 0x4A4234);
		}
		d.pieno(w / 2 - 2, 76, w / 2 + 2, 81, 0x2B4A86); // the leader
		return d;
	}

	/** The next drive, or the one of today. {@code on} its day, -1 for none; {@code missing} the end of the key of what is in the way. */
	static Pagina battuta(Uscita u, Terreno t, long on, String missing, int post, long day, double hour) {
		Pagina.Penna w = new Pagina.Penna().titolo(b("titolo"));
		if (t == null) {
			return w.testo(b("nessuna")).tasto(Component.translatable("trapani_mafia.armi.caccia.tasto.indietro"), "caccia:vai/mattina").pagina("caccia/battuta");
		}
		boolean mine = u.iscritto() == on;
		w.dato(b("specie"), Component.translatable(t.specieKey())).dato(b("dove"), b("campagna", t.nome())).dato(b("quando"), Agenda.data(on)).dato(b("ora"), Component.literal(PaginaCaccia.ora(Battuta.RITROVO)))
				.dato(b("iscritti"), Component.literal(Battuta.iscritti(on) + (mine ? 1 : 0) + "/" + Battuta.MASSIMO));
		w.disegno(piano(mine ? post : 99));
		if (mine) {
			w.buono(b("iscritto", post + Battuta.POSTE / 2 + 1)).piccolo(b("comunicata", on % 1000 * 7 + 113));
			if (on == day && u.firmato()) {
				w.tasto(b("tasto.posta"), "caccia:squadra/posta");
			} else if (on == day && hour >= Battuta.RITROVO - 0.8 && hour < Battuta.FIRME) {
				w.tasto(t("sali"), "caccia:squadra/sali");
			} else if (on > day) {
				w.tasto(b("cancella"), "caccia:squadra/cancella");
			}
		} else if (!missing.isEmpty()) {
			w.male(missing.equals("escluso") || missing.equals("settimana") ? b("manca." + missing) : t("manca." + missing));
		} else if (on - day <= 3 && on > day) {
			w.testo(b("testo")).tasto(b("iscrivi"), "caccia:squadra/iscrivi");
		} else {
			w.piccolo(b("piu_tardi"));
		}
		return w.dato(b("fatte"), Component.literal(String.valueOf(u.battute()))).tasto(Component.translatable("trapani_mafia.armi.caccia.tasto.indietro"), "caccia:vai/mattina").pagina("caccia/battuta");
	}

	/** What the leader reads aloud before anybody goes anywhere. */
	static Pagina regole(int post, boolean vest) {
		Pagina.Penna w = new Pagina.Penna().titolo(b("regole")).testo(b("regole.testo"));
		for (int k = 1; k <= 5; k++) {
			w.testo(Component.literal(k + ". ").append(b("regola." + k)));
		}
		w.disegno(piano(post)).piccolo(b("regole.posta", post + Battuta.POSTE / 2 + 1));
		if (!vest) {
			w.avviso(b("gilet"));
		}
		return w.tasto(b("firma"), "caccia:squadra/firma").pagina("caccia/regole");
	}

	/** Lunch: somebody has kept the pasta in the pot. */
	static Pagina pranzo(Component who, int taken) {
		return new Pagina.Penna().titolo(t("pranzo")).testo(t("pranzo.testo." + (taken > 0 ? "bene" : "niente"), who, taken)).tasto(t("pranzo.siediti"), "caccia:esco/siediti").pagina("caccia/pranzo");
	}
}
