package it.trapanimafia.realestate.vicini;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.DelMondo;
import it.trapanimafia.core.Scelte;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.economy.Money;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.realestate.PropertyRegistry.Ownership;
import it.trapanimafia.realestate.RealEstateService;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;

/**
 * Players who share a home (phase 21 [CI-49]): who has it proposes a part, the other says yes or no in a window; from then on they have the keys and pay their part of the rent and of the bills, the
 * day they are there to do it; every Monday somebody's turn to clean. Who goes gives back the keys and settles. The sums are in {@link Patto}, which is pure. Server thread.
 */
public final class Convivenza {
	private static final String K = "trapani_mafia.convivenza.";
	/** The parts one may propose, in hundredths; how many may live together besides who has the home. */
	public static final int[] PARTI = {25, 33, 50};
	public static final int MASSIMO = 3;

	/** Who lives with somebody: the part of each, their names, what each still owes in cents. */
	public record Patto(Map<String, Integer> parti, Map<String, String> nomi, Map<String, Long> debiti, long dal) {
		static final Codec<Patto> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.unboundedMap(Codec.STRING, Codec.INT).fieldOf("parti").forGetter(Patto::parti), Codec.unboundedMap(Codec.STRING, Codec.STRING).fieldOf("nomi").forGetter(Patto::nomi),
				Codec.unboundedMap(Codec.STRING, Codec.LONG).optionalFieldOf("debiti", Map.of()).forGetter(Patto::debiti), Codec.LONG.fieldOf("dal").forGetter(Patto::dal)).apply(i, Patto::new));

		/** Whether there is still a part for one more: whoever has the home keeps at least a quarter. */
		public boolean posto(int part) {
			return parti.size() < MASSIMO && parti.values().stream().mapToInt(v -> v).sum() + part <= 75;
		}

		public Patto con(String who, String name, int part) {
			Map<String, Integer> p = new HashMap<>(parti);
			Map<String, String> n = new HashMap<>(nomi);
			p.put(who, part);
			n.put(who, name);
			return new Patto(Map.copyOf(p), Map.copyOf(n), debiti, dal);
		}

		public Patto senza(String who) {
			Map<String, Integer> p = new HashMap<>(parti);
			Map<String, String> n = new HashMap<>(nomi);
			Map<String, Long> d = new HashMap<>(debiti);
			p.remove(who);
			n.remove(who);
			d.remove(who);
			return new Patto(Map.copyOf(p), Map.copyOf(n), Map.copyOf(d), dal);
		}

		/** Something has been paid for the home: everybody owes their part of it. */
		public Patto spesa(long cents) {
			Map<String, Long> d = new HashMap<>(debiti);
			parti.forEach((who, part) -> d.merge(who, Math.round(cents * part / 100.0), Long::sum));
			return new Patto(parti, nomi, Map.copyOf(d), dal);
		}

		public Patto saldato(String who) {
			Map<String, Long> d = new HashMap<>(debiti);
			d.remove(who);
			return new Patto(parti, nomi, Map.copyOf(d), dal);
		}

		/** Whose turn it is to clean in a week: everybody's in their order, who has the home (the empty name) first. */
		public String turno(long week) {
			List<String> all = new ArrayList<>(List.of(""));
			all.addAll(new TreeMap<>(parti).keySet());
			return all.get((int) Math.floorMod(week, (long) all.size()));
		}
	}

	private static final DelMondo<Map<String, Patto>> PATTI = new DelMondo<>("convivenze", Codec.unboundedMap(Codec.STRING, Patto.CODEC), Map.of());
	private static long lunedi = Long.MIN_VALUE;

	private Convivenza() {
	}

	public static void register() {
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % 100 == 71) {
				passa(server);
			}
		});
	}

	public static Patto di(MinecraftServer server, String key) {
		return PATTI.di(server).get(key);
	}

	private static void salva(MinecraftServer server, String key, Patto p) {
		Map<String, Patto> all = new HashMap<>(PATTI.di(server));
		if (p == null || p.parti.isEmpty()) {
			all.remove(key);
		} else {
			all.put(key, p);
		}
		PATTI.salva(server, Map.copyOf(all));
	}

	/** Proposes to share the home one lives in. @return the end of the text key of what went wrong, or null */
	public static String propone(ServerPlayer p, ServerPlayer other, int part) {
		MinecraftServer server = p.level().getServer();
		Map.Entry<String, Ownership> home = RealEstateService.dove(server, p.getUUID());
		if (home == null) {
			return "senza_casa";
		}
		if (other == p || java.util.Arrays.stream(PARTI).noneMatch(k -> k == part)) {
			return "no";
		}
		Patto now = di(server, home.getKey());
		now = now == null ? new Patto(Map.of(), Map.of(), Map.of(), CityCalendar.day(server.overworld().getOverworldClockTime())) : now;
		if (now.parti.containsKey(other.getUUID().toString()) || !now.posto(part)) {
			return "piena";
		}
		Patto then = now.con(other.getUUID().toString(), other.getName().getString(), part);
		String key = home.getKey(), label = home.getValue().label();
		Scelte.chiedi(other, Component.translatable(K + "titolo"), Component.translatable(K + "proposta", p.getName(), label, part), List.of(new Scelte.Opzione(Component.translatable(K + "si"), q -> {
			salva(server, key, then);
			RealEstateService.chiavi(server, p.getUUID(), other.getUUID(), true);
			for (ServerPlayer each : List.of(p, other)) {
				each.sendSystemMessage(Component.translatable(K + "insieme", p.getName(), other.getName(), label, part).withStyle(ChatFormatting.GREEN));
			}
		}), new Scelte.Opzione(Component.translatable(K + "no_grazie"), q -> p.sendSystemMessage(Component.translatable(K + "rifiuta", other.getName()).withStyle(ChatFormatting.GRAY)))));
		return null;
	}

	/** Somebody goes, or is asked to go: what they owe is paid as far as the money goes, the keys go back. */
	public static boolean esce(MinecraftServer server, String key, UUID who) {
		Patto now = di(server, key);
		Ownership o = RealEstateService.proprieta(server, key);
		if (now == null || !now.parti.containsKey(who.toString())) {
			return false;
		}
		ServerPlayer p = server.getPlayerList().getPlayer(who);
		if (p != null) {
			salda(server, key, now, p);
			now = di(server, key);
			p.sendSystemMessage(Component.translatable(K + "uscito", o == null ? "" : o.label()).withStyle(ChatFormatting.GOLD));
		}
		salva(server, key, now == null ? null : now.senza(who.toString()));
		if (o != null) {
			RealEstateService.chiavi(server, UUID.fromString(o.owner()), who, false);
		}
		return true;
	}

	/** The home where somebody lives with somebody else, or null. */
	public static String dove(MinecraftServer server, UUID who) {
		return PATTI.di(server).entrySet().stream().filter(e -> e.getValue().parti.containsKey(who.toString())).map(Map.Entry::getKey).findFirst().orElse(null);
	}

	/** Something has been paid for a home. */
	public static void spesa(MinecraftServer server, String key, long cents) {
		Patto now = di(server, key);
		if (now != null && cents > 0) {
			salva(server, key, now.spesa(cents));
		}
	}

	private static void salda(MinecraftServer server, String key, Patto now, ServerPlayer p) {
		long due = now.debiti.getOrDefault(p.getUUID().toString(), 0L);
		Ownership o = RealEstateService.proprieta(server, key);
		if (due <= 0 || o == null || !EconomyService.pay(p, due, "trapani_mafia.ledger.convivenza", o.label())) {
			return;
		}
		ServerPlayer owner = server.getPlayerList().getPlayer(UUID.fromString(o.owner()));
		if (owner != null) {
			EconomyService.earn(owner, due, true, "trapani_mafia.ledger.convivenza", p.getName().getString());
			PhoneService.notify(owner, Component.literal(p.getName().getString()), "coinquilino", Component.translatable(K + "sms.parte", Money.format(due)));
		}
		salva(server, key, now.saldato(p.getUUID().toString()));
	}

	private static void passa(MinecraftServer server) {
		long clock = server.overworld().getOverworldClockTime(), day = CityCalendar.day(clock);
		double hour = CityCalendar.hour(clock);
		boolean monday = CityCalendar.weekday(day) == 0 && hour >= 8 && lunedi != day;
		for (Map.Entry<String, Patto> e : List.copyOf(PATTI.di(server).entrySet())) {
			Ownership o = RealEstateService.proprieta(server, e.getKey());
			if (o == null) {
				salva(server, e.getKey(), null);
				continue;
			}
			ServerPlayer owner = server.getPlayerList().getPlayer(UUID.fromString(o.owner()));
			for (String who : e.getValue().parti.keySet()) {
				ServerPlayer p = server.getPlayerList().getPlayer(UUID.fromString(who));
				if (p != null && owner != null && hour >= 8) { // the part of each, when both are there
					Patto now = di(server, e.getKey());
					if (now != null) {
						salda(server, e.getKey(), now, p);
					}
				}
			}
			if (monday) {
				String turn = e.getValue().turno(Math.floorDiv(day, 7L));
				Component name = turn.isEmpty() ? Component.literal(owner == null ? "—" : owner.getName().getString()) : Component.literal(e.getValue().nomi.get(turn));
				for (String who : e.getValue().parti.keySet()) {
					ServerPlayer p = server.getPlayerList().getPlayer(UUID.fromString(who));
					if (p != null) {
						PhoneService.notify(p, Component.translatable(K + "frigo"), "coinquilino", Component.translatable(K + "sms.pulizie", name));
					}
				}
				if (owner != null) {
					PhoneService.notify(owner, Component.translatable(K + "frigo"), "coinquilino", Component.translatable(K + "sms.pulizie", name));
				}
			}
		}
		if (monday) {
			lunedi = day;
		}
	}
}
