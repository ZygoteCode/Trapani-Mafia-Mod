package it.trapanimafia.provincia.politica;

import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.provincia.Amministrazione;
import it.trapanimafia.world.gen.CityHash;

import java.util.Arrays;
import java.util.TreeSet;

/**
 * A player who stands for the council, on one of the lists of the town, without running for mayor (phase 24 [PE-9]): the seats go to the lists, and in a list to whoever has had their name written by
 * more people. One name in the small towns, two of different gender where there are more than five thousand inhabitants. Saved with the province, as its fields. Pure.
 */
public final class Aspirante {
	/** How many one can ask in a day; over how many inhabitants one may write two names. */
	public static final int AL_GIORNO = 10, DUE_NOMI = 5_000;

	public String chi = "", nome = "";
	public boolean donna;
	/** The list, by its place among those of the comune. */
	public int lista;
	/** How many have said they will write the name; how many have been asked on a day. */
	public int preferenze, oggi;
	public long giorno = -1;
	public TreeSet<String> chiesti = new TreeSet<>();

	public static Aspirante nuovo(String who, String name, int list) {
		Aspirante a = new Aspirante();
		a.chi = who;
		a.nome = name;
		a.lista = list;
		return a;
	}

	/** Whether one may write two names on the ballot. */
	public static boolean dueNomi(Comuni.Profilo c) {
		return c.abitanti() > DUE_NOMI;
	}

	/** The names the others of a list have had written, the most first: one who is known by everybody, some who are known by their street, many who have an uncle. */
	static int[] altri(Comuni.Profilo c, int term, int list) {
		int[] out = new int[c.consiglieri()];
		for (int k = 0; k < out.length; k++) {
			long h = CityHash.mix(c.istat().hashCode() * 131L + term * 17L + list * 5L + k * 977L);
			out[k] = (int) Math.round(27 * Math.exp(-k / 5.5) + Math.floorMod(h, 5L) + 1);
		}
		Arrays.sort(out);
		for (int i = 0; i < out.length / 2; i++) {
			int o = out[i];
			out[i] = out[out.length - 1 - i];
			out[out.length - 1 - i] = o;
		}
		return out;
	}

	/** The place in the list, the first being nought: with as many names as another, who has been longer in it comes first. */
	public int posto(Comuni.Profilo c, int term) {
		int better = 0;
		for (int o : altri(c, term, lista)) {
			better += o >= preferenze ? 1 : 0;
		}
		return better;
	}

	/** Whether the seats of the list reach them. */
	public boolean entra(Comuni.Profilo c, int term, int[] seats) {
		return lista < seats.length && posto(c, term) < seats[lista];
	}

	public Amministrazione.Persona persona() {
		return new Amministrazione.Persona(nome, "", donna, 35);
	}
}
