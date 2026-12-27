package it.trapanimafia.ombre;

import it.trapanimafia.core.Oggi;
import it.trapanimafia.core.TrapaniScheduler;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.factions.FactionsFeature;
import it.trapanimafia.factions.Profile;
import it.trapanimafia.ombre.Prevenzione.Cortile;
import it.trapanimafia.personaggi.Accessorio;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Abito;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.sanita.Custodi;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.live.Pieces;
import it.trapanimafia.world.live.SetUps;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * A morning in the yard of a school (phase 30 [DD-27]), three times a year: a class in two rows, a blackboard with three ways of saying no, two of them who play a scene. A grown-up who passes by may lend a hand with the lines. What is asked
 * for in those scenes is never a thing, and nobody is given anything. Server thread.
 */
final class Laboratorio implements DialogueOptions.Provider {
	static final String T = "trapani_mafia.ombre.scuola.";
	private static final Map<UUID, TreNo> MATTINE = new HashMap<>();
	private static final Oggi AIUTATO = new Oggi("ombre_tre_no");

	static void clear() {
		MATTINE.clear();
	}

	static void register() {
		DialogueOptions.register(new Laboratorio());
		SetUps.register(Laboratorio::lavagna);
		Custodi.veduta("laboratorio", 52, 12);
		Pagine.register("tre_no", new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				TreNo n = MATTINE.get(p.getUUID());
				return n == null ? null : PaginaPrevenzione.treNo(n);
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				TreNo n = MATTINE.get(p.getUUID());
				if (n == null) {
					return;
				}
				TreNo next = action.equals("avanti") ? n.avanti() : action.length() == 1 ? n.dice(action.charAt(0) - '0') : n;
				MATTINE.put(p.getUUID(), next);
				if (next.finito() && !n.finito()) {
					finito(p, next);
				}
				Pagine.apri(p, "tre_no:");
			}
		});
	}

	/** The class knows one now; the town hears of it, once a morning. */
	private static void finito(ServerPlayer p, TreNo n) {
		long day = Ombre.giorno(p);
		if (AIUTATO.getOrDefault(p.getUUID(), -1L) == day) {
			return;
		}
		AIUTATO.put(p.getUUID(), day);
		FactionsFeature.setProfile(p, FactionsFeature.profile(p).withReputation(Profile.CITY, n.tutti() ? 3 : 2));
		for (int k = 0; k < 12; k++) {
			UUID who = Custodi.chi("laboratorio/ragazzo/" + k);
			Resident r = who == null ? null : ResidentsFeature.resident(who);
			if (r != null) {
				r.relation(p.getUUID()).changeTrust(3);
			}
		}
		ResidentsFeature.markDirty();
	}

	// ------------------------------------------------------------------ the yard

	static List<SetUps.SetUp> lavagna(long day) {
		Cortile c = Prevenzione.scuola(day);
		return c == null ? List.of() : List.of(lavagna(c));
	}

	/** At the middle of the northern side, its face to the class. */
	static SetUps.SetUp lavagna(Cortile c) {
		int x = c.x() + c.largo() / 2, z = c.z() + 1;
		double[] hours = Prevenzione.oreScuola();
		return new SetUps.SetUp("laboratorio/" + c.id(), x, z, hours[0] - 0.25, hours[1] + 0.25, () -> new Pieces().add("lavagna_no", x, CityTerrain.standY(x, z), z, 2).blocks());
	}

	/** Where the class stands, two rows; the last two are the ones who play, before the others: {x, z, way}. */
	static List<int[]> classe(Cortile c) {
		List<int[]> out = new ArrayList<>();
		int columns = c.largo() / 2, mid = c.x() + c.largo() / 2;
		for (int k = 0; k < 2 * columns; k++) {
			out.add(new int[] {c.x() + 1 + 2 * (k % columns) - k / columns, c.z() + 5 + 2 * (k / columns), 0});
		}
		out.add(new int[] {mid - 2, c.z() + 3, 1});
		out.add(new int[] {mid + 1, c.z() + 3, 3});
		return out;
	}

	private static CittadinoEntity sta(ServerLevel city, String key, java.util.function.Predicate<Resident> who, int[] at, Abito dress, Accessorio hand, Gesto habit) {
		return Custodi.tiene(city, "laboratorio/" + key, 60_000, who, at[0], CityTerrain.standY(at[0], at[1]), at[1], at[2], dress, null, hand, habit);
	}

	/** Every second. */
	static void gente(ServerLevel city, long day, double hour) {
		Cortile c = Prevenzione.aScuola(hour) ? Prevenzione.scuola(day) : null;
		if (c == null) {
			return;
		}
		int mid = c.x() + c.largo() / 2, beat = (int) (city.getGameTime() / 160);
		sta(city, "educatrice", Custodi.ADULTI, new int[] {mid - 3, c.z() + 1, 2}, null, null, beat % 3 == 0 ? Gesto.INDICA : Gesto.CHIACCHIERA);
		sta(city, "strada", Custodi.ADULTI, new int[] {mid + 2, c.z() + 1, 2}, Abito.PASSO_ACCANTO, null, beat % 4 == 2 ? Gesto.APPLAUDE : Gesto.BRACCIA_CONSERTE);
		List<int[]> all = classe(c);
		sta(city, "insegnante", r -> r.profession() == Profession.INSEGNANTE, new int[] {c.x() + c.largo() - 1, c.z() + 4, 3}, null, null, Gesto.BRACCIA_CONSERTE);
		for (int k = 0; k < all.size(); k++) {
			boolean insists = k == all.size() - 2, answers = k == all.size() - 1;
			sta(city, "ragazzo/" + k, r -> r.profession() == Profession.STUDENTE && r.identity().age() >= 13 && r.identity().age() <= 17, all.get(k), null, null,
					insists ? beat % 2 == 0 ? Gesto.MANO_A_CARCIOFO : Gesto.CHIACCHIERA : answers ? beat % 2 == 0 ? Gesto.BRACCIA_CONSERTE : Gesto.NZU : (beat + k) % 5 == 0 ? Gesto.RIDE : (beat + k) % 5 == 3 ? Gesto.APPLAUDE : null);
		}
	}

	// ------------------------------------------------------------------ at the edge of it

	private static boolean conduce(Resident r) {
		String key = Custodi.chiave(r.id());
		return key != null && (key.equals("laboratorio/educatrice") || key.equals("laboratorio/strada"));
	}

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		if (conduce(r)) {
			out.add(new DialogueOptions.Option("tre_no_mano", Component.translatable(T + (AIUTATO.getOrDefault(p.getUUID(), -1L) == Ombre.giorno(p) ? "opzione.ancora" : "opzione")), 0));
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		if (!id.equals("tre_no_mano") || !conduce(r)) {
			return null;
		}
		long day = Ombre.giorno(p);
		if (AIUTATO.getOrDefault(p.getUUID(), -1L) == day) {
			return DialogueOptions.Reply.of(Spoken.key(T + "gia"));
		}
		MATTINE.put(p.getUUID(), TreNo.nuovo(day));
		TrapaniScheduler.later(10, server -> Pagine.mostra(p, "tre_no:"));
		return new DialogueOptions.Reply(Spoken.key(T + "dai"), true);
	}
}
