package it.trapanimafia.core;

/**
 * The Prefecture (phase 10 [16-18]): who reports to it (an inquiry in the paper, an investigation closed), and whether the Comune is dissolved for mafia
 * infiltration and run by an extraordinary commission. Hooks in the core, because the inquiries come from investigation and the Comune lives in civic.
 */
public final class Prefettura {
	/** What the Prefecture does with a report on an organisation: set by civic. */
	public static volatile java.util.function.ObjLongConsumer<String> onReport = (faction, day) -> {
	};
	/** Whether the firm of an organisation is under the anti-mafia interdiction now: no official signs anything for it. Set by civic. */
	public static volatile java.util.function.Predicate<String> interdicted = faction -> false;
	/** Whether the Comune is dissolved now: fewer events, slow permits. Set by civic. */
	public static volatile java.util.function.BooleanSupplier dissolved = () -> false;

	private Prefettura() {
	}

	/** Evidence on an organisation reaches the Prefecture. */
	public static void report(String faction, long day) {
		onReport.accept(faction, day);
	}
}
