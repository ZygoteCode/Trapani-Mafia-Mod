package it.trapanimafia.events.chiesa;

import com.mojang.serialization.Codec;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.DelMondo;
import it.trapanimafia.core.TrapaniSounds;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.events.EventsFeature;
import it.trapanimafia.events.chiesa.Appuntamenti.Appuntamento;
import it.trapanimafia.events.chiesa.Appuntamenti.Tipo;
import it.trapanimafia.events.chiesa.Parrocchie.Chiesa;
import it.trapanimafia.phone.NewsDesk;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.residents.sim.Lontani;
import it.trapanimafia.residents.sim.Paesani;
import it.trapanimafia.residents.sim.Programme;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.guide.Messe.Comunita;
import it.trapanimafia.world.live.SetUps;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The server side of what comes once a year ({@link Appuntamenti}), of the search in the registers ({@link Archivio}) and of the Compagnia del Lume ({@link Compagnia}) (phase 23). Server thread.
 */
public final class Ricorrenze {
	private static final String K = "trapani_mafia.ricorrenze.";
	public static final SoundEvent ORGANO = TrapaniSounds.register("organo_concerto");
	/** How long one piece of the organ lasts, in ticks, with the silence after it. */
	private static final int BRANO = 500, SENTE = 90;
	private static final DelMondo<Map<String, Compagnia>> SOCI = new DelMondo<>("compagnia_lume", Codec.unboundedMap(Codec.STRING, Compagnia.CODEC), Map.of());
	/** The last cycle each has found an ancestor in. */
	private static final DelMondo<Map<String, Long>> TROVATI = new DelMondo<>("archivio_trovati", Codec.unboundedMap(Codec.STRING, Codec.LONG), Map.of());
	private static final Map<UUID, Archivio> TAVOLI = new HashMap<>();
	/** How long each player has been at the thing of today, in half seconds, and what they have already been thanked for. */
	private static final Map<UUID, Integer> PRESENTI = new HashMap<>();
	private static final Map<UUID, String> CONTATI = new HashMap<>();

	private Ricorrenze() {
	}

	public static void register() {
		Programme.register(Appuntamenti::duty);
		SetUps.register(Appuntamenti::intorno);
		NewsDesk.addSpecial(day -> Appuntamenti.di(day).stream().findFirst().map(a -> "trapani_mafia.news.special." + a.tipo().key()).orElse(null));
		ServerLifecycleEvents.SERVER_STOPPED.register(s -> {
			TAVOLI.clear();
			PRESENTI.clear();
			CONTATI.clear();
		});
		ServerTickEvents.END_LEVEL_TICK.register(level -> {
			if (level.dimension() == TrapaniWorld.LEVEL && level.getGameTime() % 10 == 7) {
				tick(level);
			}
		});
		Pagine.register("archivio", new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				Archivio a = TAVOLI.get(p.getUUID());
				return a == null ? null : a.pagina(lontano(p));
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				archivio(p, about, action);
			}
		});
	}

	private static void tick(ServerLevel city) {
		long clock = city.getOverworldClockTime(), day = CityCalendar.day(clock), now = city.getGameTime();
		double hour = CityCalendar.hour(clock);
		if (hour < 17.9) {
			return;
		}
		for (Appuntamento a : Appuntamenti.di(day)) {
			if (hour < a.tipo().dalle || hour >= a.tipo().alle) {
				continue;
			}
			List<ServerPlayer> near = city.players().stream().filter(p -> Math.hypot(p.getX() - a.x(), p.getZ() - a.z()) < SENTE).toList();
			if (near.isEmpty()) {
				continue;
			}
			double y = CityTerrain.groundY(a.x(), a.z()) + 3;
			if (a.tipo() == Tipo.ORGANO && now % BRANO < 10) {
				city.playSound(null, a.x(), y, a.z(), ORGANO, SoundSource.RECORDS, 1.6f, 1);
			} else if (a.tipo() == Tipo.BARCHE && now % 260 < 10) { // from one boat and from another
				city.playSound(null, a.x() - 20 + city.getRandom().nextInt(40), y, a.z() - 30 + city.getRandom().nextInt(60), EventsFeature.TROMBA, SoundSource.AMBIENT, 4, 0.85f + city.getRandom().nextFloat() * 0.3f);
			}
			if (a.tipo() == Tipo.PRESEPE) { // the small lights, one after the other, and the children count them
				if (now % 40 < 10) {
					city.playSound(null, a.x(), y - 1, a.z(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.7f, 0.9f + city.getRandom().nextInt(6) * 0.13f);
				}
				city.sendParticles(net.minecraft.core.particles.ParticleTypes.WAX_OFF, a.x() + 0.5, y - 1.2, a.z() + 0.5, 3, 1.1, 0.5, 0.6, 0.01);
			}
			for (ServerPlayer p : near) {
				presente(city, p, a, day);
			}
		}
	}

	private static void presente(ServerLevel city, ServerPlayer p, Appuntamento a, long day) {
		boolean there = Math.hypot(p.getX() - a.x(), p.getZ() - a.z()) < 26 && (a.tipo() != Tipo.ORGANO || !city.canSeeSky(p.blockPosition().above(2)));
		String key = a.tipo().key() + "/" + day;
		if (!there) {
			PRESENTI.remove(p.getUUID());
			return;
		}
		if (key.equals(CONTATI.get(p.getUUID())) || PRESENTI.merge(p.getUUID(), 1, Integer::sum) < 50) {
			return;
		}
		CONTATI.put(p.getUUID(), key);
		PRESENTI.remove(p.getUUID());
		Caritas.vicini(p, 1);
		p.sendSystemMessage(Component.translatable(K + a.tipo().key()).withStyle(ChatFormatting.YELLOW));
		if (a.tipo() == Tipo.CENA) {
			p.getFoodData().eat(8, 0.6f);
		}
		vicina(p).ifPresent(c -> Solidale.con(city.getServer(), c.ref(), Rete.Filo.FESTA, 4, day));
	}

	private static java.util.Optional<Chiesa> vicina(ServerPlayer p) {
		return Parrocchie.vicine(p.getX(), p.getZ(), 400).stream().filter(c -> c.comunita() == Comunita.PARROCCHIA).findFirst();
	}

	/** A crib, looked at close up. */
	public static boolean presepe(ServerPlayer p, ServerLevel city, BlockPos pos, String kind) {
		long day = CityCalendar.day(city.getServer().overworld().getOverworldClockTime());
		p.sendOverlayMessage(Component.translatable(K + kind).append(" ").append(Component.translatable(K + (Appuntamenti.vuota(day) ? "presepe_vuoto" : "presepe_natale"))));
		city.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.4f, 1.3f);
		return true;
	}

	/** The table with the tea: at the supper, and on the cold evenings where it stands. */
	public static boolean te(ServerPlayer p, ServerLevel city, BlockPos pos) {
		p.getFoodData().eat(1, 0.2f);
		city.playSound(null, pos, SoundEvents.BREWING_STAND_BREW, SoundSource.PLAYERS, 0.4f, 1.5f);
		p.sendOverlayMessage(Component.translatable(K + "te"));
		return true;
	}

	// ------------------------------------------------------------------ the registers

	/** For whom one looks: a child of somebody near who lives far away. */
	private static String lontano(ServerPlayer p) {
		return Paesani.neighbours(p.getX(), p.getZ(), 1_200, r -> Lontani.of(r) != null, 1).stream().findFirst().map(r -> {
			Lontani.Figlio f = Lontani.of(r);
			return f.name() + " (" + f.city() + ")";
		}).orElse("Pina (Torino)");
	}

	static boolean archivioLibero(ServerPlayer p, long day) {
		return TROVATI.di(p.level().getServer()).getOrDefault(p.getUUID().toString(), -1L) < Math.floorDiv(day, (long) CityCalendar.CYCLE);
	}

	static void apriArchivio(ServerPlayer p, Chiesa c, long day) {
		TAVOLI.put(p.getUUID(), Archivio.nuovo(Math.floorMod(p.getUUID().getMostSignificantBits() ^ Math.floorDiv(day, (long) CityCalendar.CYCLE) * 7_919L, 1_000_003L)));
		Pagine.mostra(p, "archivio:" + c.x() + "," + c.z());
	}

	private static void archivio(ServerPlayer p, String about, String action) {
		Archivio a = TAVOLI.get(p.getUUID());
		if (a == null) {
			return;
		}
		String[] w = action.split(":");
		if (w[0].equals("chiudi")) {
			TAVOLI.remove(p.getUUID());
			return;
		}
		if (!w[0].equals("apre") || w.length < 2 || w[1].length() != 1) {
			return;
		}
		Archivio next = a.apre(w[1].charAt(0) - '0');
		TAVOLI.put(p.getUUID(), next);
		p.level().playSound(null, p.blockPosition(), SoundEvents.BOOK_PAGE_TURN.value(), SoundSource.PLAYERS, 0.8f, next.passo() > a.passo() ? 1 : 0.7f);
		MinecraftServer server = p.level().getServer();
		long day = CityCalendar.day(server.overworld().getOverworldClockTime());
		if (next.finita() && !a.finita() && archivioLibero(p, day)) {
			Map<String, Long> all = new HashMap<>(TROVATI.di(server));
			all.put(p.getUUID().toString(), Math.floorDiv(day, (long) CityCalendar.CYCLE));
			TROVATI.salva(server, Map.copyOf(all));
			Chiesa c = Caritas.chiesa(p, about);
			if (c != null) {
				Solidale.con(server, c.ref(), Rete.Filo.PAROLE, 6, day);
			}
			PhoneService.notify(p, Component.literal(lontano(p)), "lontano", Component.translatable("trapani_mafia.archivio.sms"));
		}
	}

	// ------------------------------------------------------------------ the Compagnia del Lume

	/** What a player is in the Compagnia; null for nothing. */
	static Compagnia socio(ServerPlayer p) {
		return SOCI.di(p.level().getServer()).get(p.getUUID().toString());
	}

	private static void salva(ServerPlayer p, Compagnia c) {
		Map<String, Compagnia> all = new HashMap<>(SOCI.di(p.level().getServer()));
		all.put(p.getUUID().toString(), c);
		SOCI.salva(p.level().getServer(), Map.copyOf(all));
	}

	/** One has lent a hand today. */
	static void servizio(ServerPlayer p, long day) {
		Compagnia c = socio(p);
		if (c != null) {
			Compagnia next = c.servizio(day);
			if (next != c) {
				salva(p, next);
				if (next.confratello(day) && !c.confratello(day)) {
					p.sendSystemMessage(Component.translatable("trapani_mafia.compagnia.entrato").withStyle(ChatFormatting.GREEN));
				}
			}
		}
	}

	/** The buttons of the Compagnia on the sheet of the neighbourhood. */
	static void compagnia(ServerPlayer p, Chiesa c, String[] w, long day) {
		Compagnia me = socio(p);
		switch (w.length > 1 ? w[1] : "") {
			case "entra" -> {
				if (me == null) {
					salva(p, Compagnia.nuova(day));
					p.sendSystemMessage(Component.translatable("trapani_mafia.compagnia.prova", Compagnia.SERVIZI).withStyle(ChatFormatting.YELLOW));
				}
			}
			case "paga" -> {
				if (me != null && !me.inRegola(day) && EconomyService.pay(p, Compagnia.QUOTA, "trapani_mafia.ledger.compagnia", "")) {
					salva(p, me.paga(day));
				}
			}
			case "scegli" -> {
				for (Rete.Filo f : Compagnia.USI) {
					if (me != null && me.puoScegliere(day) && w.length > 2 && f.key().equals(w[2])) {
						salva(p, me.sceglie(day));
						Solidale.con(p.level().getServer(), c.ref(), f, 14, day);
						p.sendSystemMessage(Component.translatable("trapani_mafia.compagnia.scelto." + f.key()).withStyle(ChatFormatting.GREEN));
						return;
					}
				}
			}
			default -> {
			}
		}
	}
}
