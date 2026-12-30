package it.trapanimafia.viaggi;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.DailyEvents;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.dialogue.Dialogue;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.economy.Money;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Census;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.Programme;
import it.trapanimafia.world.gen.CityHash;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/**
 * The feasts of the towns of the province as day trips (phase 11 [18, 22, 23]; docs/studi/CULTURA_SICILIANA.md, 1 and 7): on their day a coach leaves from beside
 * the station of Trapani, and the driver sells the ticket. San Vito Lo Capo for the landing of the saints (the 15th of June), Castellammare del Golfo for the
 * Madonna del Soccorso (August), Mazara del Vallo by night for the Festino of San Vito (the end of August), the Cous Cous Fest at San Vito (September), with the
 * contest the player may enter with the couscous worked by hand, and the living nativity of Custonaci at Christmas. The day is told by a postcard, as for the
 * Egadi; one comes back on the evening coach.
 */
public final class Feste {
	public static final List<String> PLACES = List.of("san_vito", "castellammare", "mazara", "cous_cous", "custonaci");
	static final long TICKET_CENTS = 800;
	/** The prizes of the contest of the Cous Cous Fest: the first, the second and third. */
	static final long FIRST_CENTS = 20_000, PLACED_CENTS = 8_000;

	/** Client -> server: the player enters the contest of the Cous Cous Fest. */
	public record Gara() implements CustomPacketPayload {
		public static final Type<Gara> TYPE = new Type<>(TrapaniIds.id("gara_cous_cous"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Gara> CODEC = StreamCodec.unit(new Gara());

		@Override
		public Type<Gara> type() {
			return TYPE;
		}
	}

	private Feste() {
	}

	/** The feast of a day of the cycle, or null: where the coach goes. */
	static String of(long day) {
		int cycle = CityCalendar.cycleDay(day);
		return switch (cycle) {
			case 12 -> "san_vito";
			case 15 -> "castellammare";
			case 18 -> "mazara";
			case 19 -> "cous_cous";
			default -> DailyEvents.christmas(day) && cycle != 26 ? "custonaci" : null;
		};
	}

	/** When the coach leaves: in the morning for the feasts of the day, in the afternoon for the nights of Mazara and the nativity. */
	static boolean departs(String place, double hour) {
		return place.equals("mazara") || place.equals("custonaci") ? hour >= 15 && hour < 19 : hour >= 7.5 && hour < 11.5;
	}

	/** The hour of the evening coach home. */
	static double home(String place) {
		return switch (place) {
			case "mazara" -> 23.75;
			case "custonaci" -> 21;
			default -> 19.5;
		};
	}

	static void register() {
		DialogueOptions.register(new Options());
		Programme.register(Feste::duty);
		PayloadTypeRegistry.serverboundPlay().register(Gara.TYPE, Gara.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Gara.TYPE, (g, context) -> contest(context.player()));
	}

	private static UUID driver;
	private static Object driverOf;

	/** The driver of the coaches of the feasts: a driver of the town, the same every time. */
	static synchronized UUID driver() {
		Census census = ResidentsFeature.census();
		if (census == null) {
			return null;
		}
		if (driverOf != census) {
			driverOf = census;
			driver = census.residents().stream().filter(r -> r.alive && r.profession() == Profession.AUTISTA && r.identity().age() >= 30 && r.identity().age() <= 62)
					.min(Comparator.comparingLong(r -> CityHash.mix(r.id().getMostSignificantBits() ^ 0xC0AC4L))).map(Resident::id).orElse(null);
		}
		return driver;
	}

	/** On the days of the feasts the driver waits by the coach, beside the station, while it leaves. */
	private static Programme.Duty duty(Resident r, long day, double hour) {
		String place = of(day);
		if (place == null || !departs(place, hour) || !r.id().equals(driver())) {
			return null;
		}
		Vec3 at = Gite.station();
		return new Programme.Duty(Activity.WORK, (int) Math.floor(at.x) + 4, (int) Math.floor(at.z) + 3);
	}

	/** Who has been before the jury today: the prize is given once, also to who comes back with another ticket. */
	private static final it.trapanimafia.core.Oggi GARA = new it.trapanimafia.core.Oggi("cous_cous");

	/** The contest: the couscous worked by hand before the jury, judged by how many portions came out. */
	private static void contest(ServerPlayer p) {
		if (!Gite.away(p, "cous_cous")) {
			return;
		}
		long day = CityCalendar.day(p.level().getOverworldClockTime());
		if (GARA.getOrDefault(p.getUUID(), -1) == day) {
			p.sendSystemMessage(Component.translatable("trapani_mafia.feste.gara.gia").withStyle(ChatFormatting.GRAY));
			return;
		}
		it.trapanimafia.usi.Cucina.contest(p, portions -> {
			if (GARA.getOrDefault(p.getUUID(), -1) == day) {
				return;
			}
			GARA.put(p.getUUID(), day);
			int place = portions >= 3 ? 1 : portions == 2 ? 3 : 0;
			if (place == 1) {
				EconomyService.earn(p, FIRST_CENTS, false, "trapani_mafia.ledger.cous_cous", "Cous Cous Fest");
			} else if (place > 0) {
				EconomyService.earn(p, PLACED_CENTS, false, "trapani_mafia.ledger.cous_cous", "Cous Cous Fest");
			}
			p.sendSystemMessage(Component.translatable("trapani_mafia.feste.gara." + place).withStyle(place > 0 ? ChatFormatting.GOLD : ChatFormatting.GRAY));
			Gite.homeFrom(p, "cous_cous");
		});
	}

	/** The ticket from the driver. */
	static final class Options implements DialogueOptions.Provider {
		@Override
		public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
			long clock = p.level().getOverworldClockTime(), day = CityCalendar.day(clock);
			String place = of(day);
			if (place == null || !r.id().equals(driver()) || npc.distanceTo(p) > 8 || !departs(place, CityCalendar.hour(clock))) {
				return;
			}
			out.add(new DialogueOptions.Option("festa_biglietto", Component.translatable("trapani_mafia.feste.opzione", Component.translatable("trapani_mafia.egadi.isola." + place),
					Money.format(TICKET_CENTS)), 20));
		}

		@Override
		public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
			if (!"festa_biglietto".equals(id)) {
				return null;
			}
			long day = CityCalendar.day(p.level().getOverworldClockTime());
			String place = of(day);
			if (place == null) {
				return null;
			}
			if (!EconomyService.pay(p, TICKET_CENTS, "trapani_mafia.ledger.pullman", Component.translatable("trapani_mafia.egadi.isola." + place).getString())) {
				p.sendOverlayMessage(Component.translatable("trapani_mafia.justice.no_money"));
				return null;
			}
			Gite.begin(p, day, place);
			return DialogueOptions.Reply.of(Dialogue.say(npc, r, p, "festa_autista", null).orElse(null));
		}
	}
}
