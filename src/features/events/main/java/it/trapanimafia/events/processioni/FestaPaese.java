package it.trapanimafia.events.processioni;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.events.EventsFeature;
import it.trapanimafia.residents.sim.Paesani;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.live.OpenGround;
import it.trapanimafia.world.live.Pieces;
import it.trapanimafia.world.live.SetUps;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * The feast of the patron of each town (phase 20 [PV-25]): from the evening before the arches of lights over the streets where the vara goes by, the bandstand and the stands of calia near the
 * church, the bells in the morning, the procession ({@link Rito#paesi}) and, when it is back, the fireworks. The same for every town, and each has its own day, its patron, its way.
 */
public final class FestaPaese {
	/** How far apart the arches are, how many at most; how high the string is over the street, for a vara with its canopy to go by. */
	private static final int PASSO = 24, ARCHI = 11, ALTO = 6, LARGO = 7;
	/** The evening before, the lights go on at this hour. */
	private static final double VIGILIA = 17;

	private FestaPaese() {
	}

	public static void register() {
		SetUps.register((SetUps.Around) FestaPaese::cose);
		Paesani.register(FestaPaese::venditori);
		net.fabricmc.fabric.api.event.player.UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
			if (hand != net.minecraft.world.InteractionHand.MAIN_HAND || !(player instanceof ServerPlayer p) || !(level instanceof ServerLevel city) || city.dimension() != it.trapanimafia.world.TrapaniWorld.LEVEL
					|| !net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(city.getBlockState(hit.getBlockPos()).getBlock()).getPath().equals("banchetto_calia") || festa(p.getX(), p.getZ(), CityCalendar.day(city.getOverworldClockTime())) == null && !it.trapanimafia.events.chiesa.Rione.festa(p.getX(), p.getZ(), CityCalendar.day(city.getOverworldClockTime()))) {
				return net.minecraft.world.InteractionResult.PASS;
			}
			return calia(p);
		});
	}

	/** What a paper cone of toasted chickpeas and seeds costs. */
	private static final long CALIA = 300;

	private static net.minecraft.world.InteractionResult calia(ServerPlayer p) {
		if (!it.trapanimafia.economy.EconomyService.pay(p, CALIA, "trapani_mafia.ledger.calia", "")) {
			p.sendOverlayMessage(Component.translatable("trapani_mafia.justice.no_money"));
			return net.minecraft.world.InteractionResult.SUCCESS;
		}
		p.getInventory().placeItemBackInInventory(new net.minecraft.world.item.ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(net.minecraft.resources.Identifier.fromNamespaceAndPath("trapani_mafia", "calia_simenza"))), net.minecraft.util.Prediction.SERVER_ONLY);
		p.sendOverlayMessage(Component.translatable("trapani_mafia.event.patrono.calia", it.trapanimafia.economy.Money.format(CALIA)));
		return net.minecraft.world.InteractionResult.SUCCESS;
	}

	/** Who keeps the stands: four of the town, always the same for the same feast. */
	private static final Map<Object, List<java.util.UUID>> AI_BANCHI = new java.util.WeakHashMap<>();

	private static it.trapanimafia.residents.sim.Programme.Duty venditori(it.trapanimafia.residents.model.Resident r, long day, double hour) {
		if (hour < 9.5 || hour >= 23.8 || r.identity().age() < 20) {
			return null;
		}
		String town = Paesani.town(r.id());
		Rito rito = town == null ? null : Rito.paese(town);
		Paesani.Gente of = rito == null || !rito.on(day) ? null : Paesani.of(r.id());
		if (of == null) {
			return null;
		}
		double[] door = Percorso.paese(town).point(0, 0);
		int k = AI_BANCHI.computeIfAbsent(of, g -> of.census().residents().stream().filter(q -> q.alive && q.identity().age() >= 24 && q.identity().age() <= 72 && !q.work().hasPlace() && town.equals(Paesani.town(q.id())))
				.sorted(java.util.Comparator.comparingDouble(q -> Math.hypot(q.home().doorX() - door[0], q.home().doorZ() - door[1]))).limit(4).map(it.trapanimafia.residents.model.Resident::id).toList()).indexOf(r.id());
		BlockPos at = k < 0 ? null : SetUps.posto(SetUps.FAR + "festa/" + town + "/calia/" + k);
		return at == null ? null : new it.trapanimafia.residents.sim.Programme.Duty(it.trapanimafia.residents.model.Activity.WORK, at.getX(), at.getZ());
	}

	/** The feast that is on in a town on a day, or the evening before: null for none. */
	private static boolean accesa(Rito r, long day) {
		return r.on(day) || r.on(day + 1);
	}

	/** What stands in a square of the world for the feasts of a day; null when the map is not there yet. */
	private static List<SetUps.SetUp> cose(long day, int x0, int z0, int side) {
		List<SetUps.SetUp> out = new ArrayList<>();
		for (Rito r : Rito.paesi()) {
			if (!accesa(r, day)) {
				continue;
			}
			double[] door = Percorso.paese(r.paese.id()).point(0, 0);
			if (Math.abs(door[0] - x0 - side / 2.0) > 900 || Math.abs(door[1] - z0 - side / 2.0) > 900) {
				continue;
			}
			CityRepository.Loaded data = CityRepository.ready((int) door[0], (int) door[1]);
			if (data == null) {
				return null;
			}
			for (SetUps.SetUp s : allestimenti(r, data, day)) {
				if (s.x() >= x0 && s.x() < x0 + side && s.z() >= z0 && s.z() < z0 + side) {
					out.add(s);
				}
			}
		}
		return out;
	}

	private static final Map<String, List<SetUps.SetUp>> FATTI = new HashMap<>();
	private static Object datiDi;

	/** All that is put up for the feast of a town. */
	public static synchronized List<SetUps.SetUp> allestimenti(Rito r, CityRepository.Loaded data, long day) {
		if (datiDi != data && FATTI.size() > 8) {
			FATTI.clear();
		}
		datiDi = data;
		double from = r.on(day) ? 0 : VIGILIA;
		return FATTI.computeIfAbsent(r + (from > 0 ? "/vigilia" : ""), k -> {
			List<SetUps.SetUp> out = new ArrayList<>();
			Percorso way = Percorso.paese(r.paese.id());
			String name = SetUps.FAR + "festa/" + r.paese.id() + "/";
			for (double w = 16; w < way.length() - 20 && out.size() < ARCHI; w += PASSO) {
				double at = w;
				double[] p = way.point(at, 0);
				List<Supplier<Map<BlockPos, BlockState>>> places = new ArrayList<>();
				for (int shift = 0; shift < 10; shift++) { // a corner, a lamp post, a balcony in the way: a step further on, or the poles a little off the walls
					for (int in = 0; in < 3; in++) {
						double here = at + shift * 2;
						int narrower = in;
						places.add(() -> arco(data, way, here, narrower));
					}
				}
				out.add(new SetUps.SetUp(name + "arco/" + out.size(), (int) p[0], (int) p[1], from, 24, places.getFirst(), places.subList(1, places.size())));
			}
			double[] door = way.point(8, 0);
			out.add(vicino(name + "cassa_armonica", "cassa_armonica", door, 14, 90, from));
			for (int n = 0; n < 4; n++) {
				out.add(vicino(name + "calia/" + n, n < 2 ? "banchetto_calia" : n == 2 ? "bancarella_dolciumi" : "bancarella_giocattoli", door, 10 + n * 6, 80, r.on(day) ? 9.5 : VIGILIA));
			}
			return List.copyOf(out);
		});
	}

	/** A piece at the nearest level place round a point, not nearer than so much, wherever it fits. */
	public static SetUps.SetUp vicino(String id, String piece, double[] about, int near, int far, double from) {
		return vicino(id, piece, about, near, far, from, 24);
	}

	public static SetUps.SetUp vicino(String id, String piece, double[] about, int near, int far, double from, double to) {
		return vicino(id, (x, y, z, way) -> new Pieces().add(piece, x, y, z, way), about, near, far, from, to);
	}

	/** Some pieces that go together, from the corner they begin at and the way they look. */
	@FunctionalInterface
	public interface Insieme {
		Pieces di(int x, int y, int z, int way);
	}

	public static SetUps.SetUp vicino(String id, Insieme what, double[] about, int near, int far, double from, double to) {
		List<Supplier<Map<BlockPos, BlockState>>> places = new ArrayList<>();
		for (int r = near; r < far; r += 3) {
			for (int k = 0; k < 14; k++) {
				double a = (k + CityHash.at((int) about[0], id.hashCode(), r) % 100 / 100.0) / 14 * Math.PI * 2;
				int x = (int) Math.floor(about[0] + Math.cos(a) * r), z = (int) Math.floor(about[1] + Math.sin(a) * r);
				// its front to the middle of the feast
				int way = Math.abs(Math.cos(a)) > Math.abs(Math.sin(a)) ? Math.cos(a) > 0 ? 3 : 1 : Math.sin(a) > 0 ? 0 : 2;
				places.add(() -> {
					CityRepository.Loaded data = CityRepository.at(x, z);
					Map<BlockPos, BlockState> blocks = data != null && OpenGround.free(data.data(), data.index(), x, z, OpenGround.Where.PEOPLE) ? what.di(x, CityTerrain.streetY(x, z) + 1, z, way).blocks() : Map.of();
					return blocks.keySet().stream().allMatch(p -> OpenGround.free(data.data(), data.index(), p.getX(), p.getZ(), OpenGround.Where.PEOPLE)) ? blocks : Map.of();
				});
			}
		}
		return new SetUps.SetUp(id, (int) about[0], (int) about[1], from, to, places.getFirst(), places.subList(1, places.size()));
	}

	/**
	 * An arch over the street at a point of the way: two poles by the walls, the string between them, the wheel of lights in the middle; in a lane the string goes from wall to wall without
	 * poles. Nothing where there is no room for one.
	 *
	 * @param narrower how many steps the poles stand off the walls
	 */
	private static Map<BlockPos, BlockState> arco(CityRepository.Loaded data, Percorso way, double w, int narrower) {
		return arco(data, way.point(w, 0), way.yaw(w), narrower);
	}

	/** An arch over the street at a place, for the feast of a quarter (phase 23): where it fits, a little along the street or with its poles nearer. */
	public static SetUps.SetUp arco(String id, CityRepository.Loaded data, double[] at, double yaw, double from) {
		List<Supplier<Map<BlockPos, BlockState>>> places = new ArrayList<>();
		boolean alongX = Math.abs(Math.sin(Math.toRadians(yaw))) > 0.7;
		for (int shift : new int[] {0, 1, -1, 2, -2, 3, -3, 4, -4, 5, -5}) {
			for (int in = 0; in < 4; in++) {
				double[] p = {at[0] + (alongX ? shift : 0), at[1] + (alongX ? 0 : shift)};
				int narrower = in;
				places.add(() -> arco(data, p, yaw, narrower));
			}
		}
		return new SetUps.SetUp(id, (int) Math.floor(at[0]), (int) Math.floor(at[1]), from, 24, places.getFirst(), places.subList(1, places.size()));
	}

	private static Map<BlockPos, BlockState> arco(CityRepository.Loaded data, double[] p, double yaw, int narrower) {
		double rad = Math.toRadians(yaw);
		boolean alongX = Math.abs(Math.sin(rad)) > Math.abs(Math.cos(rad)); // the street goes east and west: the arch north and south
		int x = (int) Math.floor(p[0]), z = (int) Math.floor(p[1]), dx = alongX ? 0 : 1, dz = alongX ? 1 : 0, y = CityTerrain.streetY(x, z);
		int[] end = new int[2];
		boolean walls = true;
		for (int s = 0; s < 2; s++) {
			int sign = s == 0 ? -1 : 1, n = 0;
			while (n < LARGO && libero(data, x + dx * sign * (n + 1), z + dz * sign * (n + 1), y)) {
				n++;
			}
			end[s] = n;
			walls &= n < LARGO && CityTerrain.built(data.data(), data.index(), x + dx * sign * (n + 1), z + dz * sign * (n + 1));
		}
		boolean lane = walls && end[0] + end[1] <= 7;
		if (!lane) {
			end[0] -= narrower;
			end[1] -= narrower;
		}
		if (end[0] + end[1] < (lane ? 1 : 5) || lane && narrower > 0 || !lane && Math.min(end[0], end[1]) < 2) {
			return Map.of();
		}
		Pieces out = new Pieces();
		int first = -end[0], last = end[1], face = alongX ? 1 : 0;
		for (int n : lane ? new int[0] : new int[] {first, last}) {
			int px = x + dx * n, pz = z + dz * n, ground = CityTerrain.streetY(px, pz);
			if (!OpenGround.free(data.data(), data.index(), px, pz, OpenGround.Where.ANYWHERE)) {
				return Map.of();
			}
			for (int h = ground + 1; h <= y + ALTO + 1; h++) {
				out.add("luminaria_palo", px, h, pz, face);
			}
		}
		if (!lane) {
			first++;
			last--;
		}
		int middle = Math.floorDiv(first + last, 2);
		boolean wheel = last - first >= 2;
		if (wheel) {
			// a piece three wide begins at the end from which its cells go on: the one that comes first to the right of who looks at it
			int r = face + 1 & 3, rx = r == 1 ? 1 : r == 3 ? -1 : 0, rz = r == 2 ? 1 : r == 0 ? -1 : 0, step = rx * dx + rz * dz;
			out.add("luminaria_rosone", x + dx * (middle - step), y + ALTO + 1, z + dz * (middle - step), face);
		}
		for (int n = first; n <= last; n++) {
			if (!wheel || Math.abs(n - middle) > 1) {
				out.add("luminaria_fila", x + dx * n, y + ALTO + 1, z + dz * n, face);
			}
		}
		return out.blocks();
	}

	private static boolean libero(CityRepository.Loaded data, int x, int z, int y) {
		return !CityTerrain.built(data.data(), data.index(), x, z) && CityTerrain.land(data, x, z) && Math.abs(CityTerrain.streetY(x, z) - y) <= 1;
	}

	// ------------------------------------------------------------------ the bells and the fireworks

	/** Once a tick, from the feature: the bells of the morning and of the evening, the rockets when the vara is back in church. */
	public static void tick(ServerLevel city) {
		long now = city.getGameTime();
		if (now % 12 != 5 || city.players().isEmpty()) {
			return;
		}
		long clock = city.getOverworldClockTime(), day = CityCalendar.day(clock);
		double hour = CityCalendar.hour(clock);
		for (Rito r : Rito.paesi()) {
			if (!r.on(day)) {
				continue;
			}
			double back = r.orario.back(), out = r.orario.leaves();
			boolean bells = hour >= 8 && hour < 8.25 || hour >= out - 0.2 && hour < out, fire = hour >= back + 0.25 && hour < back + 0.6;
			if (!bells && !fire) {
				continue;
			}
			double[] door = Percorso.paese(r.paese.id()).point(0, 0);
			ServerPlayer near = city.players().stream().filter(p -> Math.hypot(p.getX() - door[0], p.getZ() - door[1]) < 700).findFirst().orElse(null);
			if (near == null) {
				continue;
			}
			if (bells && now % 24 == 5) {
				city.playSound(null, door[0], CityTerrain.streetY((int) door[0], (int) door[1]) + 14, door[1], SoundEvents.BELL_BLOCK, SoundSource.AMBIENT, 5f, 0.72f + (now / 24 % 3) * 0.11f);
			}
			if (fire) {
				if (hour < back + 0.27) {
					near.sendOverlayMessage(Component.translatable("trapani_mafia.event.patrono.fuochi", r.paese.patrono().nome()));
				}
				double a = city.getRandom().nextDouble() * Math.PI * 2, far = 70 + city.getRandom().nextDouble() * 50;
				EventsFeature.launchFireworkAt(city, (int) (door[0] + Math.cos(a) * far), (int) (door[1] + Math.sin(a) * far));
			}
		}
	}

	/** The town whose feast is on at a place now, or null. */
	public static Comuni.Profilo festa(double x, double z, long day) {
		for (Rito r : Rito.paesi()) {
			double[] door = Percorso.paese(r.paese.id()).point(0, 0);
			if (r.on(day) && Math.hypot(door[0] - x, door[1] - z) < 1_200) {
				return r.paese;
			}
		}
		return null;
	}
}
