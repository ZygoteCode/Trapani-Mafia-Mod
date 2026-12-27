package it.trapanimafia.ombre;

import it.trapanimafia.core.Lucidita;
import it.trapanimafia.core.Lucidita.Esito;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.factions.FactionsFeature;
import it.trapanimafia.factions.Profile;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.compra.Disegno;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.usi.Maestri;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;

/** The master sees it (phase 30 [DD-9]): half the pay and a word, a day at home, and then he lets one go and is sorry. After some time of being well one knocks, and one's apron is where one left it. Server thread. */
final class Mastro implements Lucidita.Sa, DialogueOptions.Provider {
	private static final String T = "trapani_mafia.ombre.mastro.";

	static void register() {
		Mastro it = new Mastro();
		Lucidita.chi = it;
		DialogueOptions.register(it);
		Pagine.register("richiamo", new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				Richiami r = Taccuino.richiami(p);
				return lettera(r.fuori() ? Richiami.TRE : r.recenti(Ombre.giorno(p)), mestiere(r.fuori() ? r.mestiere() : Maestri.impara(FactionsFeature.profile(p))));
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
			}
		});
	}

	/** {@code mestiere:<trade>:<shifts>}: the trade. */
	private static String mestiere(String flag) {
		String[] w = flag == null ? new String[0] : flag.split(":");
		return w.length < 2 ? "" : w[1];
	}

	/** The sheet he gives one: which of the three it is, two lines written by hand. Pure. */
	static Pagina lettera(int which, String trade) {
		int n = Math.clamp(which, 1, Richiami.TRE), w = Disegno.LARGO;
		Disegno d = new Disegno(70).pieno(0, 0, w, 70, 0x6B4A2C).poligono(0x5A3D24, 0, 20, w, 12, w, 16, 0, 25).poligono(0x5A3D24, 0, 52, w, 47, w, 50, 0, 56).poligono(0xD9D2BE, 36, 6, 148, 3, 152, 66, 40, 70).poligono(0xFBF8EC, 34, 4, 146, 2, 150, 64, 38, 68);
		for (int k = 0; k < 5; k++) { // his hand: large, pressed
			d.linea(0x2E4A86, 48, 24 + 7 * k, 66, 22 + 7 * k, 72, 25 + 7 * k, 98, 22 + 7 * k, 104, 24 + 7 * k, k == 4 ? 112 : 136, 21 + 7 * k);
		}
		for (int k = 0; k < Richiami.TRE; k++) { // three boxes, some of them crossed
			int x = 48 + 14 * k;
			d.cornice(x, 9, x + 9, 18, 0x8A8474);
			if (k < n) {
				d.linea(0xB23A2E, x + 1, 10, x + 8, 17).linea(0xB23A2E, x + 8, 10, x + 1, 17);
			}
		}
		d.poligono(0xC9A24A, 154, 40, 160, 38, 166, 60, 160, 62).pieno(158, 60, 164, 66, 0x2A2A2E).pieno(8, 30, 26, 48, 0xF2EEE2).pieno(10, 32, 24, 46, 0x5A3218).pieno(26, 35, 30, 43, 0xF2EEE2); // a pencil, a cup
		return new Pagina.Penna().titolo(Component.translatable(T + "titolo", n, Richiami.TRE)).disegno(d).testo(Component.translatable(T + "lettera." + n, Component.translatable("trapani_mafia.mestieri." + (trade.isEmpty() ? "barista" : trade))))
				.piccolo(Component.translatable(T + "nota." + n)).pagina("richiamo");
	}

	// ------------------------------------------------------------------ what he sees

	@Override
	public boolean storto(ServerPlayer p) {
		return Ombre.storto(p);
	}

	@Override
	public Esito comincia(ServerPlayer p, String trade) {
		long day = Ombre.giorno(p);
		Richiami r = Taccuino.richiami(p);
		if (day <= r.riposo()) {
			return Esito.RIPOSO;
		}
		if (r.aCasa(day)) {
			return Esito.SOSPESO;
		}
		if (!Ombre.storto(p)) {
			return Esito.BENE;
		}
		r = r.sbaglia(day);
		Esito what = r.esito(day);
		if (what == Esito.VIA) {
			Profile who = FactionsFeature.profile(p);
			String flag = Maestri.impara(who);
			if (flag != null) {
				FactionsFeature.setProfile(p, who.withoutFlag(flag));
				r = r.perde(flag, day);
			}
		}
		Taccuino.salva(p, r);
		Pagine.mostra(p, "richiamo:");
		return what;
	}

	@Override
	public double paga(ServerPlayer p) {
		return Taccuino.richiami(p).giorni().contains(Ombre.giorno(p)) ? 0.5 : 1;
	}

	@Override
	public boolean prende(ServerPlayer p) {
		return !Taccuino.richiami(p).fuori();
	}

	// ------------------------------------------------------------------ to go back

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		Richiami had = Taccuino.richiami(p);
		if (had.fuori() && mestiere(had.mestiere()).equals(Maestri.insegna(r, Ombre.ora(p)))) {
			out.add(new DialogueOptions.Option("ombre_torna", Component.translatable(T + "torno"), 6));
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		if (!id.equals("ombre_torna")) {
			return null;
		}
		Richiami had = Taccuino.richiami(p);
		if (!had.fuori()) {
			return null;
		}
		long more = had.mancano(Math.max(Ombre.di(p).giorniPuliti(Ombre.giorno(p)), 0));
		if (more > 0) {
			return DialogueOptions.Reply.of(Spoken.key(T + (more == 1 ? "ancora_uno" : "ancora"), more));
		}
		FactionsFeature.setProfile(p, FactionsFeature.profile(p).withFlag(had.mestiere()));
		Taccuino.salva(p, had.torna());
		r.relation(p.getUUID()).changeTrust(6);
		return DialogueOptions.Reply.of(Spoken.key(T + "torna"));
	}
}
