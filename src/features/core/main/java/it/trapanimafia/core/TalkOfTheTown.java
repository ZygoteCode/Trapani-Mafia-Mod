package it.trapanimafia.core;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.LongFunction;

/**
 * What the town talks about today: features that make something happen in the city (the stickers at dawn, a
 * report followed by the association...) offer a dialogue topic for the day, and the citizens' small talk picks it
 * up now and then. Providers return a topic id of the dialogue data, or null.
 */
public final class TalkOfTheTown {
	private static final List<LongFunction<String>> PROVIDERS = new CopyOnWriteArrayList<>();

	private TalkOfTheTown() {
	}

	public static void register(LongFunction<String> provider) {
		PROVIDERS.add(provider);
	}

	/** The topic of the day, or null when the town has nothing special to talk about. */
	public static String topic(long day) {
		for (LongFunction<String> p : PROVIDERS) {
			String t = p.apply(day);
			if (t != null) {
				return t;
			}
		}
		return null;
	}
}
