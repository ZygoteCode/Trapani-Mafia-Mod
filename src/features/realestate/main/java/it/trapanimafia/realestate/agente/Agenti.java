package it.trapanimafia.realestate.agente;

import com.mojang.serialization.Codec;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.DelMondo;
import it.trapanimafia.core.Riparo;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.economy.Money;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.realestate.InServizio;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.RealEstateService;
import it.trapanimafia.realestate.compra.Acquisto;
import it.trapanimafia.realestate.compra.Acquisto.Casa;
import it.trapanimafia.realestate.compra.Immobile;
import it.trapanimafia.realestate.compra.Immobile.Raggiro;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.world.TrapaniWorld;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** The players who sell homes for others (phase 21): the lessons, the homes to look at, the clients before the door, the share. The rules are in {@link Agente} and {@link Incarico}. Server thread. */
public final class Agenti {
	private static final String K = PaginaAgente.K;
	private static final DelMondo<Map<String, Agente>> AGENTI = new DelMondo<>("agenti_immobiliari", Codec.unboundedMap(Codec.STRING, Agente.CODEC), Map.of());
	private static final double VICINO = 9;

	private Agenti() {
	}

	public static void register() {
		Pagine.register("agente", new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				Agente a = di(p);
				return PaginaAgente.di(a, p.getUUID().toString(), ora(p.level().getServer()), a != null && a.stadio() == Agente.Stadio.ABILITATO && a.incarico() == null ? offerte(p, a).stream().<Component>map(c -> Component.literal(c.label())).toList() : List.of());
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				Agenti.tasto(p, action);
			}
		});
		Riparo.server(server -> {
			if (server.getTickCount() % 40 == 7) {
				passa(server);
			}
		});
	}

	private static double ora(MinecraftServer server) {
		long clock = server.overworld().getOverworldClockTime();
		return CityCalendar.day(clock) * 24 + CityCalendar.hour(clock);
	}

	static Agente di(ServerPlayer p) {
		return AGENTI.di(p.level().getServer()).get(p.getUUID().toString());
	}

	private static void salva(MinecraftServer server, String who, Agente a) {
		Map<String, Agente> all = new HashMap<>(AGENTI.di(server));
		all.put(who, a);
		AGENTI.salva(server, Map.copyOf(all));
	}

	private static void dice(ServerPlayer p, ChatFormatting colour, String key, Object... args) {
		p.sendSystemMessage(Component.translatable(K + key, args).withStyle(colour));
	}

	/** The homes an agent has sold, and when: the registry does not know who has bought them. */
	private static final it.trapanimafia.core.Oggi VENDUTE = new it.trapanimafia.core.Oggi("casa_venduta");

	/** The homes whose owners would give them to an agent, near where one is: honest ones; who is thought ill of is offered one, the others up to three. */
	private static List<Casa> offerte(ServerPlayer p, Agente a) {
		long day = (long) Math.floor(ora(p.level().getServer()) / 24);
		List<Casa> out = new ArrayList<>();
		for (RealEstateService.Offer o : RealEstateService.offers(p)) {
			Immobile h = Immobile.di(o.key(), o.areaM2(), o.priceCents(), o.levels(), o.historic(), day);
			if (VENDUTE.getOrDefault(o.key(), -999) + 28 > day) {
				continue; // sold not long ago: whoever has bought it lives there
			}
			if (h.raggiro() == Raggiro.NESSUNO && !h.difetti().contains(Immobile.Difetto.SOPRAELEVAZIONE) && out.size() < (a.stima() < 30 ? 1 : a.stima() < 60 ? 2 : 3)) {
				out.add(new Casa(o.key(), o.label(), o.areaM2(), o.priceCents(), o.levels(), o.historic(), day, o.x(), o.z(), o.x(), o.z()));
			}
		}
		return out;
	}

	private static int numero(String s) {
		return s.matches("\\d") ? Integer.parseInt(s) : -1;
	}

	private static void tasto(ServerPlayer p, String action) {
		MinecraftServer server = p.level().getServer();
		Agente a = di(p);
		String who = p.getUUID().toString();
		double now = ora(server);
		long day = (long) Math.floor(now / 24);
		String[] w = action.split(":");
		int n = w.length > 1 ? numero(w[1]) : -1;
		if (a == null) {
			if (w[0].equals("iscriviti") && paga(p, Esame.CORSO)) {
				salva(server, who, Agente.ISCRITTO);
				dice(p, ChatFormatting.GREEN, "msg.iscritto");
			}
			return;
		}
		Incarico k = a.incarico();
		switch (w[0]) {
			case "risposta" -> {
				if (n < 1 || n > Esame.RISPOSTE) {
					return;
				}
				if (a.lezione(day)) {
					int q = Esame.lezione(who, a.lezioni());
					boolean right = Esame.giusta(q, n);
					dice(p, right ? ChatFormatting.GREEN : ChatFormatting.GOLD, right ? "msg.giusta" : "msg.sbagliata", Component.translatable(K + "spiega." + (q + 1)));
					a = a.impara(day);
				} else if (a.stadio() == Agente.Stadio.ESAME && a.esame() != 0) {
					a = a.risponde(Esame.giusta(Esame.domanda(who, a.esame(), a.risposte()), n), day);
					if (a.stadio() == Agente.Stadio.ABILITATO) {
						dice(p, ChatFormatting.GREEN, "msg.promosso", a.giuste(), Esame.DOMANDE);
						p.level().playSound(null, p.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.8f, 1);
					} else if (a.esame() == 0) {
						dice(p, ChatFormatting.RED, "msg.bocciato", a.giuste(), Esame.DOMANDE);
					}
				}
			}
			case "esame" -> {
				if (a.puoEsame(day) && paga(p, Esame.TASSA)) {
					a = a.comincia(day);
				}
			}
			case "prendi" -> {
				List<Casa> all = a.stadio() == Agente.Stadio.ABILITATO && k == null ? offerte(p, a) : List.of();
				if (n >= 0 && n < all.size()) {
					a = a.con(Incarico.nuovo(all.get(n), day));
					dice(p, ChatFormatting.GREEN, "msg.preso", all.get(n).label(), all.get(n).x(), all.get(n).z());
				}
			}
			case "restituisci" -> {
				if (k != null) {
					a = a.con(null).stimaPiu(-3);
				}
			}
			case "stima" -> {
				if (k != null && k.fase() == Incarico.Fase.STIMA && n >= 0 && n < k.prezzi().size()) {
					a = a.con(k.stima(k.prezzi().get(n)));
				}
			}
			case "mostra" -> {
				if (k != null && k.fase() == Incarico.Fase.CLIENTE && n >= 0 && n < k.clienti().size()) {
					a = a.con(k.mostra(n, w.length < 3 || !w[2].equals("0"), Acquisto.appuntamento(now)));
					dice(p, ChatFormatting.YELLOW, "msg.visita", PaginaAgente.quando(a.incarico().visita()));
				}
			}
			default -> {
			}
		}
		salva(server, who, a);
	}

	private static boolean paga(ServerPlayer p, long cents) {
		if (EconomyService.pay(p, cents, "trapani_mafia.ledger.corso_agente", "")) {
			return true;
		}
		p.sendSystemMessage(Component.translatable("trapani_mafia.home.no_money", Money.format(cents)).withStyle(ChatFormatting.RED));
		return false;
	}

	private static void passa(MinecraftServer server) {
		double now = ora(server);
		long day = (long) Math.floor(now / 24);
		ServerLevel city = TrapaniWorld.level(server);
		for (Map.Entry<String, Agente> e : AGENTI.di(server).entrySet()) {
			Agente a = e.getValue();
			Incarico k = a.incarico();
			ServerPlayer p = k == null ? null : server.getPlayerList().getPlayer(UUID.fromString(e.getKey()));
			if (p == null || city == null) {
				continue;
			}
			Casa c = k.casa();
			if (day >= k.preso() + Incarico.DURATA || !RealEstateService.libera(server, c.key())) {
				salva(server, e.getKey(), a.con(null).stimaPiu(-4));
				dice(p, ChatFormatting.GOLD, "msg.scaduto", c.label());
				continue;
			}
			boolean near = p.level() == city && Math.hypot(p.getX() - c.x(), p.getZ() - c.z()) < VICINO;
			if (k.fase() == Incarico.Fase.SOPRALLUOGO && near && Acquisto.siVisita(day, now - day * 24)) {
				salva(server, e.getKey(), a.con(k.visto()));
				city.playSound(null, p.blockPosition(), SoundEvents.WOODEN_DOOR_OPEN, SoundSource.PLAYERS, 0.9f, 0.9f);
				dice(p, ChatFormatting.YELLOW, "msg.visto", c.label());
				continue;
			}
			if (k.fase() != Incarico.Fase.VISITA) {
				continue;
			}
			if (!k.attende(now)) {
				if (now >= k.visita() + 2.5) {
					salva(server, e.getKey(), a.con(k.ancora()).stimaPiu(-5));
					dice(p, ChatFormatting.RED, "msg.saltata");
				}
				continue;
			}
			CittadinoEntity client = InServizio.tiene(city, "cliente/" + e.getKey(), c.x(), c.z(), null, null);
			if (client != null && near && p.distanceTo(client) < VICINO) {
				Incarico.Esito how = k.esito();
				client.gesture(how == Incarico.Esito.COMPRA ? Gesto.STRETTA_DI_MANO : how == Incarico.Esito.CI_PENSA ? Gesto.CHIACCHIERA : Gesto.NZU);
				Component name = PaginaAgente.t("cliente." + (k.clienti().get(k.cliente()).nome() + 1));
				if (how == Incarico.Esito.COMPRA) {
					long mine = k.provvigione();
					VENDUTE.put(c.key(), day);
					EconomyService.earn(p, mine, true, "trapani_mafia.ledger.provvigione", c.label());
					int d = k.stimaCitta();
					salva(server, e.getKey(), a.vende(mine, d));
					dice(p, ChatFormatting.GREEN, "msg.venduta", name, Money.format(k.finale()), Money.format(mine));
					if (d < 0) {
						PhoneService.notify(p, name, "cliente", Component.translatable(K + "sms.arrabbiato"));
					}
				} else {
					salva(server, e.getKey(), a.con(k.ancora()));
					dice(p, ChatFormatting.GOLD, "msg." + how.name().toLowerCase(java.util.Locale.ROOT), name);
				}
			}
		}
	}
}
