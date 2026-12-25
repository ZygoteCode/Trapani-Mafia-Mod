package it.trapanimafia.provincia.fiera;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** Who plays at the fair (phase 25 [IT-54]): the year they are down for, what they show, what they have sold; the diplomas of the years. Saved as its fields; money in cents. Pure. */
public final class Iscrizione {
	/** A place a jury has given. */
	public static final class Premio {
		public long anno;
		public String comune = "", genere = "";
		public int posto, punti;
	}

	/** The day of the fair one is down for, or -1; what kind of thing; which stand of those kept for who plays. */
	public long giorno = -1;
	public String genere = "vino";
	public int numero;
	/** What is on the table, how much has been shown in all, how many different things. */
	public Map<String, Integer> merce = new TreeMap<>();
	public int mostrati, venduti;
	public List<String> generi = new ArrayList<>();
	public long incasso;
	public boolean giudicato;
	public List<Premio> premi = new ArrayList<>();

	/** One is down for a fair. */
	public void prenota(long day, String kind, int number) {
		giorno = day;
		genere = kind;
		numero = number;
		merce.clear();
		generi.clear();
		mostrati = venduti = 0;
		incasso = 0;
		giudicato = false;
	}

	public int sulTavolo() {
		return merce.values().stream().mapToInt(Integer::intValue).sum();
	}

	/** Some goods go on the table. */
	public void mostra(String item, int n) {
		if (n > 0) {
			merce.merge(item, n, Integer::sum);
			mostrati += n;
			if (!generi.contains(item)) {
				generi.add(item);
			}
		}
	}

	/** Somebody buys a piece. */
	public void vende(String item, long cents) {
		if (merce.merge(item, -1, Integer::sum) <= 0) {
			merce.remove(item);
		}
		venduti++;
		incasso += cents;
	}

	/** The jury has spoken. */
	public Premio premio(long year, String town, int place, int marks) {
		Premio one = new Premio();
		one.anno = year;
		one.comune = town;
		one.genere = genere;
		one.posto = place;
		one.punti = marks;
		premi.addFirst(one);
		while (premi.size() > 6) {
			premi.removeLast();
		}
		giudicato = true;
		return one;
	}
}
