package it.trapanimafia.quotidiano.voci;

import it.trapanimafia.phone.NewsDesk;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;

/** What is said, written and told again in the town (phase 32): the reviews, the chat of the neighbourhood, the almanac, the paper read aloud at the bar, the men who watch the works, the larder of the year, the line that does not work, a postcard from far away, the first granita. */
public final class Voci {
	private Voci() {
	}

	public static void register() {
		Stelle.register();
		Chat.register();
		Lunario.register();
		Stagioni.register();
		Linea.register();
		Cartoline.register();
		Colazione.register();
		Gazzettino.register();
	}

	public static void secondo(ServerLevel city, long day, double hour) {
		Stelle.secondo(city, day, hour);
		Rassegna.secondo(city, day, hour);
		Curiosi.secondo(city, day, hour);
		Stagioni.secondo(city, day);
		Linea.secondo(city, day, hour);
		Cartoline.secondo(city, day, hour);
		Colazione.secondo(city, day, hour);
	}

	public static void clear() {
		Stelle.clear();
		Rassegna.clear();
		Curiosi.clear();
		Stagioni.clear();
		Linea.clear();
		Cartoline.clear();
		Colazione.clear();
		Gazzettino.clear();
	}

	/** A headline of the Gazzetta as words: «key|argument|=as it is». */
	static Component titolo(String headline) {
		String[] parts = NewsDesk.words(headline).split("\\|");
		Object[] args = new Object[parts.length - 1];
		for (int k = 1; k < parts.length; k++) {
			args[k - 1] = parts[k].startsWith("=") ? Component.literal(parts[k].substring(1)) : Component.translatable(parts[k]);
		}
		return Component.translatable(parts[0], args);
	}
}
