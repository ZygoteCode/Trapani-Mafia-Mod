package it.trapanimafia.ombre;

import it.trapanimafia.core.TrapaniScheduler;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Abito;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.sanita.Custodi;
import it.trapanimafia.sanita.Malori;
import it.trapanimafia.sanita.Serd;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.gen.monument.ServizioDipendenze;
import it.trapanimafia.world.live.Pieces;
import it.trapanimafia.world.live.SetUps;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The course of the Tuesdays (phase 30 [DD-33]), in the room of the chairs: somebody who drives an ambulance teaches some people of the town what one does until it comes. On the floor there is a dummy. It costs nothing and there is no
 * mark. Whoever has done it has more time when it is their own turn, and their call is a clear one when it is somebody else's. Server thread.
 */
final class SeraCorso implements DialogueOptions.Provider {
	static final String T = "trapani_mafia.ombre.corso.", MAESTRA = "corso/maestra";
	private static final int ALLIEVI = 5;

	/**
	 * How far somebody has got this evening.
	 *
	 * @param sera  which of the evenings, {@code n} which thing of the first, or how many steps of the second are in their place
	 * @param detto what one has answered, or -1; in the second the step that was not the next one, or -1
	 */
	record Lezione(long giorno, int sera, int n, int detto) {
		boolean finita() {
			return n >= (sera == 0 ? Corso.COSE : Corso.PASSI);
		}
	}

	private static final Map<UUID, Lezione> LEZIONI = new HashMap<>();

	static void clear() {
		LEZIONI.clear();
	}

	static void register() {
		DialogueOptions.register(new SeraCorso());
		SetUps.register(SeraCorso::manichino);
		Malori.sa = p -> Taccuino.corso(p).fatto();
		Pagine.register("corso_sera", new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				Lezione l = LEZIONI.get(p.getUUID());
				return l == null ? null : PaginaStrada.corso(l, Corso.sparsi(p.getUUID().getLeastSignificantBits() ^ l.giorno()));
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				Lezione l = LEZIONI.get(p.getUUID());
				if (l != null) {
					LEZIONI.put(p.getUUID(), l = passa(l, action));
					if (l.finita()) {
						finita(p, l);
					}
					Pagine.apri(p, "corso_sera:");
				}
			}
		});
	}

	/** What one touch does. Pure. */
	static Lezione passa(Lezione l, String action) {
		if (l.finita()) {
			return l;
		}
		if (action.equals("avanti")) {
			return l.sera == 0 && l.detto >= 0 ? new Lezione(l.giorno, 0, l.n + 1, -1) : l;
		}
		int k = action.length() == 1 ? action.charAt(0) - '0' : -1;
		if (l.sera == 0) {
			return l.detto >= 0 || k < 0 || k > 2 ? l : new Lezione(l.giorno, 0, l.n, k);
		}
		return k < 0 || k >= Corso.PASSI ? l : k == l.n ? new Lezione(l.giorno, 1, l.n + 1, -1) : new Lezione(l.giorno, 1, 0, k); // out of order: from the beginning, there is no hurry here
	}

	private static void finita(ServerPlayer p, Lezione l) {
		Corso before = Taccuino.corso(p), after = before.sera(l.giorno);
		if (after == before) {
			return;
		}
		Taccuino.salva(p, after);
		PhoneService.notify(p, Component.translatable(T + "mittente"), "asp", Component.translatable(T + (after.fatto() ? "sms.fatto" : "sms.prima")));
	}

	// ------------------------------------------------------------------ the room

	private static int[] punto(int du, int dv, int turn) {
		return Serd.punto(new int[] {ServizioDipendenze.CERCHIO[0] + du, ServizioDipendenze.CERCHIO[1] + dv, turn});
	}

	/** In the middle of the ring, its feet to the door. */
	static List<SetUps.SetUp> manichino(long day) {
		if (!Prevenzione.corso(day)) {
			return List.of();
		}
		int[] at = punto(0, 0, 0);
		double[] hours = Prevenzione.oreCorso();
		return List.of(new SetUps.SetUp("corso/manichino", at[0], at[1], hours[0] - 0.25, hours[1] + 0.1, () -> new Pieces().add("manichino_corso", at[0], CityTerrain.standY(Serd.sedi().getFirst().x(), Serd.sedi().getFirst().z()), at[1], at[2]).blocks()));
	}

	/** Every second. */
	static void gente(ServerLevel city, long day, double hour) {
		if (!Prevenzione.corso(day, hour)) {
			return;
		}
		double y = CityTerrain.standY(Serd.sedi().getFirst().x(), Serd.sedi().getFirst().z());
		int beat = (int) (city.getGameTime() / 160);
		int[] at = punto(0, -1, 2);
		Custodi.tiene(city, MAESTRA, 60_000, Custodi.ADULTI, at[0], y, at[1], at[2], Abito.SOCCORRITORE, null, null, beat % 3 == 0 ? Gesto.INDICA : beat % 3 == 1 ? Gesto.CHIACCHIERA : Gesto.GINOCCHIA);
		for (int k = 0; k < ALLIEVI; k++) {
			int[] s = ServizioDipendenze.SEDIE[k + 2], c = punto(s[0], s[1], s[2]);
			Custodi.tiene(city, "corso/allievo/" + k, 60_000, Custodi.ADULTI, c[0], y, c[1], c[2], null, null, null, (beat + k) % 4 == 0 ? Gesto.SCRIVE : Gesto.GINOCCHIA);
		}
	}

	private static boolean insegna(Resident r) {
		return MAESTRA.equals(Custodi.chiave(r.id()));
	}

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		if (insegna(r)) {
			out.add(new DialogueOptions.Option("corso_resto", Component.translatable(T + "opzione." + (Taccuino.corso(p).sere() == 0 ? "resto" : "torno")), 0));
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		if (!id.equals("corso_resto") || !insegna(r)) {
			return null;
		}
		long day = Ombre.giorno(p);
		Corso c = Taccuino.corso(p);
		if (c.stasera(day)) {
			return DialogueOptions.Reply.of(Spoken.key(T + "dice.gia"));
		}
		LEZIONI.put(p.getUUID(), new Lezione(day, Math.min(1, c.sere()), 0, -1));
		TrapaniScheduler.later(10, server -> Pagine.mostra(p, "corso_sera:"));
		return new DialogueOptions.Reply(Spoken.key(T + "dice." + (c.fatto() ? "ripasso" : c.sere() == 0 ? "prima" : "seconda")), true);
	}
}
