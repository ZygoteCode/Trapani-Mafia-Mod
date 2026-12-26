package it.trapanimafia.armi;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.Oggi;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.events.vita.Vita;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.world.gen.CityHash;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.UUID;

/**
 * The grandfather's gun (phase 29 [AR-20]): a family one knows empties a wardrobe, and at the back of it, in a blanket, there it is. They ask what to do. It is to be declared within three days; then it goes to a gunsmith, or to the Questura that
 * destroys it, or to somebody with a licence. Nobody earns anything by it: one keeps the photograph. The rules are pure, the rest on the server thread.
 */
final class Nonno {
	enum Stato {
		TROVATO, CASERMA, DENUNCIATO, NASCOSTO, ARMERIA, QUESTURA, CEDUTO, SCOPERTO;

		boolean finito() {
			return ordinal() >= ARMERIA.ordinal();
		}
	}

	/**
	 * One of these stories.
	 *
	 * @param erede     who has found it; {@code nome} whose it was; {@code recente} whether they have died these days
	 * @param ascoltato whether what one said to do was right
	 * @param giorno    since when it stands as it does
	 */
	record Lascito(String erede, String nome, boolean recente, int numero, Stato stato, boolean ascoltato, long giorno) {
		static final Codec<Lascito> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.STRING.fieldOf("erede").forGetter(Lascito::erede), Codec.STRING.fieldOf("nome").forGetter(Lascito::nome), Codec.BOOL.optionalFieldOf("recente", false).forGetter(Lascito::recente),
				Codec.INT.fieldOf("numero").forGetter(Lascito::numero), Codec.STRING.xmap(Stato::valueOf, Stato::name).fieldOf("stato").forGetter(Lascito::stato), Codec.BOOL.optionalFieldOf("ascoltato", false).forGetter(Lascito::ascoltato),
				Codec.LONG.fieldOf("giorno").forGetter(Lascito::giorno)).apply(i, Lascito::new));

		Lascito in(Stato s, boolean listened, long day) {
			return new Lascito(erede, nome, recente, numero, s, listened, day);
		}
	}

	static final Lascito NIENTE = new Lascito("", "", false, 0, Stato.SCOPERTO, false, Long.MIN_VALUE / 2);
	static final String FUCILE = "fucile_nonno";
	/** How they are called when they are not in the register any longer. */
	private static final List<String> NOMI = List.of("Peppe", "Vito", "Nino", "Mommo", "Nardo", "Saro", "Cola", "Ciccio", "Turi", "Pasquale");
	/** Between one story and the next, at least so many days; how old one has to have been. */
	private static final int PAUSA = 24, ANZIANO = 70;
	private static final Oggi GUARDATO = new Oggi("armi_nonno");

	private Nonno() {
	}

	// ------------------------------------------------------------------ the rules

	/** What comes by itself when nobody says anything: in two days they make up their mind, the day after they are at the station, and in five more it goes to the gunsmith. What is hidden is found. Pure. */
	static Stato passa(Lascito l, long day) {
		long since = day - l.giorno;
		return switch (l.stato) {
			case TROVATO -> since >= 2 ? Stato.CASERMA : l.stato;
			case CASERMA -> since >= 1 ? Stato.DENUNCIATO : l.stato;
			case DENUNCIATO -> since >= 5 ? Stato.ARMERIA : l.stato;
			case NASCOSTO -> since >= 6 ? Stato.SCOPERTO : l.stato;
			default -> l.stato;
		};
	}

	/** Whether that is a day on which somebody one knows empties an old house: once every three cycles or so. Pure. */
	static boolean oggi(UUID who, long day) {
		long cycle = Math.floorDiv(day, (long) CityCalendar.CYCLE), h = CityHash.mix(who.getLeastSignificantBits() ^ cycle * 0x7A2920L);
		return Math.floorMod(h, 3L) == 0 && CityCalendar.cycleDay(day) == 6 + Math.floorMod(h >>> 8, 16L);
	}

	/** What may be said, as the story stands: what comes of it, or null. Pure. */
	static Stato risposta(Lascito l, String what, boolean licence) {
		return switch (what) {
			case "denuncia" -> l.stato == Stato.TROVATO ? Stato.CASERMA : null;
			case "nascondi" -> l.stato == Stato.TROVATO ? Stato.NASCOSTO : null;
			case "armeria" -> l.stato == Stato.DENUNCIATO ? Stato.ARMERIA : null;
			case "questura" -> l.stato == Stato.DENUNCIATO ? Stato.QUESTURA : null;
			case "ceduto" -> l.stato == Stato.DENUNCIATO && licence ? Stato.CEDUTO : null;
			default -> null;
		};
	}

	// ------------------------------------------------------------------ the story

	static void register() {
		Pagine.register("nonno", new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				Lascito l = Carte.lascito(p);
				return l.erede.isEmpty() ? null : PaginaCustodia.nonno(l, puo(p));
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				Lascito l = Carte.lascito(p);
				if (action.equals("mio") && l.stato == Stato.TROVATO) {
					p.sendSystemMessage(Component.translatable("trapani_mafia.armi.nonno.mio." + (puo(p) ? "dopo" : "no")).withStyle(ChatFormatting.YELLOW));
					return;
				}
				Stato next = risposta(l, action, puo(p));
				if (next != null) {
					diventa(p, l.in(next, l.ascoltato || !action.equals("nascondi"), Carte.giorno(p)));
				}
			}
		});
	}

	/** Whether who plays may be given it: a licence that is good, room for one more, nothing left to declare. */
	private static boolean puo(ServerPlayer p) {
		return Vendita.arma(Carte.di(p), Catalogo.arma(FUCILE), Carte.giorno(p)) == Vendita.Esito.SI;
	}

	static boolean suo(ServerPlayer p, Resident r) {
		Lascito l = Carte.lascito(p);
		return l.erede.equals(r.id().toString()) && !l.stato.finito() && l.stato != Stato.NASCOSTO && l.stato != Stato.CASERMA;
	}

	/** Every five seconds, for each player, by day. */
	static void tick(ServerPlayer p, long day, double hour) {
		if (hour < 9 || hour >= 20 || !Parte.CACCIA.acceso()) {
			return;
		}
		Lascito l = Carte.lascito(p);
		if (!l.stato.finito()) {
			Stato next = passa(l, day);
			if (next != l.stato) {
				diventa(p, l.in(next, l.ascoltato, day));
			}
			return;
		}
		if (day - l.giorno < PAUSA || GUARDATO.getOrDefault(p.getUUID(), -1L) == day || ResidentsFeature.census() == null) {
			return;
		}
		GUARDATO.put(p.getUUID(), day);
		Lascito found = nuovo(p, day);
		if (found != null) {
			diventa(p, found);
		}
	}

	private static boolean conosce(Resident r, ServerPlayer p, int least) {
		Resident.Relation rel = r == null || !r.alive || r.identity().age() < 18 || r.profession().lawEnforcement() || !r.faction.isEmpty() ? null : r.relationOrNull(p.getUUID());
		return rel != null && rel.knowsName && rel.affinity >= least;
	}

	/** Somebody old has died these days and one knows their people; or a friend empties a house nobody has lived in for years. */
	private static Lascito nuovo(ServerPlayer p, long day) {
		for (Vita.Nota n : Vita.note(day - 5)) {
			Resident dead = n.che().equals("lutto") && n.eta() >= ANZIANO && Math.floorMod(CityHash.mix(n.chi().getLeastSignificantBits()), 2L) == 0 ? ResidentsFeature.resident(n.chi()) : null;
			if (dead == null) {
				continue;
			}
			Resident heir = dead.family().spouse() == null ? null : ResidentsFeature.resident(dead.family().spouse());
			for (UUID child : conosce(heir, p, 8) ? List.<UUID>of() : dead.family().children()) {
				heir = ResidentsFeature.resident(child);
				if (conosce(heir, p, 8)) {
					break;
				}
			}
			if (conosce(heir, p, 8)) {
				return new Lascito(heir.id().toString(), dead.fullName(), true, numero(dead.id()), Stato.TROVATO, false, day);
			}
		}
		if (!oggi(p.getUUID(), day)) {
			return null;
		}
		Resident friend = ResidentsFeature.census().residents().stream().filter(r -> conosce(r, p, 18) && r.identity().age() >= 24 && r.identity().age() <= 66)
				.min(java.util.Comparator.comparingLong(r -> CityHash.mix(r.id().getLeastSignificantBits() ^ day))).orElse(null);
		if (friend == null) {
			return null;
		}
		// the first son has the name of his father's father
		String name = friend.identity().female() ? NOMI.get((int) Math.floorMod(CityHash.mix(friend.id().getMostSignificantBits()), (long) NOMI.size())) : friend.identity().firstName();
		return new Lascito(friend.id().toString(), name, false, numero(friend.id()), Stato.TROVATO, false, day);
	}

	private static int numero(UUID of) {
		return 200_000 + (int) Math.floorMod(CityHash.mix(of.getLeastSignificantBits()), 90_000L);
	}

	/** The story goes on: it is written down, they say so on the phone, and what comes of it comes. */
	private static void diventa(ServerPlayer p, Lascito l) {
		Carte.salva(p, l);
		Resident heir = ResidentsFeature.resident(UUID.fromString(l.erede));
		if (heir == null) {
			return;
		}
		Component from = Component.literal(heir.displayName());
		String state = l.stato.name().toLowerCase(java.util.Locale.ROOT);
		boolean told = l.stato == Stato.CASERMA && l.ascoltato || l.stato == Stato.NASCOSTO; // they have just said so to one another
		if (!told) {
			PhoneService.notify(p, from, "famiglia", Component.translatable("trapani_mafia.armi.nonno.sms." + state + (l.stato == Stato.TROVATO && l.recente ? ".recente" : ""), l.nome));
		}
		Resident.Relation rel = heir.relation(p.getUUID());
		if (l.stato == Stato.SCOPERTO) {
			rel.changeAffinity(-12);
			ResidentsFeature.markDirty();
		} else if (l.stato.finito() && l.ascoltato) {
			rel.changeAffinity(8);
			rel.changeTrust(4);
			ResidentsFeature.markDirty();
			InMano.rende(p, new ItemStack(BuiltInRegistries.ITEM.getValue(TrapaniIds.id("foto_nonno"))));
		}
		if (l.stato == Stato.ARMERIA) {
			Armerie.deposita(heir.home().doorX(), heir.home().doorZ(), l.numero, FUCILE, heir.fullName(), l.giorno, p.level().getServer());
		} else if (l.stato == Stato.CEDUTO) {
			ItemStack gun = new ItemStack(ArmiFeature.di(FUCILE));
			Carica.metti(gun, Carica.NUOVA.matricola(l.numero));
			Carte.salva(p, Carte.di(p).prende(l.numero, FUCILE, l.giorno, heir.fullName()));
			InMano.rende(p, gun);
		}
	}
}
