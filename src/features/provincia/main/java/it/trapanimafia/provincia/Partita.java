package it.trapanimafia.provincia;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.events.EventsFeature;
import it.trapanimafia.events.basket.PalloneEntity;
import it.trapanimafia.personaggi.CitizenAccessories;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Abito;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.Paesani;
import it.trapanimafia.residents.sim.Programme;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.live.Campetti;
import it.trapanimafia.world.live.SetUps;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * A match of the tournament where one can see it (phase 20 [PV-28]): on the pitch of the town that plays at home, with its goals and its lines, six a side in their shirts who run after a ball,
 * the people of the town along the side, the goals when {@link Torneo} says. It is the friendly rivalry of the bell towers, nothing worse.
 */
public final class Partita {
	private static final String KEY = "trapani_mafia.torneo.";
	private static final int IN_CAMPO = 12;
	/** The pitch of each town, looked for once; empty where the map has none. */
	private static final Map<String, Optional<Campetti.Campo>> CAMPI = new HashMap<>();

	/** One that is being watched. */
	private static final class Vista {
		PalloneEntity ball;
		double x, z, toX, toZ, high;
		final Set<Integer> told = new HashSet<>();
		boolean over;
	}

	private static final Map<String, Vista> VISTE = new HashMap<>();
	private static long giorno = Long.MIN_VALUE;

	private Partita() {
	}

	static void register() {
		SetUps.register((SetUps.Around) (day, x0, z0, side) -> {
			List<SetUps.SetUp> out = new ArrayList<>();
			int turn = Torneo.turno(day);
			for (Torneo.Gara g : turn < 0 ? List.<Torneo.Gara>of() : Torneo.turno(Torneo.stagione(day), turn)) {
				int[] town = Piazze.centro(g.casa());
				if (Math.abs(town[0] - x0 - side / 2) > 3_200 || Math.abs(town[1] - z0 - side / 2) > 3_200) {
					continue;
				}
				CityRepository.Loaded data = CityRepository.ready(town[0], town[1]);
				if (data == null) {
					return null;
				}
				Campetti.Campo c = campo(g.casa(), data);
				if (c != null && c.x() >= x0 && c.x() < x0 + side && c.z() >= z0 && c.z() < z0 + side) {
					out.addAll(allestimenti(g.casa(), c));
				}
			}
			return out;
		});
		Paesani.register(Partita::pubblico);
		ServerTickEvents.END_LEVEL_TICK.register(level -> {
			if (level.dimension() == TrapaniWorld.LEVEL) {
				tick(level);
			}
		});
	}

	/** The pitch of a town: the nearest to its middle that can take two goals. */
	public static Campetti.Campo campo(String comune, CityRepository.Loaded data) {
		return CAMPI.computeIfAbsent(comune, k -> {
			int[] at = Piazze.centro(comune);
			return Optional.ofNullable(Campetti.campo(data.data(), data.index(), at[0], at[1], 3_000));
		}).orElse(null);
	}

	/** The pitch of a town, if it has been looked for already; null otherwise. */
	static Campetti.Campo noto(String comune) {
		return CAMPI.getOrDefault(comune, Optional.empty()).orElse(null);
	}

	/** The goals and the lines, a set-up for each block of a line, so that a bush does not keep the others away. */
	public static List<SetUps.SetUp> allestimenti(String comune, Campetti.Campo c) {
		Map<BlockPos, BlockState> goals = new HashMap<>(), rest = new HashMap<>();
		Campetti.blocks(c, CityTerrain::standY).forEach((at, state) -> (net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath().startsWith("porta") ? goals : rest).put(at, state));
		List<SetUps.SetUp> out = new ArrayList<>();
		String name = SetUps.FAR + "partita/" + comune + "/";
		out.add(new SetUps.SetUp(name + "porte", c.x(), c.z(), 9, 19, () -> goals));
		int n = 0;
		for (Map.Entry<BlockPos, BlockState> e : rest.entrySet()) {
			out.add(new SetUps.SetUp(name + "riga/" + n++, c.x(), c.z(), 9, 19, () -> Map.of(e.getKey(), e.getValue())));
		}
		return out;
	}

	/** Who goes and watches: one in four of those of the town who live near enough. */
	private static Programme.Duty pubblico(Resident r, long day, double hour) {
		if (hour < 15 || hour >= Torneo.FINE + 0.15 || r.identity().age() < 6) {
			return null;
		}
		String town = Paesani.town(r.id());
		Torneo.Gara g = town == null ? null : Torneo.oggi(town, day);
		Campetti.Campo c = g == null || !g.casa().equals(town) || !CAMPI.containsKey(town) ? null : CAMPI.get(town).orElse(null);
		if (c == null || Math.hypot(r.home().doorX() - c.x(), r.home().doorZ() - c.z()) > 1_900) {
			return null;
		}
		long h = CityHash.mix(r.id().getLeastSignificantBits() ^ day * 0x3A5EL);
		if (Math.floorMod(h, 100L) >= (g.derby() ? 34 : 22) || hour < 15 + Math.floorMod(h >>> 12, 60L) / 100.0) {
			return null;
		}
		int[] at = c.at((int) Math.floorMod(h >>> 20, (long) c.half()) - c.half() / 2, (Math.floorMod(h >>> 32, 4L) == 0 ? -1 : 1) * (c.wide() + 2));
		return new Programme.Duty(Activity.PASSEGGIATA, at[0], at[1]);
	}

	// ------------------------------------------------------------------ the match

	private static void tick(ServerLevel city) {
		long clock = city.getOverworldClockTime(), day = CityCalendar.day(clock), now = city.getGameTime();
		double hour = CityCalendar.hour(clock);
		boolean on = hour >= 15.2 && hour < Torneo.FINE + 0.2 && Torneo.turno(day) >= 0;
		if (day != giorno || !on) {
			if (!VISTE.isEmpty() && (day != giorno || hour >= Torneo.FINE + 0.2)) {
				VISTE.values().forEach(v -> {
					if (v.ball != null) {
						v.ball.discard();
					}
				});
				VISTE.clear();
				Volontari.soltanto("partita/", Set.of());
			}
			giorno = day;
			return;
		}
		if (now % 2 != 0) {
			return;
		}
		for (Torneo.Gara g : Torneo.turno(Torneo.stagione(day), Torneo.turno(day))) {
			Campetti.Campo c = CAMPI.getOrDefault(g.casa(), Optional.empty()).orElse(null);
			if (c == null || city.players().stream().noneMatch(p -> Math.hypot(p.getX() - c.x(), p.getZ() - c.z()) < 90)) {
				Vista gone = VISTE.get(g.casa());
				if (gone != null && gone.ball != null) {
					gone.ball.discard();
					gone.ball = null;
				}
				if (now % 40 == 0 && c != null) {
					Volontari.tiene(city, "partita/" + g.casa(), c.x(), c.z(), IN_CAMPO, false, (e, k) -> {
					});
				}
				continue;
			}
			gioca(city, g, c, VISTE.computeIfAbsent(g.casa(), k -> new Vista()), hour, now);
		}
	}

	private static void gioca(ServerLevel city, Torneo.Gara g, Campetti.Campo c, Vista v, double hour, long now) {
		boolean playing = hour >= Torneo.INIZIO && hour < Torneo.INTERVALLO || hour >= Torneo.RIPRESA && hour < Torneo.FINE;
		int half = c.half() - 1, wide = c.wide() - 1;
		if (v.ball == null || v.ball.isRemoved()) {
			v.ball = EventsFeature.PALLONE.create(city, EntitySpawnReason.EVENT);
			if (v.ball == null) {
				return;
			}
			v.x = v.toX = v.z = v.toZ = 0;
			int[] at = c.at(0, 0);
			v.ball.snapTo(at[0] + 0.5, CityTerrain.standY(at[0], at[1]), at[1] + 0.5, 0, 0);
			v.ball.calcio(true);
			city.addFreshEntity(v.ball);
		}
		// where the ball goes: from one foot to another, and into the net when it is time
		int[] score = g.punteggio(hour), soon = g.punteggio(hour + 0.03);
		boolean goalHome = soon[0] > score[0], goalAway = soon[1] > score[1];
		if (!playing) {
			v.toX = v.toZ = 0;
		} else if (goalHome || goalAway) {
			v.toX = goalHome ? half + 1 : -half - 1;
			v.toZ = 0;
		} else if (Math.hypot(v.toX - v.x, v.toZ - v.z) < 0.6 || city.getRandom().nextInt(90) == 0) {
			v.toX = (city.getRandom().nextDouble() * 1.7 - 0.85) * half;
			v.toZ = (city.getRandom().nextDouble() * 1.8 - 0.9) * wide;
			v.high = city.getRandom().nextInt(4) == 0 ? 1.8 : 0;
			city.playSound(null, v.ball.blockPosition(), SoundEvents.NOTE_BLOCK_BASEDRUM.value(), SoundSource.NEUTRAL, 0.35f, 1.5f);
		}
		double dx = v.toX - v.x, dz = v.toZ - v.z, far = Math.hypot(dx, dz), step = Math.min(far, 0.42);
		if (far > 0.01) {
			v.x += dx / far * step;
			v.z += dz / far * step;
		}
		double[] at = punto(c, v.x, v.z);
		double lift = far > 0.5 && v.high > 0 ? Math.sin(Math.min(1, far / 9) * Math.PI) * v.high : 0;
		v.ball.keep(at[0], CityTerrain.standY((int) Math.floor(at[0]), (int) Math.floor(at[1])) + lift, at[1], true);
		if (now % 20 == 0) {
			Volontari.tiene(city, "partita/" + g.casa(), c.x(), c.z(), IN_CAMPO, true, (e, k) -> schiera(c, v, e, k, playing));
		}
		dice(city, g, c, v, hour, score);
	}

	private static double[] punto(Campetti.Campo c, double along, double across) {
		int[] zero = c.at(0, 0), one = c.at(1, 0), side = c.at(0, 1);
		return new double[] {zero[0] + 0.5 + (one[0] - zero[0]) * along + (side[0] - zero[0]) * across, zero[1] + 0.5 + (one[1] - zero[1]) * along + (side[1] - zero[1]) * across};
	}

	/** Where each stands: a keeper, two behind, two in the middle, one ahead; the two nearest go for the ball, the others lean towards it. */
	private static void schiera(Campetti.Campo c, Vista v, CittadinoEntity e, int k, boolean playing) {
		boolean home = k % 2 == 0;
		int n = k / 2, way = home ? 1 : -1;
		double[][] places = {{-0.95, 0}, {-0.55, -0.5}, {-0.55, 0.5}, {-0.1, -0.6}, {-0.1, 0.6}, {0.45, 0}};
		double along = places[n][0] * c.half() * way, across = places[n][1] * c.wide() * way;
		if (playing && n > 0) {
			double pull = n == 5 || n == 3 ? 0.65 : 0.35;
			along += (v.x - along) * pull + (home ? -0.8 : 0.8);
			across += (v.z - across) * pull;
		} else if (playing) {
			across = Math.clamp(v.z, -1.4, 1.4);
		}
		double[] at = punto(c, along, across);
		e.setTarget((int) Math.floor(at[0]), (int) Math.floor(at[1]), Activity.PASSEGGIATA, 1);
		CitizenAccessories.part(e, home ? Abito.CALCIATORE_CASA : Abito.CALCIATORE_OSPITI, null, null, null, playing ? null : Gesto.MANI_DIETRO);
	}

	/** The kick-off, the goals and the whistle, to who is there. */
	private static void dice(ServerLevel city, Torneo.Gara g, Campetti.Campo c, Vista v, double hour, int[] score) {
		int goals = score[0] + score[1];
		if (v.told.isEmpty()) { // whoever comes when it has begun hears the score, not every goal again
			for (int k = 0; k <= goals; k++) {
				v.told.add(k);
			}
			manda(city, c, Component.translatable(KEY + (hour < Torneo.INIZIO ? "tra_poco" : "in_corso"), Torneo.squadra(g.casa()), score[0], score[1], Torneo.squadra(g.ospiti())).withStyle(ChatFormatting.YELLOW));
		}
		if (v.told.add(goals)) {
			int[] middle = c.at(0, 0);
			city.playSound(null, new BlockPos(middle[0], CityTerrain.standY(middle[0], middle[1]), middle[1]), SoundEvents.RAID_HORN.value(), SoundSource.NEUTRAL, 0.6f, 1.7f);
			manda(city, c, Component.translatable(KEY + "gol", Torneo.squadra(g.casa()), score[0], score[1], Torneo.squadra(g.ospiti())).withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD));
			for (CittadinoEntity e : city.getEntitiesOfClass(CittadinoEntity.class, new net.minecraft.world.phys.AABB(new BlockPos(middle[0], CityTerrain.standY(middle[0], middle[1]), middle[1])).inflate(40), q -> q.resident() != null && q.getRandom().nextInt(3) == 0)) {
				e.gesture(Gesto.APPLAUDE);
			}
			v.x = v.toX = v.z = v.toZ = 0; // back to the middle
		}
		if (!v.over && hour >= Torneo.FINE) {
			v.over = true;
			boolean won = score[0] > score[1];
			manda(city, c, Component.translatable(KEY + (score[0] == score[1] ? "fine_pari" : won ? "fine_vinta" : "fine_persa"), Torneo.squadra(g.casa()), score[0], score[1], Torneo.squadra(g.ospiti())).withStyle(ChatFormatting.GOLD));
			if (g.turno() == 6) {
				int[] middle = c.at(0, 0);
				for (int k = 0; k < 6; k++) {
					EventsFeature.launchFireworkAt(city, middle[0] + k * 5 - 12, middle[1] + k * 3 - 9);
				}
			}
		}
	}

	private static void manda(ServerLevel city, Campetti.Campo c, Component what) {
		for (ServerPlayer p : city.players()) {
			if (Math.hypot(p.getX() - c.x(), p.getZ() - c.z()) < 80) {
				p.sendSystemMessage(what);
			}
		}
	}

	/** The town a team is of, by its name in the texts. */
	static String paese(String comune) {
		return Comuni.of(comune).nome();
	}
}
