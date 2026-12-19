package it.trapanimafia.world.gen;

import java.util.concurrent.ConcurrentHashMap;

/**
 * One copy of every block name the plans write: a window is named the same on ten thousand fronts, and a house that is kept for a
 * while should not keep its own copies of it. There are some thousands of them in all.
 */
public final class Names {
	private static final ConcurrentHashMap<String, String> ONE = new ConcurrentHashMap<>();

	private Names() {
	}

	/** The same text as everybody else's. */
	public static String one(String name) {
		if (name == null) {
			return null;
		}
		String known = ONE.get(name);
		if (known != null) {
			return known;
		}
		known = ONE.putIfAbsent(name, name);
		return known == null ? name : known;
	}
}
