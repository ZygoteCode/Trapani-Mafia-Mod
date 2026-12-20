package it.trapanimafia.core;

import java.util.ArrayList;
import java.util.List;

/**
 * The speech bubbles over the heads of the citizens (phase 16 [NC-30]): a long line goes into lines of about thirty letters, at most three to a page, and
 * the pages follow one another every three seconds, so that nobody has a strip of words as long as the street over the head. Pure: the client draws.
 */
public final class Nuvolette {
	/** Letters to a line, lines to a page, ticks to a page. */
	public static final int WIDTH = 32, LINES = 3, PAGE_TICKS = 60;

	private Nuvolette() {
	}

	/** The words of a line in lines of at most so many letters; a word longer than that is cut. */
	public static List<String> wrap(String text, int width) {
		List<String> out = new ArrayList<>();
		StringBuilder line = new StringBuilder();
		for (String word : text.trim().split("\\s+")) {
			if (word.isEmpty()) {
				continue;
			}
			while (word.length() > width) {
				if (!line.isEmpty()) {
					out.add(line.toString());
					line.setLength(0);
				}
				out.add(word.substring(0, width));
				word = word.substring(width);
			}
			if (!line.isEmpty() && line.length() + 1 + word.length() > width) {
				out.add(line.toString());
				line.setLength(0);
			}
			if (!line.isEmpty()) {
				line.append(' ');
			}
			line.append(word);
		}
		if (!line.isEmpty()) {
			out.add(line.toString());
		}
		return out;
	}

	/** The page of a line shown at a moment (ticks of the one who speaks): its lines, top to bottom. */
	public static List<String> page(String text, int width, int perPage, int age, int pageTicks) {
		List<String> all = wrap(text, width);
		int pages = Math.max(1, (all.size() + perPage - 1) / perPage);
		int p = pages == 1 ? 0 : Math.floorMod(age / Math.max(1, pageTicks), pages);
		return all.subList(Math.min(all.size(), p * perPage), Math.min(all.size(), (p + 1) * perPage));
	}
}
