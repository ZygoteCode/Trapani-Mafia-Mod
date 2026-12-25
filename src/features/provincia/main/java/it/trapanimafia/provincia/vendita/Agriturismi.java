package it.trapanimafia.provincia.vendita;

import com.google.gson.Gson;
import com.mojang.serialization.Codec;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.DelMondo;
import it.trapanimafia.dialogue.Dialogue;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.economy.Money;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.provincia.Tabella;
import it.trapanimafia.provincia.impresa.Imprese;
import it.trapanimafia.provincia.podere.Campagna;
import it.trapanimafia.provincia.podere.PaginaTerre;
import it.trapanimafia.provincia.podere.Particella;
import it.trapanimafia.provincia.podere.Raccolti;
import it.trapanimafia.provincia.podere.Terreni;
import it.trapanimafia.realestate.InServizio;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Abito;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.usi.Usi;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.live.SetUps;
import it.trapanimafia.world.signals.Premises;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;

/**
 * The rooms to let on the farms of who plays (phase 25 [IT-33]): the farmhouse stands among one's own vines, the guests are at the long table in the morning, on Saturday evening there is the supper, and one
 * does well to ask them how it is going. The money goes in the till of the enterprise. Server thread.
 */
public final class Agriturismi implements DialogueOptions.Provider {
	private static final String K = PaginaAgriturismo.K;
	private static final DelMondo<Map<String, String>> DATI = new DelMondo<>("agriturismi", Codec.unboundedMap(Codec.STRING, Codec.STRING), Map.of());
	private static final Gson GSON = new Gson();
	/** By farm. */
	private static final Map<String, Agriturismo> TUTTI = new HashMap<>();
	/** Who sits at a table as a guest: the farm and the room, as "salemi/0#1". */
	private static final Map<UUID, String> A_TAVOLA = new HashMap<>();
	private static final double VICINO = 60;

	private Agriturismi() {
	}

	public static void register() {
		SetUps.register(Agriturismi::intorno);
		DialogueOptions.register(new Agriturismi());
		Usi.on(Agriturismi::cartello, "cartello_agriturismo", "targa_cin");
		Campagna.voci(p -> TUTTI.values().stream().filter(a -> a.chi.equals(p.getUUID().toString())).map(a -> new Campagna.Voce(PaginaAgriturismo.t("titolo", podere(a.id)), "agriturismo:" + a.id)).toList());
		Pagine.register("agriturismo", new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				String who = p.getUUID().toString();
				if (Particella.di(about) == null || !Terreni.tiene(who, about)) {
					return null;
				}
				Agriturismo a = TUTTI.get(about);
				return a == null ? PaginaAgriturismo.offerta(podere(about), manca(p, about)) : PaginaAgriturismo.di(a, podere(about), vicino(p, about), borsa(p), Imprese.aperta(p), Quaderni.giorno(p));
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				if (Particella.di(about) != null && Terreni.tiene(p.getUUID().toString(), about)) {
					Agriturismi.tasto(p, about, action.split(":"));
				}
			}
		});
		ServerLifecycleEvents.SERVER_STARTED.register(server -> {
			TUTTI.clear();
			DATI.di(server).forEach((k, v) -> TUTTI.put(k, GSON.fromJson(v, Agriturismo.class)));
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			TUTTI.clear();
			A_TAVOLA.clear();
		});
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (TUTTI.isEmpty()) {
				return;
			}
			if (server.getTickCount() % 200 == 71) {
				vive(server);
			}
			ServerLevel city = server.getTickCount() % 40 == 17 ? server.getLevel(TrapaniWorld.LEVEL) : null;
			if (city != null) {
				gente(city);
			}
		});
	}

	private static Component podere(String farm) {
		return PaginaTerre.nome(Particella.di(farm));
	}

	private static boolean vicino(ServerPlayer p, String farm) {
		Particella q = Particella.di(farm);
		return Math.hypot(p.getX() - q.cx(), p.getZ() - q.cz()) < VICINO;
	}

	/** What keeps somebody from having rooms on a farm of theirs. */
	private static String manca(ServerPlayer p, String farm) {
		return CasaColonica.posti(farm).isEmpty() ? "posto" : !Terreni.proprio(p.getUUID().toString(), farm) ? "affitto" : !Imprese.aperta(p) ? "impresa" : "";
	}

	private static void salva(MinecraftServer server) {
		Map<String, String> all = new HashMap<>();
		TUTTI.forEach((k, a) -> all.put(k, GSON.toJson(a)));
		DATI.salva(server, Map.copyOf(all));
	}

	private static List<SetUps.SetUp> intorno(long day, int x0, int z0, int side) {
		List<SetUps.SetUp> out = new ArrayList<>();
		for (Agriturismo a : TUTTI.values()) {
			int[] at = CasaColonica.posti(a.id).isEmpty() ? null : CasaColonica.posti(a.id).getFirst();
			if (at != null && at[0] >= x0 && at[0] < x0 + side && at[1] >= z0 && at[1] < z0 + side) {
				out.add(CasaColonica.cosa(a.id, a.aspetto(day)));
			}
		}
		return out;
	}

	private static boolean cartello(ServerPlayer p, ServerLevel city, BlockPos pos, BlockState state) {
		for (Agriturismo a : TUTTI.values()) {
			BlockPos at = SetUps.posto(CasaColonica.nome(a.id));
			if (at != null && at.distSqr(pos) < 500) {
				if (a.chi.equals(p.getUUID().toString())) {
					Pagine.mostra(p, "agriturismo:" + a.id);
				} else {
					p.sendOverlayMessage(Component.translatable(K + "msg.cartello", Math.round(a.voto * 10) / 10, Math.round(a.voto * 10) % 10));
				}
				return true;
			}
		}
		return false; // the plate of a home in town is somebody else's
	}

	// ------------------------------------------------------------------ the days

	private static void vive(MinecraftServer server) {
		long day = CityCalendar.day(server.overworld().getOverworldClockTime());
		boolean changed = false;
		for (Agriturismo a : List.copyOf(TUTTI.values())) {
			if (!Terreni.tiene(a.chi, a.id)) {
				TUTTI.remove(a.id);
				SetUps.again();
				changed = true;
				continue;
			}
			if (a.giorno >= day) {
				continue;
			}
			CasaColonica.Aspetto look = a.aspetto(a.giorno);
			boolean firm = Imprese.incassa(server, a.chi, 0);
			Agriturismo.Giornata g = a.fino(day, firm);
			changed = true;
			ServerPlayer p = server.getPlayerList().getPlayer(UUID.fromString(a.chi));
			Quaderni.di(a.chi).conto.entra("agriturismo", g.soldi(), day);
			if (g.soldi() > 0 && !Imprese.incassa(server, a.chi, g.soldi()) && p != null) {
				EconomyService.earn(p, g.soldi(), true, "trapani_mafia.ledger.agriturismo", "");
			}
			if (!look.equals(a.aspetto(day))) {
				SetUps.again();
				if (p != null && a.finita(day) && !look.finita()) {
					PhoneService.notify(p, Component.translatable(K + "mittente"), "campagna", Component.translatable(K + "sms.casa"));
				}
			}
			for (String one : p == null ? List.<String>of() : g.fatti().subList(Math.max(0, g.fatti().size() - 4), g.fatti().size())) {
				String[] w = one.split("\\|");
				PhoneService.notify(p, Component.translatable(K + "mittente"), "campagna", w[0].equals("voto") ? Component.translatable(K + "sms.voto", w[2], "★".repeat(Integer.parseInt(w[1]))) : Component.translatable(K + "sms." + w[0], w.length > 1 ? w[1] : ""));
			}
		}
		if (changed) {
			salva(server);
		}
	}

	/** The guests at the long table: in the morning those who have slept there, on Saturday evening as many as there is supper for. */
	private static void gente(ServerLevel city) {
		long clock = city.getOverworldClockTime(), day = CityCalendar.day(clock);
		double hour = CityCalendar.hour(clock);
		boolean morning = hour >= 8 && hour < 9.8, evening = CityCalendar.weekday(day) == 5 && hour >= 20 && hour < 22.6;
		if (!morning && !evening) {
			A_TAVOLA.clear();
			return;
		}
		for (Agriturismo a : TUTTI.values()) {
			BlockPos at = a.aperto(day) ? SetUps.posto(CasaColonica.nome(a.id)) : null;
			int[] spot = at == null ? null : CasaColonica.posti(a.id).stream().filter(s -> s[0] == at.getX() && s[1] == at.getZ()).findFirst().orElse(null);
			if (spot == null) {
				continue;
			}
			List<Premises.Spot> chairs = CasaColonica.sedie(spot[0], spot[1], spot[2]);
			int k = 0;
			for (Agriturismo.Ospiti o : a.ospiti) {
				for (int n = 0; n < o.persone && k < chairs.size(); n++) {
					siede(city, a, chairs.get(k), k++, o.camera);
				}
			}
			int supper = !evening ? 0 : a.cenaDi(day);
			while (k < supper && k < chairs.size()) {
				siede(city, a, chairs.get(k), k++, -1);
			}
		}
	}

	private static void siede(ServerLevel city, Agriturismo a, Premises.Spot chair, int k, int room) {
		CittadinoEntity e = InServizio.siede(city, "agriturismo/" + a.id + "/" + k, chair, room >= 0 ? Abito.TURISTA : null, r -> r.identity().age() >= 22 && r.identity().age() < 72);
		if (e != null && room >= 0) {
			A_TAVOLA.put(e.residentId(), a.id + "#" + room);
		}
	}

	// ------------------------------------------------------------------ the sheet

	/** What is in the bag that can go on the table of the guests, the kinds in order. */
	private static List<PaginaAgriturismo.Cosa> borsa(ServerPlayer p) {
		Map<String, Integer> all = new TreeMap<>();
		for (ItemStack s : p.getInventory()) {
			String item = s.isEmpty() ? "" : BuiltInRegistries.ITEM.getKey(s.getItem()).toString();
			if (Agriturismo.porzioni("colazione", item) + Agriturismo.porzioni("tavola", item) > 0) {
				all.merge(item, s.getCount(), Integer::sum);
			}
		}
		Registro r = Quaderni.di(p);
		return all.entrySet().stream().limit(10).map(e -> {
			int morning = Agriturismo.porzioni("colazione", e.getKey()), each = morning > 0 ? morning : Agriturismo.porzioni("tavola", e.getKey());
			return new PaginaAgriturismo.Cosa(e.getKey(), e.getValue(), Math.min(e.getValue(), r.ho(e.getKey())), each * e.getValue(), morning > 0);
		}).toList();
	}

	private static boolean paga(ServerPlayer p, String what) {
		long cost = Tabella.cents("agriturismo." + what);
		if (EconomyService.pay(p, cost, "trapani_mafia.ledger.agriturismo", "")) {
			return true;
		}
		p.sendSystemMessage(Component.translatable("trapani_mafia.home.no_money", Money.format(cost)).withStyle(ChatFormatting.RED));
		return false;
	}

	private static void tasto(ServerPlayer p, String farm, String[] w) {
		MinecraftServer server = p.level().getServer();
		long day = Quaderni.giorno(p);
		Agriturismo a = TUTTI.get(farm);
		int k = w.length > 1 && w[1].matches("\\d") ? Integer.parseInt(w[1]) : -1;
		if (w[0].equals("podere")) {
			Pagine.apri(p, "podere:" + farm);
			return;
		}
		if (a == null) {
			if (w[0].equals("casa") && manca(p, farm).isEmpty() && paga(p, "casa")) {
				TUTTI.put(farm, Agriturismo.nuovo(p.getUUID().toString(), farm, day));
				salva(server);
				SetUps.again();
			}
			return;
		}
		switch (w[0]) {
			case "codice" -> {
				if (a.codice < 0) {
					a.codice = day;
				}
			}
			case "camera" -> {
				if (a.finita(day) && a.camere < Agriturismo.CAMERE && paga(p, "camera")) {
					a.camere++;
					SetUps.again();
				}
			}
			case "tariffa" -> {
				if (k >= 0 && k < Agriturismo.TARIFFE.length) {
					a.tariffa = Agriturismo.TARIFFE[k];
				}
			}
			case "pulisci" -> {
				if (!vicino(p, farm) || a.pulizia >= 100) {
					return;
				}
				a.pulizia = Math.min(100, a.pulizia + 35);
				suona(p, SoundEvents.BRUSH_GENERIC, 1);
				p.sendOverlayMessage(Component.translatable(K + "msg.pulito", Math.round(a.pulizia)));
			}
			case "mette" -> {
				List<PaginaAgriturismo.Cosa> bag = borsa(p);
				if (!vicino(p, farm) || k < 0 || k >= bag.size()) {
					return;
				}
				PaginaAgriturismo.Cosa c = bag.get(k);
				if (a.mette(c.item(), c.pezzi(), c.propri())) {
					Raccolti.prende(p, c.item(), c.pezzi());
					Quaderni.di(p).sposta(c.item(), -c.propri());
					Quaderni.salva(server);
					suona(p, SoundEvents.BARREL_CLOSE, 1.1f);
				}
			}
			default -> {
				return;
			}
		}
		salva(server);
	}

	private static void suona(ServerPlayer p, net.minecraft.sounds.SoundEvent sound, float pitch) {
		p.level().playSound(null, p.blockPosition(), sound, SoundSource.PLAYERS, 0.8f, pitch);
	}

	// ------------------------------------------------------------------ a word with the guests

	private static Agriturismo.Ospiti ospite(ServerPlayer p, Resident r) {
		String where = A_TAVOLA.get(r.id());
		Agriturismo a = where == null ? null : TUTTI.get(where.substring(0, where.indexOf('#')));
		if (a == null || !a.chi.equals(p.getUUID().toString())) {
			return null;
		}
		int room = Integer.parseInt(where.substring(where.indexOf('#') + 1));
		return a.ospiti.stream().filter(o -> o.camera == room && !o.salutati).findFirst().orElse(null);
	}

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		if (ospite(p, r) != null) {
			out.add(new DialogueOptions.Option("agriturismo_saluta", Component.translatable(K + "opzione.saluta"), 6));
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		Agriturismo.Ospiti o = id.equals("agriturismo_saluta") ? ospite(p, r) : null;
		if (o == null) {
			return null;
		}
		o.salutati = true;
		salva(p.level().getServer());
		return Dialogue.say(npc, r, p, o.digiuni > 0 ? "agriturismo.digiuno" : "agriturismo.contento", null).map(DialogueOptions.Reply::of).orElse(null);
	}
}
