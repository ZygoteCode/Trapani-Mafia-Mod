package it.trapanimafia.events;

/**
 * The rules of the music that follows what happens (phase 16 [NC-89]), pure, for the client that plays it ({@code events.client.Musica}): a chase above
 * all, then the feast in the evening, the sea in the evening, the night outdoors; otherwise the game's own music.
 */
public final class Colonna {
	/** The pieces of tools/gen_musica.py. */
	public enum Brano {
		TARANTELLA, MARINA, NOTTE, INSEGUIMENTO
	}

	private Colonna() {
	}

	/** The piece for a moment, or null: the wanted level, a feast day, the hour, the sea in sight, the sky over one's head. */
	public static Brano pick(int heat, boolean feast, double hour, boolean sea, boolean outdoors) {
		if (heat >= 2) {
			return Brano.INSEGUIMENTO;
		}
		boolean evening = hour >= 18.5 && hour < 23.5;
		if (feast && evening && outdoors) {
			return Brano.TARANTELLA;
		}
		if (sea && evening && outdoors) {
			return Brano.MARINA;
		}
		if ((hour >= 23.5 || hour < 5) && outdoors) {
			return Brano.NOTTE;
		}
		return null;
	}
}
