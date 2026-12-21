package it.trapanimafia.vehicles;

import it.trapanimafia.arredi.ArrediInterni;
import it.trapanimafia.arredi.MultiArredoBlock;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.TrapaniSounds;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.economy.Money;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.gen.CityHash;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.block.Block;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * The bikes of the seafront (phase 19 [UL-25]). Along the cycle and footpath of the Lungomare Dante Alighieri, inside the parapet on the pavement of red
 * tiles, stand the four stations of «Bici di Mare» ({@link BiciNoleggio}): the teal totem (made in the Blockbench MCP) and three bikes in a row by the kerb.
 * A click on a bike unlocks it with the phone: the unlock and the minutes of the game are paid when it is left at a station, never more than the ceiling
 * of the day; a bike left elsewhere is fetched by the firm, which charges the fetching. Early in the morning and late in the afternoon the people of the
 * town ride the path on their bikes, ringing the bell at whoever stands in the way; a few do it at the other hours of the day. The bell of the
 * player is the horn key.
 */
public final class Bici {
	public static final SoundEvent CAMPANELLO = TrapaniSounds.register("campanello_bici");
	static final int NEAR = 64, FAR = 110, FETCH_TICKS = 1500;
	static final double RIDE = 0.2, SLOW = 0.07;

	/** A rental under way: who, which bike, since when, since when it stands without its rider away from a station. */
	private static final class Noleggio {
		final UUID player;
		final VehicleEntity bike;
		final long from;
		long left = -1;

		Noleggio(UUID player, VehicleEntity bike, long from) {
			this.player = player;
			this.bike = bike;
			this.from = from;
		}
	}

	/** A cyclist of the town: the bike, the piece of the path, how far along it, which way, when the bell last rang. */
	private static final class Ciclista {
		final VehicleEntity bike;
		final int piece;
		double s;
		final int dir;
		long rang = Long.MIN_VALUE / 2;

		Ciclista(VehicleEntity bike, int piece, double s, int dir) {
			this.bike = bike;
			this.piece = piece;
			this.s = s;
			this.dir = dir;
		}
	}

	private static final Map<UUID, Noleggio> RENTALS = new ConcurrentHashMap<>();
	private static final Map<UUID, long[]> SPENT = new HashMap<>();
	private static final Map<Integer, List<VehicleEntity>> RACKS = new HashMap<>();
	private static final List<Ciclista> RIDERS = new CopyOnWriteArrayList<>();
	private static final List<Integer> TOTEMS = new ArrayList<>();

	private Bici() {
	}

	static void register() {
		ServerTickEvents.END_LEVEL_TICK.register(level -> {
			if (level.dimension() == TrapaniWorld.LEVEL) {
				ride(level);
				if (level.getGameTime() % 20 == 11) {
					tick(level);
				}
			}
		});
		UseEntityCallback.EVENT.register((player, level, hand, entity, hit) -> hand == InteractionHand.MAIN_HAND && player instanceof ServerPlayer p && entity instanceof VehicleEntity v
				&& v.kind() == VehicleType.BICI && v.isParked() && rack(v) >= 0 ? rent(p, v) : InteractionResult.PASS);
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
			Noleggio n = RENTALS.get(handler.player.getUUID());
			if (n != null) {
				close(handler.player, n, true);
			}
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			RENTALS.clear();
			RACKS.clear();
			RIDERS.clear();
			TOTEMS.clear();
			Ciclabile.forget();
		});
	}

	// ------------------------------------------------------------------ the path and its stations

	/** The station whose row a bike stands in, or -1. */
	private static int rack(VehicleEntity v) {
		for (Map.Entry<Integer, List<VehicleEntity>> e : RACKS.entrySet()) {
			if (e.getValue().contains(v)) {
				return e.getKey();
			}
		}
		return -1;
	}

	/** Where the k-th bike of a station stands: along the path, by the kerb, heading as the path. */
	private static double[] slot(double[] s, int k) {
		return new double[] {s[0] + s[2] * (1.6 + 1.5 * k) + s[4] * 0.45, s[1] + s[3] * (1.6 + 1.5 * k) + s[5] * 0.45};
	}

	// ------------------------------------------------------------------ the course of things

	private static void tick(ServerLevel city) {
		CityRepository.Loaded loaded = CityRepository.get();
		if (loaded == null) {
			return;
		}
		Ciclabile.paths(loaded);
		List<double[]> stations = Ciclabile.stations();
		long now = city.getGameTime();
		for (int k = 0; k < stations.size(); k++) {
			double[] s = stations.get(k);
			boolean near = city.getNearestPlayer(s[0], 65, s[1], NEAR, false) != null;
			List<VehicleEntity> row = RACKS.computeIfAbsent(k, n -> new ArrayList<>());
			row.removeIf(VehicleEntity::isRemoved);
			if (near) {
				totem(city, k, s);
				while (row.size() < BiciNoleggio.BIKES && city.getChunkSource().getChunkNow((int) Math.floor(s[0]) >> 4, (int) Math.floor(s[1]) >> 4) != null) {
					VehicleEntity bike = park(city, slot(s, row.size()), s, 0);
					if (bike == null) {
						break;
					}
					row.add(bike);
				}
			} else if (city.getNearestPlayer(s[0], 65, s[1], FAR, false) == null) {
				row.forEach(VehicleEntity::discard);
				row.clear();
			}
		}
		for (Noleggio n : List.copyOf(RENTALS.values())) {
			ServerPlayer p = city.getServer().getPlayerList().getPlayer(n.player);
			if (p == null || n.bike.isRemoved()) {
				RENTALS.remove(n.player);
				continue;
			}
			if (n.bike.hasPassenger(p)) {
				n.left = -1;
				continue;
			}
			if (BiciNoleggio.atStation(Ciclabile.points(), n.bike.getX(), n.bike.getZ())) {
				close(p, n, false);
				continue;
			}
			if (n.left < 0) {
				n.left = now;
				p.sendOverlayMessage(Component.translatable("trapani_mafia.bici.lasciata"));
			} else if (now - n.left > FETCH_TICKS || p.distanceTo(n.bike) > FAR) {
				close(p, n, true);
			}
		}
		cyclists(city, now);
	}

	/** The totem of a station, once, on the pavement by the kerb a little before the bikes. */
	private static void totem(ServerLevel city, int k, double[] s) {
		if (TOTEMS.contains(k)) {
			return;
		}
		Block block = ArrediInterni.all().get("stazione_bici");
		if (!(block instanceof MultiArredoBlock totem)) {
			return;
		}
		double sx = s[4], sz = s[5];
		for (double along = 0.4; along >= -1.6; along -= 0.5) {
			for (double out = 0.45; out <= 0.95; out += 0.25) {
				int x = (int) Math.floor(s[0] + s[2] * along + sx * out), z = (int) Math.floor(s[1] + s[3] * along + sz * out);
				if (city.getChunkSource().getChunkNow(x >> 4, z >> 4) == null) {
					return;
				}
				BlockPos cell = new BlockPos(x, CityTerrain.standY(x, z) + 1, z);
				String below = BuiltInRegistries.BLOCK.getKey(city.getBlockState(cell.below()).getBlock()).getPath();
				if (below.contains("asfalto") || below.contains("strada") || below.contains("cordolo") || !city.getBlockState(cell).isAir() || !city.getBlockState(cell.above()).isAir()
						|| !city.getBlockState(cell.below()).isFaceSturdy(city, cell.below(), Direction.UP)) {
					continue;
				}
				Direction facing = Direction.getApproximateNearest(-sx, 0, -sz);
				totem.placeWhole(city, cell, facing.getAxis().isHorizontal() ? facing : Direction.NORTH, Block.UPDATE_ALL);
				TOTEMS.add(k);
				return;
			}
		}
		TOTEMS.add(k);
	}

	/** A bike standing at a station, locked until somebody unlocks it. */
	private static VehicleEntity park(ServerLevel city, double[] at, double[] s, int colour) {
		VehicleEntity v = VehiclesFeature.type(VehicleType.BICI).create(city, EntitySpawnReason.EVENT);
		if (v == null) {
			return null;
		}
		float yaw = (float) Math.toDegrees(Math.atan2(-s[2], s[3]));
		v.snapTo(at[0], CityTerrain.surfaceY(city, at[0], at[1]), at[1], yaw, 0f);
		v.setYBodyRot(yaw);
		v.setYHeadRot(yaw);
		v.setColor(colour);
		v.setParked(true);
		return city.addFreshEntity(v) ? v : null;
	}

	// ------------------------------------------------------------------ the rental

	private static long spent(UUID player, long day) {
		long[] s = SPENT.get(player);
		return s == null || s[0] != day ? 0 : s[1];
	}

	private static InteractionResult rent(ServerPlayer p, VehicleEntity v) {
		if (RENTALS.containsKey(p.getUUID())) {
			p.sendOverlayMessage(Component.translatable("trapani_mafia.bici.gia"));
			return InteractionResult.FAIL;
		}
		if (EconomyService.wallet(p).total() < BiciNoleggio.UNLOCK) {
			p.sendOverlayMessage(Component.translatable("trapani_mafia.justice.no_money"));
			return InteractionResult.FAIL;
		}
		int k = rack(v);
		if (k >= 0) {
			RACKS.get(k).remove(v);
		}
		v.setParked(false);
		v.setOwner(p.getUUID());
		RENTALS.put(p.getUUID(), new Noleggio(p.getUUID(), v, p.level().getGameTime()));
		p.startRiding(v);
		PhoneService.notify(p, Component.literal(BiciNoleggio.NAME), "comune", Component.translatable("trapani_mafia.bici.sbloccata", Money.format(BiciNoleggio.UNLOCK),
				Money.format(BiciNoleggio.PER_MINUTE), Money.format(BiciNoleggio.DAY_CAP)));
		p.level().playSound(null, v.blockPosition(), CAMPANELLO, SoundSource.NEUTRAL, 0.5f, 1.4f);
		return InteractionResult.SUCCESS;
	}

	/** The end of a rental: what it cost, paid; the bike back in the row of the station, or fetched by the firm. */
	private static void close(ServerPlayer p, Noleggio n, boolean outside) {
		RENTALS.remove(n.player);
		long day = CityCalendar.day(p.level().getOverworldClockTime());
		long minutes = BiciNoleggio.minutes(p.level().getGameTime() - n.from);
		long cost = BiciNoleggio.cost(minutes, outside, spent(p.getUUID(), day));
		long paid = Math.min(cost, EconomyService.wallet(p).total());
		if (paid > 0) {
			EconomyService.pay(p, paid, "trapani_mafia.ledger.bici", BiciNoleggio.NAME);
		}
		SPENT.put(p.getUUID(), new long[] {day, spent(p.getUUID(), day) + paid});
		PhoneService.notify(p, Component.literal(BiciNoleggio.NAME), "comune", Component.translatable(outside ? "trapani_mafia.bici.prelevata" : "trapani_mafia.bici.riconsegnata",
				minutes, Money.format(paid)));
		VehicleEntity bike = n.bike;
		if (p.getVehicle() == bike) {
			p.stopRiding();
		}
		if (outside || bike.isRemoved()) {
			bike.discard();
			return;
		}
		int k = BiciNoleggio.nearest(Ciclabile.points(), bike.getX(), bike.getZ());
		List<VehicleEntity> row = RACKS.computeIfAbsent(k, x -> new ArrayList<>());
		if (row.size() >= BiciNoleggio.BIKES) {
			bike.discard();
			return;
		}
		double[] s = Ciclabile.stations().get(k), at = slot(s, row.size());
		float yaw = (float) Math.toDegrees(Math.atan2(-s[2], s[3]));
		bike.setOwner(null);
		bike.snapTo(at[0], CityTerrain.surfaceY(p.level(), at[0], at[1]), at[1], yaw, 0f);
		bike.setParked(true);
		row.add(bike);
	}

	/** Whether a bike is one of a rental under way or a cyclist of the town. */
	static boolean active(VehicleEntity v) {
		for (Noleggio n : RENTALS.values()) {
			if (n.bike == v) {
				return true;
			}
		}
		for (Ciclista c : RIDERS) {
			if (c.bike == v) {
				return true;
			}
		}
		return false;
	}

	/** Whether a player rides a bike of the sharing now. */
	public static boolean renting(ServerPlayer p) {
		return RENTALS.containsKey(p.getUUID());
	}

	// ------------------------------------------------------------------ the cyclists of the town

	private static void cyclists(ServerLevel city, long now) {
		RIDERS.removeIf(c -> {
			boolean gone = c.bike.isRemoved() || city.getNearestPlayer(c.bike.getX(), c.bike.getY(), c.bike.getZ(), FAR, false) == null;
			if (gone && !c.bike.isRemoved()) {
				c.bike.discard();
			}
			return gone;
		});
		int want = Ciclabile.wanted(CityCalendar.hour(city.getOverworldClockTime()), it.trapanimafia.world.signals.Righe.cycle);
		List<List<double[]>> pieces = Ciclabile.pieces();
		if (RIDERS.size() >= want || pieces.isEmpty()) {
			return;
		}
		for (ServerPlayer p : city.players()) {
			for (int k = 0; k < pieces.size(); k++) {
				List<double[]> piece = pieces.get(k);
				double length = BiciNoleggio.length(piece);
				// the nearest point of the piece to the player, then forty blocks away from it, along the path
				double best = -1, d = Double.MAX_VALUE;
				for (double s = 0; s <= length; s += 4) {
					double[] at = BiciNoleggio.at(piece, s);
					double e = Math.hypot(at[0] - p.getX(), at[1] - p.getZ());
					if (e < d) {
						d = e;
						best = s;
					}
				}
				if (d > NEAR) {
					continue;
				}
				long seed = CityHash.mix(now ^ p.getUUID().getMostSignificantBits() ^ k);
				int dir = Ciclabile.lane(k) || (seed & 1) == 0 ? 1 : -1;
				double start = Math.clamp(best - dir * 40, 0, length);
				double[] at = BiciNoleggio.at(piece, start);
				// now and then, on the lane of the avenue, somebody goes by on an electric scooter
				VehicleEntity bike = VehiclesFeature.type(Ciclabile.lane(k) && Math.floorMod(seed >> 7, 4L) == 0 ? VehicleType.MONOPATTINO : VehicleType.BICI).create(city, EntitySpawnReason.EVENT);
				if (bike == null || city.getChunkSource().getChunkNow((int) Math.floor(at[0]) >> 4, (int) Math.floor(at[1]) >> 4) == null) {
					return;
				}
				bike.setTraffic(true);
				bike.setColor(1 + (int) Math.floorMod(seed >> 3, 3L));
				place(bike, at, dir, city);
				if (city.addFreshEntity(bike)) {
					RIDERS.add(new Ciclista(bike, k, start, dir));
				}
				return;
			}
		}
	}

	private static void place(VehicleEntity bike, double[] at, int dir, ServerLevel city) {
		float yaw = (float) Math.toDegrees(Math.atan2(-at[2] * dir, at[3] * dir));
		bike.snapTo(at[0], CityTerrain.surfaceY(city, at[0], at[1]), at[1], yaw, 0f);
		bike.setYBodyRot(yaw);
		bike.setYHeadRot(yaw);
	}

	/** Every tick: the cyclists along the path, slower and ringing when somebody stands in the way. */
	private static void ride(ServerLevel city) {
		long now = city.getGameTime();
		List<List<double[]>> pieces = Ciclabile.pieces();
		for (Ciclista c : RIDERS) {
			if (c.bike.isRemoved()) {
				continue;
			}
			if (c.piece >= pieces.size()) {
				c.bike.discard(); // the lane of the avenue is no more
				continue;
			}
			List<double[]> piece = pieces.get(c.piece);
			double length = BiciNoleggio.length(piece);
			double[] here = BiciNoleggio.at(piece, c.s);
			double fx = here[2] * c.dir, fz = here[3] * c.dir;
			boolean blocked = false;
			for (ServerPlayer p : city.players()) {
				double dx = p.getX() - c.bike.getX(), dz = p.getZ() - c.bike.getZ(), d = Math.hypot(dx, dz);
				if (d < 4 && (dx * fx + dz * fz) > 0.5 && p.getVehicle() != c.bike) {
					blocked = true;
				}
			}
			if (blocked && now - c.rang > 100) {
				c.rang = now;
				city.playSound(null, c.bike.blockPosition(), CAMPANELLO, SoundSource.NEUTRAL, 0.9f, 1f);
			}
			// on the avenue one stops at the red, as the cars do
			if (Ciclabile.lane(c.piece) && TrafficLights.mustStop(city, c.bike.getX(), c.bike.getZ(), fx, fz)) {
				continue;
			}
			c.s += c.dir * (blocked ? SLOW : RIDE);
			if (c.s < 0 || c.s > length) {
				c.bike.discard();
				continue;
			}
			place(c.bike, BiciNoleggio.at(piece, c.s), c.dir, city);
		}
	}
}
