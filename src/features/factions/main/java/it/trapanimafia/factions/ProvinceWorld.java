package it.trapanimafia.factions;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.factions.ProvincialGroup.Network;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.SplittableRandom;

/**
 * The groups of the province and their networks, day by day (docs/FACTIONS.md). Relations drift a little every
 * day; a group leaves its network after a quarrel with another member, an independent group joins a network it gets
 * on with, groups outside a network make and break alliances with the organisations of Trapani; once a cycle an
 * operation of the forces of order hits the strongest network or group, and a network whose members are all weak
 * dissolves. Every change becomes a piece of news ("Dalla provincia"), always with a civic voice beside it. Pure
 * functions, unit-tested in {@code ProvinceWorldTest}.
 */
public final class ProvinceWorld {
	/** Relation thresholds: alliance, break of an alliance, leaving a network, joining one, a network coming back. */
	public static final int ALLY = 50, BREAK = 20, LEAVE = -25, JOIN = 45, REFORM = 60;
	/** The day of the cycle of the operation, how much it weakens, below which a group is weak. */
	public static final int OPERATION_DAY = 14, HIT = 40, WEAK = 30;
	/** A sealed letter delivered by the player: the relation grows; an opened one costs this much instead. */
	public static final int LETTER = 15, LETTER_OPENED = 10, LETTER_STRENGTH = 5;
	/** An inquiry of the Gazzetta: how much the members of the network trust each other less. */
	public static final int EXPOSED = 20;
	static final String[] OPERATIONS = {"Zagara", "Maestrale", "Fenicottero", "Gelsomino", "Libellula", "Corallo", "Scirocco", "Pietra Bianca"};
	/** Events caused by a player (a letter handed to the Carabinieri, an investigation, an inquiry): first in the news. */
	static final java.util.Set<String> PLAYER_EVENTS = java.util.Set.of("operation_report", "operation_board", "inquiry");
	static final int MAX_EVENTS = 12;
	static final String NEWS = "trapani_mafia.news.province.";

	/**
	 * Relations ("g:id|f:id" and "g:a|g:b", -100..100), the network of each group ("" none), the organisation of
	 * Trapani it is allied with ("" none), its strength (0..100), the recent events ("day|key|arg|arg") and the
	 * last day played.
	 */
	public record State(Map<String, Integer> relations, Map<String, String> network, Map<String, String> ally,
						Map<String, Integer> strength, List<String> events, long lastDay) {
		public static final Codec<State> CODEC = RecordCodecBuilder.create(i -> i.group(
				Codec.unboundedMap(Codec.STRING, Codec.INT).fieldOf("relations").forGetter(State::relations),
				Codec.unboundedMap(Codec.STRING, Codec.STRING).fieldOf("network").forGetter(State::network),
				Codec.unboundedMap(Codec.STRING, Codec.STRING).fieldOf("ally").forGetter(State::ally),
				Codec.unboundedMap(Codec.STRING, Codec.INT).fieldOf("strength").forGetter(State::strength),
				Codec.STRING.listOf().optionalFieldOf("events", List.of()).forGetter(State::events),
				Codec.LONG.optionalFieldOf("last_day", Long.MIN_VALUE).forGetter(State::lastDay)
		).apply(i, State::new));
	}

	/** Where a group stands: "rete" (with the network id), "alleato" (with the organisation id) or "autonomo". */
	public record Stance(String kind, String with) {
	}

	/**
	 * Whom a letter of an organisation of Trapani goes to, and why: "rete" (a member of the network the organisation
	 * works with; {@code with} is the network id), "accordo" (the group allied with it; {@code with} is the
	 * organisation id) or "proposta" (the free group it gets on with best, to propose working together).
	 */
	public record Addressee(ProvincialGroup group, String purpose, String with) {
	}

	private ProvinceWorld() {
	}

	static String g(ProvincialGroup x) {
		return "g:" + x.id();
	}

	static String f(Faction x) {
		return "f:" + x.id();
	}

	static String key(String a, String b) {
		return a.compareTo(b) < 0 ? a + "|" + b : b + "|" + a;
	}

	public static int relation(State s, ProvincialGroup a, ProvincialGroup b) {
		return s.relations().getOrDefault(key(g(a), g(b)), 0);
	}

	public static int relation(State s, ProvincialGroup a, Faction b) {
		return s.relations().getOrDefault(key(g(a), f(b)), 0);
	}

	/** The province at the start of a world: the alliances and networks of docs/FACTIONS.md. */
	public static State initial(long seed) {
		SplittableRandom rng = new SplittableRandom(seed ^ 0x9A0C1L);
		ProvincialGroup[] all = ProvincialGroup.values();
		Map<String, Integer> rel = new HashMap<>();
		for (ProvincialGroup a : all) {
			for (Faction t : Faction.values()) {
				rel.put(key(g(a), f(t)), rng.nextInt(31) - 15);
			}
			for (ProvincialGroup b : all) {
				if (a.ordinal() < b.ordinal()) {
					rel.put(key(g(a), g(b)), rng.nextInt(31) - 15);
				}
			}
		}
		Map<String, String> net = new HashMap<>(), ally = new HashMap<>();
		Map<String, Integer> strength = new HashMap<>();
		for (ProvincialGroup a : all) {
			net.put(a.id(), a.initialNetwork() == null ? "" : a.initialNetwork().id());
			ally.put(a.id(), a.initialAlly() == null ? "" : a.initialAlly().id());
			strength.put(a.id(), 60 + rng.nextInt(21));
			if (a.initialAlly() != null) {
				rel.put(key(g(a), f(a.initialAlly())), 60);
			}
			if (a.initialNetwork() != null) {
				for (ProvincialGroup b : all) {
					if (b != a && b.initialNetwork() == a.initialNetwork()) {
						rel.put(key(g(a), g(b)), 55);
					}
				}
				if (a.initialNetwork().partner() != null) {
					rel.put(key(g(a), f(a.initialNetwork().partner())), 50);
				}
			}
		}
		return new State(Map.copyOf(rel), Map.copyOf(net), Map.copyOf(ally), Map.copyOf(strength), List.of(), Long.MIN_VALUE);
	}

	public static Stance stance(State s, ProvincialGroup x) {
		String n = s.network().getOrDefault(x.id(), "");
		if (!n.isEmpty()) {
			return new Stance("rete", n);
		}
		String a = s.ally().getOrDefault(x.id(), "");
		return a.isEmpty() ? new Stance("autonomo", "") : new Stance("alleato", a);
	}

	/** The members of a network now. */
	public static List<ProvincialGroup> members(State s, Network n) {
		List<ProvincialGroup> out = new ArrayList<>();
		for (ProvincialGroup x : ProvincialGroup.values()) {
			if (n.id().equals(s.network().get(x.id()))) {
				out.add(x);
			}
		}
		return out;
	}

	/** One day in the province. */
	public static State step(State s, long day, long seed) {
		SplittableRandom rng = new SplittableRandom(seed ^ (day * 0x9E3779B97F4A7C15L) ^ 0x5EEDL);
		Map<String, Integer> rel = new HashMap<>();
		for (Map.Entry<String, Integer> e : s.relations().entrySet()) {
			int v = e.getValue() + rng.nextInt(7) - 3;
			if (v > 80) {
				v -= rng.nextInt(4);
			}
			if (v < -80) {
				v += rng.nextInt(4);
			}
			rel.put(e.getKey(), Math.clamp(v, -100, 100));
		}
		Map<String, String> net = new HashMap<>(s.network()), ally = new HashMap<>(s.ally());
		Map<String, Integer> strength = new HashMap<>();
		for (ProvincialGroup x : ProvincialGroup.values()) {
			strength.put(x.id(), Math.min(100, s.strength().getOrDefault(x.id(), 50) + 1));
		}
		List<String> events = new ArrayList<>();
		ProvincialGroup[] all = ProvincialGroup.values();
		// a quarrel inside a network: the group goes its own way
		for (ProvincialGroup x : all) {
			String n = net.getOrDefault(x.id(), "");
			if (n.isEmpty()) {
				continue;
			}
			for (ProvincialGroup y : all) {
				if (y != x && n.equals(net.get(y.id())) && rel.getOrDefault(key(g(x), g(y)), 0) < LEAVE) {
					net.put(x.id(), "");
					events.add(event(day, "left", x.nameKey(), Network.byId(n).nameKey()));
					break;
				}
			}
		}
		// outside the networks: alliances with the organisations of Trapani are made and broken
		for (ProvincialGroup x : all) {
			if (!net.getOrDefault(x.id(), "").isEmpty()) {
				ally.put(x.id(), "");
				continue;
			}
			String current = ally.getOrDefault(x.id(), "");
			if (!current.isEmpty()) {
				Faction t = Faction.byId(current);
				if (t == null || rel.getOrDefault(key(g(x), f(t)), 0) < BREAK) {
					ally.put(x.id(), "");
					if (t != null) {
						events.add(event(day, "ally_broken", x.nameKey(), t.shortKey()));
					}
				}
				continue;
			}
			Faction best = null;
			for (Faction t : Faction.values()) {
				if (best == null || rel.getOrDefault(key(g(x), f(t)), 0) > rel.getOrDefault(key(g(x), f(best)), 0)) {
					best = t;
				}
			}
			if (best != null && rel.getOrDefault(key(g(x), f(best)), 0) >= ALLY) {
				ally.put(x.id(), best.id());
				events.add(event(day, "ally", x.nameKey(), best.shortKey()));
			}
		}
		// an independent group joins a network it gets on with
		for (ProvincialGroup x : all) {
			if (!net.getOrDefault(x.id(), "").isEmpty() || !ally.getOrDefault(x.id(), "").isEmpty()) {
				continue;
			}
			for (Network n : Network.values()) {
				List<ProvincialGroup> members = new ArrayList<>();
				for (ProvincialGroup y : all) {
					if (n.id().equals(net.get(y.id()))) {
						members.add(y);
					}
				}
				boolean welcome = !members.isEmpty();
				for (ProvincialGroup y : members) {
					welcome &= rel.getOrDefault(key(g(x), g(y)), 0) >= JOIN;
				}
				if (welcome) {
					net.put(x.id(), n.id());
					events.add(event(day, "joined", x.nameKey(), n.nameKey()));
					break;
				}
			}
		}
		// a network with nobody left comes back when two independent groups get on well
		for (Network n : Network.values()) {
			if (net.containsValue(n.id())) {
				continue;
			}
			outer:
			for (ProvincialGroup a : all) {
				for (ProvincialGroup b : all) {
					if (a.ordinal() < b.ordinal() && free(net, ally, a) && free(net, ally, b) && rel.getOrDefault(key(g(a), g(b)), 0) >= REFORM) {
						net.put(a.id(), n.id());
						net.put(b.id(), n.id());
						events.add(event(day, "formed", a.nameKey(), b.nameKey(), n.nameKey()));
						break outer;
					}
				}
			}
		}
		State next = withEvents(new State(Map.copyOf(rel), Map.copyOf(net), Map.copyOf(ally), Map.copyOf(strength), s.events(), day), events, day);
		// once a cycle, the forces of order
		return CityCalendar.cycleDay(day) == OPERATION_DAY ? operation(next, day) : next;
	}

	private static boolean free(Map<String, String> net, Map<String, String> ally, ProvincialGroup x) {
		return net.getOrDefault(x.id(), "").isEmpty() && ally.getOrDefault(x.id(), "").isEmpty();
	}

	/**
	 * An operation of the forces of order against the strongest network (two members or more) or, without one, the
	 * strongest group: their strength falls; a network whose members are all weak dissolves.
	 */
	public static State operation(State s, long day) {
		Network target = null;
		int best = -1;
		for (Network n : Network.values()) {
			List<ProvincialGroup> members = members(s, n);
			int total = 0;
			for (ProvincialGroup x : members) {
				total += s.strength().getOrDefault(x.id(), 0);
			}
			if (members.size() >= 2 && total > best) {
				best = total;
				target = n;
			}
		}
		if (target != null) {
			return hit(s, day, members(s, target), target.nameKey(), "operation", 0);
		}
		ProvincialGroup strongest = null;
		for (ProvincialGroup x : ProvincialGroup.values()) {
			if (strongest == null || s.strength().getOrDefault(x.id(), 0) > s.strength().getOrDefault(strongest.id(), 0)) {
				strongest = x;
			}
		}
		return hit(s, day, List.of(strongest), strongest.nameKey(), "operation", 0);
	}

	/**
	 * An operation of the DDA against one group, set off by the player: its network if it is in one with two members
	 * or more, the group alone otherwise. {@code type}: "operation_report" (a letter handed to the Carabinieri) or
	 * "operation_board" (an investigation on the board).
	 */
	public static State operationAgainst(State s, long day, ProvincialGroup g, String type) {
		String n = s.network().getOrDefault(g.id(), "");
		Network net = n.isEmpty() ? null : Network.byId(n);
		if (net != null && members(s, net).size() >= 2) {
			return operationAgainst(s, day, net, type);
		}
		return hit(s, day, List.of(g), g.nameKey(), type, 3);
	}

	/** An operation of the DDA against a whole network, set off by the player (see above). */
	public static State operationAgainst(State s, long day, Network n, String type) {
		List<ProvincialGroup> members = members(s, n);
		return members.isEmpty() ? s : hit(s, day, members, n.nameKey(), type, "operation_board".equals(type) ? 5 : 3);
	}

	/** The groups hit lose strength; every network whose members are all weak dissolves. */
	private static State hit(State s, long day, List<ProvincialGroup> targets, String targetKey, String type, int nameOffset) {
		Map<String, Integer> strength = new HashMap<>(s.strength());
		Map<String, String> net = new HashMap<>(s.network());
		List<String> events = new ArrayList<>();
		for (ProvincialGroup x : targets) {
			strength.put(x.id(), Math.max(0, strength.getOrDefault(x.id(), 0) - HIT));
		}
		events.add(event(day, type, "=" + operationName(day, nameOffset), targetKey));
		for (Network n : Network.values()) {
			List<ProvincialGroup> members = members(s, n);
			boolean weak = !members.isEmpty();
			for (ProvincialGroup x : members) {
				weak &= strength.getOrDefault(x.id(), 0) < WEAK;
			}
			if (weak) {
				for (ProvincialGroup x : members) {
					net.put(x.id(), "");
				}
				events.add(event(day, "dissolved", n.nameKey()));
			}
		}
		return withEvents(new State(s.relations(), Map.copyOf(net), s.ally(), Map.copyOf(strength), s.events(), s.lastDay()), events, s.lastDay());
	}

	/** The code name of an operation: one per cycle, the ones set off by players a few names further on. */
	static String operationName(long day, int offset) {
		return OPERATIONS[(int) Math.floorMod(Math.floorDiv(day, CityCalendar.CYCLE) + offset, (long) OPERATIONS.length)];
	}

	/**
	 * The group an organisation of Trapani writes to: the strongest member of the network it works with; else the
	 * strongest group allied with it; else the group it gets on with best among those in no network and allied with
	 * nobody (a proposal); else, if every group is taken, the one it gets on with best.
	 */
	public static Addressee addressee(State s, Faction f) {
		for (Network n : Network.values()) {
			if (n.partner() == f) {
				ProvincialGroup g = strongest(s, members(s, n));
				if (g != null) {
					return new Addressee(g, "rete", n.id());
				}
			}
		}
		List<ProvincialGroup> allies = new ArrayList<>(), free = new ArrayList<>();
		for (ProvincialGroup x : ProvincialGroup.values()) {
			if (f.id().equals(s.ally().get(x.id())) && s.network().getOrDefault(x.id(), "").isEmpty()) {
				allies.add(x);
			} else if (free(s.network(), s.ally(), x)) {
				free.add(x);
			}
		}
		ProvincialGroup ally = strongest(s, allies);
		if (ally != null) {
			return new Addressee(ally, "accordo", f.id());
		}
		List<ProvincialGroup> pool = free.isEmpty() ? List.of(ProvincialGroup.values()) : free;
		ProvincialGroup best = null;
		for (ProvincialGroup x : pool) {
			if (best == null || relation(s, x, f) > relation(s, best, f)) {
				best = x;
			}
		}
		return new Addressee(best, "proposta", "");
	}

	private static ProvincialGroup strongest(State s, List<ProvincialGroup> groups) {
		ProvincialGroup best = null;
		for (ProvincialGroup x : groups) {
			if (best == null || s.strength().getOrDefault(x.id(), 0) > s.strength().getOrDefault(best.id(), 0)) {
				best = x;
			}
		}
		return best;
	}

	/**
	 * A letter of an organisation reached a group. Sealed, the relation grows (and in the network the organisation
	 * works with, every member gains a little strength); opened on the way, the group takes offence.
	 */
	public static State letterDelivered(State s, ProvincialGroup g, Faction f, boolean sealed) {
		Map<String, Integer> rel = new HashMap<>(s.relations());
		String k = key(g(g), f(f));
		rel.put(k, Math.clamp(rel.getOrDefault(k, 0) + (sealed ? LETTER : -LETTER_OPENED), -100, 100));
		Map<String, Integer> strength = new HashMap<>(s.strength());
		Network n = Network.byId(s.network().getOrDefault(g.id(), ""));
		if (sealed && n != null && n.partner() == f) {
			for (ProvincialGroup x : members(s, n)) {
				strength.put(x.id(), Math.min(100, strength.getOrDefault(x.id(), 0) + LETTER_STRENGTH));
			}
		}
		return new State(Map.copyOf(rel), s.network(), s.ally(), Map.copyOf(strength), s.events(), s.lastDay());
	}

	/** The Gazzetta publishes an inquiry on a network: its members trust each other less. */
	public static State exposed(State s, long day, Network n) {
		List<ProvincialGroup> members = members(s, n);
		Map<String, Integer> rel = new HashMap<>(s.relations());
		for (ProvincialGroup a : members) {
			for (ProvincialGroup b : members) {
				if (a.ordinal() < b.ordinal()) {
					String k = key(g(a), g(b));
					rel.put(k, Math.clamp(rel.getOrDefault(k, 0) - EXPOSED, -100, 100));
				}
			}
		}
		State next = new State(Map.copyOf(rel), s.network(), s.ally(), s.strength(), s.events(), s.lastDay());
		return withEvents(next, List.of(event(day, "inquiry", n.nameKey())), s.lastDay());
	}

	/** Adds events (keeping the last {@link #MAX_EVENTS}) and sets the last day played to {@code lastDay}. */
	private static State withEvents(State s, List<String> added, long lastDay) {
		if (added.isEmpty()) {
			return new State(s.relations(), s.network(), s.ally(), s.strength(), s.events(), lastDay);
		}
		List<String> events = new ArrayList<>(s.events());
		events.addAll(added);
		while (events.size() > MAX_EVENTS) {
			events.removeFirst();
		}
		return new State(s.relations(), s.network(), s.ally(), s.strength(), List.copyOf(events), lastDay);
	}

	static String event(long day, String type, String... args) {
		return day + "|" + NEWS + type + (args.length == 0 ? "" : "|" + String.join("|", args));
	}

	/**
	 * The news of the province on {@code day} as "key|arg|arg" (arguments are translation keys, or literal text after
	 * "="), or null: the last event a player set off that day, else the first event of the day.
	 */
	public static String news(State s, long day) {
		if (s == null) {
			return null;
		}
		String first = null, player = null;
		for (String e : s.events()) {
			String[] p = e.split("\\|", 3);
			if (p.length >= 2 && Long.parseLong(p[0]) == day) {
				String body = e.substring(p[0].length() + 1);
				if (first == null) {
					first = body;
				}
				if (PLAYER_EVENTS.contains(p[1].substring(NEWS.length()))) {
					player = body;
				}
			}
		}
		return player != null ? player : first;
	}
}
