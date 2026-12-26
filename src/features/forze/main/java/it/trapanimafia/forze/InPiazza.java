package it.trapanimafia.forze;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.Oggi;
import it.trapanimafia.core.Ruolo;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.factions.FactionsFeature;
import it.trapanimafia.factions.Profile;
import it.trapanimafia.forze.Cerimonia.Momento;
import it.trapanimafia.forze.Cerimonia.Parte;
import it.trapanimafia.forze.Cerimonia.Posto;
import it.trapanimafia.forze.Cerimonia.Quale;
import it.trapanimafia.personaggi.Accessorio;
import it.trapanimafia.personaggi.CitizenAccessories;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.provincia.ProvinciaServer;
import it.trapanimafia.provincia.StatoProvincia;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Abito;
import it.trapanimafia.residents.model.Census;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.sanita.Custodi;
import it.trapanimafia.usi.Usi;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.city.ZoneMilitari;
import it.trapanimafia.world.live.Pieces;
import it.trapanimafia.world.live.SetUps;
import it.trapanimafia.world.route.Closures;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.Filterable;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.WrittenBookContent;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * The two ceremonies in the square, lived (phase 28 [FA-11, FA-12]): {@link Cerimonia} says who stands where, here they are brought there while somebody is near to see them; the wreath goes from hand to hand to the foot of the monument, the
 * silence is for everybody, the streets round the square are shut. Nobody wins anything on the 4th of November. Server thread.
 */
final class InPiazza {
	private static final String K = "trapani_mafia.forze.piazza.", TAG = "trapani_mafia_corona";
	/** From how far one sees it, and hears what is said; how far round the streets are shut; how many may come at a time. */
	private static final double VEDE = 84, SENTE = 46, STRADE = 40;
	private static final int NUOVI = 5;
	/** How long the bugle plays before the silence, in ticks. */
	private static final int TROMBA = 215;
	private static final Oggi LIBRETTO = new Oggi("costituzione"), FIORE = new Oggi("fiore_caduti");

	private static Momento prima = Momento.NIENTE;
	private static int numero = -1;
	private static boolean chiuse;
	/** Since when it is silent, and from where those who keep it have not moved. */
	private static long silenzio = Long.MIN_VALUE;
	private static final Map<UUID, Vec3> FERMI = new HashMap<>();
	private static final List<Display.BlockDisplay> CORONA = new ArrayList<>();
	private static List<Onorificenze.Premiato> premiati = List.of();
	private static long diAnno = Long.MIN_VALUE;
	/** Who plays and has been called, and why. */
	private static final Map<UUID, String> CHIAMATI = new HashMap<>();

	private InPiazza() {
	}

	static void clear() {
		prima = Momento.NIENTE;
		numero = -1;
		chiuse = false;
		silenzio = Long.MIN_VALUE;
		FERMI.clear();
		CORONA.clear();
		premiati = List.of();
		diAnno = Long.MIN_VALUE;
		CHIAMATI.clear();
	}

	static void register() {
		SetUps.register((long day) -> cose(day));
		Usi.on((p, city, pos, state) -> {
			p.sendOverlayMessage(Component.translatable(K + "corona"));
			return true;
		}, "corona_caduti");
		Usi.on((p, city, pos, state) -> fiore(p, city), "fiori_monumento");
		Usi.on((p, city, pos, state) -> libretto(p), "tavolo_onorificenze");
		var before = Ruolo.of;
		Ruolo.of = id -> {
			String key = Custodi.chiave(id);
			return key == null || !key.startsWith("cerimonia/autorita/") ? before.apply(id) : K + "ruolo." + key.substring(key.length() - 1);
		};
		// a wreath in the air that nobody carries any more
		ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
			if (entity instanceof Display.BlockDisplay d && entity.entityTags().contains(TAG) && !CORONA.contains(d)) {
				entity.discard();
			}
		});
	}

	// ------------------------------------------------------------------ what is put up

	private static SetUps.SetUp cosa(String id, String piece, int x, int z, int way, double from, double to) {
		return new SetUps.SetUp("cerimonia/" + id, x, z, from, to, () -> new Pieces().add(piece, x, CityTerrain.standY(x, z), z, way).blocks());
	}

	/** The things of a day in the square: the wreath and the flowers stay for two days more. */
	static List<SetUps.SetUp> cose(long day) {
		List<SetUps.SetUp> out = new ArrayList<>();
		if (!Sistema.CERIMONIE.acceso()) {
			return out;
		}
		Quale q = Cerimonia.quale(day);
		if (q != null) {
			out.add(cosa("asta", "asta_bandiera", Cerimonia.ASTA[0], Cerimonia.ASTA[1], 0, Cerimonia.DALLE, Orario.tramonto(day) + 0.6));
			out.add(cosa("leggio", "leggio_cerimonia", Cerimonia.LEGGIO[0], Cerimonia.LEGGIO[1], 0, Cerimonia.DALLE, 12.4));
			if (q == Quale.GIUGNO) {
				out.add(cosa("tavolo", "tavolo_onorificenze", Cerimonia.TAVOLO[0], Cerimonia.TAVOLO[1], 0, Cerimonia.DALLE, 12.4));
				return out;
			}
			double crown = Cerimonia.inizio(q, Momento.CORONA), long_ = Cerimonia.inizio(q, Momento.SILENZIO) - crown, flowers = Cerimonia.inizio(q, Momento.FIORI);
			out.add(cosa("corona/attesa", "corona_caduti", Cerimonia.ATTESA[0], Cerimonia.ATTESA[1], 0, Cerimonia.DALLE, crown + 0.15 * long_));
			out.add(cosa("corona/posata", "corona_caduti", Cerimonia.CORONA[0], Cerimonia.CORONA[1], 0, crown + 0.75 * long_, 24));
			out.add(cosa("fiori/a", "fiori_monumento", Cerimonia.CORONA[0] + 1, Cerimonia.CORONA[1], 0, flowers + 0.12, 24));
			out.add(cosa("fiori/b", "fiori_monumento", Cerimonia.CORONA[0] - 3, Cerimonia.CORONA[1], 0, flowers + 0.24, 24));
		} else if (Cerimonia.quale(day - 1) == Quale.NOVEMBRE || Cerimonia.quale(day - 2) == Quale.NOVEMBRE) {
			out.add(cosa("corona/posata", "corona_caduti", Cerimonia.CORONA[0], Cerimonia.CORONA[1], 0, 0, 24));
			out.add(cosa("fiori/a", "fiori_monumento", Cerimonia.CORONA[0] + 1, Cerimonia.CORONA[1], 0, 0, 24));
			out.add(cosa("fiori/b", "fiori_monumento", Cerimonia.CORONA[0] - 3, Cerimonia.CORONA[1], 0, 0, 24));
		}
		return out;
	}

	private static boolean vicino(ServerPlayer p, double within) {
		return Math.hypot(p.getX() - Cerimonia.MEZZO[0], p.getZ() - Cerimonia.MEZZO[1]) < within;
	}

	private static void dice(ServerLevel city, Component what) {
		for (ServerPlayer p : city.players()) {
			if (vicino(p, SENTE)) {
				p.sendSystemMessage(what);
			}
		}
	}

	private static void suona(ServerLevel city, SoundEvent what, int[] at, float loud) {
		city.playSound(null, at[0] + 0.5, CityTerrain.standY(at[0], at[1]) + 1.6, at[1] + 0.5, what, SoundSource.RECORDS, loud, 1f);
	}

	// ------------------------------------------------------------------ tick by tick

	static void tick(ServerLevel city, long now) {
		long clock = city.getServer().overworld().getOverworldClockTime(), day = CityCalendar.day(clock);
		double hour = CityCalendar.hour(clock);
		Quale q = Sistema.CERIMONIE.acceso() ? Cerimonia.quale(day) : null;
		Momento m = q == null ? Momento.NIENTE : Cerimonia.momento(day, hour);
		if (m == Momento.NIENTE && prima == Momento.NIENTE) {
			return;
		}
		boolean near = m != Momento.NIENTE && city.players().stream().anyMatch(p -> vicino(p, VEDE));
		porta(city, near ? Cerimonia.portata(q, m, hour) : 0);
		if (silenzio != Long.MIN_VALUE) {
			fermi(city, now);
		}
		if (now % 10 != 3) {
			return;
		}
		boolean shut = m != Momento.NIENTE;
		if (shut != chiuse) {
			chiuse = shut;
			CityRepository.Loaded l = CityRepository.get();
			Closures.passing("cerimonia", shut && l != null ? Closures.intorno(l, Cerimonia.MONUMENTO[0], Cerimonia.MONUMENTO[1], STRADE) : Set.of());
		}
		if (near) {
			gente(city, q, m, day, hour);
			if (m != prima) {
				cambia(city, q, m, now);
			}
			int n = Cerimonia.numero(q, m, hour);
			if (n != numero) {
				numero = n;
				if (n >= 0) {
					chiama(city, m, n);
				}
			}
			CHIAMATI.entrySet().removeIf(e -> {
				ServerPlayer p = city.getServer().getPlayerList().getPlayer(e.getKey());
				if (p != null && Math.hypot(p.getX() - 139.5, p.getZ() + 105.5) < 3.2) {
					consegna(p, e.getValue());
					return true;
				}
				return p == null;
			});
		}
		if (m == Momento.NIENTE) {
			CHIAMATI.clear();
			numero = -1;
		}
		prima = m;
	}

	/** The wreath between the two who carry it: its two cells, as they are on the ground. */
	private static void porta(ServerLevel city, double t) {
		if (t <= 0 || t >= 1) {
			CORONA.forEach(Display::discard);
			CORONA.clear();
			return;
		}
		double x = Cerimonia.ATTESA[0] + (Cerimonia.CORONA[0] - Cerimonia.ATTESA[0]) * t, z = Cerimonia.ATTESA[1] + (Cerimonia.CORONA[1] - Cerimonia.ATTESA[1]) * t;
		double y = CityTerrain.standY(Cerimonia.CORONA[0], Cerimonia.CORONA[1]) + 0.22 * Math.min(1, Math.min(t, 1 - t) * 8);
		if (CORONA.isEmpty()) {
			for (Map.Entry<BlockPos, BlockState> e : new Pieces().add("corona_caduti", 0, 0, 0, 0).blocks().entrySet()) {
				Display.BlockDisplay d = EntityTypes.BLOCK_DISPLAY.create(city, EntitySpawnReason.EVENT);
				if (d != null) {
					d.setBlockState(e.getValue());
					d.setPosRotInterpolationDuration(3);
					d.addTag(TAG);
					d.snapTo(x, y + e.getKey().getY(), z, 0, 0);
					CORONA.add(d);
					city.addFreshEntity(d);
				}
			}
		}
		for (int k = 0; k < CORONA.size(); k++) {
			CORONA.get(k).setPos(x, y + k, z);
		}
	}

	// ------------------------------------------------------------------ who is there

	/** Somebody in particular for a place, or null when any neighbour that will do is asked. */
	private static Resident chi(Parte p, int k, long day) {
		if (p == Parte.PREMIATI) {
			long year = Math.floorDiv(day, (long) CityCalendar.CYCLE);
			Census census = ResidentsFeature.census();
			if (year != diAnno && census != null) {
				diAnno = year;
				premiati = Onorificenze.scegli(census.residents(), year);
			}
			return k < premiati.size() ? premiati.get(k).chi() : null;
		}
		int number = p == Parte.PICCHETTO ? 7 + k : p == Parte.PORTATORI ? 17 + k : p == Parte.AUTORITA && k == 2 ? 0 : -1;
		List<Resident> all = number < 0 ? List.of() : Organico.di(ZoneMilitari.di("giannettino"));
		return number >= 0 && number < all.size() ? all.get(number) : null;
	}

	private static Predicate<Resident> adatto(Parte p, int k) {
		return switch (p) {
			case PICCHETTO, PORTATORI -> r -> Custodi.ADULTI.test(r) && r.identity().age() <= 45;
			case BANDA -> r -> r.faction.isEmpty() && r.identity().age() >= 16 && r.identity().age() <= 70;
			case AUTORITA -> r -> Custodi.ADULTI.test(r) && r.identity().age() >= 45 && (k != 1 || r.identity().female());
			case MAESTRA -> r -> r.profession() == Profession.INSEGNANTE;
			case CLASSE -> r -> r.identity().age() >= 6 && r.identity().age() <= 12;
			case LETTORI -> r -> r.identity().age() >= 17 && r.identity().age() <= 20 && r.faction.isEmpty();
			case CONGEDATI -> r -> Leva.di(r) == Leva.Come.SOLDATO && r.identity().age() >= 55 && r.faction.isEmpty();
			case VIGILI -> r -> r.profession() == Profession.VIGILE;
			default -> r -> r.faction.isEmpty() && !r.profession().lawEnforcement() && r.identity().age() >= 20 && r.identity().age() <= 86;
		};
	}

	/** Who plays and is the mayor of Trapani: the place beside the prefect is theirs. */
	private static ServerPlayer sindaco(ServerLevel city) {
		StatoProvincia s = ProvinciaServer.seen;
		StatoProvincia.Paese town = s == null ? null : s.paesi.get("trapani");
		return town == null || town.giocatore == null ? null : city.players().stream().filter(p -> p.getStringUUID().equals(town.giocatore.chi)).findFirst().orElse(null);
	}

	private static void gente(ServerLevel city, Quale q, Momento m, long day, double hour) {
		int brought = 0;
		ServerPlayer mayor = sindaco(city);
		for (Parte p : Parte.values()) {
			for (int k = 0; k < p.di(q); k++) {
				String key = "cerimonia/" + p.id() + "/" + k;
				boolean there = Custodi.chi(key) != null;
				if (!there && brought >= NUOVI || p == Parte.AUTORITA && k == 0 && mayor != null) {
					continue;
				}
				Posto at = Cerimonia.posto(q, m, hour, p, k);
				double y = CityTerrain.standY(at.x(), at.z());
				Accessorio head = Cerimonia.testa(p, k);
				Accessorio[] hands = Cerimonia.mani(q, m, hour, p, k);
				Abito dress = Cerimonia.abito(p, k);
				Gesto habit = Cerimonia.gesto(q, m, hour, p, k);
				Resident who = there ? null : chi(p, k, day);
				CittadinoEntity e = who != null ? Custodi.tieni(city, key, who, at.x(), y, at.z(), at.verso(), dress, head, hands[0], habit)
						: Custodi.tiene(city, key, 9_000, adatto(p, k), at.x(), y, at.z(), at.verso(), dress, head, hands[0], habit);
				brought += there ? 0 : 1;
				if (e != null) {
					e.lastConversationTick = city.getGameTime() + 400; // nobody chats
					if (hands[1] != null) {
						CitizenAccessories.part(e, dress, head, hands[0], hands[1], habit);
					}
				}
			}
		}
	}

	private static CittadinoEntity entita(String key) {
		UUID who = Custodi.chi("cerimonia/" + key);
		return who == null ? null : ResidentsFeature.director().entityOf(who);
	}

	// ------------------------------------------------------------------ what happens

	private static void cambia(ServerLevel city, Quale q, Momento m, long now) {
		String at = K + q.key() + "." + m.name().toLowerCase(java.util.Locale.ROOT);
		switch (m) {
			case RADUNO -> {
				dice(city, Component.translatable(at).withStyle(ChatFormatting.GRAY));
				ServerPlayer mayor = sindaco(city);
				if (mayor != null) {
					mayor.sendSystemMessage(Component.translatable(K + "sindaco").withStyle(ChatFormatting.GOLD));
				}
			}
			case BANDIERA -> {
				dice(city, Component.translatable(at).withStyle(ChatFormatting.GRAY));
				suona(city, ForzeSuoni.di(Orario.Squillo.ALZABANDIERA), Cerimonia.ASTA, 3f);
			}
			case CORONA -> {
				dice(city, Component.translatable(at).withStyle(ChatFormatting.GRAY));
				suona(city, ForzeSuoni.CORONA, new int[] {151, -107}, 3f);
			}
			case SILENZIO -> {
				dice(city, Component.translatable(at).withStyle(ChatFormatting.WHITE));
				suona(city, ForzeSuoni.CADUTI, new int[] {151, -105}, 3f);
				silenzio = now;
				FERMI.clear();
			}
			case PAROLE -> {
				if (q == Quale.NOVEMBRE) {
					CittadinoEntity prefect = entita("autorita/1");
					if (prefect != null) {
						Spoken.key(K + "novembre.prefetto").aloud(prefect, 130);
					}
					dice(city, Component.translatable(at).withStyle(ChatFormatting.GRAY));
				} else {
					dice(city, Component.translatable(at).withStyle(ChatFormatting.GRAY));
				}
			}
			case FIORI -> {
				CittadinoEntity child = entita("classe/7");
				if (child != null) {
					Spoken.key(K + "novembre.bambina").aloud(child, 120);
				}
				dice(city, Component.translatable(at).withStyle(ChatFormatting.GRAY));
			}
			case ONORI -> dice(city, Component.translatable(at).withStyle(ChatFormatting.GOLD));
			case SALUTO -> {
				dice(city, Component.translatable(at).withStyle(ChatFormatting.GRAY));
				if (q == Quale.GIUGNO) {
					suona(city, ForzeSuoni.SALUTO, new int[] {151, -107}, 3f);
				}
			}
			default -> {
			}
		}
	}

	/** The bugle, then half a minute in which nobody moves: who does not has kept it, and that is all. */
	private static void fermi(ServerLevel city, long now) {
		long since = now - silenzio, ends = Math.round((Cerimonia.inizio(Quale.NOVEMBRE, Momento.PAROLE) - Cerimonia.inizio(Quale.NOVEMBRE, Momento.SILENZIO)) * 1000) - 20;
		if (since == TROMBA) {
			for (ServerPlayer p : city.players()) {
				if (vicino(p, SENTE)) {
					FERMI.put(p.getUUID(), p.position());
					p.sendOverlayMessage(Component.translatable(K + "silenzio").withStyle(ChatFormatting.WHITE));
				}
			}
		}
		if (since > TROMBA && since % 10 == 0) {
			FERMI.entrySet().removeIf(e -> {
				ServerPlayer p = city.getServer().getPlayerList().getPlayer(e.getKey());
				return p == null || p.position().distanceTo(e.getValue()) > 2;
			});
		}
		if (since >= ends) {
			silenzio = Long.MIN_VALUE;
			for (UUID u : FERMI.keySet()) {
				ServerPlayer p = city.getServer().getPlayerList().getPlayer(u);
				if (p != null) {
					p.sendOverlayMessage(Component.translatable(K + "ricordo").withStyle(ChatFormatting.WHITE));
				}
			}
			FERMI.clear();
		}
	}

	/** An article is read, or a name is called. */
	private static void chiama(ServerLevel city, Momento m, int n) {
		if (m == Momento.PAROLE) {
			CittadinoEntity reader = entita("lettori/" + n);
			if (reader != null) {
				Spoken.key(K + "articolo." + n).aloud(reader, 100);
			}
			dice(city, Component.translatable(K + "legge", Component.translatable(K + "articolo.nome." + n), Component.translatable(K + "articolo." + n)).withStyle(ChatFormatting.WHITE));
			return;
		}
		if (n < premiati.size()) {
			suona(city, ForzeSuoni.APPLAUSI, Cerimonia.MEZZO, 1.8f);
			Onorificenze.Premiato who = premiati.get(n);
			dice(city, Component.translatable(K + "chiama", who.chi().displayName(), Component.translatable(K + "motivo." + who.motivo())).withStyle(ChatFormatting.WHITE));
		} else if (n == Cerimonia.CHIAMATE - 1) {
			for (ServerPlayer p : city.players()) {
				String why = vicino(p, SENTE) ? Onorificenze.merito(p) : null;
				if (why != null) {
					CHIAMATI.put(p.getUUID(), why);
					dice(city, Component.translatable(K + "chiama", p.getGameProfile().name(), Component.translatable(K + "motivo." + why)).withStyle(ChatFormatting.GOLD));
					p.sendOverlayMessage(Component.translatable(K + "tocca_a_te").withStyle(ChatFormatting.GOLD));
				}
			}
		}
	}

	/** The handshake, the card with the flag: nothing that is worth money. */
	private static void consegna(ServerPlayer p, String why) {
		Onorificenze.detta(p, why);
		suona((ServerLevel) p.level(), ForzeSuoni.APPLAUSI, Cerimonia.MEZZO, 2.2f);
		CittadinoEntity prefect = entita("autorita/1");
		if (prefect != null) {
			prefect.gesture(Gesto.STRETTA_DI_MANO);
			Spoken.key(K + "stretta").aloud(prefect, 90);
		}
		da(p, new ItemStack(BuiltInRegistries.ITEM.getValue(TrapaniIds.id("cartolina_repubblica"))));
		p.sendSystemMessage(Component.translatable(K + "consegnata").withStyle(ChatFormatting.GOLD));
		FactionsFeature.setProfile(p, FactionsFeature.profile(p).withReputation(Profile.CITY, 3));
	}

	static void da(ServerPlayer p, ItemStack what) {
		p.getInventory().placeItemBackInInventory(what, net.minecraft.util.Prediction.SERVER_ONLY);
	}

	/** A bunch of flowers left at the foot of the monument. */
	private static boolean fiore(ServerPlayer p, ServerLevel city) {
		long day = CityCalendar.day(city.getServer().overworld().getOverworldClockTime());
		ItemStack held = p.getMainHandItem();
		if (BuiltInRegistries.ITEM.getKey(held.getItem()).equals(TrapaniIds.id("mazzo_fiori")) && FIORE.getOrDefault(p.getUUID(), Long.MIN_VALUE) != day) {
			FIORE.put(p.getUUID(), day);
			held.shrink(1);
			p.sendOverlayMessage(Component.translatable(K + "fiore"));
		} else {
			p.sendOverlayMessage(Component.translatable(K + "fiori"));
		}
		return true;
	}

	/** A copy of the first articles of the Constitution, for whoever asks: one a year. */
	private static boolean libretto(ServerPlayer p) {
		long day = CityCalendar.day(p.level().getServer().overworld().getOverworldClockTime());
		if (day - LIBRETTO.getOrDefault(p.getUUID(), -1_000L) < CityCalendar.CYCLE) {
			p.sendOverlayMessage(Component.translatable(K + "libretto.gia"));
			return true;
		}
		LIBRETTO.put(p.getUUID(), day);
		da(p, costituzione(p));
		p.sendOverlayMessage(Component.translatable(K + "libretto.preso"));
		return true;
	}

	/** The articles of the booklet: the official text, one or two pages each. */
	static final int PAGINE = 13;

	private static ItemStack costituzione(ServerPlayer p) {
		List<Filterable<Component>> pages = new ArrayList<>();
		for (int k = 0; k < PAGINE; k++) {
			pages.add(Filterable.passThrough(Component.translatable(K + "costituzione." + k)));
		}
		ItemStack book = new ItemStack(Items.WRITTEN_BOOK);
		book.set(DataComponents.WRITTEN_BOOK_CONTENT, new WrittenBookContent(Filterable.passThrough(PhoneService.inLanguageOf(p, Component.translatable(K + "costituzione.titolo"))), PhoneService.inLanguageOf(p, Component.translatable(K + "costituzione.autore")), 0, pages, true));
		return book;
	}

	/** Which part somebody has in the ceremony, or null: «classe», «autorita»… */
	static String parte(UUID who) {
		String key = Custodi.chiave(who);
		return key == null || !key.startsWith("cerimonia/") ? null : key.substring(10, key.lastIndexOf('/'));
	}
}
