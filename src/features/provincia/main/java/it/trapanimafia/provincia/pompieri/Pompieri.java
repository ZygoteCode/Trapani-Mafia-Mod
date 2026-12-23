package it.trapanimafia.provincia.pompieri;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.serialization.Codec;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.DelMondo;
import it.trapanimafia.core.ModLang;
import it.trapanimafia.core.Numeri;
import it.trapanimafia.core.Oggi;
import it.trapanimafia.core.TrapaniCommands;
import it.trapanimafia.core.TrapaniSounds;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.factions.FactionsFeature;
import it.trapanimafia.factions.Profile;
import it.trapanimafia.personaggi.Accessorio;
import it.trapanimafia.personaggi.CitizenAccessories;
import it.trapanimafia.personaggi.PersonaggiFeature;
import it.trapanimafia.personaggi.fauna.AnimaleEntity;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.provincia.Volontari;
import it.trapanimafia.provincia.pompieri.Lavoro.Esito;
import it.trapanimafia.provincia.pompieri.Uscite.Uscita;
import it.trapanimafia.realestate.InServizio;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Abito;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.usi.Usi;
import it.trapanimafia.vehicles.PathDriver;
import it.trapanimafia.vehicles.Precedenza;
import it.trapanimafia.vehicles.Soste;
import it.trapanimafia.vehicles.VehicleEntity;
import it.trapanimafia.vehicles.VehicleType;
import it.trapanimafia.vehicles.VehiclesFeature;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.live.Pieces;
import it.trapanimafia.world.live.SetUps;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import net.minecraft.world.entity.EntitySpawnReason;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;

/**
 * The fire brigade in the streets (phase 26 [VF-1, VF-2, VF-3, VF-4, VF-18, VF-20, VF-24, VF-25, VF-26]): during the day something happens near who is about in a town; somebody calls the 112, the player or a
 * neighbour; the pumper comes along the real streets from the side of its station, the crew of three gets off, puts down what it needs and works; whoever wants can give a hand; then they go. A call nobody has seen
 * is one of those of the day all the same, and the board of the station tells of it. Nobody gets hurt, no block changes. Server thread.
 */
public final class Pompieri implements DialogueOptions.Provider {
	static final String K = "trapani_mafia.vvf.";
	private static final SoundEvent MIAGOLIO = TrapaniSounds.register("miagolio");

	enum Stato {
		/** Nobody has called yet; a player drives there with the pumper; they are on their way, not in sight; the pumper drives up; they work; they go. */
		VISTO, GUIDATA, CHIAMATI, IN_ARRIVO, AL_LAVORO, VIA
	}

	/** A call with somebody to see it. */
	static final class Chiamata {
		final int id;
		Posto posto;
		final String comune;
		final Sedi.Sede sede;
		Lavoro lavoro;
		/** When it is one of those of the day, its name for the board. */
		final String del;
		Stato stato = Stato.VISTO;
		long da;
		UUID chi;
		VehicleEntity mezzo, auto;
		final PathDriver guida = new PathDriver();
		AnimaleEntity gatto;
		UUID vicino;
		/** The player who drives the pumper, on a shift; whether they have left it. */
		UUID guidatore;
		boolean lasciata, guardato;

		Chiamata(int id, Posto posto, String comune, String del, long now) {
			this.id = id;
			this.posto = posto;
			this.comune = comune;
			this.del = del;
			sede = Sedi.vicina(posto.x(), posto.z());
			lavoro = new Lavoro(posto.caso());
			da = now;
		}

		String key() {
			return "vvf/" + id;
		}

		void passa(Stato to, long now) {
			stato = to;
			da = now;
		}

		double far(net.minecraft.world.entity.Entity e) {
			return Math.hypot(e.getX() - posto.x(), e.getZ() - posto.z());
		}
	}

	/** How many at once; after how many ticks a neighbour calls; how long the pumper has to arrive; how far one is when it is given up. */
	private static final int INSIEME = 2, VICINO_CHIAMA = 60 * 20, ARRIVO_MASSIMO = 70 * 20;
	private static final double PERSO = 190, SENTE = 140;
	private static final float CORSA = 0.62f, VIE = 0.42f, PASSO = 0.3f, PASSO_VIE = 0.24f;

	static final List<Chiamata> ATTIVE = new ArrayList<>();
	/** The calls of the day that have been looked at, by their name. */
	/** The cars of who is still telephoning to the garage: they go when nobody looks. */
	private static final List<VehicleEntity> RIMASTE = new ArrayList<>();
	private static final Set<String> VISTE = new HashSet<>();
	private static long giorno = Long.MIN_VALUE;
	private static int next = 1, cercando;
	private static DelMondo<Map<String, String>> aiutanti;
	private static final Oggi GRAZIE = new Oggi("vvf_grazie");
	/** How many names of who has helped are kept. */
	private static final int RICORDATI = 60;

	private Pompieri() {
	}

	public static void register() {
		aiutanti = new DelMondo<>("vvf_aiutanti", Codec.unboundedMap(Codec.STRING, Codec.STRING), Map.of());
		TurnoVolontario.register();
		DialogueOptions.register(new Pompieri());
		ServerTickEvents.END_LEVEL_TICK.register(level -> {
			if (level.dimension() == TrapaniWorld.LEVEL) {
				tick(level);
			}
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			ATTIVE.clear();
			TurnoVolontario.clear();
			VISTE.clear();
			RIMASTE.clear();
			giorno = Long.MIN_VALUE;
			cercando = 0;
		});
		Function<ServerPlayer, String> before = Numeri.CALLS.get(Numeri.EMERGENZA);
		Numeri.CALLS.put(Numeri.EMERGENZA, p -> {
			String said = chiama(p);
			return said != null ? said : before == null ? "trapani_mafia.numeri.112.risposta" : before.apply(p);
		});
		Usi.on(Pompieri::mano, "gabbietta_gatto", "ramo_caduto", "manichetta_stesa", "estintore", "scala_italiana");
		// the stations: the board, a pumper that waits
		SetUps.register((long day) -> Sedi.all().stream().map(s -> new SetUps.SetUp("vvf/bacheca/" + s.id(), s.bx(), s.bz(), 0, 24,
				() -> new Pieces().add("bacheca_pompieri", s.bx(), CityTerrain.standY(s.bx(), s.bz()), s.bz(), s.way()).blocks())).toList());
		Soste.register(day -> {
			List<Soste.Sosta> out = new ArrayList<>();
			for (int k = 0; k < Sedi.all().size(); k++) {
				Sedi.Sede s = Sedi.all().get(k);
				out.add(new Soste.Sosta(VehicleType.AUTOPOMPA, k % VehicleType.COLORS, s.mx(), s.mz(), s.yaw(), false, "", 0, 24));
			}
			return out;
		});
		Usi.on((p, city, pos, state) -> {
			Sedi.Sede s = Sedi.all().stream().filter(o -> Math.hypot(o.bx() - pos.getX(), o.bz() - pos.getZ()) < 4).findFirst().orElse(null);
			if (s != null) {
				Pagine.mostra(p, "vvf:" + s.id());
			}
			return s != null;
		}, "bacheca_pompieri");
		Pagine.register("vvf", new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				Sedi.Sede s = Sedi.di(about);
				if (s == null || !(p.level() instanceof ServerLevel city)) {
					return null;
				}
				long clock = city.getOverworldClockTime();
				long day = CityCalendar.day(clock);
				double hour = CityCalendar.hour(clock);
				return PaginaSede.di(s, day, hour, aiutanti.di(city.getServer()), new PaginaSede.Chi(TurnoVolontario.di(p), p.getUUID().toString(), TurnoVolontario.inTurno(p), TurnoVolontario.perche(p, s, day, hour)));
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				Sedi.Sede s = Sedi.di(about);
				if (s != null && p.level() instanceof ServerLevel city && city.dimension() == TrapaniWorld.LEVEL && Math.hypot(p.getX() - s.bx(), p.getZ() - s.bz()) < 12) {
					TurnoVolontario.tasto(p, city, s, action);
				}
			}
		});
		TrapaniCommands.contribute((root, context) -> root.then(Commands.literal("pompieri").requires(TrapaniCommands.ADMIN).then(Commands.argument("caso", StringArgumentType.word())
				.suggests((c, b) -> {
					for (Caso one : Caso.values()) {
						b.suggest(one.id());
					}
					return b.buildFuture();
				}).executes(c -> {
					ServerPlayer p = c.getSource().getPlayerOrException();
					Caso what = Caso.di(StringArgumentType.getString(c, "caso"));
					boolean ok = what != null && p.level() instanceof ServerLevel city && city.dimension() == TrapaniWorld.LEVEL && cerca(city, p, what, "");
					c.getSource().sendSuccess(() -> Component.translatable(K + (ok ? "prova" : "prova_no")), false);
					return ok ? 1 : 0;
				}))));
	}

	// ------------------------------------------------------------------ what happens in the day

	private static void tick(ServerLevel city) {
		long now = city.getGameTime();
		if (now % 20 == 12) {
			TurnoVolontario.tick(city);
		}
		if (now % 40 == 19) {
			guarda(city);
			RIMASTE.removeIf(v -> {
				boolean gone = v.isRemoved() || city.getNearestPlayer(v.getX(), v.getY(), v.getZ(), 64, false) == null;
				if (gone) {
					v.discard();
				}
				return gone;
			});
		}
		for (Chiamata c : List.copyOf(ATTIVE)) {
			guida(city, c, now);
			gatto(city, c, now);
			if (now % 20 == Math.floorMod(c.id * 7, 20)) {
				secondo(city, c, now);
			}
		}
	}

	/** Whether the hour of a call has come in a town where somebody is about. */
	private static void guarda(ServerLevel city) {
		long clock = city.getOverworldClockTime(), day = CityCalendar.day(clock);
		double hour = CityCalendar.hour(clock);
		if (day != giorno) {
			giorno = day;
			VISTE.clear();
		}
		Map<String, ServerPlayer> about = new HashMap<>();
		for (ServerPlayer p : city.players()) {
			Comuni.Profilo c = Comuni.at(p.getX(), p.getZ());
			if (c != null) {
				about.putIfAbsent(c.id(), p);
			}
		}
		about.forEach((town, p) -> {
			for (Uscita u : Uscite.del(day, Comuni.of(town))) {
				String name = Uscite.nome(day, town, u.numero());
				// a call of an hour ago is over: who comes now finds the street as it always is
				if (hour >= u.ora() && VISTE.add(name) && hour < u.ora() + 0.8 && ATTIVE.size() + cercando < INSIEME) {
					cerca(city, p, u.caso(), name);
				}
			}
		});
	}

	/** Looks for the place, aside, and puts it there. */
	private static boolean cerca(ServerLevel city, ServerPlayer p, Caso what, String name) {
		double x = p.getX(), z = p.getZ();
		CityRepository.Loaded data = CityRepository.ready((int) x, (int) z);
		Comuni.Profilo town = Comuni.at(x, z);
		if (data == null || town == null) {
			return false;
		}
		cercando++;
		long seed = city.getRandom().nextLong();
		Sedi.Sede s = Sedi.vicina(x, z);
		Util.backgroundExecutor().execute(() -> {
			Posto found = null;
			try {
				found = Posto.cerca(data, what, x, z, new int[] {s.x(), s.z()}, seed);
			} catch (RuntimeException e) {
				it.trapanimafia.TrapaniMafiaMod.LOGGER.warn("Vigili del fuoco a {}", town.nome(), e);
			}
			Posto at = found;
			city.getServer().execute(() -> {
				cercando--;
				Posto here = ciSta(city, at);
				if (here != null) {
					ATTIVE.add(new Chiamata(next++, here, town.id(), name, city.getGameTime()));
				}
			});
		});
		return true;
	}

	/** The place as the world has it now: the trunk is there, the branch of the cat finds air; null when it does not do. */
	private static Posto ciSta(ServerLevel city, Posto p) {
		if (p == null || city.getChunkSource().getChunkNow(p.x() >> 4, p.z() >> 4) == null) {
			return null;
		}
		if (p.caso() == Caso.GATTO) {
			int up = Scena.ramo(city, p);
			return up < 0 ? null : p.alto(up);
		}
		for (Scena.Cosa c : Scena.prima(p)) {
			if (!SetUps.fits(city, c.blocchi())) {
				return null;
			}
		}
		return p;
	}

	/** Once the place of a shift can be looked at: as it is, or else a car by the kerb near there. @return whether the scene goes on */
	private static boolean guarda(ServerLevel city, Chiamata c) {
		if (city.getChunkSource().getChunkNow(c.posto.x() >> 4, c.posto.z() >> 4) == null) {
			return false;
		}
		c.guardato = true;
		Posto here = ciSta(city, c.posto);
		if (here == null) {
			CityRepository.Loaded data = CityRepository.ready(c.posto.x(), c.posto.z());
			here = data == null ? null : ciSta(city, Posto.cerca(data, Caso.AUTO, c.posto.x(), c.posto.z(), new int[] {c.sede.x(), c.sede.z()}, c.id * 31L));
		}
		if (here == null) {
			c.lasciata = true;
			return false;
		}
		c.posto = here;
		c.lavoro = new Lavoro(here.caso());
		return true;
	}

	/** A call for who is on a shift: they drive there. */
	static Chiamata perTurno(ServerLevel city, Posto at, String town, UUID who) {
		Chiamata c = new Chiamata(next++, at, town, "", city.getGameTime());
		c.stato = Stato.GUIDATA;
		c.guidatore = who;
		ATTIVE.add(c);
		return c;
	}

	/** The pumper of a shift has stopped there: the crew gets off. */
	static void sulPosto(ServerLevel city, Chiamata c, VehicleEntity truck) {
		c.mezzo = truck;
		Precedenza.accende(truck, 1);
		c.passa(Stato.AL_LAVORO, city.getGameTime());
	}

	// ------------------------------------------------------------------ the pumper

	/** Every tick: it drives up, or away. */
	private static void guida(ServerLevel city, Chiamata c, long now) {
		if (c.mezzo == null || c.guidatore != null || c.stato != Stato.IN_ARRIVO && c.stato != Stato.VIA) {
			return;
		}
		if (c.mezzo.isRemoved()) {
			c.mezzo = null;
			return;
		}
		boolean come = c.stato == Stato.IN_ARRIVO;
		if (!come && now - c.da < 60) {
			return; // they get on
		}
		boolean unseen = city.getNearestPlayer(c.mezzo.getX(), c.mezzo.getY(), c.mezzo.getZ(), 120, false) == null;
		boolean there = c.guida.done() || c.guida.step(city, c.mezzo, come ? CORSA : PASSO, come ? VIE : PASSO_VIE, unseen, false);
		if (come && (there || now - c.da > ARRIVO_MASSIMO)) {
			// it has arrived; or something has kept it too long, and it is here already
			double[] at = c.posto.stop();
			if (Math.hypot(c.mezzo.getX() - at[0], c.mezzo.getZ() - at[1]) > 14) {
				mette(c.mezzo, city, at[0] - at[3] * c.posto.corsia(), at[1] + at[2] * c.posto.corsia(), (float) Math.toDegrees(Math.atan2(-at[2], at[3])));
			}
			Precedenza.accende(c.mezzo, 1);
			c.passa(Stato.AL_LAVORO, now);
		} else if (!come && (there || unseen || now - c.da > 1_200)) {
			c.mezzo.discard();
			c.mezzo = null;
		}
	}

	private static void mette(VehicleEntity v, ServerLevel city, double x, double z, float yaw) {
		v.snapTo(x, CityTerrain.surfaceY(city, x, z), z, yaw, 0f);
		v.setYBodyRot(yaw);
		v.setYHeadRot(yaw);
	}

	/** Puts the pumper on its way at the first point of it that is loaded and that nobody has before their eyes. */
	private static boolean parte(ServerLevel city, Chiamata c) {
		List<double[]> way = c.posto.arrivo();
		for (int k = 0; k < way.size() - 1; k++) {
			double[] a = way.get(k), b = way.get(k + 1);
			double len = Math.max(1e-6, Math.hypot(b[0] - a[0], b[1] - a[1])), ux = (b[0] - a[0]) / len, uz = (b[1] - a[1]) / len;
			for (double s = 0; s < len; s += 8) {
				double x = a[0] + ux * s - uz * c.posto.corsia(), z = a[1] + uz * s + ux * c.posto.corsia();
				boolean last = k == way.size() - 2 && s + 8 >= len;
				if (city.getChunkSource().getChunkNow(Mth.floor(x) >> 4, Mth.floor(z) >> 4) == null || !last && city.getNearestPlayer(x, 65, z, 40, false) != null) {
					continue;
				}
				VehicleEntity v = VehiclesFeature.type(VehicleType.AUTOPOMPA).create(city, EntitySpawnReason.EVENT);
				if (v == null) {
					return false;
				}
				v.setTraffic(true);
				v.setColor(Sedi.all().indexOf(c.sede) % VehicleType.COLORS);
				mette(v, city, x, z, (float) Math.toDegrees(Math.atan2(-ux, uz)));
				if (!city.addFreshEntity(v)) {
					return false;
				}
				List<double[]> rest = new ArrayList<>();
				rest.add(new double[] {a[0] + ux * s, a[1] + uz * s});
				rest.addAll(way.subList(k + 1, way.size()));
				c.guida.urgent = c.posto.caso().sirena;
				c.guida.lane(c.posto.corsia());
				c.guida.follow(rest);
				c.mezzo = v;
				Precedenza.accende(v, c.posto.caso().sirena ? 2 : 1);
				return true;
			}
		}
		return false;
	}

	// ------------------------------------------------------------------ second by second

	private static void secondo(ServerLevel city, Chiamata c, long now) {
		if (c.lasciata || c.stato != Stato.GUIDATA && city.players().stream().allMatch(p -> c.far(p) > PERSO)) {
			chiude(city, c, false);
			return;
		}
		if (c.stato == Stato.GUIDATA && !c.guardato && !guarda(city, c)) {
			return;
		}
		Posto p = c.posto;
		boolean there = c.stato == Stato.AL_LAVORO, over = c.stato == Stato.VIA;
		if (!over && !(p.caso() == Caso.RAMO && there && c.lavoro.parte() > 0.92)) {
			Scena.cose(c.key() + "/a", Scena.prima(p)).forEach(SetUps::add);
		} else {
			Scena.cose(c.key() + "/a", Scena.prima(p)).forEach(s -> SetUps.toglie(s.id()));
		}
		if (there) {
			Scena.cose(c.key() + "/b", Scena.durante(p)).forEach(SetUps::add);
		}
		segni(city, c);
		vicino(city, c, now);
		switch (c.stato) {
			case GUIDATA -> {
			}
			case VISTO -> {
				if (now - c.da > VICINO_CHIAMA) {
					c.passa(Stato.CHIAMATI, now);
				}
			}
			case CHIAMATI -> {
				if (now - c.da > Uscite.attesa(c.sede.km(p.x(), p.z())) * 20L) {
					// where no street can be driven from, they are there on foot from the corner
					c.passa(parte(city, c) ? Stato.IN_ARRIVO : Stato.AL_LAVORO, now);
				}
			}
			case IN_ARRIVO -> {
				if (c.mezzo == null) {
					c.passa(Stato.AL_LAVORO, now);
				}
			}
			case AL_LAVORO -> {
				squadra(city, c);
				// on a shift one is one of the crew: without one's hands it takes twice as long
				if (now - c.da > 100 && (c.guidatore == null || now / 20 % 2 == 0)) {
					c.lavoro.secondo();
				}
				if (c.lavoro.caso == Caso.GATTO) {
					for (ServerPlayer q : city.players()) {
						if (q.isSprinting() && c.far(q) < 7 && !c.lavoro.finito()) {
							c.lavoro.corre();
							q.sendOverlayMessage(Component.translatable(K + "gatto_scappa").withStyle(ChatFormatting.YELLOW));
						}
					}
				}
				if (c.lavoro.finito() && now - c.da > 160) {
					finito(city, c);
					c.passa(Stato.VIA, now);
					Scena.cose(c.key() + "/b", Scena.durante(p)).stream().filter(s -> !s.id().contains("gabbietta")).forEach(s -> SetUps.toglie(s.id()));
				}
			}
			case VIA -> {
				long since = now - c.da;
				if (since < 60) {
					sale(city, c);
				} else if (since < 80) {
					Volontari.sparisce(c.key());
					if (c.guidatore != null) {
						c.mezzo = null; // the player drives it on
					} else if (c.mezzo != null) {
						Precedenza.accende(c.mezzo, 0);
						c.guida.urgent = false;
						c.guida.follow(p.partenza());
					}
				} else if (c.mezzo == null || since > 1_400) {
					chiude(city, c, true);
				}
			}
		}
	}

	/** The smoke, the water, the sawdust. */
	private static void segni(ServerLevel city, Chiamata c) {
		Posto p = c.posto;
		double left = c.stato == Stato.VIA ? 0 : 1 - c.lavoro.parte();
		double x = p.x() + 0.5, z = p.z() + 0.5;
		boolean there = c.stato == Stato.AL_LAVORO;
		switch (p.caso()) {
			case PENTOLA -> {
				double y = CityTerrain.standY(p.x() + p.wx(), p.z() + p.wz()) + 4.4;
				city.sendParticles(left > 0.35 ? ParticleTypes.LARGE_SMOKE : ParticleTypes.CLOUD, x + p.wx() * 0.75, y, z + p.wz() * 0.75, (int) Math.ceil(14 * left), 0.35 + 0.2 * Math.abs(p.wz()), 0.25, 0.35 + 0.2 * Math.abs(p.wx()), 0.012);
			}
			case AUTO -> {
				if (c.auto == null && c.stato != Stato.VIA) {
					auto(city, c);
				}
				if (c.auto != null && left > 0.02) {
					double yaw = Math.toRadians(c.auto.getYRot()), fx = c.auto.getX() - Math.sin(yaw) * 1.35, fz = c.auto.getZ() + Math.cos(yaw) * 1.35, y = c.auto.getY() + 1.0;
					city.sendParticles(there && left < 0.5 ? ParticleTypes.CLOUD : ParticleTypes.LARGE_SMOKE, fx, y, fz, (int) Math.ceil(12 * left), 0.3, 0.1, 0.3, 0.015);
					if (!there || left > 0.6) {
						city.sendParticles(ParticleTypes.SMALL_FLAME, fx, y - 0.05, fz, 5, 0.25, 0.04, 0.25, 0.004);
					}
				}
			}
			case CANTINA -> {
				if (there && left > 0) {
					double y = CityTerrain.standY(p.x() + 3 * p.wx(), p.z() + 3 * p.wz());
					city.sendParticles(ParticleTypes.SPLASH, x + p.wx() * 3.4, y + 0.1, z + p.wz() * 3.4, 26, 0.3, 0.05, 0.3, 0.1);
				}
			}
			case RAMO -> {
				if (there && left > 0.08) {
					int y = CityTerrain.standY(p.x(), p.z());
					city.sendParticles(ParticleTypes.WHITE_ASH, x, y + 0.6, z, 20, 0.6, 0.3, 0.6, 0.02);
					city.playSound(null, new BlockPos(p.x(), y, p.z()), net.minecraft.sounds.SoundEvents.AXE_STRIP, SoundSource.NEUTRAL, 0.8f, 0.8f + city.getRandom().nextFloat() * 0.2f);
				}
			}
			default -> {
			}
		}
	}

	/** The car with its bonnet that smokes. */
	private static void auto(ServerLevel city, Chiamata c) {
		Posto p = c.posto;
		VehicleEntity v = VehiclesFeature.type(VehicleType.UTILITARIA).create(city, EntitySpawnReason.EVENT);
		if (v == null) {
			return;
		}
		// along the kerb: the pavement is on its right
		mette(v, city, p.x() + 0.5, p.z() + 0.5, (float) Math.toDegrees(Math.atan2(-p.wz(), -p.wx())));
		v.setParked(true);
		v.setColor(c.id % VehicleType.COLORS);
		c.auto = city.addFreshEntity(v) ? v : null;
	}

	/** Whoever has seen it first: they telephone, then they wait. */
	private static void vicino(ServerLevel city, Chiamata c, long now) {
		if (c.stato == Stato.VIA && now - c.da > 200) {
			return;
		}
		int[] at = Scena.vicino(c.posto);
		CittadinoEntity e = InServizio.tiene(city, c.key(), at[0], at[1], null, null);
		if (e != null) {
			c.vicino = e.residentId();
			boolean calls = c.stato == Stato.CHIAMATI && c.chi == null && now - c.da < 300;
			CitizenAccessories.part(e, null, null, null, null, calls ? Gesto.TELEFONO : c.stato == Stato.VIA ? null : Gesto.BRACCIA_CONSERTE);
			e.getLookControl().setLookAt(c.posto.x() + 0.5, e.getEyeY() + (c.posto.caso() == Caso.GATTO ? 2 : 0), c.posto.z() + 0.5);
		}
	}

	private static void squadra(ServerLevel city, Chiamata c) {
		double[] stop = c.mezzo != null ? new double[] {c.mezzo.getX(), c.mezzo.getZ()} : new double[] {c.posto.x() + c.posto.wx() * 3, c.posto.z() + c.posto.wz() * 3};
		Volontari.tiene(city, c.key(), Mth.floor(stop[0]), Mth.floor(stop[1]), 3, true, (e, k) -> {
			int[] at = Scena.squadra(c.posto, k);
			if (e.distanceToSqr(at[0] + 0.5, e.getY(), at[1] + 0.5) > 1.6) {
				e.setTarget(at[0], at[1], e.activity(), 0);
			}
			CitizenAccessories.part(e, Abito.POMPIERE, Accessorio.ELMO_POMPIERE, null, null, k == 0 ? Gesto.CHIACCHIERA : c.posto.caso().gesto);
			e.getLookControl().setLookAt(c.posto.x() + 0.5, e.getEyeY(), c.posto.z() + 0.5);
		});
	}

	/** Back to the pumper. */
	private static void sale(ServerLevel city, Chiamata c) {
		if (c.mezzo == null) {
			return;
		}
		int x = Mth.floor(c.mezzo.getX()), z = Mth.floor(c.mezzo.getZ());
		Volontari.tiene(city, c.key(), x, z, 0, true, (e, k) -> {
			e.setTarget(x, z, e.activity(), 2);
			CitizenAccessories.part(e, Abito.POMPIERE, Accessorio.ELMO_POMPIERE, null, null, null);
		});
	}

	/** Every tick: the cat on its branch, then down the ladder into the cage. */
	private static void gatto(ServerLevel city, Chiamata c, long now) {
		if (c.posto.caso() != Caso.GATTO) {
			return;
		}
		Posto p = c.posto;
		if (c.gatto == null || c.gatto.isRemoved()) {
			if (!SetUps.up(c.key() + "/a/ramo_gatto/0") && c.stato != Stato.VIA) {
				return;
			}
			c.gatto = PersonaggiFeature.GATTO.create(city, EntitySpawnReason.EVENT);
			if (c.gatto == null) {
				return;
			}
			c.gatto.look(Scena.manto(c.id));
			c.gatto.snapTo(p.x() + 0.5 + p.wx(), 65, p.z() + 0.5 + p.wz(), 0, 0);
			city.addFreshEntity(c.gatto);
		}
		int[] foot = {p.x() + p.wx(), p.z() + p.wz()};
		double y = CityTerrain.standY(foot[0], foot[1]), x = foot[0] + 0.5 + p.wx() * 0.1, z = foot[1] + 0.5 + p.wz() * 0.1, up = p.alto() + 0.3;
		float yaw = (float) Math.toDegrees(Math.atan2(-p.wx(), p.wz()));
		boolean down = c.stato == Stato.VIA;
		if (down) {
			// down along the ladder, then to the cage
			BlockPos cage = SetUps.posto(c.key() + "/b/gabbietta_gatto/1");
			double k = Math.min(1, (now - c.da) / 46.0), first = Math.min(1, k * 1.8), then = Math.max(0, (k - 0.55) / 0.45);
			double cx = cage == null ? x + p.wx() : cage.getX() + 0.5, cz = cage == null ? z + p.wz() : cage.getZ() + 0.5;
			up = (p.alto() + 0.3) * (1 - first) + 0.08 * then;
			yaw = then > 0 ? (float) Math.toDegrees(Math.atan2(-(cx - x), cz - z)) : yaw;
			x = Mth.lerp(then, x + (p.wx() * 0.35 + p.px() * 0.6) * Math.min(1, first * 3), cx);
			z = Mth.lerp(then, z + (p.wz() * 0.35 + p.pz() * 0.6) * Math.min(1, first * 3), cz);
		}
		c.gatto.keep(x, y + up, z, yaw, 12);
		boolean calm = c.stato == Stato.AL_LAVORO && c.lavoro.parte() > 0.55;
		c.gatto.act(down ? now - c.da > 60 ? AnimaleEntity.Atto.SDRAIATA : AnimaleEntity.Atto.RIPOSO : calm ? c.lavoro.parte() > 0.8 ? AnimaleEntity.Atto.BRUCA : AnimaleEntity.Atto.RIPOSO : AnimaleEntity.Atto.BELA);
		if (!calm && !down && now % 110 == Math.floorMod(c.id * 31, 110)) {
			city.playSound(null, c.gatto, MIAGOLIO, SoundSource.NEUTRAL, 1.4f, 0.95f + city.getRandom().nextFloat() * 0.15f);
		}
	}

	/** It is done: who has helped, and who has called, is thanked. */
	private static void finito(ServerLevel city, Chiamata c) {
		long day = CityCalendar.day(city.getOverworldClockTime());
		String town = Comuni.of(c.comune).nome();
		if (c.guidatore != null && city.getServer().getPlayerList().getPlayer(c.guidatore) instanceof ServerPlayer driver) {
			TurnoVolontario.finito(driver, c);
		}
		for (ServerPlayer p : city.players()) {
			boolean helped = c.lavoro.mani.getOrDefault(p.getUUID(), 0) > 0, called = p.getUUID().equals(c.chi);
			if (c.far(p) < 40) {
				p.sendSystemMessage(Component.translatable(K + "fine." + c.posto.caso().id()).withStyle(ChatFormatting.GRAY));
			}
			if (!helped && !called) {
				continue;
			}
			if (GRAZIE.getOrDefault(p.getUUID(), Long.MIN_VALUE) != day) {
				GRAZIE.put(p.getUUID(), day);
				FactionsFeature.setProfile(p, FactionsFeature.profile(p).withReputation(Profile.CITY, helped ? 2 : 1));
			}
			PhoneService.notify(p, Component.translatable(K + "mittente"), "comune", Component.translatable(K + (helped ? "grazie_mano" : "grazie_chiamata"), town));
			if (helped && !c.del.isEmpty()) {
				Map<String, String> all = new HashMap<>(aiutanti.di(city.getServer()));
				all.merge(c.del, p.getGameProfile().name(), (a, b) -> a.contains(b) ? a : a + ", " + b);
				while (all.size() > RICORDATI) {
					all.remove(all.keySet().stream().min(java.util.Comparator.comparingLong(k -> Long.parseLong(k.substring(0, k.indexOf('/'))))).orElseThrow());
				}
				aiutanti.salva(city.getServer(), Map.copyOf(all));
			}
		}
	}

	/** Nothing is left of it. */
	private static void chiude(ServerLevel city, Chiamata c, boolean seen) {
		if (c.mezzo != null && c.guidatore == null) {
			c.mezzo.discard();
		}
		if (c.gatto != null) {
			c.gatto.discard();
		}
		if (c.auto != null && !seen) {
			c.auto.discard();
		} else if (c.auto != null) {
			RIMASTE.add(c.auto);
		}
		Volontari.sparisce(c.key());
		Scena.cose(c.key() + "/a", Scena.prima(c.posto)).forEach(s -> SetUps.toglie(s.id()));
		Scena.cose(c.key() + "/b", Scena.durante(c.posto)).forEach(s -> SetUps.toglie(s.id()));
		ATTIVE.remove(c);
	}

	// ------------------------------------------------------------------ what the player does

	private static Chiamata vicina(net.minecraft.world.entity.Entity e, double within) {
		Chiamata best = null;
		for (Chiamata c : ATTIVE) {
			if (c.far(e) < within && (best == null || c.far(e) < best.far(e))) {
				best = c;
			}
		}
		return best;
	}

	/** A call to the 112 from near something. @return what the operator says, or null when there is nothing about */
	private static String chiama(ServerPlayer p) {
		Chiamata c = p.level().dimension() == TrapaniWorld.LEVEL ? vicina(p, SENTE) : null;
		if (c == null || c.stato == Stato.VIA) {
			return null;
		}
		if (c.stato != Stato.VISTO) {
			return K + "112.gia";
		}
		c.chi = p.getUUID();
		c.passa(Stato.CHIAMATI, p.level().getGameTime());
		return K + "112." + c.posto.caso().id();
	}

	/** A click on a piece of theirs: a hand, or the reason why not. */
	private static boolean mano(ServerPlayer p, ServerLevel city, BlockPos pos, net.minecraft.world.level.block.state.BlockState state) {
		Chiamata c = vicina(p, 14);
		if (c == null) {
			return false;
		}
		aiuta(p, city, c, pos);
		return true;
	}

	private static Esito aiuta(ServerPlayer p, ServerLevel city, Chiamata c, BlockPos at) {
		long now = city.getGameTime();
		Esito e = c.lavoro.aiuta(p.getUUID(), now, c.stato == Stato.AL_LAVORO && now - c.da > 60, p.isSprinting());
		String key = e == Esito.BENE ? "mano." + c.posto.caso().id() : c.stato == Stato.VIA ? "no.finito" : "no." + e.name().toLowerCase(java.util.Locale.ROOT);
		p.sendOverlayMessage(Component.translatable(K + key).withStyle(e == Esito.BENE ? ChatFormatting.GREEN : ChatFormatting.YELLOW));
		if (e == Esito.BENE) {
			p.swing(net.minecraft.world.InteractionHand.MAIN_HAND, net.minecraft.world.item.component.SwingAnimation.DEFAULT, true);
			SoundEvent heard = switch (c.posto.caso()) {
				case GATTO, PORTA -> net.minecraft.sounds.SoundEvents.BAMBOO_WOOD_BUTTON_CLICK_ON;
				case RAMO -> net.minecraft.sounds.SoundEvents.AXE_STRIP.value();
				case AUTO -> net.minecraft.sounds.SoundEvents.FIRE_EXTINGUISH;
				case PENTOLA, CANTINA -> net.minecraft.sounds.SoundEvents.GENERIC_SPLASH;
			};
			city.playSound(null, at, heard, SoundSource.PLAYERS, 0.6f, 0.9f + city.getRandom().nextFloat() * 0.2f);
		}
		return e;
	}

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		String place = Volontari.posto("vvf/", r.id());
		Chiamata c = di(place, r.id());
		if (c == null) {
			return;
		}
		out.add(new DialogueOptions.Option("vvf_che", Component.translatable(K + "opzione.che"), 6));
		if (place != null && c.stato == Stato.AL_LAVORO) {
			out.add(new DialogueOptions.Option("vvf_mano", Component.translatable(K + "opzione.mano"), 5));
		}
	}

	private static Chiamata di(String place, UUID who) {
		for (Chiamata c : ATTIVE) {
			if (c.key().equals(place) || who.equals(c.vicino) && c.stato != Stato.VIA) {
				return c;
			}
		}
		return null;
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		if (!id.equals("vvf_che") && !id.equals("vvf_mano")) {
			return null;
		}
		String place = Volontari.posto("vvf/", r.id());
		Chiamata c = di(place, r.id());
		if (c == null) {
			return null;
		}
		String what = c.posto.caso().id();
		String key = K + (id.equals("vvf_mano") ? "come." + what : place != null ? "vigile." + what : (c.stato == Stato.VISTO ? "vicino." : "vicino_attesa.") + what);
		return DialogueOptions.Reply.of(Spoken.of(ModLang.text(ModLang.SICILIAN, key), ModLang.text(ModLang.ITALIAN, key), ModLang.text(ModLang.ENGLISH, key), "comune"));
	}
}
