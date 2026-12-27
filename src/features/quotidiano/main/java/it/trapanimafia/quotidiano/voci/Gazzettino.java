package it.trapanimafia.quotidiano.voci;

import com.mojang.brigadier.arguments.BoolArgumentType;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.Granata;
import it.trapanimafia.core.TrapaniCommands;
import it.trapanimafia.events.basket.Partita;
import it.trapanimafia.phone.Fatti;
import it.trapanimafia.phone.NewsDesk;
import it.trapanimafia.phone.NewsDesk.Foglio;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.provincia.giornate.Momento;
import it.trapanimafia.quotidiano.Vita;
import it.trapanimafia.quotidiano.sport.Primati;
import it.trapanimafia.quotidiano.tempo.Previsione;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.live.SensiAlternati;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * The inside pages of the Gazzetta, written by what happens (phase 32 [NC3-129]): the streets that are up and what is on in the towns, the matches and who won them, the weather of four days and the week that comes. What has happened with a player in
 * it comes from the register of the facts ({@link Fatti}), and with their name only if they have said so. What is written from the calendar is pure.
 */
public final class Gazzettino {
	private static final String K = "trapani_mafia.gazzettino.";
	/** The last hour without light that has been told, so as to tell it once. */
	private static long buio = -1;

	private Gazzettino() {
	}

	static void clear() {
		buio = -1;
	}

	static void register() {
		NewsDesk.pagina(Foglio.CRONACA, (p, day) -> Fatti.di(p.level().getServer(), Foglio.CRONACA, day));
		NewsDesk.pagina(Foglio.CRONACA, (p, day) -> cronaca(day));
		NewsDesk.pagina(Foglio.SPORT, (p, day) -> Fatti.di(p.level().getServer(), Foglio.SPORT, day));
		NewsDesk.pagina(Foglio.SPORT, (p, day) -> sport(day));
		NewsDesk.pagina(Foglio.SPORT, (p, day) -> primati(p.level().getServer()));
		NewsDesk.pagina(Foglio.TEMPO, (p, day) -> tempo(day));
		TrapaniCommands.contribute((root, context) -> root.then(Commands.literal("gazzetta").then(Commands.literal("nome").then(Commands.argument("si", BoolArgumentType.bool()).executes(c -> {
			boolean yes = BoolArgumentType.getBool(c, "si");
			ServerPlayer p = c.getSource().getPlayerOrException();
			Fatti.scrivi(p, yes);
			Vita.scrive(p, ChatFormatting.GRAY, yes ? "gazzetta.nome.da_oggi" : "gazzetta.nome.non_piu");
			return 1;
		})))));
	}

	/** The streets that are up, and what is on in the other towns. Pure. */
	static List<String> cronaca(long day) {
		List<String> out = new ArrayList<>();
		for (SensiAlternati.Sito s : SensiAlternati.today(day)) {
			String work = s.lavoro().name().toLowerCase(Locale.ROOT);
			if (!s.tratto().name().isEmpty() && out.size() < 2) {
				out.add(K + (s.from() + s.days() - 1 <= day ? "cantiere_ultimo." : "cantiere.") + work + "|=" + s.tratto().name());
			}
		}
		out.addAll(giornate(day, false, 5));
		return out;
	}

	/** What the calendar has for a day, in the town or in the others: different things on different days. Pure. */
	private static List<String> giornate(long day, boolean town, int most) {
		return Momento.tutti().values().stream().filter(m -> m.on(day) && m.comune().equals("trapani") == town && !m.sempre()).sorted(Comparator.comparingLong(m -> CityHash.mix(day * 131 + m.id().hashCode()))).limit(most)
				.sorted(Comparator.comparingDouble(Momento::dalle)).map(m -> K + (town ? "qui" : "paesi") + "|=" + CityCalendar.clock(m.dalle()) + "|" + m.chiave("nome") + (town ? "" : "|=" + Comuni.of(m.comune()).nome())).toList();
	}

	/** What there is to beat on the pitches of the town: the records, the latest first. */
	private static List<String> primati(MinecraftServer server) {
		return Primati.tutti(server).entrySet().stream().sorted(Comparator.comparingLong((java.util.Map.Entry<String, Primati.Primato> e) -> -e.getValue().giorno())).limit(4)
				.filter(e -> java.util.Set.of("canestri", "scambio").contains(e.getKey().split("/")[0])).map(e -> K + "primato." + e.getKey().split("/")[0] + "|=" + e.getValue().quanto() + (e.getValue().giocatore() ? "|trapani_mafia.gazzetta.nome.lettore" : "|=" + e.getValue().di())).toList();
	}

	/** How the Granata Falce did, or whom it meets; the basketball of Sunday. Pure. */
	static List<String> sport(long day) {
		List<String> out = new ArrayList<>();
		for (int back = 1; back <= 7; back++) {
			if (Granata.matchDay(day - back)) {
				Granata.Partita m = Granata.of(day - back);
				out.add(K + "granata." + (m.us() > m.them() ? "vinta" : m.us() == m.them() ? "pari" : "persa") + "|trapani_mafia.granata.squadra." + m.opponent() + "|=" + m.us() + "|=" + m.them());
				break;
			}
		}
		for (int ahead = 0; ahead <= 6; ahead++) {
			if (Granata.matchDay(day + ahead)) {
				Granata.Partita m = Granata.of(day + ahead);
				out.add(K + "granata." + (m.home() ? "in_casa" : "fuori") + "|trapani_mafia.gazzetta.day." + CityCalendar.weekday(day + ahead) + "|trapani_mafia.granata.squadra." + m.opponent());
				break;
			}
		}
		for (int back = 1; back <= 7; back++) {
			if (Partita.played(day - back)) {
				out.add(K + "drepanum." + (Partita.won(day - back) ? "vinta" : "persa"));
				break;
			}
		}
		if (CityCalendar.cycleDay(day) <= it.trapanimafia.events.Regata.DAY && CityCalendar.cycleDay(day) >= it.trapanimafia.events.Regata.DAY - 4) {
			out.add(K + "regata|=" + (it.trapanimafia.events.Regata.DAY - CityCalendar.cycleDay(day)));
		}
		return out;
	}

	/** Four days of weather, the sea, the saying of the day, and what is on in the town. Pure. */
	static List<String> tempo(long day) {
		List<String> out = new ArrayList<>();
		for (int k = 0; k < 4; k++) {
			Previsione.Giorno g = Previsione.di(day, k);
			out.add("@cielo|" + CityCalendar.weekday(day + k) + "|" + g.pioggia() + "|" + g.vento().ordinal() + "|" + g.massima() + "|" + g.livello().ordinal());
		}
		out.add(K + "mare|trapani_mafia.meteo.mare." + Previsione.di(day, 0).mare().key() + "|trapani_mafia.meteo.mare." + Previsione.di(day, 1).mare().key());
		boolean beach = it.trapanimafia.core.DailyEvents.bathing(day);
		if (beach) {
			out.add(K + "bandiera|trapani_mafia.meteo.bandiera." + it.trapanimafia.world.live.Lidi.bandiera(day).name().toLowerCase(Locale.ROOT));
		}
		out.add(K + "detto|trapani_mafia.lunario.detto." + Lunario.di(day).n());
		out.addAll(giornate(day, true, beach ? 4 : 5));
		return out;
	}

	// ------------------------------------------------------------------ what happens with somebody of us in it

	/** A match has been played, by somebody of us: the last of each game at each pitch is the one that is told. */
	public static void partita(ServerPlayer p, String game, boolean won, String mine, String theirs, String where) {
		Fatti.chi(p, who -> Fatti.accade(p.level().getServer(), Foglio.SPORT, "partita/" + game + "/" + where, K + "partita." + (won ? "vinta" : "persa"), who, "trapani_mafia.sport.nome." + game, "=" + (won ? mine : theirs), "=" + (won ? theirs : mine), "=" + where));
	}

	/** Something worth two lines, with a name or without. */
	public static void fatto(MinecraftServer server, Foglio page, String about, String key, String... words) {
		Fatti.accade(server, page, about, K + key, words);
	}

	/** The light has gone in a part of the town: it is told once a day. */
	public static void buio(MinecraftServer server, long day, double hour, String street) {
		if (buio != day) {
			buio = day;
			fatto(server, Foglio.CRONACA, "luce", street.isEmpty() ? "luce_e_basta" : "luce", "=" + CityCalendar.clock(hour), "=" + street);
		}
	}
}
