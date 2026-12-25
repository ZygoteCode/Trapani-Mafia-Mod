package it.trapanimafia.provincia.podere;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.economy.Money;
import it.trapanimafia.provincia.Tabella;
import it.trapanimafia.realestate.compra.Pagina;
import net.minecraft.network.chat.Component;

/** The sheet of a cellar (phase 25 [IT-20]): the barrels one by one, what each waits for, what it is worth. Pure. */
final class PaginaCantina {
	static final String K = "trapani_mafia.cantina_propria.";

	private PaginaCantina() {
	}

	static Component t(String key, Object... args) {
		return Component.translatable(K + key, args);
	}

	private static String euro(String name) {
		return Money.format(Tabella.cents("cantina." + name));
	}

	private static Component giorni(long n) {
		return PaginaTerre.giorni(Math.max(1, n));
	}

	/** What the bottles of a barrel leave when they are all sold, glass and corks paid. */
	static long ricavo(Botte b, long day) {
		return Tabella.intero("cantina.bottiglie") * (b.bottiglia(day) - Tabella.cents("cantina.imbottigliare"));
	}

	static Component nome(Botte b, long day) {
		return t("vino." + b.nome(day), PaginaTerre.t("varieta." + b.varieta));
	}

	static Pagina di(Podere o, long day) {
		Pagina.Penna w = new Pagina.Penna().titolo(t("titolo", PaginaTerre.nome(o.dove())));
		Cantina c = o.cantina;
		if (c == null) {
			w.testo(t("come", Tabella.intero("cantina.chili"), Tabella.intero("cantina.bottiglie")));
			w.tasto(t("tasto.apri", euro("apertura")), "cantina:apri");
			return w.pagina("cantina");
		}
		w.dato(t("uva"), PaginaTerre.t("chili", PaginaTerre.numero(o.cassette)));
		if (c.botti.size() < c.posti && o.cassette >= Tabella.intero("cantina.chili")) {
			w.tasto(t("tasto.pigia", Math.min(c.posti - c.botti.size(), o.cassette / Tabella.intero("cantina.chili"))), "cantina:pigia");
		}
		boolean working = c.botti.stream().anyMatch(b -> b.fase.equals(Botte.FERMENTA));
		if (working && c.botti.stream().anyMatch(b -> b.fase.equals(Botte.FERMENTA) && b.visto != day)) {
			w.avviso(t("bolle"));
			w.tasto(t("tasto.cura"), "cantina:cura");
		} else if (working) {
			w.buono(t("curato"));
		}
		if (c.botti.stream().anyMatch(b -> b.fase.equals(Botte.FERMENTA) && day - b.dal <= 1) && c.mosto != Math.floorDiv(day, (long) CityCalendar.CYCLE)) {
			w.tasto(t("tasto.mosto"), "cantina:mosto");
		}
		for (int k = 0; k < c.posti; k++) {
			w.riga();
			if (k >= c.botti.size()) {
				w.piccolo(t("vuota", k + 1));
				continue;
			}
			botte(w, c.botti.get(k), k, day);
		}
		w.riga();
		if (c.posti < Cantina.massimo()) {
			w.tasto(t("tasto.botte", euro("botte")), "cantina:botte");
		}
		return w.tasto(t("tasto.podere"), "cantina:podere").pagina("cantina");
	}

	private static void botte(Pagina.Penna w, Botte b, int k, long day) {
		w.testo(t("botte", k + 1, PaginaTerre.t("varieta." + b.varieta)));
		switch (b.fase) {
			case Botte.FERMENTA -> {
				w.dato(t("giorno"), Component.literal(String.valueOf(day - b.dal + 1)));
				if (b.siTravasa(day)) {
					long left = Tabella.intero("cantina.travaso_a") - (day - b.dal);
					w.avviso(left >= 0 ? t("travasa", giorni(left + 1)) : t("travasa_tardi"));
					w.tasto(t("tasto.fermo"), "cantina:fermo:" + k);
					w.tasto(t("tasto.liquoroso", euro("acquavite")), "cantina:liquoroso:" + k);
					w.piccolo(t(b.tardi >= 3 ? "uva_tardi" : "uva_presto"));
				}
			}
			case Botte.RIPOSA -> w.piccolo(t("riposa", giorni(Tabella.intero("cantina.riposo") - (day - b.dal))));
			case Botte.ACETO -> {
				w.male(t("aceto"));
				w.tasto(t("tasto.aceto", Money.format(ACETO)), "cantina:vendi:" + k);
			}
			default -> {
				if (!b.vino(day)) {
					w.piccolo(t("invecchia", giorni(CityCalendar.CYCLE - (day - b.dal))));
					return;
				}
				w.dato(nome(b, day), b.liquoroso ? t(b.anni(day) == 1 ? "anno" : "anni", b.anni(day)) : Component.empty());
				w.dato(t("qualita"), Component.literal(Math.round(b.qualita) + "/100"));
				if (b.assaggiato) {
					if (b.denominazione) {
						w.buono(t("denominazione"));
					} else {
						w.piccolo(t("bocciato"));
					}
				} else {
					w.tasto(t("tasto.assaggio", euro("assaggio")), "cantina:assaggio:" + k);
				}
				w.dato(t("bottiglia"), Component.literal(Money.format(b.bottiglia(day))));
				w.tasto(t("tasto.vendi", Tabella.intero("cantina.bottiglie"), Money.format(ricavo(b, day))), "cantina:vendi:" + k);
			}
		}
	}

	/** What somebody gives for a barrel of vinegar. */
	static final long ACETO = 6_000;
}
