package it.trapanimafia.quotidiano.ritorno;

import com.mojang.serialization.Codec;
import it.trapanimafia.core.Scelte;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.factions.FactionsFeature;
import it.trapanimafia.factions.Profile;
import it.trapanimafia.justice.InIstituto;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.quotidiano.Vita;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.compra.Disegno;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.sanita.Custodi;
import it.trapanimafia.world.CityTerrain;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * The visit and the coming home (phase 32 [NC2-21, NC2-22]): a table, a clock, half an hour that goes by like the others. Somebody comes who has not given up on you; one talks of home, of work, of what one will do. A friend who is in the game may
 * be asked, and may say no. Nothing is handed over and nothing is sent: what one says is chosen from what there is to say. At the gate, on the last day, somebody waits. Server thread.
 */
public final class Colloqui implements InIstituto.Visite, DialogueOptions.Provider {
	static final String FOGLIO = "colloquio", K = "trapani_mafia.colloquio.";
	private static final AttachmentType<Promessa> PROMESSA = AttachmentRegistry.create(TrapaniIds.id("promessa_colloquio"), b -> b.persistent(Promessa.CODEC).copyOnDeath());
	private static final AttachmentType<Integer> VISITE = AttachmentRegistry.create(TrapaniIds.id("visite_ricevute"), b -> b.persistent(Codec.INT).copyOnDeath());
	/** Every how many seconds of the sentence there is a visit, after the first; how long one lasts. */
	private static final int OGNI = 180, DURA = 75, BATTUTE = 3;
	/** What there is to talk of; how many things each topic has to say; how many sentences friends have. */
	static final List<String> TEMI = List.of("casa", "lettera", "lavoro");
	static final int VARIANTI = 3, FRASI = 6;

	/** Somebody's sentence, as far as the visits go. */
	private static final class Pena {
		int intera, prossima = -1, scade = -1;
		UUID chi;
		final Set<String> detti = new HashSet<>();
		/** With a friend: who, how many things have been said. */
		UUID amico;
		int battute;
	}

	private static final Map<UUID, Pena> ORA = new HashMap<>();
	/** Who waits at the gate, for whom, until when. */
	private static final Map<UUID, Long> ALLA_PORTA = new HashMap<>();
	private static final Map<UUID, UUID> CHI_ASPETTA = new HashMap<>();
	private static final Map<UUID, BlockPos> DOVE = new HashMap<>();

	private Colloqui() {
	}

	public static void register() {
		PROMESSA.identifier();
		VISITE.identifier();
		Colloqui one = new Colloqui();
		InIstituto.visite = one;
		DialogueOptions.register(one);
		EconomyService.CONTABILI.add((p, cents, reason) -> lavora(p, cents, reason));
		Pagine.register(FOGLIO, new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				Pena a = ORA.get(p.getUUID());
				Resident r = a == null || a.chi == null ? null : ResidentsFeature.resident(a.chi);
				return a == null || a.scade < 0 ? null : foglio(r == null ? Component.translatable(K + "zia") : Component.literal(r.identity().firstName()), a.detti, about, promessa(p), a.scade, amici(p));
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				Pena a = ORA.get(p.getUUID());
				if (a == null || a.scade < 0) {
					Pagine.chiudi(p);
				} else if (TEMI.contains(action)) {
					a.detti.add(action);
					Pagine.apri(p, FOGLIO + ":" + action + "/" + Math.floorMod(p.getUUID().hashCode() + p.getAttachedOrElse(VISITE, 0), VARIANTI));
				} else if (action.startsWith("prometto/")) {
					promette(p, a, action.substring(9));
					Pagine.apri(p, FOGLIO + ":promessa/" + action.substring(9));
				} else if (action.startsWith("amico/")) {
					invita(p, UUID.fromString(action.substring(6)));
				}
			}
		});
	}

	public static void clear() {
		ORA.clear();
		ALLA_PORTA.clear();
		CHI_ASPETTA.clear();
		DOVE.clear();
	}

	static Promessa promessa(ServerPlayer p) {
		return p.getAttached(PROMESSA);
	}

	// ------------------------------------------------------------------ the visits

	@Override
	public void secondo(ServerPlayer p, int left) {
		Pena a = ORA.computeIfAbsent(p.getUUID(), k -> new Pena());
		if (a.intera < left) { // a new sentence
			a.intera = left;
			a.prossima = left < 60 ? -1 : Math.max(40, left / 2);
			a.scade = -1;
		}
		if (a.scade > 0 && --a.scade == 0) {
			a.scade = -1;
			a.amico = null;
			Pagine.chiudi(p);
			Vita.scrive(p, ChatFormatting.GRAY, "colloquio.finito");
		}
		if (a.prossima > 0 && left <= a.prossima) {
			a.prossima = left - OGNI > 20 ? left - OGNI : -1;
			a.scade = Math.min(DURA, left - 1);
			a.detti.clear();
			a.battute = 0;
			a.chi = chi(p);
			p.setAttached(VISITE, p.getAttachedOrElse(VISITE, 0) + 1);
			Vita.scrive(p, ChatFormatting.AQUA, "colloquio.arriva");
			Pagine.mostra(p, FOGLIO + ":");
		}
	}

	/** Whoever likes this player best; nobody of the families one should stay away from. */
	private static UUID chi(ServerPlayer p) {
		return ResidentsFeature.census() == null ? null : ResidentsFeature.census().residents().stream().filter(r -> r.alive && r.faction.isEmpty() && r.identity().age() >= 18 && r.relation(p.getUUID()).affinity > 5)
				.max(Comparator.comparingInt((Resident r) -> r.relation(p.getUUID()).affinity).thenComparing(Resident::id)).map(Resident::id).orElse(null);
	}

	private static List<ServerPlayer> amici(ServerPlayer p) {
		return p.level().getServer().getPlayerList().getPlayers().stream().filter(o -> o != p && !InIstituto.dentro(o)).limit(4).toList();
	}

	/** The room: a table, two chairs, a window, a clock that goes. Of no real place. */
	private static Disegno sala(int left) {
		Disegno d = new Disegno(62);
		d.pieno(0, 0, 180, 62, 0xD9D4C6).pieno(0, 46, 180, 62, 0xA9A08E).pieno(18, 8, 58, 34, 0xBFD3DC).linea(0x8C8674, 38, 8, 38, 34).linea(0x8C8674, 18, 21, 58, 21).cornice(18, 8, 58, 34, 0x8C8674);
		d.pieno(62, 40, 118, 43, 0x8A6A48).pieno(66, 43, 69, 56, 0x6B5138).pieno(111, 43, 114, 56, 0x6B5138).pieno(48, 36, 58, 48, 0x5F7486).pieno(122, 36, 132, 48, 0x5F7486);
		int cx = 150, cy = 19;
		d.poligono(0xF7F4EA, cx - 11, cy - 5, cx - 5, cy - 11, cx + 5, cy - 11, cx + 11, cy - 5, cx + 11, cy + 5, cx + 5, cy + 11, cx - 5, cy + 11, cx - 11, cy + 5);
		double m = (DURA - left) / (double) DURA * Math.PI * 2;
		return d.linea(0x33363B, cx, cy, cx + (int) Math.round(Math.sin(m) * 8), cy - (int) Math.round(Math.cos(m) * 8)).linea(0x33363B, cx, cy, cx + 4, cy - 3);
	}

	/** Pure but for the names. */
	static Pagina foglio(Component who, Set<String> said, String about, Promessa promise, int left, List<ServerPlayer> friends) {
		Pagina.Penna w = new Pagina.Penna().titolo(Component.translatable(K + "titolo")).disegno(sala(left)).piccolo(Component.translatable(K + "tempo", left));
		w.testo(about.isEmpty() ? Component.translatable(K + "saluto", who) : about.startsWith("promessa/") ? Component.translatable(K + "promessa." + about.substring(9) + ".risposta", who) : Component.translatable(K + about.replace('/', '.'), who)).riga();
		for (String t : TEMI) {
			if (!said.contains(t)) {
				w.tasto(Component.translatable(K + "tasto." + t), FOGLIO + ":" + t);
			}
		}
		if (promise == null || !promise.aperta()) {
			if (said.size() >= 2) {
				w.riga().testo(Component.translatable(K + "prometti", who));
				for (String c : List.of(Promessa.ONESTO, Promessa.SCUSE, Promessa.LAVORO)) {
					w.tasto(Component.translatable(K + "promessa." + c), FOGLIO + ":prometto/" + c);
				}
			}
		} else {
			w.piccolo(Component.translatable(K + "promessa_fatta", Component.translatable(K + "promessa." + promise.cosa())));
		}
		if (!friends.isEmpty()) {
			w.riga();
			for (ServerPlayer f : friends) {
				w.tasto(Component.translatable(K + "tasto.amico", f.getGameProfile().name()), FOGLIO + ":amico/" + f.getUUID());
			}
		}
		return w.pagina(FOGLIO);
	}

	private static void promette(ServerPlayer p, Pena a, String what) {
		Promessa had = promessa(p);
		if (had != null && had.aperta()) {
			return;
		}
		UUID to = null;
		if (what.equals(Promessa.SCUSE)) { // to whoever has most against them
			to = ResidentsFeature.census().residents().stream().filter(r -> r.alive && r.faction.isEmpty() && !r.profession().lawEnforcement() && r.relation(p.getUUID()).affinity < 0).min(Comparator.comparingInt((Resident r) -> r.relation(p.getUUID()).affinity).thenComparing(Resident::id))
					.map(Resident::id).orElse(null);
			if (to == null) {
				what = Promessa.LAVORO;
			}
		}
		p.setAttached(PROMESSA, new Promessa(what, a.chi == null ? "" : a.chi.toString(), to == null ? "" : to.toString(), -1, 0, ""));
	}

	// ------------------------------------------------------------------ a friend who is in the game

	private static void invita(ServerPlayer p, UUID who) {
		Pena a = ORA.get(p.getUUID());
		ServerPlayer f = p.level().getServer().getPlayerList().getPlayer(who);
		if (a == null || f == null || a.amico != null) {
			return;
		}
		Pagine.chiudi(p);
		Vita.scrive(p, ChatFormatting.GRAY, "colloquio.chiesto", f.getGameProfile().name());
		UUID me = p.getUUID();
		Scelte.chiedi(f, Component.translatable(K + "titolo"), Component.translatable(K + "invito", p.getGameProfile().name()), List.of(new Scelte.Opzione(Component.translatable(K + "invito.si"), friend -> {
			ServerPlayer inside = friend.level().getServer().getPlayerList().getPlayer(me);
			Pena now = inside == null ? null : ORA.get(me);
			if (now == null || now.scade < 0) {
				Vita.scrive(friend, ChatFormatting.GRAY, "colloquio.troppo_tardi");
				return;
			}
			now.amico = friend.getUUID();
			now.battute = 0;
			parla(friend, inside);
		}), Scelte.Opzione.esce(Component.translatable(K + "invito.no"), friend -> {
			if (friend.level().getServer().getPlayerList().getPlayer(me) instanceof ServerPlayer inside) {
				Vita.scrive(inside, ChatFormatting.GRAY, "colloquio.non_puo", friend.getGameProfile().name());
			}
		})));
	}

	/** One of the two says something, out of what there is to say; then the other. */
	private static void parla(ServerPlayer speaks, ServerPlayer hears) {
		ServerPlayer inside = InIstituto.dentro(speaks) ? speaks : hears;
		Pena a = ORA.get(inside.getUUID());
		if (a == null || a.scade < 0 || a.amico == null || a.battute >= BATTUTE * 2) {
			for (ServerPlayer p : List.of(speaks, hears)) {
				Vita.scrive(p, ChatFormatting.GRAY, "colloquio.saluti");
			}
			return;
		}
		String side = speaks == inside ? "dentro." : "fuori.";
		List<Scelte.Opzione> out = new ArrayList<>();
		for (int k = 0; k < 3; k++) {
			int n = Math.floorMod(a.battute * 2 + k * 2 + (int) (speaks.getUUID().getLeastSignificantBits() & 3), FRASI);
			UUID other = hears.getUUID();
			out.add(new Scelte.Opzione(Component.translatable(K + side + n), who -> {
				if (who.level().getServer().getPlayerList().getPlayer(other) instanceof ServerPlayer there) {
					a.battute++;
					for (ServerPlayer p : List.of(who, there)) {
						p.sendSystemMessage(Component.translatable(K + "dice", who.getGameProfile().name(), Component.translatable(K + side + n)).withStyle(ChatFormatting.AQUA));
					}
					parla(there, who);
				}
			}));
		}
		UUID there = hears.getUUID();
		out.add(Scelte.Opzione.basta(who -> {
			a.battute = BATTUTE * 2;
			if (who.level().getServer().getPlayerList().getPlayer(there) instanceof ServerPlayer other) {
				parla(who, other);
			}
		}));
		Scelte.chiedi(speaks, Component.translatable(K + "titolo"), Component.translatable(K + "davanti", hears.getGameProfile().name()), out);
	}

	// ------------------------------------------------------------------ outside

	@Override
	public void uscita(ServerPlayer p, BlockPos gate) {
		Pena a = ORA.remove(p.getUUID());
		Pagine.chiudi(p);
		Promessa had = promessa(p);
		if (had != null && had.aperta()) {
			p.setAttached(PROMESSA, had.fuori(Vita.giorno(p), InIstituto.reati(p)));
			Resident to = had.verso().isEmpty() ? null : ResidentsFeature.resident(UUID.fromString(had.verso()));
			Vita.scrive(p, ChatFormatting.GOLD, "colloquio.promessa." + had.cosa() + ".ora", to == null ? "" : to.fullName(), had.restano(Vita.giorno(p)));
			if (to != null && to.home() != null) {
				Pagine.portami(p, Component.literal(to.fullName()), to.home().doorX(), to.home().doorZ());
			}
		}
		if (a != null && a.chi != null && gate != null) {
			CHI_ASPETTA.put(p.getUUID(), a.chi);
			ALLA_PORTA.put(p.getUUID(), p.level().getGameTime() + 20 * 40);
			DOVE.put(p.getUUID(), gate);
		}
	}

	/** Every second: who waits at the gate; how the promises stand. */
	public static void secondo(ServerLevel city, long day) {
		for (Map.Entry<UUID, Long> e : Map.copyOf(ALLA_PORTA).entrySet()) {
			ServerPlayer p = city.getServer().getPlayerList().getPlayer(e.getKey());
			Resident r = ResidentsFeature.resident(CHI_ASPETTA.get(e.getKey()));
			String key = "fuori_istituto/" + e.getKey();
			if (p == null || r == null || city.getGameTime() > e.getValue()) {
				ALLA_PORTA.remove(e.getKey());
				Custodi.lascia(key);
				continue;
			}
			BlockPos g = DOVE.get(e.getKey());
			int x = g.getX() + 2, z = g.getZ() + 1;
			boolean first = Custodi.chi(key) == null;
			CittadinoEntity who = Custodi.tieni(city, key, r, x, CityTerrain.standY(x, z), z, 3, null, null, null, null);
			if (who != null && who.distanceTo(p) < 6) {
				who.face(p, 40);
				if (first || city.getGameTime() % 200 < 20) {
					who.gesture(Gesto.ABBRACCIA);
					Vita.dice(who, "colloquio.alla_porta." + p.getRandom().nextInt(3));
				}
			}
		}
		if (city.getGameTime() % 100 >= 20) {
			return;
		}
		for (ServerPlayer p : city.players()) {
			Promessa had = promessa(p);
			if (had != null && had.aperta() && had.dal() >= 0) {
				String now = had.guarda(day, InIstituto.reati(p));
				if (!now.isEmpty()) {
					chiude(p, had, now);
				}
			}
		}
	}

	private static void chiude(ServerPlayer p, Promessa had, String how) {
		p.setAttached(PROMESSA, had.finita(how));
		Resident r = had.aChi().isEmpty() ? null : ResidentsFeature.resident(UUID.fromString(had.aChi()));
		Component from = r == null ? Component.translatable(K + "zia") : Component.literal(r.fullName());
		PhoneService.notify(p, from, r == null ? "zia" : r.id().toString(), Component.translatable(K + "promessa." + had.cosa() + "." + how));
		boolean kept = how.equals(Promessa.MANTENUTA);
		Vita.affetto(p, r, kept ? 8 : -4);
		if (kept) {
			FactionsFeature.setProfile(p, FactionsFeature.profile(p).withReputation(Profile.CITY, 3));
		}
	}

	/** An honest day's pay: the promise to find some work is kept. */
	private static void lavora(ServerPlayer p, long cents, String reason) {
		Promessa had = cents > 0 && (reason.contains("turno") || reason.contains("lavoro") || reason.contains("stipendio") || reason.contains("paga") || reason.contains("salario")) ? promessa(p) : null;
		if (had != null && had.aperta() && had.dal() >= 0 && had.cosa().equals(Promessa.LAVORO) && had.guarda(Vita.giorno(p), InIstituto.reati(p)).isEmpty()) {
			chiude(p, had, Promessa.MANTENUTA);
		}
	}

	private static boolean deve(ServerPlayer p, Resident r) {
		Promessa had = promessa(p);
		return had != null && had.aperta() && had.dal() >= 0 && had.cosa().equals(Promessa.SCUSE) && had.verso().equals(r.id().toString());
	}

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		if (deve(p, r)) {
			out.add(new DialogueOptions.Option("chiedo_scusa", Component.translatable(K + "scuse"), 1));
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		if (!id.equals("chiedo_scusa") || !deve(p, r)) {
			return null;
		}
		Vita.affetto(p, r, 12);
		chiude(p, promessa(p), Promessa.MANTENUTA);
		return new DialogueOptions.Reply(Spoken.key(K + "scuse." + Math.floorMod(r.id().getLeastSignificantBits(), 3L)), true);
	}
}
