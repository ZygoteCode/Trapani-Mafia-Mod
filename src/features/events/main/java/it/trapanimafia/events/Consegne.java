package it.trapanimafia.events;

import com.mojang.brigadier.arguments.StringArgumentType;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.TrapaniCommands;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.economy.Money;
import it.trapanimafia.food.FoodFeature;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Census;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.Programme;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.gen.CityHash;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Supplier;

/**
 * Deliveries by hand (phase 16 [NC-62]): from the phone one orders a tray of arancine, a pane cunzato, the busiate for tonight; a delivery boy of the town,
 * on foot, brings it wherever the player is. Paid when ordering; who is not found within two hours gets the money back.
 */
final class Consegne {
	static final double WAIT = 2;

	/** What can be ordered: the thing, how many, the price with the delivery. */
	record Piatto(Supplier<Item> item, int count, long cents) {
	}

	static final Map<String, Piatto> MENU = Map.of(
			"arancine", new Piatto(() -> FoodFeature.ARANCINA, 4, 1_000),
			"pane_cunzato", new Piatto(() -> FoodFeature.PANE_CUNZATO, 2, 1_200),
			"busiate", new Piatto(() -> FoodFeature.BUSIATE_PESTO, 1, 1_400),
			"cannoli", new Piatto(() -> FoodFeature.CANNOLO, 3, 900));

	/** An order on its way. */
	static final class Ordine {
		final UUID rider, player;
		final String what;
		final long day, cents;
		final double until;
		volatile int x, z;

		Ordine(UUID rider, UUID player, String what, long day, long cents, double until, int x, int z) {
			this.rider = rider;
			this.player = player;
			this.what = what;
			this.day = day;
			this.cents = cents;
			this.until = until;
			this.x = x;
			this.z = z;
		}
	}

	private static final List<Ordine> ON_THE_WAY = new CopyOnWriteArrayList<>();
	private static List<UUID> riders = List.of();
	private static Object ridersOf;

	private Consegne() {
	}

	static void register() {
		Programme.register(Consegne::duty);
		TrapaniCommands.contribute((root, context) -> root.then(Commands.literal("ordina")
				.then(Commands.argument("piatto", StringArgumentType.word()).suggests((c, b) -> {
					MENU.keySet().forEach(b::suggest);
					return b.buildFuture();
				}).executes(c -> {
					order(c.getSource().getPlayerOrException(), StringArgumentType.getString(c, "piatto"));
					return 1;
				}))));
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % 40 == 37 && !ON_THE_WAY.isEmpty()) {
				tick(server);
			}
		});
	}

	/** The delivery boys and girls: young people of the town without other work, always the same few. */
	private static synchronized List<UUID> riders() {
		Census census = ResidentsFeature.census();
		if (census == null) {
			return List.of();
		}
		if (ridersOf != census) {
			ridersOf = census;
			riders = census.residents().stream().filter(r -> r.alive && r.faction.isEmpty() && r.identity().age() >= 18 && r.identity().age() <= 30
							&& (r.profession() == Profession.DISOCCUPATO || r.profession() == Profession.STUDENTE))
					.sorted(Comparator.comparingLong(r -> CityHash.mix(r.id().getLeastSignificantBits() ^ 0xC0DE11L))).limit(6).map(Resident::id).toList();
		}
		return riders;
	}

	static void order(ServerPlayer p, String what) {
		Piatto dish = MENU.get(what);
		ServerLevel city = TrapaniWorld.level(p.level().getServer());
		if (dish == null || city == null || p.level() != city) {
			p.sendSystemMessage(Component.translatable("trapani_mafia.consegne.menu", String.join(", ", MENU.keySet())).withStyle(ChatFormatting.GRAY));
			return;
		}
		long clock = city.getOverworldClockTime();
		double hour = CityCalendar.hour(clock);
		List<UUID> free = riders().stream().filter(id -> ON_THE_WAY.stream().noneMatch(o -> o.rider.equals(id))).toList();
		if (free.isEmpty() || hour < 11 || hour + WAIT >= 23.5) {
			p.sendSystemMessage(Component.translatable("trapani_mafia.consegne.chiuso").withStyle(ChatFormatting.GRAY));
			return;
		}
		if (!EconomyService.pay(p, dish.cents(), "trapani_mafia.ledger.consegna", "trapani_mafia.controparte.consegne")) {
			p.sendSystemMessage(Component.translatable("trapani_mafia.consegne.soldi", Money.format(dish.cents())).withStyle(ChatFormatting.RED));
			return;
		}
		ON_THE_WAY.add(new Ordine(free.getFirst(), p.getUUID(), what, CityCalendar.day(clock), dish.cents(), hour + WAIT, p.getBlockX(), p.getBlockZ()));
		p.sendSystemMessage(Component.translatable("trapani_mafia.consegne.preso", Money.format(dish.cents())).withStyle(ChatFormatting.GOLD));
	}

	private static Programme.Duty duty(Resident r, long day, double hour) {
		for (Ordine o : ON_THE_WAY) {
			if (o.rider.equals(r.id()) && o.day == day && hour < o.until) {
				return new Programme.Duty(Activity.WORK, o.x + 1, o.z);
			}
		}
		return null;
	}

	private static void tick(MinecraftServer server) {
		ServerLevel city = TrapaniWorld.level(server);
		if (city == null) {
			return;
		}
		long clock = city.getOverworldClockTime(), day = CityCalendar.day(clock);
		double hour = CityCalendar.hour(clock);
		for (Ordine o : ON_THE_WAY) {
			ServerPlayer p = server.getPlayerList().getPlayer(o.player);
			if (o.day != day || hour >= o.until) {
				ON_THE_WAY.remove(o);
				if (p != null) {
					EconomyService.earn(p, o.cents, false, "trapani_mafia.ledger.consegna_rimborso", "trapani_mafia.controparte.consegne");
					p.sendSystemMessage(Component.translatable("trapani_mafia.consegne.mancata").withStyle(ChatFormatting.GRAY));
				}
				continue;
			}
			if (p == null || p.level() != city) {
				continue;
			}
			o.x = p.getBlockX();
			o.z = p.getBlockZ();
			if (!city.getEntitiesOfClass(CittadinoEntity.class, p.getBoundingBox().inflate(3), e -> o.rider.equals(e.residentId())).isEmpty()) {
				ON_THE_WAY.remove(o);
				Piatto dish = MENU.get(o.what);
				ItemStack stack = new ItemStack(dish.item().get(), dish.count());
				if (!p.getInventory().add(stack)) {
					p.drop(stack, false, net.minecraft.util.Prediction.SERVER_ONLY);
				}
				Resident rider = ResidentsFeature.resident(o.rider);
				p.sendSystemMessage(Component.translatable("trapani_mafia.consegne.arrivata", rider == null ? "" : rider.identity().firstName()).withStyle(ChatFormatting.GREEN));
			}
		}
	}
}
