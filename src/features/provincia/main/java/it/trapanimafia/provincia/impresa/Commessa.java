package it.trapanimafia.provincia.impresa;

/** An order by the case (phase 25 [IT-37, IT-38]): so many pieces for a client of a town by a day, at a price a little under that of the shelf. Saved as its fields; money in cents. Pure. */
public final class Commessa {
	/** Who buys by the case: no names, only what they are. */
	public static final java.util.List<String> CLIENTI = java.util.List.of("alimentari", "trattoria", "albergo", "gastronomia", "mensa", "fuori");
	private static final java.util.List<String> RICORDI = java.util.List.of("ricordi", "albergo", "museo", "fuori"), GITE = java.util.List.of("albergo", "agenzia", "scuola");

	/** Those of a trade: nobody buys coral for a school canteen. */
	public static java.util.List<String> clienti(Settore s) {
		return switch (s) {
			case CORALLO, MARMO -> RICORDI;
			case BARCHE -> GITE;
			default -> CLIENTI;
		};
	}

	public String cliente = "", comune = "";
	public int pezzi;
	public long cents, dal, entro;
	public boolean accettata;
}
