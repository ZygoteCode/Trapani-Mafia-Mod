package it.trapanimafia.vehicles;

import com.mojang.serialization.Codec;
import it.trapanimafia.arredi.ArrediInterni;
import it.trapanimafia.arredi.MultiArredoBlock;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.TrapaniConfig;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.economy.Money;
import it.trapanimafia.world.CityLocator;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import it.trapanimafia.world.city.CityFeatures.Poi;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;

import java.util.ArrayList;
import java.util.List;

/**
 * The filling stations (phase 19 [UL-21]): at the stations of the map near the players two pumps without a brand stand on their island, put there once; a
 * click on a pump fills the tank of one's own vehicle standing by it, as far as the money goes, with the tick of the counter; a click while crouching buys
 * a can of five litres, poured with a click on the vehicle. Prices of the game, declared (Carburante).
 */
public final class Distributori {
	/** Who does the filling up one gesture at a time (phase 32 [NC3-123]): @return whether it has seen to a click on a pump; {@code mine} is the vehicle of the player that stands by it, or null. */
	public interface Gesti {
		boolean tocca(ServerLevel city, ServerPlayer p, BlockPos pump, VehicleEntity mine);
	}

	public static volatile Gesti gesti;
	/** The pumps that stand at each station, by the lowest cell, looked for once. */
	private static final java.util.Map<Long, List<BlockPos>> POMPE = new java.util.concurrent.ConcurrentHashMap<>();
	static final Codec<List<Long>> PLACED = Codec.LONG.listOf();
	static final float CAN = 5f;
	static final int NEAR = 56, BY_THE_PUMP = 7;

	private Distributori() {
	}

	static void register() {
		ServerTickEvents.END_LEVEL_TICK.register(level -> {
			if (level.dimension() == it.trapanimafia.world.TrapaniWorld.LEVEL && level.getGameTime() % 200 == 97) {
				place(level);
			}
		});
		UseBlockCallback.EVENT.register((player, level, hand, hit) -> hand == InteractionHand.MAIN_HAND && player instanceof ServerPlayer p && level instanceof ServerLevel city
				&& BuiltInRegistries.BLOCK.getKey(city.getBlockState(hit.getBlockPos()).getBlock()).getPath().equals("colonnina_carburante") ? pump(city, p, hit.getBlockPos()) : InteractionResult.PASS);
		net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STOPPED.register(server -> POMPE.clear());
		UseEntityCallback.EVENT.register((player, level, hand, entity, hit) -> hand == InteractionHand.MAIN_HAND && entity instanceof VehicleEntity v && player instanceof ServerPlayer p
				&& p.getItemInHand(hand).is(VehiclesFeature.TANICA_BENZINA) ? pour(p, v, hand) : InteractionResult.PASS);
	}

	/** Two pumps at each station near a player, once. */
	private static void place(ServerLevel city) {
		java.util.Set<CityRepository.Loaded> maps = new java.util.LinkedHashSet<>();
		for (ServerPlayer near : city.players()) { // of the city, and of the town where somebody is [NC3-122]
			CityRepository.Loaded there = CityRepository.ready(near.getBlockX(), near.getBlockZ());
			if (there != null) {
				maps.add(there);
			}
		}
		Block block = ArrediInterni.all().get("colonnina_carburante");
		if (maps.isEmpty() || !(block instanceof MultiArredoBlock pump) || !TrapaniConfig.get().vehicles.fuel) {
			return;
		}
		List<Long> placed = new ArrayList<>(city.getServer().overworld().getAttachedOrElse(VehiclesFeature.DISTRIBUTORI, List.of()));
		boolean changed = false;
		for (CityRepository.Loaded data : maps) {
		for (Poi poi : data.data().pois()) {
			if (poi.kind() != PoiKind.FUEL || placed.contains(poi.osmRef()) || city.getChunkSource().getChunkNow(poi.blockX() >> 4, poi.blockZ() >> 4) == null
					|| city.getNearestPlayer(poi.blockX(), CityTerrain.standY(poi.blockX(), poi.blockZ()), poi.blockZ(), NEAR, false) == null) {
				continue;
			}
			placed.add(poi.osmRef());
			changed = true;
			// under the canopy of the station first, as the pumps are; else in the open forecourt
			int put = 0;
			for (int pass = 0; pass < 2 && put < 2; pass++) {
				for (int r = 1; r <= 9 && put < 2; r++) {
					for (int dx = -r; dx <= r && put < 2; dx++) {
						for (int dz = -r; dz <= r && put < 2; dz++) {
							if (Math.max(Math.abs(dx), Math.abs(dz)) != r || (dx + dz) % 3 != 0) {
								continue;
							}
							int x = poi.blockX() + dx, z = poi.blockZ() + dz;
							CityLocator.StreetHit hit = CityLocator.nearestStreet(data, x + 0.5, z + 0.5, 10);
							if (hit != null && hit.distance() < 3.5) {
								continue;
							}
							BlockPos cell = it.trapanimafia.world.live.ATerra.cella(city, x, z);
							if (cell == null || !city.getBlockState(cell.above(2)).isAir() || covered(city, cell) != (pass == 0)) {
								continue;
							}
							Direction facing = hit == null ? Direction.NORTH : Direction.getApproximateNearest(hit.x() - x, 0, hit.z() - z);
							pump.placeWhole(city, cell, facing.getAxis().isHorizontal() ? facing : Direction.NORTH, Block.UPDATE_ALL);
							put++;
						}
					}
				}
			}
		}
		}
		if (changed) {
			city.getServer().overworld().setAttached(VehiclesFeature.DISTRIBUTORI, List.copyOf(placed));
		}
	}

	/** The pumps that stand about a station of the map, each by its lowest cell; none while they have not been put there. */
	public static List<BlockPos> pompe(ServerLevel city, Poi station) {
		List<BlockPos> known = POMPE.get(station.osmRef());
		if (known != null && !known.isEmpty() && known.stream().allMatch(at -> pompa(city, at))) {
			return known;
		}
		List<BlockPos> out = new ArrayList<>();
		for (int dx = -9; dx <= 9; dx++) {
			for (int dz = -9; dz <= 9; dz++) {
				int x = station.blockX() + dx, z = station.blockZ() + dz;
				if (city.getChunkSource().getChunkNow(x >> 4, z >> 4) != null) {
					BlockPos at = new BlockPos(x, CityTerrain.standY(x, z), z);
					if (pompa(city, at)) {
						out.add(at);
					}
				}
			}
		}
		POMPE.put(station.osmRef(), List.copyOf(out));
		return out;
	}

	/** Whether the foot of a pump is in a cell. */
	private static boolean pompa(ServerLevel city, BlockPos at) {
		return ArrediInterni.all().get("colonnina_carburante") instanceof MultiArredoBlock pump && city.getBlockState(at).is(pump) && pump.origin(at, city.getBlockState(at)).equals(at);
	}

	/** Whether a cell is under a roof a few blocks up, as under the canopy of a station. */
	private static boolean covered(ServerLevel city, BlockPos cell) {
		if (city.canSeeSky(cell)) {
			return false;
		}
		for (int up = 3; up <= 7; up++) {
			if (!city.getBlockState(cell.above(up)).isAir()) {
				return true;
			}
		}
		return false;
	}

	/** A click on a pump: the tank of one's own vehicle by it filled as far as the money goes; crouching, a can of five litres. */
	private static InteractionResult pump(ServerLevel city, ServerPlayer p, BlockPos at) {
		long day = CityCalendar.day(city.getOverworldClockTime());
		if (p.isShiftKeyDown()) {
			long price = Carburante.cost(CAN, day);
			if (!EconomyService.pay(p, price, "trapani_mafia.ledger.carburante", "trapani_mafia.controparte.distributore")) {
				p.sendOverlayMessage(Component.translatable("trapani_mafia.carburante.soldi").withStyle(ChatFormatting.RED));
				return InteractionResult.SUCCESS;
			}
			ItemStack can = new ItemStack(VehiclesFeature.TANICA_BENZINA);
			if (!p.getInventory().add(can)) {
				p.drop(can, false, net.minecraft.util.Prediction.SERVER_ONLY);
			}
			p.sendSystemMessage(Component.translatable("trapani_mafia.carburante.tanica", (int) CAN, Money.format(price)).withStyle(ChatFormatting.AQUA));
			return InteractionResult.SUCCESS;
		}
		VehicleEntity mine = mio(city, p);
		Gesti who = gesti;
		if (who != null && who.tocca(city, p, at, mine)) {
			return InteractionResult.SUCCESS;
		}
		return subito(city, p, mine);
	}

	/** The vehicle of a player that stands by the pump, the nearest to them; or null. */
	private static VehicleEntity mio(ServerLevel city, ServerPlayer p) {
		return city.getEntitiesOfClass(VehicleEntity.class, p.getBoundingBox().inflate(BY_THE_PUMP), v -> p.getUUID().equals(v.owner())).stream().min(java.util.Comparator.comparingDouble(v -> v.distanceToSqr(p))).orElse(null);
	}

	/** The whole of it at once, for whoever has no time to look at it. */
	public static InteractionResult subito(ServerLevel city, ServerPlayer p, VehicleEntity mine) {
		long day = CityCalendar.day(city.getOverworldClockTime());
		if (mine == null) {
			p.sendOverlayMessage(Component.translatable("trapani_mafia.carburante.nessuno").withStyle(ChatFormatting.GRAY));
			return InteractionResult.SUCCESS;
		}
		float want = mine.tank() - mine.fuel();
		if (want < 0.1f) {
			p.sendOverlayMessage(Component.translatable("trapani_mafia.carburante.pieno_gia").withStyle(ChatFormatting.GRAY));
			return InteractionResult.SUCCESS;
		}
		long perLitre = Carburante.price(day);
		float litres = Math.min(want, EconomyService.wallet(p).total() / (float) perLitre);
		if (litres < 0.1f) {
			p.sendOverlayMessage(Component.translatable("trapani_mafia.carburante.soldi").withStyle(ChatFormatting.RED));
			return InteractionResult.SUCCESS;
		}
		long cost = Math.round(litres * perLitre);
		if (!EconomyService.pay(p, cost, "trapani_mafia.ledger.carburante", "trapani_mafia.controparte.distributore")) {
			return InteractionResult.SUCCESS;
		}
		mine.refuel(litres);
		for (int k = 0; k < 3; k++) {
			city.playSound(null, p.blockPosition(), SoundEvents.NOTE_BLOCK_HAT.value(), SoundSource.BLOCKS, 0.5f, 1.8f);
		}
		p.sendSystemMessage(Component.translatable(litres >= want - 0.05f ? "trapani_mafia.carburante.pieno" : "trapani_mafia.carburante.parziale",
				String.format(java.util.Locale.ROOT, "%.1f", litres), Money.format(cost), Money.format(perLitre)).withStyle(ChatFormatting.GREEN));
		return InteractionResult.SUCCESS;
	}

	/** The can poured into one's own vehicle. */
	private static InteractionResult pour(ServerPlayer p, VehicleEntity v, InteractionHand hand) {
		if (!p.getUUID().equals(v.owner())) {
			return InteractionResult.PASS;
		}
		v.refuel(CAN);
		p.getItemInHand(hand).shrink(1);
		p.level().playSound(null, v.blockPosition(), SoundEvents.BUCKET_EMPTY, SoundSource.NEUTRAL, 0.7f, 1.2f);
		p.sendOverlayMessage(Component.translatable("trapani_mafia.carburante.versata", (int) CAN).withStyle(ChatFormatting.AQUA));
		return InteractionResult.SUCCESS;
	}
}
