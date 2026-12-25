package it.trapanimafia.provincia.impresa;

import it.trapanimafia.core.provincia.Tempo;
import it.trapanimafia.world.gen.CityHash;

import java.util.List;

/**
 * Somebody who works in an enterprise (phase 25 [IT-39]): what they do, on which contract, what they are like, the holidays they have earned, whether they are ill, how content they are. Who is never given
 * their holidays goes away, and quite right. Always with a contract: there is no other way. Saved as its fields. Pure.
 */
public final class Addetto {
	/** In the workshop, in the office, at the counter, at the wheel. */
	public static final String OPERAIO = "laboratorio", UFFICIO = "ufficio", BANCO = "banco", GUIDA = "guida";
	public static final List<String> RUOLI = List.of(OPERAIO, UFFICIO, BANCO, GUIDA);
	/** For good, until a day, learning. */
	public static final String FISSO = "fisso", TERMINE = "termine", APPRENDISTA = "apprendista";
	/** What one is like: how fast, how often ill, how patient. */
	public static final List<String> INDOLI = List.of("puntuale", "svelto", "allegro", "lento", "cagionevole", "permaloso");
	static final int CONTRATTO = Impresa.ANNO;

	/** Who they are in the town, or empty for somebody nobody knows by name. */
	public String id = "", nome = "", ruolo = OPERAIO, tempo = FISSO, indole = "puntuale";
	public boolean donna;
	public int eta = 30, aumenti;
	/** Since when; until when, or -1; the days worked. */
	public long dal, scade = -1;
	public int giorni;
	public double ferie, umore = 72;
	/** The day they would like to go from, or -1; from when to when they are away; until when they are ill. */
	public long vuole = -1, viaDa = -1, viaA = -1, malatoA = -1;

	/** Somebody without a name, for the enterprises that only counted hands. */
	static Addetto qualunque(long day) {
		Addetto a = new Addetto();
		a.dal = day;
		return a;
	}

	/** Somebody of the town as they would come to ask for work. @param seed what makes them always the same */
	public static Addetto candidato(String id, String name, boolean female, int age, long seed) {
		Addetto a = new Addetto();
		a.id = id;
		a.nome = name;
		a.donna = female;
		a.eta = age;
		long h = CityHash.mix(seed ^ id.hashCode() * 0x9E3779B9L);
		a.ruolo = RUOLI.get((int) Math.floorMod(h, 5L) % RUOLI.size()); // the workshop twice as often
		a.indole = INDOLI.get((int) Math.floorMod(h >>> 9, (long) INDOLI.size()));
		a.tempo = age < 26 ? APPRENDISTA : Math.floorMod(h >>> 17, 3L) == 0 ? TERMINE : FISSO;
		return a;
	}

	public void comincia(long day) {
		dal = day;
		scade = tempo.equals(FISSO) ? -1 : day + CONTRATTO;
	}

	/** What a day costs, contributions and all. */
	public long paga() {
		long full = Forma.cents(switch (ruolo) {
			case UFFICIO -> "paga_ufficio";
			case BANCO -> "paga_banco";
			case GUIDA -> "paga_guida";
			default -> "giornata";
		});
		return Math.round(full * (tempo.equals(APPRENDISTA) ? Forma.numero("apprendista_percento") / 100 : 1) * (1 + aumenti * Forma.numero("aumento_percento") / 100));
	}

	public boolean presente(long day) {
		return day > malatoA && !(viaDa >= 0 && day >= viaDa && day <= viaA);
	}

	/** How much they get done, one being the usual: by what they are like, how content they are, whether they are still learning. */
	public double resa() {
		double nature = indole.equals("svelto") ? 1.12 : indole.equals("lento") ? 0.88 : 1;
		return nature * (umore >= 60 ? 1 : 0.75 + umore / 240) * (tempo.equals(APPRENDISTA) ? 0.7 + Math.min(0.3, giorni / 80.0) : 1);
	}

	private long tiro(long day, int salt, long of) {
		return Math.floorMod(CityHash.mix((nome + id).hashCode() * 31L + dal * 13 + salt * 7_919L ^ day * 0x9E3779B97F4A7C15L), of);
	}

	/**
	 * A day goes by.
	 *
	 * @param works whether it is a day of work; {@code paid} whether the wages came
	 * @return what there is to tell: "malato", "ferie" (they ask for them), "aumento", "scade", "finito", "lascia", or null
	 */
	String avanza(long day, boolean works, boolean paid) {
		if (viaA >= 0 && day > viaA) {
			viaDa = viaA = -1;
			umore = Math.min(100, umore + 14);
		}
		if (scade >= 0 && day >= scade) {
			return "finito";
		}
		ferie = Math.min(6, ferie + Forma.numero("ferie_anno") / Impresa.ANNO);
		umore += paid ? (72 - umore) * 0.04 : -14;
		umore -= ferie > 3 ? 1.5 : 0; // too long without a day off
		if (umore < (indole.equals("permaloso") ? 28 : 18)) {
			return "lascia";
		}
		if (vuole >= 0 && day >= vuole) { // nobody has answered
			vuole = -1;
			umore -= indole.equals("permaloso") ? 30 : 18;
		}
		if (!presente(day)) {
			return null;
		}
		giorni += works ? 1 : 0;
		int month = Tempo.mese(day);
		double ill = Forma.numero("malattia_percento") * (month == 12 || month <= 2 ? 2.4 : 1) * (indole.equals("cagionevole") ? 2.2 : indole.equals("puntuale") ? 0.6 : 1);
		if (works && tiro(day, 1, 1_000) < ill * 10) {
			malatoA = day + tiro(day, 2, 3);
			return "malato";
		}
		if (vuole < 0 && viaDa < 0 && ferie >= 1 && tiro(day, 3, 100) < (month == 8 ? 34 : 10)) {
			vuole = day + 4;
			return "ferie";
		}
		if (giorni >= 26 && aumenti < 3 && umore < 66 && tiro(day, 4, 100) < 5) {
			return "aumento";
		}
		return scade >= 0 && day == scade - 4 ? "scade" : null;
	}

	/** How many days they may take now. */
	public int spettano() {
		return Math.max(1, (int) ferie);
	}

	/** They can go: from tomorrow, for as many days as they have earned. */
	public boolean concede(long day) {
		if (vuole < 0) {
			return false;
		}
		int days = spettano();
		viaDa = day + 1;
		viaA = day + days;
		ferie = Math.max(0, ferie - days);
		vuole = -1;
		umore = Math.min(100, umore + 8);
		return true;
	}

	/** Not now: they swallow it, once. */
	public void rimanda() {
		vuole = -1;
		umore -= indole.equals("permaloso") ? 22 : 12;
	}

	/** Another year; who was learning has learnt. */
	public void rinnova(long day) {
		if (scade >= 0) {
			tempo = tempo.equals(APPRENDISTA) ? FISSO : tempo;
			scade = tempo.equals(FISSO) ? -1 : day + CONTRATTO;
			umore = Math.min(100, umore + 15);
		}
	}

	public void aumenta() {
		aumenti++;
		umore = Math.min(100, umore + 26);
	}
}
