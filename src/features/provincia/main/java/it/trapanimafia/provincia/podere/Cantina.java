package it.trapanimafia.provincia.podere;

import it.trapanimafia.provincia.Tabella;

import java.util.ArrayList;
import java.util.List;

/** A small cellar beside a vineyard (phase 25 [IT-20]): some barrels, each with its wine, and the bottles that have come out of them. Saved with the farm, as its fields. Pure. */
public final class Cantina {
	public List<Botte> botti = new ArrayList<>();
	/** How many barrels there are, full or empty. */
	public int posti = 1;
	/** The last day the must has been put by for the mostarda, by year. */
	public long mosto = Long.MIN_VALUE;

	public static int massimo() {
		return Tabella.intero("cantina.botti");
	}

	public void avanza(long day) {
		botti.forEach(b -> b.avanza(day));
	}

	/** Treads the grapes: a barrel for so many kilos. @return how many barrels have been filled */
	public int pigia(Podere farm, long day) {
		int each = Tabella.intero("cantina.chili"), n = 0;
		while (botti.size() < posti && farm.cassette >= each) {
			botti.add(Botte.nuova(farm.dove().varieta(), farm.salute, farm.qualita(day), farm.tardi(farm.colte), day));
			farm.cassette -= each;
			n++;
		}
		return n;
	}

	/** Looks at all that is working. @return how many */
	public int cura(long day) {
		return (int) botti.stream().filter(b -> b.cura(day)).count();
	}
}
