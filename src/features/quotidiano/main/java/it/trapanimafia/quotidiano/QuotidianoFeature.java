package it.trapanimafia.quotidiano;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.TrapaniItems;
import it.trapanimafia.quotidiano.sportelli.CartaItem;
import it.trapanimafia.quotidiano.sportelli.Sportelli;
import it.trapanimafia.quotidiano.animali.Animali;
import it.trapanimafia.quotidiano.giochi.Giochi;
import it.trapanimafia.quotidiano.mare.AlMare;
import it.trapanimafia.quotidiano.motori.Motori;
import it.trapanimafia.quotidiano.ritorno.Colloqui;
import it.trapanimafia.quotidiano.sport.Partite;
import it.trapanimafia.quotidiano.tempo.IlTempo;
import it.trapanimafia.quotidiano.serate.Serate;
import it.trapanimafia.quotidiano.studi.Studi;
import it.trapanimafia.quotidiano.voci.Voci;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.world.TrapaniWorld;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.world.item.Item;

/**
 * The life of every day (phase 32): the windows with their numbers, the light that goes out, the matches one really plays, the sea, the pumps, the evenings, the animals, the news. What no mission tells, and what makes a town a town.
 * The last of the features, because it touches a little of everything. Each part has a package of its own.
 */
public final class QuotidianoFeature implements ModInitializer {
	static {
		CartaItem.prima(); // the card below carries this datum
		it.trapanimafia.quotidiano.mare.PesceItem.prima();
	}

	/** The electronic identity card, that nobody finds in a shop. */
	public static final Item CARTA = TrapaniItems.register("carta_identita", CartaItem::new, new Item.Properties().stacksTo(1));

	/** A fish one has caught oneself, whichever it is; and one that has been on the fire. */
	public static final Item PESCATO = TrapaniItems.register("pescato", it.trapanimafia.quotidiano.mare.PesceItem::new, new Item.Properties().stacksTo(1)), PESCE_ARROSTO = TrapaniItems.register("pesce_arrosto", Item::new,
			new Item.Properties().stacksTo(16).food(new net.minecraft.world.food.FoodProperties.Builder().nutrition(9).saturationModifier(0.8f).build()));

	/** What one is given on the day of one's degree (phase 32 [AD-30]). */
	public static final Item PERGAMENA = TrapaniItems.register("pergamena", Item::new, new Item.Properties().stacksTo(1));

	@Override
	public void onInitialize() {
		TrapaniItems.nascondi(CARTA);
		TrapaniItems.nascondi(PESCATO);
		TrapaniItems.nascondi(PERGAMENA);
		QuotidianoSuoni.register();
		Sportelli.register();
		IlTempo.register();
		Corpo.init();
		Partite.register();
		AlMare.register();
		Giochi.register();
		Motori.register();
		Animali.register();
		Colloqui.register();
		Voci.register();
		Studi.register();
		Serate.register();
		Calendario.register();
		ServerTickEvents.END_LEVEL_TICK.register(level -> {
			if (level.dimension() != TrapaniWorld.LEVEL || ResidentsFeature.census() == null) {
				return;
			}
			if (level.getGameTime() % 20 == 6) {
				long clock = level.getServer().overworld().getOverworldClockTime(), day = CityCalendar.day(clock);
				double hour = CityCalendar.hour(clock);
				Sportelli.secondo(level, day, hour);
				IlTempo.secondo(level, day, hour);
				Partite.secondo(level, day, hour);
				AlMare.secondo(level, day, hour);
				Giochi.secondo(level, day, hour);
				Motori.secondo(level, day, hour);
				Animali.secondo(level, day, hour);
				Colloqui.secondo(level, day);
				Voci.secondo(level, day, hour);
				Studi.secondo(level, day, hour);
				Serate.secondo(level, day, hour);
			}
			Partite.tick(level);
			AlMare.tick(level);
			Giochi.tick(level);
			Motori.tick(level);
			Animali.tick(level);
			Serate.tick(level);
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			Vita.clear();
			Sportelli.clear();
			IlTempo.clear();
			Partite.clear();
			AlMare.clear();
			Giochi.clear();
			Motori.clear();
			Animali.clear();
			Colloqui.clear();
			Voci.clear();
			Studi.clear();
			Serate.clear();
		});
	}
}
