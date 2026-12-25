package it.trapanimafia.provincia;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.personaggi.Accessorio;
import it.trapanimafia.personaggi.CitizenAccessories;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.Paesani;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import it.trapanimafia.world.city.CityFeatures.Poi;
import it.trapanimafia.world.guide.Luoghi;
import it.trapanimafia.world.signals.Premises;
import it.trapanimafia.world.signals.Premises.Spot;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Util;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The council of a town, for who goes to see it sit (phase 20 [PV-32]): on the evening of a session the room of the town hall has its people at the bench, at the desks and among the public, and
 * who is there hears what the phone only writes ({@link Sedute}): who speaks for a point, who against, the vote. Nobody but the town halls whose plan has such a room; server thread.
 */
final class AulaConsiliare {
	private static final String KEY = "trapani_mafia.seduta.";
	private static final double PRIMA = 0.5, DOPO = 0.25;
	private static final int VISTA = 64, SENTE = 26;

	/** The rooms known so far; NOWHERE for the towns that have none. */
	private static final Map<String, Premises.Place> AULE = new ConcurrentHashMap<>();
	private static final Set<String> CHIESTE = ConcurrentHashMap.newKeySet();
	/** Who sits there now, seat by seat. */
	private static final Map<String, Map<Spot, UUID>> SEDUTI = new HashMap<>();
	/** How far the evening has got, for the words to be said once: the day, the points voted. */
	private static final Map<String, long[]> DETTO = new HashMap<>();

	private AulaConsiliare() {
	}

	static void register() {
		ServerTickEvents.END_LEVEL_TICK.register(level -> {
			if (level.dimension() == TrapaniWorld.LEVEL && level.getGameTime() % 40 == 23) {
				tick(level);
			}
		});
	}

	/** The room of a comune, worked out here and now. */
	static Premises.Place trova(String comune) {
		int[] at = Piazze.centro(comune);
		CityRepository.Loaded data = CityRepository.at(at[0], at[1]);
		Poi hall = data == null ? null : Luoghi.vicini(data, at[0], at[1], 2_500, k -> k == PoiKind.TOWNHALL).stream().findFirst().orElse(null);
		return hall == null ? Premises.NOWHERE : Premises.consiglio(data.data(), data.index(), hall);
	}

	private static Premises.Place aula(String comune) {
		Premises.Place a = AULE.get(comune);
		if (a == null && CHIESTE.add(comune)) {
			Util.backgroundExecutor().execute(() -> {
				Premises.Place found = Premises.NOWHERE;
				try {
					found = trova(comune);
				} catch (RuntimeException e) {
					it.trapanimafia.TrapaniMafiaMod.LOGGER.warn("Aula consiliare: {}", comune, e);
				}
				AULE.put(comune, found);
			});
		}
		return a;
	}

	private static void tick(ServerLevel city) {
		StatoProvincia s = ProvinciaServer.seen;
		long clock = city.getOverworldClockTime(), day = CityCalendar.day(clock);
		double hour = CityCalendar.hour(clock);
		Set<String> sitting = new java.util.HashSet<>();
		if (s != null && hour > Sedute.INIZIO - PRIMA && hour < 22.5) {
			for (ServerPlayer p : city.players()) {
				String town = AcquaInPaese.paese(p.getBlockX(), p.getBlockZ());
				Comuni.Profilo c = town == null ? null : Comuni.of(town);
				if (c == null || sitting.contains(town) || !Sedute.oggi(c, day)) {
					continue;
				}
				Sedute.Seduta q = s.paesi.get(town).seduta;
				if (q == null || q.giorno() != day || hour > Sedute.INIZIO + Sedute.PUNTO * (q.punti().size() + 1) + DOPO) {
					continue;
				}
				Premises.Place room = aula(town);
				if (room == null || room.posts().isEmpty()) {
					continue;
				}
				Spot bench = room.posts().get(room.posts().size() / 2);
				if (Math.hypot(p.getX() - bench.x(), p.getZ() - bench.z()) < VISTA) {
					sitting.add(town);
					siede(city, town, room, q);
					parla(city, s, c, q, bench, day, hour);
				}
			}
		}
		for (Iterator<Map.Entry<String, Map<Spot, UUID>>> i = SEDUTI.entrySet().iterator(); i.hasNext(); ) {
			Map.Entry<String, Map<Spot, UUID>> e = i.next();
			if (!sitting.contains(e.getKey())) {
				for (UUID who : e.getValue().values()) {
					CittadinoEntity npc = ResidentsFeature.director().entityOf(who);
					if (npc != null) { // the room empties when nobody looks, or the evening is over
						npc.pinnedUntil = Long.MIN_VALUE;
						CitizenAccessories.release(npc);
						npc.discard();
					}
				}
				i.remove();
			}
		}
	}

	/** How many come: three at the bench, the councillors who have come to town hall as far as there are desks, some of the public. */
	private static List<Spot> posti(Premises.Place room, Sedute.Seduta q) {
		List<Spot> out = new ArrayList<>(room.posts());
		int council = Math.min(12, Math.max(1, q.presenti() - out.size())), public_ = q.valida() ? 6 : 2;
		for (int k = 0; k < room.guests().size() && out.size() < room.posts().size() + council + public_; k++) {
			out.add(room.guests().get(k));
		}
		return out;
	}

	private static void siede(ServerLevel city, String town, Premises.Place room, Sedute.Seduta q) {
		Map<Spot, UUID> here = SEDUTI.computeIfAbsent(town, k -> new HashMap<>());
		here.values().removeIf(id -> ResidentsFeature.director().entityOf(id) == null);
		List<Resident> free = null;
		int came = 0;
		for (Spot at : posti(room, q)) {
			UUID who = here.get(at);
			CittadinoEntity e = who == null ? null : ResidentsFeature.director().entityOf(who);
			if (e == null) {
				if (city.getChunkSource().getChunkNow(at.x() >> 4, at.z() >> 4) == null || came >= 4) {
					continue; // a few at a time
				}
				if (free == null) {
					free = Paesani.neighbours(at.x(), at.z(), 2_500, r -> r.faction.isEmpty() && !r.profession().lawEnforcement() && r.identity().age() >= 24 && r.identity().age() <= 78
							&& ResidentsFeature.director().entityOf(r.id()) == null && !Volontari.inTurno(r.id()), 40);
				}
				while (e == null && !free.isEmpty()) {
					Resident r = free.removeLast();
					e = here.containsValue(r.id()) ? null : ResidentsFeature.director().materializeAt(city, r, new BlockPos(at.x(), at.y(), at.z()), 600);
				}
				if (e == null) {
					return;
				}
				here.put(at, e.residentId());
				came++;
			}
			e.pinnedUntil = Math.max(e.pinnedUntil, city.getGameTime() + 200);
			if (e.place() == null || !e.place().equals(at)) {
				e.settle(at);
			}
			if (room.posts().contains(at)) {
				CitizenAccessories.part(e, null, null, Accessorio.TACCUINO, null, null);
			}
		}
	}

	private static void parla(ServerLevel city, StatoProvincia s, Comuni.Profilo c, Sedute.Seduta q, Spot bench, long day, double hour) {
		if (hour < Sedute.INIZIO) {
			return;
		}
		long[] said = DETTO.computeIfAbsent(c.id(), k -> new long[] {-1, 0});
		if (said[0] != day) {
			said[0] = day;
			said[1] = -1;
		}
		int voted = q.valida() ? Sedute.votati(q, hour) : 0;
		if (voted <= said[1]) {
			return;
		}
		Amministrazione a = Amministrazione.di(c, s.paesi.get(c.id()));
		List<MutableComponent> words = new ArrayList<>();
		if (said[1] < 0) {
			city.playSound(null, new BlockPos(bench.x(), bench.y() + 1, bench.z()), SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.NEUTRAL, 0.9f, 1.5f);
			words.add(q.valida() ? Component.translatable(KEY + "diretta", q.presenti(), c.consiglieri()).withStyle(ChatFormatting.GOLD) : Component.translatable(KEY + "deserta", q.presenti(), c.consiglieri()).withStyle(ChatFormatting.RED));
		} else {
			Sedute.Punto t = q.punti().get(voted - 1);
			words.add(Component.translatable(KEY + (t.passa() ? "approvato" : "respinto"), t.si(), t.no(), t.astenuti()).withStyle(t.passa() ? ChatFormatting.GREEN : ChatFormatting.RED));
			applaude(c.id(), t.passa());
		}
		if (q.valida() && voted < q.punti().size()) {
			Sedute.Punto t = q.punti().get(voted);
			words.add(Component.translatable(KEY + "si_discute", Component.translatable(t.tipo().startsWith("curiosita") ? KEY + t.tipo() : KEY + "punto." + t.tipo())).withStyle(ChatFormatting.YELLOW));
			dice(words, a, t.pro(), "pro." + t.vocePro());
			dice(words, a, t.contro(), "contro." + t.voceContro());
		}
		said[1] = voted;
		for (ServerPlayer p : city.players()) {
			if (Math.hypot(p.getX() - bench.x(), p.getZ() - bench.z()) < SENTE && Math.abs(p.getY() - bench.y()) < 5) {
				words.forEach(p::sendSystemMessage);
			}
		}
	}

	private static void dice(List<MutableComponent> out, Amministrazione a, int who, String words) {
		if (who < a.consiglio().size()) {
			Amministrazione.Consigliere q = a.consiglio().get(who);
			out.add(Component.translatable(KEY + "dice", q.persona().cognome(), a.liste().get(q.lista()).nome(), Component.translatable(KEY + words)).withStyle(ChatFormatting.GRAY));
		}
	}

	/** Who sits there claps, or tells the neighbour what they think of it. */
	private static void applaude(String town, boolean passed) {
		int k = 0;
		for (UUID who : SEDUTI.getOrDefault(town, Map.of()).values()) {
			CittadinoEntity e = ResidentsFeature.director().entityOf(who);
			if (e != null && k++ % 2 == 0) {
				e.gesture(passed ? Gesto.APPLAUDE : Gesto.NZU);
			}
		}
	}
}
