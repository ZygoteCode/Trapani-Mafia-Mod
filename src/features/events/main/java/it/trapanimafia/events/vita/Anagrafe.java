package it.trapanimafia.events.vita;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.residents.gen.NameBank;
import it.trapanimafia.residents.model.Census;
import it.trapanimafia.residents.model.Eta;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.world.gen.CityHash;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.SplittableRandom;
import java.util.UUID;

/**
 * What a day does to the register of the town (leftover of the second phase [NC-28]): who has a birthday is a year older, goes to school, looks for work, stops working; the couples of the day before
 * are husband and wife and take a home; some of the old do not wake up, and about as many children are born. The work somebody leaves waits for somebody else, so that no shop is left without
 * people. Pure, but for the census that is written.
 */
final class Anagrafe {
	/** How many places of work wait at the most, and how many children are born in a day at the most. */
	static final int POSTI = 240, NATI = 5;

	/** What has happened: the birthdays, who has died, who was born, the couples, who stopped working and who began. */
	record Giornata(List<Resident> compleanni, List<Resident> mancati, List<Resident> nati, List<Resident[]> sposi, List<Resident> pensionati, List<Resident> assunti) {
	}

	private Anagrafe() {
	}

	/** Who does not grow old: whoever has a part in the story. */
	private static Set<UUID> fermi(Census c) {
		return new HashSet<>(c.roles().values());
	}

	static int vivi(Census c) {
		int n = 0;
		for (Resident r : c.residents()) {
			n += r.alive ? 1 : 0;
		}
		return n;
	}

	/**
	 * A day goes by.
	 *
	 * @param nozze the couples of the day before, the bride first
	 * @param posti the work that waits for somebody: read and written
	 * @param cari  the families of the players: they grow old, and that is all
	 * @param quanti how many people the town had when it began: the births keep it about there
	 */
	static Giornata passa(Census c, long day, List<UUID[]> nozze, List<Resident.Work> posti, Set<UUID> cari, int quanti) {
		SplittableRandom rng = new SplittableRandom(CityHash.mix(day * 0x9E3779B97F4A7C15L ^ c.seed));
		Giornata g = new Giornata(new ArrayList<>(), new ArrayList<>(), new ArrayList<>(), new ArrayList<>(), new ArrayList<>(), new ArrayList<>());
		Set<UUID> fermi = fermi(c);
		for (UUID[] two : nozze) {
			Resident a = c.get(two[0]), b = c.get(two[1]);
			if (a != null && b != null && a.alive && b.alive && a.family().spouse() == null && b.family().spouse() == null) {
				sposa(c, a, b);
				g.sposi().add(new Resident[] {a, b});
			}
		}
		int vivi = 0;
		for (Resident r : List.copyOf(c.residents())) {
			if (!r.alive) {
				continue;
			}
			vivi++;
			if (fermi.contains(r.id())) {
				continue;
			}
			boolean caro = cari.contains(r.id()) || !r.faction.isEmpty();
			if (Eta.compie(r.id(), day) && !(caro && r.identity().age() >= 84)) {
				r.setIdentity(Eta.cresce(r.identity()));
				g.compleanni().add(r);
				passo(c, r, posti, rng, g);
			}
			if (!caro && r.identity().age() >= 50 && Eta.ultimo(r.identity(), day)) {
				r.alive = false;
				vivi--;
				lascia(r, posti);
				g.mancati().add(r);
			}
		}
		// the children: as many as it takes for the town to stay about as large as it was, a few at a time
		int less = quanti - vivi, born = Math.clamp((less + (int) Math.floorMod(CityHash.mix(day ^ 0xB0A7L), 12L)) / 12, 0, NATI);
		for (int k = 0; k < born; k++) {
			Resident mother = madre(c, day, k);
			if (mother == null) {
				break;
			}
			g.nati().add(nasce(c, mother, day));
		}
		// who looks for work finds what waits
		for (Resident r : c.residents()) {
			if (posti.isEmpty()) {
				break;
			}
			if (r.alive && r.profession() == Profession.DISOCCUPATO && r.identity().age() >= 18 && r.identity().age() < 60 && !fermi.contains(r.id())
					&& Math.floorMod(CityHash.mix(r.id().getLeastSignificantBits() ^ day), 9L) == 0) {
				cerca(r, posti, g);
			}
		}
		c.changed();
		return g;
	}

	// ------------------------------------------------------------------ what one does

	/** What changes with a birthday in what one does. */
	private static void passo(Census c, Resident r, List<Resident.Work> posti, SplittableRandom rng, Giornata g) {
		int age = r.identity().age();
		Profession job = r.profession();
		if (age == Eta.SCUOLA || job == Profession.STUDENTE && (age == Eta.MEDIE || age == Eta.SUPERIORI)) {
			r.setWork(scuola(c, r));
		} else if (job == Profession.STUDENTE && age >= Eta.LAVORO && (age >= Eta.LAUREA || age == Eta.LAVORO && rng.nextInt(100) < 52)) {
			r.setWork(senza(Profession.DISOCCUPATO));
			cerca(r, posti, g);
		} else if (age == Eta.LAVORO && job == Profession.STUDENTE) {
			r.setWork(scuola(c, r));
		} else if (job.works() && age >= Eta.pensione(job) || !job.works() && job != Profession.PENSIONATO && age >= Eta.PENSIONE) {
			lascia(r, posti);
			r.setWork(senza(Profession.PENSIONATO));
			g.pensionati().add(r);
		}
	}

	private static Resident.Work senza(Profession job) {
		return new Resident.Work(job.name(), Resident.Work.NONE, Resident.Work.NONE, 0, "");
	}

	/** The place of work of who goes, for who comes after. */
	private static void lascia(Resident r, List<Resident.Work> posti) {
		if (r.profession().works() && posti.size() < POSTI) {
			posti.add(r.work());
		}
	}

	/** The nearest work that waits and that suits them. */
	private static void cerca(Resident r, List<Resident.Work> posti, Giornata g) {
		Resident.Work best = null;
		double least = Double.MAX_VALUE;
		for (Resident.Work w : posti) {
			double far = w.hasPlace() ? Math.hypot(w.x() - r.home().doorX(), w.z() - r.home().doorZ()) : 900;
			if (far < least && w.job().suits(r.identity().female(), r.identity().age())) {
				least = far;
				best = w;
			}
		}
		if (best != null) {
			posti.remove(best);
			r.setWork(best);
			g.assunti().add(r);
		}
	}

	private static int ciclo(int age) {
		return age < Eta.MEDIE ? 0 : age < Eta.SUPERIORI ? 1 : age < Eta.LAVORO ? 2 : 3;
	}

	/** The school of a pupil of that age: the nearest one where others of the same school go. */
	private static Resident.Work scuola(Census c, Resident r) {
		Resident.Work best = null;
		double least = Double.MAX_VALUE;
		for (Resident o : c.residents()) {
			if (o != r && o.alive && o.profession() == Profession.STUDENTE && o.work().hasPlace() && ciclo(o.identity().age()) == ciclo(r.identity().age())) {
				double far = Math.hypot(o.work().x() - r.home().doorX(), o.work().z() - r.home().doorZ());
				if (far < least) {
					least = far;
					best = o.work();
				}
			}
		}
		return best == null ? senza(Profession.STUDENTE) : best;
	}

	// ------------------------------------------------------------------ the families

	/**
	 * Where a new family lives: with whichever of the two had a home without parents; else in a flat that has been left empty in the building of one of the two; else in one more flat of that building.
	 */
	static Resident.Home casa(Census c, Resident a, Resident b) {
		Map<Integer, Integer> grown = new HashMap<>();
		int last = 0;
		for (Resident r : c.residents()) {
			last = Math.max(last, r.home().household());
			grown.merge(r.home().household(), r.alive && r.identity().age() >= 18 ? 1 : 0, Integer::sum);
		}
		for (Resident one : List.of(a, b)) {
			if (one.home().household() >= 0 && grown.getOrDefault(one.home().household(), 0) == 1) {
				return one.home();
			}
		}
		for (Resident one : List.of(a, b)) {
			for (Resident r : c.residents()) {
				Resident.Home h = r.home();
				if (!r.alive && h.doorX() == one.home().doorX() && h.doorZ() == one.home().doorZ() && grown.getOrDefault(h.household(), 0) == 0 && c.household(h.household()).stream().noneMatch(o -> o.alive)) {
					return h;
				}
			}
		}
		Resident.Home old = Math.floorMod(CityHash.mix(a.id().getLeastSignificantBits() ^ b.id().getMostSignificantBits()), 2L) == 0 ? a.home() : b.home();
		return new Resident.Home(old.doorX(), old.doorZ(), old.floor(), old.buildingRef(), old.street(), old.number(), last + 1);
	}

	/** Husband and wife, in a home of their own ({@link #casa}); the children they had come along. */
	static void sposa(Census c, Resident a, Resident b) {
		Resident.Family fa = a.family(), fb = b.family();
		Resident.Home home = casa(c, a, b);
		for (Resident one : List.of(a, b)) {
			for (UUID child : one.family().children()) {
				Resident k = c.get(child);
				if (k != null && k.identity().age() < 18 && k.home().household() == one.home().household()) {
					k.setHome(home);
				}
			}
		}
		a.setFamily(new Resident.Family(fa.parents(), fa.children(), fa.friends(), b.id()));
		b.setFamily(new Resident.Family(fb.parents(), fb.children(), fb.friends(), a.id()));
		a.setHome(home);
		b.setHome(home);
	}

	/** Who has a child on a day, the {@code k}-th: a wife between 24 and 42 whose youngest is two at least, with fewer than three. */
	static Resident madre(Census c, long day, int k) {
		Resident best = null;
		long least = Long.MAX_VALUE;
		for (Resident r : c.residents()) {
			Resident.Identity i = r.identity();
			if (!r.alive || !i.female() || i.age() < 24 || i.age() > 42 || r.family().spouse() == null || r.family().children().size() >= 3 || !r.faction.isEmpty()) {
				continue;
			}
			long roll = CityHash.mix(r.id().getLeastSignificantBits() ^ day * 0xC41DL ^ k * 0x51ED27L) >>> 1;
			if (roll >= least) {
				continue;
			}
			Resident husband = c.get(r.family().spouse());
			boolean small = false;
			for (UUID child : r.family().children()) {
				Resident o = c.get(child);
				small |= o != null && o.identity().age() < 2;
			}
			if (husband != null && husband.alive && !small) {
				least = roll;
				best = r;
			}
		}
		return best;
	}

	/** A child: their birthday is today, the surname is the father's, the home the mother's. */
	public static Resident nasce(Census c, Resident mother, long day) {
		Resident father = c.get(mother.family().spouse());
		SplittableRandom rng = new SplittableRandom(CityHash.mix(day * 0x9E3779B97F4A7C15L ^ mother.id().getMostSignificantBits()));
		boolean girl = rng.nextBoolean();
		String first = NameBank.firstName(girl, 0, rng), last = father.identity().lastName();
		UUID id = numero(mother, day);
		Resident.Identity identity = new Resident.Identity(id, c.size(), first, last, "", girl, 0, rng.nextInt(1 << 20), 0.45f, tratti(mother, father, rng));
		Resident child = new Resident(identity, mother.home(), senza(Profession.BAMBINO), mother.habits(), new Resident.Family(List.of(mother.id(), father.id()), List.of(), List.of(), null), 0, "", 0,
				Map.of(), true);
		for (Resident parent : List.of(mother, father)) {
			Resident.Family f = parent.family();
			List<UUID> kids = new ArrayList<>(f.children());
			kids.add(id);
			parent.setFamily(new Resident.Family(f.parents(), kids, f.friends(), f.spouse()));
		}
		c.add(child);
		return child;
	}

	/** The number of a child: always the same for the mother and the day, and with the birthday on that day. */
	static UUID numero(Resident mother, long day) {
		long most = CityHash.mix(day ^ 0x5EEDL) ^ mother.id().getMostSignificantBits();
		UUID id = null;
		for (int k = 0; k < 4_000; k++) {
			id = new UUID(most, CityHash.mix(day * 31 + 7 + k * 0x6A09E667L) ^ mother.id().getLeastSignificantBits());
			if (Eta.compie(id, day)) {
				return id;
			}
		}
		return id;
	}

	/** One trait of each parent, when they get on together. */
	private static List<String> tratti(Resident mother, Resident father, SplittableRandom rng) {
		List<String> a = mother.identity().traits(), b = father.identity().traits();
		String one = a.isEmpty() ? null : a.get(rng.nextInt(a.size())), two = b.isEmpty() ? null : b.get(rng.nextInt(b.size()));
		it.trapanimafia.residents.model.Trait x = one == null ? null : it.trapanimafia.residents.model.Trait.byName(one), y = two == null ? null : it.trapanimafia.residents.model.Trait.byName(two);
		List<String> out = new ArrayList<>();
		if (x != null) {
			out.add(one);
		}
		if (y != null && y != x && (x == null || !x.conflictsWith(y))) {
			out.add(two);
		}
		return List.copyOf(out);
	}

	/** Out of so many days, about how many of the town die: for the tests. */
	static double attesi(Census c) {
		double all = 0;
		for (Resident r : c.residents()) {
			all += r.alive ? Eta.mortalita(r.identity().female(), r.identity().age()) : 0;
		}
		return all / CityCalendar.CYCLE;
	}
}
