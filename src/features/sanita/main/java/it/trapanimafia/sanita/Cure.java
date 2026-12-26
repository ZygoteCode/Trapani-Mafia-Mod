package it.trapanimafia.sanita;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.Oggi;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.core.provincia.Tempo;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.economy.Wallet;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.sanita.Cup.Prenotazione;
import it.trapanimafia.world.gen.CityHash;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;

/** What the care near home does for a player as the days go by (phase 27 [OS-34…OS-36]): the reminders, the results that are ready, the fever of the winter, the small troubles that go by sooner. Server thread. */
final class Cure {
	static final String K = "trapani_mafia.cura.";
	private static AttachmentType<Libretto> libretto;
	private static final Oggi INVERNO = new Oggi("cura_inverno"), USATA = new Oggi("cura_sangue_usato"), PRONTE = new Oggi("cura_analisi"), UNITA = new Oggi("cura_unita");

	private Cure() {
	}

	static void register() {
		libretto = AttachmentRegistry.create(TrapaniIds.id("sanita_libretto"), b -> b.persistent(Libretto.CODEC).copyOnDeath());
	}

	static Libretto di(ServerPlayer p) {
		return libretto == null ? Libretto.NUOVO : p.getAttachedOrElse(libretto, Libretto.NUOVO);
	}

	static void metti(ServerPlayer p, Libretto l) {
		if (libretto != null) {
			p.setAttached(libretto, l);
		}
	}

	static Component t(String key, Object... args) {
		return Component.translatable(K + key, args);
	}

	static long giorno(ServerPlayer p) {
		return CityCalendar.day(p.level().getServer().overworld().getOverworldClockTime());
	}

	static double ora(ServerPlayer p) {
		return CityCalendar.hour(p.level().getServer().overworld().getOverworldClockTime());
	}

	/** Whether one has so little that nothing is asked of them. */
	static boolean esente(ServerPlayer p) {
		Wallet w = EconomyService.wallet(p);
		return Cup.esente(w.cash() + w.bank());
	}

	/** In how many days, in words. */
	static Component fra(long day, long today) {
		long left = day - today;
		return left <= 0 ? t("oggi") : left == 1 ? t("domani") : t("fra_giorni", left);
	}

	/** Every two seconds. */
	static void tick(ServerLevel city) {
		for (ServerPlayer p : List.copyOf(city.players())) {
			if (!SaluteServer.qui(p)) {
				continue;
			}
			long day = giorno(p);
			double hour = ora(p);
			SportelloCup.tick(p, day, hour);
			analisi(p, day, hour);
			sangue(p, day, hour);
			unita(p, day, hour);
			inverno(p, day, hour);
			Salute s = SaluteServer.di(p);
			Condizione c = s.cosa();
			if (c != null && c.livello() >= 4 && c.ore() > 0 && !Soccorsi.assistito(p) && !Accoglienza.inCorso(p) && di(p).seguito(day) && SaluteServer.ora(p) - s.da() > c.ore() / 2.0) {
				SaluteServer.metti(p, s.guarita());
				p.sendSystemMessage(t("passato_prima").copy().withStyle(ChatFormatting.GREEN));
			}
		}
	}

	/** The day the mobile unit comes, whoever has given before is told in the morning. */
	private static void unita(ServerPlayer p, long day, double hour) {
		Donazione.Sosta s = hour >= 7.5 && hour < 11 && !di(p).donazioni().isEmpty() ? Donazione.oggi(day) : null;
		if (s != null && Donazione.quando(di(p).donazioni(), day) == day && UNITA.getOrDefault(p.getUUID(), Long.MIN_VALUE) != day) {
			UNITA.put(p.getUUID(), day);
			PhoneService.notify(p, Component.literal("Goccia di Trapani"), "comune", t("sangue.unita", s.nome()));
		}
	}

	/** The results of the tests are ready at noon of the day after. */
	private static void analisi(ServerPlayer p, long day, double hour) {
		Libretto l = di(p);
		if (l.analisi() < 0 || PRONTE.getOrDefault(p.getUUID(), Long.MIN_VALUE) >= l.analisi() + 1 || !(day > l.analisi() + 1 || day == l.analisi() + 1 && hour >= Territorio.numero("analisi", "pronte"))) {
			return;
		}
		PRONTE.put(p.getUUID(), Math.max(day, l.analisi() + 1));
		metti(p, l.referta(new Libretto.Referto("analisi", "", l.analisi(), esito(p, l.analisi()))));
		PhoneService.notify(p, t("mittente.laboratorio"), "asp", t("analisi.pronte"));
	}

	/** What the tests say: mostly that all is well; now and then a piece of advice anybody could give. */
	static int esito(ServerPlayer p, long day) {
		int n = (int) Math.floorMod(CityHash.mix(p.getUUID().getLeastSignificantBits() ^ day * 31L), 10L);
		return n < 6 ? 0 : n - 5;
	}

	/** Some days later: it has been of use, and one is told. Not to whom. */
	private static void sangue(ServerPlayer p, long day, double hour) {
		List<Long> done = di(p).donazioni();
		if (done.isEmpty() || hour < 11) {
			return;
		}
		long last = done.getFirst(), when = last + Donazione.usata(last);
		if (day >= when && USATA.getOrDefault(p.getUUID(), Long.MIN_VALUE) < when) {
			USATA.put(p.getUUID(), day);
			PhoneService.notify(p, t("mittente.trasfusionale"), "asp", t("sangue.usata"));
		}
	}

	/** The fever of the winter goes round; more rarely among those who have had the vaccine. */
	private static void inverno(ServerPlayer p, long day, double hour) {
		int month = Tempo.mese(day);
		if (hour < 9 || month != 12 && month > 2 || INVERNO.getOrDefault(p.getUUID(), Long.MIN_VALUE) >= day) {
			return;
		}
		INVERNO.put(p.getUUID(), day);
		if (Math.floorMod(CityHash.mix(p.getUUID().getMostSignificantBits() ^ day * 97L), 100L) < (di(p).protetto(day) ? 3 : 22) && SaluteServer.di(p).condizione().isEmpty()) {
			SaluteServer.ammala(p, "febbre");
		}
	}

	/** What follows a stay in a hospital: the letter for the check, that one has only to book. */
	static void controllo(ServerPlayer p, Condizione c) {
		Cup.Servizio s = Cup.controllo(c);
		if (s != null) {
			metti(p, di(p).conImpegnativa(new Cup.Impegnativa(s.id(), "B", giorno(p))));
			p.sendSystemMessage(t("controllo", Component.translatable(s.key())).copy().withStyle(ChatFormatting.AQUA));
		}
	}

	/** Something that was booked has been done. */
	static void fatta(ServerPlayer p, Prenotazione b) {
		int said = (int) Math.floorMod(CityHash.mix(p.getUUID().getLeastSignificantBits() ^ b.giorno() * 13L ^ b.servizio().hashCode()), 4L);
		metti(p, di(p).referta(new Libretto.Referto(b.servizio(), b.presidio(), giorno(p), said)));
		p.sendSystemMessage(t("visita.esito." + said).copy().withStyle(ChatFormatting.GREEN));
		p.sendSystemMessage(t("visita.seguito").copy().withStyle(ChatFormatting.GRAY));
	}
}
