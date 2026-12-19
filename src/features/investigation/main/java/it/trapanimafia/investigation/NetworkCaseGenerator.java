package it.trapanimafia.investigation;

import it.trapanimafia.investigation.InvestigationCase.Lead;
import it.trapanimafia.investigation.InvestigationCase.Suspect;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.SplittableRandom;

/**
 * A case on a network of the province: «follow the network, not the boss» (docs/studi/MAFIA_PROVINCIA_TRAPANI.md,
 * idea 16). The seven groups of the province are the cards on the board. Each lead links two members of the network
 * (phone records at the courthouse, the harbour master's register, company records at the town hall, what people
 * say), links a member with the organisation of Trapani the network works with, or rules a group out. The player
 * marks who is in the network and sends it to the DDA of Palermo (law enforcement) or publishes it (journalists).
 * Pure function of the network, the population and the seed; unit-tested in {@code NetworkCaseGeneratorTest}.
 */
public final class NetworkCaseGenerator {
	public static final String KIND = "rete";
	/** What a lead says: two members are linked, a member works with the organisation of Trapani, a group is not in it. */
	public static final String LINK = "legame", PARTNER = "partner", OUTSIDE = "estraneo";
	/** The clues and where they are: phone records, the harbour master's register, company records. */
	public static final String RECORDS = "tabulati", REGISTER = "registro", COMPANIES = "visura";
	/** What people say (the source of a witness statement). */
	public static final String WORD = "voce";
	static final int LEADS = 5;
	/** The longest chain of links the leads spell out. */
	static final int MAX_LINKS = 4;

	/** A place where a clue waits, by source. */
	public record Place(String source, int x, int z) {
	}

	private NetworkCaseGenerator() {
	}

	/**
	 * The cards of the groups of the province: id, name and business as translation keys, strength in place of the
	 * age, the zone in place of the street. Every text stays within what the network codec of a card allows.
	 */
	public static List<Suspect> provinceCards(java.util.Map<String, Integer> strength) {
		List<Suspect> cards = new ArrayList<>();
		for (it.trapanimafia.factions.ProvincialGroup g : it.trapanimafia.factions.ProvincialGroup.values()) {
			cards.add(new Suspect(g.id(), g.nameKey(), strength.getOrDefault(g.id(), 0), false,
					"trapani_mafia.group." + g.id() + ".business", g.zone().key(), "", ""));
		}
		return cards;
	}

	/**
	 * @param network   the network's id (kept as the case's "victim", never shown)
	 * @param nameKey   the network's name, a translation key (the case's "place", shown in the title)
	 * @param members   ids of its member groups, two or more
	 * @param partner   id of the organisation of Trapani it works with, or ""
	 * @param cards     the cards of every group of the province (members and the others)
	 * @param places    where the phone records, the register and the company records are
	 * @return the case, or null when there are not two members or the population has no witnesses
	 */
	public static InvestigationCase generate(String id, String network, String nameKey, List<String> members, String partner,
											 List<Suspect> cards, List<CaseGenerator.Person> people, List<Place> places, long seed, long day) {
		if (members.size() < 2 || places.isEmpty()) {
			return null;
		}
		SplittableRandom rng = new SplittableRandom(seed);
		List<String> inside = new ArrayList<>(members);
		shuffle(inside, rng);
		List<String> outside = new ArrayList<>();
		for (Suspect c : cards) {
			if (!members.contains(c.id())) {
				outside.add(c.id());
			}
		}
		shuffle(outside, rng);
		// what the leads say: a chain of links through the members, the organisation of Trapani, then groups ruled out
		List<String[]> said = new ArrayList<>();
		for (int i = 0; i + 1 < inside.size() && said.size() < MAX_LINKS; i++) {
			said.add(new String[]{LINK, inside.get(i) + "|" + inside.get(i + 1)});
		}
		if (!partner.isEmpty() && said.size() < LEADS) {
			said.add(new String[]{PARTNER, inside.get(rng.nextInt(inside.size())) + "|f:" + partner});
		}
		for (int i = 0; i < outside.size() && said.size() < LEADS; i++) {
			said.add(new String[]{OUTSIDE, outside.get(i)});
		}
		shuffle(said, rng);

		// two witnesses: adults of the town outside every organisation, never priests, doctors or teachers
		List<CaseGenerator.Person> pool = people.stream().filter(p -> !p.excluded() && !p.faction() && p.age() >= 25
				&& !p.homeStreet().isEmpty() && !p.professionKey().endsWith(".prete") && !p.professionKey().endsWith(".medico")
				&& !p.professionKey().endsWith(".insegnante")).sorted(Comparator.comparing(CaseGenerator.Person::id)).toList();
		if (pool.size() < 2) {
			return null;
		}
		List<CaseGenerator.Person> witnesses = new ArrayList<>(2);
		while (witnesses.size() < 2) {
			CaseGenerator.Person w = pool.get(rng.nextInt(pool.size()));
			if (!witnesses.contains(w)) {
				witnesses.add(w);
			}
		}
		// the sources, in order: the clues first, then the witnesses
		List<Lead> leads = new ArrayList<>(said.size());
		int clue = 0, witness = 0;
		for (int i = 0; i < said.size(); i++) {
			String[] s = said.get(i);
			boolean byWitness = (i % 2 == 1 && witness < witnesses.size()) || clue >= places.size();
			if (byWitness && witness < witnesses.size()) {
				CaseGenerator.Person w = witnesses.get(witness++);
				leads.add(new Lead(WORD + witness, Lead.WITNESS, w.id(), w.name(), w.hasWork() ? w.workX() : w.homeX(),
						w.hasWork() ? w.workZ() : w.homeZ(), s[0], WORD + ":" + s[1], false));
			} else {
				Place place = places.get(clue % places.size());
				// a place used twice (when the town lacks one of them) gets a second id
				String lid = clue < places.size() ? place.source() : place.source() + clue;
				clue++;
				leads.add(new Lead(lid, Lead.CLUE, "", "", place.x(), place.z(), s[0], place.source() + ":" + s[1], false));
			}
		}
		Place scene = places.getFirst();
		List<String> truth = new ArrayList<>(members);
		truth.sort(String::compareTo);
		return new InvestigationCase(id, KIND, network, nameKey, scene.x(), scene.z(), String.join(",", truth), List.copyOf(cards),
				List.copyOf(leads), day, InvestigationCase.OPEN);
	}

	private static <T> void shuffle(List<T> list, SplittableRandom rng) {
		for (int i = list.size() - 1; i > 0; i--) {
			int j = rng.nextInt(i + 1);
			T t = list.get(i);
			list.set(i, list.get(j));
			list.set(j, t);
		}
	}

	/** The members of the network (server side: the client never receives them). */
	public static Set<String> members(InvestigationCase c) {
		Set<String> out = new HashSet<>();
		for (String id : c.culprit().split(",")) {
			if (!id.isBlank()) {
				out.add(id);
			}
		}
		return out;
	}

	/** What a found lead says, without its source: {attribute, first id, second id or "f:organisation" or ""}. */
	public static String[] statement(Lead lead) {
		String v = lead.value();
		int colon = v.indexOf(':');
		String body = colon < 0 ? v : v.substring(colon + 1);
		String[] ids = body.split("\\|", 2);
		return new String[]{lead.attribute(), ids[0], ids.length > 1 ? ids[1] : ""};
	}

	/** Where a lead comes from: tabulati, registro, visura or voce. */
	public static String source(Lead lead) {
		int colon = lead.value().indexOf(':');
		return colon < 0 ? WORD : lead.value().substring(0, colon);
	}

	/** The groups the found leads link to the network (the threads on the board). */
	public static Set<String> linked(InvestigationCase c) {
		Set<String> out = new HashSet<>();
		for (Lead l : c.leads()) {
			if (l.found() && (LINK.equals(l.attribute()) || PARTNER.equals(l.attribute()))) {
				String[] s = statement(l);
				out.add(s[1]);
				if (LINK.equals(l.attribute())) {
					out.add(s[2]);
				}
			}
		}
		return out;
	}

	/** The groups the found leads rule out. */
	public static Set<String> ruledOut(InvestigationCase c) {
		Set<String> out = new HashSet<>();
		for (Lead l : c.leads()) {
			if (l.found() && OUTSIDE.equals(l.attribute())) {
				out.add(statement(l)[1]);
			}
		}
		return out;
	}
}
