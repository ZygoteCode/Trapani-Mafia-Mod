package it.trapanimafia.civic;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.Coraggio;
import it.trapanimafia.dialogue.Dialogue;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.world.TrapaniWorld;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The fear of the victim and the late report (phase 16 [NC-80]): the shopkeeper asked for the envelope by a player does not run to the association the same
 * day. Fear keeps them quiet for up to three days, less if the neighbourhood radio has made the street bolder or the shop is already in the committee; a
 * player who goes in and tells them they are not alone can make them report it at once.
 */
final class Paura implements DialogueOptions.Provider {
	static final int MAX_WAIT = 3;

	/** A shopkeeper who has not reported yet: the offender, the day of the threat, the days the fear lasts. */
	record Attesa(UUID offender, long day, int days) {
	}

	private static final Map<UUID, Attesa> AFRAID = new ConcurrentHashMap<>();

	static void register() {
		DialogueOptions.register(new Paura());
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % 400 == 263 && !AFRAID.isEmpty()) {
				tick(server);
			}
		});
	}

	/** How many days the fear lasts: three, one less with the bold radio, one less in the committee, at least one. */
	static int waitDays(int radioCourage, boolean committee) {
		return Math.max(1, MAX_WAIT - (radioCourage >= 10 ? 1 : 0) - (committee ? 1 : 0));
	}

	/** A player asked a shopkeeper for the envelope: the report will come, later. */
	static void threatened(MinecraftServer server, UUID keeper, ServerPlayer offender) {
		Resident r = ResidentsFeature.resident(keeper);
		if (r == null || r.work().poiRef() == 0) {
			return;
		}
		ServerLevel city = TrapaniWorld.level(server);
		long day = city == null ? 0 : CityCalendar.day(city.getOverworldClockTime());
		AFRAID.put(keeper, new Attesa(offender.getUUID(), day, waitDays(Coraggio.radio.getAsInt(), Committee.member(r.work().poiRef()))));
	}

	private static void report(MinecraftServer server, UUID keeper) {
		Attesa a = AFRAID.remove(keeper);
		if (a != null) {
			Antiracket.open(server, ResidentsFeature.resident(keeper), server.getPlayerList().getPlayer(a.offender()));
		}
	}

	private static void tick(MinecraftServer server) {
		ServerLevel city = TrapaniWorld.level(server);
		if (city == null) {
			return;
		}
		long day = CityCalendar.day(city.getOverworldClockTime());
		AFRAID.forEach((keeper, a) -> {
			if (day >= a.day() + a.days()) {
				report(server, keeper);
			}
		});
	}

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		Attesa a = AFRAID.get(r.id());
		if (a != null && !a.offender().equals(p.getUUID())) {
			out.add(new DialogueOptions.Option("paura_coraggio", Component.translatable("trapani_mafia.paura.coraggio"), 6));
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		if (!"paura_coraggio".equals(id) || !AFRAID.containsKey(r.id())) {
			return null;
		}
		r.relation(p.getUUID()).changeTrust(5);
		ResidentsFeature.markDirty();
		report(p.level().getServer(), r.id());
		p.sendSystemMessage(Component.translatable("trapani_mafia.paura.denuncia", r.fullName()).withStyle(ChatFormatting.GREEN));
		return DialogueOptions.Reply.of(Dialogue.say(npc, r, p, "paura_denuncio", null).orElse(null));
	}
}
