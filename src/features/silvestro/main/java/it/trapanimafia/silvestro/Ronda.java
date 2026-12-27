package it.trapanimafia.silvestro;

import it.trapanimafia.civic.Verbali;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.economy.Money;
import it.trapanimafia.personaggi.Accessorio;
import it.trapanimafia.provincia.Piazze;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.compra.Disegno;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Abito;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.sanita.Custodi;
import it.trapanimafia.silvestro.Bilancio.Che;
import it.trapanimafia.silvestro.Catalogo.Prodotto;
import it.trapanimafia.silvestro.Controlli.Esito;
import it.trapanimafia.world.CityTerrain;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The two of the Polizia Municipale who come when one lets off what the ordinance forbids (phase 31 [CB-27]): they walk up, they show the ordinance, and one can give them what one has, or start a discussion. Nobody raises their voice, nobody
 * is taken away. They walk about in the middle of Trapani too, on those nights, and whoever carries something without a label can give it to them. Server thread.
 */
final class Ronda implements DialogueOptions.Provider {
	private static final String T = "trapani_mafia.silvestro.ronda.", KIND = "ronda_botti";

	/** They are on their way to somebody, or with them. */
	private static final class Visita {
		private final long arriva;
		private final String comune;
		private int[] posto;
		private boolean letta;
		private long parte = Long.MAX_VALUE;
		private Esito esito;

		private Visita(long when, String town) {
			arriva = when;
			comune = town;
		}
	}

	private static final Map<UUID, Visita> VISITE = new HashMap<>();
	private static final Map<UUID, Integer> ACCESI = new HashMap<>();
	/** Beyond this one has gone. */
	private static final double PERSO = 60;
	/** Where the pairs stand in Trapani: the square, Via Garibaldi, the Corso, the Borgo by the Sanctuary. */
	static final int[][] GIRO = {{352, -92}, {-78, -7}, {-573, 187}, {2480, -130}};

	private Ronda() {
	}

	static void clear() {
		VISITE.clear();
		ACCESI.clear();
	}

	static void register() {
		DialogueOptions.register(new Ronda());
		Custodi.veduta("ronda", 70, 14);
		Botti.quandoAcceso((p, what, at) -> {
			long day = Libretto.giorno(p);
			Bilancio.segna(p.level().getServer(), day, Che.ACCESO, 1);
			String town = Libretto.comune(p);
			if (!Ordinanza.vieta(what, town, day, Luogo.isolato(at.x, at.z))) {
				return;
			}
			Bilancio.segna(p.level().getServer(), day, Che.VIETATO, 1);
			int before = ACCESI.merge(p.getUUID(), 1, Integer::sum) - 1;
			if (p.isCreative() || VISITE.containsKey(p.getUUID())) {
				return;
			}
			int[] middle = Piazze.centro(town);
			double far = middle == null ? Controlli.CENTRO : Math.hypot(at.x - middle[0], at.z - middle[1]);
			if (p.getRandom().nextDouble() < Controlli.viene(before, far, what.botto())) {
				VISITE.put(p.getUUID(), new Visita(p.level().getGameTime() + 160 + p.getRandom().nextInt(220), town));
			}
		});
		Pagine.register(KIND, new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				Visita v = VISITE.get(p.getUUID());
				return v == null ? null : Ronda.pagina(v.comune, Annali.di(p), addosso(p).size(), v.esito);
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				Visita v = VISITE.get(p.getUUID());
				if (v != null && v.esito == null && (action.equals("consegna") || action.equals("discute"))) {
					conclude(p, v, action.equals("discute"));
				}
			}
		});
	}

	/** What they have to say. {@code how} once it is over. */
	static Pagina pagina(String town, Diario d, int carried, Esito how) {
		Comuni.Profilo c = Comuni.of(town);
		String name = c == null ? "Trapani" : c.nome();
		int w = Disegno.LARGO;
		Disegno p = new Disegno(70).pieno(0, 0, w, 70, 0x18203A).pieno(0, 50, w, 70, 0x2C3348);
		for (int k = 0; k < 2; k++) { // the two of them under a lamp
			int x = 62 + 40 * k;
			p.pieno(x - 9, 30, x + 9, 58, 0x27457A).pieno(x - 9, 40, x + 9, 42, 0xF1F0EA).pieno(x - 5, 17, x + 5, 29, 0xD6A07A).pieno(x - 7, 12, x + 7, 17, 0xF1F0EA).pieno(x - 7, 16, x + 7, 18, 0x1C2A4A).pieno(x - 7, 58, x - 1, 69, 0x1C2A4A).pieno(x + 1, 58, x + 7, 69, 0x1C2A4A);
		}
		p.pieno(112, 36, 124, 50, 0xFBF8EE).pieno(114, 39, 122, 40, 0xA9A290).pieno(114, 43, 122, 44, 0xA9A290).pieno(114, 46, 119, 47, 0xC8362E).pieno(150, 6, 153, 60, 0x8E969B).pieno(142, 4, 161, 8, 0x8E969B).pieno(145, 8, 158, 11, 0xFFE9A8);
		Pagina.Penna q = new Pagina.Penna().titolo(Component.translatable(T + "titolo")).disegno(p);
		if (how != null) {
			return (how == Esito.AVVISO ? q.buono(Component.translatable(T + "avviso.fatto")) : q.male(Component.translatable(T + "multa.fatta", Money.format(Ordinanza.multa(town, Math.max(1, d.multe()))))))
					.testo(Component.translatable(T + "saluto")).pagina("botti/ronda");
		}
		q.testo(Component.translatable(T + "dice", name)).dato(Component.translatable(T + "addosso"), Component.literal(Integer.toString(carried)));
		if (Controlli.fanno(d, false) == Esito.AVVISO) {
			q.piccolo(Component.translatable(T + "prima_volta"));
		} else {
			q.avviso(Component.translatable(T + "gia_detto", Money.format(Ordinanza.multa(town, Controlli.volta(d)))));
		}
		return q.tasto(Component.translatable(T + "consegna"), KIND + ":consegna").tasto(Component.translatable(T + "discute"), KIND + ":discute").pagina("botti/ronda");
	}

	/** What somebody carries that the ordinance forbids, or that has no label. */
	private static List<Integer> addosso(ServerPlayer p) {
		List<Integer> out = new ArrayList<>();
		for (int k = 0; k < p.getInventory().getContainerSize(); k++) {
			ItemStack s = p.getInventory().getItem(k);
			if (s.is(SilvestroFeature.ANONIMO) || s.getItem() instanceof BottoItem b && b.prodotto().vietato()) {
				out.add(k);
			}
		}
		return out;
	}

	private static void conclude(ServerPlayer p, Visita v, boolean argues) {
		long day = Libretto.giorno(p);
		v.esito = Controlli.fanno(Annali.di(p), argues);
		List<Integer> all = addosso(p);
		all.forEach(k -> p.getInventory().setItem(k, ItemStack.EMPTY));
		if (!all.isEmpty()) {
			Bilancio.segna(p.level().getServer(), day, Che.SEQUESTRO, all.size());
		}
		if (v.esito == Esito.AVVISO) {
			Annali.cambia(p, Diario::avvisato);
		} else {
			long amount = Ordinanza.multa(v.comune, Controlli.volta(Annali.di(p)));
			Annali.cambia(p, Diario::multato);
			Annali.stima(p, argues ? -2 : -1);
			Bilancio.segna(p.level().getServer(), day, Che.MULTA, 1);
			Comuni.Profilo town = Comuni.of(v.comune);
			Verbali.issue(p, "botti", town == null ? "Trapani" : town.nome(), amount, "trapani_mafia.controparte.polizia_municipale", "vigili");
		}
		v.parte = p.level().getGameTime() + 140;
	}

	private static String chiave(UUID who, int k) {
		return "ronda/" + who.toString().substring(0, 8) + k;
	}

	private static void finisce(UUID who) {
		VISITE.remove(who);
		for (int k = 0; k < 2; k++) {
			Custodi.lascia(chiave(who, k));
		}
	}

	/** Every second. */
	static void tick(ServerLevel city, long day, double hour) {
		long now = city.getGameTime();
		for (Map.Entry<UUID, Visita> one : Map.copyOf(VISITE).entrySet()) {
			ServerPlayer p = city.getServer().getPlayerList().getPlayer(one.getKey());
			Visita v = one.getValue();
			if (p == null || p.level() != city || now > v.parte) {
				finisce(one.getKey());
				continue;
			}
			if (now < v.arriva) {
				continue;
			}
			if (v.posto == null) { // from behind, round a corner
				double a = Math.toRadians(p.getYRot() + 150);
				v.posto = new int[] {(int) Math.floor(p.getX() - Math.sin(a) * 26), (int) Math.floor(p.getZ() + Math.cos(a) * 26)};
				p.sendOverlayMessage(Component.translatable(T + "arrivano").withStyle(ChatFormatting.YELLOW));
				continue;
			}
			double far = Math.hypot(p.getX() - v.posto[0], p.getZ() - v.posto[1]);
			if (v.esito == null && far > PERSO) { // one has gone: the ticket goes by post
				p.sendSystemMessage(Component.translatable(T + "via").withStyle(ChatFormatting.RED));
				conclude(p, v, true);
				finisce(one.getKey());
				continue;
			}
			if (v.letta && v.esito == null && far > 14) {
				conclude(p, v, true);
			}
			if (!v.letta && far > 6) {
				double k = Math.min(1, 8 / far);
				v.posto = new int[] {(int) Math.floor(v.posto[0] + (p.getX() - v.posto[0]) * k), (int) Math.floor(v.posto[1] + (p.getZ() - v.posto[1]) * k)};
			}
			CittadinoEntity first = null;
			for (int k = 0; k < 2; k++) {
				CittadinoEntity e = vigile(city, chiave(one.getKey(), k), v.posto[0] + k, v.posto[1] + k, it.trapanimafia.armi.Largo.verso(p.getX() - v.posto[0], p.getZ() - v.posto[1]), k);
				first = k == 0 ? e : first;
			}
			if (!v.letta && first != null && far < 9) {
				v.letta = true;
				Pagine.mostra(p, KIND + ":");
			}
		}
		if (Controlli.pattuglie(day, hour) == 0) {
			ACCESI.clear();
			return;
		}
		for (int n = 0; n < Controlli.pattuglie(day, hour); n++) { // the pairs in the middle of the town
			int[] at = GIRO[n];
			if (!Custodi.vicino(city, at[0], CityTerrain.standY(at[0], at[1]), at[1])) {
				continue;
			}
			int step = (int) (now / 700 % 4), x = at[0] + new int[] {0, 6, 6, 0}[step], z = at[1] + new int[] {0, 0, 5, 5}[step];
			for (int k = 0; k < 2; k++) {
				vigile(city, "ronda/giro" + n + k, x + k, z + k, step, k + 2);
			}
		}
	}

	private static CittadinoEntity vigile(ServerLevel city, String key, int x, int z, int way, int k) {
		return Custodi.tiene(city, key, 14_000, r -> Custodi.ADULTI.test(r) && r.identity().age() >= 26 && r.identity().age() <= 60, x, CityTerrain.standY(x, z), z, way, Abito.VIGILE, Accessorio.BERRETTO_VIGILE, k == 1 ? Accessorio.TACCUINO : null,
				k == 1 ? Gesto.SCRIVE : k > 1 ? Gesto.MANI_DIETRO : null);
	}

	// ------------------------------------------------------------------ somebody speaks to them

	private static boolean loro(Resident r) {
		String key = Custodi.chiave(r.id());
		return key != null && key.startsWith("ronda/");
	}

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		if (!loro(r)) {
			return;
		}
		if (VISITE.get(p.getUUID()) instanceof Visita v && v.letta && v.esito == null) {
			out.add(new DialogueOptions.Option("ronda_botti/foglio", Component.translatable(T + "opzione.foglio"), 0));
		}
		if (Abusivo.porta(p)) {
			out.add(new DialogueOptions.Option("ronda_botti/anonimo", Component.translatable(T + "opzione.anonimo"), 1));
		}
		if (Abusivo.visto(p)) {
			out.add(new DialogueOptions.Option("ronda_botti/segnala", Component.translatable(T + "opzione.segnala"), 2));
		}
		out.add(new DialogueOptions.Option("ronda_botti/ordinanza", Component.translatable(T + "opzione.ordinanza"), 3));
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		if (!id.startsWith("ronda_botti/") || !loro(r)) {
			return null;
		}
		switch (id.substring(12)) {
			case "foglio" -> it.trapanimafia.core.TrapaniScheduler.later(8, server -> Pagine.mostra(p, KIND + ":"));
			case "anonimo" -> {
				Abusivo.consegna(p);
				return new DialogueOptions.Reply(Spoken.key(T + "anonimo.grazie"), true);
			}
			case "segnala" -> {
				Abusivo.segnala(p);
				return new DialogueOptions.Reply(Spoken.key(T + "segnala.grazie"), true);
			}
			default -> it.trapanimafia.core.TrapaniScheduler.later(8, server -> Pagine.mostra(p, Libretto.LIBRO + ":ordinanza"));
		}
		return new DialogueOptions.Reply(Spoken.key(T + "ecco"), true);
	}

	/** Whether that point is where a pair walks about now. */
	static boolean vicina(ServerLevel city, Vec3 at, long day, double hour) {
		for (int n = 0; n < Controlli.pattuglie(day, hour); n++) {
			if (Math.hypot(at.x - GIRO[n][0], at.z - GIRO[n][1]) < 60) {
				return true;
			}
		}
		return false;
	}
}
