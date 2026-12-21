package it.trapanimafia.vehicles;

import it.trapanimafia.arredi.ArrediInterni;
import it.trapanimafia.arredi.MultiArredoBlock;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.TrapaniSounds;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.economy.Money;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.vehicles.MonopattinoNoleggio.Stallo;
import it.trapanimafia.vehicles.MonopattinoNoleggio.Suolo;
import it.trapanimafia.world.CityLocator;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.TrapaniWorld;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The electric scooters in the streets (phase 19 [UL-25, AD-19], MonopattinoNoleggio): the stalls with their sign and three scooters each, near the players;
 * a click unlocks one with the phone, and a helmet comes with it, to be worn: under the eyes of an officer who has none is fined, and so is who rides on the
 * pavement. Where one goes on foot the scooter slows down by itself; on the setts of the old town who does not slow down falls, and the helmet is worth its
 * while. Left at a stall it costs the minutes, anywhere else the fetching too.
 */
public final class Monopattini {
	public static final SoundEvent MOTORE = TrapaniSounds.register("motore_monopattino");
	static final int NEAR = 56, FAR = 110, FETCH_TICKS = 1500;
	static final long PAVEMENT_FINE = 5_000;
	static final double SEEN = 16;

	/** A hire under way: who, which scooter, since when, since when it stands without its rider away from a stall. */
	private static final class Noleggio {
		final UUID player;
		final VehicleEntity scooter;
		final long from;
		long left = -1;

		Noleggio(UUID player, VehicleEntity scooter, long from) {
			this.player = player;
			this.scooter = scooter;
			this.from = from;
		}
	}

	private static final Map<UUID, Noleggio> RENTALS = new ConcurrentHashMap<>();
	private static final Map<UUID, long[]> SPENT = new HashMap<>();
	private static final Map<Integer, List<VehicleEntity>> ROWS = new HashMap<>();
	private static final Set<Integer> SIGNS = new HashSet<>();
	private static final Map<UUID, Long> FINED = new HashMap<>();
	private static final Set<UUID> WARNED = new HashSet<>();
	private static volatile Object stallsOf;
	private static volatile List<Stallo> stalls = List.of();

	private Monopattini() {
	}

	static void register() {
		ServerTickEvents.END_LEVEL_TICK.register(level -> {
			if (level.dimension() != TrapaniWorld.LEVEL) {
				return;
			}
			if (level.getGameTime() % 20 == 13) {
				tick(level);
			}
			if (level.getGameTime() % 10 == 7 && !RENTALS.isEmpty()) {
				ride(level);
			}
		});
		UseEntityCallback.EVENT.register((player, level, hand, entity, hit) -> hand == InteractionHand.MAIN_HAND && player instanceof ServerPlayer p && entity instanceof VehicleEntity v
				&& v.kind() == VehicleType.MONOPATTINO && v.isParked() && row(v) >= 0 ? rent(p, v) : InteractionResult.PASS);
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
			Noleggio n = RENTALS.get(handler.player.getUUID());
			if (n != null) {
				close(handler.player, n, true);
			}
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			RENTALS.clear();
			ROWS.clear();
			SIGNS.clear();
			FINED.clear();
			WARNED.clear();
			stallsOf = null;
		});
	}

	/** The stalls of the town, once worked out. */
	public static List<Stallo> stalls() {
		CityRepository.Loaded city = CityRepository.get();
		if (city != null && stallsOf != city.data()) {
			synchronized (Monopattini.class) {
				if (stallsOf != city.data()) {
					stalls = MonopattinoNoleggio.stalls(city.data(), city.index());
					stallsOf = city.data();
				}
			}
		}
		return stalls;
	}

	private static int row(VehicleEntity v) {
		for (Map.Entry<Integer, List<VehicleEntity>> e : ROWS.entrySet()) {
			if (e.getValue().contains(v)) {
				return e.getKey();
			}
		}
		return -1;
	}

	/** Whether a scooter is one of a hire under way or stands in a row. */
	static boolean active(VehicleEntity v) {
		for (Noleggio n : RENTALS.values()) {
			if (n.scooter == v) {
				return true;
			}
		}
		return row(v) >= 0;
	}

	public static boolean renting(ServerPlayer p) {
		return RENTALS.containsKey(p.getUUID());
	}

	// ------------------------------------------------------------------ how fast one may go

	/**
	 * The part of the full pace a scooter keeps at a place: at a walk in the streets where one goes on foot. The same on both sides, since it is the client of
	 * who rides that moves it.
	 */
	static float limit(Level level, double x, double z) {
		CityRepository.Loaded city = level.dimension() == TrapaniWorld.LEVEL ? CityRepository.get() : null;
		CityLocator.StreetHit hit = city == null ? null : CityLocator.nearestStreet(city, x, z, 7);
		return hit != null && hit.road() != null && MonopattinoNoleggio.onFoot(hit.road().kind()) ? MonopattinoNoleggio.SLOW : 1f;
	}

	/** What is under the wheels: the paint first, then the ground. */
	private static Suolo under(ServerLevel city, VehicleEntity v) {
		BlockPos at = BlockPos.containing(v.getX(), v.getY() + 0.15, v.getZ());
		for (int k = 0; k < 2; k++) {
			BlockState s = city.getBlockState(at.below(k));
			if (!s.isAir()) {
				return MonopattinoNoleggio.ground(BuiltInRegistries.BLOCK.getKey(s.getBlock()).getPath());
			}
		}
		return Suolo.LASTRICATO;
	}

	/** Whether one is on the pavement of a street of cars, and not on its carriageway nor on the cycle lane. */
	private static boolean onPavement(ServerLevel city, VehicleEntity v) {
		CityRepository.Loaded loaded = CityRepository.get();
		CityLocator.StreetHit hit = loaded == null ? null : CityLocator.nearestStreet(loaded, v.getX(), v.getZ(), 9);
		return hit != null && hit.road() != null && !MonopattinoNoleggio.onFoot(hit.road().kind()) && hit.road().line().distance(v.getX() * 10, v.getZ() * 10) > hit.road().widthDm() / 2.0 + 4
				&& under(city, v) != Suolo.LISCIO;
	}

	/** Twice a second, for who rides: the falls, and the officer who sees somebody on the pavement. */
	private static void ride(ServerLevel city) {
		long day = CityCalendar.day(city.getOverworldClockTime());
		for (Noleggio n : List.copyOf(RENTALS.values())) {
			ServerPlayer p = city.getServer().getPlayerList().getPlayer(n.player);
			if (p == null || p.getVehicle() != n.scooter) {
				continue;
			}
			double pace = Math.hypot(n.scooter.paceX(), n.scooter.paceZ()) / (2.2 * VehicleType.MONOPATTINO.maxSpeed());
			if (city.getRandom().nextDouble() < MonopattinoNoleggio.fall(under(city, n.scooter), pace, city.isRainingAt(p.blockPosition().above(2))) / 2) {
				p.stopRiding();
				boolean helmet = !p.getItemBySlot(EquipmentSlot.HEAD).isEmpty();
				p.hurtServer(city, city.damageSources().fall(), helmet ? 1f : 5f);
				city.playSound(null, p.blockPosition(), SoundEvents.PLAYER_SMALL_FALL, SoundSource.PLAYERS, 1f, 0.8f);
				p.sendSystemMessage(Component.translatable(helmet ? "trapani_mafia.monopattino.caduta_casco" : "trapani_mafia.monopattino.caduta").withStyle(ChatFormatting.YELLOW));
				continue;
			}
			if (pace > 0.2 && FINED.getOrDefault(p.getUUID(), Long.MIN_VALUE) != day && onPavement(city, n.scooter) && seen(city, p)) {
				FINED.put(p.getUUID(), day);
				if (WARNED.add(p.getUUID())) {
					p.sendSystemMessage(Component.translatable("trapani_mafia.monopattino.avviso_marciapiede").withStyle(ChatFormatting.GOLD));
					continue;
				}
				long paid = Math.min(PAVEMENT_FINE, EconomyService.wallet(p).total());
				if (paid > 0) {
					EconomyService.pay(p, paid, "trapani_mafia.ledger.multa_monopattino", "trapani_mafia.controparte.polizia_municipale");
				}
				p.sendSystemMessage(Component.translatable("trapani_mafia.monopattino.multa_marciapiede", Money.format(PAVEMENT_FINE)).withStyle(ChatFormatting.RED));
			}
		}
	}

	private static boolean seen(ServerLevel city, ServerPlayer p) {
		return !city.getEntitiesOfClass(CittadinoEntity.class, p.getBoundingBox().inflate(SEEN), e -> {
			Resident r = e.residentId() == null ? null : ResidentsFeature.resident(e.residentId());
			return r != null && (r.profession() == Profession.VIGILE || r.profession() == Profession.POLIZIOTTO || r.profession() == Profession.CARABINIERE);
		}).isEmpty();
	}

	// ------------------------------------------------------------------ the stalls

	/** Where the k-th scooter of a stall stands: in a row along the pavement after the sign. */
	private static double[] slot(Stallo s, int k) {
		double along = 1.1 + 0.9 * k;
		return new double[] {s.x() + s.dx() * along, s.z() + s.dz() * along};
	}

	private static void tick(ServerLevel city) {
		List<Stallo> all = stalls();
		long now = city.getGameTime();
		for (int k = 0; k < all.size(); k++) {
			Stallo s = all.get(k);
			List<VehicleEntity> row = ROWS.computeIfAbsent(k, n -> new ArrayList<>());
			row.removeIf(VehicleEntity::isRemoved);
			double y = CityTerrain.streetY((int) Math.floor(s.x()), (int) Math.floor(s.z())) + 1;
			if (city.getNearestPlayer(s.x(), y, s.z(), NEAR, false) != null) {
				sign(city, k, s);
				while (row.size() < MonopattinoNoleggio.EACH && city.getChunkSource().getChunkNow((int) Math.floor(s.x()) >> 4, (int) Math.floor(s.z()) >> 4) != null) {
					VehicleEntity v = park(city, s, row.size());
					if (v == null) {
						break;
					}
					row.add(v);
				}
			} else if (city.getNearestPlayer(s.x(), y, s.z(), FAR, false) == null) {
				row.forEach(VehicleEntity::discard);
				row.clear();
			}
		}
		for (Noleggio n : List.copyOf(RENTALS.values())) {
			ServerPlayer p = city.getServer().getPlayerList().getPlayer(n.player);
			if (p == null || n.scooter.isRemoved()) {
				RENTALS.remove(n.player);
				continue;
			}
			if (n.scooter.hasPassenger(p)) {
				n.left = -1;
			} else if (MonopattinoNoleggio.at(all, n.scooter.getX(), n.scooter.getZ()) >= 0) {
				close(p, n, false);
			} else if (n.left < 0) {
				n.left = now;
				p.sendOverlayMessage(Component.translatable("trapani_mafia.monopattino.lasciato"));
			} else if (now - n.left > FETCH_TICKS || p.distanceTo(n.scooter) > FAR) {
				close(p, n, true);
			}
		}
	}

	/** The sign of a stall, once, at its head. */
	private static void sign(ServerLevel city, int k, Stallo s) {
		if (SIGNS.contains(k) || !(ArrediInterni.all().get("stallo_monopattini") instanceof MultiArredoBlock post)) {
			return;
		}
		for (double along : new double[] {0, -0.9, 3.8}) {
			int x = (int) Math.floor(s.x() + s.dx() * along), z = (int) Math.floor(s.z() + s.dz() * along);
			if (city.getChunkSource().getChunkNow(x >> 4, z >> 4) == null) {
				return;
			}
			BlockPos cell = new BlockPos(x, CityTerrain.streetY(x, z) + 1, z);
			if (city.getBlockState(cell).is(post)) {
				break;
			}
			if (city.getBlockState(cell).isAir() && city.getBlockState(cell.above()).isAir() && city.getBlockState(cell.below()).isFaceSturdy(city, cell.below(), Direction.UP)) {
				Direction facing = Direction.getApproximateNearest(s.sx(), 0, s.sz());
				post.placeWhole(city, cell, facing.getAxis().isHorizontal() ? facing : Direction.NORTH, Block.UPDATE_ALL);
				break;
			}
		}
		SIGNS.add(k);
	}

	private static VehicleEntity park(ServerLevel city, Stallo s, int k) {
		VehicleEntity v = VehiclesFeature.type(VehicleType.MONOPATTINO).create(city, EntitySpawnReason.EVENT);
		if (v == null) {
			return null;
		}
		place(v, city, s, k);
		v.setColor(0);
		v.setParked(true);
		return city.addFreshEntity(v) ? v : null;
	}

	/** In its place in the row, looking at the street, a little askew as people leave them. */
	private static void place(VehicleEntity v, Level city, Stallo s, int k) {
		double[] at = slot(s, k);
		float yaw = (float) Math.toDegrees(Math.atan2(-s.sx(), s.sz())) + (k - 1) * 9;
		v.snapTo(at[0], CityTerrain.surfaceY(city, at[0], at[1]), at[1], yaw, 0f);
		v.setYBodyRot(yaw);
		v.setYHeadRot(yaw);
	}

	// ------------------------------------------------------------------ the hire

	private static ItemStack helmet() {
		ItemStack h = new ItemStack(Items.LEATHER_HELMET);
		h.set(DataComponents.DYED_COLOR, new DyedItemColor(0x9CCB3B));
		h.set(DataComponents.CUSTOM_NAME, Component.translatable("trapani_mafia.monopattino.casco"));
		CompoundTag tag = new CompoundTag();
		tag.putBoolean("monopattini", true);
		h.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
		return h;
	}

	private static void takeHelmet(ServerPlayer p) {
		for (int slot = 0; slot < p.getInventory().getContainerSize(); slot++) {
			CustomData data = p.getInventory().getItem(slot).get(DataComponents.CUSTOM_DATA);
			if (data != null && data.copyTag().getBooleanOr("monopattini", false)) {
				p.getInventory().setItem(slot, ItemStack.EMPTY);
			}
		}
	}

	private static long spent(UUID player, long day) {
		long[] s = SPENT.get(player);
		return s == null || s[0] != day ? 0 : s[1];
	}

	private static InteractionResult rent(ServerPlayer p, VehicleEntity v) {
		if (RENTALS.containsKey(p.getUUID()) || Bici.renting(p)) {
			p.sendOverlayMessage(Component.translatable("trapani_mafia.monopattino.gia"));
			return InteractionResult.FAIL;
		}
		if (EconomyService.wallet(p).total() < MonopattinoNoleggio.UNLOCK) {
			p.sendOverlayMessage(Component.translatable("trapani_mafia.justice.no_money"));
			return InteractionResult.FAIL;
		}
		int k = row(v);
		if (k >= 0) {
			ROWS.get(k).remove(v);
		}
		v.setParked(false);
		v.setOwner(p.getUUID());
		RENTALS.put(p.getUUID(), new Noleggio(p.getUUID(), v, p.level().getGameTime()));
		if (p.getItemBySlot(EquipmentSlot.HEAD).isEmpty()) {
			ItemStack h = helmet();
			if (!p.getInventory().add(h)) {
				p.drop(h, false, net.minecraft.util.Prediction.SERVER_ONLY);
			}
		}
		p.startRiding(v);
		PhoneService.notify(p, Component.literal(MonopattinoNoleggio.NAME), "comune", Component.translatable("trapani_mafia.monopattino.sbloccato", Money.format(MonopattinoNoleggio.UNLOCK),
				Money.format(MonopattinoNoleggio.PER_MINUTE), Money.format(MonopattinoNoleggio.DAY_CAP)));
		p.level().playSound(null, v.blockPosition(), SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.NEUTRAL, 0.6f, 1.5f);
		return InteractionResult.SUCCESS;
	}

	/** The end of a hire: what it cost, paid; the helmet back; the scooter back in the row, or fetched by the firm. */
	private static void close(ServerPlayer p, Noleggio n, boolean outside) {
		RENTALS.remove(n.player);
		takeHelmet(p);
		long day = CityCalendar.day(p.level().getOverworldClockTime());
		long minutes = BiciNoleggio.minutes(p.level().getGameTime() - n.from);
		long paid = Math.min(MonopattinoNoleggio.cost(minutes, outside, spent(p.getUUID(), day)), EconomyService.wallet(p).total());
		if (paid > 0) {
			EconomyService.pay(p, paid, "trapani_mafia.ledger.monopattino", MonopattinoNoleggio.NAME);
		}
		SPENT.put(p.getUUID(), new long[] {day, spent(p.getUUID(), day) + paid});
		PhoneService.notify(p, Component.literal(MonopattinoNoleggio.NAME), "comune", Component.translatable(outside ? "trapani_mafia.monopattino.recuperato" : "trapani_mafia.monopattino.riconsegnato",
				minutes, Money.format(paid)));
		VehicleEntity v = n.scooter;
		if (p.getVehicle() == v) {
			p.stopRiding();
		}
		int k = outside || v.isRemoved() ? -1 : MonopattinoNoleggio.at(stalls(), v.getX(), v.getZ());
		List<VehicleEntity> row = k < 0 ? null : ROWS.computeIfAbsent(k, x -> new ArrayList<>());
		if (row == null || row.size() >= MonopattinoNoleggio.EACH) {
			v.discard();
			return;
		}
		v.setOwner(null);
		place(v, p.level(), stalls().get(k), row.size());
		v.setParked(true);
		row.add(v);
	}
}
