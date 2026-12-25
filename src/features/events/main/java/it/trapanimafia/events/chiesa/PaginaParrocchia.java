package it.trapanimafia.events.chiesa;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.economy.Money;
import it.trapanimafia.world.guide.Anno;
import it.trapanimafia.events.chiesa.Parrocchie.Chiesa;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.world.guide.Messe;
import it.trapanimafia.world.guide.Orari;
import net.minecraft.network.chat.Component;

import java.util.List;

/** The board of a parish, close up (phase 23 [CC-48]): the masses, what there is this week, the larder and how one can help. Pure. */
public final class PaginaParrocchia {
	static final String K = "trapani_mafia.parrocchia.";
	public static final long[] OFFERTE = {500, 2_000};

	private PaginaParrocchia() {
	}

	static Component t(String key, Object... args) {
		return Component.translatable(K + key, args);
	}

	static String ore(double[] hours) {
		StringBuilder out = new StringBuilder();
		for (double h : hours) {
			out.append(out.isEmpty() ? "" : ", ").append(Orari.clock(h));
		}
		return out.toString();
	}

	static Component giorno(long day) {
		return Component.translatable("trapani_mafia.compra.giorno." + CityCalendar.weekday(day));
	}

	/** @param doing what the player is doing for the parish now, or null; {@code hard} whether they are in difficulty themselves; {@code food} how many things to eat they have in the bag; {@code sheet} what is written for this week */
	public static Pagina di(Chiesa c, Dispensa d, Giro doing, boolean hard, int food, Sacrestia turno, List<Component> sheet, long day, double hour) {
		Pagina.Penna p = new Pagina.Penna();
		p.titolo(c.nome().isEmpty() ? Component.translatable("trapani_mafia.messa.chiesa") : Component.literal(c.nome()));
		Anno.Momento moment = Anno.momento(day);
		p.piccolo(moment != null ? t("momento." + moment.key()) : t("tempo." + Anno.stagione(day).key()));
		var priest = Clero.parroco(c);
		if (priest != null) {
			p.dato(t("parroco"), Component.literal("don " + priest.fullName()));
			int more = Clero.chiese(priest).size() - 1;
			if (more > 0) {
				p.piccolo(t(more == 1 ? "parroco.altra" : "parroco.altre", more));
			}
		}
		double[] today = Messe.ore(c.comunita(), c.ref(), day);
		p.dato(t("messe_oggi"), Component.literal(today.length == 0 ? "—" : ore(today)));
		long sunday = day + 6 - CityCalendar.weekday(day);
		p.dato(t("messe_domenica"), Component.literal(ore(Messe.ore(c.comunita(), c.ref(), sunday))));
		p.piccolo(t("verosimili"));
		int told = 0;
		for (long k = day; k < day + 7; k++) {
			Messe.Cerimonia x = Messe.cerimonia(c.comunita(), c.ref(), k);
			if (x != null) {
				p.testo(t("cerimonia." + x.tipo().key(), giorno(k), Orari.clock(x.ora())));
				told++;
			}
		}
		if (told == 0) {
			p.piccolo(t("cerimonia.nessuna"));
		}
		if (!sheet.isEmpty()) {
			p.riga();
			p.titolo(t("foglio"));
			sheet.forEach(p::testo);
		}
		long feast = Rione.prossima(c, day);
		if (feast >= 0) {
			p.riga();
			p.titolo(t(feast == day ? "festa.oggi" : "festa.quando", giorno(feast)));
			long raised = Rione.raccolta(c, feast, day);
			p.testo(t("festa.livello." + Rione.livello(raised)));
			if (feast > day) {
				p.dato(t("festa.raccolti"), Component.literal(Money.format(raised) + " / " + Money.format(Rione.COSTO)));
				p.tasto(t("tasto.festa", Money.format(1_000)), "parrocchia:festa");
			}
		}
		p.riga();
		p.titolo(t("dispensa"));
		p.testo(t("dispensa.che", Dispensa.famiglie(c.ref(), day)));
		int state = d.stato(c.ref(), day);
		switch (state) {
			case 0 -> p.male(t("dispensa.0"));
			case 1 -> p.avviso(t("dispensa.1"));
			default -> p.buono(t("dispensa." + state));
		}
		for (long cents : OFFERTE) {
			p.tasto(t("tasto.offri", Money.format(cents)), "parrocchia:offri:" + cents);
		}
		if (food > 0) {
			p.tasto(t("tasto.spesa", food), "parrocchia:spesa");
		}
		p.riga();
		p.titolo(t("dare_una_mano"));
		if (doing != null) {
			p.testo(t(!doing.tipo().equals("invenduto") ? "giro." + doing.tipo() : doing.tappe().size() > 1 ? "giro.tappe" : "giro.ultima", doing.tappe().size() - 1, doing.tappe().getLast().nome()));
			p.tasto(t("tasto.lascia"), "parrocchia:lascia");
		} else {
			if (hour >= Giro.DALLE - 1 && hour < Giro.ALLE) {
				p.tasto(t("tasto.invenduto"), "parrocchia:invenduto");
			} else {
				p.piccolo(t("invenduto.quando"));
			}
			if (hour >= 9 && hour < 19) {
				p.tasto(t("tasto.pacco"), "parrocchia:pacco");
			}
		}
		if (turno == null && hour >= 6 && hour < 18) {
			p.tasto(t("tasto.sacrestia"), "parrocchia:sacrestia");
		} else if (turno != null && turno.parrocchia() == c.ref()) {
			p.riga();
			p.titolo(t("sacrestia"));
			for (Sacrestia.Compito x : Sacrestia.Compito.values()) {
				if (turno.fatto(x)) {
					p.buono(t("compito." + x.key()));
				} else if (turno.ora(x, hour) && x != Sacrestia.Compito.SPAZZARE) {
					p.tasto(t("compito." + x.key()), "parrocchia:compito:" + x.key());
				} else {
					p.dato(t("compito." + x.key()), t("compito." + x.key() + ".quando"));
				}
			}
		}
		p.tasto(t("tasto.rete"), "parrocchia:rete");
		if (hard) {
			p.riga();
			p.titolo(t("ascolto"));
			p.testo(t("ascolto.che"));
			p.tasto(t("tasto.ascolto"), "parrocchia:ascolto");
		}
		return p.pagina("parrocchia");
	}
}
