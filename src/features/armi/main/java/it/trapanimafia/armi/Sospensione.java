package it.trapanimafia.armi;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.phone.NewsDesk;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.world.gen.CityHash;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/**
 * A court stops the calendar (phase 29 [AR-43]), as has happened in Sicily more than once: somebody appeals, for some days nobody hunts whatever their card says, then the Region signs a new decree and it opens again. Two years out of five; the
 * same for everybody in a world. The rules are pure.
 */
final class Sospensione {
	/** Two years out of so many. */
	private static final int SU = 5;

	private Sospensione() {
	}

	/** From which day to which it is stopped in the year a cycle stands for; null when nobody has appealed, or the court has said no. Never on the day it opens, nor beyond the end of the year. */
	static long[] di(long cycle) {
		long h = CityHash.mix(cycle * 0x29A43L + 7);
		if (Math.floorMod(h, (long) SU) >= 2) {
			return null;
		}
		long from = cycle * CityCalendar.CYCLE + Calendario.DAL + 2 + Math.floorMod(h >>> 9, 4L);
		return new long[] {from, from + 1 + Math.floorMod(h >>> 17, 2L)};
	}

	static boolean sospesa(long day) {
		long[] s = di(Math.floorDiv(day, (long) CityCalendar.CYCLE));
		return s != null && day >= s[0] && day <= s[1];
	}

	/** What the paper has to say of a day: that it is stopped, that there is a new decree; null when nothing. */
	static String notizia(long day) {
		long[] s = di(Math.floorDiv(day, (long) CityCalendar.CYCLE));
		return s == null ? null : day == s[0] ? "trapani_mafia.news.special.caccia_sospesa" : day == s[1] + 1 ? "trapani_mafia.news.special.caccia_riaperta" : null;
	}

	static void register() {
		Caccia.sospesa = Sospensione::sospesa;
		NewsDesk.addSpecial(day -> Parte.CACCIA.acceso() ? notizia(day) : null);
	}

	/** In the morning: who has a card is told that it is worth nothing for some days, and then that it is good again. */
	static void avvisa(ServerPlayer p, long day) {
		String news = notizia(day);
		if (news != null && Parte.CACCIA.acceso() && Carte.ha(p, Documento.TESSERINO)) {
			boolean stop = news.endsWith("sospesa");
			PhoneService.notify(p, Component.translatable("trapani_mafia.armi.caccia.regione"), "caccia", Component.translatable("trapani_mafia.armi.caccia.avviso." + (stop ? "sospesa" : "riaperta")));
		}
	}
}
