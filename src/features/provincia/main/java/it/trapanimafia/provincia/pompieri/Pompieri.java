package it.trapanimafia.provincia.pompieri;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.serialization.Codec;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.Coda;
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
import it.trapanimafia.provincia.ProvinciaServer;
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
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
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
 * The fire brigade in the streets (phase 26 [VF-1, VF-2, VF-3, VF-4, VF-18, VF-20, VF-23...VF-27]): during the day something happens near who is about in a town; somebody calls the 112, the player or a
 * neighbour; the trucks it takes come along the real streets from the side of their station ({@link Convoglio}), the crew gets off, puts down what it needs ({@link Scena}) and works one step after the other ({@link Lavoro}); whoever wants
 * can give a hand; then they go. A call nobody has seen is one of those of the day all the same, and the board of the station tells of it. No block changes for good. Server thread.
 */
public final class Pompieri implements DialogueOptions.Provider {
	static final String K = "trapani_mafia.vvf.";
	private static final SoundEvent MIAGOLIO = TrapaniSounds.register("miagolio");
	static final SoundEvent CESOIA = TrapaniSounds.register("cesoia_morsa");

	enum Stato {
		/** Nobody has called yet; a player drives there with the pumper; they are on their way, not in sight; the trucks drive up; they work; they go. */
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
		Convoglio mezzi;
		Comparse comparse = new Comparse();
		AnimaleEntity gatto;
		/** The flat that burns, null for the other calls. */
		InCasa casa;
		/** Who is lost in the country, null for the other calls. */
		Dispersi ricerca;
		/** Who is out at sea, null for the other calls. */
		InMare mare;
		/** What lies on the sea bed, null for the other calls. */
		SulFondo fondo;
		/** The middle of the thing the animal is in: {x, z}. */
		double[] centro;
		/** The water of the trucks, in litres; whether the hose of a hydrant is on, whether it has been asked for. */
		double acqua = Idranti.AUTOPOMPA;
		boolean idrante, chiesto;
		UUID vicino;
		/** The player who drives the pumper, on a shift; whether they have left it. */
		UUID guidatore;
		boolean lasciata, guardato;
		/** Whether the crew is still at another call, and one waits for it. */
		boolean attende;
		/** The step the crew has last told of; how many questions of the 112 have been answered, how many well; how many ticks the ladder takes to fold. */
		int detto = -1, risposte, buone, piega;

		Chiamata(int id, Posto posto, String comune, String del, long now, long clock) {
			this.id = id;
			this.posto = posto;
			this.comune = comune;
			this.del = del;
			sede = Sedi.vicina(posto.x(), posto.z());
			lavoro = new Lavoro(posto.caso());
			mezzi = new Convoglio(posto, sede);
			casa = InCasa.di(posto);
			ricerca = Dispersi.di(posto, clock);
			mare = InMare.di(posto, clock);
			fondo = SulFondo.di(posto);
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

	/** How many at once; how many more searches when the first place does not do; after how many ticks a neighbour calls, and the form of the 112 is on the screen of who has called; how far one is when it is given up. */
	private static final int INSIEME = 2, PROVE = 4, VICINO_CHIAMA = 60 * 20, SCHEDA = 45;
	private static final double PERSO = 190, SENTE = 140;

	static final List<Chiamata> ATTIVE = new ArrayList<>();
	/** The cars of who is still telephoning to the garage: they go when nobody looks. */
	private static final List<VehicleEntity> RIMASTE = new ArrayList<>();
	/** The calls of the day that have been looked at, by their name; who is about to see the form of their call, and when. */
	private static final Set<String> VISTE = new HashSet<>();
	private static final Map<UUID, Long> SCHEDE = new HashMap<>();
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
		SalaOperativa.register();
		InCasa.register();
		Ospiti.register();
		Dispersi.register();
		InMare.register();
		PistaBirgi.register();
		Carriere.register();
		Officina.register();
		InFesta.register();
		Ringraziamenti.register();
		NastroPresidio.register();
		Usure.register();
		Radio.register();
		CalataTorre.register();
		SulFondo.register();
		Sgomberi.register();
		InScuola.register();
		Capannoni.register();
		DialogueOptions.register(new Pompieri());
		ServerTickEvents.END_LEVEL_TICK.register(level -> {
			if (level.dimension() == TrapaniWorld.LEVEL) {
				tick(level);
			}
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			ATTIVE.clear();
			SQUADRE.clear();
			TurnoVolontario.clear();
			VISTE.clear();
			RIMASTE.clear();
			SCHEDE.clear();
			Rimessa.clear();
			InMare.clear();
			PistaBirgi.clear();
			CampoProve.clear();
			Carriere.clear();
			Officina.clear();
			Sedi.presidi(List.of());
			InFesta.clear();
			Ringraziamenti.clear();
			NastroPresidio.clear();
			Usure.clear();
			Radio.clear();
			CalataTorre.clear();
			Sgomberi.clear();
			InScuola.clear();
			Capannoni.clear();
			VitaCaserma.clear();
			SalaOperativa.clear();
			giorno = Long.MIN_VALUE;
			cercando = 0;
		});
		Function<ServerPlayer, String> before = Numeri.CALLS.get(Numeri.EMERGENZA);
		Numeri.CALLS.put(Numeri.EMERGENZA, p -> {
			String said = chiama(p);
			return said != null ? said : before == null ? "trapani_mafia.numeri.112.risposta" : before.apply(p);
		});
		Usi.on(Pompieri::mano, Caso.pezzi().toArray(String[]::new));
		Usi.on(Pompieri::idrante, "idrante_colonna");
		// the stations: the board, a pumper that waits
		SetUps.register((long day) -> inServizio(day).stream().map(s -> new SetUps.SetUp("vvf/bacheca/" + s.id(), s.bx(), s.bz(), 0, 24,
				() -> new Pieces().add("bacheca_pompieri", s.bx(), CityTerrain.standY(s.bx(), s.bz()), s.bz(), s.way()).blocks())).toList());
		SetUps.register((long day) -> inServizio(day).stream().filter(s -> Modulo.di(s) != null).map(s -> new SetUps.SetUp("vvf/modulo/" + s.id(), Modulo.di(s).x(), Modulo.di(s).z(), 0, 24, () -> Modulo.blocchi(Modulo.di(s)))).toList());
		Soste.register(day -> {
			List<Soste.Sosta> out = new ArrayList<>();
			for (Sedi.Sede s : inServizio(day)) {
				for (Rimessa.Presenza w : Rimessa.presenze(s, day)) {
					out.add(new Soste.Sosta(w.tipo(), Flotta.livrea(w.tipo(), s, null), w.x(), w.z(), w.yaw(), false, "", w.dalle(), w.alle()));
				}
			}
			return out;
		});
		Usi.on((p, city, pos, state) -> {
			Sedi.Sede s = Sedi.all().stream().filter(o -> Math.hypot(o.bx() - pos.getX(), o.bz() - pos.getZ()) < 4 || interno(o, pos)).findFirst().orElse(null);
			if (s != null) {
				Pagine.mostra(p, "vvf:" + s.id());
			}
			return s != null;
		}, "bacheca_pompieri");
		// at the desk inside a station one is told what is on its board
		Usi.BANCO.add((p, city, pos, state) -> {
			Sedi.Sede s = Sedi.all().stream().filter(o -> interno(o, pos)).findFirst().orElse(null);
			if (s != null) {
				Pagine.mostra(p, "vvf:" + s.id());
			}
			return s != null;
		});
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
				return Capannoni.aggiunge(Sgomberi.aggiunge(Usure.aggiunge(PaginaSede.di(s, day, hour, aiutanti.di(city.getServer()), new PaginaSede.Chi(TurnoVolontario.di(p), p.getUUID().toString(), TurnoVolontario.inTurno(p), TurnoVolontario.perche(p, s, day, hour), Officina.puo(p, day, hour), Ringraziamenti.di(p).pronti(day).size()), inStrada(s),
						s.id().equals("birgi") ? new PaginaSede.Pista(PistaBirgi.migliori(city), PistaBirgi.perche(p, hour)) : null), s, volontario(p) || Carriere.di(p).inServizio(), day, hour), s, day), s, day);
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				Sedi.Sede s = Sedi.di(about);
				if (action.equals("ospiti")) {
					Pagine.apri(p, "vvf_ospiti:" + about);
					return;
				}
				if (action.equals("grazie")) {
					Pagine.apri(p, "vvf_grazie:" + about);
					return;
				}
				if (action.equals("bilancio")) {
					Pagine.apri(p, "vvf_bilancio:" + about);
					return;
				}
				if (action.equals("carriera")) {
					Pagine.apri(p, "vvf_carriera:bacheca");
					return;
				}
				if (s != null && p.level() instanceof ServerLevel city && city.dimension() == TrapaniWorld.LEVEL && Math.hypot(p.getX() - s.bx(), p.getZ() - s.bz()) < 12) {
					if (Usure.tasto(p, city, s, action)) {
						return;
					}
					if (action.equals("capannone")) {
						Capannoni.rapporto(p, city);
						return;
					}
					if (action.equals("controlli")) {
						Officina.apre(p, s);
						return;
					}
					if (action.equals("pista") && s.id().equals("birgi")) {
						PistaBirgi.inizia(p, city);
						return;
					}
					TurnoVolontario.tasto(p, city, s, action);
				}
			}
		});
		Pagine.register("vvf_bilancio", new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				long day = CityCalendar.day(p.level().getServer().overworld().getOverworldClockTime());
				return PaginaFesta.pagina(SantaBarbara.bilancio(day - CityCalendar.cycleDay(day) + CityCalendar.SANTA_BARBARA_DAY));
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
			}
		});
		Pagine.register("vvf112", new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				Chiamata c = scheda(p, about);
				return c == null ? Pagina.VUOTA : Scheda112.di(c);
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				Chiamata c = scheda(p, about);
				if (c != null && c.stato == Stato.CHIAMATI && c.risposte < Scheda112.DOMANDE.size() && action.length() == 1 && action.charAt(0) >= '0' && action.charAt(0) < '0' + Scheda112.RISPOSTE) {
					c.buone += Scheda112.utile(c.id, c.risposte, action.charAt(0) - '0') ? 1 : 0;
					c.risposte++;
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

	/** The stations of a day, with the posts that are on duty: for who asks before the day has been looked at. */
	/** Whether something stands inside the building of a station. */
	private static boolean interno(Sedi.Sede s, BlockPos pos) {
		if (!s.mappa() || Math.hypot(s.x() - pos.getX(), s.z() - pos.getZ()) > 90) {
			return false;
		}
		return s.id().equals("comando") ? Math.hypot(5698 - pos.getX(), 810 - pos.getZ()) < 6 : Edifici.dentro(s, pos.getX(), pos.getZ());
	}

	private static List<Sedi.Sede> inServizio(long day) {
		return Sedi.con(Presidi.attivi(ProvinciaServer.seen, day));
	}

	/** The call a form is of: only who has made it reads it. */
	private static Chiamata scheda(ServerPlayer p, String about) {
		return ATTIVE.stream().filter(c -> String.valueOf(c.id).equals(about) && p.getUUID().equals(c.chi)).findFirst().orElse(null);
	}

	/** Whether somebody has done the course of the volunteers. */
	public static boolean volontario(ServerPlayer p) {
		Volontario v = TurnoVolontario.di(p);
		return v != null && v.abilitato();
	}

	/** The desk of the prevention, for an inspector: the paper of the day. @return whether there is one for them */
	public static boolean pratica(ServerPlayer p) {
		return Carriere.scrivania(p);
	}

	/** The trucks of a station that are out now. */
	private static List<VehicleType> inStrada(Sedi.Sede s) {
		return ATTIVE.stream().filter(c -> c.sede == s && c.stato != Stato.VISTO).flatMap(c -> c.posto.caso().mezzi.stream()).toList();
	}

	// ------------------------------------------------------------------ what happens in the day

	private static void tick(ServerLevel city) {
		long now = city.getGameTime();
		if (now % 40 == 1) {
			Sedi.presidi(Presidi.attivi(ProvinciaServer.seen, CityCalendar.day(city.getOverworldClockTime())));
		}
		if (now % 20 == 12) {
			TurnoVolontario.tick(city);
			Carriere.tick(city);
			Ringraziamenti.tick(city);
			NastroPresidio.tick(city);
			Usure.tick(city);
			Radio.tick(city);
			Sgomberi.tick(city);
			InScuola.tick(city);
			Capannoni.tick(city);
		}
		Ringraziamenti.mangiano(city, now);
		CampoProve.tick(city, now);
		CalataTorre.tick(city, now);
		NastroPresidio.canta(city, now);
		InFesta.tick(city, now);
		Rimessa.tick(city, now);
		InMare.porto(city, now);
		PistaBirgi.tick(city, now);
		if (now % 40 == 29) {
			VitaCaserma.tick(city);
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
		SCHEDE.entrySet().removeIf(e -> {
			ServerPlayer p = now < e.getValue() ? null : city.getServer().getPlayerList().getPlayer(e.getKey());
			Chiamata c = p == null ? null : ATTIVE.stream().filter(o -> p.getUUID().equals(o.chi) && o.stato == Stato.CHIAMATI).findFirst().orElse(null);
			if (c != null) {
				Pagine.mostra(p, "vvf112:" + c.id);
			}
			return now >= e.getValue();
		});
		for (Chiamata c : List.copyOf(ATTIVE)) {
			guida(city, c, now);
			gatto(city, c, now);
			Bestie.tick(city, c, now);
			if (c.ricerca != null) {
				c.ricerca.tick(city, c, now);
			}
			if (c.mare != null) {
				c.mare.tick(city, c, now);
			}
			if (c.fondo != null) {
				c.fondo.tick(city, c, now);
			}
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

	/** Smoke from a bin near a player, that somebody else has not been careful with (phase 31 [CB-32]). @return whether a place for it is being looked for */
	public static boolean principio(ServerLevel city, ServerPlayer p) {
		return ATTIVE.size() + cercando < INSIEME && cerca(city, p, Caso.CASSONETTO, "");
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
		cerca(city, data, what, x, z, town, name, city.getRandom().nextLong(), PROVE);
		return true;
	}

	/** One search; where the world has something in the way, a tree nobody has mapped or a cactus, another one. */
	private static void cerca(ServerLevel city, CityRepository.Loaded data, Caso what, double x, double z, Comuni.Profilo town, String name, long seed, int left) {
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
				Posto here = ciSta(city, at);
				if (here == null && at != null && left > 0) {
					cerca(city, data, what, x, z, town, name, seed + 1, left - 1);
					return;
				}
				cercando--;
				if (here != null) {
					ATTIVE.add(new Chiamata(next++, here, town.id(), name, city.getGameTime(), city.getOverworldClockTime()));
				}
			});
		});
	}

	/** The place as the world has it now: the trunk is there, the branch of the cat finds air; null when it does not do. */
	private static Posto ciSta(ServerLevel city, Posto p) {
		if (p == null || city.getChunkSource().getChunkNow(p.x() >> 4, p.z() >> 4) == null) {
			return null;
		}
		if (p.caso() == Caso.GATTO || p.caso() == Caso.SCIAME) {
			int up = Scena.ramo(city, p);
			return up < 0 ? null : p.alto(up);
		}
		for (Scena.Cosa c : Scena.tutte(p)) {
			if (c.dal() < 0 && !SetUps.fits(city, c.blocchi())) {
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
		c.mezzi = new Convoglio(here, c.sede);
		c.casa = InCasa.di(here);
		c.ricerca = Dispersi.di(here, city.getOverworldClockTime());
		c.mare = InMare.di(here, city.getOverworldClockTime());
		c.fondo = SulFondo.di(here);
		c.centro = null;
		return true;
	}

	/** A call for who is on a shift: they drive there. */
	static Chiamata perTurno(ServerLevel city, Posto at, String town, UUID who) {
		Chiamata c = new Chiamata(next++, at, town, "", city.getGameTime(), city.getOverworldClockTime());
		c.stato = Stato.GUIDATA;
		c.guidatore = who;
		ATTIVE.add(c);
		return c;
	}

	/** The pumper of a shift has stopped there: the crew gets off. */
	static void sulPosto(ServerLevel city, Chiamata c, VehicleEntity truck) {
		c.mezzi.guidato(truck, city.getGameTime());
		Precedenza.accende(truck, 1);
		c.passa(Stato.AL_LAVORO, city.getGameTime());
	}

	/** Every tick: the trucks drive up, or away. */
	private static void guida(ServerLevel city, Chiamata c, long now) {
		if (c.stato == Stato.IN_ARRIVO || c.stato == Stato.AL_LAVORO || c.stato == Stato.VIA) {
			c.mezzi.tick(city, now);
			if (c.stato == Stato.IN_ARRIVO && c.mezzi.arrivato()) {
				c.passa(Stato.AL_LAVORO, now);
			}
		}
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
		scena(c, now);
		if (c.casa != null) {
			c.casa.secondo(city, c, now);
		}
		if (c.ricerca != null) {
			c.ricerca.secondo(city, c, now);
		}
		if (c.mare != null) {
			c.mare.secondo(city, c, now);
		}
		if (c.fondo != null) {
			c.fondo.secondo(city, c, now);
		}
		c.comparse.secondo(city, c);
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
				if (!squadraLibera(city, c, now)) {
					c.da = now; // the minutes of the road begin when the crew is free
				} else if (now - c.da > (Uscite.attesa(c.sede.km(p.x(), p.z())) - c.buone * Scheda112.VALE) * 20L) {
					// where no street can be driven from, they are there on foot from the corner
					c.passa(c.mezzi.parte(city, now) ? Stato.IN_ARRIVO : Stato.AL_LAVORO, now);
				}
			}
			case IN_ARRIVO -> {
			}
			case AL_LAVORO -> {
				squadra(city, c);
				passo(city, c, now);
				// on a shift one is one of the crew: without one's hands it takes twice as long
				if (now - c.da > 100 && acqua(city, c) && (c.casa != null ? !c.casa.piano(now) : c.ricerca != null ? !c.ricerca.piano(city, c, now) : c.mare != null ? !c.mare.piano(c) : c.fondo != null ? !c.fondo.piano(c) : c.guidatore == null || now / 20 % 2 == 0)) {
					c.lavoro.secondo();
				}
				if (c.lavoro.caso.piano()) {
					for (ServerPlayer q : city.players()) {
						if (q.isSprinting() && c.far(q) < 7 && !c.lavoro.finito()) {
							c.lavoro.corre();
							q.sendOverlayMessage(Component.translatable(K + (c.lavoro.caso == Caso.GATTO ? "gatto_scappa" : "scappa." + c.lavoro.caso.id())).withStyle(ChatFormatting.YELLOW));
						}
					}
				}
				if (c.lavoro.finito() && now - c.da > 160) {
					finito(city, c);
					c.piega = c.mezzi.ripiega(now);
					c.passa(Stato.VIA, now);
					squadraRientra(c);
					scena(c, now);
				}
			}
			case VIA -> {
				long since = now - c.da - c.piega; // the ladder comes down first
				if (since < 0) {
					squadra(city, c);
				} else if (since < 60) {
					sale(city, c);
				} else if (since < 80) {
					Volontari.sparisce(c.key());
					c.mezzi.via(now);
				} else if (c.mezzi.spariti() || since > 1_600) {
					chiude(city, c, true);
				}
			}
		}
	}

	/** The crews of each station, and which call each is at [NC2-20]. */
	private static final Map<String, Coda<Integer>> SQUADRE = new HashMap<>();

	/** How grave a call is, for who has to choose: whoever is in danger first, the animals after them. */
	static int gravita(Caso what) {
		return what.sirena ? 2 : what.animale() ? 0 : 1;
	}

	/** Whether there is a crew for a call: the headquarters has two, the others one. Whoever has called is told that they wait. */
	private static boolean squadraLibera(ServerLevel city, Chiamata c, long now) {
		Coda<Integer> q = SQUADRE.computeIfAbsent(c.sede.id(), k -> new Coda<>(k.equals("comando") ? 2 : 1));
		boolean free = q.chiama(c.id, gravita(c.posto.caso()), c.sede.km(c.posto.x(), c.posto.z()), now);
		if (free == c.attende) {
			c.attende = !free;
			ServerPlayer p = c.chi == null ? null : city.getServer().getPlayerList().getPlayer(c.chi);
			if (p != null) {
				p.sendSystemMessage((free ? Component.translatable(K + "coda.tocca") : Component.translatable(K + "coda.aspetta", q.davanti(c.id, now) + 1)).withStyle(ChatFormatting.AQUA));
			}
		}
		return free;
	}

	private static void squadraRientra(Chiamata c) {
		Coda<Integer> q = SQUADRE.get(c.sede.id());
		if (q != null) {
			q.libera(c.id);
		}
	}

	/** Puts up and takes away what stands in the street at this point of the work. */
	private static void scena(Chiamata c, long now) {
		boolean there = c.stato == Stato.AL_LAVORO, over = c.stato == Stato.VIA;
		List<Scena.Cosa> all = Scena.tutte(c.posto);
		List<SetUps.SetUp> up = Scena.cose(c.key(), all);
		for (int k = 0; k < all.size(); k++) {
			boolean flies = c.ricerca != null && all.get(k).pezzo().equals("drone_vvf") && c.ricerca.vola(now);
			if (!flies && all.get(k).ci(there, over, c.lavoro.passo(), c.lavoro.parte())) {
				SetUps.add(up.get(k));
			} else {
				SetUps.toglie(up.get(k).id());
			}
		}
	}

	/** The water goes, while something burns. @return whether there is any left: from the tanker, or from a hydrant if somebody has opened it */
	private static boolean acqua(ServerLevel city, Chiamata c) {
		if (!c.posto.caso().fuoco() || c.idrante) {
			return true;
		}
		int step = c.lavoro.passo();
		if (c.casa != null && step == 0 && !c.chiesto) {
			c.chiesto = true;
			CityRepository.Loaded data = CityRepository.ready(c.posto.x(), c.posto.z());
			int[] at = data == null ? null : Idranti.vicino(data, c.posto.x(), c.posto.z());
			Component say = at == null ? Component.translatable(K + "idrante.manca")
					: Component.translatable(K + "idrante.vicino", (int) Math.round(Math.hypot(at[0] - c.posto.x(), at[1] - c.posto.z())), Component.translatable(K + "verso." + Idranti.verso(at[0] - c.posto.x(), at[1] - c.posto.z())));
			for (ServerPlayer q : city.players()) {
				if (c.far(q) < 26) {
					q.sendSystemMessage(say.copy().withStyle(ChatFormatting.AQUA));
				}
			}
		}
		if (c.casa == null || step != 1) {
			return true; // the small ones are out before the tank is empty
		}
		c.acqua -= Idranti.GETTO;
		return c.acqua > 0 || c.mezzi.fermi() > 2 && c.acqua > -Idranti.AUTOBOTTE || c.acqua < -Idranti.GETTO * 25; // at the worst somebody brings it from the next street
	}

	/** A click on a hydrant: with the crew at work near by, their hose goes on it. */
	private static boolean idrante(ServerPlayer p, ServerLevel city, BlockPos pos, net.minecraft.world.level.block.state.BlockState state) {
		Chiamata c = vicina(p, Idranti.LONTANO);
		if (c == null || c.stato != Stato.AL_LAVORO || !c.posto.caso().fuoco()) {
			p.sendOverlayMessage(Component.translatable(K + "idrante"));
			return true;
		}
		p.sendOverlayMessage(Component.translatable(K + (c.idrante ? "idrante.gia" : "idrante.attacca")).withStyle(ChatFormatting.GREEN));
		if (!c.idrante) {
			c.idrante = true;
			c.lavoro.avanza(5);
			c.lavoro.mani.merge(p.getUUID(), 1, Integer::sum);
			city.playSound(null, pos, SoundEvents.IRON_TRAPDOOR_OPEN, SoundSource.BLOCKS, 0.9f, 0.7f);
			city.sendParticles(net.minecraft.core.particles.ParticleTypes.SPLASH, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 30, 0.3, 0.2, 0.3, 0.1);
		}
		return true;
	}

	/** The one in charge says what is done now, when there is more than one thing to do. */
	private static void passo(ServerLevel city, Chiamata c, long now) {
		int step = c.lavoro.passo();
		if (step == c.detto || now - c.da < 60 || c.posto.caso().passi.size() == 1) {
			return;
		}
		c.detto = step;
		for (ServerPlayer q : city.players()) {
			if (c.far(q) < 26) {
				q.sendSystemMessage(Component.translatable(K + "passo." + c.posto.caso().chiave(step)).withStyle(ChatFormatting.AQUA));
			}
		}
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
		VehicleEntity first = c.mezzi.primo();
		double[] stop = first != null ? new double[] {first.getX(), first.getZ()} : new double[] {c.posto.x() + c.posto.wx() * 3, c.posto.z() + c.posto.wz() * 3};
		// two more get off each of the trucks that come after the first
		int many = Math.min(c.posto.caso().squadra(), 1 + 2 * Math.max(1, c.mezzi.fermi()));
		int[] away = c.ricerca == null ? null : c.ricerca.conduttore(), by = away != null && city.players().stream().noneMatch(p -> Math.hypot(p.getX() - stop[0], p.getZ() - stop[1]) < 56) ? away : new int[] {Mth.floor(stop[0]), Mth.floor(stop[1])};
		Volontari.tiene(city, c.key(), by[0], by[1], many, true, (e, k) -> {
			int[] with = k == 1 && c.ricerca != null ? c.ricerca.conduttore() : null, at = with != null ? with : Scena.squadra(c.posto, k); // who leads the dog goes with it
			if (e.distanceToSqr(at[0] + 0.5, e.getY(), at[1] + 0.5) > 1.6) {
				e.setTarget(at[0], at[1], e.activity(), 0);
			}
			CitizenAccessories.part(e, Abito.POMPIERE, c.casa != null && (k == 1 || k == 2) ? Accessorio.ELMO_MASCHERA : Accessorio.ELMO_POMPIERE, null, null, k == 0 ? Gesto.CHIACCHIERA : k == 3 && c.posto.caso().dove.bordo() ? Gesto.INDICA : c.lavoro.ora().gesto());
			e.getLookControl().setLookAt(c.posto.x() + 0.5, e.getEyeY(), c.posto.z() + 0.5);
		});
	}

	/** Back to the pumper. */
	private static void sale(ServerLevel city, Chiamata c) {
		VehicleEntity first = c.mezzi.primo();
		if (first == null) {
			return;
		}
		int x = Mth.floor(first.getX()), z = Mth.floor(first.getZ());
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
			if (!SetUps.up(Scena.nome(c.key(), Scena.tutte(p), "ramo_gatto")) && c.stato != Stato.VIA) {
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
			BlockPos cage = SetUps.posto(Scena.nome(c.key(), Scena.tutte(p), "gabbietta_gatto"));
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
		if (c.casa != null) {
			c.casa.finito(city);
		}
		if (c.posto.caso().animale()) {
			Ospiti.arriva(city, c, day);
		}
		if (c.posto.caso() == Caso.CREPA) {
			Sgomberi.nuovo(city, c.posto, c.comune, day);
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
			if (helped) {
				Ringraziamenti.aiutato(p, c.posto.caso(), c.comune, day);
			}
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
		squadraRientra(c);
		c.mezzi.togli();
		if (c.gatto != null) {
			c.gatto.discard();
		}
		if (c.casa != null) {
			c.casa.chiude(city);
		}
		if (c.ricerca != null) {
			c.ricerca.chiude(city, c);
		}
		if (c.mare != null) {
			c.mare.chiude(c);
		}
		if (c.fondo != null) {
			c.fondo.chiude();
		}
		RIMASTE.addAll(c.comparse.lascia(seen));
		Volontari.sparisce(c.key());
		Scena.cose(c.key(), Scena.tutte(c.posto)).forEach(s -> SetUps.toglie(s.id()));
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
		SCHEDE.put(p.getUUID(), p.level().getGameTime() + SCHEDA);
		return K + "112." + c.posto.caso().id();
	}

	/** A click on a piece of theirs: a hand, or the reason why not. */
	private static boolean mano(ServerPlayer p, ServerLevel city, BlockPos pos, net.minecraft.world.level.block.state.BlockState state) {
		Chiamata c = vicina(p, 14);
		if (c == null) {
			return state.getBlock() == Pieces.block("estintore") && it.trapanimafia.provincia.prevenzione.Presidio.clic(p, city, pos);
		}
		aiuta(p, city, c, pos, BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath());
		return true;
	}

	private static Esito aiuta(ServerPlayer p, ServerLevel city, Chiamata c, BlockPos at, String piece) {
		long now = city.getGameTime();
		int step = c.lavoro.passo();
		// the bottles of air: who has done the course goes in
		if (piece.equals("autorespiratori_vvf") && c.fondo != null) { // or down to the sea bed
			if (c.stato == Stato.AL_LAVORO && now - c.da > 60 && step <= 1 && c.fondo.scende(p, c)) {
				if (step == 0) {
					c.lavoro.avanza(999);
				}
				return Esito.BENE;
			}
		} else if (piece.equals("autorespiratori_vvf") && c.stato == Stato.AL_LAVORO && now - c.da > 60 && step <= 1 && TurnoVolontario.di(p) != null && TurnoVolontario.di(p).abilitato()) {
			Pagine.mostra(p, "vvf_dentro:" + c.id);
			return Esito.BENE;
		}
		// somebody lost: the map is a sheet to read, and with the rucksack one goes along with the dog
		if (c.ricerca != null && c.stato == Stato.AL_LAVORO && now - c.da > 60 && (piece.equals("mappa_ricerca") && c.ricerca.mappa(p, c) || piece.equals("zaino_ricerca") && c.ricerca.parte(p, c))) {
			return Esito.BENE;
		}
		if (c.mare != null && c.stato == Stato.AL_LAVORO && now - c.da > 60 && piece.equals("salvagente_vvf") && c.mare.sale(p, c)) {
			return Esito.BENE;
		}
		Esito e = c.lavoro.aiuta(p.getUUID(), now, c.stato == Stato.AL_LAVORO && now - c.da > 60, p.isSprinting(), piece);
		if (e == Esito.ALTRO) {
			// the name of the piece that is needed is that of its block
			p.sendOverlayMessage(Component.translatable(K + "no.altro", Pieces.block(c.lavoro.ora().pezzo()).getName()).withStyle(ChatFormatting.YELLOW));
			return e;
		}
		String key = e == Esito.BENE ? "mano." + c.posto.caso().chiave(step) : c.stato == Stato.VIA ? "no.finito" : e == Esito.SCAPPA && c.posto.caso() != Caso.GATTO ? "scappa." + c.posto.caso().id() : "no." + e.name().toLowerCase(java.util.Locale.ROOT);
		p.sendOverlayMessage(Component.translatable(K + key).withStyle(e == Esito.BENE ? ChatFormatting.GREEN : ChatFormatting.YELLOW));
		if (e == Esito.BENE) {
			p.swing(net.minecraft.world.InteractionHand.MAIN_HAND, net.minecraft.world.item.component.SwingAnimation.DEFAULT, true);
			city.playSound(null, at, suono(piece), SoundSource.PLAYERS, 0.6f, 0.9f + city.getRandom().nextFloat() * 0.2f);
		}
		return e;
	}

	/** What one hears when somebody lends a hand with a piece. */
	private static SoundEvent suono(String piece) {
		return switch (piece) {
			case "ramo_caduto", "albero_caduto" -> SoundEvents.AXE_STRIP.value();
			case "estintore" -> SoundEvents.FIRE_EXTINGUISH;
			case "manichetta_stesa", "idrante_colonna" -> SoundEvents.GENERIC_SPLASH;
			case "cunei_legno", "puntelli_vvf", "calcinacci", "puntone_legno" -> SoundEvents.WOODEN_TRAPDOOR_CLOSE;
			case "cesoia_idraulica" -> CESOIA;
			case "contatore_gas", "valigetta_vvf", "cassonetto_bruciato" -> SoundEvents.IRON_TRAPDOOR_OPEN;
			case "barella_vvf", "zaino_ricerca", "cima_gommone", "salvagente_vvf", "brache_gru", "nastro_vvf", "cono_stradale", "autorespiratori_vvf", "cassa_coperte", "boa_sub", "valigie_sgombero" -> SoundEvents.ARMOR_EQUIP_LEATHER.value();
			default -> SoundEvents.BAMBOO_WOOD_BUTTON_CLICK_ON;
		};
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
		String key = K + (id.equals("vvf_mano") ? "come." + c.posto.caso().chiave(c.lavoro.passo()) : place != null ? "vigile." + what : (c.stato == Stato.VISTO ? "vicino." : "vicino_attesa.") + what);
		return DialogueOptions.Reply.of(Spoken.of(ModLang.text(ModLang.SICILIAN, key), ModLang.text(ModLang.ITALIAN, key), ModLang.text(ModLang.ENGLISH, key), "comune"));
	}
}
