package it.trapanimafia.silvestro;

import it.trapanimafia.core.Oggi;
import it.trapanimafia.core.SanSilvestro;
import it.trapanimafia.core.Scelte;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.vehicles.PostoDiBlocco;
import it.trapanimafia.vehicles.TaxiService;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;

/** Getting home that night (phase 31 [CB-43]): the buses that go on until a quarter to three, a taxi, and the check with the little tube one blows into. Nobody drinks anything in this game: it always says zero. Server thread. */
final class Nottata {
	private static final String T = "trapani_mafia.silvestro.nottata.";
	private static final Oggi DETTO = new Oggi("nottata_bus");

	private Nottata() {
	}

	static void register() {
		PostoDiBlocco.ALTRI.add((p, car, street) -> {
			if (!SanSilvestro.notte(Libretto.giorno(p), Libretto.ora(p)) && !(SanSilvestro.primeOre(Libretto.giorno(p)) && Libretto.ora(p) < 4)) {
				return false;
			}
			p.sendSystemMessage(Component.translatable(T + "soffia").withStyle(ChatFormatting.AQUA));
			it.trapanimafia.core.TrapaniScheduler.later(50, server -> p.sendSystemMessage(Component.translatable(T + "zero").withStyle(ChatFormatting.GREEN)));
			return true;
		});
	}

	/** Whether the word about the buses goes round: half an hour before midnight. Pure. */
	static boolean ora(double h) {
		return h >= -1.2 && h < 1.5;
	}

	/** Every five seconds, for each player. */
	static void tick(ServerPlayer p, long day, double hour) {
		long year = Diario.anno(day);
		if (!ora(SanSilvestro.daMezzanotte(day, hour)) || DETTO.getOrDefault(p.getUUID(), -1L) == year) {
			return;
		}
		DETTO.put(p.getUUID(), year);
		PhoneService.notify(p, Component.translatable(T + "mittente"), "comune", Component.translatable(T + "bus"));
	}

	/** After the show, to whoever is far from home: a taxi, or the walk. */
	static void acasa(ServerPlayer p) {
		if (TaxiService.destinations(p).stream().noneMatch(d -> d.id().equals("casa"))) {
			return;
		}
		Scelte.chiedi(p, Component.translatable(T + "taxi.titolo"), Component.translatable(T + "taxi"), List.of(new Scelte.Opzione(Component.translatable(T + "taxi.si"), q -> TaxiService.call(q, "casa")), Scelte.Opzione.esce(Component.translatable(T + "taxi.no"), q -> {
		})));
	}
}
