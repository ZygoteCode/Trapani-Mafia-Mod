package it.trapanimafia.realestate.uso;

import com.mojang.serialization.Codec;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.DelMondo;
import it.trapanimafia.core.Riparo;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.economy.Money;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.personaggi.Accessorio;
import it.trapanimafia.realestate.InServizio;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.PropertyRegistry.Ownership;
import it.trapanimafia.realestate.RealEstateService;
import it.trapanimafia.realestate.abitare.Abitare;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.residents.model.Abito;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.Paesani;
import it.trapanimafia.world.TrapaniWorld;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** The homes the players let and sell (phase 21): the money, the letters, the buttons. The rules are in {@link Locazione}, {@link CasaVacanze} and {@link InVendita}. Server thread. */
public final class UsoCase {
	private static final String K = PaginaUso.K;
	private static final DelMondo<Map<String, Uso>> USI = new DelMondo<>("usi_case", Codec.unboundedMap(Codec.STRING, Uso.CODEC), Map.of());
	/** The contract a player is choosing a tenant for. */
	private static final Map<UUID, Contratto> SCEGLIE = new ConcurrentHashMap<>();

	private UsoCase() {
	}

	public static void register() {
		net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STARTED.register(s -> RealEstateService.mercato = (x, z) -> Mercato.indice(x, z, CityCalendar.day(s.overworld().getOverworldClockTime())));
		net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STOPPED.register(s -> {
			RealEstateService.mercato = (x, z) -> 1;
			SCEGLIE.clear();
		});
		Pagine.register("uso", new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				return UsoCase.pagina(p, about);
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				UsoCase.tasto(p, about, action);
			}
		});
		Riparo.server(server -> {
			if (server.getTickCount() % 100 == 41) {
				passa(server);
			}
		});
	}

	public static Uso di(MinecraftServer server, String key) {
		return USI.di(server).getOrDefault(key, Uso.NIENTE);
	}

	private static void salva(MinecraftServer server, String key, Uso u) {
		Map<String, Uso> all = new HashMap<>(USI.di(server));
		if (u.niente()) {
			all.remove(key);
		} else {
			all.put(key, u);
		}
		USI.salva(server, Map.copyOf(all));
	}

	/** Forgets a home that is of the player no more. */
	public static void lascia(MinecraftServer server, String key) {
		salva(server, key, Uso.NIENTE);
	}

	private static Ownership mia(ServerPlayer p, String key) {
		Ownership o = RealEstateService.proprieta(p.level().getServer(), key);
		return o != null && o.ownedBy(p.getUUID()) && RealEstateService.posseduta(o) ? o : null;
	}

	private static List<Inquilino> candidati(String key, Ownership o, Contratto how, long day) {
		List<String> names = new ArrayList<>();
		for (Resident r : Paesani.neighbours(o.x(), o.z(), 2_500, r -> r.identity().age() >= 20 && r.identity().age() <= 75 && Math.floorMod(r.id().getLeastSignificantBits() + Math.floorDiv(day, 3L) + how.ordinal(), 40L) == 0, 3)) {
			names.add(r.identity().firstName() + " " + r.identity().lastName());
		}
		return Inquilino.candidati(key, how, day, names);
	}

	private static Pagina pagina(ServerPlayer p, String key) {
		Ownership o = mia(p, key);
		if (o == null) {
			return null;
		}
		MinecraftServer server = p.level().getServer();
		long day = CityCalendar.day(server.overworld().getOverworldClockTime());
		Contratto how = SCEGLIE.get(p.getUUID());
		return PaginaUso.di(new PaginaUso.Dati(o.label(), day, RealEstateService.canone(key, o), RealEstateService.valore(server, key, o), Mercato.tendenza(o.x(), o.z(), day), di(server, key), how, how == null ? List.of() : candidati(key, o, how, day)));
	}

	private static void dice(ServerPlayer p, ChatFormatting colour, String key, Object... args) {
		p.sendSystemMessage(Component.translatable(K + key, args).withStyle(colour));
	}

	private static boolean paga(ServerPlayer p, long cents, String label) {
		if (cents <= 0 || EconomyService.pay(p, cents, "trapani_mafia.ledger.casa_pratiche", label)) {
			return true;
		}
		p.sendSystemMessage(Component.translatable("trapani_mafia.home.no_money", Money.format(cents)).withStyle(ChatFormatting.RED));
		return false;
	}

	private static Contratto contratto(String name) {
		for (Contratto c : Contratto.values()) {
			if (c.name().equals(name)) {
				return c;
			}
		}
		return null;
	}

	private static int numero(String s, int[] among, int otherwise) {
		for (int k : among) {
			if (String.valueOf(k).equals(s)) {
				return k;
			}
		}
		return otherwise;
	}

	private static void tasto(ServerPlayer p, String key, String action) {
		Ownership o = mia(p, key);
		if (o == null) {
			return;
		}
		MinecraftServer server = p.level().getServer();
		long day = CityCalendar.day(server.overworld().getOverworldClockTime());
		Uso u = di(server, key);
		Locazione l = u.affitto();
		CasaVacanze c = u.vacanze();
		String[] w = action.split(":");
		String a = w.length > 1 ? w[1] : "", b = w.length > 2 ? w[2] : "";
		switch (w[0]) {
			case "torna" -> {
				SCEGLIE.remove(p.getUUID());
				Pagine.apri(p, "casa:" + key);
			}
			case "contratto" -> {
				Contratto how = contratto(a);
				if (how == null) {
					SCEGLIE.remove(p.getUUID());
				} else if (!u.data()) {
					SCEGLIE.put(p.getUUID(), how);
				}
			}
			case "scegli" -> {
				Contratto how = contratto(a);
				int n = b.matches("[0-2]") ? Integer.parseInt(b) : -1;
				if (how == null || n < 0 || u.data()) {
					return;
				}
				Inquilino who = candidati(key, o, how, day).get(n);
				l = Locazione.nuova(how, who, how.chiede(RealEstateService.canone(key, o)), day);
				u = u.con(l);
				SCEGLIE.remove(p.getUUID());
				EconomyService.earn(p, l.deposito(), true, "trapani_mafia.ledger.casa_deposito", o.label());
				dice(p, ChatFormatting.GREEN, "msg.affittata", who.nome(), Money.format(l.deposito()));
			}
			case "registra" -> {
				if (l != null && !l.registrato()) {
					u = u.con(l.registra());
					dice(p, ChatFormatting.GREEN, "msg.registrato");
				}
			}
			case "accordo" -> {
				if (l != null && l.arretrati() >= 2 && l.piano() == 0) {
					u = u.con(l.accordo());
					dice(p, ChatFormatting.GREEN, "msg.accordo", l.chi().nome());
				}
			}
			case "fondo" -> {
				if (l != null && l.fondo()) {
					EconomyService.earn(p, l.fondoPaga(), true, "trapani_mafia.ledger.casa_fondo", o.label());
					u = u.con(l.dalFondo());
					dice(p, ChatFormatting.GREEN, "msg.fondo", l.chi().nome(), Money.format(l.fondoPaga()));
				}
			}
			case "diffida" -> {
				if (l != null && l.puoDiffidare() && paga(p, Locazione.COSTO_DIFFIDA, o.label())) {
					u = u.con(l.diffida(day));
				}
			}
			case "convalida" -> {
				if (l != null && l.puoConvalidare(day) && paga(p, Locazione.COSTO_CONVALIDA, o.label())) {
					u = u.con(l.convalida(day));
				}
			}
			case "vacanze", "vacanze_senza" -> {
				boolean code = w[0].equals("vacanze");
				if (!u.data() && (!code || paga(p, CasaVacanze.COSTO_SICUREZZA, o.label()))) {
					u = u.con(CasaVacanze.nuova(code, day));
					it.trapanimafia.realestate.palazzo.Palazzi.voce(server, key, it.trapanimafia.realestate.palazzo.Voci.Fatto.VACANZE);
				}
			}
			case "in_regola" -> {
				if (c != null && c.cinDal() < 0 && paga(p, CasaVacanze.COSTO_SICUREZZA, o.label())) {
					u = u.con(c.inRegola(day));
				}
			}
			case "prezzo" -> {
				if (c != null) {
					u = u.con(c.costa(numero(a, CasaVacanze.PREZZI, c.prezzo())));
				}
			}
			case "chiudi" -> {
				if (c != null) {
					u = u.con((CasaVacanze) null);
				}
			}
			case "vendi" -> {
				int pct = numero(b, InVendita.PREZZI, 100);
				if (u.vendita() == null) {
					u = u.con(InVendita.nuova(a.equals("1"), pct, day));
				}
			}
			case "ritira" -> u = u.con((InVendita) null);
			case "rifiuta" -> u = u.vendita() == null ? u : u.con(u.vendita().rifiuta());
			case "accetta" -> {
				InVendita v = u.vendita();
				if (v == null || v.offerta() <= 0 || day >= v.scade()) {
					return;
				}
				if (u.data()) { // with somebody in it one waits, or comes to terms first
					dice(p, ChatFormatting.GOLD, "occupata");
					return;
				}
				if (RealEstateService.vende(p, key, v.netto(v.offerta()))) {
					lascia(server, key);
				}
				return;
			}
			default -> {
			}
		}
		salva(server, key, u);
	}

	private static void passa(MinecraftServer server) {
		long clock = server.overworld().getOverworldClockTime(), day = CityCalendar.day(clock);
		if (CityCalendar.hour(clock) < 7) {
			return;
		}
		ospiti(server, day, CityCalendar.hour(clock));
		for (Map.Entry<String, Uso> e : USI.di(server).entrySet()) {
			String key = e.getKey();
			Ownership o = RealEstateService.proprieta(server, key);
			if (o == null || !RealEstateService.posseduta(o)) {
				lascia(server, key);
				continue;
			}
			ServerPlayer p = server.getPlayerList().getPlayer(UUID.fromString(o.owner()));
			if (p == null) {
				continue;
			}
			Uso u = e.getValue();
			List<Locazione.Fatto> facts = new ArrayList<>();
			if (u.affitto() != null && u.affitto().ultimo() < day) {
				var step = u.affitto().fino(key, day);
				facts.addAll(step.fatti());
				u = u.con(step.locazione());
			}
			if (u.vacanze() != null && u.vacanze().ultimo() < day) {
				var step = u.vacanze().fino(key, day, RealEstateService.canone(key, o), Abitare.metri(server, key), Abitare.guasti(server, key));
				facts.addAll(step.fatti());
				u = u.con(step.casa());
			}
			if (u.vendita() != null && u.vendita().ultimo() < day) {
				var step = u.vendita().fino(key, day, RealEstateService.valore(server, key, o));
				facts.addAll(step.fatti());
				u = u.con(step.vendita());
			}
			if (u != e.getValue()) {
				salva(server, key, u);
				racconta(p, o, facts);
			}
		}
	}

	/** The guests of the holiday homes who come and go with their cases, in the afternoon. */
	private static void ospiti(MinecraftServer server, long day, double hour) {
		ServerLevel city = TrapaniWorld.level(server);
		if (city == null || hour < 15 || hour >= 19) {
			return;
		}
		USI.di(server).forEach((key, u) -> {
			Ownership o = u.vacanze() == null || !u.vacanze().occupata(day) ? null : RealEstateService.proprieta(server, key);
			for (int k = 0; o != null && k < Math.min(2, u.vacanze().ospiti()); k++) {
				InServizio.tiene(city, "ospiti/" + key + "/" + k, o.x() + k, o.z() + 1 - k, Abito.TURISTA, k == 0 ? Accessorio.TROLLEY : Accessorio.MACCHINA_FOTOGRAFICA);
			}
		});
	}

	private static void racconta(ServerPlayer p, Ownership o, List<Locazione.Fatto> facts) {
		int told = 0;
		for (Locazione.Fatto f : facts) {
			if (f.soldi() > 0) {
				EconomyService.earn(p, f.soldi(), true, "trapani_mafia.ledger.casa_affitti", o.label());
			} else if (f.soldi() < 0) {
				EconomyService.owe(p, -f.soldi(), f.che().startsWith("multa") ? "trapani_mafia.ledger.casa_multa" : "trapani_mafia.ledger.casa_deposito", o.label()); // a deposit goes back to whom it belongs, also when it has been spent
			}
			if (told++ >= 6) {
				continue;
			}
			List<Object> pieces = new ArrayList<>(f.pezzi());
			switch (f.che()) {
				case "notti" -> pieces.set(1, Money.format((Long) pieces.get(1)));
				case "offerta" -> pieces.set(0, Money.format((Long) pieces.get(0)));
				default -> {
				}
			}
			if (f.soldi() != 0) {
				pieces.add(Money.format(Math.abs(f.soldi())));
			}
			if (f.che().startsWith("recensione.")) {
				PhoneService.notify(p, Component.translatable(K + "ospite"), "ospite", Component.translatable(K + "sms." + f.che() + "." + f.pezzi().getFirst()));
				continue;
			}
			PhoneService.notify(p, Component.literal(o.label()), "casa_affittata", Component.translatable(K + "sms." + f.che(), pieces.toArray()));
		}
	}
}
