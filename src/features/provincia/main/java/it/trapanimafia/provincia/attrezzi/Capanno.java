package it.trapanimafia.provincia.attrezzi;

import java.util.ArrayList;
import java.util.List;

/** What hangs in a tool shed (phase 25 [IT-5]): the tools of one person, as worn as they were left. Saved as its fields. Pure. */
public final class Capanno {
	/** How many there is room for. */
	public static final int POSTI = 10;

	/** Each as "item|strokes". */
	public List<String> dentro = new ArrayList<>();

	public boolean mette(Attrezzo tool, int worn) {
		if (dentro.size() >= POSTI) {
			return false;
		}
		return dentro.add(tool.id + "|" + worn);
	}

	/** One of them and how worn it is; null for none. */
	public record Voce(Attrezzo attrezzo, int consumo) {
	}

	public Voce guarda(int k) {
		if (k < 0 || k >= dentro.size()) {
			return null;
		}
		String[] w = dentro.get(k).split("\\|");
		Attrezzo tool = Attrezzo.di(w[0]);
		return tool == null ? null : new Voce(tool, Integer.parseInt(w[1]));
	}

	public Voce prende(int k) {
		Voce v = guarda(k);
		if (v != null) {
			dentro.remove(k);
		}
		return v;
	}
}
