package it.trapanimafia.civic;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.economy.Money;
import it.trapanimafia.phone.PhoneService;
import net.minecraft.ChatFormatting;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * The light record of the tickets of the Polizia Municipale (phase 19 [UL-17, UL-26]): the ZTL gate, the double parking, the blue stripes without the
 * ticket. Each ticket has its kind, its street, the amount and the day; paid within five days it costs thirty per cent less, as the highway code allows;
 * one pays at the post office.
 */
public final class Verbali {
	/** Within how many days the reduction holds, and how much it takes off. */
	static final int REDUCED_DAYS = 5;
	static final double REDUCTION = 0.3;

	record Verbale(UUID player, String kind, String street, long amount, long day) {
		static final Codec<Verbale> CODEC = RecordCodecBuilder.create(i -> i.group(
				UUIDUtil.CODEC.fieldOf("player").forGetter(Verbale::player),
				Codec.STRING.fieldOf("kind").forGetter(Verbale::kind),
				Codec.STRING.optionalFieldOf("street", "").forGetter(Verbale::street),
				Codec.LONG.fieldOf("amount").forGetter(Verbale::amount),
				Codec.LONG.fieldOf("day").forGetter(Verbale::day)
		).apply(i, Verbale::new));
	}

	record Data(List<Verbale> open) {
		static final Data NONE = new Data(List.of());
		static final Codec<Data> CODEC = RecordCodecBuilder.create(i -> i.group(
				Verbale.CODEC.listOf().optionalFieldOf("open", List.of()).forGetter(Data::open)
		).apply(i, Data::new));
	}

	private Verbali() {
	}

	/** The kinds with no reduction: driving without the licence (phase 19 [UL-22]) is not an ordinary ticket; the true rules to be checked. */
	static final java.util.Set<String> WHOLE = java.util.Set.of("senza_patente", "armi_decreto");

	/** What a ticket costs on a day: thirty per cent less within five days of it. Pure. */
	static long due(long amount, long issued, long day) {
		return day - issued <= REDUCED_DAYS ? Math.round(amount * (1 - REDUCTION)) : amount;
	}

	/** What a ticket of a kind costs on a day: the kinds of {@link #WHOLE} are paid whole. Pure. */
	static long due(String kind, long amount, long issued, long day) {
		return WHOLE.contains(kind) ? amount : due(amount, issued, day);
	}

	private static Data data(ServerLevel city) {
		return city.getServer().overworld().getAttachedOrElse(CivicFeature.VERBALI, Data.NONE);
	}

	/** A new ticket: written down, and the phone of who gets it says what and how much, with the reduction. */
	static void issue(ServerPlayer p, String kind, String street, long amount) {
		issue(p, kind, street, amount, "trapani_mafia.controparte.polizia_municipale", "vigili");
	}

	/** The same from another office: who writes, and under which name the phone keeps it (phase 29 [AR-28]). */
	public static void issue(ServerPlayer p, String kind, String street, long amount, String from, String sender) {
		ServerLevel city = (ServerLevel) p.level();
		long day = CityCalendar.day(city.getOverworldClockTime());
		List<Verbale> open = new ArrayList<>(data(city).open());
		open.add(new Verbale(p.getUUID(), kind, street, amount, day));
		city.getServer().overworld().setAttached(CivicFeature.VERBALI, new Data(List.copyOf(open)));
		PhoneService.notify(p, Component.translatable(from), sender, Component.translatable("trapani_mafia.verbali.nuovo." + kind,
				street, Money.format(amount), Money.format(due(kind, amount, day, day)), REDUCED_DAYS));
	}

	/** The open tickets of a player. */
	static List<Verbale> of(ServerLevel city, UUID player) {
		return data(city).open().stream().filter(v -> v.player().equals(player)).toList();
	}

	/** Pays at the post office what the money allows, the oldest ticket first; says what was paid. @return how many were paid */
	static int pay(ServerPlayer p) {
		ServerLevel city = (ServerLevel) p.level();
		long day = CityCalendar.day(city.getOverworldClockTime());
		List<Verbale> open = new ArrayList<>(data(city).open());
		int paid = 0;
		long total = 0;
		for (Verbale v : List.copyOf(open)) {
			if (!v.player().equals(p.getUUID())) {
				continue;
			}
			long due = due(v.kind(), v.amount(), v.day(), day);
			if (!EconomyService.pay(p, due, "trapani_mafia.ledger.verbale", "trapani_mafia.controparte.polizia_municipale")) {
				break;
			}
			open.remove(v);
			paid++;
			total += due;
			if (v.kind().equals("velocita")) {
				Velocita.incassa(city.getServer(), day, due);
			}
		}
		city.getServer().overworld().setAttached(CivicFeature.VERBALI, new Data(List.copyOf(open)));
		if (paid > 0) {
			p.sendSystemMessage(Component.translatable("trapani_mafia.verbali.pagati", paid, Money.format(total)).withStyle(ChatFormatting.GREEN));
		}
		return paid;
	}
}
