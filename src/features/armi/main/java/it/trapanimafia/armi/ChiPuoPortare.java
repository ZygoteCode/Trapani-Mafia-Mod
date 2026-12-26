package it.trapanimafia.armi;

import it.trapanimafia.armi.Catalogo.Arma;
import it.trapanimafia.armi.Catalogo.Dove;
import it.trapanimafia.armi.Catalogo.Famiglia;

import java.util.Locale;

/**
 * Who may have what with them, where and how (phase 29 [AR-5, AR-19]): the table that the officer at the checkpoint, the gunsmith, the range officer and the forest guard all look at. Everywhere a thing travels unloaded and in its case; out of it
 * it may be only where it is used, by who has the papers for it, at the time for it. Pure.
 */
public final class ChiPuoPortare {
	/** Who has it with them. */
	public enum Chi {
		CIVILE, IN_DIVISA
	}

	/** Where: at home, at the gunsmith's, at the range, at the clays, where one may hunt, where one may not, anywhere else. */
	public enum Luogo {
		CASA, ARMERIA, POLIGONO, PIATTELLI, CACCIA, VIETATO, STRADA;

		Dove dove() {
			return switch (this) {
				case POLIGONO -> Dove.POLIGONO;
				case PIATTELLI -> Dove.PIATTELLI;
				case CACCIA -> Dove.CACCIA;
				default -> null;
			};
		}

		public String key() {
			return "trapani_mafia.armi.luogo." + name().toLowerCase(Locale.ROOT);
		}
	}

	/** What there is to say: yes, or the first thing that is wrong. */
	public enum Perche {
		SI, DI_SERVIZIO, NON_TUA, NON_DENUNCIATA, SENZA_LICENZA, LICENZA_SCADUTA, LICENZA_SOSPESA, FUORI_CUSTODIA, LUOGO_VIETATO, NON_QUI, SENZA_TESSERA, SENZA_MANEGGIO, SENZA_TESSERINO, SENZA_ASSICURAZIONE, SENZA_TRASPORTO, CHIUSA;

		public boolean si() {
			return this == SI;
		}

		public String key() {
			return "trapani_mafia.armi.perche." + name().toLowerCase(Locale.ROOT);
		}
	}

	/**
	 * A case to judge.
	 *
	 * @param custodia unloaded and in its case
	 * @param aperta   whether that is the time for it there: the hours of the range, a day and an hour one may hunt on
	 */
	public record Caso(Chi chi, Documenti carte, Arma arma, int matricola, Luogo luogo, boolean custodia, boolean aperta, long giorno) {
	}

	private ChiPuoPortare() {
	}

	/** Which licence goes with it: the one of who hunts is good for the clays too, the one of the range is good for the two barrels at the clays and not in the country. */
	private static Perche licenza(Caso c) {
		boolean hunting = c.luogo == Luogo.CACCIA, twoBarrels = c.arma.famiglia() == Famiglia.CACCIA;
		Documenti.Stato a = twoBarrels ? c.carte.stato(Documento.PORTO_CACCIA, c.giorno) : Documenti.Stato.MANCA, b = hunting ? Documenti.Stato.MANCA : c.carte.stato(Documento.PORTO_SPORTIVO, c.giorno);
		if (a == Documenti.Stato.VALIDO || b == Documenti.Stato.VALIDO) {
			return Perche.SI;
		}
		return a == Documenti.Stato.SOSPESO || b == Documenti.Stato.SOSPESO ? Perche.LICENZA_SOSPESA : a == Documenti.Stato.SCADUTO || b == Documenti.Stato.SCADUTO ? Perche.LICENZA_SCADUTA : Perche.SENZA_LICENZA;
	}

	/** What is to be said of a case. */
	public static Perche verifica(Caso c) {
		if (c.arma.famiglia() == Famiglia.SERVIZIO) {
			return c.chi == Chi.IN_DIVISA ? Perche.SI : Perche.DI_SERVIZIO;
		}
		Documenti.Detenuta own = c.carte.arma(c.matricola);
		boolean late = own != null && !own.inRegola() && own.resta(c.giorno) < 0;
		if (c.luogo == Luogo.CASA) {
			return late ? Perche.NON_DENUNCIATA : Perche.SI; // at home it may stay with a licence that has run out, once it has been declared
		}
		Dove use = c.luogo.dove();
		if (use == Dove.POLIGONO && !c.arma.dove().contains(use) && c.custodia) {
			return Perche.SI; // left in the rack at the door
		}
		if (use == Dove.POLIGONO && c.arma.dove().contains(use) && !c.custodia) {
			// at the range the section answers for who has its card and its certificate, licence or not
			return !c.carte.ha(Documento.TESSERA, c.giorno) ? Perche.SENZA_TESSERA : !c.carte.ha(Documento.MANEGGIO, c.giorno) ? Perche.SENZA_MANEGGIO : c.aperta ? Perche.SI : Perche.CHIUSA;
		}
		Perche paper = licenza(c);
		if (c.custodia) {
			// on the way: with a licence always; without one only the thing just bought or inherited, home and to be declared; that of the range with the paper for the journey
			if (late) {
				return Perche.NON_DENUNCIATA;
			}
			if (paper.si() && own == null && c.luogo == Luogo.STRADA) {
				return Perche.NON_TUA; // lent, found: it is written down as nobody's, or as somebody else's
			}
			if (paper.si()) {
				return c.arma.famiglia() == Famiglia.TIRO && own != null && own.inRegola() && !c.carte.ha(Documento.TRASPORTO, c.giorno) && c.luogo == Luogo.STRADA ? Perche.SENZA_TRASPORTO : Perche.SI;
			}
			return own != null && !own.inRegola() ? Perche.SI : paper;
		}
		if (use == null || c.luogo == Luogo.VIETATO) {
			return !paper.si() ? paper : c.luogo == Luogo.VIETATO ? Perche.LUOGO_VIETATO : c.luogo == Luogo.ARMERIA ? Perche.SI : Perche.FUORI_CUSTODIA;
		}
		if (!paper.si()) {
			return paper;
		}
		if (!c.arma.dove().contains(use)) {
			return Perche.NON_QUI;
		}
		if (late) {
			return Perche.NON_DENUNCIATA;
		}
		if (use == Dove.CACCIA) {
			return !c.carte.ha(Documento.TESSERINO, c.giorno) ? Perche.SENZA_TESSERINO : !c.carte.ha(Documento.ASSICURAZIONE, c.giorno) ? Perche.SENZA_ASSICURAZIONE : c.aperta ? Perche.SI : Perche.CHIUSA;
		}
		return c.aperta ? Perche.SI : Perche.CHIUSA;
	}
}
