package it.trapanimafia.provincia;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.core.ModLang;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.economy.Money;
import it.trapanimafia.personaggi.CitizenAccessories;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Abito;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.Paesani;
import it.trapanimafia.residents.sim.Programme;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.live.Mercati;
import it.trapanimafia.world.live.OpenGround;
import it.trapanimafia.world.live.Pieces;
import it.trapanimafia.world.live.SetUps;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Prediction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * The food feast of each town (phase 20 [PV-27]): one evening a year, of what the place grows or cooks. The great pot, the tables with the paper cloth, the bandstand; three of the town at the
 * stove, half the town about them. One buys a plate, or gives a hand and carries the plates to the others: ten of them make an evening for the Pro Loco. The days and the names are of the game.
 */
public final class Sagre implements DialogueOptions.Provider {
	private static final String KEY = "trapani_mafia.sagre.";
	public static final double APRE = 18.5, CHIUDE = 23.2;
	private static final long PIATTO = 400;
	static final int PIATTI = 10, IN_MANO = 3;

	/** One: the town, the day of the cycle, what one eats there (the item, without its namespace). */
	public record Sagra(String comune, int ciclo, String cibo) {
		public boolean on(long day) {
			return CityCalendar.cycleDay(day) == ciclo;
		}
	}

	/** Fridays, Saturdays and Sundays; never on the day of the patron, never two of neighbours together. San Vito has its own festival. */
	public static final List<Sagra> TUTTE = List.of(new Sagra("calatafimi_segesta", 4, "arance"), new Sagra("salemi", 5, "busiate_pesto"), new Sagra("marsala", 6, "cassatella"), new Sagra("gibellina", 11, "pecorino"), new Sagra("buseto_palizzolo", 5, "ricotta"),
			new Sagra("misiliscemi", 11, "pane_cunzato"), new Sagra("castelvetrano", 12, "pane_cunzato"), new Sagra("paceco", 12, "busiate_pesto"), new Sagra("castellammare_del_golfo", 13, "cannolo"), new Sagra("pantelleria", 13, "olive_condite"), new Sagra("favignana", 13, "cuscus_pesce"),
			new Sagra("alcamo", 18, "melone_giallo"), new Sagra("santa_ninfa", 18, "pecorino"), new Sagra("mazara_del_vallo", 19, "cuscus_pesce"), new Sagra("petrosino", 19, "pomodori"), new Sagra("vita", 19, "mostarda"), new Sagra("salaparuta", 20, "mostarda"), new Sagra("valderice", 20, "cassatella"),
			new Sagra("partanna", 25, "olive_condite"), new Sagra("custonaci", 26, "cannolo"), new Sagra("campobello_di_mazara", 26, "olive_condite"), new Sagra("poggioreale", 27, "ricotta"), new Sagra("erice", 27, "frutta_martorana"));

	/** Who carries plates: where, how many are in the hands and how many have been taken to somebody. */
	private static final class Turno {
		final Sagra sagra;
		final long day;
		int inMano, serviti;
		final Set<UUID> chi = new HashSet<>();

		Turno(Sagra sagra, long day) {
			this.sagra = sagra;
			this.day = day;
		}
	}

	private static final Map<UUID, Turno> TURNI = new HashMap<>();
	private static final it.trapanimafia.core.Oggi FATTO = new it.trapanimafia.core.Oggi("sagra");

	private Sagre() {
	}

	static void register() {
		SetUps.register((SetUps.Around) Sagre::cose);
		Paesani.register(Sagre::duty);
		DialogueOptions.register(new Sagre());
		UseBlockCallback.EVENT.register((player, level, hand, hit) -> hand == InteractionHand.MAIN_HAND && player instanceof ServerPlayer p && level instanceof ServerLevel city && city.dimension() == TrapaniWorld.LEVEL
				&& nome(city.getBlockState(hit.getBlockPos())).equals("pentolone_sagra") ? pentola(city, p) : InteractionResult.PASS);
		ServerTickEvents.END_LEVEL_TICK.register(level -> {
			if (level.dimension() == TrapaniWorld.LEVEL && level.getGameTime() % 10 == 3) {
				tick(level);
			}
		});
	}

	public static Sagra di(String comune) {
		return TUTTE.stream().filter(s -> s.comune.equals(comune)).findFirst().orElse(null);
	}

	/** The next day, from one on, on which a town has its feast; -1 for none. */
	public static long prossima(String comune, long day) {
		Sagra s = di(comune);
		return s == null ? -1 : day + Math.floorMod((long) s.ciclo - CityCalendar.cycleDay(day), (long) CityCalendar.CYCLE);
	}

	private static String nome(BlockState s) {
		return BuiltInRegistries.BLOCK.getKey(s.getBlock()).getPath();
	}

	// ------------------------------------------------------------------ what is put up

	/** About where: in the middle of the market place, where there is room; else the middle of the town. */
	public static int[] centro(String comune) {
		Mercati.Mercato m = Mercati.di(comune);
		if (m == null) {
			return Piazze.centro(comune);
		}
		int[] a = m.banchi().getFirst(), b = m.banchi().getLast();
		return new int[] {(a[0] + b[0]) / 2, (a[2] + b[2]) / 2};
	}

	private static List<SetUps.SetUp> cose(long day, int x0, int z0, int side) {
		List<SetUps.SetUp> out = new ArrayList<>();
		for (Sagra s : TUTTE) {
			int[] at = centro(s.comune);
			if (!s.on(day) || at[0] < x0 || at[0] >= x0 + side || at[1] < z0 || at[1] >= z0 + side) {
				continue;
			}
			if (CityRepository.ready(at[0], at[1]) == null) {
				return null;
			}
			out.addAll(allestimenti(s));
		}
		return out;
	}

	/** Everything of one: the pot, five tables with their benches, the strings of lights, a stall of what the town makes, the bandstand. */
	public static List<SetUps.SetUp> allestimenti(Sagra s) {
		String name = SetUps.FAR + "sagra/" + s.comune + "/";
		int[] at = centro(s.comune);
		List<SetUps.SetUp> out = new ArrayList<>();
		out.add(posto(name + "pentola", at, 0, 60, (x, y, z, way) -> new Pieces().add("pentolone_sagra", x, y, z, way)));
		for (int k = 0; k < 5; k++) {
			out.add(posto(name + "tavola/" + k, at, 5 + k * 3, 80, (x, y, z, way) -> {
				int dx = way == 1 ? 1 : way == 3 ? -1 : 0, dz = way == 2 ? 1 : way == 0 ? -1 : 0;
				return new Pieces().add("tavolata_sagra", x, y, z, way).add("panca_sagra", x + dx, y, z + dz, way).add("panca_sagra", x - dx, y, z - dz, way);
			}));
		}
		for (int k = 0; k < 4; k++) { // the lights over it all: a string between two poles
			out.add(posto(name + "luci/" + k, at, 3 + k * 4, 80, (x, y, z, way) -> {
				Pieces p = new Pieces();
				int dx = way == 0 || way == 2 ? 1 : 0, dz = 1 - dx, face = dx == 1 ? 0 : 1;
				for (int n = 0; n < 8; n++) {
					if (n == 0 || n == 7) {
						for (int h = 0; h < 5; h++) {
							p.add("luminaria_palo", x + dx * n, y + h, z + dz * n, face);
						}
					} else {
						p.add("luminaria_fila", x + dx * n, y + 4, z + dz * n, face);
					}
				}
				return p;
			}));
		}
		out.add(posto(name + "banco", at, 7, 80, (x, y, z, way) -> new Pieces().add("bancarella_olive", x, y, z, way)));
		out.add(posto(name + "cassa_armonica", at, 16, 90, (x, y, z, way) -> new Pieces().add("cassa_armonica", x, y, z, way)));
		return out;
	}

	@FunctionalInterface
	private interface Fa {
		Pieces di(int x, int y, int z, int way);
	}

	private static SetUps.SetUp posto(String id, int[] about, int near, int far, Fa make) {
		List<Supplier<Map<BlockPos, BlockState>>> places = new ArrayList<>();
		for (int r = near; r < far; r += r < 20 ? 2 : 4) {
			for (int k = 0; k < (r == 0 ? 1 : 12); k++) {
				double a = (k + Math.floorMod(CityHash.mix(id.hashCode() + r * 31L), 100L) / 100.0) / 12 * Math.PI * 2;
				int x = about[0] + (int) Math.round(Math.cos(a) * r), z = about[1] + (int) Math.round(Math.sin(a) * r), way = Math.floorMod(id.hashCode() + k, 4);
				places.add(() -> {
					CityRepository.Loaded data = CityRepository.at(x, z);
					if (data == null || !OpenGround.free(data.data(), data.index(), x, z, OpenGround.Where.PEOPLE)) {
						return Map.of();
					}
					Map<BlockPos, BlockState> blocks = make.di(x, CityTerrain.streetY(x, z) + 1, z, way).blocks();
					return blocks.keySet().stream().allMatch(p -> OpenGround.free(data.data(), data.index(), p.getX(), p.getZ(), OpenGround.Where.PEOPLE)) ? blocks : Map.of();
				});
			}
		}
		return new SetUps.SetUp(id, about[0], about[1], 16, CHIUDE + 0.6, places.getFirst(), places.subList(1, places.size()));
	}

	// ------------------------------------------------------------------ who is there

	private static BlockPos pentola(String comune) {
		return SetUps.posto(SetUps.FAR + "sagra/" + comune + "/pentola");
	}

	private static Programme.Duty duty(Resident r, long day, double hour) {
		if (hour < APRE || hour >= CHIUDE || r.identity().age() < 4) {
			return null;
		}
		String town = Paesani.town(r.id());
		Sagra s = town == null ? null : di(town);
		BlockPos pot = s == null || !s.on(day) ? null : pentola(town);
		if (pot == null || Math.hypot(r.home().doorX() - pot.getX(), r.home().doorZ() - pot.getZ()) > 1_600) {
			return null;
		}
		// a household goes together, for an hour and a half or more
		long h = CityHash.mix(r.home().household() * 131L + day * 7);
		double from = APRE + Math.floorMod(h >>> 8, 100L) / 100.0 * 3;
		if (Math.floorMod(h, 100L) >= 46 || hour < from || hour >= from + 1.4 + Math.floorMod(h >>> 20, 100L) / 100.0) {
			return null;
		}
		double a = Math.floorMod(h >>> 28, 6L) / 6.0 * Math.PI * 2;
		return new Programme.Duty(Activity.MARKET, pot.getX() + (int) Math.round(Math.cos(a) * 6), pot.getZ() + (int) Math.round(Math.sin(a) * 6));
	}

	// ------------------------------------------------------------------ the pot and the plates

	private static Sagra qui(ServerPlayer p, long day) {
		for (Sagra s : TUTTE) {
			int[] at = centro(s.comune);
			if (s.on(day) && Math.hypot(p.getX() - at[0], p.getZ() - at[1]) < 160) {
				return s;
			}
		}
		return null;
	}

	private static InteractionResult pentola(ServerLevel city, ServerPlayer p) {
		long clock = city.getOverworldClockTime(), day = CityCalendar.day(clock);
		double hour = CityCalendar.hour(clock);
		Sagra s = qui(p, day);
		if (s == null) {
			return InteractionResult.PASS;
		}
		Turno t = TURNI.get(p.getUUID());
		if (hour < APRE || hour >= CHIUDE) {
			p.sendOverlayMessage(Component.translatable(KEY + "non_ancora", CityCalendar.clock(APRE)).withStyle(ChatFormatting.GRAY));
		} else if (t != null) {
			t.inMano = Math.min(IN_MANO, PIATTI - t.serviti);
			city.playSound(null, p.blockPosition(), SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.6f, 0.8f);
			p.sendOverlayMessage(Component.translatable(KEY + "presi", t.inMano, t.serviti, PIATTI).withStyle(ChatFormatting.YELLOW));
		} else if (!EconomyService.pay(p, PIATTO, "trapani_mafia.ledger.sagra", Comuni.of(s.comune).nome())) {
			p.sendOverlayMessage(Component.translatable("trapani_mafia.justice.no_money"));
		} else {
			da(p, s);
			p.sendOverlayMessage(Component.translatable(KEY + "piatto", Money.format(PIATTO)).withStyle(ChatFormatting.GREEN));
		}
		return InteractionResult.SUCCESS;
	}

	private static void da(ServerPlayer p, Sagra s) {
		p.getInventory().placeItemBackInInventory(new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.fromNamespaceAndPath("trapani_mafia", s.cibo))), Prediction.SERVER_ONLY);
	}

	private static void tick(ServerLevel city) {
		long clock = city.getOverworldClockTime(), day = CityCalendar.day(clock);
		double hour = CityCalendar.hour(clock);
		boolean open = hour >= APRE - 0.5 && hour < CHIUDE;
		if (city.getGameTime() % 40 == 3) {
			Set<String> on = new HashSet<>();
			for (Sagra s : TUTTE) {
				BlockPos pot = open && s.on(day) ? pentola(s.comune) : null;
				if (pot != null) {
					on.add("sagra/" + s.comune);
					Volontari.tiene(city, "sagra/" + s.comune, pot.getX(), pot.getZ(), 3, true, (e, k) -> CitizenAccessories.part(e, k == 2 ? Abito.CAMERIERE : Abito.CUOCO, null, null, null, k == 0 ? Gesto.SERVE : null));
				}
			}
			Volontari.soltanto("sagra/", on);
		}
		for (Iterator<Map.Entry<UUID, Turno>> i = TURNI.entrySet().iterator(); i.hasNext(); ) {
			Map.Entry<UUID, Turno> e = i.next();
			Turno t = e.getValue();
			ServerPlayer p = city.getServer().getPlayerList().getPlayer(e.getKey());
			if (p == null || t.day != day || hour >= CHIUDE || qui(p, day) != t.sagra) {
				i.remove();
				if (p != null) {
					p.sendSystemMessage(Component.translatable(KEY + "lasciato", t.serviti).withStyle(ChatFormatting.GRAY));
				}
				continue;
			}
			if (t.inMano == 0) {
				continue;
			}
			for (CittadinoEntity who : city.getEntitiesOfClass(CittadinoEntity.class, p.getBoundingBox().inflate(1.6, 1, 1.6), n -> n.resident() != null && n.resident().activity == Activity.MARKET && !t.chi.contains(n.resident().id()))) {
				serve(city, p, t, who);
				break;
			}
			if (t.serviti >= PIATTI) {
				i.remove();
				FATTO.put(p.getUUID(), day);
				da(p, t.sagra);
				p.sendSystemMessage(Component.translatable(KEY + "finito", PIATTI, Comuni.of(t.sagra.comune).nome()).withStyle(ChatFormatting.GREEN));
				Associazioni.fatto(p, t.sagra.comune, Associazioni.Tipo.PROLOCO);
			}
		}
	}

	private static void serve(ServerLevel city, ServerPlayer p, Turno t, CittadinoEntity who) {
		Resident r = who.resident();
		t.chi.add(r.id());
		t.inMano--;
		t.serviti++;
		r.relation(p.getUUID()).changeAffinity(2);
		who.face(p, 60);
		city.playSound(null, who.blockPosition(), SoundEvents.VILLAGER_YES, SoundSource.NEUTRAL, 0.4f, 1f + (t.serviti % 4) * 0.07f);
		if (t.serviti % 3 == 1) {
			String key = KEY + "grazie." + t.serviti / 3 % 4;
			who.say(ModLang.text(ModLang.SICILIAN, key), ModLang.text(ModLang.ITALIAN, key), ModLang.text(ModLang.ENGLISH, key), 90);
		}
		p.sendOverlayMessage(Component.translatable(KEY + (t.inMano == 0 && t.serviti < PIATTI ? "torna" : "servito"), t.serviti, PIATTI).withStyle(ChatFormatting.WHITE));
	}

	// ------------------------------------------------------------------ giving a hand

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		if (npc.distanceTo(p) <= 8 && Volontari.posto("sagra/", r.id()) != null && !TURNI.containsKey(p.getUUID()) && FATTO.getOrDefault(p.getUUID(), Long.MIN_VALUE) != CityCalendar.day(npc.level().getOverworldClockTime())) {
			out.add(new DialogueOptions.Option("sagra_aiuto", Component.translatable(KEY + "opzione"), 12));
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		long day = CityCalendar.day(npc.level().getOverworldClockTime());
		Sagra s = id.equals("sagra_aiuto") && Volontari.posto("sagra/", r.id()) != null ? qui(p, day) : null;
		if (s == null || TURNI.containsKey(p.getUUID()) || FATTO.getOrDefault(p.getUUID(), Long.MIN_VALUE) == day) {
			return null;
		}
		TURNI.put(p.getUUID(), new Turno(s, day));
		p.sendSystemMessage(Component.translatable(KEY + "comincia", IN_MANO, PIATTI).withStyle(ChatFormatting.YELLOW));
		String key = KEY + "dice." + r.identity().index() % 2;
		return DialogueOptions.Reply.of(Spoken.of(ModLang.text(ModLang.SICILIAN, key), ModLang.text(ModLang.ITALIAN, key), ModLang.text(ModLang.ENGLISH, key), "comune"));
	}
}
