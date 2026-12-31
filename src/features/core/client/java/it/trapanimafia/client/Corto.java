package it.trapanimafia.client;

import net.minecraft.client.gui.Font;

/** Words where there is no room for all of them: cut at the end of a word when one can, and always with the sign that something is missing (phase 33). */
public final class Corto {
	private Corto() {
	}

	public static String di(Font font, String words, int most) {
		if (font.width(words) <= most) {
			return words;
		}
		String cut = font.plainSubstrByWidth(words, Math.max(0, most - font.width("…")));
		int space = cut.lastIndexOf(' ');
		return (space > cut.length() * 0.6 ? cut.substring(0, space) : cut).replaceAll("[\\s,;:·–-]+$", "") + "…";
	}
}
