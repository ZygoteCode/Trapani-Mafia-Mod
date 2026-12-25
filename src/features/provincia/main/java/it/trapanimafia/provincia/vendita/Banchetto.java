package it.trapanimafia.provincia.vendita;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.core.provincia.Tempo;
import it.trapanimafia.provincia.Tabella;
import it.trapanimafia.provincia.vendita.Domanda.Genere;
import it.trapanimafia.world.gen.CityHash;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * The little stand before the gate of a farm (phase 25 [IT-30]): «ortaggi del giorno», the crates, a tin with a slit for the money and nobody to watch over it. Who passes takes and pays, nearly always. The
 * more days it has something on it, the more people know that it is there. It lives a day at a time. Saved as its fields; money in cents. Pure.
 */
public final class Banchetto {
	public String chi = "", nome = "", comune = "";
	public Map<String, Integer> merce = new TreeMap<>(), prezzi = new TreeMap<>();
	/** What is in the tin; how many pieces have gone since it was last emptied; how many of these nobody has paid for. */
	public long cassetta;
	public int presi, nonPagati;
	/** Whether one packs the boxes of Saturday; how many families have asked for one; how many boxes went last Saturday, how many families found none. */
	public boolean cassette;
	public int famiglie, consegnate, deluse;
	/** What goes in a box: so many pieces, of so many kinds at least. */
	public static final int IN_CASSETTA = 4, GENERI = 3;
	/** How well known it is, to a hundred; the last day lived. */
	public double noto;
	public long giorno;

	/** One thing that has been sold in a day, for the notebook and the market of the town. */
	public record Venduto(String item, int pezzi, long cents, int pct) {
	}

	public static Banchetto nuovo(String who, String name, String town, long day) {
		Banchetto b = new Banchetto();
		b.chi = who;
		b.nome = name;
		b.comune = town;
		b.giorno = day;
		return b;
	}

	public int pezzi() {
		return merce.values().stream().mapToInt(Integer::intValue).sum();
	}

	/** How full it looks: nothing, a little, half, full. */
	public String pezzo() {
		int n = pezzi();
		return "banchetto_podere_" + (n == 0 ? 0 : n < 24 ? 1 : n < 72 ? 2 : 3);
	}

	public int pct(String item) {
		return prezzi.getOrDefault(item, 100);
	}

	/** How many more of a thing find room. */
	public int posto(String item) {
		int each = Tabella.intero("vendita.banchetto_pezzi");
		return merce.containsKey(item) ? each - merce.get(item) : merce.size() < Tabella.intero("vendita.banchetto_generi") ? each : 0;
	}

	private long tiro(long day, int salt) {
		return Math.floorMod(CityHash.mix(chi.hashCode() * 31L + comune.hashCode() + salt * 7_919L ^ day * 0x9E3779B97F4A7C15L), 1_000L);
	}

	/** How many people pass and stop on a day. */
	double passano(long day) {
		Comuni.Profilo c = Comuni.of(comune);
		double town = c == null ? 1 : Math.clamp(Math.pow(c.abitanti() / 10_000.0, 0.25), 0.6, 1.6);
		int weekday = CityCalendar.weekday(day);
		return (4 + noto * 0.14) * town * (weekday == 6 ? 1.9 : weekday == 5 ? 1.5 : 1) * (0.85 + tiro(day, 1) / 3_300.0);
	}

	/**
	 * Lives until a day.
	 *
	 * @param worth what a piece is worth there, in cents, before one's own price
	 * @return what has been sold, thing by thing
	 */
	public List<Venduto> fino(long day, java.util.function.ToLongFunction<String> worth) {
		List<Venduto> out = new ArrayList<>();
		for (long d = Math.max(giorno + 1, day - 28); d <= day; d++) {
			avanza(d, worth, out);
		}
		giorno = Math.max(giorno, day);
		return out;
	}

	/** Saturday: a box for each family that has asked for one, of the things there is most of. Who finds none does not come back; who is content tells somebody. */
	private void sabato(List<Venduto> out) {
		consegnate = deluse = 0;
		int asked = famiglie;
		for (int k = 0; k < asked; k++) {
			List<String> kinds = merce.entrySet().stream().sorted(Map.Entry.<String, Integer>comparingByValue().reversed().thenComparing(Map.Entry.comparingByKey())).map(Map.Entry::getKey).toList();
			if (kinds.size() < GENERI || pezzi() < IN_CASSETTA) {
				deluse++;
				famiglie--;
				continue;
			}
			long each = Tabella.cents("vendita.cassetta") / IN_CASSETTA;
			for (int n = 0; n < IN_CASSETTA; n++) {
				String item = kinds.get(n % GENERI);
				if (!merce.containsKey(item)) {
					item = merce.keySet().iterator().next();
				}
				toglie(item, 1);
				out.add(new Venduto(item, 1, each, 100));
			}
			cassetta += Tabella.cents("vendita.cassetta");
			presi += IN_CASSETTA;
			consegnate++;
		}
		if (deluse == 0 && noto >= 30) {
			famiglie = Math.min(Tabella.intero("vendita.famiglie"), famiglie + (noto >= 70 ? 2 : 1));
		}
	}

	private void avanza(long day, java.util.function.ToLongFunction<String> worth, List<Venduto> out) {
		if (cassette && CityCalendar.weekday(day) == 5) {
			sabato(out);
		}
		if (merce.isEmpty()) {
			noto = Math.max(0, noto - 3);
			return;
		}
		noto = Math.min(100, noto + 4);
		double rain = Tempo.di(day).pioggia();
		boolean feast = CityCalendar.holiday(day);
		double people = passano(day), all = 0;
		Map<String, Double> wish = new TreeMap<>();
		for (String item : merce.keySet()) {
			Genere g = Domanda.di(item);
			double w = Domanda.voglia(g, Tempo.mese(day), rain, feast) * Domanda.prezzo(g, pct(item));
			wish.put(item, w);
			all += w;
		}
		// with more kinds on the table one stops more gladly, but one does not buy six times as much
		double take = people * all / merce.size() * (0.8 + 0.12 * merce.size());
		int salt = 10;
		for (Map.Entry<String, Double> e : wish.entrySet()) {
			String item = e.getKey();
			int have = merce.get(item);
			double want = take * e.getValue() / all;
			int n = Math.min(have, (int) Math.floor(want + tiro(day, salt++) / 1_000.0));
			if (n <= 0) {
				continue;
			}
			int free = tiro(day, salt++) < n * Tabella.intero("vendita.onesta") * 10L ? 1 : 0;
			long each = Math.max(1, Math.round(worth.applyAsLong(item) * pct(item) / 100.0)), cents = each * (n - free);
			cassetta += cents;
			presi += n;
			nonPagati += free;
			toglie(item, n);
			out.add(new Venduto(item, n - free, cents, pct(item)));
		}
		for (String item : List.copyOf(merce.keySet())) { // what does not keep
			if (Domanda.fresca(item)) {
				toglie(item, (int) Math.floor(merce.get(item) * Tabella.intero("vendita.avvizzisce") / 100.0 + 0.5));
			}
		}
	}

	private void toglie(String item, int n) {
		if (n > 0 && merce.merge(item, -n, Integer::sum) <= 0) {
			merce.remove(item);
		}
	}

	/** Puts some of a thing on it. @return how many have found room */
	public int mette(String item, int n) {
		int in = Math.clamp(n, 0, posto(item));
		if (in > 0) {
			merce.merge(item, in, Integer::sum);
		}
		return in;
	}

	/** Takes a piece away: who owns it, or who buys it. */
	public boolean prende(String item, int n) {
		if (merce.getOrDefault(item, 0) < n) {
			return false;
		}
		toglie(item, n);
		return true;
	}
}
