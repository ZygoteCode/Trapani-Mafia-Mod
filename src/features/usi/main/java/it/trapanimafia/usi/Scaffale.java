package it.trapanimafia.usi;

/** How what is for sale is laid out in the windows of a shop: pure, for the client that draws it and for who checks it. */
public final class Scaffale {
	private Scaffale() {
	}

	/** How many of a thing stand in the window: three while there are plenty, then two, the last one, none. */
	public static int shown(int left, int daily) {
		return left <= 0 ? 0 : left * 3 > daily * 2 ? 3 : left * 3 > daily ? 2 : 1;
	}

	/** Which thing of the list is on a shelf of a window: the windows of a shop, two shelves each, show them all in turn. */
	public static int thing(int place, int shelf, int offers) {
		return Math.floorMod(place * 2 + shelf, offers);
	}
}
