package it.trapanimafia.core;

import java.util.function.LongPredicate;

/**
 * The shops of the neighbourhood committee against the envelope ("commercio libero", docs/CIVIC.md): the civic
 * feature keeps the register, the other features only ask whether a shop belongs to it.
 */
public final class ShopCommittee {
	private static volatile LongPredicate member = ref -> false;

	private ShopCommittee() {
	}

	/** How many shops the committee of the city has; set by the civic feature. */
	public static volatile java.util.function.IntSupplier quanti = () -> 0;

	/** Set by the civic feature. */
	public static void setRegister(LongPredicate register) {
		member = register;
	}

	/** True when the shop with this OSM reference displays the committee's sticker and never pays. */
	public static boolean member(long shopRef) {
		return member.test(shopRef);
	}
}
