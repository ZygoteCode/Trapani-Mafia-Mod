package it.trapanimafia.quotidiano.sport;

import com.mojang.serialization.Codec;

import java.util.ArrayList;
import java.util.List;

/**
 * How good the others are for a player (phase 32 [NC3-103]): it follows the last five matches of each sport, up and down, so that whoever loses three in a row meets somebody more merciful and whoever always wins somebody who plays on
 * Thursdays. Pure.
 *
 * @param ultime the last ones, true for won, the oldest first
 */
public record Bravura(List<Boolean> ultime) {
	public static final Codec<Bravura> CODEC = Codec.BOOL.listOf().xmap(Bravura::new, Bravura::ultime);
	public static final Bravura NUOVA = new Bravura(List.of());
	static final int RICORDA = 5;

	public Bravura con(boolean won) {
		List<Boolean> all = new ArrayList<>(ultime);
		all.add(won);
		while (all.size() > RICORDA) {
			all.removeFirst();
		}
		return new Bravura(List.copyOf(all));
	}

	/** From 0.25, who has come to keep a friend company, to 0.85. */
	public double grado() {
		int n = 0;
		for (boolean w : ultime) {
			n += w ? 1 : -1;
		}
		return Math.clamp(0.46 + 0.075 * n, 0.25, 0.85);
	}
}
