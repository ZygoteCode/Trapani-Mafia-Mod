package it.trapanimafia.events.chiesa;

import it.trapanimafia.residents.gen.NameBank;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.world.gen.CityHash;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.SplittableRandom;

/**
 * The search for an ancestor in the old registers (phase 23 [CC-30]): each deed says how old the father was, and from that one works out in which register to look for his birth, three times back. All the
 * names are made up, and the youngest of the deeds is a hundred years old: nobody who lives is ever read about. Pure.
 *
 * @param passo how many registers have been found; {@code errori} how many times one has opened the wrong one
 */
public record Archivio(long seme, int passo, int errori) {
	public static final int PASSI = 3;
	private static final String K = "trapani_mafia.archivio.";
	private static final String[] MESTIERI = {"pescatore", "salinaro", "bottaio", "calzolaio", "contadino", "corallaro", "carrettiere", "muratore"};

	/** A deed of birth: who, in which year, the name, the trade and the age of the father. */
	public record Atto(String nome, int anno, String padre, String mestiere, int eta) {
	}

	public static Archivio nuovo(long seed) {
		return new Archivio(seed, 0, 0);
	}

	String cognome() {
		return NameBank.surname(new SplittableRandom(CityHash.mix(seme)));
	}

	/** The deed of so many generations back: the father of each is the child of the next. */
	public Atto atto(int back) {
		SplittableRandom rng = new SplittableRandom(CityHash.mix(seme * 31 + 7));
		int year = 1_908 + rng.nextInt(14);
		String name = NameBank.firstName(false, 70, rng);
		for (int k = 0; ; k++) {
			String father = NameBank.firstName(false, 80, rng);
			int age = 21 + rng.nextInt(19);
			if (k == back) {
				return new Atto(name, year, father, MESTIERI[rng.nextInt(MESTIERI.length)], age);
			}
			rng.nextInt(MESTIERI.length);
			name = father;
			year -= age;
		}
	}

	public boolean finita() {
		return passo >= PASSI;
	}

	/** The three registers on the table: the right year and two others, in order. */
	List<Integer> registri() {
		Atto now = atto(passo);
		int right = now.anno - now.eta;
		long h = CityHash.mix(seme * 101 + passo);
		int near = 4 + (int) Math.floorMod(h, 6L), far = 5 + (int) Math.floorMod(h >>> 8, 9L);
		List<Integer> out = new ArrayList<>(Math.floorMod(h >>> 16, 3L) == 0 ? List.of(right, right + near, right + near + far) : Math.floorMod(h >>> 16, 3L) == 1 ? List.of(right - near, right, right + far) : List.of(right - near - far, right - near, right));
		return List.copyOf(out);
	}

	public Archivio apre(int which) {
		if (finita() || which < 0 || which > 2) {
			return this;
		}
		Atto now = atto(passo);
		return registri().get(which) == now.anno - now.eta ? new Archivio(seme, passo + 1, errori) : new Archivio(seme, passo, errori + 1);
	}

	/** @param chi for whom one is looking: somebody who lives far away */
	public Pagina pagina(String chi) {
		Pagina.Penna p = new Pagina.Penna();
		p.titolo(Component.translatable(K + "titolo", cognome()));
		if (passo == 0) {
			p.piccolo(Component.translatable(K + "chi", chi));
		}
		for (int k = 0; k <= Math.min(passo, PASSI - 1); k++) {
			Atto a = atto(k);
			p.testo(Component.translatable(K + "atto", a.anno, a.nome + " " + cognome(), a.padre, Component.translatable(K + "mestiere." + a.mestiere), a.eta));
		}
		if (finita()) {
			Atto last = atto(PASSI);
			p.buono(Component.translatable(K + "fine", last.nome + " " + cognome(), last.anno, chi));
			p.tasto(Component.translatable(K + "chiudi"), "archivio:chiudi");
			return p.pagina("archivio");
		}
		p.avviso(Component.translatable(errori > 0 ? K + "riprova" : K + "quale", atto(passo).padre));
		List<Integer> years = registri();
		for (int k = 0; k < years.size(); k++) {
			p.tasto(Component.translatable(K + "registro", years.get(k)), "archivio:apre:" + k);
		}
		return p.pagina("archivio");
	}
}
