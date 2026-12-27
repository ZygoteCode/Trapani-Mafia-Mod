package it.trapanimafia.armi;

import it.trapanimafia.armi.Catalogo.Arma;
import it.trapanimafia.armi.Vendita.Esito;
import it.trapanimafia.armi.Vendita.Registro;
import it.trapanimafia.armi.Vendita.Riga;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.DelMondo;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Abito;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.sanita.Custodi;
import it.trapanimafia.usi.Usi;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.gen.OurPlaces;
import it.trapanimafia.world.gen.interior.Trade;
import it.trapanimafia.world.live.LotLife;
import it.trapanimafia.world.signals.Premises;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Util;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.UUID;

/**
 * The gunsmiths of the game (phase 29 [AR-12]): three shops with a name of ours, each with somebody behind the counter who looks at the papers first, writes the register, and shuts the case before giving it. They shut on Sundays, and
 * a day every two cycles when somebody comes to count. Server thread.
 */
final class Armerie {
	/** One of them: its name, where it is looked for. */
	record Bottega(String id, String nome, int x, int z) {
	}

	static final List<Bottega> TUTTE = OurPlaces.armerie().stream().map(p -> new Bottega(p.name().toLowerCase(java.util.Locale.ROOT).replaceAll("armeria( del)? ", "").replace(' ', '_'), p.name(), p.doorX(), p.doorZ())).toList();
	private static final int VICINO = 90, CONTROLLO = 2 * CityCalendar.CYCLE;
	private static DelMondo<Registro> registro;

	private Armerie() {
	}

	static Bottega di(String id) {
		return TUTTE.stream().filter(b -> b.id.equals(id)).findFirst().orElse(null);
	}

	/** Whether somebody comes to count on a day: once every two cycles for each door, never on a Sunday. Pure. */
	static boolean controllo(int door, long day) {
		int on = (int) Math.floorMod(CityHash.mix(door * 7919L), (long) CONTROLLO);
		return Math.floorMod(day, CONTROLLO) == (on % 7 == 6 ? on - 1 : on);
	}

	/** Whether a shop is shut all day. */
	static boolean chiusa(int door, long day) {
		return CityCalendar.weekday(day) == 6 || CityCalendar.holiday(day) || Ricordi.chiuso(day) || controllo(door, day);
	}

	static boolean aperta(int door, long day, double hour) {
		double[] h = LotLife.ORE_ARMERIA;
		return !chiusa(door, day) && (hour >= h[0] && hour < h[1] || hour >= h[2] && hour < h[3]);
	}

	/** The pavement by the door of a shop, two steps to the side, and the way out to the street; null before its square of the map has been read. */
	static int[] fuori(Bottega b) {
		OurPlaces.Place at = luogo(b);
		CityRepository.Loaded l = CityRepository.ready(b.x, b.z);
		int[] out = at == null || l == null ? null : CityTerrain.doorSide(l.data(), l.index(), at.doorX(), at.doorZ());
		if (out == null) {
			return null;
		}
		int dx = out[0] - at.doorX(), dz = out[1] - at.doorZ();
		return new int[] {out[0] + 2 * Integer.signum(dz), out[1] - 2 * Integer.signum(dx), Largo.verso(dx, dz)};
	}

	/** Where a shop is, once its square of the map has been read; null before. */
	static OurPlaces.Place luogo(Bottega b) {
		CityRepository.Loaded l = CityRepository.ready(b.x, b.z);
		return l == null ? null : OurPlaces.all(l.data(), l.index()).stream().filter(p -> p.trade() == Trade.ARMERIA && p.name().equals(b.nome)).findFirst().orElse(null);
	}

	static int porta(OurPlaces.Place p) {
		return p.doorX() * 31 + p.doorZ();
	}

	static void register() {
		registro = new DelMondo<>("armerie_registro", Registro.CODEC, Registro.VUOTO);
		LotLife.armeriaChiusa = (door, day) -> !Parte.ARMERIE.acceso() || chiusa(door, day);
		Usi.on((p, level, pos, state) -> {
			Bottega b = qui(p);
			if (b == null || !Parte.ARMERIE.acceso()) {
				return false;
			}
			Pagine.mostra(p, "armeria:registro/" + b.id);
			return true;
		}, "registro_armeria");
		Usi.on((p, level, pos, state) -> {
			Bottega b = qui(p);
			CittadinoEntity who = b == null ? null : armiere(b);
			if (who == null) {
				p.sendOverlayMessage(Component.translatable("trapani_mafia.armi.armeria.nessuno").withStyle(ChatFormatting.GRAY));
				return true;
			}
			who.face(p, 80);
			if (Garzone.serve(p)) { // who works there does not buy: they serve
				return true;
			}
			Pagine.mostra(p, "armeria:" + b.id);
			return true;
		}, "banco_armeria");
		Usi.on((p, level, pos, state) -> {
			p.sendOverlayMessage(Component.translatable("trapani_mafia.armi.armeria.armadio").withStyle(ChatFormatting.GRAY));
			return true;
		}, "armadio_armeria");
		Pagine.register("armeria", new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				if (about.startsWith("registro/")) {
					Bottega b = di(about.substring(9));
					return b == null ? null : PaginaLuoghi.registro(b.nome, registro.di(p.level().getServer()).di(b.id, 9), p.getGameProfile().name(), Carte.giorno(p));
				}
				Bottega b = di(about);
				return b == null ? null : PaginaLuoghi.armeria(b.nome, Carte.di(p), Carte.giorno(p), box -> porta(p, box));
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				Bottega b = di(about);
				if (b != null && armiere(b) != null && action.startsWith("compra/")) {
					compra(p, b, action.substring(7));
				}
			}
		});
	}

	/** The shop a player is in, or null. */
	static Bottega qui(ServerPlayer p) {
		for (Bottega b : TUTTE) {
			if (Math.abs(p.getX() - b.x) < 160 && Math.abs(p.getZ() - b.z) < 160) {
				OurPlaces.Place at = luogo(b);
				return at != null && Math.hypot(p.getX() - at.doorX(), p.getZ() - at.doorZ()) < 32 ? b : null;
			}
		}
		return null;
	}

	/** Who is behind the counter now, or null. */
	static CittadinoEntity armiere(Bottega b) {
		UUID who = Custodi.chi("armeria/" + b.id);
		return who == null ? null : ResidentsFeature.director().entityOf(who);
	}

	/** The shop somebody works in, or null. */
	static Bottega sua(UUID who) {
		String key = Custodi.chiave(who);
		return key == null || !key.startsWith("armeria/") ? null : di(key.substring(8));
	}

	/** How many boxes of a kind somebody has in their pockets. */
	static int porta(ServerPlayer p, String box) {
		int n = 0;
		for (int k = 0; k < p.getInventory().getContainerSize(); k++) {
			ItemStack s = p.getInventory().getItem(k);
			n += s.getItem() instanceof ScatolaItem b && b.scatola().id().equals(box) ? 1 : 0;
		}
		return n;
	}

	// ------------------------------------------------------------------ selling

	/** What anybody may buy: ear muffs, the orange vest, the cleaning set. */
	static final List<String> PER_TUTTI = List.of("cuffie", "giubbino", "kit", "armadietto", "cassaforte");

	static Item cosa(String id) {
		return switch (id) {
			case "cuffie" -> BuiltInRegistries.ITEM.getValue(TrapaniIds.id("cuffie_tiro"));
			case "giubbino" -> BuiltInRegistries.ITEM.getValue(TrapaniIds.id("giubbino_alta_visibilita"));
			case "armadietto" -> BuiltInRegistries.ITEM.getValue(TrapaniIds.id(Custodia.ARMADIETTO));
			case "cassaforte" -> BuiltInRegistries.ITEM.getValue(TrapaniIds.id(Custodia.CASSAFORTE));
			default -> ArmiFeature.KIT;
		};
	}

	static long prezzo(String what) {
		Arma a = Catalogo.arma(what);
		Catalogo.Scatola b = Catalogo.scatola(what);
		return a != null ? a.prezzo() : b != null ? b.prezzo() : what.equals("caricatore_tiro") ? Catalogo.PREZZO_CARICATORE : (long) Dati.numero("armeria." + what);
	}

	private static void compra(ServerPlayer p, Bottega shop, String what) {
		long day = Carte.giorno(p);
		Documenti d = Carte.di(p);
		Arma a = Catalogo.arma(what);
		boolean box = Catalogo.scatola(what) != null, mag = what.equals("caricatore_tiro");
		if (a == null && !box && !mag && !PER_TUTTI.contains(what) || a != null && !a.inVendita()) {
			return;
		}
		Esito may = a != null ? Vendita.arma(d, a, day) : box || mag ? Vendita.scatola(d, mag ? "scatola_tiro" : what, mag ? 0 : porta(p, what), day) : Esito.SI;
		if (may != Esito.SI) {
			return;
		}
		if (!EconomyService.pay(p, prezzo(what), "trapani_mafia.ledger.armeria", shop.nome)) {
			p.sendOverlayMessage(Component.translatable("trapani_mafia.armi.licenze.soldi").withStyle(ChatFormatting.YELLOW));
			return;
		}
		ItemStack stack;
		String name = p.getGameProfile().name();
		Registro book = registro.di(p.level().getServer());
		if (a != null) {
			Documento paper = Vendita.con(d, a, day);
			int number = book.prossima();
			stack = new ItemStack(ArmiFeature.di(what));
			Carica.metti(stack, Carica.NUOVA.matricola(number));
			Documenti then = d.prende(number, what, day, shop.nome);
			Carte.salva(p, paper == Documento.NULLA_OSTA ? then.senza(Documento.NULLA_OSTA) : then);
			registro.salva(p.level().getServer(), book.scrive(new Riga(day, shop.id, what, number, 1, name, paper == null ? "" : paper.id())));
			p.sendSystemMessage(Component.translatable("trapani_mafia.armi.armeria.venduta", Component.translatable(a.key()), Carica.scritta(number)).withStyle(ChatFormatting.GRAY));
		} else if (box || mag) {
			stack = new ItemStack(mag ? ArmiFeature.CARICATORE : ArmiFeature.scatola(what));
			if (box) {
				registro.salva(p.level().getServer(), book.scrive(new Riga(day, shop.id, what, 0, Catalogo.scatola(what).colpi(), name, "")));
			}
		} else {
			stack = new ItemStack(cosa(what));
		}
		InMano.rende(p, stack);
		p.level().playSound(null, p.blockPosition(), a != null ? ArmiSuoni.SCATTI : ArmiSuoni.FOGLIO, SoundSource.PLAYERS, 0.7f, 1);
		CittadinoEntity who = armiere(shop);
		if (who != null) {
			who.gesture(Gesto.PORGE);
		}
	}

	// ------------------------------------------------------------------ every second

	static void tick(ServerLevel city, long day, double hour) {
		if (!Parte.ARMERIE.acceso()) {
			return;
		}
		for (Bottega b : TUTTE) {
			if (city.players().stream().noneMatch(p -> Math.hypot(p.getX() - b.x, p.getZ() - b.z) < VICINO + 60)) {
				continue;
			}
			OurPlaces.Place at = luogo(b);
			if (at == null || !aperta(porta(at), day, hour)) {
				continue;
			}
			Premises.Place in = Premises.at(at.doorX(), at.doorZ(), Util.backgroundExecutor());
			if (in == null || in.posts().isEmpty()) {
				continue;
			}
			Premises.Spot s = in.posts().getFirst();
			Custodi.tiene(city, "armeria/" + b.id, 4_000, r -> Custodi.ADULTI.test(r) && r.identity().age() >= 40 && r.identity().age() <= 68, s.x(), s.y(), s.z(), s.way(), Abito.ARMIERE, null, null, Gesto.ASCIUGA);
		}
	}

	/** Once a day, in the morning: whoever has bought in a shop is told that it is shut for the day. */
	static void avvisa(ServerPlayer p, long day) {
		for (Bottega b : TUTTE) {
			OurPlaces.Place at = luogo(b);
			if (at != null && controllo(porta(at), day) && registro.di(p.level().getServer()).righe().stream().anyMatch(r -> r.bottega().equals(b.id) && r.chi().equals(p.getGameProfile().name()))) {
				PhoneService.notify(p, Component.literal(b.nome), "armeria", Component.translatable("trapani_mafia.armi.armeria.controllo"));
			}
		}
	}

	/** The nearest to a player, for who asks the way. */
	static Bottega vicina(ServerPlayer p) {
		return vicina(p.getX(), p.getZ());
	}

	private static Bottega vicina(double x, double z) {
		return TUTTE.stream().min(java.util.Comparator.comparingDouble(b -> Math.hypot(b.x - x, b.z - z))).orElse(null);
	}

	/** Somebody leaves what they have inherited with the nearest of them: it is written in the register. */
	static void deposita(double x, double z, int number, String what, String whose, long day, net.minecraft.server.MinecraftServer server) {
		Bottega b = vicina(x, z);
		if (b != null) {
			registro.salva(server, registro.di(server).scrive(new Riga(day, b.id, what, number, 1, whose, "")));
		}
	}
}
