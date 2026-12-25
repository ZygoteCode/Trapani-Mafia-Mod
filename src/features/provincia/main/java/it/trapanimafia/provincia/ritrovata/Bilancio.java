package it.trapanimafia.provincia.ritrovata;

import com.google.gson.Gson;
import com.mojang.serialization.Codec;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.DelMondo;
import it.trapanimafia.core.TerraRitrovata;
import it.trapanimafia.factions.FactionsFeature;
import it.trapanimafia.phone.NewsDesk;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.provincia.Tabella;
import it.trapanimafia.provincia.podere.Campagna;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.compra.Pagina;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;

/** The books of «Terra Ritrovata» on the phone of whoever wants to read them (phase 25 [IT-51]): they are public. Server thread, but for the page. */
public final class Bilancio {
	private static final String K = PaginaRitrovata.K, FLAG = "socio_terra";
	private static final DelMondo<String> DATI = new DelMondo<>("terra_ritrovata", Codec.STRING, "");
	private static final Gson GSON = new Gson();
	private static Ritrovata tutto = new Ritrovata();

	private Bilancio() {
	}

	public static void register() {
		TerraRitrovata.turno = (p, day) -> {
			tutto.fino(day);
			boolean again = tutto.turno(day);
			salva(p.level().getServer());
			if (again) {
				p.sendSystemMessage(Component.translatable(K + "msg.ripiantato").withStyle(ChatFormatting.GREEN));
			}
		};
		TerraRitrovata.casse = () -> 4 + (tutto.ettari - Tabella.intero("ritrovata.ettari")) / Tabella.intero("ritrovata.bando_ettari");
		TerraRitrovata.ripianta = () -> tutto.fuoco >= 0 && tutto.giorno - tutto.fuoco <= Ritrovata.GIORNI;
		NewsDesk.addSpecial(day -> tutto.fuoco == day ? "trapani_mafia.news.special.ritrovata_fuoco" : tutto.fuoco >= 0 && day == tutto.fuoco + 3 && tutto.ripiantato ? "trapani_mafia.news.special.ritrovata_ripianta" : null);
		Campagna.voci(p -> FactionsFeature.profile(p).has(FLAG) ? List.of(new Campagna.Voce(PaginaRitrovata.t("titolo"), "ritrovata:")) : List.of());
		Pagine.register("ritrovata", new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				return PaginaRitrovata.di(tutto, CityCalendar.day(p.level().getServer().overworld().getOverworldClockTime()));
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
			}
		});
		ServerLifecycleEvents.SERVER_STARTED.register(server -> {
			String saved = DATI.di(server);
			tutto = saved.isEmpty() ? new Ritrovata() : GSON.fromJson(saved, Ritrovata.class);
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> tutto = new Ritrovata());
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			long day = CityCalendar.day(server.overworld().getOverworldClockTime());
			if (server.getTickCount() % 400 != 211 || tutto.giorno == day) {
				return;
			}
			for (String one : tutto.fino(day)) {
				server.getPlayerList().getPlayers().stream().filter(p -> FactionsFeature.profile(p).has(FLAG)).forEach(p -> PhoneService.notify(p, Component.translatable(K + "mittente"), "campagna", Component.translatable(K + "sms." + one, tutto.ettari)));
			}
			salva(server);
		});
	}

	private static void salva(MinecraftServer server) {
		DATI.salva(server, GSON.toJson(tutto));
	}
}
