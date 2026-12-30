package it.trapanimafia.civic;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** The confiscated buildings of the city, saved with the world. Immutable; replaced on every change. */
public record CivicData(List<CivicData.Confiscation> confiscations, int nextId) {
	public static final CivicData EMPTY = new CivicData(List.of(), 0);

	/**
	 * The real steps of a confiscation, compressed into game days (docs/CIVIC.md): seals and a judicial administrator,
	 * the confiscation with the Comune's call for projects, the building works, the opening.
	 */
	public enum Phase {
		SEIZED, CONFISCATED, WORKS, OPEN, ABANDONED;

		/** Days the call stays open with no project before the building is left to decay. */
		public static final int DECAY_AFTER = 3;
		/** How many times the Comune publishes its call, how many days apart after the first; then the building goes to a post of the municipal police. */
		public static final int BANDI = 5, OGNI = 4;

		/** Which call is open on a day for a building nobody has asked for: from 1 on; more than {@link #BANDI} when they are over. Pure. */
		public static int bando(Confiscation c, long day) {
			long d = day - c.seizedDay() - 2 - DECAY_AFTER;
			return d < 0 ? 1 : 2 + (int) (d / OGNI);
		}

		/**
		 * The phase on {@code day}. Without a single project when the call should close, the call stays open and the
		 * building waits, then decays ("destinato non vuol dire riutilizzato"); a late project restarts the works the
		 * day after it arrives.
		 */
		public static Phase of(Confiscation c, long day) {
			if (c.assigned()) {
				return OPEN;
			}
			if (c.restartDay() != Long.MIN_VALUE) {
				long r = day - c.restartDay();
				return r < 0 ? CONFISCATED : r == 0 ? WORKS : OPEN;
			}
			long d = day - c.seizedDay();
			if (d <= 0) {
				return SEIZED;
			}
			if (d == 1) {
				return CONFISCATED;
			}
			if (!c.decided() && c.proposals().isEmpty()) {
				return d >= 2 + DECAY_AFTER ? ABANDONED : CONFISCATED;
			}
			return d == 2 ? WORKS : OPEN;
		}
	}

	/**
	 * A building confiscated from a (fictional) organisation: seized on {@code seizedDay}, then assigned to an
	 * association for a social use. {@code plaque}: the final plaque is up; {@code sign}: the phase whose sign stands
	 * by the door (-1: none yet).
	 */
	public record Confiscation(int id, String key, int x, int z, String label, String use, String association, String faction,
							   long seizedDay, boolean assigned, boolean plaque, int sign, java.util.Map<String, Integer> proposals,
							   List<String> proposers, boolean decided, long restartDay) {
		public Confiscation(int id, String key, int x, int z, String label, String use, String association, String faction,
							long seizedDay, boolean assigned, boolean plaque, int sign, java.util.Map<String, Integer> proposals,
							List<String> proposers, boolean decided) {
			this(id, key, x, z, label, use, association, faction, seizedDay, assigned, plaque, sign, proposals, proposers, decided, Long.MIN_VALUE);
		}

		/** A confiscation as created by the seizure: no sign, no proposals yet. */
		public Confiscation(int id, String key, int x, int z, String label, String use, String association, String faction,
							long seizedDay, boolean assigned, boolean plaque, int sign) {
			this(id, key, x, z, label, use, association, faction, seizedDay, assigned, plaque, sign, java.util.Map.of(), List.of(), false);
		}

		public static final Codec<Confiscation> CODEC = RecordCodecBuilder.create(i -> i.group(
				Codec.INT.fieldOf("id").forGetter(Confiscation::id),
				Codec.STRING.fieldOf("key").forGetter(Confiscation::key),
				Codec.INT.fieldOf("x").forGetter(Confiscation::x),
				Codec.INT.fieldOf("z").forGetter(Confiscation::z),
				Codec.STRING.fieldOf("label").forGetter(Confiscation::label),
				Codec.STRING.fieldOf("use").forGetter(Confiscation::use),
				Codec.STRING.fieldOf("association").forGetter(Confiscation::association),
				Codec.STRING.optionalFieldOf("faction", "").forGetter(Confiscation::faction),
				Codec.LONG.fieldOf("seized_day").forGetter(Confiscation::seizedDay),
				Codec.BOOL.optionalFieldOf("assigned", false).forGetter(Confiscation::assigned),
				Codec.BOOL.optionalFieldOf("plaque", false).forGetter(Confiscation::plaque),
				Codec.INT.optionalFieldOf("sign", -1).forGetter(Confiscation::sign),
				Codec.unboundedMap(Codec.STRING, Codec.INT).optionalFieldOf("proposals", java.util.Map.of()).forGetter(Confiscation::proposals),
				Codec.STRING.listOf().optionalFieldOf("proposers", List.of()).forGetter(Confiscation::proposers),
				Codec.BOOL.optionalFieldOf("decided", false).forGetter(Confiscation::decided),
				Codec.LONG.optionalFieldOf("restart_day", Long.MIN_VALUE).forGetter(Confiscation::restartDay)
		).apply(i, Confiscation::new));

		/** Given to who has come with a project of their own: decided, and the works begin tomorrow (phase 29 [AR-46]). */
		public Confiscation affidato(String use, String association, long day) {
			return new Confiscation(id, key, x, z, label, use, association, faction, seizedDay, assigned, plaque, sign, proposals, proposers, true, day + 1);
		}

		public Confiscation assignedNow() {
			return new Confiscation(id, key, x, z, label, use, association, faction, seizedDay, true, plaque, sign, proposals, proposers, decided, restartDay);
		}

		public Confiscation withPlaque() {
			return new Confiscation(id, key, x, z, label, use, association, faction, seizedDay, assigned, true, Phase.OPEN.ordinal(),
					proposals, proposers, decided, restartDay);
		}

		public Confiscation withSign(Phase phase) {
			return new Confiscation(id, key, x, z, label, use, association, faction, seizedDay, assigned, phase == Phase.OPEN, phase.ordinal(),
					proposals, proposers, decided, restartDay);
		}

		/** One more proposal for {@code proposed} from {@code player} (one per player). */
		public Confiscation withProposal(String player, String proposed) {
			java.util.Map<String, Integer> p = new java.util.TreeMap<>(proposals);
			p.merge(proposed, 1, Integer::sum);
			List<String> who = new ArrayList<>(proposers);
			who.add(player);
			return new Confiscation(id, key, x, z, label, use, association, faction, seizedDay, assigned, plaque, sign,
					java.util.Map.copyOf(p), List.copyOf(who), decided, restartDay);
		}

		/** A project arrived after the call should have closed: the works start the day after {@code day}. */
		public Confiscation restartedOn(long day) {
			return new Confiscation(id, key, x, z, label, use, association, faction, seizedDay, assigned, plaque, sign, proposals, proposers, decided, day + 1);
		}

		/** The call for projects is closed: the use is final. */
		public Confiscation decidedAs(String finalUse) {
			String who = ConfiscationPlanner.nostra(association) ? ConfiscationPlanner.association(id, finalUse) : association;
			return new Confiscation(id, key, x, z, label, finalUse, who, faction, seizedDay, assigned, plaque, sign, proposals, proposers, true, restartDay);
		}

		/**
		 * The use the call for projects chooses: the most proposed one; on a tie the neighbourhood's own need wins if it
		 * is among the tied, else the first in alphabetical order; with no proposals, the need of the neighbourhood.
		 */
		public String winner() {
			int best = 0;
			for (int v : proposals.values()) {
				best = Math.max(best, v);
			}
			if (best == 0) {
				return use;
			}
			List<String> tied = new ArrayList<>();
			for (java.util.Map.Entry<String, Integer> e : proposals.entrySet()) {
				if (e.getValue() == best) {
					tied.add(e.getKey());
				}
			}
			java.util.Collections.sort(tied);
			return tied.contains(use) ? use : tied.getFirst();
		}
	}

	public static final Codec<CivicData> CODEC = RecordCodecBuilder.create(i -> i.group(
			Confiscation.CODEC.listOf().optionalFieldOf("confiscations", List.of()).forGetter(CivicData::confiscations),
			Codec.INT.optionalFieldOf("next_id", 0).forGetter(CivicData::nextId)
	).apply(i, CivicData::new));

	public CivicData with(Confiscation c) {
		List<Confiscation> list = new ArrayList<>(confiscations);
		list.removeIf(x -> x.id() == c.id());
		list.add(c);
		return new CivicData(List.copyOf(list), Math.max(nextId, c.id() + 1));
	}

	public Set<String> takenKeys() {
		Set<String> keys = new HashSet<>();
		for (Confiscation c : confiscations) {
			keys.add(c.key());
		}
		return keys;
	}
}
