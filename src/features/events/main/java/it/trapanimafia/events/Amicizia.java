package it.trapanimafia.events;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.trapanimafia.core.DelMondo;
import net.minecraft.core.UUIDUtil;
import java.util.ArrayList;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.dialogue.Dialogue;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.economy.Money;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.gen.CityHash;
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
 * The price of friendship (phase 16 [NC-28]): a friend short of money asks for fifty euros, «I'll give them back on Saturday». Who lends is mostly paid
 * back on the Saturday, and trusted more; once in five the money does not come back, and the friendship stays all the same. Who refuses is understood,
 * a little less liked. Once a cycle per friend.
 */
final class Amicizia implements DialogueOptions.Provider {
	static final long LOAN = 5_000;
	static final int FRIEND = 40, SATURDAY = 5;

	/** A loan: to whom, how much, and the day it was given. */
	record Prestito(UUID friend, UUID player, long cents, long day) {
		static final Codec<Prestito> CODEC = RecordCodecBuilder.create(i -> i.group(UUIDUtil.STRING_CODEC.fieldOf("friend").forGetter(Prestito::friend), UUIDUtil.STRING_CODEC.fieldOf("player").forGetter(Prestito::player),
				Codec.LONG.fieldOf("cents").forGetter(Prestito::cents), Codec.LONG.fieldOf("day").forGetter(Prestito::day)).apply(i, Prestito::new));
	}

	/** The loans that are out: saved, or the friend would forget them with the game. */
	private static DelMondo<List<Prestito>> loans;
	private static final Map<UUID, Long> ASKED = new ConcurrentHashMap<>();
	/** Who has asked whom, waiting for the answer: friend -> player. */
	private static final Map<UUID, UUID> ASKING = new ConcurrentHashMap<>();
	private static long askedDay = Long.MIN_VALUE;

	static void register() {
		loans = new DelMondo<>("prestiti_amici", Prestito.CODEC.listOf(), List.of());
		DialogueOptions.register(new Amicizia());
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % 400 == 357) {
				tick(server);
			}
		});
	}

	/** Who may be short of money: without work, or with the smallest pensions. */
	static boolean shortOfMoney(Resident r) {
		return r.profession() == Profession.DISOCCUPATO || r.profession() == Profession.PENSIONATO || r.profession() == Profession.STUDENTE;
	}

	/** Whether a loan comes back: four times in five, from the hash of the friend and the day. */
	static boolean repaid(UUID friend, long day) {
		return Math.floorMod(CityHash.mix(friend.getLeastSignificantBits() ^ day * 0xA111CL), 5L) != 0;
	}

	/** Once a day, one in four players hears from a friend short of money (once a cycle per friend). */
	private static void ask(MinecraftServer server, long day) {
		it.trapanimafia.residents.model.Census census = ResidentsFeature.census();
		if (census == null) {
			return;
		}
		for (ServerPlayer p : server.getPlayerList().getPlayers()) {
			if (Math.floorMod(CityHash.mix(p.getUUID().getLeastSignificantBits() ^ day), 4L) != 0) {
				continue;
			}
			for (Resident r : census.residents()) {
				if (r.alive && shortOfMoney(r) && r.identity().age() >= 18 && loans.di(server).stream().noneMatch(l -> l.friend().equals(r.id())) && !ASKING.containsKey(r.id())
						&& ASKED.getOrDefault(r.id(), Long.MIN_VALUE) != day / CityCalendar.CYCLE && r.relation(p.getUUID()).affinity >= FRIEND) {
					ASKED.put(r.id(), day / CityCalendar.CYCLE);
					ASKING.put(r.id(), p.getUUID());
					it.trapanimafia.phone.PhoneService.notify(p, Component.literal(r.displayName()), "amico",
							Component.translatable("trapani_mafia.amicizia.richiesta", Money.format(LOAN)));
					break;
				}
			}
		}
	}

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		if (!p.getUUID().equals(ASKING.get(r.id()))) {
			return;
		}
		out.add(new DialogueOptions.Option("prestito_presta", Component.translatable("trapani_mafia.amicizia.presta", Money.format(LOAN)), 60));
		out.add(new DialogueOptions.Option("prestito_no", Component.translatable("trapani_mafia.amicizia.no"), 61));
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		switch (id) {
			case "prestito_presta" -> {
				ASKING.remove(r.id());
				if (!EconomyService.pay(p, LOAN, "trapani_mafia.ledger.prestito_amico", r.fullName())) {
					p.sendSystemMessage(Component.translatable("trapani_mafia.amicizia.soldi").withStyle(ChatFormatting.GRAY));
					return null;
				}
				List<Prestito> all = new ArrayList<>(loans.di(p.level().getServer()));
				all.add(new Prestito(r.id(), p.getUUID(), LOAN, CityCalendar.day(p.level().getOverworldClockTime())));
				loans.salva(p.level().getServer(), List.copyOf(all));
				r.relation(p.getUUID()).changeAffinity(4);
				ResidentsFeature.markDirty();
				return DialogueOptions.Reply.of(Dialogue.say(npc, r, p, "prestito_grazie", null).orElse(null));
			}
			case "prestito_no" -> {
				ASKING.remove(r.id());
				r.relation(p.getUUID()).changeAffinity(-2);
				ResidentsFeature.markDirty();
				return DialogueOptions.Reply.of(Dialogue.say(npc, r, p, "prestito_capisco", null).orElse(null));
			}
			default -> {
				return null;
			}
		}
	}

	private static void tick(MinecraftServer server) {
		ServerLevel city = TrapaniWorld.level(server);
		if (city == null) {
			return;
		}
		long day = CityCalendar.day(city.getOverworldClockTime());
		if (askedDay != day && CityCalendar.hour(city.getOverworldClockTime()) >= 11) {
			askedDay = day;
			ask(server, day);
		}
		if (CityCalendar.weekday(day) != SATURDAY) {
			return;
		}
		for (Prestito l : loans.di(server)) {
			UUID friend = l.friend();
			ServerPlayer p = server.getPlayerList().getPlayer(l.player());
			if (day <= l.day() || p == null) {
				continue;
			}
			loans.salva(server, loans.di(server).stream().filter(o -> !o.friend().equals(friend)).toList());
			Resident r = ResidentsFeature.resident(friend);
			String name = r == null ? "" : r.fullName();
			if (repaid(friend, l.day())) {
				EconomyService.earn(p, l.cents(), false, "trapani_mafia.ledger.prestito_reso", name);
				if (r != null) {
					r.relation(l.player()).changeTrust(6);
					ResidentsFeature.markDirty();
				}
				p.sendSystemMessage(Component.translatable("trapani_mafia.amicizia.reso", name, Money.format(l.cents())).withStyle(ChatFormatting.GREEN));
			} else {
				p.sendSystemMessage(Component.translatable("trapani_mafia.amicizia.perso", name).withStyle(ChatFormatting.GRAY));
			}
		}
	}
}
