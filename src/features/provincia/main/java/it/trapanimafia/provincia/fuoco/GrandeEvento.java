package it.trapanimafia.provincia.fuoco;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.serialization.Codec;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.DelMondo;
import it.trapanimafia.core.ModLang;
import it.trapanimafia.core.TrapaniCommands;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.events.autisti.Autisti;
import it.trapanimafia.factions.FactionsFeature;
import it.trapanimafia.factions.Profile;
import it.trapanimafia.personaggi.Accessorio;
import it.trapanimafia.personaggi.CitizenAccessories;
import it.trapanimafia.personaggi.PersonaggiFeature;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.provincia.ProvinciaServer;
import it.trapanimafia.provincia.StatoProvincia;
import it.trapanimafia.provincia.Volontari;
import it.trapanimafia.provincia.fuoco.Evacuazione.Casa;
import it.trapanimafia.provincia.fuoco.Evacuazione.Perche;
import it.trapanimafia.provincia.fuoco.Fuochi.Rogo;
import it.trapanimafia.provincia.pompieri.Idranti;
import it.trapanimafia.provincia.pompieri.Pompieri;
import it.trapanimafia.realestate.InServizio;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Abito;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.usi.Usi;
import it.trapanimafia.vehicles.VehicleEntity;
import it.trapanimafia.vehicles.VehicleType;
import it.trapanimafia.vehicles.VehiclesFeature;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.live.Pieces;
import it.trapanimafia.world.live.SetUps;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Util;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * The great fire of the summer in the world (phase 26 [VF-12, VF-13, VF-15]): two or three fronts in one of the woods; by the nearest road the command post, where who directs says how things are and one chooses what to do: with a team
 * along the edge, on watch from a height, from door to door in the houses the smoke goes to. The aircraft go where they are sent. It always ends, no house is touched and nobody is left behind. Server thread.
 */
public final class GrandeEvento implements DialogueOptions.Provider {
	static final String K = "trapani_mafia.grande.";
	/** How many ticks between a front and the next; for how long what is seen from the height is of use; how long before the police call at a door by themselves. */
	private static final int FRONTE = 50 * 20, AVVISTATO = 40 * 20, VIGILI = 55 * 20;
	private static final double VEDE = 14;

	/** One, while it lasts. */
	static final class Evento implements PilotaDrone.Missione {
		final Bosco bosco;
		final GrandeIncendio.Campo campo;
		final List<Casa> porte;
		final List<Incendio> attesa;
		final List<Rogo> fronti = new ArrayList<>();
		final long da, seme, giorno;
		/** Where the aircraft are sent, and when somebody has last said it; when the watch has last seen something. */
		Rogo aria;
		long scelta = Long.MIN_VALUE / 2, avvistato = Long.MIN_VALUE / 2, vigili;
		/** How each door is: 0 at home, 1 has said no, 2 on their way, 3 gone; who is there; since when. */
		final int[] stato;
		final UUID[] chi;
		final long[] quando;
		final Map<UUID, String> ruoli = new HashMap<>();
		final Map<UUID, Integer> convinti = new HashMap<>(), avvisi = new HashMap<>();
		final List<VehicleEntity> mezzi = new ArrayList<>();
		final DroneBosco drone = new DroneBosco();

		Evento(Bosco bosco, GrandeIncendio.Campo campo, List<Casa> porte, List<Incendio> attesa, long now, long day, long seed) {
			this.bosco = bosco;
			this.campo = campo;
			this.porte = porte;
			this.attesa = new ArrayList<>(attesa);
			da = now;
			vigili = now + 2L * VIGILI;
			giorno = day;
			seme = seed;
			stato = new int[porte.size()];
			chi = new UUID[porte.size()];
			quando = new long[porte.size()];
		}

		boolean visto(long now) {
			return now - avvistato < AVVISTATO || drone.utile(now);
		}

		@Override
		public int[] pedana() {
			return davanti(campo, 1, -3);
		}

		/** The fronts, the houses, the post itself. */
		@Override
		public List<PilotaDrone.Bersaglio> bersagli(long now) {
			List<PilotaDrone.Bersaglio> all = new ArrayList<>();
			for (int k = 0; k < fronti.size(); k++) {
				Incendio f = fronti.get(k).fuoco;
				double[] h = f.finito() ? new double[] {f.ox, f.oz} : f.testa();
				DroneBosco.Lettura seen = drone.lettura(k, now);
				all.add(new PilotaDrone.Bersaglio(PilotaDrone.FRONTE, (byte) (k + 1), (float) h[0], CityTerrain.terrainY((int) h[0], (int) h[1]) + 3, (float) h[1], f.finito() ? PilotaDrone.SPENTO : seen == null ? PilotaDrone.ARDE : PilotaDrone.LETTO,
						(byte) (seen == null ? 0 : seen.calore()), (short) (seen == null ? -1 : Math.min(Short.MAX_VALUE, seen.casa()))));
			}
			for (int k = 0; k < porte.size(); k++) {
				Casa c = porte.get(k);
				boolean home = stato[k] < 2;
				all.add(new PilotaDrone.Bersaglio(PilotaDrone.CASA, (byte) (k + 1), c.x() + c.wx() + 0.5f, CityTerrain.standY(c.x() + c.wx(), c.z() + c.wz()), c.z() + c.wz() + 0.5f, !drone.casa(k) ? PilotaDrone.IGNOTA : home ? PilotaDrone.GENTE : PilotaDrone.VUOTA,
						(byte) (home ? 1 : 0), (short) -1));
			}
			all.add(new PilotaDrone.Bersaglio(PilotaDrone.GAZEBO, (byte) 0, campo.x() + 0.5f, CityTerrain.standY(campo.x(), campo.z()), campo.z() + 0.5f, (byte) 0, (byte) 0, (short) -1));
			for (double[] m : campo.mezzi()) {
				all.add(new PilotaDrone.Bersaglio(PilotaDrone.MEZZO, (byte) 0, (float) m[0], CityTerrain.standY((int) Math.floor(m[0]), (int) Math.floor(m[1])), (float) m[1], (byte) 0, (byte) 0, (short) -1));
			}
			return all;
		}

		/** How hot a front is and how near to a house; whether somebody is still at home. */
		@Override
		public void visto(ServerPlayer p, byte che, int numero, double x, double z, long now) {
			int k = numero - 1;
			if (che == PilotaDrone.FRONTE && k >= 0 && k < fronti.size() && !fronti.get(k).fuoco.finito()) {
				Incendio f = fronti.get(k).fuoco;
				double[] h = f.testa();
				if (Math.hypot(h[0] - x, h[1] - z) < PianoDrone.VEDE + 60) {
					if (drone.lettura(k, now) == null) {
						avvisi.merge(p.getUUID(), 3, Integer::sum);
					}
					drone.letto(k, DroneBosco.legge(f.accese(), h[0], h[1], porte), now);
				}
			} else if (che == PilotaDrone.CASA && k >= 0 && k < porte.size() && Math.hypot(porte.get(k).x() - x, porte.get(k).z() - z) < PianoDrone.VEDE + 20 && !drone.casa(k)) {
				drone.vista(k);
				avvisi.merge(p.getUUID(), 1, Integer::sum);
			}
		}

		@Override
		public void tornato(long now) {
			drone.tornato(now);
		}

		int fuori() {
			int n = 0;
			for (int s : stato) {
				n += s >= 2 ? 1 : 0;
			}
			return n;
		}
	}

	static Evento ora;
	private static boolean cerca;
	private static DelMondo<Long> ultimo;

	private GrandeEvento() {
	}

	static void register() {
		ultimo = new DelMondo<>("grande_incendio", Codec.LONG, -1L);
		net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.END_LEVEL_TICK.register(level -> {
			if (ora != null && level.dimension() == TrapaniWorld.LEVEL && ora.drone.inVolo(level.getGameTime() - 2)) {
				drone(level, ora);
			}
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			ora = null;
			cerca = false;
		});
		PilotaDrone.register();
		DialogueOptions.register(new GrandeEvento());
		Usi.on((p, city, pos, state) -> {
			if (ora != null) {
				Pagine.mostra(p, "dos:");
			}
			return ora != null;
		}, "gazebo_comando");
		Pagine.register("dos", new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				return ora == null ? Pagina.VUOTA : PaginaDos.di(stato(p));
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				if (ora != null) {
					GrandeEvento.tasto(p, action);
				}
			}
		});
		TrapaniCommands.contribute((root, context) -> root.then(Commands.literal("grande_incendio").requires(TrapaniCommands.ADMIN).then(Commands.argument("bosco", StringArgumentType.word()).suggests((c, b) -> {
			Bosco.tutti().forEach(w -> b.suggest(w.id()));
			return b.buildFuture();
		}).executes(c -> {
			ServerPlayer p = c.getSource().getPlayerOrException();
			Bosco w = Bosco.di(StringArgumentType.getString(c, "bosco"));
			boolean ok = w != null && ora == null && !cerca && p.level() instanceof ServerLevel city && city.dimension() == TrapaniWorld.LEVEL;
			if (ok) {
				comincia((ServerLevel) p.level(), w, 3, CityCalendar.day(p.level().getOverworldClockTime()), p.getRandom().nextLong());
			}
			c.getSource().sendSuccess(() -> Component.translatable(K + (ok ? "prova" : "prova_no")), false);
			return ok ? 1 : 0;
		}))));
	}

	private static boolean maestrale(Evento e) {
		return it.trapanimafia.core.CityWeather.of(e.giorno) == it.trapanimafia.core.CityWeather.Wind.MAESTRALE;
	}

	/** Every tick while the drone is up by itself: over the front the aircraft go to; when it has looked, everybody at the post is told. */
	private static void drone(ServerLevel city, Evento e) {
		int[] pad = e.pedana();
		double[] to = e.aria == null ? new double[] {e.bosco.x(), e.bosco.z()} : e.aria.fuoco.testa();
		if (!e.drone.vola(city, pad, to[0], to[1], city.getGameTime(), e)) {
			return;
		}
		int worst = DroneBosco.peggiore(e.drone.letture(city.getGameTime(), e.fronti.size()));
		for (ServerPlayer p : city.players()) {
			if (worst >= 0 && Math.hypot(p.getX() - e.campo.x(), p.getZ() - e.campo.z()) < 60) {
				p.sendSystemMessage(Component.translatable(K + "drone.dice", worst + 1).withStyle(ChatFormatting.AQUA));
			}
		}
	}

	/** Which way something is, in a word. */
	private static Component verso(double dx, double dz) {
		return Component.translatable("trapani_mafia.vvf.verso." + Idranti.verso(dx, dz));
	}

	private static PaginaDos.Stato stato(ServerPlayer p) {
		Evento e = ora;
		List<PaginaDos.Fronte> fronts = new ArrayList<>();
		for (Rogo r : e.fronti) {
			double[] h = r.fuoco.cuore();
			fronts.add(new PaginaDos.Fronte(r.fuoco.finito() ? 0 : r.fuoco.accese(), r.fuoco.ettari(), Idranti.verso(h[0] - e.campo.x(), h[1] - e.campo.z()), r == e.aria));
		}
		String role = e.ruoli.getOrDefault(p.getUUID(), "");
		return new PaginaDos.Stato(e.bosco.nome(), Comuni.of(e.bosco.comune()).nome(), fronts, e.attesa.size(), Idranti.verso(Rischio.vento(e.giorno)[0], Rischio.vento(e.giorno)[1]), e.fuori(), e.porte.size(), role, Pompieri.volontario(p), e.visto(p.level().getGameTime()),
				e.drone.stato(p.level().getGameTime(), maestrale(e)), e.drone.letture(p.level().getGameTime(), e.fronti.size()));
	}

	// ------------------------------------------------------------------ it begins

	/** Every second. */
	static void tick(ServerLevel city, long day, double hour) {
		long now = city.getGameTime();
		if (ora == null) {
			GrandeIncendio g = cerca || ultimo.di(city.getServer()) == day ? null : GrandeIncendio.del(day);
			if (g != null && hour >= g.ora() && hour < g.ora() + 3 && !city.players().isEmpty()) {
				comincia(city, g.bosco(), g.fronti(), day, g.seme());
			}
			return;
		}
		Evento e = ora;
		if (!e.attesa.isEmpty() && now >= e.da + (long) FRONTE * e.fronti.size()) {
			Incendio f = e.attesa.removeFirst();
			Rogo r = new Rogo(f, day, e.seme + e.fronti.size());
			r.evento = e;
			e.fronti.add(r);
			Fuochi.ATTIVI.add(r);
		}
		boolean burns = !e.attesa.isEmpty() || e.fronti.stream().anyMatch(r -> !r.fuoco.finito());
		if (!burns) {
			fine(city, e, day);
			return;
		}
		if (now - e.scelta > 120 * 20L && now % 200 < 20 || e.aria == null || e.aria.fuoco.finito()) { // nobody has said where: over the largest
			e.aria = e.fronti.stream().filter(r -> !r.fuoco.finito()).max(java.util.Comparator.comparingInt(r -> r.fuoco.accese())).orElse(e.aria);
		}
		posto(city, e);
		porte(city, e, now);
		vedette(city, e, now);
	}

	private static void comincia(ServerLevel city, Bosco b, int fronts, long day, long seed) {
		cerca = true;
		ultimo.salva(city.getServer(), day);
		int first = Fuochi.numeri(fronts);
		Util.backgroundExecutor().execute(() -> {
			Evento made = null;
			try {
				CityRepository.Loaded data = CityRepository.at(b.x(), b.z());
				double[] wind = Rischio.vento(day);
				GrandeIncendio.Campo c = data == null ? null : GrandeIncendio.campo(data, b, fronts, wind[0], wind[1], seed);
				if (c != null) {
					List<Incendio> all = new ArrayList<>();
					for (int[] at : c.inneschi()) {
						Incendio f = Terreno.prepara(first + all.size(), b.comune(), at[0], at[1], day, seed + all.size(), GrandeIncendio.FORTE);
						if (f != null && f.accendi(f.cell(at[0], at[1]))) {
							all.add(f);
						}
					}
					made = all.isEmpty() ? null : new Evento(b, c, Evacuazione.di(data, b.x(), b.z(), wind[0], wind[1], seed), all, 0, day, seed);
				}
			} catch (RuntimeException x) {
				it.trapanimafia.TrapaniMafiaMod.LOGGER.warn("Grande incendio: {}", b.id(), x);
			}
			Evento e = made;
			city.getServer().execute(() -> {
				cerca = false;
				if (e == null) {
					return;
				}
				ora = new Evento(e.bosco, e.campo, e.porte, e.attesa, city.getGameTime(), day, seed);
				StatoProvincia s = ProvinciaServer.today(city.getServer());
				s.nota(day, b.comune(), "grande_incendio", b.nome());
				ProvinciaServer.save(city.getServer());
				for (ServerPlayer p : city.getServer().getPlayerList().getPlayers()) {
					PhoneService.notify(p, Component.translatable("trapani_mafia.allerta.mittente"), "comune", Component.translatable(K + "avviso", b.nome(), Comuni.of(b.comune()).nome()));
				}
			});
		});
	}

	// ------------------------------------------------------------------ the command post

	private static int[] davanti(GrandeIncendio.Campo c, int out, int side) {
		int dx = c.way() == 1 ? 1 : c.way() == 3 ? -1 : 0, dz = c.way() == 0 ? -1 : c.way() == 2 ? 1 : 0;
		return new int[] {c.x() + dx * out - dz * side, c.z() + dz * out + dx * side};
	}

	private static void pezzo(String id, String piece, int x, int z, int way) {
		List<Supplier<Map<BlockPos, BlockState>>> others = new ArrayList<>();
		for (int[] d : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}, {2, 0}, {-2, 0}, {0, 2}, {0, -2}}) {
			others.add(() -> new Pieces().add(piece, x + d[0], CityTerrain.standY(x + d[0], z + d[1]), z + d[1], way).blocks());
		}
		SetUps.add(new SetUps.SetUp(id, x, z, 0, 24, () -> new Pieces().add(piece, x, CityTerrain.standY(x, z), z, way).blocks(), others));
	}

	/** The gazebo, the pool, who is there, the vehicles by the road: while somebody is near enough to see them. */
	private static void posto(ServerLevel city, Evento e) {
		GrandeIncendio.Campo c = e.campo;
		pezzo("grande/gazebo", "gazebo_comando", c.x(), c.z(), c.way());
		int[] pool = davanti(c, -4, 5);
		pezzo("grande/vasca", "vasca_elicottero", pool[0], pool[1], c.way());
		int[] pad = e.pedana();
		boolean up = e.drone.inVolo(city.getGameTime());
		SetUps.toglie(up ? "grande/drone" : "grande/pedana");
		pezzo(up ? "grande/pedana" : "grande/drone", up ? "pedana_drone" : "drone_vvf", pad[0], pad[1], c.way());
		int[] mid = davanti(c, 2, 1);
		Volontari.tiene(city, "grande/posto", mid[0], mid[1], 4, true, (p, k) -> {
			int[] at = davanti(c, k == 0 ? 2 : k == 1 ? 1 : 3, k == 0 ? 1 : k == 1 ? 4 : k == 2 ? -2 : 5);
			if (p.distanceToSqr(at[0] + 0.5, p.getY(), at[1] + 0.5) > 2) {
				p.setTarget(at[0], at[1], p.activity(), 0);
			}
			switch (k) {
				case 0 -> CitizenAccessories.part(p, Abito.FORESTALE, null, Accessorio.TACCUINO, null, Gesto.INDICA);
				case 1 -> CitizenAccessories.part(p, Abito.PROTEZIONE_CIVILE, null, up ? Accessorio.RADIOCOMANDO : null, null, up ? Gesto.PORTA : Gesto.TELEFONO);
				case 2 -> CitizenAccessories.part(p, Abito.POMPIERE, Accessorio.ELMO_POMPIERE, null, null, Gesto.CHIACCHIERA);
				default -> CitizenAccessories.part(p, Abito.FORESTALE, null, Accessorio.FLABELLO, null, null);
			}
			double[] fire = e.aria == null ? new double[] {e.bosco.x(), e.bosco.z()} : e.aria.fuoco.cuore();
			p.getLookControl().setLookAt(fire[0], p.getEyeY() + 4, fire[1]);
		});
		e.mezzi.removeIf(VehicleEntity::isRemoved);
		VehicleType[] kinds = {VehicleType.FUORISTRADA_VVF, VehicleType.FUORISTRADA, VehicleType.AUTOBOTTEPOMPA, VehicleType.FUORISTRADA};
		for (int k = 0; k < c.mezzi().size() && e.mezzi.size() < c.mezzi().size(); k++) {
			double[] at = c.mezzi().get(k);
			if (city.getChunkSource().getChunkNow((int) Math.floor(at[0]) >> 4, (int) Math.floor(at[1]) >> 4) == null || e.mezzi.stream().anyMatch(v -> Math.hypot(v.getX() - at[0], v.getZ() - at[1]) < 4)) {
				continue;
			}
			VehicleEntity v = VehiclesFeature.type(kinds[k % kinds.length]).create(city, EntitySpawnReason.EVENT);
			if (v == null) {
				continue;
			}
			v.setParked(true);
			v.setColor(k == 1 ? 1 : 0); // the foresters', then the volunteers'
			v.snapTo(at[0], CityTerrain.surfaceY(city, at[0], at[1]), at[1], (float) at[2], 0f);
			v.setYBodyRot((float) at[2]);
			v.setYHeadRot((float) at[2]);
			if (city.addFreshEntity(v)) {
				e.mezzi.add(v);
			}
		}
	}

	public static void meta(ServerPlayer p, int x, int z, String label) {
		if (ServerPlayNetworking.canSend(p, Autisti.Meta.TYPE)) {
			ServerPlayNetworking.send(p, new Autisti.Meta(x, z, label, 0xFFE07A24));
		}
	}

	/** A button of the sheet of who directs. */
	private static void tasto(ServerPlayer p, String action) {
		Evento e = ora;
		if (action.startsWith("aria") && action.length() == 5 && Pompieri.volontario(p)) {
			int k = action.charAt(4) - '0';
			if (k >= 0 && k < e.fronti.size() && !e.fronti.get(k).fuoco.finito()) {
				e.aria = e.fronti.get(k);
				e.scelta = p.level().getGameTime();
			}
			return;
		}
		switch (action) {
			case "drone" -> {
				if (Pompieri.volontario(p) && e.drone.parte(p.level().getGameTime(), maestrale(e))) {
					p.sendOverlayMessage(Component.translatable(K + "drone.parte").withStyle(ChatFormatting.GREEN));
				}
			}
			case "pilota" -> {
				if (Pompieri.volontario(p) && PilotaDrone.puo(p) && e.drone.parteGuidato(p.level().getGameTime(), maestrale(e))) {
					Pagine.chiudi(p);
					e.fronti.forEach(r -> Fuochi.mostra(p, r)); // however far they are: the camera will be over them
					PilotaDrone.parte(p, e);
				}
			}
			case "terra" -> {
				e.ruoli.put(p.getUUID(), action);
				ItemStack beater = new ItemStack(PersonaggiFeature.item(Accessorio.FLABELLO));
				if (!p.getInventory().contains(s -> s.is(beater.getItem()))) {
					p.getInventory().add(beater);
				}
				Rogo r = e.fronti.stream().filter(o -> !o.fuoco.finito()).min(java.util.Comparator.comparingDouble(o -> Math.hypot(o.fuoco.cuore()[0] - p.getX(), o.fuoco.cuore()[1] - p.getZ()))).orElse(null);
				if (r != null) {
					double[] m = r.fuoco.middle(r.fuoco.vicina(p.getX(), p.getZ()));
					meta(p, (int) m[0], (int) m[1], K + "meta.terra");
				}
			}
			case "vedetta" -> {
				e.ruoli.put(p.getUUID(), action);
				meta(p, e.campo.vedetta()[0], e.campo.vedetta()[1], K + "meta.vedetta");
			}
			case "case" -> {
				e.ruoli.put(p.getUUID(), action);
				prossima(p, e);
			}
			default -> {
			}
		}
	}

	// ------------------------------------------------------------------ from a height

	/** Who is on watch tells what they see: the teams and the aircraft lose no time. */
	private static void vedette(ServerLevel city, Evento e, long now) {
		for (ServerPlayer p : city.players()) {
			if (!"vedetta".equals(e.ruoli.get(p.getUUID())) || Math.hypot(p.getX() - e.campo.vedetta()[0], p.getZ() - e.campo.vedetta()[1]) > VEDE) {
				continue;
			}
			e.avvistato = now;
			if (now / 20 % 9 == 0) {
				Rogo r = e.fronti.stream().filter(o -> !o.fuoco.finito()).max(java.util.Comparator.comparingInt(o -> o.fuoco.accese())).orElse(null);
				if (r != null) {
					double[] h = r.fuoco.testa();
					e.avvisi.merge(p.getUUID(), 1, Integer::sum);
					p.sendOverlayMessage(Component.translatable(K + "vedo", verso(h[0] - p.getX(), h[1] - p.getZ()), r.fuoco.accese(), verso(r.fuoco.wx(), r.fuoco.wz())).withStyle(ChatFormatting.AQUA));
				}
			}
		}
	}

	// ------------------------------------------------------------------ from door to door

	private static void prossima(ServerPlayer p, Evento e) {
		int best = -1;
		for (int k = 0; k < e.porte.size(); k++) {
			Casa c = e.porte.get(k);
			if (e.stato[k] < 2 && (best < 0 || Math.hypot(c.x() - p.getX(), c.z() - p.getZ()) < Math.hypot(e.porte.get(best).x() - p.getX(), e.porte.get(best).z() - p.getZ()))) {
				best = k;
			}
		}
		if (best >= 0) {
			meta(p, e.porte.get(best).x(), e.porte.get(best).z(), K + "meta.casa");
		} else {
			meta(p, 0, 0, "");
			p.sendSystemMessage(Component.translatable(K + "case_finite").withStyle(ChatFormatting.GREEN));
		}
	}

	private static void porte(ServerLevel city, Evento e, long now) {
		for (int k = 0; k < e.porte.size(); k++) {
			Casa c = e.porte.get(k);
			if (e.stato[k] == 3) {
				continue;
			}
			if (e.stato[k] == 2 && now - e.quando[k] > 22 * 20) {
				e.stato[k] = 3;
				continue;
			}
			int x = c.x() + c.wx(), z = c.z() + c.wz();
			CittadinoEntity r = InServizio.tiene(city, "grande/casa" + k, x, z, null, null);
			if (r == null) {
				continue;
			}
			e.chi[k] = r.residentId();
			boolean goes = e.stato[k] == 2;
			CitizenAccessories.part(r, null, null, goes ? Accessorio.TROLLEY : null, null, goes ? null : Gesto.BRACCIA_CONSERTE);
			if (goes) { // away from the smoke, along the way
				double[] wind = Rischio.vento(e.giorno);
				r.setTarget((int) (x + c.wx() * 6 - wind[1] * 26), (int) (z + c.wz() * 6 + wind[0] * 26), r.activity(), 1);
			} else {
				double[] fire = e.aria == null ? new double[] {e.bosco.x(), e.bosco.z()} : e.aria.fuoco.cuore();
				r.getLookControl().setLookAt(fire[0], r.getEyeY() + 5, fire[1]);
			}
		}
		if (now > e.vigili) { // where nobody has gone, the police of the town call
			e.vigili = now + VIGILI;
			for (int k = 0; k < e.porte.size(); k++) {
				Casa c = e.porte.get(k);
				if (e.stato[k] < 2 && city.players().stream().noneMatch(p -> Math.hypot(p.getX() - c.x(), p.getZ() - c.z()) < 40)) {
					e.stato[k] = 2;
					e.quando[k] = now;
					break;
				}
			}
		}
	}

	private static int porta(UUID who) {
		for (int k = 0; ora != null && k < ora.chi.length; k++) {
			if (who.equals(ora.chi[k]) && ora.stato[k] < 2) {
				return k;
			}
		}
		return -1;
	}

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		int k = porta(r.id());
		if (k < 0) {
			return;
		}
		if (ora.stato[k] == 0) {
			out.add(new DialogueOptions.Option("grande_subito", Component.translatable(K + "opzione.subito"), 7));
			return;
		}
		for (Perche one : new Perche[] {Perche.GALLINE, Perche.MEDICINE, Perche.CASA}) {
			String name = one.name().toLowerCase(java.util.Locale.ROOT);
			out.add(new DialogueOptions.Option("grande_" + name, Component.translatable(K + "opzione." + name), 7));
		}
		if (ora.drone.casa(k)) { // the drone has looked at this very house, and at how far the fire is from it
			out.add(new DialogueOptions.Option("grande_drone", Component.translatable(K + "opzione.drone"), 8));
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		int k = id.startsWith("grande_") ? porta(r.id()) : -1;
		if (k < 0) {
			return null;
		}
		Casa c = ora.porte.get(k);
		if (id.equals("grande_drone")) {
			if (!ora.drone.casa(k)) {
				return null;
			}
			ora.stato[k] = 2;
			ora.quando[k] = p.level().getGameTime();
			ora.convinti.merge(p.getUUID(), 1, Integer::sum);
			prossima(p, ora);
			return DialogueOptions.Reply.of(Spoken.of(ModLang.text(ModLang.SICILIAN, K + "viene.drone"), ModLang.text(ModLang.ITALIAN, K + "viene.drone"), ModLang.text(ModLang.ENGLISH, K + "viene.drone"), "comune"));
		}
		Perche said = Perche.valueOf(id.substring("grande_".length()).toUpperCase(java.util.Locale.ROOT));
		String why = c.perche().name().toLowerCase(java.util.Locale.ROOT), key;
		if (Evacuazione.convince(c, said)) {
			ora.stato[k] = 2;
			ora.quando[k] = p.level().getGameTime();
			ora.convinti.merge(p.getUUID(), 1, Integer::sum);
			key = K + "viene." + why;
			prossima(p, ora);
		} else {
			ora.stato[k] = 1;
			key = K + (said == Perche.SUBITO ? "no." : "ancora_no.") + why;
		}
		return DialogueOptions.Reply.of(Spoken.of(ModLang.text(ModLang.SICILIAN, key), ModLang.text(ModLang.ITALIAN, key), ModLang.text(ModLang.ENGLISH, key), "comune"));
	}

	// ------------------------------------------------------------------ it is out

	private static void fine(ServerLevel city, Evento e, long day) {
		ora = null;
		PilotaDrone.finisce(city.getServer(), e);
		e.drone.via();
		for (String piece : new String[] {"gazebo", "vasca", "drone", "pedana"}) {
			SetUps.toglie("grande/" + piece);
		}
		Volontari.tiene(city, "grande/posto", e.campo.x(), e.campo.z(), 0, false, (p, k) -> {
		});
		e.mezzi.forEach(v -> VehiclesFeature.RECALLED.add(v.getUUID()));
		double hectares = e.fronti.stream().mapToDouble(r -> r.fuoco.ettari()).sum();
		StatoProvincia s = ProvinciaServer.today(city.getServer());
		s.nota(day, e.bosco.comune(), "grande_incendio_spento", e.bosco.nome(), PaginaDopo.ettari(hectares), String.valueOf(e.porte.size()));
		ProvinciaServer.save(city.getServer());
		for (ServerPlayer p : city.getServer().getPlayerList().getPlayers()) {
			PhoneService.notify(p, Component.translatable("trapani_mafia.allerta.mittente"), "comune", Component.translatable(K + "spento", e.bosco.nome(), PaginaDopo.ettari(hectares), e.porte.size()));
			int doors = e.convinti.getOrDefault(p.getUUID(), 0), seen = Math.min(12, e.avvisi.getOrDefault(p.getUUID(), 0)), out = e.fronti.stream().mapToInt(r -> r.spente.getOrDefault(p.getUUID(), 0)).sum();
			int worth = Math.min(8, doors * 2 + seen / 3 + out / 12);
			if (worth > 0) {
				FactionsFeature.setProfile(p, FactionsFeature.profile(p).withReputation(Profile.CITY, worth));
				p.sendSystemMessage(Component.translatable(K + "grazie", doors, seen, out).withStyle(ChatFormatting.GOLD));
				meta(p, 0, 0, "");
			}
		}
	}
}
