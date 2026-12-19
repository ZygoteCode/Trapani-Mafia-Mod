package it.trapanimafia.world.route;

import it.trapanimafia.world.route.Directions.Step;
import it.trapanimafia.world.route.Directions.Turn;
import it.trapanimafia.world.route.Directions.Way;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

import java.util.Locale;

/**
 * The words of the directions, in the language of who reads them: "gira a destra in Via Torrearsa", "prosegui dritto sul Corso
 * Vittorio Emanuele". Italian and Sicilian want a different preposition for each kind of street: the first word of the name
 * tells which.
 */
public final class DirectionsText {
	private static final String KEY = "trapani_mafia.nav.";

	private DirectionsText() {
	}

	/** Which preposition a street wants ("in Via", "nel Vicolo", "sul Corso", "sulla Litoranea"): the last part of its key. */
	static String preposition(String street) {
		String first = street.split("[ .]", 2)[0].toLowerCase(Locale.ROOT);
		return switch (first) {
			case "vicolo", "vico", "cortile", "passo", "vialetto" -> "nel";
			case "venula", "corte", "salita", "traversa", "contrada" -> "nella";
			case "corso", "lungomare", "viadotto", "ponte", "sentiero", "collegamento", "muro", "molo" -> "sul";
			case "strada", "litoranea", "gradinata", "scorciatoia", "variante", "diramazione", "str", "banchina" -> "sulla";
			case "scorrimento" -> "sullo";
			case "autostrada" -> "sull";
			case "arco" -> "sotto";
			default -> "in";
		};
	}

	/** Where one turns into: "in Via Torrearsa", "nella scalinata". */
	public static MutableComponent into(Way way) {
		return way.name() == null ? Component.translatable(KEY + "into." + way.kind().name().toLowerCase(Locale.ROOT))
				: Component.translatable(KEY + "into." + preposition(way.name()), capital(way.name()));
	}

	/** What one walks along: "Via Torrearsa", "la scalinata". */
	public static MutableComponent name(Way way) {
		return way.name() == null ? Component.translatable(KEY + "way." + way.kind().name().toLowerCase(Locale.ROOT)) : Component.literal(capital(way.name()));
	}

	/** What to do, beginning with a small letter: "gira a destra in Via Torrearsa". */
	public static MutableComponent say(Step step, Component goal) {
		Turn turn = step.turn();
		if (turn.arrival()) {
			return Component.translatable(KEY + turn.key(), goal);
		}
		MutableComponent what = Component.translatable(KEY + turn.key(), turn == Turn.START || turn == Turn.UP || turn == Turn.DOWN ? name(step.way()) : into(step.way()));
		return step.ring() ? Component.translatable(KEY + "ring", what) : what;
	}

	/** What to do and when: "tra 30 m gira a destra in Via Torrearsa"; nothing about the distance when it is here. */
	public static MutableComponent say(Step step, double metres, Component goal) {
		return metres < 7 ? say(step, goal) : Component.translatable(KEY + "in", distance(metres), say(step, goal));
	}

	/** "120 m", "1,4 km". */
	public static MutableComponent distance(double metres) {
		int m = Directions.round(metres);
		return m < 1000 ? Component.translatable(KEY + "metres", Integer.toString(m))
				: Component.translatable(KEY + "km", Component.translatable(KEY + "decimal", Integer.toString(m / 1000), Integer.toString(m % 1000 / 100)));
	}

	private static String capital(String name) {
		return name.isEmpty() ? name : name.substring(0, 1).toUpperCase(Locale.ROOT) + name.substring(1);
	}
}
