package it.trapanimafia.provincia.podere;

import it.trapanimafia.provincia.Tabella;

import java.util.ArrayList;
import java.util.List;

/**
 * The shelves of a pantry (phase 25 [IT-24, IT-25]): jars and bottles with the day they were put there, and what is still drying or in its salt. They keep for so many days, each kind its own. Saved as its
 * fields. Pure.
 */
public final class Scaffale {
	/** Each as "item|day". */
	public List<String> vasi = new ArrayList<>();
	/** What takes days, as "chain|times|day it is ready". */
	public List<String> attesa = new ArrayList<>();
	public String chi = "";

	public record Vaso(String oggetto, long dal) {
		/** How many days it still keeps; what is not in the data keeps for ever. */
		public long restano(long day) {
			return dal + durata(oggetto) - day;
		}
	}

	public static int posti() {
		return Tabella.intero("dispensa.posti");
	}

	/** How many days a thing keeps on the shelf; 0 for what is not for there. */
	public static int durata(String item) {
		var one = Tabella.ramo("dispensa.durata").getAsJsonObject(item.substring(item.indexOf(':') + 1));
		return one == null ? 0 : one.get("valore").getAsInt();
	}

	public Vaso vaso(int k) {
		String[] w = vasi.get(k).split("\\|");
		return new Vaso(w[0], Long.parseLong(w[1]));
	}

	public boolean mette(String item, long day) {
		return vasi.size() < posti() && durata(item) > 0 && vasi.add(item + "|" + day);
	}

	/** Takes the oldest jar of a kind. @return whether there was one still good */
	public boolean prende(String item, long day) {
		int best = -1;
		for (int k = 0; k < vasi.size(); k++) {
			Vaso v = vaso(k);
			if (v.oggetto.equals(item) && v.restano(day) > 0 && (best < 0 || v.dal < vaso(best).dal)) {
				best = k;
			}
		}
		if (best >= 0) {
			vasi.remove(best);
		}
		return best >= 0;
	}

	/** Throws away what has gone off. @return how many jars */
	public int pulisce(long day) {
		int before = vasi.size();
		vasi.removeIf(s -> new Vaso(s.split("\\|")[0], Long.parseLong(s.split("\\|")[1])).restano(day) <= 0);
		return before - vasi.size();
	}

	/** Begins something that takes its days. */
	public void comincia(Catena what, int times, long day) {
		attesa.add(what.id() + "|" + times + "|" + (day + what.giorni()));
	}

	/** What is ready of what was waiting: each chain with how many times. */
	public List<String[]> pronte(long day) {
		List<String[]> out = new ArrayList<>();
		attesa.removeIf(s -> {
			String[] w = s.split("\\|");
			boolean ready = day >= Long.parseLong(w[2]);
			if (ready) {
				out.add(w);
			}
			return ready;
		});
		return out;
	}

	/** Which piece it looks like: empty shelves, or fuller and fuller. */
	public String pezzo() {
		return "dispensa_casa_" + (vasi.isEmpty() ? 0 : Math.min(3, 1 + vasi.size() * 3 / posti()));
	}
}
