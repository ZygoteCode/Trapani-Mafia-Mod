package it.trapanimafia.provincia.podere;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.core.provincia.Tempo;
import it.trapanimafia.economy.Money;
import it.trapanimafia.provincia.Tabella;
import it.trapanimafia.realestate.compra.Pagina;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** The sheets of the bare land and of the orchards (phase 25 [IT-16]). Pure. */
final class PaginaFrutteto {
	static final String K = "trapani_mafia.frutteto.";

	private PaginaFrutteto() {
	}

	static Component t(String key, Object... args) {
		return Component.translatable(K + key, args);
	}

	static Component albero(Specie s) {
		return t("albero." + s.id());
	}

	static Component frutto(Specie s) {
		return Component.translatable("item.trapani_mafia." + s.oggetto.substring(s.oggetto.indexOf(':') + 1));
	}

	private static Component mese(int m) {
		return Component.translatable("trapani_mafia.mese." + m);
	}

	static Component nome(Appezzamento a, Frutteto f) {
		return t(f == null ? "nome_nudo" : "nome", Comuni.of(a.comune()).nome());
	}

	private static Component anni(long n) {
		return n <= 1 ? t("anno") : t("anni", n);
	}

	/** The bare pieces of a town. */
	static Pagina lista(String town, Map<String, Frutteto> taken, String who, long day) {
		Pagina.Penna w = new Pagina.Penna().titolo(t("lista", Comuni.of(town).nome())).testo(t("lista_nota", Frutteto.POSTI));
		for (Appezzamento a : Appezzamento.del(town)) {
			Frutteto f = taken.get(a.id());
			w.riga();
			w.dato(t("numero", a.numero() + 1), f == null ? Component.literal(Money.format(a.prezzo(day))) : t(f.chi.equals(who) ? "tuo" : "preso"));
			w.tasto(t("tasto.apri"), "frutteti:apri:" + a.id());
		}
		return w.pagina("frutteti");
	}

	static Pagina di(Appezzamento a, Frutteto f, boolean mine, boolean full, long day) {
		Pagina.Penna w = new Pagina.Penna().titolo(nome(a, f));
		w.piccolo(t("misura", Frutteto.LARGO * Frutteto.LUNGO, Frutteto.POSTI));
		if (f == null) {
			w.testo(t("nudo"));
			w.dato(t("prezzo"), Component.literal(Money.format(a.prezzo(day))));
			w.dato(t("spese"), Component.literal(Money.format(Tabella.cents("frutteto.spese"))));
			if (full) {
				w.avviso(t("troppi", Frutteti.MASSIMO));
			} else {
				w.tasto(t("tasto.compra", Money.format(a.prezzo(day) + Tabella.cents("frutteto.spese"))), "frutteto:compra");
			}
		} else if (!mine) {
			w.testo(t("altrui", f.nome));
		} else {
			mio(w, a, f, day);
		}
		return w.riga().tasto(t("tasto.portami"), "frutteto:portami").tasto(t("tasto.lista"), "frutteto:lista").pagina("frutteto");
	}

	private static void mio(Pagina.Penna w, Appezzamento a, Frutteto f, long day) {
		w.dato(t("acqua"), Component.literal(Math.round(f.acqua) + "%"));
		if (f.acqua < 90) {
			w.tasto(t("tasto.irriga", Money.format(Tabella.cents("frutteto.irriga"))), "frutteto:irriga");
		}
		Map<Specie, List<Albero>> all = new EnumMap<>(Specie.class);
		f.piante.stream().filter(java.util.Objects::nonNull).forEach(t -> all.computeIfAbsent(t.specie(), k -> new ArrayList<>()).add(t));
		w.riga().titolo(t("alberi", f.alberi(), Frutteto.POSTI));
		all.forEach((s, trees) -> {
			int ripe = trees.stream().mapToInt(t -> t.attesi).sum();
			w.dato(albero(s), Component.literal("× " + trees.size()));
			long left = trees.stream().mapToLong(t -> (long) Math.ceil(s.primo - t.eta(day))).min().orElse(0);
			if (ripe > 0) {
				w.buono(t("maturi", ripe));
			} else if (left > 0) {
				w.piccolo(t("primi", anni(left)));
			} else {
				w.piccolo(t("raccolta", mese(s.raccoglieDa()), mese(s.raccoglieA())));
			}
			if (trees.stream().anyMatch(t -> t.siPota(day))) {
				w.avviso(t(s == Specie.FICODINDIA ? "scozzola" : "si_pota"));
			}
			if (trees.stream().anyMatch(t -> t.salute < 45)) {
				w.male(t("soffre"));
			}
		});
		if (f.alberi() < Frutteto.POSTI) {
			w.riga().titolo(t("pianta")).piccolo(t("pianta_come"));
			for (Specie s : Specie.values()) {
				for (boolean grown : s == Specie.CAPPERO || s == Specie.FICODINDIA ? new boolean[] {false} : new boolean[] {false, true}) {
					String id = s.id() + (grown ? "+" : "");
					if (f.scelta.equals(id)) {
						w.buono(t(grown ? "in_mano_grande" : "in_mano", albero(s)));
					} else {
						w.tasto(t(grown ? "tasto.pianta_grande" : "tasto.pianta", albero(s), Money.format(s.prezzo(grown))), "frutteto:scegli:" + id);
					}
				}
			}
		}
		w.riga().tasto(Component.translatable("trapani_mafia.campagna.tasto.banchetto"), "frutteto:banchetto");
		w.tasto(t("tasto.vendi", Money.format(vale(a, f, day))), "frutteto:vendi");
	}

	/** What somebody gives for the land with its trees: a little less than it cost, ten euro a tree. */
	static long vale(Appezzamento a, Frutteto f, long day) {
		return a.prezzo(day) * 9 / 10 + f.alberi() * 1_000L;
	}

	static Pagina sicuro(Appezzamento a, Frutteto f, long day) {
		return new Pagina.Penna().titolo(nome(a, f)).testo(t("sicuro", Money.format(vale(a, f, day)), f.alberi())).tasto(Component.translatable("trapani_mafia.podere.tasto.si"), "frutteto_vendi:si")
				.tasto(Component.translatable("trapani_mafia.podere.tasto.no"), "frutteto_vendi:no").pagina("frutteto_vendi");
	}

	/** What one sees looking at a tree with no fruit on it. */
	static List<Component> stato(Albero a, long day) {
		Specie s = a.specie();
		List<Component> out = new ArrayList<>();
		long years = (long) a.eta(day), left = (long) Math.ceil(s.primo - a.eta(day));
		out.add(t("stato", albero(s), years == 0 ? t("stato.nuovo") : anni(years), Math.round(a.salute)));
		out.add(left > 0 ? t("primi", anni(left)) : a.dato == Math.floorDiv(day, (long) CityCalendar.CYCLE) && s.matura(Tempo.mese(day)) && s.ogni > 0 ? t("torna", s.ogni) : t("raccolta", mese(s.raccoglieDa()), mese(s.raccoglieA())));
		return out;
	}
}
