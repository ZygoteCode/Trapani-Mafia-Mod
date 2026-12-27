package it.trapanimafia.quotidiano.sportelli;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.quotidiano.Dati;
import it.trapanimafia.world.gen.CityHash;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.SplittableRandom;
import java.util.UUID;

/**
 * The open competition of the Comune (phase 32 [AD-64]): two places, a hundred and eighteen who want them, ten questions, a list. Every year of the game, on its day; the others are always as good as they are. Whoever passes and is not
 * among the first two is «fit», which is a word. Pure.
 *
 * @param iscritto the year one is down for, -1 for none; {@code fatto} the year one has sat it, {@code voto} out of thirty, {@code posto} on the list
 * @param assunto  whether one has the place; {@code turni} how many mornings one has done at the window, {@code giuste} how many papers were right
 */
public record Concorso(long iscritto, long fatto, int voto, int posto, boolean assunto, int turni, int giuste, long saputo) {
	public static final Codec<Concorso> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.LONG.optionalFieldOf("iscritto", -1L).forGetter(Concorso::iscritto), Codec.LONG.optionalFieldOf("fatto", -1L).forGetter(Concorso::fatto),
			Codec.INT.optionalFieldOf("voto", 0).forGetter(Concorso::voto), Codec.INT.optionalFieldOf("posto", 0).forGetter(Concorso::posto), Codec.BOOL.optionalFieldOf("assunto", false).forGetter(Concorso::assunto),
			Codec.INT.optionalFieldOf("turni", 0).forGetter(Concorso::turni), Codec.INT.optionalFieldOf("giuste", 0).forGetter(Concorso::giuste), Codec.LONG.optionalFieldOf("saputo", -1L).forGetter(Concorso::saputo)).apply(i, Concorso::new));
	public static final Concorso NIENTE = new Concorso(-1, -1, 0, 0, false, 0, 0, -1);
	/** How many questions there are to draw from; the mark one passes with; from what hour to what hour one is let in. */
	static final int BANCA = 16, IDONEO = 21;
	static final double DALLE = 9, ALLE = 11;

	static int posti() {
		return Dati.intero("sportelli", "concorso", "posti");
	}

	static int candidati() {
		return Dati.intero("sportelli", "concorso", "candidati");
	}

	static int domande() {
		return Dati.intero("sportelli", "concorso", "domande");
	}

	/** The day of the test in the year of a day: put off while it is a holiday. */
	static long giorno(long day) {
		long at = Conti.annoDi(day) * CityCalendar.CYCLE + Dati.intero("sportelli", "concorso", "giorno");
		while (CityCalendar.weekday(at) >= 5 || CityCalendar.holiday(at)) {
			at++;
		}
		return at;
	}

	/** The next test, from a day on. */
	static long prossimo(long day) {
		long at = giorno(day);
		return at >= day ? at : giorno(day + CityCalendar.CYCLE);
	}

	/** Whether one can still put one's name down for the next one: up to some days before. */
	static boolean aperto(long day) {
		return prossimo(day) - day > Dati.intero("sportelli", "concorso", "giorno") - Dati.intero("sportelli", "concorso", "domanda_entro") && prossimo(day) - day <= 14;
	}

	/** The questions of somebody in a year. */
	static int[] domande(UUID who, long year) {
		SplittableRandom rng = new SplittableRandom(CityHash.mix(who.getLeastSignificantBits() ^ year * 0x9E3779B97F4A7C15L));
		List<Integer> all = new ArrayList<>();
		for (int k = 0; k < BANCA; k++) {
			all.add(rng.nextInt(all.size() + 1), k);
		}
		return all.subList(0, domande()).stream().mapToInt(Integer::intValue).toArray();
	}

	/** In which order the three answers are written: the right one is number nought of the bank. */
	static int[] risposte(UUID who, long year, int question) {
		int turn = (int) Math.floorMod(CityHash.mix(who.getMostSignificantBits() ^ year * 31 + question * 7_919L), 6L);
		return new int[][] {{0, 1, 2}, {0, 2, 1}, {1, 0, 2}, {1, 2, 0}, {2, 0, 1}, {2, 1, 0}}[turn];
	}

	/** The marks of the others in a year, the best first. */
	static double[] altri(long year) {
		SplittableRandom rng = new SplittableRandom(CityHash.mix(year * 0x51ED270B9FL + 118));
		double[] out = new double[candidati()];
		for (int k = 0; k < out.length; k++) {
			double sum = 0;
			for (int n = 0; n < 6; n++) {
				sum += rng.nextDouble();
			}
			out[k] = Math.clamp(Math.round((17.5 + (sum - 3) * 6.4) * 10) / 10.0, 3, 29);
		}
		Arrays.sort(out);
		for (int i = 0, j = out.length - 1; i < j; i++, j--) {
			double x = out[i];
			out[i] = out[j];
			out[j] = x;
		}
		return out;
	}

	/** Where a mark comes on the list of a year: who has the same goes after who was there before. */
	static int posto(int mark, long year) {
		int n = 1;
		for (double o : altri(year)) {
			n += o >= mark ? 1 : 0;
		}
		return n;
	}

	Concorso iscrive(long year) {
		return new Concorso(year, fatto, voto, posto, assunto, turni, giuste, saputo);
	}

	Concorso sostiene(long year, int right) {
		int mark = Math.round(30f * right / domande());
		return new Concorso(-1, year, mark, posto(mark, year), assunto, turni, giuste, -1);
	}

	/** The list is out. */
	Concorso sa(long day) {
		return new Concorso(iscritto, fatto, voto, posto, assunto || voto >= IDONEO && posto <= posti(), turni, giuste, day);
	}

	Concorso turno(int right) {
		return new Concorso(iscritto, fatto, voto, posto, assunto, turni + 1, giuste + right, saputo);
	}
}
