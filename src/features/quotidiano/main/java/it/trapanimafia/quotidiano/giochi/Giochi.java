package it.trapanimafia.quotidiano.giochi;

import it.trapanimafia.provincia.giornate.Giornate;
import it.trapanimafia.realestate.Pagine;
import net.minecraft.server.level.ServerLevel;

/** The small games of the days (phase 32 [AD-22, AD-34, AD-35, AD-44, AD-46, AD-67, AD-76]): each is begun from the sheet of its moment. */
public final class Giochi {
	private Giochi() {
	}

	public static void register() {
		Figurine.init();
		Copione.init();
		Strumento.init();
		InStrada.register();
		Pagine.register("fenicotteri", new Fenicotteri());
		Pagine.register("figurine", new Figurine());
		Giornate.gioco("tombola", Tombola::comincia);
		Giornate.gioco("ballo", Ballo::comincia);
		Giornate.gioco("campana", Campana::comincia);
		Giornate.gioco("nascondino", Nascondino::comincia);
		Giornate.gioco("figurine", Figurine::comincia);
		Giornate.gioco("fenicotteri", Fenicotteri::comincia);
		Giornate.gioco("intervista", InStrada::intervista);
		Giornate.gioco("epoca", InStrada::epoca);
		Giornate.gioco("cantiere", InStrada::cantiere);
		Giornate.gioco("copione", Copione::prova);
		Giornate.gioco("recita", Copione::recita);
		Giornate.gioco("strumento", Strumento::comincia);
		it.trapanimafia.quotidiano.circoli.InDama.register();
	}

	public static void secondo(ServerLevel city, long day, double hour) {
		it.trapanimafia.quotidiano.circoli.InDama.secondo(city);
		InStrada.secondo(city, day, hour);
	}

	public static void tick(ServerLevel city) {
		long now = city.getGameTime();
		Campana.tick(city, now);
		Nascondino.tick(city, now);
	}

	public static void clear() {
		it.trapanimafia.quotidiano.circoli.InDama.clear();
		Campana.clear();
		Nascondino.clear();
		Fenicotteri.clear();
		InStrada.clear();
	}
}
