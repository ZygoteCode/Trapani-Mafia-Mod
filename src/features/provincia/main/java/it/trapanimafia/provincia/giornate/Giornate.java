package it.trapanimafia.provincia.giornate;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.DelMondo;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.factions.FactionsFeature;
import it.trapanimafia.factions.Profile;
import it.trapanimafia.personaggi.CitizenAccessories;
import it.trapanimafia.phone.NewsDesk;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.provincia.Associazioni;
import it.trapanimafia.provincia.Volontari;
import it.trapanimafia.provincia.giornate.Momento.Persona;
import it.trapanimafia.provincia.giornate.Momento.Pezzo;
import it.trapanimafia.provincia.giornate.Momento.Posto;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.live.Pieces;
import it.trapanimafia.world.live.SetUps;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Prediction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.function.Supplier;

/**
 * The days of the province (leftovers of the phases 9 to 25): what {@link Momento} tells is put up on its day, its people stand where they have to, say what they have to say, and whoever comes gives a
 * hand, tastes, listens, walks along, chooses. What one has seen is kept, and the phone says what there is and where. Server thread.
 */
public final class Giornate implements DialogueOptions.Provider {
	static final String K = "trapani_mafia.giornate.";
	/** How the names of its things and of its people begin. */
	static final String NOME = SetUps.FAR + "giornate/", GENTE = "giornate/";
	private static final double VICINO = 72;
	/** How fast a group walks, in blocks for an hour of the town; how near one keeps to it. */
	static final double PASSO = 95, CON_LORO = 18;
	private static final int DA_LONTANO = 4_000;

	/** What somebody is doing somewhere. */
	static final class Turno {
		final Momento m;
		final long day;
		boolean inMano;
		int fatti, visti;
		final Set<Integer> toccati = new HashSet<>();

		Turno(Momento m, long day) {
			this.m = m;
			this.day = day;
		}
	}

	/** Somebody is telling something: since when, how many lines are gone. */
	private static final class Racconto {
		final long da;
		int righe;

		Racconto(long da) {
			this.da = da;
		}
	}

	/** What is kept with the player: what one has seen, the cards one has read, what one has answered and when ("id/k/year"). */
	record Visti(List<String> visti, List<String> schede, List<String> scelte) {
		static final Visti VUOTO = new Visti(List.of(), List.of(), List.of());
		static final Codec<Visti> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.STRING.listOf().optionalFieldOf("visti", List.of()).forGetter(Visti::visti),
				Codec.STRING.listOf().optionalFieldOf("schede", List.of()).forGetter(Visti::schede), Codec.STRING.listOf().optionalFieldOf("scelte", List.of()).forGetter(Visti::scelte)).apply(i, Visti::new));
	}

	/** A message that comes some days after a choice. */
	record Dopo(UUID chi, long giorno, String chiave, String comune) {
		static final Codec<Dopo> CODEC = RecordCodecBuilder.create(i -> i.group(UUIDUtil.CODEC.fieldOf("chi").forGetter(Dopo::chi), Codec.LONG.fieldOf("giorno").forGetter(Dopo::giorno),
				Codec.STRING.fieldOf("chiave").forGetter(Dopo::chiave), Codec.STRING.fieldOf("comune").forGetter(Dopo::comune)).apply(i, Dopo::new));
	}

	/** What is saved; apart, because it can be registered only inside the game. */
	private static final class Salvati {
		static final AttachmentType<Visti> VISTI = AttachmentRegistry.create(TrapaniIds.id("giornate"), b -> b.persistent(Visti.CODEC).copyOnDeath());
	}

	private static DelMondo<List<Dopo>> dopo;
	private static DelMondo<Map<String, Long>> finiti;
	private static final Map<UUID, Turno> TURNI = new HashMap<>();
	private static final Map<String, Racconto> RACCONTI = new HashMap<>();
	private static final Map<String, Integer> PARLATO = new HashMap<>();

	private Giornate() {
	}

	/** What one plays at a moment whose kind is "gioco" (phase 32): by the name it has in the file. The later features bring them. */
	private static final Map<String, java.util.function.BiConsumer<ServerPlayer, Momento>> GIOCHI = new java.util.concurrent.ConcurrentHashMap<>();

	public static void gioco(String name, java.util.function.BiConsumer<ServerPlayer, Momento> begins) {
		GIOCHI.put(name, begins);
	}

	/** Whoever tells the stories of a moment tells its story now, line by line; for whoever is there at the end it is done. */
	public static void narra(ServerLevel city, Momento m) {
		if (m.fare().volte() > 0) {
			RACCONTI.put(m.id(), new Racconto(city.getGameTime()));
		}
	}

	/** The first of those who are there says a line of the moment. */
	public static void dice(ServerLevel city, Momento m, String what, int ticks) {
		List<CittadinoEntity> here = presenti(city, m);
		if (!here.isEmpty()) {
			Spoken.key(m.chiave(what)).aloud(here.getFirst(), ticks);
		}
	}

	/** The name of what is put up as one of the pieces of a moment (SetUps). */
	public static String pezzo(Momento m, int k) {
		return NOME + m.id() + "/" + k;
	}

	/** Those whose children are not to be called back to their places: they are playing (phase 32 [AD-46]). */
	private static final Set<String> LIBERI = new HashSet<>();

	public static void libera(Momento m, boolean free) {
		if (free) {
			LIBERI.add(m.id());
		} else {
			LIBERI.remove(m.id());
		}
	}

	/** Those who are at a moment now, in the order of the file: the grown-ups, the old, the children. */
	public static List<CittadinoEntity> chi(ServerLevel city, Momento m) {
		return presenti(city, m);
	}

	/** Lets another part of the game say when something is there: the restoration that is over, the house that has been given. */
	public static void quando(String name, java.util.function.LongPredicate when) {
		Momento.CONDIZIONI.put(name, when);
	}

	public static void register() {
		it.trapanimafia.TrapaniMafiaMod.LOGGER.debug("Giornate salvate in {}", Salvati.VISTI.identifier());
		dopo = new DelMondo<>("giornate_dopo", Dopo.CODEC.listOf(), List.of());
		finiti = new DelMondo<>("giornate_finite", Codec.unboundedMap(Codec.STRING, Codec.LONG), Map.of());
		ServerLifecycleEvents.SERVER_STARTED.register(s -> Momento.fatti = finiti.di(s));
		ServerLifecycleEvents.SERVER_STOPPED.register(s -> Momento.fatti = Map.of());
		// when the first restoration of the Colombaia is over; the great feast of Calatafimi, when there is the money for it: one year in five
		quando("maestrale", day -> it.trapanimafia.core.CityWeather.of(day) == it.trapanimafia.core.CityWeather.Wind.MAESTRALE);
		quando("colombaia_finita", day -> day >= CityCalendar.CYCLE + 2L + it.trapanimafia.civic.edilizia.CantiereEdile.RESTAURO_DAYS);
		quando("crocifisso", day -> Math.floorMod(Math.floorDiv(day, CityCalendar.CYCLE), 5) == 2);
		// the evening after the great operation of the year, one year in three; the funeral of an invented boss, one in four; a prefect who is moved, one in five
		quando("grande_arresto", day -> Math.floorMod(Math.floorDiv(day, CityCalendar.CYCLE), 3) == 1);
		quando("funerale", day -> Math.floorMod(Math.floorDiv(day, CityCalendar.CYCLE), 4) == 3);
		quando("prefetto", day -> Math.floorMod(Math.floorDiv(day, CityCalendar.CYCLE), 5) == 4);
		// somebody of the town is taken to the cemetery that day; a wedding is held that Saturday (phase 23 [CC-7, CC-8])
		quando("lutto", day -> it.trapanimafia.events.Lutto.funerale(day, 10) != null);
		quando("nozze", day -> it.trapanimafia.events.chiesa.Cerimonie.nozze(day));
		SetUps.register((SetUps.Around) Giornate::cose);
		Identifier first = TrapaniIds.id("giornate");
		UseBlockCallback.EVENT.addPhaseOrdering(first, TrapaniIds.id("usi"));
		UseBlockCallback.EVENT.register(first, Giornate::clic);
		DialogueOptions.register(new Giornate());
		NewsDesk.addSpecial(Giornate::titolo);
		PaginaGiornate.register();
		ServerTickEvents.END_LEVEL_TICK.register(level -> {
			if (level.dimension() == TrapaniWorld.LEVEL && level.getGameTime() % 20 == 7) {
				secondo(level);
			}
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(s -> {
			TURNI.clear();
			LIBERI.clear();
			RACCONTI.clear();
			PARLATO.clear();
		});
	}

	/** The headline of a day, of what deserves one. */
	static String titolo(long day) {
		for (Momento m : Momento.tutti().values()) {
			if (m.giornale() && !m.sempre() && m.on(day)) {
				return m.chiave("giornale");
			}
		}
		return null;
	}

	// ------------------------------------------------------------------ what is put up

	private static List<SetUps.SetUp> cose(long day, int x0, int z0, int side) {
		List<SetUps.SetUp> out = new ArrayList<>();
		for (Momento m : Momento.tutti().values()) {
			if (m.posto() != null && m.on(day)) {
				for (SetUps.SetUp s : allestimento(m)) {
					if (s.x() >= x0 && s.x() < x0 + side && s.z() >= z0 && s.z() < z0 + side) {
						out.add(s);
					}
				}
			}
		}
		return out;
	}

	/** All the pieces of one, each by itself, so that a pole in the way of one does not keep away the others; and the lecterns of a walk. */
	public static List<SetUps.SetUp> allestimento(Momento m) {
		Posto p = m.posto();
		List<SetUps.SetUp> out = new ArrayList<>();
		double from = m.sempre() ? 0 : Math.max(0, m.dalle() - 0.8), to = m.sempre() ? 24 : Math.min(24, m.alle() + 0.4);
		for (int k = 0; k < m.pezzi().size(); k++) {
			Pezzo q = m.pezzi().get(k);
			if (regge(m, q) != null) {
				continue; // it goes up with what holds it
			}
			int[] at = p.cella(q.u(), q.v());
			List<Pezzo> hung = m.pezzi().stream().filter(o -> regge(m, o) == q).toList();
			List<Supplier<Map<BlockPos, BlockState>>> places = new ArrayList<>();
			places.add(() -> {
				Map<BlockPos, BlockState> all = blocchi(m, q, at[0], at[1]);
				if (!hung.isEmpty()) {
					all = new java.util.LinkedHashMap<>(all);
					for (Pezzo o : hung) {
						int[] there = p.cella(o.u(), o.v());
						blocchi(m, o, there[0], there[1]).forEach(all::putIfAbsent);
					}
				}
				return all;
			});
			boolean alone = q.y() == 0 && m.pezzi().stream().noneMatch(o -> o != q && o.y() > 0 && Math.abs(o.u() - q.u()) < 3 && Math.abs(o.v() - q.v()) < 2);
			for (int r = 1; alone && r <= 2; r++) {
				for (int[] d : new int[][] {{r, 0}, {-r, 0}, {0, r}, {0, -r}}) {
					places.add(() -> blocchi(m, q, at[0] + d[0], at[1] + d[1]));
				}
			}
			out.add(new SetUps.SetUp(NOME + m.id() + "/" + k, at[0], at[1], from, to, places.getFirst(), places.subList(1, places.size())));
		}
		for (int k = 0; k < p.punti().size(); k++) {
			int[] at = p.punti().get(k);
			if (m.schede() > k && m.pezzi().stream().noneMatch(q -> q.scheda() >= 0)) {
				List<Supplier<Map<BlockPos, BlockState>>> places = new ArrayList<>();
				for (int[] d : new int[][] {{0, 0}, {1, 0}, {-1, 0}, {0, 1}, {0, -1}, {2, 0}, {-2, 0}, {0, 2}, {0, -2}}) {
					int x = at[0] + d[0], z = at[1] + d[1];
					places.add(() -> new Pieces().add("leggio_visita", x, CityTerrain.standY(x, z), z, at[2]).blocks());
				}
				out.add(new SetUps.SetUp(NOME + m.id() + "/p" + k, at[0], at[1], from, to, places.getFirst(), places.subList(1, places.size())));
			}
		}
		return out;
	}

	/** What holds something that hangs over two blocks high: the nearest piece of its row that stands on the ground (a pole, for a string of bulbs). Null for what stands by itself. Pure. */
	static Pezzo regge(Momento m, Pezzo q) {
		return q.y() < 2 || q.ruolo().startsWith("fondo") ? null : m.pezzi().stream().filter(o -> o.y() == 0 && o.v() == q.v()).min(java.util.Comparator.comparingInt(o -> Math.abs(o.u() - q.u()))).orElse(null);
	}

	private static Map<BlockPos, BlockState> blocchi(Momento m, Pezzo q, int x, int z) {
		Pieces out = new Pieces();
		int way = m.posto().way() + q.giro() & 3;
		if (q.ruolo().equals("fondo")) { // on the bottom of the sea
			CityRepository.Loaded data = CityRepository.at(x, z);
			return data == null || CityTerrain.land(data.data(), x, z) ? Map.of() : out.add(q.nome(), x, CityTerrain.fondale(data.data(), x, z, -60) + 1 + q.y(), z, way).sommersi().blocks();
		}
		int y = CityTerrain.standY(x, z) + q.y();
		if (q.nome().contains(":")) {
			try {
				return out.add(BlockStateParser.parseForBlock(BuiltInRegistries.BLOCK, q.nome(), false).blockState(), x, y, z).blocks();
			} catch (com.mojang.brigadier.exceptions.CommandSyntaxException e) {
				throw new IllegalArgumentException(q.nome(), e);
			}
		}
		return out.add(q.nome(), x, y, z, way).blocks();
	}

	// ------------------------------------------------------------------ who is there

	private static boolean vicino(ServerLevel city, double x, double z) {
		return city.players().stream().anyMatch(p -> Math.hypot(p.getX() - x, p.getZ() - z) < VICINO);
	}

	/** Where the group of a walk is at an hour: {x, z, how far it has gone}; before it leaves at the first stop, after it has arrived at the last. Pure. */
	static double[] gruppo(Momento m, double hour) {
		List<double[]> line = m.posto().linea();
		double gone = Math.max(0, (hour - m.dalle() - 0.4) * PASSO), left = gone;
		for (int k = 1; k < line.size(); k++) {
			double[] a = line.get(k - 1), b = line.get(k);
			double long_ = Math.hypot(b[0] - a[0], b[1] - a[1]);
			if (left <= long_ && long_ > 0) {
				return new double[] {a[0] + (b[0] - a[0]) * left / long_, a[1] + (b[1] - a[1]) * left / long_, gone};
			}
			left -= long_;
		}
		double[] end = line.getLast();
		return new double[] {end[0], end[1], lunga(line)};
	}

	static double lunga(List<double[]> line) {
		double out = 0;
		for (int k = 1; k < line.size(); k++) {
			out += Math.hypot(line.get(k)[0] - line.get(k - 1)[0], line.get(k)[1] - line.get(k - 1)[1]);
		}
		return out;
	}

	private static void secondo(ServerLevel city) {
		long clock = city.getOverworldClockTime(), day = CityCalendar.day(clock), now = city.getGameTime();
		double hour = CityCalendar.hour(clock);
		Set<String> on = new HashSet<>();
		for (Momento m : Momento.tutti().values()) {
			Posto p = m.posto();
			if (p == null || !m.aperto(day, hour)) {
				RACCONTI.remove(m.id());
				continue;
			}
			boolean walks = m.fare().tipo().equals("cammina") && p.linea().size() > 1;
			double[] group = walks ? gruppo(m, hour) : null;
			double x = walks ? group[0] : p.x() + 0.5, z = walks ? group[1] : p.z() + 0.5;
			if (!vicino(city, x, z)) {
				RACCONTI.remove(m.id());
				continue;
			}
			on.add(GENTE + m.id() + "/adulto");
			on.add(GENTE + m.id() + "/anziano");
			on.add(GENTE + m.id() + "/bimbo");
			if (now / 20 % 2 == 0) {
				gente(city, m, "adulto", (int) Math.floor(x), (int) Math.floor(z), walks);
				gente(city, m, "anziano", (int) Math.floor(x), (int) Math.floor(z), walks);
				gente(city, m, "bimbo", (int) Math.floor(x), (int) Math.floor(z), walks);
			}
			if (!m.suono().isEmpty() && now / 20 % 11 == 0) {
				SoundEvent sound = BuiltInRegistries.SOUND_EVENT.getOptional(Identifier.parse(m.suono().contains(":") ? m.suono() : "trapani_mafia:" + m.suono())).orElse(null);
				if (sound != null) {
					city.playSound(null, BlockPos.containing(x, CityTerrain.standY(x, z) + 1, z), sound, SoundSource.NEUTRAL, 1.2f, 1f);
				}
			}
			parla(city, m, now);
		}
		Volontari.soltanto(GENTE, on);
		for (Iterator<Map.Entry<UUID, Turno>> i = TURNI.entrySet().iterator(); i.hasNext(); ) {
			Map.Entry<UUID, Turno> e = i.next();
			ServerPlayer p = city.getServer().getPlayerList().getPlayer(e.getKey());
			Turno t = e.getValue();
			if (p == null || !t.m.aperto(day, hour)) {
				i.remove();
				if (p != null) {
					p.sendSystemMessage(Component.translatable(K + "finita", Component.translatable(t.m.chiave("nome"))).withStyle(ChatFormatting.GRAY));
				}
			} else if (t.m.fare().tipo().equals("cammina") && cammina(p, t, hour)) {
				i.remove();
			}
		}
		if (now / 20 % 30 == 0) {
			recapita(city.getServer(), day);
		}
	}

	private static final Predicate<Resident> ADULTO = r -> r.identity().age() >= 19 && r.identity().age() <= 66, ANZIANO = r -> r.identity().age() >= 64, BIMBO = r -> r.identity().age() >= 6 && r.identity().age() <= 13;

	private static void gente(ServerLevel city, Momento m, String kind, int x, int z, boolean walks) {
		List<Persona> these = m.gente().stream().filter(g -> switch (g.chi()) {
			case "anziano", "bimbo" -> g.chi().equals(kind);
			default -> kind.equals("adulto");
		}).toList();
		if (these.isEmpty()) {
			return;
		}
		Predicate<Resident> fit = kind.equals("anziano") ? ANZIANO : kind.equals("bimbo") ? BIMBO : ADULTO;
		if (these.stream().allMatch(g -> g.chi().equals("donna"))) {
			fit = fit.and(r -> r.identity().female());
		} else if (these.stream().allMatch(g -> g.chi().equals("uomo"))) {
			fit = fit.and(r -> !r.identity().female());
		}
		boolean free = kind.equals("bimbo") && LIBERI.contains(m.id());
		Volontari.tiene(city, GENTE + m.id() + "/" + kind, x, z, these.size(), true, DA_LONTANO, fit, (e, k) -> {
			if (k < these.size() && !free) {
				mette(m, e, these.get(k), walks ? new double[] {x + 0.5, z + 0.5} : null, k);
			}
		});
	}

	/** Puts somebody where they have to be, dressed for it, turned to what they look at. */
	private static void mette(Momento m, CittadinoEntity e, Persona g, double[] walking, int k) {
		CitizenAccessories.part(e, g.abito(), g.testa(), g.mano(), g.altra(), g.gesto());
		Posto p = m.posto();
		double[] at = walking != null ? new double[] {walking[0] + g.u(), walking[1] + g.v()} : p.punto(g.u(), g.v()), to = walking != null ? walking : p.punto(g.gu(), g.gv());
		if (Math.hypot(e.getX() - at[0], e.getZ() - at[1]) > 1.1) {
			e.setTarget((int) Math.floor(at[0]), (int) Math.floor(at[1]), Activity.WORK, 0);
		} else if (walking == null && Math.hypot(to[0] - at[0], to[1] - at[1]) > 0.1) {
			e.turn((float) Math.toDegrees(Math.atan2(at[0] - to[0], to[1] - at[1])), 60);
		}
	}

	/** Those of a moment that are there now, the first of the list first. */
	private static List<CittadinoEntity> presenti(ServerLevel city, Momento m) {
		List<CittadinoEntity> out = new ArrayList<>();
		for (String kind : new String[] {"adulto", "anziano", "bimbo"}) {
			for (UUID id : Volontari.chi(GENTE + m.id() + "/" + kind)) {
				CittadinoEntity e = ResidentsFeature.director().entityOf(id);
				if (e != null) {
					out.add(e);
				}
			}
		}
		return out;
	}

	/** The phrases of the people, one every nine seconds; or the story, line by line. */
	private static void parla(ServerLevel city, Momento m, long now) {
		Racconto r = RACCONTI.get(m.id());
		if (r != null) {
			int line = (int) ((now - r.da) / 110);
			if (line >= m.fare().volte()) {
				RACCONTI.remove(m.id());
				for (ServerPlayer p : city.players()) {
					if (Math.hypot(p.getX() - m.posto().x(), p.getZ() - m.posto().z()) < CON_LORO) {
						finito(p, m, CityCalendar.day(city.getOverworldClockTime()));
					}
				}
			} else if (line >= r.righe) {
				r.righe = line + 1;
				List<CittadinoEntity> here = presenti(city, m);
				if (!here.isEmpty()) {
					Spoken.key(m.chiave("racconto." + line)).aloud(here.getFirst(), 105);
				}
			}
			return;
		}
		if (m.frasi() == 0 || now / 20 % 9 != Math.floorMod(m.id().hashCode(), 9)) {
			return;
		}
		List<CittadinoEntity> here = presenti(city, m);
		if (!here.isEmpty()) {
			int k = PARLATO.merge(m.id(), 1, Integer::sum);
			Spoken.key(m.chiave("frase." + k % m.frasi())).aloud(here.get(k * 7 % here.size()), 90);
		}
	}

	// ------------------------------------------------------------------ what one does

	/** Which moment a piece one has touched belongs to, and which of its pieces it is: {moment, index}, the lecterns after the pieces; null when none. */
	private static Object[] quale(ServerLevel city, BlockPos pos) {
		long day = CityCalendar.day(city.getOverworldClockTime());
		Object[] best = null;
		double least = 5;
		for (Momento m : Momento.tutti().values()) {
			Posto p = m.posto();
			if (p == null || !m.on(day)) {
				continue;
			}
			boolean about = Math.hypot(p.x() - pos.getX(), p.z() - pos.getZ()) < 60;
			for (int k = 0; about && k < m.pezzi().size(); k++) {
				BlockPos at = SetUps.posto(NOME + m.id() + "/" + k);
				double far = at == null ? 99 : Math.sqrt(at.distSqr(pos));
				if (far < least && stesso(city, pos, m.pezzi().get(k).nome())) {
					least = far;
					best = new Object[] {m, k};
				}
			}
			for (int k = 0; k < p.punti().size(); k++) {
				if (Math.hypot(p.punti().get(k)[0] - pos.getX(), p.punti().get(k)[1] - pos.getZ()) < 4 && stesso(city, pos, "leggio_visita")) {
					return new Object[] {m, m.pezzi().size() + k};
				}
			}
		}
		return best;
	}

	private static boolean stesso(ServerLevel city, BlockPos pos, String piece) {
		Identifier id = BuiltInRegistries.BLOCK.getKey(city.getBlockState(pos).getBlock());
		return piece.contains(":") ? piece.startsWith(id.toString()) : id.getPath().equals(piece);
	}

	private static InteractionResult clic(Player player, Level level, InteractionHand hand, BlockHitResult hit) {
		if (hand != InteractionHand.MAIN_HAND || player.isSecondaryUseActive() || player.isSpectator() || player.getMainHandItem().getItem() instanceof BlockItem || level.dimension() != TrapaniWorld.LEVEL
				|| !(player instanceof ServerPlayer p) || !(level instanceof ServerLevel city)) {
			return InteractionResult.PASS;
		}
		Object[] found = quale(city, hit.getBlockPos());
		return found != null && tocca(city, p, (Momento) found[0], (int) found[1]) ? InteractionResult.SUCCESS_SERVER : InteractionResult.PASS;
	}

	private static boolean tocca(ServerLevel city, ServerPlayer p, Momento m, int k) {
		long clock = city.getOverworldClockTime(), day = CityCalendar.day(clock);
		boolean lectern = k >= m.pezzi().size();
		int card = lectern ? k - m.pezzi().size() : m.pezzi().get(k).scheda();
		if (card >= 0 && card < m.schede()) {
			letta(p, m, card, day);
			Pagine.mostra(p, "giornata:" + m.id() + "/" + card);
			return true;
		}
		Turno t = TURNI.get(p.getUUID());
		String role = m.pezzi().get(k).ruolo();
		if (t == null || t.m != m || !m.aperto(day, CityCalendar.hour(clock)) || role.isEmpty() || role.equals("fondo")) {
			Pagine.mostra(p, "giornata:" + m.id());
			return true;
		}
		switch (role) {
			case "a" -> {
				if (!t.inMano) {
					t.inMano = true;
					city.playSound(null, p.blockPosition(), SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.6f, 0.8f);
				}
				dice(p, m, "preso", t.fatti, m.fare().volte());
			}
			case "b" -> {
				if (!t.inMano) {
					dice(p, m, "prima", t.fatti, m.fare().volte());
					return true;
				}
				t.inMano = false;
				fatto(city, p, t, day);
			}
			case "l" -> {
				if (t.toccati.add(k)) {
					fatto(city, p, t, day);
				} else {
					p.sendOverlayMessage(Component.translatable(K + "gia_fatto", t.fatti, m.fare().volte()).withStyle(ChatFormatting.GRAY));
				}
			}
			default -> Pagine.mostra(p, "giornata:" + m.id());
		}
		return true;
	}

	private static void dice(ServerPlayer p, Momento m, String what, int done, int all) {
		p.sendOverlayMessage(Component.translatable(m.chiave(what), done, all).withStyle(ChatFormatting.YELLOW));
	}

	private static void fatto(ServerLevel city, ServerPlayer p, Turno t, long day) {
		t.fatti++;
		city.playSound(null, p.blockPosition(), SoundEvents.UI_STONECUTTER_TAKE_RESULT, SoundSource.PLAYERS, 0.5f, 0.9f + 0.05f * t.fatti);
		dice(p, t.m, "messo", t.fatti, t.m.fare().volte());
		if (t.fatti >= t.m.fare().volte()) {
			TURNI.remove(p.getUUID());
			finito(p, t.m, day);
		}
	}

	/** Every second for who walks with a group: near enough, or not; the leader says something at every stop; at the end one has done it. True when it is over. */
	private static boolean cammina(ServerPlayer p, Turno t, double hour) {
		double[] g = gruppo(t.m, hour);
		double all = lunga(t.m.posto().linea());
		boolean with = Math.hypot(p.getX() - g[0], p.getZ() - g[1]) < CON_LORO;
		t.fatti++;
		t.visti += with ? 1 : 0;
		if (!with && t.fatti % 6 == 0) {
			p.sendOverlayMessage(Component.translatable(K + "resti_indietro").withStyle(ChatFormatting.GOLD));
		}
		int stop = (int) Math.floor(g[2] / all * t.m.fare().volte());
		if (with && stop < t.m.fare().volte() && t.toccati.add(stop)) {
			List<CittadinoEntity> here = presenti((ServerLevel) p.level(), t.m);
			if (!here.isEmpty()) {
				Spoken.key(t.m.chiave("tappa." + stop)).aloud(here.getFirst(), 110);
			}
		}
		if (g[2] < all - 0.5) {
			return false;
		}
		if (t.visti * 10 >= t.fatti * 6) {
			finito(p, t.m, CityCalendar.day(p.level().getOverworldClockTime()));
		} else {
			p.sendSystemMessage(Component.translatable(K + "perso").withStyle(ChatFormatting.GRAY));
		}
		return true;
	}

	static Visti visti(ServerPlayer p) {
		return p.getAttachedOrElse(Salvati.VISTI, Visti.VUOTO);
	}

	static Turno turno(ServerPlayer p) {
		return TURNI.get(p.getUUID());
	}

	static boolean racconta(Momento m) {
		return RACCONTI.containsKey(m.id());
	}

	private static List<String> con(List<String> list, String one) {
		List<String> out = new ArrayList<>(list);
		out.add(one);
		return List.copyOf(out);
	}

	/** One card more has been read; when they are all read the place has been seen. */
	private static void letta(ServerPlayer p, Momento m, int card, long day) {
		Visti v = visti(p);
		String key = m.id() + "/" + card;
		if (v.schede().contains(key)) {
			return;
		}
		v = new Visti(v.visti(), con(v.schede(), key), v.scelte());
		p.setAttached(Salvati.VISTI, v);
		long read = v.schede().stream().filter(s -> s.startsWith(m.id() + "/")).count();
		if (read >= m.schede()) {
			finito(p, m, day);
		} else {
			p.sendOverlayMessage(Component.translatable(K + "schede", read, m.schede()).withStyle(ChatFormatting.AQUA));
		}
	}

	/** It is done: the first time in a year it counts for the town, and one has something to take home. */
	private static void finito(ServerPlayer p, Momento m, long day) {
		if (!Momento.fatti.containsKey(m.id()) && Momento.tutti().values().stream().anyMatch(o -> o.se().contains(":" + m.id()))) { // the story goes on, for everybody
			Map<String, Long> all = new HashMap<>(Momento.fatti);
			all.put(m.id(), day);
			finiti.salva(p.level().getServer(), Map.copyOf(all));
			Momento.fatti = Map.copyOf(all);
		}
		if (m.memoria()) { // nothing to earn, nothing to count
			p.sendSystemMessage(Component.translatable(m.chiave("fatto")));
			return;
		}
		Visti v = visti(p);
		String year = m.id() + "@" + Math.floorDiv(day, CityCalendar.CYCLE);
		boolean first = v.visti().stream().noneMatch(s -> s.startsWith(m.id() + "@"));
		if (v.visti().contains(year)) {
			p.sendOverlayMessage(Component.translatable(m.chiave("fatto")).withStyle(ChatFormatting.GREEN));
			return;
		}
		p.setAttached(Salvati.VISTI, new Visti(con(v.visti().stream().filter(s -> !s.startsWith(m.id() + "@")).toList(), year), v.schede(), v.scelte()));
		Momento.Premio w = m.premio();
		Profile prof = FactionsFeature.profile(p);
		if (w.citta() != 0) {
			prof = prof.withReputation(Profile.CITY, w.citta());
		}
		if (w.giustizia() != 0) {
			prof = prof.withReputation(Profile.JUSTICE, w.giustizia());
		}
		FactionsFeature.setProfile(p, prof);
		if (w.giustizia() > 0) {
			it.trapanimafia.provincia.Anticorpi.aderisce(p.level().getServer(), m.comune());
		}
		if (w.soldi() > 0) {
			EconomyService.earn(p, w.soldi(), false, "trapani_mafia.ledger.giornate", Comuni.of(m.comune()).nome());
		}
		if (!w.dato().isEmpty()) {
			da(p, w.dato());
		}
		p.sendSystemMessage(Component.translatable(m.chiave("fatto")).withStyle(ChatFormatting.GREEN));
		if (!w.associazione().isEmpty()) {
			Associazioni.fatto(p, m.comune(), Associazioni.Tipo.valueOf(w.associazione()));
		}
		if (first) {
			int seen = (int) visti(p).visti().stream().map(s -> s.substring(0, s.indexOf('@'))).distinct().count();
			p.sendSystemMessage(Component.translatable(K + "timbro", Component.translatable(m.chiave("nome")), seen, Momento.quanti()).withStyle(ChatFormatting.AQUA));
		}
	}

	/** What somebody has under a key (a time, a cup), or null. */
	public static String ricordo(ServerPlayer p, String key) {
		return visti(p).scelte().stream().filter(s -> s.startsWith(key)).map(s -> s.substring(key.length())).findFirst().orElse(null);
	}

	public static void ricorda(ServerPlayer p, String key, String value) {
		Visti v = visti(p);
		p.setAttached(Salvati.VISTI, new Visti(v.visti(), v.schede(), con(v.scelte().stream().filter(s -> !s.startsWith(key)).toList(), key + value)));
	}

	/** Somebody has done what a day asks for, as another part of the game has seen. */
	public static void compiuta(ServerPlayer p, String id, long day) {
		Momento m = Momento.di(id);
		if (m != null) {
			finito(p, m, day);
		}
	}

	public static void da(ServerPlayer p, String item) {
		p.getInventory().placeItemBackInInventory(new ItemStack(BuiltInRegistries.ITEM.getValue(TrapaniIds.id(item))), Prediction.SERVER_ONLY);
	}

	// ------------------------------------------------------------------ the buttons of its sheet

	/** What a button of the sheet does. */
	static void preme(ServerPlayer p, Momento m, String action) {
		ServerLevel city = (ServerLevel) p.level();
		long clock = city.getOverworldClockTime(), day = CityCalendar.day(clock);
		if (action.startsWith("scelgo/") && m.fare().tipo().equals("scegli")) {
			scelto(p, m, action.charAt(7) - '0', day);
			return;
		}
		if (action.equals("prenoto") && m.prenota()) {
			long next = m.prossimo(day + 1);
			if (next >= 0 && !prenotato(p, m, next)) {
				Visti v = visti(p);
				p.setAttached(Salvati.VISTI, new Visti(v.visti(), v.schede(), con(v.scelte().stream().filter(s -> !s.startsWith("p/" + m.id() + "/")).toList(), "p/" + m.id() + "/" + next)));
				it.trapanimafia.phone.Agenda.segna(p, next, m.dalle(), m.chiave("nome"));
				p.sendOverlayMessage(Component.translatable(K + "prenotato", it.trapanimafia.phone.Agenda.data(next)).withStyle(ChatFormatting.GREEN));
			}
			return;
		}
		if (!m.aperto(day, CityCalendar.hour(clock))) {
			p.sendOverlayMessage(Component.translatable(K + "non_ora").withStyle(ChatFormatting.GRAY));
			return;
		}
		switch (action) {
			case "fai" -> {
				if (!TURNI.containsKey(p.getUUID())) {
					TURNI.put(p.getUUID(), new Turno(m, day));
					Pagine.chiudi(p);
					p.sendSystemMessage(Component.translatable(m.chiave("comincia"), m.fare().volte()).withStyle(ChatFormatting.YELLOW));
				}
			}
			case "ascolto" -> {
				if (m.fare().tipo().equals("ascolta") && !RACCONTI.containsKey(m.id())) {
					RACCONTI.put(m.id(), new Racconto(city.getGameTime()));
					Pagine.chiudi(p);
					p.sendOverlayMessage(Component.translatable(K + "ascolta").withStyle(ChatFormatting.AQUA));
				}
			}
			case "barca" -> {
				Momento there = m.fare().tipo().equals("barca") ? Momento.di(m.fare().dato()) : null;
				if (there == null || there.posto() == null) {
					return;
				}
				if (m.fare().prezzo() > 0 && !EconomyService.pay(p, m.fare().prezzo(), "trapani_mafia.ledger.giornate", Comuni.of(m.comune()).nome())) {
					p.sendOverlayMessage(Component.translatable("trapani_mafia.justice.no_money"));
					return;
				}
				Pagine.chiudi(p);
				Posto q = there.posto();
				double[] at = q.punto(0, 3);
				p.stopRiding();
				p.teleportTo(at[0], CityTerrain.standY(at[0], at[1]) + 0.1, at[1]);
				city.playSound(null, p.blockPosition(), SoundEvents.BOAT_PADDLE_WATER, SoundSource.PLAYERS, 1f, 0.9f);
				p.sendSystemMessage(Component.translatable(m.chiave("fatto")).withStyle(ChatFormatting.AQUA));
			}
			case "gioco" -> {
				var game = m.fare().tipo().equals("gioco") ? GIOCHI.get(m.fare().dato()) : null;
				if (game != null && (m.fare().prezzo() == 0 || EconomyService.pay(p, m.fare().prezzo(), "trapani_mafia.ledger.giornate", Comuni.of(m.comune()).nome()))) {
					Pagine.chiudi(p);
					game.accept(p, m);
				} else if (game != null) {
					p.sendOverlayMessage(Component.translatable("trapani_mafia.justice.no_money"));
				}
			}
			case "gara" -> {
				if (m.fare().tipo().equals("gara")) {
					Pagine.chiudi(p);
					it.trapanimafia.provincia.Cronoscalata.parte(p);
				}
			}
			case "assaggio" -> {
				if (m.fare().prezzo() > 0 && !EconomyService.pay(p, m.fare().prezzo(), "trapani_mafia.ledger.giornate", Comuni.of(m.comune()).nome())) {
					p.sendOverlayMessage(Component.translatable("trapani_mafia.justice.no_money"));
					return;
				}
				da(p, m.fare().dato());
				finito(p, m, day);
			}
			default -> {
			}
		}
	}

	/** Whether somebody has booked for a day. */
	static boolean prenotato(ServerPlayer p, Momento m, long day) {
		return visti(p).scelte().contains("p/" + m.id() + "/" + day);
	}

	/** What one has answered this year, or -1. */
	static int risposta(ServerPlayer p, Momento m, long day) {
		String year = "/" + Math.floorDiv(day, CityCalendar.CYCLE);
		for (String s : visti(p).scelte()) {
			if (s.startsWith(m.id() + "/") && s.endsWith(year)) {
				return s.charAt(m.id().length() + 1) - '0';
			}
		}
		return -1;
	}

	private static void scelto(ServerPlayer p, Momento m, int k, long day) {
		if (k < 0 || k >= m.fare().scelte().size() || risposta(p, m, day) >= 0) {
			return;
		}
		Momento.Scelta s = m.fare().scelte().get(k);
		if (s.soldi() < 0 && !EconomyService.pay(p, -s.soldi(), "trapani_mafia.ledger.giornate", Comuni.of(m.comune()).nome())) {
			p.sendOverlayMessage(Component.translatable("trapani_mafia.justice.no_money"));
			return;
		}
		Visti v = visti(p);
		List<String> kept = v.scelte().stream().filter(o -> !o.startsWith(m.id() + "/")).toList();
		p.setAttached(Salvati.VISTI, new Visti(v.visti(), v.schede(), con(kept, m.id() + "/" + k + "/" + Math.floorDiv(day, CityCalendar.CYCLE))));
		FactionsFeature.setProfile(p, FactionsFeature.profile(p).withReputation(Profile.CITY, s.citta()).withReputation(Profile.JUSTICE, s.giustizia()));
		if (s.soldi() > 0) {
			EconomyService.earn(p, s.soldi(), false, "trapani_mafia.ledger.giornate", Comuni.of(m.comune()).nome());
		}
		if (s.dopo() > 0) {
			MinecraftServer server = p.level().getServer();
			List<Dopo> all = new ArrayList<>(dopo.di(server));
			all.add(new Dopo(p.getUUID(), day + s.dopo(), m.chiave("dopo." + k), m.comune()));
			dopo.salva(server, List.copyOf(all));
		}
		finito(p, m, day);
	}

	/** What had to come some days after a choice has come. */
	private static void recapita(MinecraftServer server, long day) {
		List<Dopo> all = dopo.di(server), left = new ArrayList<>();
		for (Dopo d : all) {
			ServerPlayer p = d.giorno() <= day ? server.getPlayerList().getPlayer(d.chi()) : null;
			if (p == null) {
				left.add(d);
			} else {
				PhoneService.notify(p, Component.literal(Comuni.of(d.comune()).nome()), "giornate", Component.translatable(d.chiave()));
			}
		}
		if (left.size() != all.size()) {
			dopo.salva(server, List.copyOf(left));
		}
	}

	// ------------------------------------------------------------------ asking who is there

	/** The moment somebody has a part in now, or null. */
	private static Momento parte(Resident r) {
		String at = Volontari.posto(GENTE, r.id());
		return at == null ? null : Momento.di(at.substring(GENTE.length(), at.lastIndexOf('/')));
	}

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		if (parte(r) != null && npc.distanceTo(p) <= 8) {
			out.add(new DialogueOptions.Option("giornata", Component.translatable(K + "opzione"), 8));
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		Momento m = id.equals("giornata") ? parte(r) : null;
		if (m == null) {
			return null;
		}
		Pagine.mostra(p, "giornata:" + m.id());
		return new DialogueOptions.Reply(m.frasi() == 0 ? null : Spoken.key(m.chiave("frase." + Math.floorMod(r.identity().index(), m.frasi()))), true);
	}
}
