package it.trapanimafia.events;

import it.trapanimafia.arredi.AccendibileBlock;
import it.trapanimafia.arredi.Tocco;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.CityWeather;
import it.trapanimafia.core.SanSilvestro;
import it.trapanimafia.core.Granata;
import it.trapanimafia.phone.NewsDesk;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.world.TrapaniWorld;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * The invented local TV, «Tele Drepano» (phase 16 [NC-86, NC3-130]): the schedule of the day, the same for the app of the phone and for the televisions of the houses and of the bars. A click on one that is on
 * says what there is, with the score when it is the match; at a goal of the granata whoever is before it jumps to their feet.
 */
public final class TeleDrepano {
	/** A programme: from which hour, its key. */
	public record Programma(double from, String key) {
	}

	/** When the speech of the end of the year is, on the last evening (phase 31 [CB-16]). */
	public static final double DISCORSO = 20.5, FINE_DISCORSO = 20.85;

	/** What is said between one programme and the next: by day, a key, or null; one time out of four that somebody asks what is on (phase 30 [DD-29]). */
	public static final List<java.util.function.LongFunction<String>> SPOT = new java.util.concurrent.CopyOnWriteArrayList<>();
	private static final int VICINI = 9;
	private static final Map<UUID, Long> VISTA = new HashMap<>();
	private static double prima = -1;

	private TeleDrepano() {
	}

	/** The schedule of a day. */
	public static List<Programma> schedule(long day) {
		boolean match = Granata.matchDay(day), eve = SanSilvestro.vigilia(day), first = SanSilvestro.di(day) == SanSilvestro.Fase.PRIMO;
		List<Programma> out = new ArrayList<>();
		out.add(new Programma(7, "buongiorno"));
		out.add(new Programma(9.5, CityWeather.of(day) == CityWeather.Wind.SCIROCCO ? "meteo_scirocco" : "meteo"));
		out.add(new Programma(10, first ? "concerto_capodanno" : "mercati"));
		out.add(new Programma(13.5, "tg"));
		out.add(new Programma(Granata.INIZIO, match ? "partita" : "cantastorie"));
		out.add(new Programma(17, "rioni"));
		out.add(new Programma(20, "tg"));
		if (eve) { // the speech of the end of the year, and then the evening until one counts (phase 31 [CB-16])
			out.add(new Programma(DISCORSO, "discorso"));
		}
		out.add(new Programma(eve ? FINE_DISCORSO : 20.75, eve ? "silvestro" : CityCalendar.festa(day).isEmpty() ? "film" : "festa"));
		out.add(new Programma(23.5, eve ? "conto" : "notte"));
		return out;
	}

	/** What is on at an hour; before seven it is still the night. */
	public static String adesso(long day, double hour) {
		String on = "notte";
		for (Programma p : schedule(day)) {
			if (hour >= p.from) {
				on = p.key;
			}
		}
		return on;
	}

	/** The picture a television shows for a programme (tools/gen_canali.py). */
	public static String canale(String key) {
		return switch (key) {
			case "buongiorno", "tg", "discorso" -> "tg";
			case "meteo", "meteo_scirocco", "notte" -> "meteo";
			case "partita" -> "partita";
			case "film", "cantastorie" -> "film";
			default -> "strada";
		};
	}

	static void register() {
		Tocco.on(TeleDrepano::tocca, "televisore", "tv_tubo");
		ServerTickEvents.END_LEVEL_TICK.register(level -> {
			if (level.dimension() == TrapaniWorld.LEVEL && level.getGameTime() % 20 == 9) {
				gol(level);
			}
		});
	}

	/** What is on, said once; whoever touches it again at once turns it off. */
	private static boolean tocca(ServerPlayer p, ServerLevel city, BlockPos pos, BlockState state) {
		long now = city.getGameTime(), clock = city.getOverworldClockTime(), day = CityCalendar.day(clock);
		if (!state.getValue(AccendibileBlock.LIT) || now - VISTA.getOrDefault(p.getUUID(), -1_000L) < 60) {
			VISTA.remove(p.getUUID());
			return false;
		}
		VISTA.put(p.getUUID(), now);
		double hour = CityCalendar.hour(clock);
		String on = adesso(day, hour), spot = Math.floorMod(now / 60 + pos.hashCode(), 4L) != 0 || on.equals("partita") ? null : SPOT.stream().map(f -> f.apply(day)).filter(java.util.Objects::nonNull).findFirst().orElse(null);
		if (spot != null) {
			p.sendOverlayMessage(Component.translatable(spot));
		} else if (on.equals("partita")) {
			Granata.Partita m = Granata.of(day);
			int[] score = Granata.punteggio(day, hour);
			Component other = Component.translatable("trapani_mafia.granata.squadra." + m.opponent());
			p.sendOverlayMessage(m.home() ? Component.translatable("trapani_mafia.tv.risultato", Granata.TEAM, score[0], score[1], other) : Component.translatable("trapani_mafia.tv.risultato", other, score[1], score[0], Granata.TEAM));
		} else if (on.equals("tg")) {
			List<String> news = PhoneService.data(p).news();
			p.sendOverlayMessage(news.isEmpty() ? Component.translatable("trapani_mafia.tv.tg") : Component.translatable("trapani_mafia.tv.titolo", titolo(news.get((int) Math.floorMod(now / 60, (long) news.size())))));
		} else {
			p.sendOverlayMessage(Component.translatable("trapani_mafia.tv." + on));
		}
		return true;
	}

	/** A headline of the Gazzetta from its key, as the news app reads it. */
	public static Component titolo(String news) {
		String[] parts = NewsDesk.words(news).split("\\|");
		Object[] args = new Object[parts.length - 1];
		for (int i = 1; i < parts.length; i++) {
			args[i - 1] = parts[i].startsWith("=") ? Component.literal(parts[i].substring(1)) : Component.translatable(parts[i]);
		}
		return Component.translatable(parts[0], args);
	}

	/** A goal, in every room with a television on near a player: who is there jumps up, or buries the head in the hands. */
	private static void gol(ServerLevel city) {
		long clock = city.getOverworldClockTime(), day = CityCalendar.day(clock);
		double hour = CityCalendar.hour(clock), before = prima;
		prima = hour;
		if (hour < Granata.INIZIO || hour > Granata.FINE || before < 0 || hour < before || hour - before > 0.2) {
			return;
		}
		for (Granata.Gol g : Granata.gol(day)) {
			if (g.ora() <= before || g.ora() > hour) {
				continue;
			}
			Set<BlockPos> seen = new HashSet<>();
			for (ServerPlayer p : city.players()) {
				BlockPos tv = accesa(city, p.blockPosition());
				if (tv == null || !seen.add(tv)) {
					continue;
				}
				List<CittadinoEntity> who = city.getEntitiesOfClass(CittadinoEntity.class, new AABB(tv).inflate(VICINI, 3, VICINI));
				for (CittadinoEntity e : who) {
					e.gesture(g.nostro() ? e.getId() % 3 == 0 ? Gesto.RIDE : Gesto.APPLAUDE : Gesto.NZU);
				}
				if (!who.isEmpty()) {
					city.playSound(null, tv, g.nostro() ? SoundEvents.PLAYER_LEVELUP : SoundEvents.VILLAGER_NO, SoundSource.NEUTRAL, 0.6f, g.nostro() ? 1.4f : 0.8f);
				}
				p.sendOverlayMessage(Component.translatable(g.nostro() ? "trapani_mafia.tv.gol" : "trapani_mafia.tv.gol_loro"));
			}
		}
	}

	/** The nearest television that is on in the same room, more or less. */
	private static BlockPos accesa(ServerLevel city, BlockPos from) {
		BlockPos best = null;
		for (BlockPos at : BlockPos.betweenClosed(from.offset(-7, -1, -7), from.offset(7, 3, 7))) {
			BlockState state = city.getBlockState(at);
			if (state.hasProperty(AccendibileBlock.LIT) && state.getValue(AccendibileBlock.LIT)) {
				String id = BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath();
				if ((id.equals("televisore") || id.equals("tv_tubo")) && (best == null || at.distSqr(from) < best.distSqr(from))) {
					best = at.immutable();
				}
			}
		}
		return best;
	}
}
