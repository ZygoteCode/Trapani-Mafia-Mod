package it.trapanimafia.quotidiano.serate;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.events.chiesa.Cerimonie;
import it.trapanimafia.personaggi.Accessorio;
import it.trapanimafia.personaggi.CitizenAccessories;
import it.trapanimafia.quotidiano.Vita;
import it.trapanimafia.quotidiano.motori.Traccia;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Abito;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.sanita.Custodi;
import it.trapanimafia.vehicles.VehicleEntity;
import it.trapanimafia.vehicles.VehicleType;
import it.trapanimafia.vehicles.VehiclesFeature;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import it.trapanimafia.world.route.RouteFinder;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Util;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.phys.AABB;

import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * The cars after a wedding (phase 32 [AD-50]): the couple in the first, the guests behind, the horns all the way to the restaurant, and the street that claps. The wedding itself is that of the parish and nothing of it is touched: this begins when the
 * petals are on the ground. Server thread, but for the way they go.
 */
final class Corteo {
	/** How many cars, how far one behind the other, how fast; how far from the church they eat. */
	static final int AUTO = 4;
	static final double DISTANZA = 9.5, PASSO = 0.22;
	private static final double VICINO = 78, MIN = 160, MAX = 620;
	private static final int[] COLORI = {0, 2, 1, 3};

	private static final class Fila {
		final Cerimonie.Festa festa;
		final String chiave;
		final CompletableFuture<Traccia> via;
		final VehicleEntity[] auto = new VehicleEntity[AUTO];
		final Set<UUID> visti = new HashSet<>();
		double fatto = 6;

		Fila(Cerimonie.Festa f, String key, CompletableFuture<Traccia> way) {
			festa = f;
			chiave = key;
			via = way;
		}
	}

	private static final Map<String, Fila> FILE = new HashMap<>();
	private static final Set<String> FATTE = new HashSet<>();

	private Corteo() {
	}

	static void clear() {
		FILE.clear();
		FATTE.clear();
	}

	/** From the church to the restaurant: one that is neither next door nor across the town; null when there is none. Off the server thread. */
	static Traccia via(CityRepository.Loaded l, int x, int z) {
		int[] to = l.data().pois().stream().filter(p -> p.kind() == PoiKind.RESTAURANT).map(p -> new int[] {p.blockX(), p.blockZ()}).filter(p -> Math.hypot(p[0] - x, p[1] - z) >= MIN && Math.hypot(p[0] - x, p[1] - z) <= MAX)
				.min(Comparator.comparingDouble(p -> Math.abs(Math.hypot(p[0] - x, p[1] - z) - 300))).orElse(null);
		if (to == null) {
			return null;
		}
		List<double[]> way = RouteFinder.route(l.data(), l.index(), List.of(new int[] {x, z}, to));
		return way.size() < 2 ? null : new Traccia(way);
	}

	/** Every second: the weddings that have just ended. */
	static void secondo(ServerLevel city, long day, double hour) {
		for (Cerimonie.Festa f : Cerimonie.matrimoni(day)) {
			String key = day + "/" + f.chiesa().x() + "/" + f.chiesa().z();
			double from = f.che().fine() + 0.42;
			if (hour < from || hour > from + 0.3 || FATTE.contains(key) || city.players().stream().noneMatch(p -> Math.hypot(p.getX() - f.chiesa().x(), p.getZ() - f.chiesa().z()) < 160)) {
				continue;
			}
			int[] yard = f.chiesa().sagrato();
			CityRepository.Loaded l = CityRepository.ready(yard[0], yard[1]);
			if (l != null) {
				FATTE.add(key);
				FILE.put(key, new Fila(f, key, CompletableFuture.supplyAsync(() -> via(l, yard[0], yard[1]), Util.backgroundExecutor())));
			}
		}
		for (Fila f : FILE.values()) {
			strada(city, f);
		}
	}

	/** Every tick: on they go; a car is there only where somebody sees it. */
	static void tick(ServerLevel city) {
		for (Map.Entry<String, Fila> e : Map.copyOf(FILE).entrySet()) {
			Fila f = e.getValue();
			if (!f.via.isDone()) {
				continue;
			}
			Traccia way = f.via.isCompletedExceptionally() ? null : f.via.join();
			if (way == null || f.fatto - AUTO * DISTANZA > way.lunga()) {
				FILE.remove(e.getKey());
				for (int k = 0; k < AUTO; k++) {
					via(f, k);
				}
				continue;
			}
			if (f.auto[0] == null || !davanti(city, f.auto[0])) {
				f.fatto += PASSO;
			}
			for (int k = 0; k < AUTO; k++) {
				double s = f.fatto - k * DISTANZA;
				double[] at = way.a(Math.clamp(s, 0, way.lunga()));
				boolean seen = s >= 0 && s <= way.lunga() && city.players().stream().anyMatch(p -> Math.hypot(p.getX() - at[0], p.getZ() - at[1]) < VICINO) && city.getChunkSource().getChunkNow((int) Math.floor(at[0]) >> 4, (int) Math.floor(at[1]) >> 4) != null;
				if (!seen) {
					via(f, k);
					continue;
				}
				double y = CityTerrain.surfaceY(city, at[0], at[1]);
				VehicleEntity v = f.auto[k];
				if (v == null || v.isRemoved()) {
					v = VehiclesFeature.type(VehicleType.UTILITARIA).create(city, EntitySpawnReason.EVENT);
					if (v == null) {
						continue;
					}
					v.setTraffic(true);
					v.setColor(COLORI[k]);
					v.snapTo(at[0], y, at[1], (float) at[2], 0);
					city.addFreshEntity(v);
					f.auto[k] = v;
				}
				v.setPos(at[0], Math.abs(v.getY() - y) > 2 ? y : v.getY() + (y - v.getY()) * 0.35, at[1]);
				v.setYRot((float) at[2]);
				if (city.getGameTime() % 20 == k * 4) {
					siede(city, f, k, v);
				}
			}
		}
	}

	private static void siede(ServerLevel city, Fila f, int k, VehicleEntity v) {
		List<UUID> who = k == 0 ? f.festa.festeggiati() : f.festa.invitati();
		for (int seat = 0; seat < (k == 0 ? 2 : 1); seat++) {
			// at the wheel the groom, beside him the bride: the first of the two is she
			int n = k == 0 ? 1 - seat : k - 1;
			if (n >= who.size()) {
				continue;
			}
			UUID id = who.get(n);
			CittadinoEntity e = Custodi.tiene(city, "corteo/" + f.chiave + "/" + k + "/" + seat, 9_000, r -> r.id().equals(id), (int) Math.floor(v.getX()), v.getY(), (int) Math.floor(v.getZ()), 0, k == 0 ? seat == 0 ? Abito.SPOSO : Abito.SPOSA : null, null, null, null);
			if (e == null) {
				continue;
			}
			if (k == 0 && seat == 1) {
				CitizenAccessories.part(e, Abito.SPOSA, Accessorio.VELO_SPOSA, Accessorio.BOUQUET, null, null);
			}
			if (e.getVehicle() != v) {
				e.startRiding(v);
			}
		}
	}

	private static void via(Fila f, int k) {
		if (f.auto[k] != null) {
			f.auto[k].ejectPassengers();
			f.auto[k].discard();
			f.auto[k] = null;
			Custodi.lascia("corteo/" + f.chiave + "/" + k + "/0");
			Custodi.lascia("corteo/" + f.chiave + "/" + k + "/1");
		}
	}

	private static boolean davanti(ServerLevel city, VehicleEntity v) {
		double yaw = Math.toRadians(v.getYRot()), x = v.getX() - Math.sin(yaw) * 3.4, z = v.getZ() + Math.cos(yaw) * 3.4;
		return !city.getEntities(v, new AABB(x - 0.9, v.getY(), z - 0.9, x + 0.9, v.getY() + 1.8, z + 0.9), e -> e.getVehicle() == null && e instanceof net.minecraft.world.entity.LivingEntity).isEmpty();
	}

	/** The horns, the petals behind, and who stops to look. */
	private static void strada(ServerLevel city, Fila f) {
		VehicleEntity first = f.auto[0];
		for (int k = 0; k < AUTO; k++) {
			if (f.auto[k] != null && city.getRandom().nextInt(k == 0 ? 3 : 4) == 0) {
				city.playSound(null, f.auto[k].blockPosition(), VehiclesFeature.CLACSON, SoundSource.NEUTRAL, 1.1f, 0.85f + 0.1f * k);
			}
		}
		if (first == null) {
			return;
		}
		city.sendParticles(ParticleTypes.CHERRY_LEAVES, first.getX(), first.getY() + 1.7, first.getZ(), 5, 0.7, 0.2, 0.7, 0.02);
		for (CittadinoEntity e : city.getEntitiesOfClass(CittadinoEntity.class, first.getBoundingBox().inflate(9, 3, 9), c -> c.getVehicle() == null && c.resident() != null)) {
			if (f.visti.add(e.resident().id())) {
				e.face(first, 60);
				e.gesture(city.getRandom().nextBoolean() ? Gesto.APPLAUDE : Gesto.SALUTA);
				if (city.getRandom().nextInt(4) == 0) {
					Vita.dice(e, "corteo.dice." + city.getRandom().nextInt(6));
				}
			}
		}
		for (ServerPlayer p : city.players()) {
			if (p.distanceTo(first) < 26 && f.visti.add(p.getUUID())) {
				Vita.scrive(p, ChatFormatting.LIGHT_PURPLE, "corteo.passa");
			}
		}
	}
}
