package it.trapanimafia.provincia.impresa;

import it.trapanimafia.world.gen.CityHash;

/** An invoice (phase 25 [IT-37]): its number, whom it is for, how much, by when; and who pays on the day, who later, who only when asked, and who never. Saved as its fields; money in cents. Pure. */
public final class Fattura {
	/** Who has it to pay: a kind of client, in a town. */
	public String cliente = "", comune = "";
	public int numero, solleciti;
	public long cents, emessa, scade;
	/** Taken to a lawyer, since a day, or -1. */
	public long legale = -1;

	/** What a day brings: nothing yet, the money, or the end of any hope. */
	public enum Esito {
		ATTESA, PAGATA, PERSA
	}

	public static Fattura di(int number, String client, String town, long cents, long day) {
		Fattura f = new Fattura();
		f.numero = number;
		f.cliente = client;
		f.comune = town;
		f.cents = cents;
		f.emessa = day;
		f.scade = day + (long) Forma.numero("fattura_giorni");
		return f;
	}

	private long tiro(int salt, long of) {
		return Math.floorMod(CityHash.mix(numero * 7_919L + comune.hashCode() * 31L + cliente.hashCode() * 17L + emessa * 101 + salt), of);
	}

	/** What kind of payer it is: 0 pays in time, 1 some days late, 2 only when asked, 3 not even then. */
	public int pagatore() {
		long t = tiro(1, 100);
		return t < 60 ? 0 : t < 82 ? 1 : t < 95 ? 2 : 3;
	}

	/** With the interest of who pays late. */
	public long dovuto(long day) {
		return day <= scade + 3 ? cents : Math.round(cents * (100 + Forma.numero("fattura_mora_percento")) / 100);
	}

	public Esito giorno(long day) {
		if (legale >= 0) {
			return day - legale < 6 ? Esito.ATTESA : tiro(5, 100) < 72 ? Esito.PAGATA : Esito.PERSA;
		}
		return switch (pagatore()) {
			case 0 -> day >= scade - tiro(2, 3) ? Esito.PAGATA : Esito.ATTESA;
			case 1 -> day >= scade + 2 + tiro(3, 5) - solleciti * 2L ? Esito.PAGATA : Esito.ATTESA;
			case 2 -> solleciti > 0 && day >= scade + 1 + tiro(4, 3) ? Esito.PAGATA : Esito.ATTESA;
			default -> Esito.ATTESA;
		};
	}

	public boolean scaduta(long day) {
		return day > scade;
	}
}
