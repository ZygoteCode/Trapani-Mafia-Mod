package it.trapanimafia.armi;

import java.util.Locale;

/**
 * The papers of who hunts and of who shoots at paper (phase 29 [AR-4]): what each is worth, in days of the city. Five years are five cycles of twenty-eight days, and the cards say so; what is renewed every year lasts a cycle, the certificate
 * of the doctor a fortnight, the card of the season until the season is over.
 */
public enum Documento {
	/** The exam before the commission: once for ever. */
	ABILITAZIONE(0, Genere.CACCIA),
	/** The visit: sight, hearing, a sheet of questions. For who asks for a licence. */
	CERTIFICATO_MEDICO(14, Genere.TUTTI),
	/** From the Questore, after the Carabinieri have asked around: to go hunting. */
	PORTO_CACCIA(140, Genere.CACCIA),
	/** The same for the range and the clays. */
	PORTO_SPORTIVO(140, Genere.TIRO),
	/** To buy one thing and take it home: within a week, and it is gone when it has been used. */
	NULLA_OSTA(7, Genere.TIRO),
	/** That one can hold it without anybody having to duck: from the section, checked every year. */
	MANEGGIO(28, Genere.TIRO),
	/** The card of the section. */
	TESSERA(28, Genere.TIRO),
	/** The card of the season, on which one writes the day and what one has taken. */
	TESSERINO(0, Genere.CACCIA),
	/** For the damage one may do: without it one does not go out. */
	ASSICURAZIONE(28, Genere.CACCIA),
	/** To take it from home to the range and back. */
	TRASPORTO(28, Genere.TIRO),
	/** To stand at the door of a bank (phase 29 [AR-41]): signed by the Prefect, two cycles. It is no licence, and gives nothing to carry. */
	DECRETO_GUARDIA(56, Genere.LAVORO);

	/** What one does with it. */
	public enum Genere {
		CACCIA, TIRO, TUTTI, LAVORO
	}

	/** For how many days it is good; 0 when it does not run out by days. */
	public final int giorni;
	public final Genere genere;

	Documento(int days, Genere kind) {
		giorni = days;
		genere = kind;
	}

	/** Whether it is a licence: what the Questore gives, and takes back. */
	public boolean licenza() {
		return this == PORTO_CACCIA || this == PORTO_SPORTIVO;
	}

	public String id() {
		return name().toLowerCase(Locale.ROOT);
	}

	public String key() {
		return "trapani_mafia.armi.documento." + id();
	}

	public static Documento di(String id) {
		return valueOf(id.toUpperCase(Locale.ROOT));
	}
}
