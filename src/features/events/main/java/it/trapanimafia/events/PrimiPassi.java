package it.trapanimafia.events;

import it.trapanimafia.food.FoodFeature;
import it.trapanimafia.phone.PhoneData;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.vehicles.VehicleEntity;
import it.trapanimafia.vehicles.VehicleType;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.TrapaniWorld;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * The first steps (phase 16 [NC-94]): not a tutorial with arrows, but six things that people of Trapani do, ticked off in the phone when they are really
 * done: a coffee at the bar, introducing oneself to somebody, the evening walk on the Corso, an arancina, a ride on the bus, the sea from the Mura di
 * Tramontana. At the end a cassatella, a welcome from the town.
 */
public final class PrimiPassi {
	/** A step: its id (translation key {@code trapani_mafia.primi_passi.<id>}) and what makes it done. */
	public enum Passo {
		CAFFE(p -> used(p, FoodFeature.CAFFE)),
		NOME(PrimiPassi::introduced),
		CORSO(p -> nearStreet(p, "Corso Vittorio Emanuele", 30)),
		ARANCINA(p -> used(p, FoodFeature.ARANCINA)),
		AUTOBUS(p -> p.getVehicle() instanceof VehicleEntity v && (v.kind() == VehicleType.AUTOBUS || v.kind() == VehicleType.MINIBUS)),
		MURA(p -> onTheWalls(p.getX(), p.getZ()));

		final Predicate<ServerPlayer> done;

		Passo(Predicate<ServerPlayer> done) {
			this.done = done;
		}

		public String id() {
			return name().toLowerCase(java.util.Locale.ROOT);
		}
	}

	private PrimiPassi() {
	}

	static void register() {
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % 40 == 23) {
				tick(server);
			}
		});
	}

	private static boolean used(ServerPlayer p, net.minecraft.world.item.Item item) {
		return p.getStats().getValue(Stats.ITEM_USED.get(item)) > 0;
	}

	/** Somebody of the town introduced: a resident among the contacts, the family apart. */
	private static boolean introduced(ServerPlayer p) {
		for (PhoneData.Contact c : PhoneService.data(p).contacts()) {
			if (!c.professionKey().startsWith("trapani_mafia.family.role.") && c.residentId().length() == 36) {
				try {
					UUID.fromString(c.residentId());
					return true;
				} catch (IllegalArgumentException e) {
					// a number, not a person
				}
			}
		}
		return false;
	}

	private static boolean nearStreet(ServerPlayer p, String name, int within) {
		CityRepository.Loaded city = CityRepository.get();
		int[] mid = city == null ? null : city.streetMidpointNear(name, p.getBlockX(), p.getBlockZ(), within);
		return mid != null && Math.hypot(mid[0] - p.getX(), mid[1] - p.getZ()) <= within;
	}

	/** On the Mura di Tramontana: along the walls between the Bastione Imperiale and the Bastione Conca. */
	static boolean onTheWalls(double x, double z) {
		double ax = -1014, az = 22, bx = -788, bz = -8;
		double dx = bx - ax, dz = bz - az, t = Math.clamp(((x - ax) * dx + (z - az) * dz) / (dx * dx + dz * dz), 0, 1);
		return Math.hypot(ax + t * dx - x, az + t * dz - z) < 18;
	}

	public static List<String> done(ServerPlayer p) {
		List<String> d = p.getAttached(EventsFeature.PRIMI_PASSI);
		return d == null ? List.of() : d;
	}

	private static void tick(MinecraftServer server) {
		ServerLevel city = TrapaniWorld.level(server);
		if (city == null) {
			return;
		}
		for (ServerPlayer p : city.players()) {
			List<String> done = done(p);
			if (done.size() >= Passo.values().length) {
				continue;
			}
			for (Passo s : Passo.values()) {
				if (done.contains(s.id()) || !s.done.test(p)) {
					continue;
				}
				List<String> next = new ArrayList<>(done);
				next.add(s.id());
				p.setAttached(EventsFeature.PRIMI_PASSI, List.copyOf(next));
				done = next;
				city.playSound(null, p.blockPosition(), SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.PLAYERS, 0.6f, 1.4f);
				p.sendSystemMessage(Component.translatable("trapani_mafia.primi_passi.fatto", Component.translatable("trapani_mafia.primi_passi." + s.id()),
						next.size(), Passo.values().length).withStyle(ChatFormatting.GREEN));
				if (next.size() == Passo.values().length) {
					ItemStack gift = new ItemStack(FoodFeature.CASSATELLA);
					if (!p.getInventory().add(gift)) {
						p.drop(gift, false, net.minecraft.util.Prediction.SERVER_ONLY);
					}
					p.sendSystemMessage(Component.translatable("trapani_mafia.primi_passi.finito").withStyle(ChatFormatting.GOLD));
				}
			}
		}
	}
}
