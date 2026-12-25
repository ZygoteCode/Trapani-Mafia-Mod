package it.trapanimafia.usi;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.DelMondo;
import it.trapanimafia.phone.NewsDesk;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.model.Resident;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The briscola tournament of the club (phase 15): on Saturday afternoon, from four to eight, the games of briscola at its tables count. Quarter-final, semifinal, final: who loses is out until the next
 * week, who wins three in a row takes the cup home and has their name on the board. Nothing is staked: the cup is worth what a cup is worth.
 */
final class TorneoCircolo {
	static final int SABATO = 5, VINTE = 3;
	static final double DALLE = 16, ALLE = 20.2;
	private static final int ALBO = 5;

	/** How somebody is doing in the tournament of a day: how many they have won, whether they are out. */
	record Cammino(long giorno, int vinte, boolean fuori) {
		static final Codec<Cammino> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.LONG.fieldOf("giorno").forGetter(Cammino::giorno), Codec.INT.fieldOf("vinte").forGetter(Cammino::vinte), Codec.BOOL.fieldOf("fuori").forGetter(Cammino::fuori))
				.apply(i, Cammino::new));

		/** After a game. */
		Cammino dopo(boolean won) {
			return new Cammino(giorno, vinte + (won ? 1 : 0), !won);
		}

		boolean campione() {
			return vinte >= VINTE;
		}
	}

	record Dati(Map<String, Cammino> chi, List<String> albo) {
		static final Dati VUOTO = new Dati(Map.of(), List.of());
		static final Codec<Dati> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.unboundedMap(Codec.STRING, Cammino.CODEC).optionalFieldOf("chi", Map.of()).forGetter(Dati::chi),
				Codec.STRING.listOf().optionalFieldOf("albo", List.of()).forGetter(Dati::albo)).apply(i, Dati::new));
	}

	private static DelMondo<Dati> dati;

	private TorneoCircolo() {
	}

	static void register() {
		dati = new DelMondo<>("torneo_circolo", Dati.CODEC, Dati.VUOTO);
		NewsDesk.addSpecial(day -> CityCalendar.weekday(day) == SABATO && !CityCalendar.quiet(day) ? "trapani_mafia.news.special.torneo_circolo" : null);
	}

	static boolean aperto(long day, double hour) {
		return CityCalendar.weekday(day) == SABATO && !CityCalendar.quiet(day) && hour >= DALLE && hour < ALLE;
	}

	/** What is at stake in the next game of a player at a table of the club, for who sits down: null when it is only a game. */
	static Component posta(ServerPlayer p, net.minecraft.core.BlockPos table) {
		long clock = p.level().getOverworldClockTime(), day = CityCalendar.day(clock);
		if (!aperto(day, CityCalendar.hour(clock)) || Luogo.of(table) != Luogo.CIRCOLO) {
			return null;
		}
		Cammino c = cammino(p, day);
		return c.campione() ? Component.translatable("trapani_mafia.torneo_circolo.gia_vinto") : c.fuori ? Component.translatable("trapani_mafia.torneo_circolo.fuori")
				: Component.translatable("trapani_mafia.torneo_circolo.turno." + c.vinte).withStyle(ChatFormatting.GOLD);
	}

	private static Cammino cammino(ServerPlayer p, long day) {
		Cammino c = dati.di(p.level().getServer()).chi.get(p.getUUID().toString());
		return c == null || c.giorno != day ? new Cammino(day, 0, false) : c;
	}

	/** A game of briscola is over at a table; one against whom they have played. */
	static void giocata(ServerPlayer p, net.minecraft.core.BlockPos table, String game, boolean won, boolean even, Resident rival) {
		long clock = p.level().getOverworldClockTime(), day = CityCalendar.day(clock);
		if (even || !game.equals("briscola") || !aperto(day, CityCalendar.hour(clock)) || Luogo.of(table) != Luogo.CIRCOLO) {
			return; // a draw is played again
		}
		Cammino now = cammino(p, day);
		if (now.fuori || now.campione()) {
			return;
		}
		Cammino next = now.dopo(won);
		Dati d = dati.di(p.level().getServer());
		Map<String, Cammino> all = new HashMap<>(d.chi);
		all.values().removeIf(c -> c.giorno < day);
		all.put(p.getUUID().toString(), next);
		List<String> board = new ArrayList<>(d.albo);
		if (next.campione()) {
			board.addFirst(p.getGameProfile().name());
			p.getInventory().placeItemBackInInventory(new ItemStack(BuiltInRegistries.ITEM.getValue(it.trapanimafia.core.TrapaniIds.id("coppa_oro"))), net.minecraft.util.Prediction.SERVER_ONLY);
			rival.relation(p.getUUID()).changeAffinity(6);
			ResidentsFeature.markDirty();
			p.sendSystemMessage(Component.translatable("trapani_mafia.torneo_circolo.vinto", rival.displayName()).withStyle(ChatFormatting.GOLD));
		} else {
			p.sendSystemMessage(Component.translatable(won ? "trapani_mafia.torneo_circolo.passa." + next.vinte : "trapani_mafia.torneo_circolo.perso", rival.displayName()).withStyle(won ? ChatFormatting.GREEN : ChatFormatting.GRAY));
		}
		dati.salva(p.level().getServer(), new Dati(Map.copyOf(all), List.copyOf(board.subList(0, Math.min(ALBO, board.size())))));
	}

	/** The last names on the board of the club. */
	static List<String> albo(net.minecraft.server.MinecraftServer server) {
		return dati == null ? List.of() : dati.di(server).albo;
	}
}
