package it.trapanimafia.provincia.orto;

import java.util.ArrayList;
import java.util.List;

/**
 * The garden at home (phase 25 [IT-1]): up to sixteen planters, put where one likes in the courtyard or on the terrace, one by one; each is a bed as those of the Comune. The rain and the pipes fill a
 * tank only where there is one. Saved as its fields. Pure.
 */
public final class OrtoCasa {
	public Orto orto;
	/** Where each planter stands, in the order of the beds. */
	public List<Long> dove = new ArrayList<>();
	public boolean cisterna, compostiera;

	public static OrtoCasa nuovo(String who, String name, String town, long day) {
		OrtoCasa o = new OrtoCasa();
		o.orto = Orto.nuovo(who, name, town, 7, day);
		o.orto.celle.clear();
		o.orto.fino = Long.MAX_VALUE;
		o.orto.cisterna = 0;
		return o;
	}

	public static int massimo() {
		return it.trapanimafia.provincia.Tabella.intero("orto_casa.cassoni_massimo");
	}

	public int quale(long pos) {
		return dove.indexOf(pos);
	}

	public boolean mette(long pos) {
		if (dove.size() >= massimo() || dove.contains(pos)) {
			return false;
		}
		dove.add(pos);
		orto.celle.add(new Orto.Cella());
		return true;
	}

	public void toglie(int k) {
		dove.remove(k);
		orto.celle.remove(k);
	}

	public void fino(long day, double pressure) {
		orto.fino(day, pressure);
		if (!cisterna) {
			orto.cisterna = 0;
		}
	}

	/** What a planter looks like. */
	public static String pezzo(Orto.Cella c) {
		return Orto.pezzo(c).replaceFirst("orto_", "cassone_");
	}

	/** Whether a piece is a planter, empty or with something in it: there are other boxes with the same name. */
	public static boolean cassone(String piece) {
		return piece.matches("cassone_(terra|erbacce|[a-z]+_[1-4])");
	}
}
