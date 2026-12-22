package it.trapanimafia.realestate;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Who owns what among the real lots and shops of Trapani. Keys: {@code lot/<building osm ref>/<lot index>} and
 * {@code shop/<poi osm ref>}. Stored on the overworld; replaced on every change (immutable map inside).
 *
 * @param lastSettledDay last game day whose rents, salaries and incomes were settled
 */
public record PropertyRegistry(Map<String, Ownership> owned, long lastSettledDay) {
	public static final PropertyRegistry EMPTY = new PropertyRegistry(Map.of(), -1);

	/**
	 * @param kind     affitto (rented home), proprieta (bought home), mutuo (home bought with a mortgage) or attivita (business)
	 * @param unpaid   rent days not paid in a row (eviction at 3)
	 * @param lastTill shop till at the last settlement (businesses: income from players' purchases); for a home bought at the notary's what was paid for it
	 */
	public record Ownership(String owner, String kind, long since, int unpaid, long lastTill, long dailyCents, String label, int x, int z,
							long debt) {
		public static final Codec<Ownership> CODEC = RecordCodecBuilder.create(i -> i.group(
				Codec.STRING.fieldOf("owner").forGetter(Ownership::owner),
				Codec.STRING.fieldOf("kind").forGetter(Ownership::kind),
				Codec.LONG.optionalFieldOf("since", 0L).forGetter(Ownership::since),
				Codec.INT.optionalFieldOf("unpaid", 0).forGetter(Ownership::unpaid),
				Codec.LONG.optionalFieldOf("last_till", 0L).forGetter(Ownership::lastTill),
				Codec.LONG.optionalFieldOf("daily", 0L).forGetter(Ownership::dailyCents),
				Codec.STRING.optionalFieldOf("label", "").forGetter(Ownership::label),
				Codec.INT.optionalFieldOf("x", 0).forGetter(Ownership::x),
				Codec.INT.optionalFieldOf("z", 0).forGetter(Ownership::z),
				Codec.LONG.optionalFieldOf("debt", 0L).forGetter(Ownership::debt)
		).apply(i, Ownership::new));

		public boolean ownedBy(UUID player) {
			return owner.equals(player.toString());
		}

		public Ownership withUnpaid(int n) {
			return new Ownership(owner, kind, since, n, lastTill, dailyCents, label, x, z, debt);
		}

		public Ownership withTill(long till) {
			return new Ownership(owner, kind, since, unpaid, till, dailyCents, label, x, z, debt);
		}

		/** After an instalment: the debt left, no missed payments. */
		public Ownership withDebt(long left) {
			return new Ownership(owner, kind, since, 0, lastTill, dailyCents, label, x, z, left);
		}

		/** The mortgage is paid off: the home is fully owned. */
		public Ownership paidOff() {
			return new Ownership(owner, "proprieta", since, 0, lastTill, 0, label, x, z, 0);
		}
	}

	public static final Codec<PropertyRegistry> CODEC = RecordCodecBuilder.create(i -> i.group(
			Codec.unboundedMap(Codec.STRING, Ownership.CODEC).optionalFieldOf("owned", Map.of()).forGetter(PropertyRegistry::owned),
			Codec.LONG.optionalFieldOf("last_settled_day", -1L).forGetter(PropertyRegistry::lastSettledDay)
	).apply(i, PropertyRegistry::new));

	public Ownership get(String key) {
		return owned.get(key);
	}

	public PropertyRegistry with(String key, Ownership o) {
		Map<String, Ownership> m = new HashMap<>(owned);
		if (o == null) {
			m.remove(key);
		} else {
			m.put(key, o);
		}
		return new PropertyRegistry(Map.copyOf(m), lastSettledDay);
	}

	public PropertyRegistry settled(long day) {
		return new PropertyRegistry(owned, day);
	}
}
