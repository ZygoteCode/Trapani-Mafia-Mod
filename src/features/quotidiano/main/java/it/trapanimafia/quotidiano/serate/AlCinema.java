package it.trapanimafia.quotidiano.serate;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.economy.Money;
import it.trapanimafia.provincia.giornate.Giornate;
import it.trapanimafia.provincia.giornate.Momento;
import it.trapanimafia.quotidiano.QuotidianoSuoni;
import it.trapanimafia.quotidiano.Vita;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.sanita.Custodi;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import it.trapanimafia.world.live.ATerra;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * An evening at the pictures (phase 32 [AD-33]): somebody at the ticket window from eight to eleven, a seat at the back, in the middle or in front, eight scenes, the lights that come up after the fourth with the calia, and what one says on the way
 * out. On summer nights, in the square, the same thing with the stars. The halls are where the map has them; the films are ours. Server thread, but for the pages.
 */
final class AlCinema implements DialogueOptions.Provider {
	/** Somebody in the dark: which film, at which scene, since when, on which seat (0 back, 1 middle, 2 front, 3 under the stars). */
	private static final class Spettatore {
		final String film;
		final int posto;
		final double x, z;
		int scena;
		long da;
		boolean intervallo, finito;
		Momento aperto;

		Spettatore(String title, int seat, double ex, double ez, long now) {
			film = title;
			posto = seat;
			x = ex;
			z = ez;
			da = now;
		}
	}

	static final String CASSA = "cinema", FOGLIO = "film", K = "trapani_mafia.cinema.";
	static final double DALLE = 20, ALLE = 23;
	static final long BIGLIETTO = 750, RIDOTTO = 500, CALIA = 250;
	private static final int SCENA = 20 * 8, PAUSA = 20 * 16;
	private static final Map<UUID, Spettatore> SALA = new HashMap<>();
	private static List<int[]> sale;

	private AlCinema() {
	}

	static void clear() {
		SALA.clear();
		sale = null;
	}

	/** What a ticket costs: less on Wednesdays. Pure. */
	static long prezzo(long day) {
		return CityCalendar.weekday(day) == 2 ? RIDOTTO : BIGLIETTO;
	}

	private static List<int[]> sale() {
		if (sale == null) {
			CityRepository.Loaded l = CityRepository.get();
			if (l == null) {
				return List.of();
			}
			sale = l.data().pois().stream().filter(p -> p.kind() == PoiKind.CINEMA).map(p -> new int[] {p.blockX(), p.blockZ()}).toList();
		}
		return sale;
	}

	private static int sala(double x, double z) {
		List<int[]> all = sale();
		for (int k = 0; k < all.size(); k++) {
			if (Math.hypot(all.get(k)[0] - x, all.get(k)[1] - z) < 24) {
				return k;
			}
		}
		return -1;
	}

	static void register() {
		DialogueOptions.register(new AlCinema());
		Giornate.gioco("cinema", (p, m) -> comincia(p, "schifazzo", 3, m));
		Pagine.register(CASSA, new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				int hall = sala(p.getX(), p.getZ());
				return hall < 0 ? null : cassa(Film.stasera(Vita.giorno(p), hall), prezzo(Vita.giorno(p)));
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				int hall = sala(p.getX(), p.getZ());
				double hour = Vita.ora(p);
				if (hall < 0 || hour < DALLE || hour >= ALLE || !action.matches("[0-2]") || SALA.containsKey(p.getUUID())) {
					return;
				}
				if (!EconomyService.pay(p, prezzo(Vita.giorno(p)), "trapani_mafia.ledger.cinema", "Cinema")) {
					Vita.sotto(p, ChatFormatting.YELLOW, "anagrafe.msg.soldi");
					return;
				}
				comincia(p, Film.stasera(Vita.giorno(p), hall), Integer.parseInt(action), null);
			}
		});
		Pagine.register(FOGLIO, new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				Spettatore s = SALA.get(p.getUUID());
				return s == null ? null : s.finito ? uscita(s.film) : s.intervallo ? intervallo() : scena(s.film, s.scena, s.posto);
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				Spettatore s = SALA.get(p.getUUID());
				if (s == null) {
					return;
				}
				if (action.equals("esco")) {
					SALA.remove(p.getUUID());
					Pagine.chiudi(p);
					Vita.sotto(p, ChatFormatting.GRAY, "cinema.uscito");
				} else if (action.equals("calia") && s.intervallo && EconomyService.pay(p, CALIA, "trapani_mafia.ledger.cinema", "Cinema")) {
					p.getInventory().placeItemBackInInventory(new ItemStack(BuiltInRegistries.ITEM.getValue(TrapaniIds.id("calia_simenza"))), net.minecraft.util.Prediction.SERVER_ONLY);
					Vita.sotto(p, ChatFormatting.GREEN, "cinema.calia");
					riprende(p, s);
				} else if (action.equals("resto") && s.intervallo) {
					riprende(p, s);
				} else if (s.finito && action.matches("[0-2]")) {
					SALA.remove(p.getUUID());
					Pagine.chiudi(p);
					Vita.scrive(p, ChatFormatting.AQUA, "cinema.dopo." + s.film + "." + action);
					if (s.aperto != null) {
						Giornate.compiuta(p, s.aperto.id(), Vita.giorno(p));
					}
				}
			}
		});
	}

	private static void comincia(ServerPlayer p, String film, int seat, Momento open) {
		Spettatore s = new Spettatore(film, seat, p.getX(), p.getZ(), p.level().getGameTime());
		s.aperto = open;
		SALA.put(p.getUUID(), s);
		Pagine.mostra(p, FOGLIO + ":");
	}

	private static void riprende(ServerPlayer p, Spettatore s) {
		s.intervallo = false;
		s.da = p.level().getGameTime();
		Pagine.mostra(p, FOGLIO + ":");
	}

	// ------------------------------------------------------------------ the pages

	/** The window: what there is tonight, how much, where one sits. Pure. */
	static Pagina cassa(String film, long price) {
		Pagina.Penna w = new Pagina.Penna().titolo(Component.translatable(K + "stasera")).disegno(Film.scena(film, 0)).testo(Component.translatable(K + "titolo." + film)).piccolo(Component.translatable(K + "trama." + film)).dato(Component.translatable(K + "biglietto"), Component.literal(Money.format(price)));
		for (int k = 0; k < 3; k++) {
			w.tasto(Component.translatable(K + "posto." + k), CASSA + ":" + k);
		}
		return w.pagina(CASSA);
	}

	/** A scene, and now and then what happens around the seat. Pure. */
	static Pagina scena(String film, int n, int seat) {
		Pagina.Penna w = new Pagina.Penna().titolo(Component.translatable(K + "titolo." + film)).disegno(Film.scena(film, n)).testo(Component.translatable(K + "scena." + film + "." + n));
		if (n % 3 == 1) {
			w.piccolo(Component.translatable(K + "intorno." + seat + "." + n / 3));
		}
		return w.tasto(Component.translatable(K + "esco"), FOGLIO + ":esco").pagina(FOGLIO);
	}

	static Pagina intervallo() {
		return new Pagina.Penna().titolo(Component.translatable(K + "intervallo")).testo(Component.translatable(K + "intervallo_testo")).tasto(Component.translatable(K + "tasto.calia", Money.format(CALIA)), FOGLIO + ":calia").tasto(Component.translatable(K + "tasto.resto"), FOGLIO + ":resto").pagina(FOGLIO);
	}

	static Pagina uscita(String film) {
		Pagina.Penna w = new Pagina.Penna().titolo(Component.translatable(K + "fine")).testo(Component.translatable(K + "uscita"));
		for (int k = 0; k < 3; k++) {
			w.tasto(Component.translatable(K + "commento." + film + "." + k), FOGLIO + ":" + k);
		}
		return w.pagina(FOGLIO);
	}

	// ------------------------------------------------------------------ the evening

	static void secondo(ServerLevel city, long day, double hour) {
		long now = city.getGameTime();
		for (Map.Entry<UUID, Spettatore> e : Map.copyOf(SALA).entrySet()) {
			Spettatore s = e.getValue();
			if (!(city.getPlayerByUUID(e.getKey()) instanceof ServerPlayer p) || Math.hypot(p.getX() - s.x, p.getZ() - s.z) > 12) {
				SALA.remove(e.getKey());
				continue;
			}
			if (s.finito) {
				if (now - s.da > 20 * 60) {
					SALA.remove(e.getKey());
					Pagine.chiudi(p);
				}
			} else if (s.intervallo) {
				if (now - s.da > PAUSA) {
					riprende(p, s);
				}
			} else if (now - s.da >= SCENA) {
				s.scena++;
				s.da = now;
				s.finito = s.scena >= Film.SCENE;
				s.intervallo = s.scena == Film.INTERVALLO;
				if (s.finito) {
					Vita.suona(p, QuotidianoSuoni.APPLAUSI, 0.5f, 1);
				}
				Pagine.mostra(p, FOGLIO + ":");
			}
		}
		if (hour < DALLE - 0.4 || hour >= ALLE) {
			return;
		}
		List<int[]> all = sale();
		for (int k = 0; k < all.size(); k++) {
			int[] at = all.get(k);
			if (city.players().stream().noneMatch(p -> Math.hypot(p.getX() - at[0], p.getZ() - at[1]) < 48)) {
				continue;
			}
			BlockPos spot = davanti(city, at);
			CittadinoEntity c = spot == null ? null : Custodi.tiene(city, "cinema/" + k, 2_500, r -> Custodi.ADULTI.test(r) && r.identity().age() < 62, spot.getX(), spot.getY(), spot.getZ(), 2, null, null, null, Gesto.BRACCIA_CONSERTE);
			if (c != null && !c.speaking() && city.getRandom().nextInt(28) == 0) {
				Vita.dice(c, "cinema.cassa." + city.getRandom().nextInt(4));
			}
		}
	}

	/** A free cell in the street before a hall. */
	private static BlockPos davanti(ServerLevel city, int[] at) {
		for (int r = 1; r <= 9; r++) {
			for (int k = 0; k < r * 8; k++) {
				double a = Math.PI * 2 * k / (r * 8);
				int x = at[0] + (int) Math.round(Math.cos(a) * r), z = at[1] + (int) Math.round(Math.sin(a) * r);
				BlockPos b = ATerra.cella(city, x, z);
				if (b != null && city.canSeeSky(b)) {
					return b;
				}
			}
		}
		return null;
	}

	private static boolean cassiere(CittadinoEntity npc) {
		return npc.residentId() != null && Custodi.ruolo(npc.residentId()).equals("cinema");
	}

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		if (cassiere(npc)) {
			out.add(new DialogueOptions.Option("cinema/biglietto", Component.translatable(K + "opzione"), 2));
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		if (!id.equals("cinema/biglietto")) {
			return null;
		}
		Pagine.mostra(p, CASSA + ":");
		return new DialogueOptions.Reply(null, true);
	}
}
