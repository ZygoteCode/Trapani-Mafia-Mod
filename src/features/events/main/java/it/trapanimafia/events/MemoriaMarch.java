package it.trapanimafia.events;

import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.personaggi.CitizenAccessories;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Abito;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Census;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.PopulationDirector;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityFeatures.Area;
import it.trapanimafia.world.geo.TrapaniGrid;
import it.trapanimafia.world.route.RouteFinder;
import com.mojang.math.Transformation;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.UUID;

/**
 * The silent march of 21 March, Giornata della memoria e dell'impegno in ricordo delle vittime innocenti delle mafie,
 * from Piazza Garibaldi to Piazza Vittorio Emanuele as in Trapani in 2025 (docs/studi/MAFIA_E_ANTIMAFIA.md): students
 * and citizens walk in a column behind a white banner, nobody speaks, a minute of silence in the square, then the
 * march breaks up. No rewards and no names read in the game: the names are in the Memoria app, with their sources.
 */
public final class MemoriaMarch {
	public static final String FROM = "Piazza Giuseppe Garibaldi";
	public static final String TO = "Piazza Vittorio Emanuele";
	static final String TAG = "trapani_mafia_memoria";
	static final int MARCHERS = 24;
	/** A real minute of silence. */
	static final int SILENCE_TICKS = 1200;
	private static final MemoriaMarch INSTANCE = new MemoriaMarch();

	private final List<UUID> marchers = new ArrayList<>();
	private List<double[]> route = List.of();
	private int next;
	private Display.TextDisplay banner;
	private boolean running;
	private long silenceUntil = Long.MIN_VALUE;
	private long startedAt;
	private long lastProgressTick;
	private int lastNext;

	private MemoriaMarch() {
	}

	public static MemoriaMarch get() {
		return INSTANCE;
	}

	public boolean running() {
		return running;
	}

	public boolean silent() {
		return running && silenceUntil != Long.MIN_VALUE;
	}

	public List<UUID> marchers() {
		return List.copyOf(marchers);
	}

	public Entity banner() {
		return banner;
	}

	/** Index of the next point of the route the head of the march walks to, and the route length in points. */
	public int progress() {
		return next;
	}

	public int routePoints() {
		return route.size();
	}

	/** The centre of a named square of the dataset, in blocks, or null. */
	public static int[] square(CityData data, String name) {
		for (Area a : data.areas()) {
			if (name.equals(data.string(a.name()))) {
				double[] c = a.shape().centroid();
				return new int[]{(int) Math.floor(c[0] / 10.0), (int) Math.floor(c[1] / 10.0)};
			}
		}
		return null;
	}

	/** Starts the march at Piazza Garibaldi; false without data, route or people. */
	public boolean start(ServerLevel level) {
		if (running) {
			return false;
		}
		CityRepository.Loaded city = CityRepository.get();
		Census census = ResidentsFeature.census();
		if (city == null || census == null) {
			return false;
		}
		int[] from = square(city.data(), FROM), to = square(city.data(), TO);
		if (from == null || to == null) {
			return false;
		}
		route = RouteFinder.route(city.data(), city.index(), List.of(from, to));
		if (route.size() < 2) {
			return false;
		}
		List<Resident> people = new ArrayList<>();
		for (Resident r : census.residents()) {
			int age = r.identity().age();
			if (r.alive && r.faction.isEmpty() && !r.profession().lawEnforcement() && age >= 11 && age <= 80
					&& ResidentsFeature.director().entityOf(r.id()) == null) {
				people.add(r);
			}
		}
		Collections.shuffle(people, new Random(level.getGameTime()));
		// students first: in 2025 more than a hundred schools walked
		people.sort((a, b) -> Boolean.compare(b.profession() == Profession.STUDENTE, a.profession() == Profession.STUDENTE));
		double[] start = route.getFirst();
		long now = level.getGameTime();
		for (Resident r : people) {
			if (marchers.size() >= MARCHERS) {
				break;
			}
			int k = marchers.size();
			BlockPos near = BlockPos.containing(start[0] - (k % 3) + 1, it.trapanimafia.world.CityTerrain.streetStandY(start[0] - (k % 3) + 1, start[1] - (k / 3) * 1.5), start[1] - (k / 3) * 1.5);
			CittadinoEntity e = ResidentsFeature.director().materializeAt(level, r, near, 30_000);
			if (e != null) {
				e.lastConversationTick = now + 30_000; // nobody chats in the march
				CitizenAccessories.part(e, Abito.CIVILE, null, null, null, null); // nor laughs, nor looks at the telephone
				marchers.add(r.id());
			}
		}
		if (marchers.size() < 6) {
			release();
			return false;
		}
		running = true;
		next = 1;
		lastNext = 1;
		startedAt = now;
		lastProgressTick = now;
		silenceUntil = Long.MIN_VALUE;
		raiseBanner(level);
		return true;
	}

	private void raiseBanner(ServerLevel level) {
		CittadinoEntity head = head();
		if (head == null) {
			return;
		}
		Display.TextDisplay d = EntityTypes.TEXT_DISPLAY.create(level, EntitySpawnReason.EVENT);
		if (d == null) {
			return;
		}
		// dark lettering on a white cloth
		d.setText(Component.translatable("trapani_mafia.event.memoria.banner").withStyle(s -> s.withColor(0x1E2328).withBold(true)));
		d.setBackgroundColor(0xE0F4F1EA);
		d.setLineWidth(160);
		d.setBillboardConstraints(Display.BillboardConstraints.VERTICAL);
		d.setTransformation(new Transformation(new Vector3f(0f, 0.55f, 0f), null, new Vector3f(0.9f, 0.9f, 0.9f), null));
		d.setViewRange(1.0f);
		d.addTag(TAG);
		d.snapTo(head.getX(), head.getY() + 2, head.getZ(), head.getYRot(), 0f);
		if (level.addFreshEntity(d)) {
			d.startRiding(head, true, false);
			banner = d;
		}
	}

	private CittadinoEntity head() {
		for (UUID id : marchers) {
			CittadinoEntity e = ResidentsFeature.director().entityOf(id);
			if (e != null && !e.isRemoved()) {
				return e;
			}
		}
		return null;
	}

	public void tick(ServerLevel level) {
		if (!running || level.getGameTime() % 10 != 3) {
			return;
		}
		long now = level.getGameTime();
		if (silenceUntil != Long.MIN_VALUE) {
			if (now >= silenceUntil) {
				for (ServerPlayer p : level.players()) {
					if (nearSquare(p)) {
						p.sendSystemMessage(Component.translatable("trapani_mafia.event.memoria.end").withStyle(ChatFormatting.GRAY));
					}
				}
				stop(level);
			}
			return;
		}
		CittadinoEntity head = head();
		if (head == null || now - startedAt > 24_000) {
			stop(level);
			return;
		}
		if (banner != null && (banner.isRemoved() || banner.getVehicle() != head)) {
			if (banner.isRemoved()) {
				banner = null;
				raiseBanner(level);
			} else {
				banner.startRiding(head, true, false);
			}
		}
		// the head walks along the route, a few points at a time
		double[] p = route.get(next);
		if (head.distanceToSqr(p[0], head.getY(), p[1]) < 3.5 * 3.5 && next < route.size() - 1) {
			next++;
			p = route.get(next);
		}
		head.setTarget((int) Math.floor(p[0]), (int) Math.floor(p[1]), Activity.PASSEGGIATA, 1);
		head.pinnedUntil = Math.max(head.pinnedUntil, now + 1200);
		if (next != lastNext) {
			lastNext = next;
			lastProgressTick = now;
		} else if (now - lastProgressTick > 400) {
			// stuck at a corner: step onto the next point of the street
			BlockPos to = PopulationDirector.walkableNear(level, BlockPos.containing(p[0], it.trapanimafia.world.CityTerrain.streetStandY(p[0], p[1]), p[1]));
			if (to != null) {
				head.snapTo(to.getX() + 0.5, to.getY(), to.getZ() + 0.5, head.getYRot(), 0f);
			}
			lastProgressTick = now;
		}
		// everyone else follows the one in front: a column, not a crowd
		Entity ahead = head;
		for (UUID id : marchers) {
			CittadinoEntity e = ResidentsFeature.director().entityOf(id);
			if (e == null || e == head) {
				continue;
			}
			e.pinnedUntil = Math.max(e.pinnedUntil, now + 1200);
			e.lastConversationTick = now + 30_000;
			if (e.distanceToSqr(ahead) > 18 * 18) {
				BlockPos behind = PopulationDirector.walkableNear(level, ahead.blockPosition());
				if (behind != null) {
					e.snapTo(behind.getX() + 0.5, behind.getY(), behind.getZ() + 0.5, ahead.getYRot(), 0f);
				}
			}
			if (now % 100 == 3 || e.following() != ahead) {
				e.follow(ahead, 0.8, 400);
			}
			ahead = e;
		}
		double[] end = route.getLast();
		if (head.distanceToSqr(end[0], head.getY(), end[1]) < 10 * 10) {
			silence(level, end);
		}
	}

	/** In the square: the column stops around the centre for a real minute of silence. */
	private void silence(ServerLevel level, double[] at) {
		silenceUntil = level.getGameTime() + SILENCE_TICKS;
		int k = 0;
		for (UUID id : marchers) {
			CittadinoEntity e = ResidentsFeature.director().entityOf(id);
			if (e == null) {
				continue;
			}
			e.stopFollowing();
			double angle = Math.toRadians(k * (360.0 / marchers.size()));
			double r = 4 + (k % 2) * 2;
			e.setTarget((int) Math.floor(at[0] + Math.cos(angle) * r), (int) Math.floor(at[1] + Math.sin(angle) * r), Activity.PASSEGGIATA, 0);
			e.pinnedUntil = Math.max(e.pinnedUntil, level.getGameTime() + SILENCE_TICKS + 200);
			k++;
		}
		for (ServerPlayer p : level.players()) {
			if (nearSquare(p)) {
				p.sendSystemMessage(Component.translatable("trapani_mafia.event.memoria.silence").withStyle(ChatFormatting.WHITE));
			}
		}
	}

	private boolean nearSquare(ServerPlayer p) {
		if (route.isEmpty()) {
			return false;
		}
		double[] end = route.getLast();
		CittadinoEntity head = head();
		return p.distanceToSqr(end[0], p.getY(), end[1]) < 96 * 96 || (head != null && p.distanceToSqr(head) < 96 * 96);
	}

	public void stop(ServerLevel level) {
		if (banner != null) {
			banner.discard();
			banner = null;
		}
		release();
		running = false;
		silenceUntil = Long.MIN_VALUE;
		route = List.of();
	}

	private void release() {
		for (UUID id : marchers) {
			CittadinoEntity e = ResidentsFeature.director().entityOf(id);
			if (e != null) {
				e.stopFollowing();
				e.pinnedUntil = Long.MIN_VALUE;
				CitizenAccessories.release(e);
				e.lastConversationTick = Long.MIN_VALUE;
			}
		}
		marchers.clear();
	}
}
