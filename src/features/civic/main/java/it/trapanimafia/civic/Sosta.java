package it.trapanimafia.civic;

import com.mojang.serialization.Codec;
import it.trapanimafia.core.DelMondo;
import net.minecraft.core.UUIDUtil;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.economy.Money;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.vehicles.VehicleEntity;
import it.trapanimafia.world.CityLocator;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.Viali;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Parking in the game (phase 19 [UL-17, UL-18]): a click on a parking meter buys an hour more of the ticket, up to the day; every hour of the game the
 * round of the attendants and the vigili may find a car of a player in the blue stalls of an avenue without the ticket, or one left in the second row,
 * and leaves the ticket under the wiper: the owner hears it from the phone (Verbali) and sees it when getting in.
 */
final class Sosta {
	/** Until when each player's ticket holds, in hours of the game (day * 24 + hour): paid for, so saved. */
	private static DelMondo<Map<UUID, Double>> tickets;
	private static final Map<UUID, Long> SPENT_DAY = new HashMap<>(), SPENT = new HashMap<>();
	private static final Set<String> FINED = new HashSet<>();
	private static final Set<UUID> WIPER = new HashSet<>();
	private static long roundDone = Long.MIN_VALUE;

	private Sosta() {
	}

	static void register() {
		tickets = new DelMondo<>("tagliandi_sosta", Codec.unboundedMap(UUIDUtil.STRING_CODEC, Codec.DOUBLE), Map.of());
		UseBlockCallback.EVENT.register((player, level, hand, hit) -> hand == InteractionHand.MAIN_HAND && player instanceof ServerPlayer p && level instanceof ServerLevel city
				&& BuiltInRegistries.BLOCK.getKey(city.getBlockState(hit.getBlockPos()).getBlock()).getPath().startsWith("parchimetro") ? meter(city, p) : InteractionResult.PASS);
		ServerTickEvents.END_LEVEL_TICK.register(level -> {
			if (level.dimension() == it.trapanimafia.world.TrapaniWorld.LEVEL && level.getGameTime() % 40 == 33) {
				tick(level);
			}
		});
	}

	/** An hour more at the meter, up to the day. */
	private static InteractionResult meter(ServerLevel city, ServerPlayer p) {
		long clock = city.getOverworldClockTime(), day = CityCalendar.day(clock);
		double now = day * 24 + CityCalendar.hour(clock);
		if (SPENT_DAY.getOrDefault(p.getUUID(), Long.MIN_VALUE) != day) {
			SPENT_DAY.put(p.getUUID(), day);
			SPENT.put(p.getUUID(), 0L);
		}
		// dearer by a half with the traffic plan that wants it (phase 19 [UL-46])
		long tariff = PianoComune.has(PianoTraffico.Misura.SOSTA_CARA) ? SostaPagamento.HOUR * 3 / 2 : SostaPagamento.HOUR;
		long spent = SPENT.get(p.getUUID()), price = Math.min(tariff, SostaPagamento.DAY_CAP - spent);
		if (price <= 0) {
			p.sendOverlayMessage(Component.translatable("trapani_mafia.sosta.tetto").withStyle(ChatFormatting.GRAY));
			return InteractionResult.SUCCESS;
		}
		if (!EconomyService.pay(p, price, "trapani_mafia.ledger.sosta", "trapani_mafia.controparte.comune")) {
			p.sendOverlayMessage(Component.translatable("trapani_mafia.sosta.soldi").withStyle(ChatFormatting.RED));
			return InteractionResult.SUCCESS;
		}
		SPENT.put(p.getUUID(), spent + price);
		double until = Math.max(tickets.di(city.getServer()).getOrDefault(p.getUUID(), now), now) + price / (double) tariff;
		Map<UUID, Double> all = new HashMap<>(tickets.di(city.getServer()));
		all.values().removeIf(t -> t < now); // those that are over
		all.put(p.getUUID(), until);
		tickets.salva(city.getServer(), Map.copyOf(all));
		city.playSound(null, p.blockPosition(), SoundEvents.NOTE_BLOCK_HAT.value(), SoundSource.BLOCKS, 0.7f, 1.4f);
		int h = (int) Math.floor(until) % 24, m = (int) Math.round((until - Math.floor(until)) * 60) % 60;
		p.sendOverlayMessage(Component.translatable("trapani_mafia.sosta.tagliando", String.format("%02d:%02d", h, m)).withStyle(ChatFormatting.AQUA));
		return InteractionResult.SUCCESS;
	}

	private static void tick(ServerLevel city) {
		CityRepository.Loaded data = CityRepository.get();
		if (data == null) {
			return;
		}
		long clock = city.getOverworldClockTime(), day = CityCalendar.day(clock);
		double hour = CityCalendar.hour(clock);
		// who gets in finds the ticket under the wiper
		for (ServerPlayer p : city.players()) {
			if (p.getVehicle() instanceof VehicleEntity v && WIPER.remove(v.getUUID())) {
				p.sendSystemMessage(Component.translatable("trapani_mafia.sosta.tergicristallo").withStyle(ChatFormatting.GOLD));
			}
		}
		long hourKey = day * 24 + (long) Math.floor(hour);
		if (hourKey == roundDone || hour < SostaPagamento.FROM || hour >= SostaPagamento.TO) {
			return;
		}
		roundDone = hourKey;
		Viali avenues = Viali.of(data.data());
		for (Entity e : city.getAllEntities()) {
			if (!(e instanceof VehicleEntity v) || v.owner() == null || v.isVehicle() || v.isTaxi()) {
				continue;
			}
			ServerPlayer owner = city.getServer().getPlayerList().getPlayer(v.owner());
			CityLocator.StreetHit hit = CityLocator.nearestStreet(data, v.getX(), v.getZ(), 8);
			if (owner == null || hit == null) {
				continue;
			}
			String street = hit.name() == null ? "" : hit.name();
			if (SostaPagamento.secondRow(hit.distance())) {
				if (SostaPagamento.found(v.getUUID(), hourKey, SostaPagamento.FOUND_DOUBLE) && FINED.add(v.getUUID() + "@doppia@" + day)) {
					Verbali.issue(owner, "doppia_fila", street, SostaPagamento.FINE);
					WIPER.add(v.getUUID());
				}
				continue;
			}
			boolean blue = avenues.carriageway(data.data().roads().indexOf(hit.road()));
			if (!blue || !SostaPagamento.paid(day, hour) || tickets.di(owner.level().getServer()).getOrDefault(owner.getUUID(), Double.NEGATIVE_INFINITY) > day * 24 + hour || resident(owner, v)) {
				continue;
			}
			if (SostaPagamento.found(v.getUUID(), hourKey, SostaPagamento.FOUND_UNPAID) && FINED.add(v.getUUID() + "@sosta@" + day)) {
				Verbali.issue(owner, "sosta", street, SostaPagamento.FINE);
				WIPER.add(v.getUUID());
			}
		}
	}

	/** Whether the stalls of a street are the blue ones of the avenues, paid by the meter. */
	static boolean blue(CityRepository.Loaded data, CityLocator.StreetHit hit) {
		return hit != null && Viali.of(data.data()).carriageway(data.data().roads().indexOf(hit.road()));
	}

	/**
	 * An officer looks at the parked car of a player (phase 19 [UL-44]): "doppia_fila", "sosta" or null when it is in order; the ticket is written once a day
	 * for a car, by whoever finds it first.
	 */
	static String inspect(ServerLevel city, VehicleEntity v, ServerPlayer owner) {
		CityRepository.Loaded data = CityRepository.get();
		CityLocator.StreetHit hit = data == null ? null : CityLocator.nearestStreet(data, v.getX(), v.getZ(), 8);
		if (hit == null) {
			return null;
		}
		long clock = city.getOverworldClockTime(), day = CityCalendar.day(clock);
		double hour = CityCalendar.hour(clock);
		String kind = SostaPagamento.secondRow(hit.distance()) ? "doppia_fila" : blue(data, hit) && SostaPagamento.paid(day, hour)
				&& tickets.di(owner.level().getServer()).getOrDefault(owner.getUUID(), Double.NEGATIVE_INFINITY) <= day * 24 + hour && !resident(owner, v) ? "sosta" : null;
		if (kind != null && FINED.add(v.getUUID() + (kind.equals("sosta") ? "@sosta@" : "@doppia@") + day)) {
			Verbali.issue(owner, kind, hit.name() == null ? "" : hit.name(), SostaPagamento.FINE);
			WIPER.add(v.getUUID());
		}
		return kind;
	}

	/** The residents' permit: who parks by the family home does not pay. */
	private static boolean resident(ServerPlayer owner, VehicleEntity v) {
		Resident mother = Acqua.mother(owner);
		return mother != null && Math.hypot(mother.home().doorX() - v.getX(), mother.home().doorZ() - v.getZ()) < 60;
	}

	static String money(long cents) {
		return Money.format(cents);
	}
}
