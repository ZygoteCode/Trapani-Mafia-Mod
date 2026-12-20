package it.trapanimafia.residents.gen;

import it.trapanimafia.residents.model.Origine;
import it.trapanimafia.residents.model.Resident;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.SplittableRandom;

/**
 * Who of the generated town comes from elsewhere, and their names (phase 16 [NC-28]). Out of a thousand households about 820 are of Trapani, 60 from the
 * rest of Sicily, 30 came back from abroad or the North, 40 moved here from the rest of Italy and 50 were born abroad, as in the town of today. The
 * choice is made with its own numbers, from the seed and the number of the household, so the rest of the census draws the same numbers it always drew:
 * the same world still has the same people, only some of them now come from further away. Nobody over 64 is among those born abroad: those who came,
 * came to work, and the old ones of the town were born in it.
 */
public final class Origini {
	/** Per thousand households: the origins in the order of {@link Origine}; TRAPANI takes the rest. */
	private static final Map<Origine, Integer> CENSUS = Map.ofEntries(
			Map.entry(Origine.SICILIA, 60), Map.entry(Origine.RIENTRO, 30), Map.entry(Origine.ITALIA, 40), Map.entry(Origine.ROMANIA, 12),
			Map.entry(Origine.TUNISIA, 12), Map.entry(Origine.MAROCCO, 8), Map.entry(Origine.SRI_LANKA, 3), Map.entry(Origine.BANGLADESH, 3),
			Map.entry(Origine.SENEGAL, 3), Map.entry(Origine.NIGERIA, 2), Map.entry(Origine.UCRAINA, 3), Map.entry(Origine.CINA, 2), Map.entry(Origine.EUROPA, 2));

	private Origini() {
	}

	private static long mix(long h) {
		h = (h ^ h >>> 33) * 0xff51afd7ed558ccdL;
		h = (h ^ h >>> 33) * 0xc4ceb9fe1a85ec53L;
		return h ^ h >>> 33;
	}

	/** The origin of a household of the generated town. Pure. */
	public static Origine ofHousehold(long seed, int household) {
		int roll = (int) Math.floorMod(mix(seed * 0x9E3779B97F4A7C15L + household * 0x632BE59BD9B4E019L + 0x0216), 1000L);
		for (Origine o : Origine.values()) {
			int share = CENSUS.getOrDefault(o, 0);
			if (roll < share) {
				return o;
			}
			roll -= share;
		}
		return Origine.TRAPANI;
	}

	/** The origin of who arrives in town, by the weights of {@link Origine#arrivals()}. Pure. */
	public static Origine ofArrival(long h) {
		int total = 0;
		for (Origine o : Origine.values()) {
			total += o.arrivals();
		}
		int roll = (int) Math.floorMod(mix(h), (long) total);
		for (Origine o : Origine.values()) {
			if (roll < o.arrivals()) {
				return o;
			}
			roll -= o.arrivals();
		}
		return Origine.SICILIA;
	}

	/** A first name of the origin, for a man or a woman of that age. */
	public static String firstName(Origine o, boolean female, int age, SplittableRandom rng) {
		if (o.sicilianNames()) {
			return NameBank.firstName(female, age, rng);
		}
		List<String> names = female ? o.women() : o.men();
		return names.get(rng.nextInt(names.size()));
	}

	public static String surname(Origine o, SplittableRandom rng) {
		return o.sicilianNames() ? NameBank.surname(rng) : o.surnames().get(rng.nextInt(o.surnames().size()));
	}

	/** The same person with another name, another nickname and one more trait. */
	public static Resident renamed(Resident r, String first, String last, String nickname, String trait) {
		Resident.Identity i = r.identity();
		List<String> traits = new ArrayList<>(i.traits());
		if (trait != null && !traits.contains(trait)) {
			traits.add(trait);
		}
		Resident.Identity identity = new Resident.Identity(i.id(), i.index(), first, last, nickname, i.female(), i.age(), i.appearance(), i.scale(), List.copyOf(traits));
		Resident copy = new Resident(identity, r.home(), r.work(), r.habits(), r.family(), r.money, r.faction, r.factionRank, Map.of(), r.alive);
		return copy;
	}

	/**
	 * The household as the census generator made it, with its origin: who comes from Sicily or came back keeps the names of Sicily and only gets the
	 * trait; the others get the names of their own country, one surname for the family, the wife her own. Households with somebody over 64 born
	 * abroad are left of Trapani.
	 */
	public static List<Resident> household(List<Resident> members, long seed, int household) {
		Origine o = ofHousehold(seed, household);
		if (o == Origine.TRAPANI || o.foreign() && members.stream().anyMatch(r -> r.identity().age() > 64)) {
			return members;
		}
		SplittableRandom rng = new SplittableRandom(mix(seed ^ household * 0x5DEECE66DL) ^ o.ordinal());
		String family = surname(o, rng);
		List<Resident> out = new ArrayList<>(members.size());
		for (Resident r : members) {
			Resident.Identity i = r.identity();
			if (o.sicilianNames()) {
				out.add(renamed(r, i.firstName(), i.lastName(), i.nickname(), o.trait()));
				continue;
			}
			boolean wife = i.female() && r.family().spouse() != null && i.age() >= 18;
			String last = wife ? surname(o, rng) : family;
			// those born here to parents from abroad have, often, a name of both
			String first = !o.foreign() || i.age() >= 18 || rng.nextInt(3) != 0 ? firstName(o, i.female(), i.age(), rng) : NameBank.firstName(i.female(), i.age(), rng);
			out.add(renamed(r, first, last, "", o.trait()));
		}
		return out;
	}
}
