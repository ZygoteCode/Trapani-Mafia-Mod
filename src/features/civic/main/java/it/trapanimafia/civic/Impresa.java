package it.trapanimafia.civic;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.dialogue.Dialogue;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.factions.FactionsFeature;
import it.trapanimafia.factions.Profile;
import it.trapanimafia.phone.NewsDesk;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.model.Census;
import it.trapanimafia.residents.sim.Programme;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.live.FalceNuova;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The confiscated firm that resists (phase 10 [5]; docs/studi/MAFIA_E_ANTIMAFIA.md, 6.5): the concrete works «Falce Nuova», an invention of the game, taken from
 * an organisation and run by a judicial administrator, lose their orders to a silent boycott. They need five orders a cycle to hold: the loads the players buy at
 * the office, the builders the players persuade to buy there (each counts every cycle), the Comune when the committee of free trade is strong. A cycle that holds
 * and the former workers found a cooperative: the works pass to the recycling of the rubble of demolitions, the plaque changes, the town reads it in the paper. A
 * cycle that does not hold is told too, and the boycott goes on. Never a reward in money for the player: a load costs what it costs.
 */
final class Impresa implements DialogueOptions.Provider {
	static final String FIRM = "Calcestruzzi Falce Nuova", COOPERATIVE = "Cooperativa Falce Nuova";
	/** Orders a cycle for the works to hold. */
	static final int NEEDED = 5;
	/** A load of concrete, and later of recycled aggregates. */
	static final long LOAD_CENTS = 9_000, RECYCLED_CENTS = 6_000;
	/** How many work there. */
	static final int WORKERS = 5;
	/** The committee support from which the Comune too buys there. */
	static final int COMUNE_SUPPORT = 20;

	/** The register: orders of this cycle, which cycle, whether the cooperative exists (since when), the builders who buy there, who ordered today. */
	record Data(int orders, long cycle, boolean cooperative, long founded, int lean, List<String> clients, Map<String, Long> ordered) {
		static final Data EMPTY = new Data(0, Long.MIN_VALUE, false, Long.MIN_VALUE, 0, List.of(), Map.of());
		static final Codec<Data> CODEC = RecordCodecBuilder.create(i -> i.group(
				Codec.INT.optionalFieldOf("orders", 0).forGetter(Data::orders),
				Codec.LONG.optionalFieldOf("cycle", Long.MIN_VALUE).forGetter(Data::cycle),
				Codec.BOOL.optionalFieldOf("cooperative", false).forGetter(Data::cooperative),
				Codec.LONG.optionalFieldOf("founded", Long.MIN_VALUE).forGetter(Data::founded),
				Codec.INT.optionalFieldOf("lean", 0).forGetter(Data::lean),
				Codec.STRING.listOf().optionalFieldOf("clients", List.of()).forGetter(Data::clients),
				Codec.unboundedMap(Codec.STRING, Codec.LONG).optionalFieldOf("ordered", Map.of()).forGetter(Data::ordered)
		).apply(i, Data::new));

		Data ordered(String player, long day) {
			Map<String, Long> m = new HashMap<>(ordered);
			m.put(player, day);
			return new Data(orders + 1, cycle, cooperative, founded, lean, clients, Map.copyOf(m));
		}

		Data client(String resident) {
			if (clients.contains(resident)) {
				return this;
			}
			List<String> l = new ArrayList<>(clients);
			l.add(resident);
			return new Data(orders, cycle, cooperative, founded, lean, List.copyOf(l), ordered);
		}

		/** The cycle closes: with enough orders the cooperative is born; else one more lean cycle. */
		Data close(long now, int total, long day) {
			if (cooperative) {
				return new Data(0, now, true, founded, lean, clients, Map.of());
			}
			return holds(total) ? new Data(0, now, true, day, lean, clients, Map.of()) : new Data(0, now, false, founded, lean + 1, clients, Map.of());
		}
	}

	/** Whether the orders of a cycle are enough for the works to hold. */
	static boolean holds(int total) {
		return total >= NEEDED;
	}

	private static long leanDay = Long.MIN_VALUE, foundedDay = Long.MIN_VALUE;
	private static List<UUID> workers = List.of();
	private static Object workersOf;
	private static long plaqueChecked = Long.MIN_VALUE;

	static void register() {
		DialogueOptions.register(new Impresa());
		Programme.register(Impresa::duty);
		NewsDesk.addSpecial(day -> day == foundedDay ? "trapani_mafia.news.special.falce_cooperativa"
				: day == leanDay ? "trapani_mafia.news.special.falce_boicottaggio"
				: CityCalendar.cycleDay(day) == 2 && day < CityCalendar.CYCLE * 3L ? "trapani_mafia.news.special.falce_ordini" : null);
	}

	static Data data(MinecraftServer server) {
		Data d = server.overworld().getAttached(CivicFeature.IMPRESA);
		return d == null ? Data.EMPTY : d;
	}

	private static void save(MinecraftServer server, Data d) {
		server.overworld().setAttached(CivicFeature.IMPRESA, d);
	}

	/** Every five seconds: the close of the cycle, the plaque. */
	static void tick(MinecraftServer server) {
		ServerLevel city = TrapaniWorld.level(server);
		if (city == null) {
			return;
		}
		long day = CityCalendar.day(city.getOverworldClockTime()), cycle = Math.floorDiv(day, (long) CityCalendar.CYCLE);
		Data d = data(server);
		if (d.cycle() == Long.MIN_VALUE) {
			save(server, d = new Data(0, cycle, false, Long.MIN_VALUE, 0, List.of(), Map.of()));
		} else if (d.cycle() != cycle) {
			boolean was = d.cooperative();
			int total = total(server, d);
			Data next = d.close(cycle, total, day);
			save(server, next);
			if (!was && next.cooperative()) {
				founded(server, day);
			} else if (!next.cooperative()) {
				leanDay = day;
			}
			d = next;
		}
		if (server.getTickCount() - plaqueChecked >= 200) {
			plaqueChecked = server.getTickCount();
			plaque(city, d);
		}
	}

	/** The orders of the cycle: the loads, the builders who buy there, the Comune when the committee is strong. */
	static int total(MinecraftServer server, Data d) {
		return d.orders() + d.clients().size() + (Committee.data(server).support() >= COMUNE_SUPPORT ? 1 : 0);
	}

	private static void founded(MinecraftServer server, long day) {
		foundedDay = day;
		for (ServerPlayer p : server.getPlayerList().getPlayers()) {
			PhoneService.notify(p, Component.literal(COOPERATIVE), "falce", Component.translatable("trapani_mafia.impresa.cooperativa"));
		}
	}

	/** The five who work there: the workers of the town whose number comes first, the same every time. */
	static synchronized List<UUID> workers() {
		Census census = ResidentsFeature.census();
		if (census == null) {
			return List.of();
		}
		if (workersOf != census) {
			workersOf = census;
			workers = census.residents().stream()
					.filter(r -> r.alive && (r.profession() == Profession.OPERAIO || r.profession() == Profession.MURATORE) && r.identity().age() >= 22 && r.identity().age() <= 62)
					.sorted(Comparator.comparingLong((Resident r) -> CityHash.mix(r.id().getLeastSignificantBits() ^ 0xFA1CEL)))
					.limit(WORKERS).map(Resident::id).toList();
		}
		return workers;
	}

	/** Monday to Saturday from 7 to half past three, in the yard: also when there is nothing to do. */
	private static Programme.Duty duty(Resident r, long day, double hour) {
		int at = workers().indexOf(r.id());
		if (at < 0 || CityCalendar.weekday(day) == 6 || CityCalendar.holiday(day) || hour < 7 || hour >= 15.5) {
			return null;
		}
		int[] post = FalceNuova.POSTS[at % FalceNuova.POSTS.length];
		return new Programme.Duty(Activity.WORK, post[0], post[1]);
	}

	// ------------------------------------------------------------------ the plaque

	static List<String> plaqueText(boolean cooperative) {
		return cooperative ? List.of("COOPERATIVA FALCE NUOVA", "bene confiscato", "inerti riciclati", "soci: gli ex dipendenti")
				: List.of("CALCESTRUZZI FALCE NUOVA", "bene confiscato", "amministrazione giudiziaria", "si accettano ordini");
	}

	/** The plaque on the office wall, beside the door: put there and written again when the works change hands. */
	private static void plaque(ServerLevel city, Data d) {
		int x = FalceNuova.PLAQUE_X, z = FalceNuova.PLAQUE_Z;
		if (city.getChunkSource().getChunkNow(x >> 4, z >> 4) == null) {
			return;
		}
		// the office wall behind: its lowest white block is one over the floor
		int start = it.trapanimafia.world.CityTerrain.standY(FalceNuova.GATE_X, FalceNuova.GATE_Z) - 6, floor = Integer.MIN_VALUE;
		for (int y = start; y < start + 14; y++) {
			if (city.getBlockState(new BlockPos(x, y, z - 1)).is(Blocks.CONCRETE.pick(net.minecraft.world.item.DyeColor.WHITE))) {
				floor = y - 1;
				break;
			}
		}
		if (floor == Integer.MIN_VALUE) {
			return;
		}
		Block block = it.trapanimafia.arredi.ArrediInterni.all().get("targa_restituita");
		BlockPos at = new BlockPos(x, floor + FalceNuova.PLAQUE_Y, z);
		if (block == null) {
			return;
		}
		if (!city.getBlockState(at).is(block)) {
			if (!city.getBlockState(at).isAir()) {
				return;
			}
			city.setBlock(at, block.defaultBlockState().setValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING, Direction.SOUTH), Block.UPDATE_ALL);
		}
		List<String> want = plaqueText(d.cooperative());
		if (city.getBlockEntity(at) instanceof it.trapanimafia.arredi.ScrittaEntity words && !words.lines().equals(want)) {
			words.write(want, 0, "");
		}
	}

	// ------------------------------------------------------------------ the conversations

	private static long day(ServerPlayer p) {
		return CityCalendar.day(p.level().getOverworldClockTime());
	}

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		if (npc.distanceTo(p) > 8) {
			return;
		}
		Data d = data(p.level().getServer());
		if (workers().contains(r.id()) && FalceNuova.inside(npc.getX(), npc.getZ())) {
			if (d.ordered().getOrDefault(p.getUUID().toString(), Long.MIN_VALUE) != day(p)) {
				out.add(new DialogueOptions.Option("falce_ordine", Component.translatable(d.cooperative() ? "trapani_mafia.impresa.opzione_riciclati"
						: "trapani_mafia.impresa.opzione_carico", it.trapanimafia.economy.Money.format(d.cooperative() ? RECYCLED_CENTS : LOAD_CENTS)), 40));
			}
			out.add(new DialogueOptions.Option("falce_come_va", Component.translatable("trapani_mafia.impresa.opzione_come_va"), 30));
			return;
		}
		Resident.Relation rel = r.relationOrNull(p.getUUID());
		if (!d.cooperative() && r.profession() == Profession.MURATORE && !d.clients().contains(r.id().toString()) && rel != null && rel.affinity >= 10) {
			out.add(new DialogueOptions.Option("falce_cliente", Component.translatable("trapani_mafia.impresa.opzione_cliente"), 25));
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		MinecraftServer server = p.level().getServer();
		Data d = data(server);
		switch (id) {
			case "falce_ordine" -> {
				long cents = d.cooperative() ? RECYCLED_CENTS : LOAD_CENTS;
				if (!EconomyService.pay(p, cents, "trapani_mafia.ledger.falce", d.cooperative() ? COOPERATIVE : FIRM)) {
					p.sendOverlayMessage(Component.translatable("trapani_mafia.impresa.niente_soldi"));
					return DialogueOptions.Reply.of(Dialogue.say(npc, r, p, "falce_nuova", null).orElse(null));
				}
				save(server, d.ordered(p.getUUID().toString(), day(p)));
				give(p, d.cooperative() ? "minecraft:gravel" : "trapani_mafia:cemento_vista", 16);
				if (d.cooperative()) {
					give(p, "minecraft:cobblestone", 16);
				}
				r.relation(p.getUUID()).changeAffinity(3);
				ResidentsFeature.markDirty();
				p.sendSystemMessage(Component.translatable("trapani_mafia.impresa.ordinato", total(server, data(server)), NEEDED).withStyle(ChatFormatting.GREEN));
				return DialogueOptions.Reply.of(Dialogue.say(npc, r, p, "falce_nuova_ordine", null).orElse(null));
			}
			case "falce_come_va" -> {
				p.sendSystemMessage(Component.translatable(d.cooperative() ? "trapani_mafia.impresa.stato_cooperativa" : "trapani_mafia.impresa.stato",
						total(server, d), NEEDED, d.clients().size()).withStyle(ChatFormatting.GRAY));
				return DialogueOptions.Reply.of(Dialogue.say(npc, r, p, d.cooperative() ? "falce_nuova_cooperativa" : "falce_nuova", null).orElse(null));
			}
			case "falce_cliente" -> {
				Resident.Relation rel = r.relation(p.getUUID());
				if (rel.affinity < 25) {
					rel.changeAffinity(1);
					ResidentsFeature.markDirty();
					return DialogueOptions.Reply.of(Dialogue.say(npc, r, p, "falce_nuova_ci_penso", null).orElse(null));
				}
				save(server, d.client(r.id().toString()));
				rel.remember("falce_nuova");
				FactionsFeature.setProfile(p, FactionsFeature.profile(p).withReputation(Profile.CITY, 2));
				ResidentsFeature.markDirty();
				p.sendSystemMessage(Component.translatable("trapani_mafia.impresa.cliente", r.fullName()).withStyle(ChatFormatting.GREEN));
				return DialogueOptions.Reply.of(Dialogue.say(npc, r, p, "falce_nuova_cliente", null).orElse(null));
			}
			default -> {
				return null;
			}
		}
	}

	private static void give(ServerPlayer p, String item, int count) {
		ItemStack stack = new ItemStack(BuiltInRegistries.ITEM.getValue(net.minecraft.resources.Identifier.parse(item)), count);
		if (!p.getInventory().add(stack)) {
			p.drop(stack, false, net.minecraft.util.Prediction.SERVER_ONLY);
		}
	}
}
