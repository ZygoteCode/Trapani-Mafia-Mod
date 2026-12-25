package it.trapanimafia.provincia.vendita;

import com.google.gson.Gson;
import com.mojang.serialization.Codec;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.DelMondo;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.dialogue.Dialogue;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.economy.Money;
import it.trapanimafia.economy.shop.ShopCatalog;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.provincia.Tabella;
import it.trapanimafia.provincia.attrezzi.ConsorzioAgrario;
import it.trapanimafia.provincia.impresa.Imprese;
import it.trapanimafia.provincia.orto.Lotti;
import it.trapanimafia.provincia.podere.Campagna;
import it.trapanimafia.provincia.podere.Raccolti;
import it.trapanimafia.provincia.podere.Terreni;
import it.trapanimafia.realestate.InServizio;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.Paesani;
import it.trapanimafia.world.signals.Premises;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.live.SetUps;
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
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The cooperative «Sei Zappe» in the towns where who plays has gone in (phase 25 [IT-32]): goods are brought at the shop of the consortium, the assembly meets in the open air near it on a summer evening, and its
 * members are people of the town one can go and talk to. Server thread.
 */
public final class Cooperative implements DialogueOptions.Provider {
	private static final String K = PaginaCooperativa.K;
	private static final DelMondo<Map<String, String>> DATI = new DelMondo<>("cooperative", Codec.unboundedMap(Codec.STRING, Codec.STRING), Map.of());
	private static final Gson GSON = new Gson();
	private static final Map<String, Cooperativa> TUTTE = new HashMap<>();
	private static final double VICINO = 24;

	private Cooperative() {
	}

	public static void register() {
		SetUps.register(Cooperative::intorno);
		DialogueOptions.register(new Cooperative());
		Campagna.voci(p -> {
			Cooperativa c = mia(p.getUUID().toString());
			return c == null ? List.of() : List.of(new Campagna.Voce(PaginaCooperativa.t("titolo", Comuni.of(c.comune).nome()), "cooperativa:" + c.comune));
		});
		Pagine.register("cooperativa", new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				if (!Comuni.IDS.contains(about) || Lotti.di(Comuni.of(about)).isEmpty()) {
					return null;
				}
				Cooperativa c = di(p.level().getServer(), about);
				String who = p.getUUID().toString();
				boolean counter = banco(p, about);
				return PaginaCooperativa.di(c, who, coltiva(p), c.soci.containsKey(who) && counter ? borsa(p) : -1, presente(p, about), Quaderni.giorno(p), ora(p));
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				if (Comuni.IDS.contains(about)) {
					Cooperative.tasto(p, di(p.level().getServer(), about), action.split(":"));
				}
			}
		});
		Pagine.register("cooperativa_esci", new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				Cooperativa c = TUTTE.get(about);
				return c == null || !c.soci.containsKey(p.getUUID().toString()) ? null : new Pagina.Penna().titolo(PaginaCooperativa.t("titolo", Comuni.of(about).nome())).testo(PaginaCooperativa.t("sicuro"))
						.tasto(Component.translatable("trapani_mafia.podere.tasto.si"), "cooperativa_esci:si").tasto(Component.translatable("trapani_mafia.podere.tasto.no"), "cooperativa_esci:no").pagina("cooperativa_esci");
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				if (action.equals("si") && TUTTE.containsKey(about)) {
					Cooperative.tasto(p, TUTTE.get(about), new String[] {"esci_si"});
				}
				Pagine.apri(p, "cooperativa:" + about);
			}
		});
		ServerLifecycleEvents.SERVER_STARTED.register(server -> {
			TUTTE.clear();
			DATI.di(server).forEach((k, v) -> TUTTE.put(k, GSON.fromJson(v, Cooperativa.class)));
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> TUTTE.clear());
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % 100 == 43 && !TUTTE.isEmpty()) {
				vive(server);
			}
			if (server.getTickCount() % 40 == 9 && !TUTTE.isEmpty() && server.getLevel(TrapaniWorld.LEVEL) != null) {
				siedono(server.getLevel(TrapaniWorld.LEVEL));
			}
		});
	}

	private static double ora(ServerPlayer p) {
		return CityCalendar.hour(p.level().getServer().overworld().getOverworldClockTime());
	}

	private static void salva(MinecraftServer server) {
		Map<String, String> all = new HashMap<>();
		TUTTE.forEach((k, c) -> {
			if (!c.soci.isEmpty()) { // the others are worth nothing until somebody goes in
				all.put(k, GSON.toJson(c));
			}
		});
		DATI.salva(server, Map.copyOf(all));
	}

	/** The section of a town, with the people who are in it. */
	private static Cooperativa di(MinecraftServer server, String town) {
		Cooperativa c = TUTTE.computeIfAbsent(town, k -> Cooperativa.nuova(k, CityCalendar.day(server.overworld().getOverworldClockTime())));
		if (c.altri.isEmpty()) {
			int[] at = Lotti.di(Comuni.of(town)).getFirst();
			for (Resident r : Paesani.neighbours(at[0], at[1], 2_500, r -> r.identity().age() >= 25 && r.faction.isEmpty() && !r.profession().lawEnforcement()
					&& Math.floorMod(CityHash.mix(r.id().getLeastSignificantBits() * 5 + town.hashCode()), 9L) == 0, Cooperativa.ALTRI)) {
				Cooperativa.Membro m = new Cooperativa.Membro();
				m.id = r.id().toString();
				m.nome = r.fullName();
				m.indole = r.identity().age() >= 62 ? 1 : r.identity().age() < 38 ? 2 : (int) Math.floorMod(CityHash.mix(r.id().getMostSignificantBits()), 3L) == 0 ? 3 : 0;
				c.altri.add(m);
			}
		}
		return c;
	}

	/** The section a player is in, or null. */
	private static Cooperativa mia(String who) {
		return TUTTE.values().stream().filter(c -> c.soci.containsKey(who)).findFirst().orElse(null);
	}

	/** Whether a player is a member somewhere: then the lorry comes for the harvest too. */
	public static boolean socio(ServerPlayer p) {
		return mia(p.getUUID().toString()) != null;
	}

	/** What is paid at once in the section of a player, in hundredths. */
	public static int acconto(ServerPlayer p) {
		Cooperativa c = mia(p.getUUID().toString());
		return c == null ? 0 : c.acconto;
	}

	// ------------------------------------------------------------------ bringing

	private static boolean coltiva(ServerPlayer p) {
		return !Quaderni.di(p).miei.isEmpty() || Quaderni.di(p).propri > 0 || Terreni.ne(p);
	}

	private static boolean banco(ServerPlayer p, String town) {
		int[] at = ConsorzioAgrario.dove(town);
		return at != null && Math.hypot(p.getX() - at[0], p.getZ() - at[1]) < VICINO && ConsorzioAgrario.aperto(Quaderni.giorno(p), ora(p));
	}

	/** What is taken: what grows, and the oil and the wine. */
	private static long vale(String item) {
		return switch (Domanda.di(item)) {
			case VERDURA, FRUTTA, OLIO_VINO -> ShopCatalog.valore(item) * Tabella.intero("cooperativa.ritiro") / 100;
			default -> 0;
		};
	}

	private static long borsa(ServerPlayer p) {
		Registro r = Quaderni.di(p);
		return r.miei.keySet().stream().mapToLong(i -> vale(i) * Math.min(r.ho(i), Raccolti.ha(p, i))).sum();
	}

	/** A harvest that the lorry of the cooperative takes at the gate, worth so much. @return what is paid at once, or 0 when one is not a member */
	public static long raccolto(ServerPlayer p, long cents) {
		Cooperativa c = mia(p.getUUID().toString());
		long now = c == null ? 0 : c.conferisce(p.getUUID().toString(), cents);
		if (now > 0) {
			Quaderni.di(p).ricava(cents, Quaderni.giorno(p));
			Quaderni.salva(p.level().getServer());
			Imprese.vende(p, now, "trapani_mafia.ledger.cooperativa", Comuni.of(c.comune).nome());
			salva(p.level().getServer());
		}
		return now;
	}

	private static void tasto(ServerPlayer p, Cooperativa c, String[] w) {
		MinecraftServer server = p.level().getServer();
		String who = p.getUUID().toString();
		long day = Quaderni.giorno(p);
		Cooperativa.Socio me = c.soci.get(who);
		int k = w.length > 1 && w[1].matches("\\d") ? Integer.parseInt(w[1]) : -1;
		switch (w[0]) {
			case "entra" -> {
				if (me != null || !coltiva(p)) {
					return;
				}
				if (mia(who) != null) {
					p.sendSystemMessage(Component.translatable(K + "msg.gia", Comuni.of(mia(who).comune).nome()).withStyle(ChatFormatting.GOLD));
					return;
				}
				if (!EconomyService.pay(p, Tabella.cents("cooperativa.quota"), "trapani_mafia.ledger.cooperativa_quota", Comuni.of(c.comune).nome())) {
					p.sendSystemMessage(Component.translatable("trapani_mafia.home.no_money", Money.format(Tabella.cents("cooperativa.quota"))).withStyle(ChatFormatting.RED));
					return;
				}
				c.entra(who, day);
				p.sendSystemMessage(Component.translatable(K + "msg.entrato").withStyle(ChatFormatting.GREEN));
			}
			case "conferisci" -> {
				if (me == null || !banco(p, c.comune)) {
					return;
				}
				Registro r = Quaderni.di(p);
				long all = 0;
				for (String item : List.copyOf(r.miei.keySet())) {
					int n = vale(item) > 0 ? Math.min(r.ho(item), Raccolti.ha(p, item)) : 0;
					if (n > 0) {
						Raccolti.prende(p, item, n);
						r.sposta(item, -n);
						all += vale(item) * n;
					}
				}
				long now = raccolto(p, all);
				if (now > 0) {
					p.level().playSound(null, p.blockPosition(), SoundEvents.BARREL_CLOSE, SoundSource.PLAYERS, 0.9f, 0.8f);
					p.sendSystemMessage(Component.translatable(K + "msg.conferito", Money.format(all), Money.format(now)).withStyle(ChatFormatting.GREEN));
				}
			}
			case "vota" -> {
				if (me == null || k < 0 || k > 2 || w.length < 3 || !presente(p, c.comune)) {
					return;
				}
				me.voto[k] = w[2].equals("si") ? 1 : -1;
			}
			case "parla" -> {
				if (me == null || k < 0 || k >= c.altri.size() || c.altri.get(k).sentito) {
					return;
				}
				boolean yes = c.parla(who, c.altri.get(k), day, false);
				p.sendSystemMessage(Component.translatable(K + (yes ? "msg.telefono_si" : "msg.telefono_no"), c.altri.get(k).nome).withStyle(yes ? ChatFormatting.GREEN : ChatFormatting.GRAY));
			}
			case "esci" -> {
				if (me != null) {
					Pagine.apri(p, "cooperativa_esci:" + c.comune);
				}
				return;
			}
			case "esci_si" -> {
				if (me == null) {
					return;
				}
				long back = c.esce(who);
				EconomyService.earn(p, back, true, "trapani_mafia.ledger.cooperativa_quota", Comuni.of(c.comune).nome());
				p.sendSystemMessage(Component.translatable(K + "msg.uscito", Money.format(back)).withStyle(ChatFormatting.GRAY));
			}
			default -> {
				return;
			}
		}
		salva(server);
	}

	// ------------------------------------------------------------------ the days

	private static void vive(MinecraftServer server) {
		long clock = server.overworld().getOverworldClockTime(), day = CityCalendar.day(clock);
		double hour = CityCalendar.hour(clock);
		boolean changed = false;
		for (Cooperativa c : TUTTE.values()) {
			if (c.soci.isEmpty()) {
				continue;
			}
			long lived = c.giorno, voted = c.votata;
			for (Cooperativa.Fatto f : c.fino(day, hour)) {
				ServerPlayer p = server.getPlayerList().getPlayer(UUID.fromString(f.chi()));
				if (p != null) {
					PhoneService.notify(p, Component.translatable(K + "mittente"), "campagna", f.che().equals("saldo") ? Component.translatable(K + "sms.saldo", Money.format(f.a()), f.b())
							: Component.translatable(K + "sms.assemblea", c.acconto, c.riserva, Component.translatable(K + (c.passata(1) ? "sms.opera_si" : "sms.opera_no"), Component.translatable(K + "opera." + c.proposte[1]))));
				}
			}
			if (lived < day && CityCalendar.cycleDay(day) == Cooperativa.ASSEMBLEA - 1) {
				for (String who : c.soci.keySet()) {
					ServerPlayer p = server.getPlayerList().getPlayer(UUID.fromString(who));
					if (p != null) {
						PhoneService.notify(p, Component.translatable(K + "mittente"), "campagna", Component.translatable(K + "sms.domani", CityCalendar.clock(Cooperativa.DALLE)));
					}
				}
			}
			for (Map.Entry<String, Cooperativa.Socio> e : c.soci.entrySet()) { // the balance waits for who is out
				ServerPlayer p = e.getValue().saldo > 0 ? server.getPlayerList().getPlayer(UUID.fromString(e.getKey())) : null;
				if (p != null) {
					long pay = e.getValue().saldo;
					e.getValue().saldo = 0;
					Imprese.vende(p, pay, "trapani_mafia.ledger.cooperativa", Comuni.of(c.comune).nome());
					changed = true;
				}
			}
			changed |= lived != c.giorno || voted != c.votata;
		}
		if (changed) {
			salva(server);
		}
	}

	// ------------------------------------------------------------------ the assembly in the open air

	private static List<SetUps.SetUp> intorno(long day, int x0, int z0, int side) {
		List<SetUps.SetUp> out = new ArrayList<>();
		if (CityCalendar.cycleDay(day) == Cooperativa.ASSEMBLEA) {
			for (Cooperativa c : TUTTE.values()) {
				SetUps.SetUp s = c.soci.isEmpty() ? null : Posa.assemblea(c.comune);
				if (s != null && s.x() >= x0 && s.x() < x0 + side && s.z() >= z0 && s.z() < z0 + side) {
					out.add(s);
				}
			}
		}
		return out;
	}

	private static boolean presente(ServerPlayer p, String town) {
		if (!Cooperativa.seduta(Quaderni.giorno(p), ora(p))) {
			return false;
		}
		BlockPos at = SetUps.posto(Posa.assembleaDi(town));
		int[] shop = at != null ? null : ConsorzioAgrario.dove(town); // where there is no room for the chairs they stand before the shop
		return at != null ? Math.hypot(p.getX() - at.getX(), p.getZ() - at.getZ()) < VICINO : shop != null && Math.hypot(p.getX() - shop[0], p.getZ() - shop[1]) < VICINO;
	}

	/** The members come to sit, each on their own chair. */
	private static void siedono(ServerLevel city) {
		long clock = city.getOverworldClockTime(), day = CityCalendar.day(clock);
		if (!Cooperativa.seduta(day, CityCalendar.hour(clock) + 0.3)) {
			return;
		}
		for (Cooperativa c : TUTTE.values()) {
			BlockPos at = c.soci.isEmpty() ? null : SetUps.posto(Posa.assembleaDi(c.comune));
			BlockState table = at == null ? null : SetUps.primo(Posa.assembleaDi(c.comune));
			if (table == null || !table.hasProperty(HorizontalDirectionalBlock.FACING)) {
				continue;
			}
			int way = table.getValue(HorizontalDirectionalBlock.FACING).get2DDataValue() + 2 & 3; // the table looks towards the chairs
			for (int k = 0; k < c.altri.size() && k < Posa.SEDIE.length; k++) {
				BlockPos s = Posa.sedia(at.getX(), at.getY(), at.getZ(), way, k);
				UUID who = UUID.fromString(c.altri.get(k).id);
				InServizio.siede(city, "assemblea/" + c.comune + "/" + k, new Premises.Spot(s.getX(), s.getY(), s.getZ(), k == Posa.SEDIE.length - 1 ? way : (way + 2) % 4, true), null, r -> r.id().equals(who));
			}
		}
	}

	// ------------------------------------------------------------------ going to talk to the members

	private static Cooperativa.Membro membro(ServerPlayer p, Resident r) {
		Cooperativa c = Cooperativa.seNeParla(Quaderni.giorno(p)) ? mia(p.getUUID().toString()) : null;
		if (c == null || c.votata == Quaderni.giorno(p) || c.soci.get(p.getUUID().toString()).parole >= Cooperativa.PAROLE) {
			return null;
		}
		return c.altri.stream().filter(m -> !m.sentito && m.id.equals(r.id().toString())).findFirst().orElse(null);
	}

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		if (!TUTTE.isEmpty() && membro(p, r) != null) {
			out.add(new DialogueOptions.Option("cooperativa_parla", Component.translatable(K + "opzione.parla"), 21));
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		Cooperativa.Membro m = id.equals("cooperativa_parla") ? membro(p, r) : null;
		if (m == null) {
			return null;
		}
		boolean yes = mia(p.getUUID().toString()).parla(p.getUUID().toString(), m, Quaderni.giorno(p), true);
		salva(p.level().getServer());
		return Dialogue.say(npc, r, p, yes ? "cooperativa.ci_sta" : "cooperativa.non_ci_sta", null).map(DialogueOptions.Reply::of).orElse(null);
	}
}
