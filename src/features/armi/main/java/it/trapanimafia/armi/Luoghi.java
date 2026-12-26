package it.trapanimafia.armi;

import it.trapanimafia.armi.ChiPuoPortare.Luogo;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.realestate.PropertyRegistry;
import it.trapanimafia.realestate.RealEstateService;
import it.trapanimafia.world.TrapaniWorld;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.List;

/** Where somebody is, as far as the module is concerned (phase 29 [AR-5]): each place says it of itself. Server thread. */
final class Luoghi {
	/** A place, and whether it is the time for it: the range is open, the day is one for hunting; {@code perche} the key of what is in the way there, when the place knows it better than the table. */
	record Qui(Luogo luogo, boolean aperta, String perche) {
		Qui(Luogo where, boolean open) {
			this(where, open, "");
		}
	}

	interface Posto {
		/** Where somebody is, or null when they are not here. */
		Qui di(ServerPlayer p, long day, double hour);
	}

	private static final List<Posto> POSTI = new ArrayList<>();

	private Luoghi() {
	}

	static void aggiungi(Posto where) {
		POSTI.add(where);
	}

	static Qui di(ServerPlayer p) {
		if (p.level().dimension() != TrapaniWorld.LEVEL) {
			return new Qui(Luogo.STRADA, false);
		}
		long clock = p.level().getServer().overworld().getOverworldClockTime();
		long day = CityCalendar.day(clock);
		double hour = CityCalendar.hour(clock);
		for (Posto where : POSTI) {
			Qui q = where.di(p, day, hour);
			if (q != null) {
				return q;
			}
		}
		return new Qui(aCasa(p) ? Luogo.CASA : Luogo.STRADA, false);
	}

	/** Whether somebody is in a home of theirs. */
	static boolean aCasa(ServerPlayer p) {
		PropertyRegistry.Ownership o = RealEstateService.lotOwnerAt(p.level().getServer(), p.getBlockX(), p.getBlockZ());
		return o != null && o.ownedBy(p.getUUID()) && RealEstateService.casa(o);
	}
}
