package it.trapanimafia.usi.quartiere;

import it.trapanimafia.TrapaniMafiaMod;
import it.trapanimafia.arredi.Tocco;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.economy.Money;
import it.trapanimafia.personaggi.Accessorio;
import it.trapanimafia.realestate.InServizio;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.bottega.Periferia;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.city.CityFeatures.Building;
import it.trapanimafia.world.city.CityFeatures.Lot;
import it.trapanimafia.world.live.OpenGround;
import it.trapanimafia.world.live.Pieces;
import it.trapanimafia.world.live.SetUps;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Prediction;
import net.minecraft.util.Util;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * The shopping centre outside the town (phase 22 [CO-26]), «Quattro Venti e Mezzo»: the totem by the entrance, the trolleys, the gate, and a sheet with its shops, all together, a little cheaper and a
 * little sadder. On Sundays it is full. The hours and what it takes from the old town are in {@link Periferia}. Server thread, but for the search of the place.
 */
public final class Centro {
	private static final String K = "trapani_mafia.centro_commerciale.";

	/** One of its shops: chains of nobody, called by what they sell. */
	record Reparto(String id, List<Negozio.Merce> merce) {
	}

	private static Negozio.Merce m(String what, long cents) {
		return new Negozio.Merce(what.contains(":") ? what : "trapani_mafia:" + what, cents);
	}

	static final List<Reparto> REPARTI = List.of(new Reparto("spesa", List.of(m("minecraft:bread", 90), m("busiate", 120), m("salsa_pomodoro", 110), m("minecraft:apple", 30), m("minecraft:milk_bucket", 160), m("caffe_macinato", 290))),
			new Reparto("abiti", List.of(m("maglia_righe", 1_050), m("sandali", 1_350), m("scarpe_ginnastica", 2_900), m("camicia_sarde", 1_700))), new Reparto("casa", List.of(m("minecraft:bucket", 390), m("minecraft:lantern", 950), m("minecraft:shears", 560),
					m("minecraft:white_carpet", 210))), new Reparto("giochi", List.of(m("pallone", 240), m("bambola_pezza", 1_450), m("trenino_legno", 1_850), m("gioco_oca", 1_200))),
			new Reparto("occhi", List.of(m("occhiali_sole", 1_900), m("orologio_polso", 7_400))));

	/** Where it is: a step out of its door, which way it looks; free bits of ground about it. */
	record Luogo(int x, int z, int dx, int dz, List<int[]> liberi) {
	}

	private static volatile Luogo dove;
	private static volatile boolean chiesto;

	private Centro() {
	}

	public static void register() {
		SetUps.register(day -> {
			Luogo l = dove();
			return l == null ? List.of() : cose(l);
		});
		Tocco.on((p, city, pos, state) -> {
			Pagine.mostra(p, "centro_commerciale:");
			return true;
		}, "totem_quattroventi", "varco_negozio", "carrelli_spesa");
		Pagine.register("centro_commerciale", new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				return scheda(p, about);
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				Centro.tasto(p, action);
			}
		});
		ServerTickEvents.END_LEVEL_TICK.register(level -> {
			if (level.dimension() == TrapaniWorld.LEVEL && level.getGameTime() % 40 == 11) {
				gente(level);
			}
		});
	}

	private static MutableComponent t(String key, Object... args) {
		return Component.translatable(K + key, args);
	}

	private static Luogo dove() {
		CityRepository.Loaded city = CityRepository.get();
		if (dove == null && city != null && !chiesto) {
			chiesto = true;
			Util.backgroundExecutor().execute(() -> {
				try {
					dove = cerca(city);
				} catch (RuntimeException e) {
					TrapaniMafiaMod.LOGGER.warn("Centro commerciale", e);
				}
			});
		}
		return dove;
	}

	/** The door of the building nearest to where the centre is said to be. Any thread. */
	static Luogo cerca(CityRepository.Loaded city) {
		Lot best = null;
		double near = 90;
		for (int b : city.index().buildings(Periferia.X - 90, Periferia.Z - 90, Periferia.X + 90, Periferia.Z + 90)) {
			Building bd = city.data().buildings().get(b);
			if (bd.shape().areaSquareMetres() < 1_500 || bd.name() >= 0) {
				continue;
			}
			for (Lot l : bd.lots()) {
				double d = Math.hypot(l.doorX() - Periferia.X, l.doorZ() - Periferia.Z);
				if (l.doorX() != Integer.MIN_VALUE && d < near) {
					near = d;
					best = l;
				}
			}
		}
		if (best == null) {
			return null;
		}
		int[] side = CityTerrain.doorSide(city.data(), city.index(), best.doorX(), best.doorZ());
		int dx = side == null ? 0 : side[0], dz = side == null ? 1 : side[1], x = best.doorX() + 2 * dx, z = best.doorZ() + 2 * dz;
		List<int[]> free = new ArrayList<>();
		for (int r = 1; r <= 14; r++) {
			for (int k = 0; k < 8 * r; k++) {
				int ex = k < 2 * r ? -r + k : k < 4 * r ? r : k < 6 * r ? r - (k - 4 * r) : -r, ez = k < 2 * r ? -r : k < 4 * r ? -r + (k - 2 * r) : k < 6 * r ? r : r - (k - 6 * r);
				if (OpenGround.free(city.data(), city.index(), x + ex, z + ez, OpenGround.Where.ANYWHERE)) {
					free.add(new int[] {x + ex, z + ez, CityTerrain.streetY(x + ex, z + ez)});
				}
			}
		}
		return new Luogo(x, z, dx, dz, List.copyOf(free));
	}

	static int verso(Luogo l) {
		return l.dx == 1 ? 1 : l.dx == -1 ? 3 : l.dz == 1 ? 2 : 0;
	}

	private static SetUps.SetUp posa(String id, List<int[]> places, int from, Function<int[], Pieces> what) {
		List<Supplier<Map<BlockPos, BlockState>>> all = new ArrayList<>();
		for (int k = from; k < places.size() && all.size() < 40; k++) {
			int[] at = places.get(k);
			all.add(() -> what.apply(at).blocks());
		}
		int[] first = places.get(Math.min(from, places.size() - 1));
		return new SetUps.SetUp(id, first[0], first[1], 0, 24, all.getFirst(), List.copyOf(all.subList(1, all.size())));
	}

	static List<SetUps.SetUp> cose(Luogo l) {
		if (l.liberi.size() < 60) {
			return List.of();
		}
		int way = verso(l);
		return List.of(posa("centro/totem", l.liberi, 40, at -> new Pieces().add("totem_quattroventi", at[0], at[2] + 1, at[1], way)), posa("centro/carrelli", l.liberi, 6, at -> new Pieces().add("carrelli_spesa", at[0], at[2] + 1, at[1], way)),
				posa("centro/carrelli2", l.liberi, 14, at -> new Pieces().add("carrelli_spesa", at[0], at[2] + 1, at[1], way)), posa("centro/varco", l.liberi, 0, at -> new Pieces().add("varco_negozio", at[0], at[2] + 1, at[1], way)));
	}

	private static long giorno(ServerPlayer p) {
		return CityCalendar.day(p.level().getServer().overworld().getOverworldClockTime());
	}

	private static double ora(ServerPlayer p) {
		return CityCalendar.hour(p.level().getServer().overworld().getOverworldClockTime());
	}

	private static Component nome(String id) {
		return new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse(id))).getHoverName();
	}

	private static Pagina scheda(ServerPlayer p, String about) {
		Pagina.Penna w = new Pagina.Penna().titolo(Component.literal(Periferia.NOME)).testo(t("testo"));
		if (!Periferia.aperto(giorno(p), ora(p))) {
			return w.avviso(t("chiuso")).pagina("centro_commerciale");
		}
		if (CityCalendar.weekday(giorno(p)) == 6) {
			w.piccolo(t("domenica"));
		}
		for (Reparto r : REPARTI) {
			w.riga().titolo(t("reparto." + r.id));
			for (int k = 0; k < r.merce.size(); k++) {
				w.tasto(Component.translatable("trapani_mafia.quartiere.compra", nome(r.merce.get(k).cosa()), Money.format(r.merce.get(k).cent())), "centro_commerciale:compra:" + r.id + ":" + k);
			}
		}
		return w.pagina("centro_commerciale");
	}

	private static void tasto(ServerPlayer p, String action) {
		String[] w = action.split(":");
		Luogo l = dove;
		if (w.length != 3 || !w[0].equals("compra") || !w[2].matches("\\d") || l == null || Math.hypot(p.getX() - l.x, p.getZ() - l.z) > 40 || !Periferia.aperto(giorno(p), ora(p))) {
			return;
		}
		Reparto r = REPARTI.stream().filter(q -> q.id.equals(w[1])).findFirst().orElse(null);
		int k = Integer.parseInt(w[2]);
		if (r == null || k >= r.merce.size()) {
			return;
		}
		if (!EconomyService.pay(p, r.merce.get(k).cent(), "trapani_mafia.ledger.centro_commerciale", Periferia.NOME)) {
			p.sendSystemMessage(Component.translatable("trapani_mafia.home.no_money", Money.format(r.merce.get(k).cent())).withStyle(ChatFormatting.RED));
			return;
		}
		p.getInventory().placeItemBackInInventory(new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse(r.merce.get(k).cosa()))), Prediction.SERVER_ONLY);
		p.level().playSound(null, p.blockPosition(), Banco.CASSA, SoundSource.PLAYERS, 0.35f, 1);
	}

	/** Who goes in and out with the bags: three on a weekday, nine on a Sunday. */
	private static void gente(ServerLevel city) {
		Luogo l = dove;
		long clock = city.getServer().overworld().getOverworldClockTime(), day = CityCalendar.day(clock);
		if (l == null || l.liberi.size() < 60 || !Periferia.aperto(day, CityCalendar.hour(clock)) || city.players().stream().noneMatch(p -> Math.hypot(p.getX() - l.x, p.getZ() - l.z) < 72)) {
			return;
		}
		int many = CityCalendar.weekday(day) == 6 ? 9 : 3;
		for (int n = 0; n < many; n++) {
			int[] at = l.liberi.get(Math.floorMod(17 + n * 23 + (int) (city.getGameTime() / 600) * 7, l.liberi.size()));
			CittadinoEntity e = InServizio.tiene(city, "centro/" + n, at[0], at[1], null, n % 3 == 2 ? null : Accessorio.BUSTA_NEGOZIO, r -> r.identity().age() >= 16 && r.identity().age() <= 75);
			if (e != null && (city.getGameTime() / 40 + n) % 7 == 0) {
				e.gesture(n % 2 == 0 ? Gesto.GUARDA_OROLOGIO : Gesto.CHIACCHIERA);
			}
		}
	}
}
