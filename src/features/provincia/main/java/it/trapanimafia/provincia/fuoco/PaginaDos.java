package it.trapanimafia.provincia.fuoco;

import it.trapanimafia.realestate.compra.Pagina;
import net.minecraft.network.chat.Component;

import java.util.List;

/** The sheet of who directs the work at a great fire (phase 26 [VF-12]): how each front is, where the wind blows, where the aircraft go, the houses that have been told, and what one may do. Pure. */
final class PaginaDos {
	private static final String K = "trapani_mafia.grande.";

	/** A front: how many patches burn (0: it is out), how much has burnt, which of the eight winds it is towards from the post, whether the aircraft go there. */
	record Fronte(int accese, double ettari, int verso, boolean aria) {
	}

	/** @param attesa how many more are expected; {@code vento} where the wind blows to; {@code volontario} whether who reads may say where the aircraft go; {@code visto} whether somebody is on watch; {@code drone} how the drone is, empty when there is none, {@code letture} what it has seen */
	record Stato(String bosco, String comune, List<Fronte> fronti, int attesa, int vento, int fuori, int porte, String ruolo, boolean volontario, boolean visto, String drone, List<DroneBosco.Lettura> letture) {
		Stato(String bosco, String comune, List<Fronte> fronti, int attesa, int vento, int fuori, int porte, String ruolo, boolean volontario, boolean visto) {
			this(bosco, comune, fronti, attesa, vento, fuori, porte, ruolo, volontario, visto, "", List.of());
		}
	}

	private PaginaDos() {
	}

	private static Component t(String key, Object... args) {
		return Component.translatable(K + key, args);
	}

	private static Component verso(int k) {
		return Component.translatable("trapani_mafia.vvf.verso." + k);
	}

	static Pagina di(Stato s) {
		Pagina.Penna w = new Pagina.Penna();
		w.titolo(t("titolo"));
		w.testo(t("dove", s.bosco, s.comune));
		w.dato(t("vento"), t("vento_verso", verso(s.vento)));
		int burning = 0;
		for (int k = 0; k < s.fronti.size(); k++) {
			Fronte f = s.fronti.get(k);
			burning += f.accese > 0 ? 1 : 0;
			w.dato(t("fronte", k + 1), Component.translatable(PaginaDos.K + "ettari", PaginaDopo.ettari(f.ettari)));
			w.piccolo(f.accese == 0 ? t("fronte_spento", verso(f.verso)) : t(f.aria ? "fronte_aria" : "fronte_acceso", verso(f.verso), f.accese));
		}
		if (s.attesa > 0) {
			w.avviso(t("altro_fumo"));
		}
		w.dato(t("case"), t("su", s.fuori, s.porte));
		w.dato(t("vedetta"), t(s.visto ? "vedetta_si" : "vedetta_no"));
		if (!s.drone.isEmpty()) {
			w.riga();
			w.testo(t("drone." + s.drone));
			for (int k = 0; k < s.letture.size(); k++) {
				DroneBosco.Lettura l = s.letture.get(k);
				if (l != null && l.calore() > 0) {
					w.dato(t("fronte", k + 1), Component.literal("■".repeat(l.calore()) + "□".repeat(5 - l.calore())));
					if (l.casa() >= 0) {
						w.piccolo(t("drone.casa", l.casa()));
					}
				}
			}
			int worst = DroneBosco.peggiore(s.letture);
			if (worst >= 0 && burning > 1) {
				w.avviso(t("drone.consiglio", worst + 1));
			}
			if (s.volontario && s.drone.equals("pronto")) {
				w.tasto(t("tasto.pilota"), "dos:pilota");
				w.tasto(t("tasto.drone"), "dos:drone");
			}
		}
		w.riga();
		if (s.volontario && burning > 1) {
			w.testo(t("aria_dove"));
			for (int k = 0; k < s.fronti.size(); k++) {
				if (s.fronti.get(k).accese > 0 && !s.fronti.get(k).aria) {
					w.tasto(t("tasto.aria", k + 1), "dos:aria" + k);
				}
			}
		}
		w.testo(t("che_fai"));
		for (String role : new String[] {"terra", "vedetta", "case"}) {
			if (role.equals(s.ruolo)) {
				w.buono(t("fai." + role));
			} else if (!role.equals("case") || s.fuori < s.porte) {
				w.tasto(t("tasto." + role), "dos:" + role);
			}
		}
		return w.pagina("dos");
	}
}
