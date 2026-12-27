package it.trapanimafia.phone;

import java.util.ArrayList;
import java.util.List;
import java.util.SplittableRandom;

/**
 * "Gazzetta della Falce", the fictional satirical local news of the phone. Headlines are translation keys
 * (trapani_mafia.news.N), chosen deterministically per day. Criminal organisations in the news are the
 * game's fictional ones; no real person or real business is named.
 */
public final class NewsDesk {
	public static final int HEADLINES = 18;

	private NewsDesk() {
	}

	private static final List<java.util.function.LongFunction<String>> SPECIALS = new java.util.concurrent.CopyOnWriteArrayList<>();

	/** Lets another feature put a headline of the day first (city events): returns a translation key or null. */
	public static void addSpecial(java.util.function.LongFunction<String> provider) {
		SPECIALS.add(provider);
	}

	private static final List<java.util.function.UnaryOperator<String>> PHOTOGRAPHERS = new java.util.concurrent.CopyOnWriteArrayList<>();

	/** Lets another feature give a headline its photograph: the name of a picture of textures/gui/gazzetta, or null. */
	public static void photographer(java.util.function.UnaryOperator<String> of) {
		PHOTOGRAPHERS.add(of);
	}

	/** The inside pages of the paper (phase 32 [NC3-129]): what has happened in the town and in the towns, the sport, the weather with what is on. */
	public enum Foglio {
		CRONACA, SPORT, TEMPO
	}

	/** Who writes something for a page: lines written as the headlines are, for whoever reads on that day. */
	@FunctionalInterface
	public interface Redazione {
		List<String> scrive(net.minecraft.server.level.ServerPlayer reader, long day);
	}

	/** How many lines there is room for on a page. */
	public static final int RIGHE = 11;
	private static final java.util.Map<Foglio, List<Redazione>> PAGINE = new java.util.concurrent.ConcurrentHashMap<>();

	public static void pagina(Foglio page, Redazione writer) {
		PAGINE.computeIfAbsent(page, k -> new java.util.concurrent.CopyOnWriteArrayList<>()).add(writer);
	}

	/** An inside page of the paper of a day. */
	public static List<String> pagina(Foglio page, net.minecraft.server.level.ServerPlayer reader, long day) {
		List<String> out = new ArrayList<>();
		for (Redazione r : PAGINE.getOrDefault(page, List.of())) {
			for (String line : r.scrive(reader, day)) {
				if (out.size() < RIGHE && !out.contains(line)) {
					out.add(line);
				}
			}
		}
		return List.copyOf(out);
	}

	/** The headlines of a day as they are printed: after a "#", the photograph that goes with them. */
	public static List<String> printed(long day, long seed) {
		List<String> out = new ArrayList<>();
		for (String headline : headlines(day, seed)) {
			String photo = null;
			for (java.util.function.UnaryOperator<String> of : PHOTOGRAPHERS) {
				photo = photo == null ? of.apply(headline) : photo;
			}
			out.add(photo == null ? headline : headline + "#" + photo);
		}
		return out;
	}

	/** The words of a printed headline, without its photograph. */
	public static String words(String printed) {
		int at = printed.indexOf('#');
		return at < 0 ? printed : printed.substring(0, at);
	}

	/** The photograph of a printed headline, or null. */
	public static String photo(String printed) {
		int at = printed.indexOf('#');
		String name = at < 0 ? "" : printed.substring(at + 1);
		return name.matches("[a-z_]+") ? name : null;
	}

	public static List<String> headlines(long day, long seed) {
		List<String> special = new ArrayList<>();
		for (java.util.function.LongFunction<String> f : SPECIALS) {
			String key = f.apply(day);
			if (key != null) {
				special.add(key);
			}
		}
		List<String> regular = regular(day, seed);
		special.addAll(regular.subList(0, Math.max(0, regular.size() - special.size())));
		return special;
	}

	private static List<String> regular(long day, long seed) {
		SplittableRandom rng = new SplittableRandom(seed * 31 + day * 0x9E3779B97F4A7C15L);
		List<Integer> pool = new ArrayList<>();
		for (int i = 1; i <= HEADLINES; i++) {
			pool.add(i);
		}
		List<String> out = new ArrayList<>();
		for (int k = 0; k < 5 && !pool.isEmpty(); k++) {
			out.add("trapani_mafia.news." + pool.remove(rng.nextInt(pool.size())));
		}
		return out;
	}
}
