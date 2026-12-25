package it.trapanimafia.provincia.vendita;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.provincia.Tabella;

import java.util.Map;
import java.util.TreeMap;

/**
 * The notebook of who sells what they grow (phase 25 [IT-29]): what one has picked or made and not sold yet, what one has sold in the year, of one's own and of others. Who sells straight from the field may
 * sell something of others too, but it must be the smaller part; when it is not the market police says so, then fines, then sends away. Saved as its fields; money in cents. Pure.
 */
public final class Registro {
	/** Nobody keeps more than that of one thing. */
	private static final int TIENE = 999;

	/** What one has of one's own, by thing. */
	public Map<String, Integer> miei = new TreeMap<>();
	public long anno = Long.MIN_VALUE, propri, altrui, scorsoPropri, scorsoAltrui;
	/** How many times one has been told off, and when the last; until when one may not sell at a market. */
	public int richiami;
	public long ultimo = -1, fermo = -1;

	/** The year has turned: one begins again; after a year without trouble the old warnings are forgotten. */
	public void giorno(long day) {
		long year = Math.floorDiv(day, (long) CityCalendar.CYCLE);
		if (anno != year) {
			boolean next = anno == year - 1;
			scorsoPropri = next ? propri : 0;
			scorsoAltrui = next ? altrui : 0;
			propri = altrui = 0;
			anno = year;
		}
		if (richiami > 0 && day - ultimo > CityCalendar.CYCLE) {
			richiami = 0;
		}
	}

	public void produce(String item, int n) {
		if (n > 0) {
			miei.merge(item, n, (a, b) -> Math.min(TIENE, a + b));
		}
	}

	public int ho(String item) {
		return miei.getOrDefault(item, 0);
	}

	/** Some of one's own goes on a stand of one's own, or comes back from it. */
	public void sposta(String item, int n) {
		if (n > 0) {
			produce(item, n);
		} else if (n < 0 && ho(item) > 0 && miei.merge(item, Math.max(n, -ho(item)), Integer::sum) <= 0) {
			miei.remove(item);
		}
	}

	/** Money for one's own, sold where nothing else is. */
	public void ricava(long cents, long day) {
		giorno(day);
		propri += cents;
	}

	/** So many pieces are sold: one's own first. @return how many were one's own */
	public int vende(String item, int n, long each, long day) {
		giorno(day);
		int own = Math.min(n, ho(item));
		if (own > 0) {
			if (miei.merge(item, -own, Integer::sum) <= 0) {
				miei.remove(item);
			}
		}
		propri += own * each;
		altrui += (n - own) * each;
		return own;
	}

	/** How much of what one has sold in the year was one's own, in hundredths. */
	public int quota() {
		return propri + altrui == 0 ? 100 : (int) Math.floorDiv(propri * 100, propri + altrui);
	}

	public boolean prevale() {
		return quota() >= Tabella.intero("vendita.prevalenza");
	}

	public boolean fermo(long day) {
		return day < fermo;
	}

	/**
	 * The market police looks at the papers.
	 *
	 * @param trader whether one has an enterprise, or the permit of the town: then one may sell what one likes
	 * @return bene, commerciante, richiamo, multa, fermo
	 */
	public String controlla(long day, boolean trader) {
		giorno(day);
		if (trader) {
			return "commerciante";
		}
		if (prevale()) {
			return "bene";
		}
		richiami++;
		ultimo = day;
		if (richiami == 1) {
			return "richiamo";
		}
		if (richiami == 2) {
			return "multa";
		}
		fermo = day + Tabella.intero("vendita.fermo_giorni");
		return "fermo";
	}
}
