package it.trapanimafia.provincia.fuoco;

import com.mojang.serialization.Codec;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.DelMondo;
import it.trapanimafia.core.Oggi;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.factions.FactionsFeature;
import it.trapanimafia.factions.Profile;
import it.trapanimafia.personaggi.Accessorio;
import it.trapanimafia.personaggi.CitizenAccessories;
import it.trapanimafia.provincia.ProvinciaServer;
import it.trapanimafia.provincia.StatoProvincia;
import it.trapanimafia.provincia.Volontari;
import it.trapanimafia.provincia.fuoco.Catasto.Area;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.residents.model.Abito;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.usi.Usi;
import it.trapanimafia.world.CityLocator;
import it.trapanimafia.world.CityLocator.StreetHit;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.live.Pieces;
import it.trapanimafia.world.live.SetUps;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Util;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * What comes after a fire (phase 26 [VF-16, VF-17]): the board by the road with what the law says of that ground, the two who inquire with their five numbered cards, and from the third day on the stakes where one plants again. The trees
 * stay: a sapling in its tube, a young tree, a tree. Server thread.
 */
public final class DopoIncendio {
	private static final String K = "trapani_mafia.dopo.";
	/** From how many days after the fire one plants, for how many; how many stakes there are; how old a tree is when it changes. */
	static final int PIANTARE_DA = 3, PIANTARE_FINO = 28, PALETTI = 12, GIOVANE = 9, CRESCIUTO = 28;
	private static final double VISTA = 130;

	private static DelMondo<List<Area>> aree;
	private static DelMondo<Map<String, Long>> piante;
	private static final Oggi INDAGATO = new Oggi("indagine");
	/** What stands now, by name; the cards each has read, by area; how many each has planted today. */
	private static final Set<String> MESSI = new HashSet<>();
	private static final Map<String, Set<Integer>> LETTI = new HashMap<>();
	private static final Map<UUID, Integer> OGGI = new HashMap<>();
	private static long giorno = Long.MIN_VALUE;

	private DopoIncendio() {
	}

	static void register() {
		aree = new DelMondo<>("aree_bruciate", Area.CODEC.listOf(), List.of());
		piante = new DelMondo<>("rimboschimento", Codec.unboundedMap(Codec.STRING, Codec.LONG), Map.of());
		ServerTickEvents.END_LEVEL_TICK.register(level -> {
			if (level.dimension() == TrapaniWorld.LEVEL && level.getGameTime() % 40 == 23) {
				tick(level);
			}
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			MESSI.clear();
			LETTI.clear();
			OGGI.clear();
			giorno = Long.MIN_VALUE;
		});
		Usi.on((p, city, pos, state) -> {
			Area a = vicina(city, pos, 60, o -> Math.hypot(o.px() - pos.getX(), o.pz() - pos.getZ()));
			if (a != null) {
				Pagine.mostra(p, "catasto:" + a.id());
			}
			return a != null;
		}, "cartello_bosco");
		Usi.on(DopoIncendio::pianta, "paletto_bosco");
		Usi.on(DopoIncendio::reperto, "reperto_1", "reperto_2", "reperto_3", "reperto_4", "reperto_5");
		Pagine.register("catasto", new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				Area a = di(p, about);
				return a == null ? Pagina.VUOTA : PaginaDopo.cartello(a, CityCalendar.day(p.level().getOverworldClockTime()), piantate(p.level().getServer(), a), PALETTI,
						a.cartellini(CityCalendar.day(p.level().getOverworldClockTime()), CityCalendar.hour(p.level().getOverworldClockTime())));
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				Area a = di(p, about);
				if (a != null && action.equals("paletti")) {
					int[] at = paletti(a).get(5);
					GrandeEvento.meta(p, at[0], at[1], K + "meta.paletti");
				} else if (a != null && action.equals("indagine")) {
					GrandeEvento.meta(p, a.ox(), a.oz(), K + "indagine");
				}
			}
		});
		Pagine.register("causa", new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				Area a = di(p, about);
				return a == null ? Pagina.VUOTA : PaginaDopo.causa(a, INDAGATO.get(p.getUUID() + "/" + a.id()));
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				Area a = di(p, about);
				if (a != null && INDAGATO.get(p.getUUID() + "/" + a.id()) == null && letti(p, a).size() == Causa.CARTELLINI) {
					conclude(p, a, action);
				}
			}
		});
	}

	private static Area di(ServerPlayer p, String id) {
		return aree.di(p.level().getServer()).stream().filter(a -> String.valueOf(a.id()).equals(id)).findFirst().orElse(null);
	}

	private static Area vicina(ServerLevel city, BlockPos pos, double within, java.util.function.ToDoubleFunction<Area> far) {
		return aree.di(city.getServer()).stream().filter(a -> far.applyAsDouble(a) < within).min(java.util.Comparator.comparingDouble(far)).orElse(null);
	}

	/** The area a piece of ground lies in on a day, or null: for who sells it. */
	public static Area vincolo(double x, double z, double within, long day) {
		return aree == null ? null : Catasto.su(aree.noto(), x, z, within, day);
	}

	// ------------------------------------------------------------------ it is out

	/** A fire is out: its ground is written down. The road by which one comes to it is looked for aside. */
	static void spento(ServerLevel city, Incendio f, long seed, boolean wood, long day, double hour) {
		if (f.ettari() < Catasto.MINIMO) {
			return;
		}
		double[] heart = f.cuore();
		double most = 0;
		for (int i = 0; i < f.state.length; i++) {
			if (f.state[i] == Incendio.BRUCIATA) {
				double[] m = f.middle(i);
				most = Math.max(most, Math.hypot(m[0] - heart[0], m[1] - heart[1]));
			}
		}
		int radius = (int) Math.ceil(most), hx = (int) heart[0], hz = (int) heart[1], ox = f.ox, oz = f.oz, id = f.id;
		double hectares = f.ettari();
		String town = f.comune, name = Fuochi.contrada(heart);
		Util.backgroundExecutor().execute(() -> {
			int[] at = null;
			try {
				at = strada(hx, hz, radius);
			} catch (RuntimeException e) {
				it.trapanimafia.TrapaniMafiaMod.LOGGER.warn("Terra bruciata a {}", town, e);
			}
			int[] by = at == null ? new int[] {ox, oz, 2} : at;
			city.getServer().execute(() -> {
				List<Area> all = aree.di(city.getServer());
				int free = Math.max(id, all.stream().mapToInt(Area::id).max().orElse(0) + 1);
				aree.salva(city.getServer(), Catasto.scrivi(all, new Area(free, town, name, hx, hz, radius, by[0], by[1], by[2], ox, oz, day, hour, hectares, seed, wood), day));
			});
		});
	}

	/** Where the board stands: beside the nearest road, looking at it: {x, z, way}. */
	public static int[] strada(int x, int z, int radius) {
		CityRepository.Loaded data = CityRepository.at(x, z);
		StreetHit hit = data == null ? null : CityLocator.nearestStreet(data, x, z, radius + 420);
		if (hit == null) {
			return null;
		}
		double dx = x - hit.x(), dz = z - hit.z(), n = Math.max(1, Math.hypot(dx, dz)), half = hit.road().widthDm() / 20.0;
		for (double off = half + 2.5; off < half + 9; off += 1) {
			int bx = (int) Math.floor(hit.x() + dx / n * off), bz = (int) Math.floor(hit.z() + dz / n * off);
			if (CityTerrain.land(data, bx, bz) && !CityTerrain.built(data.data(), data.index(), bx, bz)) {
				return new int[] {bx, bz, Math.abs(dx) > Math.abs(dz) ? dx > 0 ? 3 : 1 : dz > 0 ? 0 : 2};
			}
		}
		return null;
	}

	// ------------------------------------------------------------------ what stands there

	/** The places of the stakes: along the way one walks in from the board, four steps one from the other, as in an orchard. Pure. */
	public static List<int[]> paletti(Area a) {
		double dx = a.x() - a.px(), dz = a.z() - a.pz(), n = Math.max(1, Math.hypot(dx, dz)), far = Math.max(6, n - a.raggio() * 0.75);
		double ux = dx / n, uz = dz / n;
		List<int[]> out = new ArrayList<>();
		for (int k = 0; k < PALETTI; k++) {
			double along = far + k / 4 * 4.4, side = (k % 4 - 1.5) * 4.4 + (k / 4 % 2) * 2.2;
			int h = CityHash.at(a.id(), k, 0xA1B);
			out.add(new int[] {(int) Math.floor(a.px() + ux * along - uz * side + (h % 3 - 1)), (int) Math.floor(a.pz() + uz * along + ux * side + ((h >> 4) % 3 - 1))});
		}
		return out;
	}

	/** The places of the cards round the point where it began. Pure. */
	public static int[] cartellino(Area a, int k) {
		double t = k * Math.PI * 2 / Causa.CARTELLINI + (a.id() % 7) * 0.4, r = 2.2 + (k * 3 + a.id()) % 4;
		return new int[] {(int) Math.floor(a.ox() + Math.cos(t) * r), (int) Math.floor(a.oz() + Math.sin(t) * r)};
	}

	private static void mette(Map<String, SetUps.SetUp> now, String id, String piece, int x, int z, int way) {
		List<Supplier<Map<BlockPos, BlockState>>> others = new ArrayList<>();
		for (int[] d : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}, {1, 1}, {-1, -1}, {2, 0}, {0, 2}, {-2, 0}, {0, -2}}) {
			others.add(() -> new Pieces().add(piece, x + d[0], CityTerrain.standY(x + d[0], z + d[1]), z + d[1], way).blocks());
		}
		now.put(id, new SetUps.SetUp(id, x, z, 0, 24, () -> new Pieces().add(piece, x, CityTerrain.standY(x, z), z, way).blocks(), others));
	}

	/** What a planted tree is after so many days. */
	public static String albero(long age) {
		return age < GIOVANE ? "piantina_tubo" : age < CRESCIUTO ? "alberello_giovane" : "alberello_cresciuto";
	}

	private static void tick(ServerLevel city) {
		long clock = city.getOverworldClockTime(), day = CityCalendar.day(clock);
		double hour = CityCalendar.hour(clock);
		if (day != giorno) {
			giorno = day;
			OGGI.clear();
		}
		Map<String, SetUps.SetUp> now = new HashMap<>();
		Map<String, Long> grown = piante.di(city.getServer());
		for (Area a : aree.di(city.getServer())) {
			boolean near = city.players().stream().anyMatch(p -> Math.hypot(p.getX() - a.px(), p.getZ() - a.pz()) < VISTA || Math.hypot(p.getX() - a.ox(), p.getZ() - a.oz()) < VISTA || Math.hypot(p.getX() - a.x(), p.getZ() - a.z()) < VISTA + a.raggio());
			if (!near || day < a.giorno()) {
				continue;
			}
			String id = "dopo/" + a.id();
			if (day - a.giorno() < CityCalendar.CYCLE * 2L && (day > a.giorno() || hour > a.ora() + 1)) {
				mette(now, id + "/cartello", "cartello_bosco", a.px(), a.pz(), a.way());
			}
			if (a.cartellini(day, hour)) {
				for (int k = 0; k < Causa.CARTELLINI; k++) {
					int[] at = cartellino(a, k);
					mette(now, id + "/reperto/" + k, "reperto_" + (k + 1), at[0], at[1], k % 4);
				}
				Volontari.tiene(city, "indagine/" + a.id(), a.ox() + 4, a.oz() + 1, 2, true, (e, k) -> {
					e.setTarget(a.ox() + (k == 0 ? 4 : -4), a.oz() + (k == 0 ? 1 : -2), e.activity(), 0);
					CitizenAccessories.part(e, k == 0 ? Abito.FORESTALE : Abito.POMPIERE, null, k == 0 ? Accessorio.TACCUINO : Accessorio.MACCHINA_FOTOGRAFICA, null, k == 0 ? Gesto.SCRIVE : Gesto.FOTOGRAFA);
					e.getLookControl().setLookAt(a.ox() + 0.5, e.getEyeY() - 1.4, a.oz() + 0.5);
				});
			} else {
				Volontari.tiene(city, "indagine/" + a.id(), a.ox(), a.oz(), 0, false, (e, k) -> {
				});
			}
			if (a.bosco() || a.ettari() > 2.5) {
				long gone = day - a.giorno();
				List<int[]> stakes = paletti(a);
				for (int k = 0; k < stakes.size(); k++) {
					int[] at = stakes.get(k);
					Long since = grown.get(a.id() + "/" + k);
					if (since != null) {
						mette(now, id + "/pianta/" + k + "/" + albero(day - since), albero(day - since), at[0], at[1], k % 4);
					} else if (gone >= PIANTARE_DA && gone <= PIANTARE_FINO) {
						mette(now, id + "/paletto/" + k, "paletto_bosco", at[0], at[1], 0);
					}
				}
			}
		}
		for (String old : List.copyOf(MESSI)) {
			if (!now.containsKey(old)) {
				SetUps.toglie(old);
				MESSI.remove(old);
			}
		}
		now.forEach((id, s) -> {
			SetUps.add(s);
			MESSI.add(id);
		});
	}

	// ------------------------------------------------------------------ one plants again

	private static int piantate(net.minecraft.server.MinecraftServer server, Area a) {
		return (int) piante.di(server).keySet().stream().filter(k -> k.startsWith(a.id() + "/")).count();
	}

	private static boolean pianta(ServerPlayer p, ServerLevel city, BlockPos pos, BlockState state) {
		for (Area a : aree.di(city.getServer())) {
			List<int[]> stakes = paletti(a);
			for (int k = 0; k < stakes.size(); k++) {
				String key = a.id() + "/" + k;
				BlockPos there = SetUps.posto("dopo/" + a.id() + "/paletto/" + k);
				if (there == null || there.getX() != pos.getX() || there.getZ() != pos.getZ() || piante.di(city.getServer()).containsKey(key)) {
					continue;
				}
				Map<String, Long> all = new HashMap<>(piante.di(city.getServer()));
				all.keySet().removeIf(o -> aree.di(city.getServer()).stream().noneMatch(q -> o.startsWith(q.id() + "/")));
				all.put(key, CityCalendar.day(city.getOverworldClockTime()));
				piante.salva(city.getServer(), Map.copyOf(all));
				SetUps.toglie("dopo/" + a.id() + "/paletto/" + k);
				MESSI.remove("dopo/" + a.id() + "/paletto/" + k);
				p.swing(net.minecraft.world.InteractionHand.MAIN_HAND, net.minecraft.world.item.component.SwingAnimation.DEFAULT, true);
				city.playSound(null, pos, SoundEvents.HOE_TILL, SoundSource.BLOCKS, 1f, 0.9f);
				int done = piantate(city.getServer(), a), mine = OGGI.merge(p.getUUID(), 1, Integer::sum);
				p.sendOverlayMessage(Component.translatable(K + "piantata." + Math.floorMod(a.id() * 7 + k, 4), done, PALETTI).withStyle(ChatFormatting.GREEN));
				if (mine == 6) {
					FactionsFeature.setProfile(p, FactionsFeature.profile(p).withReputation(Profile.CITY, 3));
					p.sendSystemMessage(Component.translatable(K + "grazie", Comuni.of(a.comune()).nome()).withStyle(ChatFormatting.GREEN));
				}
				if (done == PALETTI) {
					StatoProvincia s = ProvinciaServer.today(city.getServer());
					s.nota(CityCalendar.day(city.getOverworldClockTime()), a.comune(), "rimboschimento", a.contrada());
					s.muovi(a.comune(), Comuni.Problema.INCENDI, 2);
					ProvinciaServer.save(city.getServer());
					p.sendSystemMessage(Component.translatable(K + "tutte").withStyle(ChatFormatting.GOLD));
				}
				return true;
			}
		}
		return false;
	}

	// ------------------------------------------------------------------ who inquires

	private static Set<Integer> letti(ServerPlayer p, Area a) {
		return LETTI.computeIfAbsent(p.getUUID() + "/" + a.id(), k -> new HashSet<>());
	}

	/** A card: what one sees there. After the fifth, the sheet with the three hypotheses. */
	private static boolean reperto(ServerPlayer p, ServerLevel city, BlockPos pos, BlockState state) {
		Area a = vicina(city, pos, 24, o -> Math.hypot(o.ox() - pos.getX(), o.oz() - pos.getZ()));
		if (a == null) {
			return false;
		}
		int k = BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath().charAt("reperto_".length()) - '1';
		Set<Integer> read = letti(p, a);
		boolean first = read.add(k);
		p.sendSystemMessage(Component.translatable(K + "cartellino", k + 1, Component.translatable(K + "reperto." + Causa.cartellini(a.seme()).get(k))).withStyle(first ? ChatFormatting.WHITE : ChatFormatting.GRAY));
		if (first) {
			city.playSound(null, pos, SoundEvents.SPYGLASS_USE, SoundSource.PLAYERS, 0.8f, 1.3f);
		}
		if (read.size() == Causa.CARTELLINI) {
			Pagine.mostra(p, "causa:" + a.id());
		} else {
			p.sendOverlayMessage(Component.translatable(K + "mancano", Causa.CARTELLINI - read.size()));
		}
		return true;
	}

	private static void conclude(ServerPlayer p, Area a, String said) {
		Causa right = Causa.di(a.seme());
		boolean good = said.equals(right.name().toLowerCase(java.util.Locale.ROOT));
		INDAGATO.put(p.getUUID() + "/" + a.id(), good ? 1L : 0L);
		if (good) {
			FactionsFeature.setProfile(p, FactionsFeature.profile(p).withReputation(Profile.CITY, 2));
		}
	}
}
