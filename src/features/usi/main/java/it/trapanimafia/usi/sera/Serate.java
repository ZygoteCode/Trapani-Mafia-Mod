package it.trapanimafia.usi.sera;

import it.trapanimafia.TrapaniMafiaMod;
import it.trapanimafia.arredi.Tocco;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.DelMondo;
import it.trapanimafia.core.ModLang;
import it.trapanimafia.core.Oggi;
import it.trapanimafia.core.Riparo;
import it.trapanimafia.core.Scelte;
import it.trapanimafia.core.TrapaniConfig;
import it.trapanimafia.core.TrapaniScheduler;
import it.trapanimafia.core.TrapaniSounds;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.economy.Money;
import it.trapanimafia.personaggi.Accessorio;
import it.trapanimafia.phone.NewsDesk;
import it.trapanimafia.realestate.InServizio;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.bottega.Serrande;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Abito;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.usi.sera.Posti.Locale;
import it.trapanimafia.usi.sera.Posti.Posto;
import it.trapanimafia.usi.sera.Posti.Tipo;
import it.trapanimafia.usi.sera.Rumore.Proposta;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.live.SetUps;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Prediction;
import net.minecraft.util.Util;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * The evening and the night of the town (phase 22 [CO-5, CO-12...CO-17]): who stands about the pubs, at the hatch of the baker, in the queue for an ice cream, on the floor of the beach disco; the
 * band; the sheets one opens there; the pact on the music ({@link Rumore}). Where and when is in {@link Posti}. Server thread.
 */
public final class Serate implements DialogueOptions.Provider {
	private static final String K = "trapani_mafia.sera.";
	public static final SoundEvent CAMPANELLO = TrapaniSounds.register("campanello_molla"), FRECCETTA = TrapaniSounds.register("freccetta"), BAND = TrapaniSounds.register("band_pub"), DISCO = TrapaniSounds.register("disco_battito");
	/** How long the two pieces of music are, in ticks: they are made to go round. */
	private static final int BAND_TICKS = 514, DISCO_TICKS = 310;
	private static final double VEDE = 72;
	private static final DelMondo<Rumore> PATTO = new DelMondo<>("patto_rumore", Rumore.CODEC, Rumore.NUOVO);
	/** Who has listened to whom, has worked behind the ice creams, has a table tonight. */
	private static final Oggi ASCOLTATO = new Oggi("sera_ascolto"), TURNO = new Oggi("sera_gelati"), TAVOLO = new Oggi("sera_tavolo"), ENTRATO = new Oggi("sera_disco");
	private static volatile List<Posto> dove;
	private static volatile boolean chiesti;
	private static final Map<String, Long> MUSICA = new HashMap<>();
	/** Who keeps each pub now. */
	private static final Map<CittadinoEntity, String> CHI = new java.util.WeakHashMap<>();
	/** Who is dancing: since when, how many times they have gone down in time, when the last one was. */
	private static final Map<UUID, long[]> BALLA = new HashMap<>();
	private static final Map<UUID, Boolean> GIU = new HashMap<>();
	private static volatile long firmato = Long.MIN_VALUE;

	private Serate() {
	}

	public static void register() {
		DialogueOptions.register(new Serate());
		FreccetteGioco.register();
		ServerLifecycleEvents.SERVER_STOPPED.register(s -> {
			MUSICA.clear();
			CHI.clear();
			BALLA.clear();
			GIU.clear();
			firmato = Long.MIN_VALUE;
		});
		NewsDesk.addSpecial(day -> day == firmato ? "trapani_mafia.news.special.patto_rumore" : null);
		SetUps.register(day -> {
			CityRepository.Loaded city = CityRepository.get();
			List<SetUps.SetUp> out = new ArrayList<>();
			if (city != null) {
				for (Posto p : dove()) {
					out.addAll(Posti.cose(city, p, day, chiusi(day), scuola()));
				}
				out.addAll(lenzuola(PATTO.noto()));
			}
			return out;
		});
		Tocco.on((p, city, pos, state) -> {
			Posto at = vicino(pos.getX(), pos.getZ(), Tipo.FORNO, 14);
			if (at != null) {
				city.playSound(null, pos, CAMPANELLO, SoundSource.BLOCKS, 0.9f, 1);
				TrapaniScheduler.later(45, server -> Pagine.mostra(p, "sera:" + at.id()));
			}
			return at != null;
		}, "sportello_forno");
		Tocco.on((p, city, pos, state) -> {
			Posto at = vicino(pos.getX(), pos.getZ(), Tipo.PUB, 18);
			return at != null && FreccetteGioco.comincia(p, at.id());
		}, "bersaglio_freccette");
		Tocco.on((p, city, pos, state) -> {
			Pagine.mostra(p, "rumore:");
			return true;
		}, "lenzuolo_silenzio");
		Tocco.on((p, city, pos, state) -> apre(p, vicino(pos.getX(), pos.getZ(), Tipo.DISCOTECA, 16)), "console_dj");
		Pagine.register("sera", new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				Posto at = posto(about);
				return at == null ? null : scheda(p, at);
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				Posto at = posto(about);
				if (at != null) {
					Serate.tasto(p, at, action);
				}
			}
		});
		Pagine.register("rumore", new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				return patto(PATTO.di(p.level().getServer()), giorno(p.level()));
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				rumore(p, action);
			}
		});
		Riparo.mondo(level -> {
			if (level.dimension() == TrapaniWorld.LEVEL) {
				if (level.getGameTime() % 40 == 17) {
					passa(level);
				}
				if (!BALLA.isEmpty()) {
					balla(level);
				}
			}
		});
	}

	/** Opens the sheet of a pub when one touches its windows; false when there is none near. */
	public static boolean pub(ServerPlayer p, int x, int z) {
		return apre(p, vicino(x, z, Tipo.PUB, 14));
	}

	private static boolean apre(ServerPlayer p, Posto at) {
		if (at != null) {
			Pagine.mostra(p, "sera:" + at.id());
		}
		return at != null;
	}

	private static boolean scuola() {
		return TrapaniConfig.get().gameplay.schoolMode;
	}

	private static Set<String> chiusi(long day) {
		Set<String> out = new java.util.HashSet<>();
		Posti.LOCALI.stream().filter(l -> PATTO.noto().chiuso(l.id(), day)).forEach(l -> out.add(l.id()));
		return out;
	}

	// ------------------------------------------------------------------ where they are

	/** The shops of the quarter are chosen first: the pubs take what is left. */
	private static List<Posto> dove() {
		List<Posto> known = dove;
		CityRepository.Loaded city = CityRepository.get();
		if (known == null && city != null && !chiesti) {
			chiesti = true;
			Util.backgroundExecutor().execute(() -> {
				try {
					Set<String> taken = new java.util.HashSet<>();
					it.trapanimafia.usi.quartiere.Negozio.cerca(city).forEach(f -> taken.add(f.id()));
					List<Posto> found = Posti.cerca(city, taken);
					Map<String, Serrande.Ore> open = new HashMap<>();
					found.stream().filter(p -> p.tipo() == Tipo.PUB).forEach(p -> open.put(p.fronte().id(), (day, hour) -> Posti.pub(Posti.locale(p.id()), day, hour)));
					Serrande.occupa(open);
					dove = found;
				} catch (RuntimeException e) {
					TrapaniMafiaMod.LOGGER.warn("Serate", e);
				}
			});
		}
		return known == null ? List.of() : known;
	}

	static Posto posto(String id) {
		return dove().stream().filter(p -> p.id().equals(id)).findFirst().orElse(null);
	}

	private static Posto vicino(int x, int z, Tipo type, double within) {
		return dove().stream().filter(p -> p.tipo() == type && Math.hypot(p.x() - x, p.z() - z) <= within).min(java.util.Comparator.comparingDouble(p -> Math.hypot(p.x() - x, p.z() - z))).orElse(null);
	}

	static long giorno(ServerLevel level) {
		return CityCalendar.day(level.getServer().overworld().getOverworldClockTime());
	}

	static double ora(ServerLevel level) {
		return CityCalendar.hour(level.getServer().overworld().getOverworldClockTime());
	}

	/** Whether a place is awake now. */
	static boolean vivo(Posto p, ServerLevel level) {
		long day = giorno(level);
		double hour = ora(level);
		return switch (p.tipo()) {
			case PUB -> Posti.pub(Posti.locale(p.id()), day, hour) && !PATTO.di(level.getServer()).chiuso(p.id(), day);
			case FORNO -> Posti.forno(day, hour);
			case GELATERIA -> Posti.gelato(day, hour);
			case MARINA -> Posti.marina(day, hour);
			case LIDO -> Posti.lido(day, hour) || Posti.festa(day, hour);
			case DISCOTECA -> !scuola() && Posti.discoteca(day, hour);
		};
	}

	private static boolean suona(Posto p, ServerLevel level) {
		Rumore r = PATTO.di(level.getServer());
		long day = giorno(level);
		double hour = ora(level);
		return p.tipo() == Tipo.PUB && Posti.musica(Posti.locale(p.id()), day, hour, r.fino(hour < 12 ? day - 1 : day));
	}

	// ------------------------------------------------------------------ who is there

	private static final Predicate<Resident> GIOVANI = r -> r.identity().age() >= 18 && r.identity().age() <= 35, TUTTI = r -> r.identity().age() >= 18 && r.identity().age() <= 70;
	private static final List<Gesto> AL_TAVOLO = List.of(Gesto.CHIACCHIERA, Gesto.BEVE, Gesto.RIDE, Gesto.MANO_A_CARCIOFO, Gesto.BRINDA), PASSEGGIO = List.of(Gesto.CHIACCHIERA, Gesto.RIDE, Gesto.TELEFONO, Gesto.MANI_DIETRO, Gesto.INDICA),
			CODA = List.of(Gesto.GUARDA_OROLOGIO, Gesto.CHIACCHIERA, Gesto.BRACCIA_CONSERTE, Gesto.TELEFONO), BALLO = List.of(Gesto.APPLAUDE, Gesto.RIDE, Gesto.INDICA, Gesto.SVENTOLA);

	private static void passa(ServerLevel city) {
		MinecraftServer server = city.getServer();
		long now = city.getGameTime(), day = giorno(city);
		mattina(server, day);
		for (Posto p : dove()) {
			if (city.players().stream().noneMatch(q -> Math.hypot(q.getX() - p.x(), q.getZ() - p.z()) < VEDE) || !vivo(p, city)) {
				continue;
			}
			switch (p.tipo()) {
				case PUB -> {
					CittadinoEntity host = InServizio.tiene(city, "sera/" + p.id(), p.x(), p.z(), Abito.BARISTA, null);
					if (host != null) {
						CHI.put(host, p.id());
					}
					boolean music = suona(p, city);
					gente(city, p, 1, music ? 6 : 4, TUTTI, Accessorio.BICCHIERE, music ? List.of(Gesto.APPLAUDE, Gesto.RIDE, Gesto.BEVE) : AL_TAVOLO, now);
					if (music) {
						for (int k = 0; k < 3; k++) {
							int[] at = Posti.dove(p, 10 + k);
							CittadinoEntity e = InServizio.tiene(city, "sera/" + p.id() + "/band" + k, at[0], at[1], null, k == 2 ? Accessorio.TAMBURO : Accessorio.CHITARRA, GIOVANI);
							if (e != null) {
								e.habit(k == 2 ? Gesto.TAMBURO : Gesto.REGGE);
							}
						}
						musica(city, p, BAND, BAND_TICKS, 1.3f);
					}
				}
				case FORNO -> {
					double hour = ora(city);
					if (hour < 4 || hour > 23.8) {
						gente(city, p, 0, 1 + (int) Math.floorMod(p.ref() + day, 3L), GIOVANI, null, CODA, now);
					}
				}
				case GELATERIA -> coda(city, p, now);
				case MARINA -> gente(city, p, 0, 9, GIOVANI, null, PASSEGGIO, now);
				case LIDO -> {
					boolean dance = Posti.festa(day, ora(city));
					gente(city, p, 0, dance ? 8 : 5, dance ? GIOVANI : TUTTI, dance ? null : Accessorio.BICCHIERE, dance ? BALLO : AL_TAVOLO, now);
					if (dance) {
						musica(city, p, DISCO, DISCO_TICKS, 1.2f);
					}
				}
				case DISCOTECA -> {
					gente(city, p, 0, 12, GIOVANI, null, BALLO, now);
					musica(city, p, DISCO, DISCO_TICKS, 2.2f);
				}
			}
		}
	}

	/** Some people about a place, each where they always stand; now and then one of them does something. */
	private static void gente(ServerLevel city, Posto p, int from, int many, Predicate<Resident> who, Accessorio hand, List<Gesto> does, long now) {
		for (int n = from; n < from + many; n++) {
			int[] at = p.tipo() == Tipo.DISCOTECA ? Posti.ballo(pista(p), n) : Posti.dove(p, n);
			CittadinoEntity e = InServizio.tiene(city, "sera/" + p.id() + "/" + n, at[0], at[1], null, n % 3 == 0 ? null : hand, who);
			if (e == null) {
				continue;
			}
			if ((now / 40 + n * 3L) % 5 == 0) {
				e.gesture(does.get((int) Math.floorMod(now / 200 + n, (long) does.size())));
			}
			if (does == BALLO) { // to the beat, as far as it goes: a hop and a turn
				e.turn(e.getYRot() + (n % 2 == 0 ? 50 : -50), 30);
				if (e.onGround()) {
					e.setDeltaMovement(e.getDeltaMovement().add(0, 0.24, 0));
				}
			}
		}
	}

	/** The middle of the floor of the disco, where it has found its room. */
	private static int[] pista(Posto p) {
		net.minecraft.core.BlockPos at = SetUps.dove("sera/" + p.id() + "/pista");
		at = at == null ? SetUps.dove("sera/" + p.id() + "/pista/notte") : at;
		return at == null ? Posti.pista(p) : new int[] {at.getX() + 2, at.getZ() + 2};
	}

	/** The queue for the ice cream: every half minute the first one goes away with a cone, and somebody joins it. */
	private static void coda(ServerLevel city, Posto p, long now) {
		long served = now / 600;
		int long_ = 3 + (int) Math.floorMod(p.ref() + giorno(city), 3L);
		for (int n = 0; n < long_; n++) {
			int[] at = Posti.dove(p, n);
			CittadinoEntity e = InServizio.tiene(city, "sera/" + p.id() + "/" + Math.floorMod(served + n, 8L), at[0], at[1], null, null, r -> r.identity().age() >= 14 && r.identity().age() <= 75);
			if (e != null && (now / 40 + n) % 6 == 0) {
				e.gesture(n == 0 ? Gesto.MANO_A_CARCIOFO : CODA.get((int) Math.floorMod(now / 200 + n, (long) CODA.size())));
			}
		}
		int[] away = {p.x() + (p.dx() == 0 ? -3 : p.dx() * 3), p.z() + (p.dz() == 0 ? -3 : p.dz() * 3)};
		CittadinoEntity last = InServizio.tiene(city, "sera/" + p.id() + "/" + Math.floorMod(served - 1, 8L), away[0], away[1], null, Accessorio.CONO_GELATO, r -> r.identity().age() >= 14 && r.identity().age() <= 75);
		if (last != null && (now / 40) % 3 == 0) {
			last.gesture(Gesto.MANGIA);
		}
	}

	private static void musica(ServerLevel city, Posto p, SoundEvent piece, int ticks, float loud) {
		long now = city.getGameTime();
		if (now >= MUSICA.getOrDefault(p.id(), Long.MIN_VALUE)) {
			MUSICA.put(p.id(), now + ticks);
			int[] at = p.tipo() == Tipo.DISCOTECA ? pista(p) : new int[] {p.x(), p.z()};
			city.playSound(null, at[0] + 0.5, CityTerrain.streetY(at[0], at[1]) + 2, at[1] + 0.5, piece, SoundSource.RECORDS, loud, 1);
		}
	}

	// ------------------------------------------------------------------ the sheets

	static MutableComponent t(String key, Object... args) {
		return Component.translatable(K + key, args);
	}

	private record Merce(String cosa, long cent) {
	}

	private static final Map<Tipo, List<Merce>> MERCE = Map.of(Tipo.PUB, List.of(new Merce("trapani_mafia:cuoppu_panelle", 350), new Merce("trapani_mafia:arancina", 250), new Merce("trapani_mafia:calia_simenza", 200),
			new Merce("trapani_mafia:granita_limone", 300)), Tipo.FORNO, List.of(new Merce("minecraft:bread", 130), new Merce("trapani_mafia:cornetto", 140), new Merce("trapani_mafia:pane_cunzato", 450), new Merce("trapani_mafia:rianata", 400),
			new Merce("trapani_mafia:cassatella", 220)));

	private static Component nome(String id) {
		return new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse(id))).getHoverName();
	}

	private static Pagina scheda(ServerPlayer p, Posto at) {
		ServerLevel city = p.level();
		long day = giorno(city);
		Pagina.Penna w = new Pagina.Penna();
		boolean awake = vivo(at, city);
		switch (at.tipo()) {
			case PUB -> {
				Locale l = Posti.locale(at.id());
				w.titolo(Component.literal(l.nome())).testo(t("pub." + l.id(), l.chi()));
				if (PATTO.di(city.getServer()).chiuso(l.id(), day)) {
					return w.male(t("pub.chiuso_vigili")).pagina("sera");
				}
				w.piccolo(Posti.suona(l, day) ? t("pub.stasera", l.band()) : t("pub.niente_musica"));
				if (!awake) {
					return w.avviso(t("pub.orario")).pagina("sera");
				}
				merce(w, at.tipo());
				w.riga().tasto(t(TAVOLO.getOrDefault(p.getUUID(), Long.MIN_VALUE) == day ? "pub.tavolo_tuo" : "pub.tavolo"), "sera:tavolo");
				w.tasto(t("pub.freccette", l.chi()), "sera:freccette");
				if (suona(at, city)) {
					w.tasto(t("pub.pezzo", Money.format(PEZZO)), "sera:pezzo");
				}
				w.tasto(t("pub.rumore"), "sera:rumore").piccolo(t("pub.diciotto"));
			}
			case FORNO -> {
				w.titolo(t("forno")).testo(t("forno.testo"));
				if (!awake) {
					return w.avviso(t("forno.orario")).pagina("sera");
				}
				merce(w, at.tipo());
				w.riga().piccolo(t("forno.mestiere"));
			}
			case GELATERIA -> {
				w.titolo(t("gelateria")).testo(t("gelateria.testo"));
				w.tasto(t("gelateria.turno"), "sera:gelati").piccolo(t("gelateria.come", CLIENTI, Money.format(PER_CONO)));
			}
			case DISCOTECA -> {
				w.titolo(Component.literal(at.nome())).testo(t("disco.testo"));
				if (!awake) {
					return w.avviso(t("disco.orario")).pagina("sera");
				}
				if (ENTRATO.getOrDefault(p.getUUID(), Long.MIN_VALUE) >= day - (ora(city) < 12 ? 1 : 0)) {
					w.buono(t("disco.dentro")).tasto(t("disco.balla"), "sera:balla").piccolo(t("disco.come"));
				} else {
					w.tasto(t("disco.entra", Money.format(INGRESSO)), "sera:entra").piccolo(t("disco.eta"));
				}
			}
			default -> w.titolo(t("marina")).testo(t("marina.testo"));
		}
		return w.pagina("sera");
	}

	private static void merce(Pagina.Penna w, Tipo type) {
		w.riga().titolo(t("si_vende"));
		List<Merce> all = MERCE.get(type);
		for (int k = 0; k < all.size(); k++) {
			w.tasto(Component.translatable("trapani_mafia.quartiere.compra", nome(all.get(k).cosa), Money.format(all.get(k).cent)), "sera:compra:" + k);
		}
	}

	private static final long PEZZO = 200, INGRESSO = Posti.DATI.getAsJsonObject("discoteca").get("ingresso").getAsLong(), PER_CONO = 180;
	private static final int CLIENTI = 6;

	static boolean paga(ServerPlayer p, long cents, String where) {
		if (EconomyService.pay(p, cents, "trapani_mafia.ledger.sera", where)) {
			return true;
		}
		p.sendSystemMessage(Component.translatable("trapani_mafia.home.no_money", Money.format(cents)).withStyle(ChatFormatting.RED));
		return false;
	}

	private static void dice(ServerPlayer p, ChatFormatting colour, String key, Object... args) {
		p.sendSystemMessage(t(key, args).withStyle(colour));
	}

	private static void tasto(ServerPlayer p, Posto at, String action) {
		ServerLevel city = p.level();
		if (city.dimension() != TrapaniWorld.LEVEL || !vivo(at, city) || Math.hypot(p.getX() - at.x(), p.getZ() - at.z()) > 26) {
			dice(p, ChatFormatting.GRAY, "lontano");
			return;
		}
		String name = at.tipo() == Tipo.PUB ? Posti.locale(at.id()).nome() : at.tipo() == Tipo.DISCOTECA ? at.nome() : ModLang.text(ModLang.ITALIAN, K + at.tipo().name().toLowerCase(java.util.Locale.ROOT));
		String[] w = action.split(":");
		switch (w[0]) {
			case "compra" -> {
				List<Merce> all = MERCE.getOrDefault(at.tipo(), List.of());
				int k = w.length > 1 && w[1].matches("\\d") ? Integer.parseInt(w[1]) : -1;
				if (k >= 0 && k < all.size() && paga(p, all.get(k).cent, name)) {
					p.getInventory().placeItemBackInInventory(new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse(all.get(k).cosa))), Prediction.SERVER_ONLY);
					city.playSound(null, p.blockPosition(), SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.7f, 1);
				}
			}
			case "tavolo" -> {
				if (TAVOLO.getOrDefault(p.getUUID(), Long.MIN_VALUE) != giorno(city)) {
					TAVOLO.put(p.getUUID(), giorno(city));
					dice(p, ChatFormatting.GREEN, "pub.tavolo_dato", 1 + p.getRandom().nextInt(6));
				}
			}
			case "freccette" -> FreccetteGioco.comincia(p, at.id());
			case "pezzo" -> {
				if (at.tipo() == Tipo.PUB && suona(at, city) && paga(p, PEZZO, name)) {
					dice(p, ChatFormatting.AQUA, "pezzo." + p.getRandom().nextInt(4), Posti.locale(at.id()).band());
				}
			}
			case "rumore" -> Pagine.mostra(p, "rumore:");
			case "gelati" -> {
				if (at.tipo() == Tipo.GELATERIA) {
					if (TURNO.getOrDefault(p.getUUID(), Long.MIN_VALUE) == giorno(city)) {
						dice(p, ChatFormatting.GRAY, "gelateria.gia");
					} else {
						TURNO.put(p.getUUID(), giorno(city));
						cono(p, name, 0, 0);
					}
				}
			}
			case "entra" -> {
				if (at.tipo() == Tipo.DISCOTECA && paga(p, INGRESSO, name)) {
					ENTRATO.put(p.getUUID(), giorno(city));
					dice(p, ChatFormatting.LIGHT_PURPLE, "disco.timbro");
				}
			}
			case "balla" -> {
				if (at.tipo() == Tipo.DISCOTECA) {
					BALLA.put(p.getUUID(), new long[] {city.getGameTime(), 0, 0, 0});
					dice(p, ChatFormatting.LIGHT_PURPLE, "disco.via");
				}
			}
			default -> {
			}
		}
	}

	// ------------------------------------------------------------------ behind the ice creams

	/** The flavours, by what they are called here. */
	static final List<String> GUSTI = List.of("mandorla", "pistacchio", "limone", "gelsomino", "cioccolato", "fragola", "nocciola", "ricotta");

	/** What a customer asks for and two that are not it: pairs of flavours; the first is the right one. Pure. */
	static List<int[]> richiesta(java.util.Random r) {
		int a = r.nextInt(GUSTI.size()), b = (a + 1 + r.nextInt(GUSTI.size() - 1)) % GUSTI.size();
		int c = a;
		while (c == a || c == b) {
			c = r.nextInt(GUSTI.size());
		}
		return List.of(new int[] {a, b}, new int[] {a, c}, new int[] {c, b});
	}

	private static Component gusti(int[] pair) {
		return t("gusti", t("gusto." + GUSTI.get(pair[0])), t("gusto." + GUSTI.get(pair[1])));
	}

	private static void cono(ServerPlayer p, String shop, int n, int right) {
		if (n >= CLIENTI) {
			long pay = right * PER_CONO + (right == CLIENTI ? PER_CONO * 2 : 0);
			if (pay > 0) {
				EconomyService.earn(p, pay, false, "trapani_mafia.ledger.sera", shop);
			}
			dice(p, right == CLIENTI ? ChatFormatting.GREEN : ChatFormatting.GOLD, right == CLIENTI ? "gelateria.perfetto" : right >= CLIENTI / 2 ? "gelateria.bene" : "gelateria.male", right, CLIENTI, Money.format(pay));
			return;
		}
		java.util.Random r = new java.util.Random(p.getRandom().nextLong());
		List<int[]> three = new ArrayList<>(richiesta(r));
		int[] good = three.getFirst();
		java.util.Collections.shuffle(three, r);
		Component asks = t("cliente." + r.nextInt(5), t("gusto." + GUSTI.get(good[0])), t("gusto." + GUSTI.get(good[1])));
		List<Scelte.Opzione> options = new ArrayList<>();
		for (int[] pair : three) {
			options.add(new Scelte.Opzione(gusti(pair), q -> {
				boolean ok = pair == good;
				q.level().playSound(null, q.blockPosition(), ok ? SoundEvents.EXPERIENCE_ORB_PICKUP : SoundEvents.VILLAGER_NO, SoundSource.PLAYERS, 0.5f, 1);
				cono(q, shop, n + 1, right + (ok ? 1 : 0));
			}));
		}
		options.add(Scelte.Opzione.basta(q -> cono(q, shop, CLIENTI, right)));
		Scelte.chiedi(p, t("gelateria.cliente", n + 1, CLIENTI), asks, options);
	}

	// ------------------------------------------------------------------ dancing

	/** The beat, in ticks: two of them at a hundred and twenty-four a minute. */
	static final double BATTUTA = 2 * 60 * 20 / 124.0;
	private static final int QUANTO = 20 * 24;

	/** How well somebody keeps time who goes down so many ticks after the last time: whether it is a beat, or two, give or take. Pure. */
	static boolean aTempo(long ticks) {
		double off = ticks % BATTUTA;
		return ticks > 6 && Math.min(off, BATTUTA - off) <= 2.6;
	}

	private static void balla(ServerLevel city) {
		long now = city.getGameTime();
		for (UUID id : List.copyOf(BALLA.keySet())) {
			long[] d = BALLA.get(id);
			ServerPlayer p = city.getServer().getPlayerList().getPlayer(id);
			if (p == null || p.level() != city) {
				BALLA.remove(id);
				GIU.remove(id);
				continue;
			}
			boolean down = p.isShiftKeyDown();
			if (down && !GIU.getOrDefault(id, false)) {
				if (d[2] > 0) {
					d[3]++;
					if (aTempo(now - d[2])) {
						d[1]++;
						city.sendParticles(net.minecraft.core.particles.ParticleTypes.NOTE, p.getX(), p.getY() + 2.1, p.getZ(), 2, 0.4, 0.2, 0.4, 0.5);
					}
				}
				d[2] = now;
			}
			GIU.put(id, down);
			if (now - d[0] > QUANTO) {
				BALLA.remove(id);
				GIU.remove(id);
				double share = d[3] < 8 ? 0 : d[1] / (double) d[3];
				dice(p, ChatFormatting.LIGHT_PURPLE, share > 0.75 ? "disco.re" : share > 0.4 ? "disco.discreto" : "disco.tronco", d[1], d[3]);
			}
		}
	}

	// ------------------------------------------------------------------ the pact

	private static SetUps.SetUp lenzuolo(Posto p, int high) {
		var f = p.fronte();
		return f.allestisce("sera/" + p.id() + "/lenzuolo", 3, (at, y) -> new it.trapanimafia.world.live.Pieces().add("lenzuolo_silenzio", at.x(), y + high, at.z(), f.verso()));
	}

	/** The sheets on the fronts about the pubs: where a wall is free, over the heads. */
	private static List<SetUps.SetUp> lenzuola(Rumore r) {
		List<SetUps.SetUp> out = new ArrayList<>();
		int left = r.lenzuola();
		for (Posto p : dove()) {
			if (p.tipo() == Tipo.PUB && left-- > 0) {
				out.add(lenzuolo(p, 3).oppure(lenzuolo(p, 4)).oppure(lenzuolo(p, 5)));
			}
		}
		return out;
	}

	private static void mattina(MinecraftServer server, long day) {
		Rumore r = PATTO.di(server);
		if (r.giorno() >= day) {
			return;
		}
		int sheets = r.lenzuola();
		Rumore.Notte night = r.passa(day, Posti.LOCALI);
		PATTO.salva(server, night.dopo());
		for (ServerPlayer p : server.getPlayerList().getPlayers()) {
			night.atti().forEach((pub, act) -> {
				Posto at = posto(pub);
				if (at != null && Math.hypot(p.getX() - at.x(), p.getZ() - at.z()) < 300) {
					dice(p, ChatFormatting.GOLD, "atto." + act.name().toLowerCase(java.util.Locale.ROOT), Posti.locale(pub).nome(), Money.format(Rumore.MULTA));
				}
			});
		}
		if (sheets != night.dopo().lenzuola() || !night.atti().isEmpty()) {
			SetUps.again();
		}
	}

	private static Component umore(int n) {
		return t(n >= 75 ? "umore.furiosi" : n >= 50 ? "umore.stanchi" : n >= 25 ? "umore.pazienti" : "umore.sereni");
	}

	static Pagina patto(Rumore r, long day) {
		Pagina.Penna w = new Pagina.Penna().titolo(t("patto")).testo(t("patto.testo"));
		w.dato(t("patto.casa"), umore(r.casa())).dato(t("patto.locali"), umore(r.locali())).dato(t("patto.fino"), t("fino." + r.fino()));
		if (r.vetri()) {
			w.piccolo(t("patto.vetri"));
		}
		r.avvisi().forEach((pub, n) -> w.piccolo(t("patto.avviso", Posti.locale(pub).nome(), n)));
		r.chiusi().forEach((pub, until) -> w.male(t("patto.chiuso", Posti.locale(pub).nome(), until - day + 1)));
		w.riga().tasto(t("patto.ascolta_casa"), "rumore:casa").tasto(t("patto.ascolta_locali"), "rumore:locali");
		if (r.patto(day)) {
			return w.buono(t("patto.firmato", Rumore.DURATA - (day - r.firmato()))).pagina("rumore");
		}
		w.riga().titolo(t("patto.sul_tavolo"));
		if (!r.puoProporre(day)) {
			return w.piccolo(t("patto.aspetta", Rumore.ATTESA - (day - r.proposto()))).pagina("rumore");
		}
		for (Proposta p : Proposta.values()) {
			w.tasto(t("proposta." + p.key()), "rumore:proponi:" + p.name());
		}
		return w.pagina("rumore");
	}

	private static void rumore(ServerPlayer p, String action) {
		MinecraftServer server = p.level().getServer();
		long day = CityCalendar.day(server.overworld().getOverworldClockTime());
		Rumore r = PATTO.di(server);
		String[] w = action.split(":");
		if (w[0].equals("casa") || w[0].equals("locali")) {
			boolean home = w[0].equals("casa");
			String who = p.getUUID() + w[0];
			dice(p, ChatFormatting.YELLOW, "voce." + w[0] + "." + p.getRandom().nextInt(3));
			if (ASCOLTATO.getOrDefault(who, Long.MIN_VALUE) != day) {
				ASCOLTATO.put(who, day);
				PATTO.salva(server, r.ascoltato(home));
			}
			return;
		}
		if (w[0].equals("proponi") && w.length > 1 && r.puoProporre(day)) {
			for (Proposta o : Proposta.values()) {
				if (o.name().equals(w[1])) {
					Rumore after = r.propone(o, day);
					PATTO.salva(server, after);
					if (after.patto(day)) {
						firmato = day;
						it.trapanimafia.realestate.bottega.Locali.insieme(server, day, 45);
						server.getPlayerList().getPlayers().forEach(q -> dice(q, ChatFormatting.GREEN, "patto.fatto", t("proposta." + o.key())));
						SetUps.again();
					} else {
						dice(p, ChatFormatting.GOLD, !r.accettaCasa(o) && !r.accettanoLocali(o) ? "patto.no_tutti" : r.accettaCasa(o) ? "patto.no_locali" : "patto.no_casa");
					}
				}
			}
		}
	}

	// ------------------------------------------------------------------ who keeps the pubs

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		if (CHI.containsKey(npc)) {
			out.add(new DialogueOptions.Option("sera_apri", t("opzione.apri"), 70));
			out.add(new DialogueOptions.Option("sera_voce", t("opzione.voce"), 69));
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		String pub = CHI.get(npc);
		if (pub == null || !id.equals("sera_apri") && !id.equals("sera_voce")) {
			return null;
		}
		if (id.equals("sera_apri")) {
			Pagine.mostra(p, "sera:" + pub);
		}
		String key = K + "pub." + pub + (id.equals("sera_apri") ? ".prego" : ".voce");
		return DialogueOptions.Reply.of(Spoken.of(ModLang.text(ModLang.SICILIAN, key), ModLang.text(ModLang.ITALIAN, key), ModLang.text(ModLang.ENGLISH, key), "bottega"));
	}
}
