package it.trapanimafia.events;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.dialogue.Dialogue;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.economy.Money;
import it.trapanimafia.food.FoodFeature;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.world.TrapaniWorld;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Booking a table (phase 16 [NC-35]): a restaurateur takes the booking for tonight at nine. Who comes within the half hour sits down to the cùscusu of
 * fish and pays the dinner; who does not come and does not call is remembered by the house.
 */
final class Prenotazioni implements DialogueOptions.Provider {
	static final double AT = 21, LATE = 21.5, NEAR = 10;
	static final long DINNER = 2_500;

	/** A booking: at which restaurant (its door), with whom, for which day. */
	record Tavolo(UUID host, int x, int z, String place, long day) {
	}

	private static final Map<UUID, Tavolo> BOOKED = new ConcurrentHashMap<>();

	static void register() {
		DialogueOptions.register(new Prenotazioni());
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % 40 == 21 && !BOOKED.isEmpty()) {
				tick(server);
			}
		});
	}

	/** Whether a table can still be booked for tonight: before eight in the evening. */
	static boolean bookable(double hour) {
		return hour < AT - 1;
	}

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		if (r.profession() != Profession.RISTORATORE || r.work().poiRef() == 0 || BOOKED.containsKey(p.getUUID())
				|| !bookable(CityCalendar.hour(p.level().getOverworldClockTime()))) {
			return;
		}
		out.add(new DialogueOptions.Option("prenota", Component.translatable("trapani_mafia.prenota.chiedi"), 35));
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		if (!"prenota".equals(id)) {
			return null;
		}
		String place = r.work().placeName().isEmpty() ? r.fullName() : r.work().placeName();
		BOOKED.put(p.getUUID(), new Tavolo(r.id(), r.work().x(), r.work().z(), place, CityCalendar.day(p.level().getOverworldClockTime())));
		p.sendSystemMessage(Component.translatable("trapani_mafia.prenota.fatto", place).withStyle(ChatFormatting.GOLD));
		return DialogueOptions.Reply.of(Dialogue.say(npc, r, p, "prenota_si", null).orElse(null));
	}

	private static void tick(MinecraftServer server) {
		ServerLevel city = TrapaniWorld.level(server);
		if (city == null) {
			return;
		}
		long clock = city.getOverworldClockTime(), day = CityCalendar.day(clock);
		double hour = CityCalendar.hour(clock);
		BOOKED.forEach((player, t) -> {
			ServerPlayer p = server.getPlayerList().getPlayer(player);
			boolean past = day > t.day() || hour >= LATE;
			if (p != null && !past && hour >= AT - 0.25 && p.level() == city && Math.hypot(p.getX() - t.x(), p.getZ() - t.z()) <= NEAR) {
				BOOKED.remove(player);
				boolean paid = EconomyService.pay(p, DINNER, "trapani_mafia.ledger.cena", t.place());
				ItemStack dish = new ItemStack(FoodFeature.CUSCUS_PESCE);
				if (!p.getInventory().add(dish)) {
					p.drop(dish, false, net.minecraft.util.Prediction.SERVER_ONLY);
				}
				Resident host = ResidentsFeature.resident(t.host());
				if (host != null) {
					host.relation(player).changeAffinity(3);
					ResidentsFeature.markDirty();
				}
				p.sendSystemMessage(Component.translatable(paid ? "trapani_mafia.prenota.cena" : "trapani_mafia.prenota.offre", t.place(), Money.format(DINNER))
						.withStyle(ChatFormatting.GREEN));
			} else if (past) {
				BOOKED.remove(player);
				Resident host = ResidentsFeature.resident(t.host());
				if (host != null) {
					host.relation(player).changeTrust(-5);
					host.relation(player).remember("tavolo_vuoto");
					ResidentsFeature.markDirty();
				}
				if (p != null) {
					p.sendSystemMessage(Component.translatable("trapani_mafia.prenota.mancata", t.place()).withStyle(ChatFormatting.GRAY));
				}
			}
		});
	}
}
