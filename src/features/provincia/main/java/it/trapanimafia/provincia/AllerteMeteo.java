package it.trapanimafia.provincia;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.DailyEvents;
import it.trapanimafia.core.ModLang;
import it.trapanimafia.core.provincia.Allerte;
import it.trapanimafia.core.provincia.Allerte.Allerta;
import it.trapanimafia.core.provincia.Allerte.Livello;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.provincia.fuoco.Rischio;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Resident;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * The weather alerts told to who lives there (phase 20 [PV-40]): on the phone the afternoon before, and in the morning when it is orange or red; on the radio, on the front
 * pages, in the app; the schools that stay shut; and what people say of it. The words are for doing the right thing: where not to go, what to bring in, who to look in on.
 */
public final class AllerteMeteo implements DialogueOptions.Provider {
	private static final String KEY = "trapani_mafia.allerta.";
	/** When the alert for tomorrow is given, and when the one of today is said again. */
	static final double AVVISO = 16, MATTINA = 6.5;
	private static final Map<UUID, Long> DOMANI = new HashMap<>(), OGGI = new HashMap<>(), FUOCO = new HashMap<>();

	private AllerteMeteo() {
	}

	static void register() {
		java.util.function.LongPredicate before = DailyEvents.schoolShut;
		DailyEvents.schoolShut = day -> Allerte.scuoleChiuse(day) || before.test(day);
		DialogueOptions.register(new AllerteMeteo());
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % 100 == 57) {
				avvisa(server);
			}
		});
	}

	static String nome(Enum<?> e) {
		return e.name().toLowerCase(Locale.ROOT);
	}

	/** «Allerta arancione per la pioggia». */
	public static <T> T titolo(Racconto<T> in, Allerta a) {
		return in.say(KEY + "titolo", in.say(KEY + "livello." + nome(a.livello())), in.say(KEY + "motivo." + nome(a.motivo())));
	}

	/** What to do about it. */
	public static <T> T consiglio(Racconto<T> in, Allerta a) {
		return in.say(KEY + "consiglio." + nome(a.motivo()) + (a.almeno(Livello.ARANCIONE) ? ".forte" : ""));
	}

	private static void avvisa(MinecraftServer server) {
		long clock = server.overworld().getOverworldClockTime(), day = CityCalendar.day(clock);
		double hour = CityCalendar.hour(clock);
		Allerta next = Allerte.di(day + 1), now = Allerte.di(day);
		for (ServerPlayer p : server.getPlayerList().getPlayers()) {
			Component from = Component.translatable(KEY + "mittente");
			if (hour >= AVVISO && next.almeno(Livello.GIALLA) && DOMANI.getOrDefault(p.getUUID(), Long.MIN_VALUE) != day) {
				DOMANI.put(p.getUUID(), day);
				PhoneService.notify(p, from, "comune", Component.translatable(KEY + "domani", titolo(Racconto.SCHERMO, next), consiglio(Racconto.SCHERMO, next),
						Allerte.scuoleChiuse(day + 1) && DailyEvents.schoolShut.test(day + 1) ? Component.translatable(KEY + "scuole") : Component.empty()));
			}
			if (hour >= 8 && hour < 18 && Rischio.livello(Rischio.di(day)) == Rischio.Livello.ESTREMO && FUOCO.getOrDefault(p.getUUID(), Long.MIN_VALUE) != day) {
				FUOCO.put(p.getUUID(), day);
				PhoneService.notify(p, from, "comune", Component.translatable(KEY + "incendi"));
			}
			if (hour >= MATTINA && hour < 20 && now.almeno(Livello.ARANCIONE) && OGGI.getOrDefault(p.getUUID(), Long.MIN_VALUE) != day) {
				OGGI.put(p.getUUID(), day);
				PhoneService.notify(p, from, "comune", Component.translatable(KEY + "oggi", titolo(Racconto.SCHERMO, now), Component.translatable(KEY + "oggi." + nome(now.motivo()))));
			}
		}
	}

	// ------------------------------------------------------------------ a word about it

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		if (r.identity().age() >= 10 && Allerte.di(CityCalendar.day(p.level().getOverworldClockTime())).almeno(Livello.GIALLA)) {
			out.add(new DialogueOptions.Option("tempo_allerta", Component.translatable(KEY + "opzione"), 64));
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		if (!id.equals("tempo_allerta")) {
			return null;
		}
		long day = CityCalendar.day(p.level().getOverworldClockTime());
		Allerta a = Allerte.di(day);
		int k = (int) Math.floorMod(r.id().getLeastSignificantBits() ^ day, 3L);
		String key = KEY + "risposta." + nome(a.motivo()) + "." + k;
		return DialogueOptions.Reply.of(Spoken.of(ModLang.text(ModLang.SICILIAN, key), ModLang.text(ModLang.ITALIAN, key), ModLang.text(ModLang.ENGLISH, key), "comune"));
	}
}
