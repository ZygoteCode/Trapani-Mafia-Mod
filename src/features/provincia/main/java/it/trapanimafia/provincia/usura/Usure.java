package it.trapanimafia.provincia.usura;

import com.google.gson.Gson;
import com.mojang.serialization.Codec;
import it.trapanimafia.core.Antiusura;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.DelMondo;
import it.trapanimafia.core.Scelte;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.dialogue.Dialogue;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.economy.EconomyFeature;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.economy.Money;
import it.trapanimafia.factions.FactionsFeature;
import it.trapanimafia.factions.Profile;
import it.trapanimafia.phone.NewsDesk;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.provincia.Anticorpi;
import it.trapanimafia.provincia.Tabella;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.world.gen.CityHash;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Who lends money to who is in trouble (phase 25 [IT-49]): a voice on the telephone the day after a payment has been missed. One can say no, one can fall for it, one can always get out by reporting it. Now
 * and then it is a shopkeeper of the town who has fallen for it, and needs somebody to go along. No name, no place, no group. Server thread.
 */
public final class Usure implements DialogueOptions.Provider {
	private static final String K = PaginaUsura.K;
	private static final DelMondo<Map<String, String>> DATI = new DelMondo<>("debiti_usura", Codec.unboundedMap(Codec.STRING, Codec.STRING), Map.of());
	private static final Gson GSON = new Gson();
	private static final Map<String, Debito> TUTTI = new HashMap<>();
	/** The shopkeepers one has already gone along with, by who they are and when. */
	private static final Set<String> ACCOMPAGNATI = new HashSet<>();

	private Usure() {
	}

	public static void register() {
		var before = Antiusura.behind;
		Antiusura.behind = (p, label) -> {
			before.accept(p, label);
			segna(p);
		};
		DialogueOptions.register(new Usure());
		NewsDesk.addSpecial(day -> TUTTI.values().stream().anyMatch(d -> d.denunce > 0 && d.mutuoDal >= 0 && day - d.mutuoDal == 3) ? "trapani_mafia.news.special.usura" : null);
		Pagine.register("usura", new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				Debito d = TUTTI.get(p.getUUID().toString());
				return d == null ? null : PaginaUsura.di(d, giorno(p));
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				Debito d = TUTTI.get(p.getUUID().toString());
				if (d == null || !d.aperto()) {
					return;
				}
				if (action.equals("denuncia")) {
					denuncia(p, d);
				} else if (action.equals("paga") && EconomyService.pay(p, Math.min(PaginaUsura.PAGA, d.debito * 2), "trapani_mafia.ledger.usura", "")) {
					long cents = Math.min(PaginaUsura.PAGA, d.debito * 2), less = d.paga(cents);
					p.sendSystemMessage(Component.translatable(K + "msg.pagato", Money.format(cents), Money.format(cents - less)).withStyle(ChatFormatting.GOLD));
				}
				salva(p.level().getServer());
			}
		});
		ServerLifecycleEvents.SERVER_STARTED.register(server -> {
			TUTTI.clear();
			DATI.di(server).forEach((k, one) -> TUTTI.put(k, GSON.fromJson(one, Debito.class)));
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			TUTTI.clear();
			ACCOMPAGNATI.clear();
		});
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % 200 == 187 && !TUTTI.isEmpty()) {
				vive(server);
			}
		});
	}

	/** Whether somebody has something to see on the sheet: a debt without papers, or the loan of the Fund. */
	public static boolean ha(ServerPlayer p) {
		Debito d = TUTTI.get(p.getUUID().toString());
		return d != null && (d.aperto() || d.mutuo > 0);
	}

	private static long giorno(ServerPlayer p) {
		return CityCalendar.day(p.level().getServer().overworld().getOverworldClockTime());
	}

	private static void salva(MinecraftServer server) {
		Map<String, String> all = new HashMap<>();
		TUTTI.forEach((k, d) -> all.put(k, GSON.toJson(d)));
		DATI.salva(server, Map.copyOf(all));
	}

	/** Somebody is short of money, and the news gets round: the day after there is a voice on the telephone. */
	public static void segna(ServerPlayer p) {
		Debito d = TUTTI.computeIfAbsent(p.getUUID().toString(), k -> new Debito());
		if (!d.aperto() && d.offerta < 0 && d.mutuo == 0 && d.rifiuti < 3) {
			d.offerta = giorno(p) + 1;
			salva(p.level().getServer());
		}
	}

	private static void vive(MinecraftServer server) {
		long clock = server.overworld().getOverworldClockTime(), day = CityCalendar.day(clock);
		double hour = CityCalendar.hour(clock);
		boolean changed = false;
		for (ServerPlayer p : server.getPlayerList().getPlayers()) {
			Debito d = TUTTI.get(p.getUUID().toString());
			if (d == null) {
				continue;
			}
			if (d.offerta >= 0 && day >= d.offerta && hour >= 10 && hour < 20) {
				d.offerta = -1;
				changed = true;
				offre(p);
			}
			if (d.giorno >= 0 && d.giorno < day) {
				for (String one : d.fino(day)) {
					String[] w = one.split("\\|");
					if (w[0].equals("chiama")) {
						PhoneService.notify(p, Component.translatable(K + "mittente"), "anticorpi", Component.translatable(K + "sms." + w[1], Money.format(Long.parseLong(w[2]))));
					} else {
						long cents = Long.parseLong(w[1]);
						if (!EconomyService.pay(p, cents, "trapani_mafia.ledger.mutuo_fondo", "")) {
							d.mutuo += cents; // the Fund waits
						}
					}
				}
				changed = true;
			}
		}
		if (changed) {
			salva(server);
		}
	}

	/** The voice on the telephone. Before one says yes, it is said what it is. */
	private static void offre(ServerPlayer p) {
		Scelte.chiedi(p, Component.translatable(K + "mittente"), Component.translatable(K + "offerta", Money.format(Tabella.cents("usura.prestito"))), List.of(new Scelte.Opzione(Component.translatable(K + "offerta_no"), q -> {
			Debito d = TUTTI.get(q.getUUID().toString());
			if (d != null) {
				d.rifiuti++;
				salva(q.level().getServer());
			}
			q.sendSystemMessage(Component.translatable(K + "msg.no").withStyle(ChatFormatting.GREEN));
		}), new Scelte.Opzione(Component.translatable(K + "offerta_si"), q -> Scelte.chiedi(q, Component.translatable(K + "titolo"), Component.translatable(K + "avviso", Debito.tassoAnnuo()), List.of(new Scelte.Opzione(Component.translatable(K + "avviso_no"), x -> {
		}), new Scelte.Opzione(Component.translatable(K + "avviso_si"), x -> {
			Debito d = TUTTI.computeIfAbsent(x.getUUID().toString(), k -> new Debito());
			if (!d.aperto()) {
				d.prende(giorno(x));
				EconomyService.earn(x, d.preso, false, "trapani_mafia.ledger.usura", "");
				x.sendSystemMessage(Component.translatable(K + "msg.preso").withStyle(ChatFormatting.RED));
				salva(x.level().getServer());
			}
		}))))));
	}

	/** The Prefecture, with the association at one's side. */
	private static void denuncia(ServerPlayer p, Debito d) {
		long loan = d.denuncia(giorno(p));
		if (loan <= 0) {
			return;
		}
		EconomyService.earn(p, loan, true, "trapani_mafia.ledger.mutuo_fondo", "");
		Comuni.Profilo c = Comuni.at(p.getX(), p.getZ());
		Anticorpi.denuncia(p.level().getServer(), c == null ? "trapani" : c.id());
		FactionsFeature.setProfile(p, FactionsFeature.profile(p).withReputation(Profile.CITY, 6));
		p.sendSystemMessage(Component.translatable(K + "msg.denuncia", Money.format(loan), Tabella.intero("usura.mutuo_anni")).withStyle(ChatFormatting.GREEN));
	}

	// ------------------------------------------------------------------ somebody else has fallen for it

	/** Whether a shopkeeper of the town is the one, these weeks: rarely, and always the same for a month. */
	private static boolean nei_guai(Resident r, long day) {
		return r.faction.isEmpty() && r.identity().age() >= 30 && r.work().hasPlace() && Math.floorMod(CityHash.mix(r.id().getLeastSignificantBits() * 19 + Math.floorDiv(day, 28L) * 7_919L), 260L) == 0;
	}

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		long day = giorno(p);
		if (npc.distanceTo(p) <= 6 && nei_guai(r, day) && !ACCOMPAGNATI.contains(r.id() + "/" + Math.floorDiv(day, 28L)) && FactionsFeature.profile(p).faction().isEmpty() && !EconomyFeature.merce(p, npc).isEmpty()) {
			out.add(new DialogueOptions.Option("usura_ascolta", Component.translatable(K + "opzione.ascolta"), 24));
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		long day = giorno(p);
		if (!id.equals("usura_ascolta") || !nei_guai(r, day)) {
			return null;
		}
		ACCOMPAGNATI.add(r.id() + "/" + Math.floorDiv(day, 28L));
		Scelte.chiedi(p, Component.literal(r.fullName()), Component.translatable(K + "confida"), List.of(new Scelte.Opzione(Component.translatable(K + "confida_si"), q -> {
			Comuni.Profilo c = Comuni.at(q.getX(), q.getZ());
			Anticorpi.denuncia(q.level().getServer(), c == null ? "trapani" : c.id());
			r.relation(q.getUUID()).changeAffinity(25);
			FactionsFeature.setProfile(q, FactionsFeature.profile(q).withReputation(Profile.CITY, 3));
			q.sendSystemMessage(Component.translatable(K + "msg.accompagnato", r.fullName()).withStyle(ChatFormatting.GREEN));
		}), new Scelte.Opzione(Component.translatable(K + "confida_no"), q -> {
		})));
		return Dialogue.say(npc, r, p, "usura.confida", null).map(DialogueOptions.Reply::of).orElse(null);
	}
}
