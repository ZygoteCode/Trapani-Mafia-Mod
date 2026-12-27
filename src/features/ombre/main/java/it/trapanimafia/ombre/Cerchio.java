package it.trapanimafia.ombre;

import it.trapanimafia.core.TrapaniConfig;
import it.trapanimafia.core.TrapaniScheduler;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.phone.Agenda;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.sanita.Custodi;
import it.trapanimafia.sanita.Serd;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.gen.monument.ServizioDipendenze;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * «Sedie in cerchio» (phase 30 [DD-23]), an invented name: eight chairs in a room of the public service, Mondays and Thursdays at seven in the evening. Those who sit there are people of the town who have been through it; whoever has been out of
 * it for years begins, and brings the biscuits. One sits down, listens, says something or nothing. Server thread.
 */
final class Cerchio implements DialogueOptions.Provider {
	/** How many of the chairs are taken: one of the others is one's own. */
	private static final int SEDUTI = 6;
	private static final Gesto[] FANNO = {Gesto.CHIACCHIERA, Gesto.BRACCIA_CONSERTE, Gesto.GINOCCHIA, Gesto.BRACCIA_CONSERTE, Gesto.GINOCCHIA, null};
	/** What one has said this evening. */
	private static final Map<UUID, Integer> DETTO = new HashMap<>();

	static void clear() {
		DETTO.clear();
	}

	static void register() {
		DialogueOptions.register(new Cerchio());
		Agenda.register((p, from, to, out) -> {
			if (Taccuino.programma(p).patto() == Programma.GRUPPO) { // who has written it down finds it written down
				for (long d = from; d <= to; d++) {
					if (Serd.gruppo(d, 19.1)) {
						out.accept(new Agenda.Impegno(d, 19, Agenda.Tipo.IMPEGNO, Component.translatable(PaginaPercorso.C + "titolo")));
					}
				}
			}
		});
		Pagine.register("cerchio", new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				Gruppo g = Taccuino.gruppo(p);
				long day = Ombre.giorno(p);
				return !Serd.gruppo(day, Taccuino.ora(p)) && !g.stasera(day) ? null : PaginaPercorso.cerchio(Gruppo.storia(day), g.stasera(day) ? DETTO.getOrDefault(p.getUUID(), Gruppo.TACE) : -1, g.volte());
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				if (action.length() == 1 && action.charAt(0) >= '0' && action.charAt(0) <= '0' + Gruppo.TACE) {
					dice(p, action.charAt(0) - '0');
				}
			}
		});
	}

	private static void dice(ServerPlayer p, int what) {
		Gruppo g = Taccuino.gruppo(p);
		long day = Ombre.giorno(p);
		if (g.stasera(day) || !Serd.gruppo(day, Taccuino.ora(p))) {
			return;
		}
		DETTO.put(p.getUUID(), what);
		Taccuino.salva(p, g.viene(day));
		Ombre.salva(p, Ombre.di(p).aiuta(what == Gruppo.TACE ? 6 : 9, Taccuino.programma(p).patto() == Programma.GRUPPO ? 3 : 2));
		for (int k = 0; k < SEDUTI; k++) {
			UUID who = Custodi.chi(chiave(k));
			Resident r = who == null ? null : ResidentsFeature.resident(who);
			if (r != null) {
				r.relation(p.getUUID()).changeTrust(2);
				r.relation(p.getUUID()).changeAffinity(what == Gruppo.TACE ? 1 : 2);
			}
		}
		ResidentsFeature.markDirty();
	}

	private static String chiave(int chair) {
		return chair == 0 ? "uscito/cerchio" : "cerchio/" + chair;
	}

	/** Every second. */
	static void gente(ServerLevel city, long day, double hour) {
		if (!Serd.gruppo(day, hour) || TrapaniConfig.get().gameplay.schoolMode) {
			return;
		}
		double y = CityTerrain.standY(Serd.sedi().getFirst().x(), Serd.sedi().getFirst().z());
		for (int k = 0; k < SEDUTI; k++) {
			int[] s = ServizioDipendenze.SEDIE[k], at = Serd.punto(new int[] {ServizioDipendenze.CERCHIO[0] + s[0], ServizioDipendenze.CERCHIO[1] + s[1], s[2]});
			boolean leads = k == 0;
			Custodi.tiene(city, chiave(k), 12_000, r -> Custodi.ADULTI.test(r) && (leads ? Cammino.di(r, day) == Cammino.Punto.GUARITO : Cammino.di(r, day) != null), at[0], y, at[1], at[2], null, null, null, FANNO[(k + (int) (hour * 6)) % FANNO.length]);
		}
	}

	private static boolean seduto(Resident r) {
		String key = Custodi.chiave(r.id());
		return key != null && (key.startsWith("cerchio/") || key.equals("uscito/cerchio"));
	}

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		if (seduto(r)) {
			out.add(new DialogueOptions.Option("ombre_cerchio", Component.translatable(PaginaPercorso.C + (Taccuino.gruppo(p).stasera(Ombre.giorno(p)) ? "opzione.ancora" : "opzione")), 0));
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		if (!id.equals("ombre_cerchio") || !seduto(r)) {
			return null;
		}
		boolean been = Taccuino.gruppo(p).stasera(Ombre.giorno(p));
		if (!been) {
			TrapaniScheduler.later(10, server -> Pagine.mostra(p, "cerchio:"));
		}
		return new DialogueOptions.Reply(Spoken.key(PaginaPercorso.C + (been ? "biscotti" : "siediti")), true);
	}
}
