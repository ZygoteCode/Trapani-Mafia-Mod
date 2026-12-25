package it.trapanimafia.provincia.podere;

import it.trapanimafia.world.gen.CityHash;

/**
 * Somebody wants a piece of land (phase 25 [IT-10, IT-11, IT-15]): for sale, first the neighbour that works the field beside has some days to say whether he takes it at the same price, as the law wants, then
 * one signs at the notary's; by the call of the Comune, a list of who gets it, by points that are written before. Saved as its fields. Pure.
 */
public final class Affare {
	public static final String COMPRA = "compra", BANDO = "bando";
	/** How many days the list of the Comune takes, how many one has to sign, how long one who has lost waits. */
	public static final int GRADUATORIA = 4, ROGITO = 14;
	/** The plans one can write for the call, and the points of each. */
	public static final String[] PIANI = {"biologico", "recupero", "comune"};
	private static final int[] VALGONO = {4, 3, 2};
	/** What the ones who ask besides are worth at most. */
	private static final int SENZA_TERRA = 3, RESIDENTE = 2;

	public String id = "", chi = "", tipo = "", piano = "";
	public long da, prezzo, caparra;
	/** The neighbour has let his days go by: one can sign. */
	public boolean libero;

	/** How the call of the Comune has gone for who has lost it: the place in the list, the points; the day one has asked to have it looked at again, or -1. */
	public int posto, punti;
	public long riesame = -1;
	/** How long one has to ask, and how long the answer takes. */
	public static final int RICORSO = 3;

	/** The list has come out and somebody else is first. */
	public void perso(int place, int points, long day) {
		posto = place;
		punti = points;
		da = day;
	}

	/** Whether the office finds that the points of the first had been counted wrong: it happens only when one had come near, and one time in three. */
	public boolean sbagliata() {
		return posto > 1 && rivali()[0] - punti <= 3 && Math.floorMod(CityHash.mix(id.hashCode() * 61L + da / 3), 100L) < 34;
	}

	/** Whether what was still to be known about a lost call is known: nobody has asked in time, or the answer has come. */
	public boolean finito(long day) {
		return posto > 1 && (riesame < 0 ? day > da + RICORSO : day >= riesame + RICORSO);
	}

	public static Affare compra(Particella p, String who, long day) {
		Affare a = new Affare();
		a.id = p.id();
		a.chi = who;
		a.tipo = COMPRA;
		a.da = day;
		a.prezzo = p.valore(day);
		a.caparra = Math.round(a.prezzo * Coltura.numero("caparra_percento") / 100);
		return a;
	}

	public static Affare bando(Particella p, String who, String plan, long day) {
		Affare a = new Affare();
		a.id = p.id();
		a.chi = who;
		a.tipo = BANDO;
		a.piano = plan;
		a.da = day;
		return a;
	}

	/** Whether the neighbour takes it himself: one time out of five; always the same answer for the same days. */
	public boolean prelazione() {
		return Math.floorMod(CityHash.mix(id.hashCode() * 53L + da / 5), 100L) < 20;
	}

	public boolean scade(long day) {
		if (posto > 1) {
			return finito(day);
		}
		return day >= da + (tipo.equals(BANDO) ? GRADUATORIA : (long) Coltura.numero("prelazione_giorni"));
	}

	/** What one pays at the notary's: the rest of the price, the tax on farm land, that who works the land already pays far less, two fixed duties, the fee. */
	public record Conto(long resto, long registro, long fisse, long notaio) {
		public long totale() {
			return resto + registro + fisse + notaio;
		}
	}

	public Conto conto(boolean farmer) {
		long rate = Math.round(prezzo * Coltura.numero(farmer ? "registro_coltivatori_percento" : "registro_terreni_percento") / 100);
		return new Conto(prezzo - caparra, farmer ? rate : Math.max(10_000, rate), 1_000, Math.round(prezzo * Coltura.numero("notaio_percento") / 100));
	}

	public static int punti(String plan, boolean landless, boolean resident) {
		int k = java.util.List.of(PIANI).indexOf(plan);
		return (k < 0 ? 0 : VALGONO[k]) + (landless ? SENZA_TERRA : 0) + (resident ? RESIDENTE : 0);
	}

	/** The points of the two others that have asked, the better first. */
	public int[] rivali() {
		long h = CityHash.mix(id.hashCode() * 59L + da / 7);
		int a = 3 + (int) Math.floorMod(h, 5L), b = 2 + (int) Math.floorMod(h >>> 9, 5L);
		return new int[] {Math.max(a, b), Math.min(a, b)};
	}

	/** Where one ends in the list, from 1 to 3: with the same points who has the better plan goes first, and that is who had to write one. */
	public int posto(int points) {
		int[] r = rivali();
		return points >= r[0] ? 1 : points >= r[1] ? 2 : 3;
	}
}
