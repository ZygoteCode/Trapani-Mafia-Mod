package it.trapanimafia.armi;

import it.trapanimafia.armi.Associazioni.Esito;
import it.trapanimafia.armi.Associazioni.Quale;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.personaggi.Accessorio;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Abito;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.sanita.Custodi;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import it.trapanimafia.world.live.Pieces;
import it.trapanimafia.world.live.SetUps;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The table before the town hall of Trapani on Saturday afternoons (phase 29 [AR-42]): somebody of each association, somebody of the town between them with a folder, a few people who listen. They speak in turn; whoever plays may propose one
 * thing, once. Server thread.
 */
final class Tavolo {
	/** The table stands so many steps out of the gate, those who listen some more. */
	private static final int FUORI = 9, PUBBLICO = 6;
	private static final double VEDE = 80, SENTE = 26;
	private static final Map<UUID, Integer> DETTO = new HashMap<>();
	private static long parlato;
	private static int[] soglia;

	private Tavolo() {
	}

	static void clear() {
		DETTO.clear();
		parlato = 0;
	}

	/** Before the gate of the town hall: {x, z, the way out}; null while the map has not been read. */
	static synchronized int[] soglia() {
		if (soglia == null) {
			int[] middle = it.trapanimafia.provincia.Piazze.centro("trapani");
			CityRepository.Loaded l = middle == null ? null : CityRepository.ready(middle[0], middle[1]);
			if (l != null) {
				soglia = it.trapanimafia.world.guide.Luoghi.vicini(l, middle[0], middle[1], 900, k -> k == PoiKind.TOWNHALL).stream().findFirst().map(p -> Largo.soglia(l, p)).orElse(null);
			}
		}
		return soglia;
	}

	/** A column of the place: {@code u} to the right of who comes out, {@code v} out of the gate. */
	static int[] punto(int u, int v) {
		int[] s = soglia();
		int dx = s[2] == 1 ? 1 : s[2] == 3 ? -1 : 0, dz = s[2] == 2 ? 1 : s[2] == 0 ? -1 : 0;
		return new int[] {s[0] + dx * v - dz * u, s[1] + dz * v + dx * u};
	}

	/** Who sits at it and who stands before it: their part, where, which way they look: 0 out of the gate, 2 towards it. */
	record Posto(String parte, int u, int v, int turno) {
	}

	static List<Posto> gente() {
		List<Posto> out = new ArrayList<>(List.of(new Posto("alba", -2, FUORI - 1, 0), new Posto("comune", 0, FUORI - 1, 0), new Posto("zampa", 2, FUORI - 1, 0)));
		for (int k = 0; k < PUBBLICO; k++) {
			out.add(new Posto("pubblico/" + k, k % 3 * 2 - 2 + k / 3, FUORI + 4 + k / 3 * 2, 2));
		}
		return out;
	}

	private static int way(int turn) {
		return soglia()[2] + turn & 3;
	}

	private static SetUps.SetUp cosa(String id, String piece, int u, int v, int turn) {
		int[] at = punto(u, v);
		return new SetUps.SetUp("tavolo/" + id, at[0], at[1], 16.4, 19.4, () -> new Pieces().add(piece, at[0], CityTerrain.standY(at[0], at[1]), at[1], way(turn)).blocks()).vicino(1);
	}

	/** The tables with their cloth, the chairs behind them, the two leaflets. */
	static List<SetUps.SetUp> cose() {
		List<SetUps.SetUp> out = new ArrayList<>();
		for (int u = -2; u <= 2; u++) {
			out.add(cosa("tavolo" + u, "tavolo_bianco", u, FUORI, 0));
		}
		for (int u = -2; u <= 2; u += 2) {
			out.add(cosa("sedia" + u, "sedia_moderna", u, FUORI - 1, 0));
		}
		out.add(cosa("alba", "cavalletto_alba", -5, FUORI, 0));
		out.add(cosa("zampa", "cavalletto_zampa", 5, FUORI, 0));
		return out;
	}

	static void register() {
		SetUps.register((long day, int x0, int z0, int side) -> {
			int[] middle = it.trapanimafia.provincia.Piazze.centro("trapani");
			if (!Parte.CACCIA.acceso() || !Associazioni.tavolo(day) || middle == null || middle[0] < x0 - 1_000 || middle[0] >= x0 + side + 1_000 || middle[1] < z0 - 1_000 || middle[1] >= z0 + side + 1_000) {
				return List.of();
			}
			if (soglia() == null) {
				return CityRepository.ready(middle[0], middle[1]) == null ? null : List.of();
			}
			return cose().stream().filter(s -> s.x() >= x0 && s.x() < x0 + side && s.z() >= z0 && s.z() < z0 + side).toList();
		});
		Pagine.register("tavolo_armi", new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				long day = Carte.giorno(p);
				Integer said = DETTO.get(p.getUUID());
				if (said != null) {
					return PaginaSedi.verbale(Associazioni.tema(day), said);
				}
				return PaginaSedi.tavolo(Associazioni.tema(day), Associazioni.ordine(day), Carte.socio(p).tavolo() == day);
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				if (action.startsWith("propone/") && action.length() == 9) {
					propone(p, action.charAt(8) - '0');
				}
			}
		});
		UseEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
			if (hand != InteractionHand.MAIN_HAND || !(player instanceof ServerPlayer p) || p.isSecondaryUseActive() || !(entity instanceof CittadinoEntity c) || c.resident() == null) {
				return InteractionResult.PASS;
			}
			String key = Custodi.chiave(c.resident().id());
			if (key == null || !key.startsWith("tavolo/")) {
				return InteractionResult.PASS;
			}
			c.face(p, 60);
			if (key.equals("tavolo/comune")) {
				if (Carte.socio(p).tavolo() != Carte.giorno(p)) {
					DETTO.remove(p.getUUID());
				}
				Pagine.mostra(p, "tavolo_armi:");
			} else {
				String who = key.substring(7);
				Spoken.key(Associazioni.T + (who.startsWith("pubblico") ? "pubblico." + Math.floorMod(c.resident().id().hashCode(), 4) : Associazioni.tema(Carte.giorno(p)) + "." + who + ".1")).aloud(c, 90);
			}
			return InteractionResult.SUCCESS_SERVER;
		});
	}

	static void porta(ServerPlayer p) {
		int[] at = soglia();
		if (at == null) {
			int[] middle = it.trapanimafia.provincia.Piazze.centro("trapani");
			Pagine.portami(p, Associazioni.t("tavolo"), middle[0], middle[1]);
		} else {
			int[] q = punto(0, FUORI + 2);
			Pagine.portami(p, Associazioni.t("tavolo"), q[0], q[1]);
		}
	}

	private static void propone(ServerPlayer p, int k) {
		long day = Carte.giorno(p);
		Socio s = Carte.socio(p);
		if (k < 0 || k >= Associazioni.PROPOSTE || s.tavolo() == day || !Associazioni.tavolo(day, Carte.ora(p))) {
			return;
		}
		Esito how = Associazioni.esito(k);
		DETTO.put(p.getUUID(), k);
		Carte.salva(p, s.siede(day, how == Esito.FIRMA));
		for (Quale q : Quale.values()) {
			CittadinoEntity e = chi(q.id());
			if (e != null) {
				boolean no = how == (q == Quale.ALBA ? Esito.ALBA_NO : Esito.ZAMPA_NO);
				e.gesture(no ? Gesto.NZU : how == Esito.FIRMA ? Gesto.TIMBRA : Gesto.APPLAUDE);
			}
		}
		p.level().playSound(null, p.blockPosition(), how == Esito.FIRMA ? ArmiSuoni.TIMBRO : ArmiSuoni.FOGLIO, SoundSource.PLAYERS, 0.8f, 1);
		if (how == Esito.FIRMA) {
			Sedi.stima(p, 2);
			p.sendSystemMessage(Component.translatable(Associazioni.T + "applauso").withStyle(ChatFormatting.GREEN));
		}
		Pagine.rinfresca(p, "tavolo_armi");
	}

	private static CittadinoEntity chi(String part) {
		UUID who = Custodi.chi("tavolo/" + part);
		return who == null ? null : ResidentsFeature.director().entityOf(who);
	}

	static void tick(ServerLevel city, long day, double hour) {
		if (!Associazioni.tavolo(day, hour) || soglia() == null) {
			return;
		}
		int[] mid = punto(0, FUORI);
		if (city.players().stream().noneMatch(p -> Math.hypot(p.getX() - mid[0], p.getZ() - mid[1]) < VEDE)) {
			return;
		}
		for (Posto o : gente()) {
			int[] at = punto(o.u, o.v);
			boolean town = o.parte.equals("comune"), listens = o.parte.startsWith("pubblico");
			int from = o.parte.equals("alba") ? 50 : o.parte.equals("zampa") ? 26 : 30, to = o.parte.equals("alba") ? 72 : o.parte.equals("zampa") ? 58 : 76;
			Custodi.tiene(city, "tavolo/" + o.parte, 5_000, r -> Custodi.ADULTI.test(r) && r.identity().age() >= from && r.identity().age() <= to, at[0], CityTerrain.standY(at[0], at[1]), at[1], way(o.turno), town ? Abito.ABITO_SCURO : null, o.parte.equals("alba") ? Accessorio.COPPOLA : null,
					town ? Accessorio.FASCICOLO : o.parte.equals("zampa") ? Accessorio.TACCUINO : null, listens && at[0] % 2 == 0 ? Gesto.BRACCIA_CONSERTE : null);
		}
		// one after the other: the hunters, the others, the one with the folder
		long now = city.getGameTime() / 20;
		if (now % 9 == 0 && now != parlato && city.players().stream().anyMatch(p -> Math.hypot(p.getX() - mid[0], p.getZ() - mid[1]) < SENTE)) {
			parlato = now;
			int turn = (int) Math.floorMod(now / 9, 5L);
			String who = turn == 4 ? "comune" : turn % 2 == 0 ? "alba" : "zampa", topic = Associazioni.tema(day);
			CittadinoEntity e = chi(who);
			if (e != null) {
				Spoken.key(Associazioni.T + (turn == 4 ? "comune." + Math.floorMod(now / 45, 3L) : topic + "." + who + "." + turn / 2)).aloud(e, 150);
				e.gesture(turn == 4 ? Gesto.ALT : Gesto.MANO_A_CARCIOFO);
			}
		}
	}
}
