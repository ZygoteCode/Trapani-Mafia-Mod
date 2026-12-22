package it.trapanimafia.realestate.compra;

import com.mojang.serialization.Codec;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.DelMondo;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.economy.Money;
import it.trapanimafia.personaggi.Accessorio;
import it.trapanimafia.personaggi.CitizenAccessories;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.realestate.RealEstateService;
import it.trapanimafia.realestate.compra.Acquisto.Casa;
import it.trapanimafia.realestate.compra.Acquisto.Fase;
import it.trapanimafia.realestate.compra.Immobile.Difetto;
import it.trapanimafia.realestate.compra.Immobile.Documento;
import it.trapanimafia.realestate.compra.Immobile.Raggiro;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Abito;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.Paesani;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import it.trapanimafia.world.city.CityFeatures.Poi;
import it.trapanimafia.world.guide.Luoghi;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Who is buying which home (phase 21): the money, the messages, the agent before the door and the notary at the bank. The rules are in {@link Acquisto}. Server thread. */
public final class Acquisti {
	private static final String K = PaginaAcquisto.K;
	private static final DelMondo<Map<String, Acquisto>> APERTI = new DelMondo<>("acquisti_casa", Codec.unboundedMap(Codec.STRING, Acquisto.CODEC), Map.of());
	/** How near one has to be to who shows the home, and to the notary. */
	private static final double VICINO = 9, VICINO_NOTAIO = 20, DA_LONTANO = 72;
	/** Who stands before a door or at the bank: the key of the place, the resident. */
	private static final Map<String, UUID> IN_SERVIZIO = new HashMap<>();

	private Acquisti() {
	}

	public static void register() {
		Vendesi.register();
		ServerLifecycleEvents.SERVER_STOPPED.register(s -> IN_SERVIZIO.clear());
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % 40 == 17) {
				passa(server);
			}
		});
	}

	static double ora(MinecraftServer server) {
		long clock = server.overworld().getOverworldClockTime();
		return CityCalendar.day(clock) * 24 + CityCalendar.hour(clock);
	}

	public static Acquisto di(ServerPlayer p) {
		return APERTI.di(p.level().getServer()).get(p.getUUID().toString());
	}

	private static void salva(MinecraftServer server, String who, Acquisto a) {
		Map<String, Acquisto> all = new HashMap<>(APERTI.di(server));
		if (a == null) {
			all.remove(who);
		} else {
			all.put(who, a);
		}
		APERTI.salva(server, Map.copyOf(all));
	}

	private static void dice(ServerPlayer p, ChatFormatting colour, String key, Object... args) {
		p.sendSystemMessage(Component.translatable(K + key, args).withStyle(colour));
	}

	private static void scrive(ServerPlayer p, Acquisto a, String key, Object... args) {
		String agency = a.immobile().agenzia();
		PhoneService.notify(p, agency.isEmpty() ? Component.translatable(K + "venditore") : Component.literal(agency), "casa_in_vendita", Component.translatable(K + key, args));
	}

	/** What the phone shows: the sheet of the home one is thinking of, or nothing. */
	public static Pagina pagina(ServerPlayer p) {
		Acquisto a = di(p);
		return a == null ? Pagina.VUOTA : PaginaAcquisto.di(a, ora(p.level().getServer()), prima(p));
	}

	private static boolean prima(ServerPlayer p) {
		return RealEstateService.holdings(p.level().getServer(), p.getUUID()).stream().noneMatch(e -> RealEstateService.posseduta(e.getValue()));
	}

	/** Opens the sheet of a home on offer. With a deposit paid for another one, that comes first. */
	public static void scheda(ServerPlayer p, String key) {
		MinecraftServer server = p.level().getServer();
		Acquisto now = di(p);
		if (now != null && (now.caparra() > 0 || now.casa().key().equals(key))) {
			return;
		}
		RealEstateService.Offer o = RealEstateService.offers(p).stream().filter(q -> q.key().equals(key)).findFirst().orElse(null);
		if (o == null) {
			dice(p, ChatFormatting.RED, "sparita");
			return;
		}
		Poi bank = Luoghi.vicini(o.x(), o.z(), 6_000, k -> k == PoiKind.BANK).stream().findFirst().orElseGet(() -> Luoghi.vicini(o.x(), o.z(), 9_000, k -> k == PoiKind.TOWNHALL).stream().findFirst().orElse(null));
		int[] sign = bank == null ? new int[] {o.x(), o.z()} : Luoghi.davanti(bank, o.x(), o.z());
		salva(server, p.getUUID().toString(), Acquisto.nuovo(new Casa(key, o.label(), o.areaM2(), o.priceCents(), o.levels(), o.historic(), (long) Math.floor(ora(server) / 24), o.x(), o.z(), sign[0], sign[1])));
	}

	/** A button of the sheet. */
	public static void tasto(ServerPlayer p, String action) {
		MinecraftServer server = p.level().getServer();
		Acquisto a = di(p);
		if (a == null) {
			return;
		}
		double now = ora(server);
		String who = p.getUUID().toString();
		String[] w = action.split(":");
		switch (w[0]) {
			case "visita" -> {
				Acquisto b = a.visita() > 0 || a.vista() ? a : a.prenota(now);
				if (b == null) {
					scrive(p, a, "sms.niente_visita");
				} else if (b != a) {
					salva(server, who, b);
					scrive(p, b, "sms.appuntamento", PaginaAcquisto.quando(b.visita()), a.casa().label());
				}
			}
			case "carta" -> {
				Documento paper = w.length > 1 ? List.of(Documento.values()).stream().filter(d -> d.name().equals(w[1])).findFirst().orElse(null) : null;
				if (paper != null && !a.carte().containsKey(paper.name()) && paga(p, paper.costo, "trapani_mafia.ledger.casa_carte", a)) {
					salva(server, who, a.chiede(paper, now));
				}
			}
			case "offri" -> {
				int pct = w.length > 1 && w[1].matches("\\d{2,3}") ? Math.clamp(Integer.parseInt(w[1]), 50, 100) : 100;
				if (occupato(p, a) || a.smascherato(now)) {
					return;
				}
				if (a.fase() == Fase.CERCA || a.fase() == Fase.RILANCIO && a.offerte() < 3) {
					salva(server, who, a.offre(PaginaAcquisto.offerta(a.immobile(), pct), now));
				}
			}
			case "accetta" -> salva(server, who, a.accetta(now));
			case "firma", "firma_trascritto" -> {
				boolean entered = w[0].equals("firma_trascritto");
				if (a.fase() == Fase.ACCORDO && !a.smascherato(now) && !occupato(p, a) && paga(p, a.firma(entered), "trapani_mafia.ledger.casa_caparra", a)) {
					salva(server, who, a.preliminare(entered, now));
					suona(p, SoundEvents.BOOK_PAGE_TURN.value());
					dice(p, ChatFormatting.GREEN, "msg.preliminare", a.casa().label());
				}
			}
			case "mutuo" -> {
				if (a.fase() == Fase.PRELIMINARE && a.perizia() == 0) {
					salva(server, who, a.chiedePerizia(now));
					PhoneService.notify(p, Component.literal("Banca del Mediterraneo"), "banca", Component.translatable(K + "sms.perizia", a.casa().label()));
				}
			}
			case "rogito", "rogito_mutuo" -> rogito(p, a, w[0].equals("rogito_mutuo"), now);
			case "segnala" -> {
				if (a.smascherato(now) && a.caparra() == 0) {
					salva(server, who, null);
					dice(p, ChatFormatting.GREEN, "msg.segnalato");
				}
			}
			case "denuncia" -> {
				if (a.fase() == Fase.RAGGIRATO) {
					salva(server, who, a.denuncia(now));
					dice(p, ChatFormatting.YELLOW, "msg.denunciato");
				}
			}
			case "lascia" -> {
				if (a.fase() == Fase.DENUNCIATO) {
					return;
				}
				salva(server, who, null);
				if (a.caparra() > 0) {
					dice(p, ChatFormatting.GOLD, "msg.rinuncia", Money.format(a.caparra()));
				}
			}
			default -> {
			}
		}
	}

	/** Whether somebody else has taken the home meanwhile. */
	private static boolean occupato(ServerPlayer p, Acquisto a) {
		if (RealEstateService.libera(p.level().getServer(), a.casa().key())) {
			return false;
		}
		dice(p, ChatFormatting.RED, "sparita");
		return true;
	}

	private static boolean paga(ServerPlayer p, long cents, String ledger, Acquisto a) {
		if (EconomyService.pay(p, cents, ledger, a.casa().label())) {
			return true;
		}
		p.sendSystemMessage(Component.translatable("trapani_mafia.home.no_money", Money.format(cents)).withStyle(ChatFormatting.RED));
		return false;
	}

	private static void suona(ServerPlayer p, net.minecraft.sounds.SoundEvent sound) {
		p.level().playSound(null, p.blockPosition(), sound, SoundSource.PLAYERS, 0.9f, 0.9f);
	}

	/** Gives the deposit back and closes: the deed cannot be signed, and it is not the fault of who buys. */
	private static void sciolto(ServerPlayer p, Acquisto a, String why) {
		salva(p.level().getServer(), p.getUUID().toString(), null);
		EconomyService.earn(p, a.caparra(), true, "trapani_mafia.ledger.casa_caparra_resa", a.casa().label());
		dice(p, ChatFormatting.RED, why, Money.format(a.caparra()));
	}

	private static void rogito(ServerPlayer p, Acquisto a, boolean mortgage, double now) {
		MinecraftServer server = p.level().getServer();
		Casa c = a.casa();
		if (a.fase() != Fase.PRELIMINARE || mortgage && (!a.periziata(now) || !a.finanziabile())) {
			return;
		}
		long day = (long) Math.floor(now / 24);
		if (p.level().dimension() != TrapaniWorld.LEVEL || Math.hypot(p.getX() - c.bancaX(), p.getZ() - c.bancaZ()) > VICINO_NOTAIO) {
			dice(p, ChatFormatting.GRAY, "msg.dal_notaio", c.bancaX(), c.bancaZ());
			return;
		}
		if (!Acquisto.notaio(day, now - day * 24)) {
			dice(p, ChatFormatting.GRAY, "msg.notaio_chiuso");
			return;
		}
		Immobile h = a.immobile();
		if (!RealEstateService.libera(server, c.key())) {
			sciolto(p, a, "msg.presa");
			return;
		}
		// the notary looks once more: what cannot be put right is not sold, and who is not the owner does not sell
		if (h.difetti().contains(Difetto.SOPRAELEVAZIONE)) {
			sciolto(p, a, "msg.notaio_rifiuta");
			return;
		}
		if (h.raggiro() != Raggiro.NESSUNO && !(h.raggiro() == Raggiro.DOPPIA_VENDITA && a.trascritto())) {
			sciolto(p, a, "msg.notaio_ferma");
			return;
		}
		if (RealEstateService.haCasa(server, p.getUUID())) {
			p.sendSystemMessage(Component.translatable("trapani_mafia.home.already").withStyle(ChatFormatting.RED));
			return;
		}
		if (!paga(p, a.saldo(mortgage, prima(p)), "trapani_mafia.ledger.home_purchase", a)) {
			return;
		}
		RealEstateService.compra(p, c.key(), c.label(), c.x(), c.z(), a.prezzo(), mortgage ? a.mutuo() : null);
		salva(server, p.getUUID().toString(), null);
		suona(p, SoundEvents.NOTE_BLOCK_CHIME.value());
		if (h.difetti().contains(Difetto.IPOTECA)) {
			dice(p, ChatFormatting.GRAY, "msg.ipoteca_estinta");
		}
		if (h.difetti().contains(Difetto.VERANDA)) {
			dice(p, ChatFormatting.GRAY, "msg.veranda_sanata", Money.format(h.sanatoria()));
		}
		dice(p, ChatFormatting.GREEN, "msg.rogito", c.label());
		scrive(p, a, "sms.auguri", c.label());
	}

	// ------------------------------------------------------------------ the time goes by

	private static void passa(MinecraftServer server) {
		double now = ora(server);
		Set<String> places = new HashSet<>();
		ServerLevel city = TrapaniWorld.level(server);
		for (Map.Entry<String, Acquisto> e : APERTI.di(server).entrySet()) {
			ServerPlayer p = server.getPlayerList().getPlayer(UUID.fromString(e.getKey()));
			if (p == null) {
				continue; // nothing happens to who is not there, but the days
			}
			Acquisto a = e.getValue(), b = passo(p, a, now);
			if (b != a) {
				salva(server, e.getKey(), b);
			}
			if (b == null || city == null) {
				continue;
			}
			Casa c = b.casa();
			if (b.attende(now)) {
				places.add("visita/" + e.getKey());
				CittadinoEntity agent = tiene(city, "visita/" + e.getKey(), c.x(), c.z(), Abito.ABITO_SCURO, Accessorio.FASCICOLO);
				if (agent != null && p.level() == city && p.distanceTo(agent) < VICINO) {
					visita(p, b, agent);
				}
			}
			long day = (long) Math.floor(now / 24);
			if (b.fase() == Fase.PRELIMINARE && Acquisto.notaio(day, now - day * 24)) {
				String key = "notaio/" + c.bancaX() + "/" + c.bancaZ();
				places.add(key);
				tiene(city, key, c.bancaX(), c.bancaZ(), Abito.AVVOCATO, Accessorio.BORSA_AVVOCATO);
			}
		}
		for (Iterator<Map.Entry<String, UUID>> i = IN_SERVIZIO.entrySet().iterator(); i.hasNext(); ) {
			Map.Entry<String, UUID> e = i.next();
			if (!places.contains(e.getKey())) {
				CittadinoEntity gone = ResidentsFeature.director().entityOf(e.getValue());
				if (gone != null) {
					gone.pinnedUntil = Long.MIN_VALUE;
					CitizenAccessories.release(gone);
				}
				i.remove();
			}
		}
	}

	private static Acquisto passo(ServerPlayer p, Acquisto a, double now) {
		if (a.visita() > 0 && !a.vista() && now >= a.visita() + Acquisto.ASPETTA) {
			scrive(p, a, "sms.saltata");
			a = a.saltata();
		}
		Acquisto b = a.risponde(now);
		if (b != a) {
			switch (b.fase()) {
				case ACCORDO -> scrive(p, b, "sms.accetta", Money.format(b.prezzo()));
				case RILANCIO -> scrive(p, b, "sms.rilancia", Money.format(b.prezzo()));
				default -> scrive(p, b, "sms.rifiuta");
			}
			return b;
		}
		if (a.fase() == Fase.ACCORDO && now >= a.limite()) {
			scrive(p, a, "sms.accordo_scaduto");
			return null;
		}
		if (a.scoperto(now)) {
			dice(p, ChatFormatting.RED, "msg.raggirato");
			return a.raggirato();
		}
		if (a.fase() == Fase.PRELIMINARE && now >= a.limite()) {
			scrive(p, a, "sms.rogito_scaduto", Money.format(a.caparra()));
			return null;
		}
		if (a.fase() == Fase.DENUNCIATO && now >= a.denuncia()) {
			long back = a.recupero();
			if (back > 0) {
				EconomyService.earn(p, back, true, "trapani_mafia.ledger.casa_recupero", a.casa().label());
				dice(p, ChatFormatting.GREEN, "msg.recuperato", Money.format(back));
			} else {
				dice(p, ChatFormatting.GOLD, "msg.non_recuperato");
			}
			return null;
		}
		return a;
	}

	private static void visita(ServerPlayer p, Acquisto a, CittadinoEntity agent) {
		salva(p.level().getServer(), p.getUUID().toString(), a.visitata());
		agent.gesture(Gesto.STRETTA_DI_MANO);
		suona(p, SoundEvents.WOODEN_DOOR_OPEN);
		List<Difetto> seen = a.immobile().visibili();
		dice(p, ChatFormatting.YELLOW, "msg.visita", a.casa().label());
		for (Difetto d : seen) {
			dice(p, ChatFormatting.GOLD, "difetto." + d.name().toLowerCase(java.util.Locale.ROOT));
		}
		dice(p, ChatFormatting.GRAY, seen.isEmpty() ? "vista.niente" : "msg.visita_sconto");
	}

	/** Keeps somebody of the neighbourhood at a place while a player is near, dressed for the job. */
	private static CittadinoEntity tiene(ServerLevel city, String key, int x, int z, Abito dress, Accessorio hand) {
		if (city.players().stream().noneMatch(p -> Math.hypot(p.getX() - x, p.getZ() - z) < DA_LONTANO) || city.getChunkSource().getChunkNow(x >> 4, z >> 4) == null) {
			return null;
		}
		UUID who = IN_SERVIZIO.get(key);
		CittadinoEntity e = who == null ? null : ResidentsFeature.director().entityOf(who);
		if (e == null) {
			for (Resident r : Paesani.neighbours(x, z, 1_500, r -> r.faction.isEmpty() && !r.profession().lawEnforcement() && r.identity().age() >= 28 && r.identity().age() <= 64
					&& ResidentsFeature.director().entityOf(r.id()) == null, 6)) {
				e = ResidentsFeature.director().materializeAt(city, r, new BlockPos(x, CityTerrain.standY(x, z), z), 400);
				if (e != null) {
					IN_SERVIZIO.put(key, r.id());
					break;
				}
			}
		}
		if (e != null) {
			e.pinnedUntil = Math.max(e.pinnedUntil, city.getGameTime() + 200);
			e.setTarget(x, z, Activity.WORK, 2);
			CitizenAccessories.part(e, dress, null, hand, null, null);
		}
		return e;
	}
}
