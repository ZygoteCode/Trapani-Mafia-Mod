package it.trapanimafia.sanita;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.Oggi;
import it.trapanimafia.phone.NewsDesk;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.sanita.GeneratoreCasi.Caso;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * What the paper says of the day before, in one line and without a name (phase 27 [OS-17, OS-32]); and the word of prudence of the 118 on the last evening of the year. Pure, but for the message.
 */
final class Cronaca {
	private static final String K = "trapani_mafia.news.special.sanita.";
	/** What is worth a line, in order. */
	private static final List<String> NOTIZIE = List.of("nascita", "scooter", "mare", "caldo", "caduta", "lavoro");
	private static final Oggi AVVISATI = new Oggi("capodanno_118");

	private Cronaca() {
	}

	static void register() {
		NewsDesk.addSpecial(Cronaca::titolo);
	}

	/** The line of a day, or null: one day in three, and always on the first of the year. */
	static String titolo(long day) {
		if (it.trapanimafia.core.SanSilvestro.primeOre(day)) {
			long burnt = GeneratoreCasi.giorno(day).stream().filter(c -> c.tipo().equals(GeneratoreCasi.CAPODANNO) && c.condizione().equals("scottatura") && (c.comune().equals("trapani") || c.comune().equals("erice"))).count();
			return burnt == 0 ? K + "capodanno" : K + "capodanno_numeri|=" + burnt; // as many as have really been there
		}
		String voice = InPiazza.notizia(day);
		if (voice != null) {
			return K + voice;
		}
		String care = cura(day);
		if (care != null) {
			return K + care;
		}
		if (Math.floorMod(day, 3L) != 1) {
			return null;
		}
		Set<String> had = GeneratoreCasi.giorno(day - 1).stream().filter(c -> c.comune().equals("trapani") || c.comune().equals("erice")).map(Caso::tipo).collect(Collectors.toSet());
		if (it.trapanimafia.core.DailyEvents.bathing(day - 1) && Math.floorMod(day, 2L) == 0) { // the carts of the beaches, one line for all of them
			return K + "controlli";
		}
		return NOTIZIE.stream().filter(had::contains).findFirst().map(t -> K + t).orElse(null);
	}

	/** What is worth a line of the care near home (phase 27 [OS-35, OS-36]): the days of the donors, the waiting lists with who answers for them, a yes that was said in Marsala; null on most days. */
	static String cura(long day) {
		Donazione.Sosta unit = Donazione.oggi(day);
		if (unit != null) {
			return unit.festa() ? "donatori" : "autoemoteca";
		}
		int of = CityCalendar.cycleDay(day);
		return switch (of) {
			case 18 -> "attese";
			case 20 -> "attese_risposta";
			case 22 -> CityCalendar.quiet(day) ? null : "trapianto";
			default -> null;
		};
	}

	/** On the last evening of the year, once: what is sold without a mark is not bought, what has not gone off is not picked up. */
	static void vigilia(ServerLevel city) {
		long clock = city.getServer().overworld().getOverworldClockTime(), day = CityCalendar.day(clock);
		if (!it.trapanimafia.core.SanSilvestro.vigilia(day) || CityCalendar.hour(clock) < 20.5) {
			return;
		}
		for (ServerPlayer p : city.players()) {
			if (AVVISATI.getOrDefault(p.getUUID(), Long.MIN_VALUE) != day) {
				AVVISATI.put(p.getUUID(), day);
				PhoneService.notify(p, Component.literal("118"), Telefonata.NUMERO, Component.translatable("trapani_mafia.casi.vigilia"));
			}
		}
	}
}
