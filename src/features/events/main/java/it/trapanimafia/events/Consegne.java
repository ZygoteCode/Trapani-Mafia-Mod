package it.trapanimafia.events;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.trapanimafia.core.DelMondo;
import it.trapanimafia.core.Riparo;
import net.minecraft.core.UUIDUtil;
import java.util.ArrayList;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.commands.arguments.StringArgument;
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

	/** An order on its way: who brings it, to whom, what it has cost, until when, and where they were when they ordered it. */
	record Ordine(UUID rider, UUID player, String what, long day, long cents, double until, int x, int z) {
		static final Codec<Ordine> CODEC = RecordCodecBuilder.create(i -> i.group(UUIDUtil.STRING_CODEC.fieldOf("rider").forGetter(Ordine::rider), UUIDUtil.STRING_CODEC.fieldOf("player").forGetter(Ordine::player),
				Codec.STRING.fieldOf("what").forGetter(Ordine::what), Codec.LONG.fieldOf("day").forGetter(Ordine::day), Codec.LONG.fieldOf("cents").forGetter(Ordine::cents), Codec.DOUBLE.fieldOf("until").forGetter(Ordine::until),
				Codec.INT.fieldOf("x").forGetter(Ordine::x), Codec.INT.fieldOf("z").forGetter(Ordine::z)).apply(i, Ordine::new));
	}

	/** The orders that have been paid for: saved, so that nobody loses a dinner by closing the game. */
	private static DelMondo<List<Ordine>> orders;
	/** Where who has ordered is now, by the one who brings it. */
	private static final Map<UUID, int[]> DOVE = new ConcurrentHashMap<>();
	private static List<UUID> riders = List.of();
	private static Object ridersOf;

	private Consegne() {
	}

	static void register() {
		orders = new DelMondo<>("consegne", Ordine.CODEC.listOf(), List.of());
		Programme.register(Consegne::duty);
		TrapaniCommands.contribute((root, context) -> root.then(Commands.literal("ordina")
				.then(Commands.argument("piatto", StringArgument.word()).suggests(TrapaniCommands.suggerisce((c, b) -> {
					MENU.keySet().forEach(b::suggest);
					return b.buildFuture();
				})).executes(c -> {
					order(c.getSource().getPlayerOrException(), StringArgument.getString(c, "piatto"));
					return 1;
				}))));
		Riparo.server(server -> {
			if (server.getTickCount() % 40 == 37 && !orders.di(server).isEmpty()) {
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
		List<Ordine> all = orders.di(p.level().getServer());
		List<UUID> free = riders().stream().filter(id -> all.stream().noneMatch(o -> o.rider.equals(id))).toList();
		if (free.isEmpty() || hour < 11 || hour + WAIT >= 23.5) {
			p.sendSystemMessage(Component.translatable("trapani_mafia.consegne.chiuso").withStyle(ChatFormatting.GRAY));
			return;
		}
		if (!EconomyService.pay(p, dish.cents(), "trapani_mafia.ledger.consegna", "trapani_mafia.controparte.consegne")) {
			p.sendSystemMessage(Component.translatable("trapani_mafia.consegne.soldi", Money.format(dish.cents())).withStyle(ChatFormatting.RED));
			return;
		}
		List<Ordine> now = new ArrayList<>(all);
		now.add(new Ordine(free.getFirst(), p.getUUID(), what, CityCalendar.day(clock), dish.cents(), hour + WAIT, p.getBlockX(), p.getBlockZ()));
		orders.salva(p.level().getServer(), List.copyOf(now));
		p.sendSystemMessage(Component.translatable("trapani_mafia.consegne.preso", Money.format(dish.cents())).withStyle(ChatFormatting.GOLD));
	}

	private static Programme.Duty duty(Resident r, long day, double hour) {
		for (Ordine o : orders == null ? List.<Ordine>of() : orders.noto()) {
			if (o.rider.equals(r.id()) && o.day == day && hour < o.until) {
				int[] at = DOVE.getOrDefault(o.rider, new int[] {o.x, o.z});
				return new Programme.Duty(Activity.WORK, at[0] + 1, at[1]);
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
		List<Ordine> left = new ArrayList<>(orders.di(server));
		for (Ordine o : orders.di(server)) {
			ServerPlayer p = server.getPlayerList().getPlayer(o.player);
			if (o.day != day || hour >= o.until) {
				if (p != null) { // who is away has the money back when they are here again
					left.remove(o);
					DOVE.remove(o.rider);
					orders.salva(server, List.copyOf(left));
					EconomyService.earn(p, o.cents, false, "trapani_mafia.ledger.consegna_rimborso", "trapani_mafia.controparte.consegne");
					p.sendSystemMessage(Component.translatable("trapani_mafia.consegne.mancata").withStyle(ChatFormatting.GRAY));
				}
				continue;
			}
			if (p == null || p.level() != city) {
				continue;
			}
			DOVE.put(o.rider, new int[] {p.getBlockX(), p.getBlockZ()});
			if (!city.getEntitiesOfClass(CittadinoEntity.class, p.getBoundingBox().inflate(3), e -> o.rider.equals(e.residentId())).isEmpty()) {
				left.remove(o);
				DOVE.remove(o.rider);
				Piatto dish = MENU.get(o.what);
				ItemStack stack = new ItemStack(dish.item().get(), dish.count());
				if (!p.getInventory().add(stack)) {
					p.drop(stack, false, net.minecraft.util.Prediction.SERVER_ONLY);
				}
				Resident rider = ResidentsFeature.resident(o.rider);
				p.sendSystemMessage(Component.translatable("trapani_mafia.consegne.arrivata", rider == null ? "" : rider.identity().firstName()).withStyle(ChatFormatting.GREEN));
			}
		}
		if (left.size() != orders.di(server).size()) {
			orders.salva(server, List.copyOf(left));
		}
	}
}
