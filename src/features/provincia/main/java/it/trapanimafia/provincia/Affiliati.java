package it.trapanimafia.provincia;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.TrapaniCommands;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.dialogue.Dialogue;
import it.trapanimafia.factions.Faction;
import it.trapanimafia.factions.FactionsFeature;
import it.trapanimafia.factions.Profile;
import it.trapanimafia.justice.Caserme;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.Paesani;
import it.trapanimafia.residents.sim.Programme;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import it.trapanimafia.world.city.CityFeatures.Poi;
import it.trapanimafia.world.gen.CityHash;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Some of the people of the towns belong to one of the four imaginary groups (phase 12): who, is worked out from the person alone, over the whole province, so that no town has more of one than of another
 * and none is ever paired with any; no list, no map and no page says so. In the late afternoon, now and then, one of them goes round the shops "to say hello". Whoever is there sees what the shopkeeper
 * answers, and can tell it at the nearest station: it is the only thing one can do about it.
 */
public final class Affiliati {
	private static final String K = "trapani_mafia.affiliati.";
	/** One in so many of the grown-ups who could. */
	static final int UNO_SU = 240;
	static final double DALLE = 17.2, ALLE = 18.6;
	private static final Set<PoiKind> BOTTEGHE = Set.of(PoiKind.BAKERY, PoiKind.PASTRY, PoiKind.FISHMONGER, PoiKind.BUTCHER, PoiKind.GREENGROCER, PoiKind.BAR, PoiKind.CAFE, PoiKind.HARDWARE, PoiKind.CLOTHES);
	private static final Map<UUID, int[]> GIRO = new ConcurrentHashMap<>();
	private static final int[] NIENTE = new int[0];
	/** Who has been seen today by whom; what somebody has seen and not told yet: {comune, day}. */
	private static final Set<String> VISTE = new HashSet<>();
	private static final Map<UUID, Vista> DA_DIRE = new HashMap<>();
	/** What is about to be answered. */
	private static final java.util.List<Risposta> RISPOSTE = new java.util.ArrayList<>();

	private record Risposta(long quando, CittadinoEntity chi, UUID a, String topic) {
	}

	private record Vista(String comune, long day, int x, int z, boolean parte) {
	}

	private Affiliati() {
	}

	static void register() {
		Paesani.affiliato = r -> {
			Faction f = di(r);
			return f == null ? "" : f.id();
		};
		Paesani.register(Affiliati::giro);
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			ServerLevel city = server.getLevel(TrapaniWorld.LEVEL);
			if (city != null && server.getTickCount() % 20 == 11) {
				tick(city);
			}
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			GIRO.clear();
			VISTE.clear();
			DA_DIRE.clear();
			RISPOSTE.clear();
		});
		TrapaniCommands.contribute((root, context) -> root.then(net.minecraft.commands.Commands.literal("racconto_visita").executes(c -> racconta(c.getSource().getPlayerOrException()))));
	}

	/** The group of somebody, or null: from who they are and from nothing else. Pure. */
	public static Faction di(Resident r) {
		int age = r.identity().age();
		if (age < 26 || age > 66 || r.profession().lawEnforcement() || r.profession() == Profession.PRETE || r.profession() == Profession.MEDICO || r.profession() == Profession.INSEGNANTE) {
			return null;
		}
		long h = CityHash.mix(r.id().getMostSignificantBits() * 31 ^ r.id().getLeastSignificantBits() ^ 0xAFF1L);
		return Math.floorMod(h, (long) UNO_SU) != 0 ? null : Faction.values()[(int) Math.floorMod(h >>> 24, (long) Faction.values().length)];
	}

	/** Now and then, in the late afternoon, one of them goes to a shop of the town. */
	private static Programme.Duty giro(Resident r, long day, double hour) {
		if (r.faction.isEmpty() || hour < DALLE || hour >= ALLE || r.home() == null || CityCalendar.weekday(day) >= 5) {
			return null;
		}
		if (Math.floorMod(CityHash.mix(r.id().getLeastSignificantBits() ^ day * 0x9E37L), 3L) != 0) {
			return null;
		}
		int[] shop = GIRO.computeIfAbsent(r.id(), id -> bottega(r, day));
		return shop.length == 0 ? null : new Programme.Duty(Activity.PASSEGGIATA, shop[0], shop[1]);
	}

	private static int[] bottega(Resident r, long day) {
		CityRepository.Loaded data = CityRepository.at(r.home().doorX(), r.home().doorZ());
		if (data == null) {
			return NIENTE;
		}
		int[] best = NIENTE;
		double least = 900;
		for (Poi p : data.data().pois()) {
			if (BOTTEGHE.contains(p.kind())) {
				double d = Math.hypot(p.blockX() - r.home().doorX(), p.blockZ() - r.home().doorZ()) * (0.6 + Math.floorMod(CityHash.mix(p.osmRef() ^ day), 100L) / 125.0);
				if (d < least) {
					least = d;
					best = new int[] {p.blockX(), p.blockZ()};
				}
			}
		}
		return best;
	}

	private static void tick(ServerLevel city) {
		long clock = city.getOverworldClockTime(), day = CityCalendar.day(clock);
		double hour = CityCalendar.hour(clock);
		if (hour < DALLE - 1 && !GIRO.isEmpty()) {
			GIRO.clear();
			VISTE.clear();
		}
		RISPOSTE.removeIf(q -> {
			if (city.getGameTime() < q.quando) {
				return false;
			}
			if (q.chi.isAlive() && q.chi.resident() != null && city.getServer().getPlayerList().getPlayer(q.a) instanceof ServerPlayer p) {
				Dialogue.say(q.chi, q.chi.resident(), p, q.topic, null);
			}
			return true;
		});
		for (ServerPlayer p : city.players()) {
			Vista v = DA_DIRE.get(p.getUUID());
			if (v != null) {
				if (day > v.day + 1) {
					DA_DIRE.remove(p.getUUID());
				} else if (v.parte && Math.hypot(p.getX() - v.x, p.getZ() - v.z) < 14) {
					DA_DIRE.remove(p.getUUID());
					Anticorpi.denuncia(city.getServer(), v.comune);
					FactionsFeature.setProfile(p, FactionsFeature.profile(p).withReputation(Profile.CITY, 1).withReputation(Profile.JUSTICE, 2));
					p.sendSystemMessage(Component.translatable(K + "detto", Comuni.of(v.comune).nome()).withStyle(ChatFormatting.GREEN));
				}
			}
			if (hour < DALLE || hour >= ALLE + 0.3 || p.isSpectator()) {
				continue;
			}
			for (CittadinoEntity who : city.getEntitiesOfClass(CittadinoEntity.class, p.getBoundingBox().inflate(13), e -> e.resident() != null && !e.resident().faction.isEmpty() && !e.speaking())) {
				int[] shop = GIRO.get(who.resident().id());
				String town = shop == null || shop.length == 0 ? null : Paesani.town(who.resident().id());
				if (town == null || Math.hypot(who.getX() - shop[0], who.getZ() - shop[1]) > 7 || !VISTE.add(who.resident().id() + "@" + day)) {
					continue;
				}
				scena(city, p, who, town, day);
				break;
			}
		}
	}

	/** What one sees: the visit, and what whoever keeps the shop, or stands there, answers. */
	private static void scena(ServerLevel city, ServerPlayer p, CittadinoEntity who, String town, long day) {
		StatoProvincia s = ProvinciaServer.today(city.getServer());
		Comuni.Profilo c = Comuni.of(town);
		boolean free = Anticorpi.liberi(s, c) * 700 >= c.abitanti() || Math.floorMod(CityHash.mix(who.resident().id().getLeastSignificantBits() ^ day), 3L) == 0;
		CittadinoEntity other = null;
		for (CittadinoEntity e : city.getEntitiesOfClass(CittadinoEntity.class, who.getBoundingBox().inflate(9), e -> e != who && e.resident() != null && e.resident().faction.isEmpty() && e.resident().identity().age() >= 20)) {
			if (other == null || e.distanceToSqr(who) < other.distanceToSqr(who)) {
				other = e;
			}
		}
		Dialogue.say(who, who.resident(), p, "visita_paese", null);
		if (other != null) {
			who.face(other, 100);
			other.face(who, 120);
			RISPOSTE.add(new Risposta(city.getGameTime() + 70, other, p.getUUID(), free ? "visita_no" : "visita_scanto"));
		}
		int[] station = Caserme.vicina(p.getX(), p.getZ());
		if (station != null) {
			DA_DIRE.put(p.getUUID(), new Vista(town, day, station[0], station[1], false));
			p.sendSystemMessage(Component.translatable(K + "visto").append(" ").append(Component.translatable(K + "racconta").withStyle(q -> q.withColor(ChatFormatting.AQUA).withUnderlined(true)
					.withClickEvent(new ClickEvent.RunCommand("/trapani racconto_visita")))));
		}
	}

	private static int racconta(ServerPlayer p) {
		Vista v = DA_DIRE.get(p.getUUID());
		if (v == null) {
			p.sendSystemMessage(Component.translatable(K + "niente").withStyle(ChatFormatting.GRAY));
			return 0;
		}
		DA_DIRE.put(p.getUUID(), new Vista(v.comune, v.day, v.x, v.z, true));
		Pagine.portami(p, Component.literal(Caserme.nome(v.x, v.z)), v.x, v.z);
		p.sendSystemMessage(Component.translatable(K + "vai").withStyle(ChatFormatting.YELLOW));
		return 1;
	}
}
