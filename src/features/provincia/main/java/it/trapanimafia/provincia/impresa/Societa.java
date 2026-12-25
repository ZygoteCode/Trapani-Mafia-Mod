package it.trapanimafia.provincia.impresa;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * More than one who own an enterprise (phase 25 [IT-52]): the parts, who runs it day by day, what has to be voted: in a company the parts weigh, in a cooperative every head counts one. What is taken home is
 * shared out by the parts; who goes away has theirs back, a tenth less. Saved as its fields; money in cents. Pure.
 */
public final class Societa {
	/** The most who can own it, and how much of it one part is, in hundredths. */
	public static final int SOCI = 5, PARTE = 20;
	/** How long one has to vote. */
	static final int VOTO = 3;
	/** What has to be voted: to share out the profits, a loan, to close, who comes in, who runs it. */
	public static final List<String> TEMI = List.of("utile", "prestito", "chiudi", "socio", "guida");

	/** One of those who came in later; who opened it has the rest. */
	public static final class Socio {
		public String chi = "", nome = "";
		public int quota;
		public long dal, daDare;
	}

	/** Something to be decided together: what, about whom, who proposed it, when, and the votes so far. */
	public static final class Mozione {
		public String che = "", su = "", nome = "", da = "";
		public long giorno;
		public Map<String, Boolean> voti = new TreeMap<>();
	}

	/** How a vote has ended, or that it has not. */
	public enum Esito {
		APERTA, SI, NO
	}

	public List<Socio> altri = new ArrayList<>();
	/** Who runs it, or empty for who opened it; what is being voted, or null. */
	public String guida = "";
	public Mozione mozione;
	/** What is of who opened it, and waits until they are there. */
	public long daDare;

	public Socio di(String who) {
		return altri.stream().filter(s -> s.chi.equals(who)).findFirst().orElse(null);
	}

	/** The part of somebody, in hundredths; in a cooperative all have the same. */
	public int quota(String who, String founder, boolean heads) {
		if (heads) {
			return who.equals(founder) || di(who) != null ? 100 / (altri.size() + 1) : 0;
		}
		return who.equals(founder) ? 100 - altri.stream().mapToInt(s -> s.quota).sum() : di(who) == null ? 0 : di(who).quota;
	}

	/** How the vote stands: more than half of the parts, or of the heads, decides; when the days are over those who have voted. */
	public Esito conta(String founder, boolean heads, long day) {
		if (mozione == null) {
			return Esito.NO;
		}
		int yes = 0, no = 0, all = heads ? altri.size() + 1 : 100;
		for (Map.Entry<String, Boolean> v : mozione.voti.entrySet()) {
			int weight = heads ? 1 : quota(v.getKey(), founder, false);
			yes += v.getValue() ? weight : 0;
			no += v.getValue() ? 0 : weight;
		}
		if (yes * 2 > all) {
			return Esito.SI;
		}
		if (no * 2 >= all) {
			return Esito.NO;
		}
		return day - mozione.giorno < VOTO ? Esito.APERTA : yes > no ? Esito.SI : Esito.NO;
	}

	/** Proposes something: one thing at a time, and who proposes is for. */
	public boolean propone(String who, String what, String about, String name, long day) {
		if (mozione != null) {
			return false;
		}
		mozione = new Mozione();
		mozione.che = what;
		mozione.su = about;
		mozione.nome = name;
		mozione.da = who;
		mozione.giorno = day;
		mozione.voti.put(who, true);
		return true;
	}

	/** Shares out some money by the parts: what is of who opened it, the rest is written down for the others. The odd cents stay with who opened it. */
	public long divide(long cents, String founder, boolean heads) {
		long given = 0;
		for (Socio s : altri) {
			long theirs = cents * quota(s.chi, founder, heads) / 100;
			s.daDare += theirs;
			given += theirs;
		}
		return cents - given;
	}
}
