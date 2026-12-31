package it.trapanimafia.justice;

import it.trapanimafia.core.ModLang;
import it.trapanimafia.core.Riparo;
import it.trapanimafia.core.TrapaniConfig;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.world.CityLocator;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.RoadWalk;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.city.CityFeatures;
import it.trapanimafia.world.gen.Cancelli;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * The last stretch to the prison, on foot (phase 16 [NC-79]): the van of the penitentiary police stops along the street of the Casa circondariale, and who was sentenced walks the last fifty blocks to its
 * gate with two officers, one ahead who waits for them, one behind. There is no running away and nobody is pushed: who strays is called back, and after a few seconds is beside the officers again; who
 * stands still is waited for; after a minute and a half one is at the gate anyhow. Then the registration office (Custody). Server thread.
 */
public final class Traduzione {
	/** How far from the gate the van stops, how near to it the walk is over, how far from the way one may go: in blocks. */
	static final double LONTANO = 48, ARRIVO = 3.5, STACCA = 8;
	/** How long it may last, and how long one may stray before being beside the officers again: in ticks. */
	static final int LIMITE = 1800, RICHIAMO = 100;
	/** How far round the prison its gates are looked for, in blocks. */
	private static final int RECINTO = 170;

	/** The way: where the van stands and which way it faces, then the points one walks through, the gate last. */
	public record Via(CityFeatures.Road road, double x, double z, double hx, double hz, float yaw, List<double[]> punti) {
		/** How far a place is from the way, and how much of the way is left from there: {blocks, blocks}. */
		double[] da(double px, double pz) {
			double best = Double.MAX_VALUE, left = 0, walked = 0, whole = 0;
			for (int k = 1; k < punti.size(); k++) {
				double[] a = punti.get(k - 1), b = punti.get(k);
				double dx = b[0] - a[0], dz = b[1] - a[1], len = Math.hypot(dx, dz);
				double t = len < 1e-6 ? 0 : Math.clamp(((px - a[0]) * dx + (pz - a[1]) * dz) / (len * len), 0.0, 1.0);
				double d = Math.hypot(px - a[0] - t * dx, pz - a[1] - t * dz);
				if (d < best) {
					best = d;
					walked = whole + t * len;
				}
				whole += len;
			}
			left = whole - walked;
			return new double[] {best, left};
		}
	}

	/** The van that brings them: a feature that comes after this one has it. */
	public interface Furgone {
		/** Keeps it there, with its doors open or shut; asked again twice a second. */
		void tieni(ServerLevel city, UUID who, Via via, boolean open);

		/** Off it goes along the street. */
		void parte(UUID who);
	}

	public static volatile Furgone furgone;

	private static final class Cammino {
		final Via via;
		final BlockPos door;
		final UUID ahead, behind;
		final long since;
		/** The point the first officer walks to. */
		int next = 1;
		long strayed = -1;
		boolean gone;

		Cammino(Via via, BlockPos door, UUID ahead, UUID behind, long since) {
			this.via = via;
			this.door = door;
			this.ahead = ahead;
			this.behind = behind;
			this.since = since;
		}
	}

	private static final Map<UUID, Cammino> CAMMINI = new HashMap<>();

	private Traduzione() {
	}

	static void register() {
		Riparo.server(server -> {
			if (server.getTickCount() % 10 == 4 && !CAMMINI.isEmpty()) {
				tick(server);
			}
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(s -> CAMMINI.clear());
	}

	/** Whether somebody is on their way to the gate now. */
	static boolean inCammino(UUID player) {
		return CAMMINI.containsKey(player);
	}

	/** The way to a place that has walls round it: to the nearest of its gates that opens on a street one can walk along; without any, to its door. Pure. */
	static Via verso(CityRepository.Loaded city, int x, int z) {
		for (Cancelli.Punto g : Cancelli.vicini(x, z, RECINTO)) {
			Via via = via(city, (int) Math.floor(g.x()), (int) Math.floor(g.z()), 16);
			if (via != null) {
				return via;
			}
		}
		int[] door = Places.door(x, z);
		return via(city, door[0], door[1], 70);
	}

	/** The last stretch of street before a gate: along the pavement, or along the edge of the street where there is none; null when one cannot walk there. Pure. */
	static Via via(CityRepository.Loaded city, int gx, int gz, int far) {
		CityLocator.StreetHit hit = CityLocator.nearestStreet(city, gx, gz, far);
		CityFeatures.Road road = hit == null ? null : hit.road();
		double[] at = road == null ? null : RoadWalk.park(road, gx, gz);
		if (at == null || hit.distance() > far) {
			return null;
		}
		double hx = at[3], hz = at[4], half = Math.max(2.2, road.widthDm() / 20.0), off = Math.sqrt(PatrolDirector.nearest(road.line(), at[0], at[1])[0]);
		for (int way : new int[] {-1, 1}) {
			// the gate is on the right of (hx, hz): the van before it looks that way, the one that had to stop past it looks back
			double[] van = RoadWalk.along(road, at[0], at[1], way * hx, way * hz, LONTANO + 4);
			double yaw = van[2] + 180, vx = -Math.sin(Math.toRadians(yaw)), vz = Math.cos(Math.toRadians(yaw));
			for (double side : new double[] {half + 1.4, half - 0.8}) {
				double sx = at[0] - hz * (side - off), sz = at[1] + hx * (side - off);
				List<double[]> points = new ArrayList<>();
				for (double d = LONTANO; d >= 0; d -= 4) {
					double[] p = RoadWalk.along(road, sx, sz, way * hx, way * hz, d);
					points.add(new double[] {p[0], p[1]});
				}
				points.add(new double[] {gx + 0.5, gz + 0.5});
				if (walkable(city, points)) {
					return new Via(road, van[0], van[1], vx, vz, (float) yaw, List.copyOf(points));
				}
			}
		}
		return null;
	}

	/** Whether one can walk through the points: no building, no water, no step higher than one block. */
	private static boolean walkable(CityRepository.Loaded city, List<double[]> points) {
		int last = Integer.MIN_VALUE;
		for (int k = 1; k < points.size(); k++) {
			double[] a = points.get(k - 1), b = points.get(k);
			int steps = (int) Math.ceil(Math.hypot(b[0] - a[0], b[1] - a[1]));
			for (int s = 0; s <= steps; s++) {
				double t = steps == 0 ? 0 : s / (double) steps;
				int x = (int) Math.floor(a[0] + (b[0] - a[0]) * t), z = (int) Math.floor(a[1] + (b[1] - a[1]) * t), y = CityTerrain.standY(x, z);
				boolean door = k == points.size() - 1 && s >= steps - 1;
				if (!CityTerrain.land(city.data(), x, z) || !door && CityTerrain.built(city.data(), city.index(), x, z) || last != Integer.MIN_VALUE && Math.abs(y - last) > 1) {
					return false;
				}
				last = y;
			}
		}
		return true;
	}

	/** Asks for the street the walk to a place would begin in, before there is need of it. */
	static void prepara(ServerLevel city, int px, int pz) {
		CityRepository.Loaded data = CityRepository.get();
		Via via = data == null ? null : verso(data, px, pz);
		if (via != null) {
			it.trapanimafia.world.Arrivo.prepara(city, via.punti.getFirst()[0], via.punti.getFirst()[1]);
		}
	}

	/** Begins the walk to a place, then its door; false when there is no way to walk, or no officer free: then one is at the door at once. */
	static boolean inizia(ServerPlayer p, ServerLevel city, int px, int pz, BlockPos door) {
		CityRepository.Loaded data = CityRepository.get();
		var director = ResidentsFeature.director();
		if (!TrapaniConfig.get().justice.escortOnFoot || data == null || director == null) {
			return false;
		}
		Via via = verso(data, px, pz);
		if (via == null) {
			return false;
		}
		double[] first = via.punti.getFirst(), second = via.punti.get(1);
		int x = (int) Math.floor(first[0]), z = (int) Math.floor(first[1]);
		for (int dx = -1; dx <= 1; dx++) {
			for (int dz = -1; dz <= 1; dz++) {
				city.getChunk((x >> 4) + dx, (z >> 4) + dz);
			}
		}
		List<CittadinoEntity> two = new ArrayList<>();
		for (UUID id : officers()) {
			Resident r = ResidentsFeature.resident(id);
			if (r == null || !r.alive || Pursuit.busy(id) || CAMMINI.values().stream().anyMatch(c -> c.ahead.equals(id) || c.behind.equals(id))) {
				continue;
			}
			double[] where = two.isEmpty() ? second : first;
			CittadinoEntity e = director.materializeAt(city, r, BlockPos.containing(where[0], CityTerrain.standY(where[0], where[1]), where[1]), LIMITE);
			if (e != null) {
				two.add(e);
			}
			if (two.size() == 2) {
				break;
			}
		}
		if (two.size() < 2) {
			two.forEach(e -> e.pinnedUntil = Long.MIN_VALUE);
			return false;
		}
		p.stopRiding();
		float yaw = (float) Math.toDegrees(Math.atan2(-(second[0] - first[0]), second[1] - first[1]));
		p.teleportTo(city, first[0], CityTerrain.standY(first[0], first[1]), first[1], Set.of(), yaw, 0f, true);
		CAMMINI.put(p.getUUID(), new Cammino(via, door, two.getFirst().residentId(), two.getLast().residentId(), city.getGameTime()));
		p.sendSystemMessage(Component.translatable("trapani_mafia.traduzione.inizio").withStyle(ChatFormatting.GRAY));
		dice(two.getFirst(), "trapani_mafia.traduzione.insieme");
		if (furgone != null) {
			furgone.tieni(city, p.getUUID(), via, true);
		}
		return true;
	}

	/** Who can walk with them: the penitentiary police first, then the other police of the city. */
	private static List<UUID> officers() {
		List<UUID> out = new ArrayList<>(Ruoli.with("penitenziaria"));
		var census = ResidentsFeature.census();
		if (census != null) {
			census.residents().stream().filter(r -> r.alive && r.profession().patrols() && !out.contains(r.id())).limit(8).map(Resident::id).forEach(out::add);
		}
		return out;
	}

	private static void tick(MinecraftServer server) {
		ServerLevel city = TrapaniWorld.level(server);
		var director = ResidentsFeature.director();
		if (city == null || director == null) {
			return;
		}
		long now = city.getGameTime();
		for (Iterator<Map.Entry<UUID, Cammino>> it = CAMMINI.entrySet().iterator(); it.hasNext(); ) {
			var entry = it.next();
			Cammino c = entry.getValue();
			ServerPlayer p = server.getPlayerList().getPlayer(entry.getKey());
			CittadinoEntity ahead = director.entityOf(c.ahead), behind = director.entityOf(c.behind);
			boolean over = p == null || p.level() != city || !JusticeFeature.data(p).detained();
			double[] at = over ? null : c.via.da(p.getX(), p.getZ());
			if (over || at[1] < ARRIVO && at[0] < STACCA || now - c.since > LIMITE || ahead == null && behind == null) {
				it.remove();
				for (CittadinoEntity e : new CittadinoEntity[] {ahead, behind}) {
					if (e != null) {
						e.stopFollowing();
						e.pinnedUntil = now + 100;
						double[] gate = c.via.punti.getLast();
						e.setTarget((int) Math.floor(gate[0]), (int) Math.floor(gate[1]), Activity.WORK, 1);
					}
				}
				if (furgone != null && !c.gone) {
					furgone.parte(entry.getKey());
				}
				if (!over) {
					Custody.matricola(p, city, c.door);
				}
				continue;
			}
			if (p.isPassenger()) {
				p.stopRiding();
			}
			// the van waits until one has walked off, then goes
			if (furgone != null && !c.gone) {
				double walked = LONTANO - at[1];
				if (walked > 14 || now - c.since > 500) {
					c.gone = true;
					furgone.parte(entry.getKey());
				} else {
					furgone.tieni(city, entry.getKey(), c.via, walked < 7);
				}
			}
			if (ahead != null) {
				ahead.pinnedUntil = Math.max(ahead.pinnedUntil, now + 200);
				double[] to = c.via.punti.get(c.next);
				boolean waits = ahead.distanceTo(p) > 6;
				if (!waits && c.next < c.via.punti.size() - 1 && Math.hypot(ahead.getX() - to[0], ahead.getZ() - to[1]) < 2.2) {
					to = c.via.punti.get(++c.next);
				}
				if (waits) {
					ahead.setTarget(ahead.getBlockX(), ahead.getBlockZ(), Activity.WORK, 0);
					ahead.face(p, 20);
				} else {
					ahead.setTarget((int) Math.floor(to[0]), (int) Math.floor(to[1]), Activity.WORK, 0);
				}
			}
			if (behind != null) {
				behind.pinnedUntil = Math.max(behind.pinnedUntil, now + 200);
				behind.follow(p, 1.0, 60);
			}
			// no running away, and nobody is pushed: called back, then beside them again
			if (at[0] > STACCA) {
				if (c.strayed < 0) {
					c.strayed = now;
					CittadinoEntity who = behind != null ? behind : ahead;
					dice(who, "trapani_mafia.traduzione.di_qua");
				}
				if (now - c.strayed > RICHIAMO) {
					c.strayed = -1;
					double[] back = c.via.punti.get(Math.max(0, c.next - 1));
					p.teleportTo(city, back[0], CityTerrain.standY(back[0], back[1]), back[1], Set.of(), p.getYRot(), 0f, true);
					p.sendOverlayMessage(Component.translatable("trapani_mafia.traduzione.ripreso").withStyle(ChatFormatting.GRAY));
				}
			} else {
				c.strayed = -1;
				if (now % 40 < 10) {
					p.sendOverlayMessage(Component.translatable("trapani_mafia.traduzione.metri", Math.max(1, (int) Math.round(at[1]))).withStyle(ChatFormatting.GRAY));
				}
			}
		}
	}

	private static void dice(CittadinoEntity c, String key) {
		if (c == null) {
			return;
		}
		String it = ModLang.text("it_it", key), en = ModLang.text("en_us", key), scn = ModLang.text("scn_it", key);
		c.say(switch (TrapaniConfig.get().dialogue.language) {
			case "it" -> it;
			case "en" -> en;
			default -> scn;
		}, it, en, 100);
	}
}
