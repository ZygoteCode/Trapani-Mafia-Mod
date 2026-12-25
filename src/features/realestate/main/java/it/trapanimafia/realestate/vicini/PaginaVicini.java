package it.trapanimafia.realestate.vicini;

import it.trapanimafia.economy.Money;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.realestate.vicini.Vicinato.Favore;
import it.trapanimafia.realestate.vicini.Vicinato.Lite;
import it.trapanimafia.realestate.vicini.Vicinato.Via;
import net.minecraft.network.chat.Component;

/** The pages of the neighbours and of the public housing (phase 21). Pure. */
public final class PaginaVicini {
	static final String K = "trapani_mafia.vicini.";

	private PaginaVicini() {
	}

	static Component t(String key, Object... args) {
		return Component.translatable(K + key, args);
	}

	/** @param door whether one is before the front door; {@code keeper} whether the building has a doorman */
	public static Pagina di(Vicinato v, String label, int esteem, boolean door, boolean keeper, long day) {
		return di(v, label, esteem, door, keeper, false, day);
	}

	/** @param lodge whether one may take the doorman's place now */
	public static Pagina di(Vicinato v, String label, int esteem, boolean door, boolean keeper, boolean lodge, long day) {
		Pagina.Penna p = new Pagina.Penna();
		p.titolo(Component.literal(label));
		p.dato(Component.translatable("trapani_mafia.abitare.stima"), Component.translatable("trapani_mafia.abitare." + (esteem >= 75 ? "stima.ottima" : esteem >= 55 ? "stima.buona" : esteem >= 35 ? "stima.cosi" : "stima.pessima")));
		p.piccolo(t(v.saluto() >= day ? "salutato" : "saluta"));
		if (keeper) {
			p.piccolo(t("portiere"));
		}
		if (lodge) {
			p.tasto(t("tasto.portineria"), "vicini:portineria");
		}
		if (v.chiavi()) {
			p.buono(t("chiavi"));
		}
		p.riga();
		p.titolo(t("favori"));
		if (v.favore() < 0) {
			p.piccolo(t("favori.nessuno", v.fatti()));
		} else {
			p.testo(t("favore." + Favore.values()[v.favore()].key()));
			if (door) {
				p.tasto(t("tasto.favore"), "vicini:favore");
			} else {
				p.avviso(t("al_portone"));
			}
		}
		p.riga();
		p.titolo(t("silenzio"));
		p.piccolo(t("silenzio.ore"));
		if (v.rumori() > 0) {
			p.male(t("rumori", v.rumori()));
		}
		if (v.lite() >= 0) {
			p.riga();
			p.titolo(t("lite"));
			p.male(t("lite." + Lite.values()[v.lite()].key()));
			for (Via w : Via.values()) {
				if (v.puo(w)) {
					p.tasto(w.costo == 0 ? t("tasto." + w.key()) : t("tasto." + w.key(), Money.format(w.costo)), "vicini:via:" + w.name());
				} else if (v.provata(w)) {
					p.piccolo(t("provata." + w.key()));
				}
			}
		}
		p.riga();
		p.tasto(Component.translatable("trapani_mafia.abitare.tasto.torna"), "vicini:torna");
		return p.pagina("vicini");
	}

	public static Pagina popolare(CasaPopolare c, boolean entitled, long day) {
		Pagina.Penna p = new Pagina.Penna();
		p.titolo(t("popolare"));
		p.testo(t("popolare.che", Money.format(CasaPopolare.CANONE)));
		if (c != null) {
			p.dato(t("popolare.punti"), Component.literal(String.valueOf(c.punti())));
			p.dato(t("popolare.davanti"), Component.literal(String.valueOf(c.davanti(day))));
			p.piccolo(t("popolare.attesa"));
		} else if (entitled) {
			p.tasto(t("tasto.domanda"), "popolare:domanda");
		} else {
			p.piccolo(t("popolare.non_spetta", Money.format(CasaPopolare.LIMITE)));
		}
		return p.pagina("popolare");
	}
}
