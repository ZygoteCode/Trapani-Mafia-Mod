package it.trapanimafia.investigation;

import it.trapanimafia.investigation.InvestigationCase.Lead;
import it.trapanimafia.investigation.InvestigationCase.Suspect;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.SplittableRandom;

/**
 * Builds a case from the population (pure function of the people and the seed, unit-tested). The culprit and two
 * decoys are real residents; the decoys share some traits with the culprit, so that several leads are needed and
 * every decoy is excluded by at least one of them.
 */
public final class CaseGenerator {
	static final String[] ATTRIBUTES = {Lead.SEX_AGE, Lead.JOB, Lead.HOME, Lead.INITIALS, Lead.BAR};
	/** Theft at a shop, phone scam on an elderly person at home, pressure on shopkeepers, online fraud (Polizia Postale). */
	public static final String[] KINDS = {"furto", "truffa", "busta", "online"};

	/** Where something has happened: what one calls the place, and its column. */
	public record Scena(String luogo, int x, int z) {
	}

	/** A kind of case that another part of the game brings (phase 29 [AR-30]): when it may come up, and where, by the seed; it has words of its own for every lead. */
	public record Altro(String kind, java.util.function.BooleanSupplier quando, java.util.function.LongFunction<Scena> dove) {
	}

	private static final List<Altro> ALTRI = new java.util.concurrent.CopyOnWriteArrayList<>();

	public static void aggiungi(Altro one) {
		ALTRI.add(one);
	}

	/** The kinds that may come up now: those of always, and those of the parts that are on. */
	static String[] adesso(String... always) {
		List<String> out = new ArrayList<>(List.of(always));
		ALTRI.stream().filter(a -> a.quando.getAsBoolean()).forEach(a -> out.add(a.kind));
		return out.toArray(String[]::new);
	}

	private static Altro altro(String kind) {
		return ALTRI.stream().filter(a -> a.kind.equals(kind)).findFirst().orElse(null);
	}

	/** What comes at the end of the keys of its leads: nothing for those of always. */
	static String parole(String kind) {
		return "online".equals(kind) || altro(kind) != null ? "." + kind : "";
	}

	private CaseGenerator() {
	}

	/** A resident as the generator sees them. {@code excluded}: officers, magistrates, the player's family, children. */
	public record Person(String id, String name, String fullName, int age, boolean female, String professionKey, boolean shopkeeper,
						 boolean pensioner, String homeStreet, int homeX, int homeZ, String workPlace, int workX, int workZ, boolean hasWork,
						 String barStreet, int barX, int barZ, boolean faction, boolean excluded) {
		public String initials() {
			StringBuilder b = new StringBuilder();
			for (String part : fullName.trim().split("\\s+")) {
				if (!part.isEmpty()) {
					b.append(Character.toUpperCase(part.charAt(0))).append('.');
				}
			}
			return b.toString();
		}

		Suspect card() {
			return new Suspect(id, name, age, female, professionKey, homeStreet, initials(), barStreet);
		}

		double distanceTo(int x, int z) {
			double home = Math.hypot(homeX - x, homeZ - z);
			double work = hasWork ? Math.hypot(workX - x, workZ - z) : Double.MAX_VALUE;
			return Math.min(home, work);
		}
	}

	/** @return the case, or null when the population cannot provide one of this kind */
	public static InvestigationCase generate(String id, String kind, List<Person> people, long seed, long day) {
		Altro other = altro(kind);
		if (other != null) {
			Scena at = other.dove.apply(seed);
			return at == null ? null : generate(id, kind, people, seed, day, at);
		}
		return generate(id, kind, people, seed, day, null);
	}

	/** The same where one knows where it has happened: whoever has called lives or works nearest to it. */
	public static InvestigationCase generate(String id, String kind, List<Person> people, long seed, long day, Scena at) {
		SplittableRandom rng = new SplittableRandom(seed);
		boolean atHome = kind.equals("truffa") || kind.equals("online");
		List<Person> victims = at != null ? people.stream().filter(p -> !p.excluded() && p.age() >= 24).sorted(Comparator.comparingDouble(p -> p.distanceTo(at.x, at.z))).limit(6).toList() : people.stream().filter(p -> !p.excluded() && switch (kind) {
			case "truffa" -> p.pensioner() && p.age() >= 70;
			case "online" -> p.age() >= 25 && !p.homeStreet().isEmpty();
			default -> p.shopkeeper() && p.hasWork() && !p.workPlace().isEmpty();
		}).toList();
		if (victims.isEmpty()) {
			return null;
		}
		Person victim = victims.get(rng.nextInt(victims.size()));
		int sceneX = at != null ? at.x : atHome ? victim.homeX() : victim.workX();
		int sceneZ = at != null ? at.z : atHome ? victim.homeZ() : victim.workZ();
		String place = at != null ? at.luogo : atHome ? victim.homeStreet() : victim.workPlace();

		List<Person> candidates = people.stream().filter(p -> !p.excluded() && p != victim && p.age() >= 20 && p.age() <= 70
				&& !p.homeStreet().isEmpty() && !p.barStreet().isEmpty()).toList();
		if (candidates.size() < 6) {
			return null;
		}
		List<Person> pool = candidates;
		if (kind.equals("busta") || kind.equals("traffico")) { // behind these there is always one of the organisations of the game
			List<Person> members = candidates.stream().filter(Person::faction).toList();
			if (!members.isEmpty()) {
				pool = members;
			}
		}
		Person culprit = pool.get(rng.nextInt(pool.size()));
		Suspect culpritCard = culprit.card();

		// decoys: the residents most similar to the culprit, never identical on every trait
		List<Person> others = new ArrayList<>(candidates);
		others.remove(culprit);
		long tieSeed = rng.nextLong();
		others.sort(Comparator.comparingInt((Person p) -> -shared(culpritCard, p.card()))
				.thenComparingLong(p -> (p.id().hashCode() * 0x9E3779B97F4A7C15L) ^ tieSeed));
		List<Person> decoys = new ArrayList<>(2);
		for (Person p : others) {
			if (shared(culpritCard, p.card()) < ATTRIBUTES.length) {
				decoys.add(p);
				if (decoys.size() == 2) {
					break;
				}
			}
		}
		if (decoys.size() < 2) {
			return null;
		}

		// witnesses: people who live or work closest to the scene
		List<Person> witnesses = people.stream()
				.filter(p -> !p.excluded() && p != victim && p != culprit && !decoys.contains(p) && p.age() >= 16)
				.sorted(Comparator.comparingDouble(p -> p.distanceTo(sceneX, sceneZ)))
				.limit(3).toList();
		if (witnesses.size() < 3) {
			return null;
		}
		List<Lead> leads = new ArrayList<>(5);
		String[] witnessAttributes = {Lead.SEX_AGE, Lead.JOB, Lead.HOME};
		for (int i = 0; i < 3; i++) {
			Person w = witnesses.get(i);
			boolean atWork = w.hasWork() && Math.hypot(w.workX() - sceneX, w.workZ() - sceneZ) < Math.hypot(w.homeX() - sceneX, w.homeZ() - sceneZ);
			leads.add(new Lead("t" + (i + 1), Lead.WITNESS, w.id(), w.name(), atWork ? w.workX() : w.homeX(), atWork ? w.workZ() : w.homeZ(),
					witnessAttributes[i], culpritCard.attribute(witnessAttributes[i]), false));
		}
		leads.add(new Lead("i1", Lead.CLUE, "", "", sceneX + 2, sceneZ + 2, Lead.INITIALS, culpritCard.initials(), false));
		leads.add(new Lead("i2", Lead.CLUE, "", "", culprit.barX(), culprit.barZ(), Lead.BAR, culpritCard.barStreet(), false));

		List<Suspect> suspects = new ArrayList<>(List.of(culpritCard, decoys.get(0).card(), decoys.get(1).card()));
		for (int i = suspects.size() - 1; i > 0; i--) {
			int j = rng.nextInt(i + 1);
			Suspect t = suspects.get(i);
			suspects.set(i, suspects.get(j));
			suspects.set(j, t);
		}
		return new InvestigationCase(id, kind, victim.name(), place, sceneX, sceneZ, culprit.id(), List.copyOf(suspects), List.copyOf(leads),
				day, InvestigationCase.OPEN);
	}

	static int shared(Suspect a, Suspect b) {
		int n = 0;
		for (String attribute : ATTRIBUTES) {
			if (a.attribute(attribute).equals(b.attribute(attribute))) {
				n++;
			}
		}
		return n;
	}

	/** Translation key of a case title ("trapani_mafia.case.furto" ...). */
	public static String titleKey(String kind) {
		return "trapani_mafia.case." + kind.toLowerCase(Locale.ROOT);
	}
}
