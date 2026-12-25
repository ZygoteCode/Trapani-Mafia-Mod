package it.trapanimafia.provincia.podere;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.economy.Money;
import it.trapanimafia.provincia.Filiera;
import it.trapanimafia.provincia.attrezzi.ConsorzioAgrario;
import it.trapanimafia.provincia.orto.Lotti;
import it.trapanimafia.provincia.orto.Orti;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.compra.Pagina;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Function;

/**
 * The app of the country on the phone (phase 25 [IT-9, IT-55]): one's own land, the pieces of land of the town one is in, what the province grows and at what price; and, kept there by those who look after
 * them, the other things of who lives on the land. Server thread, but for the pages.
 */
public final class Campagna implements Pagine.Libro {
	static final String K = "trapani_mafia.campagna.";

	/** Something of one's own that other classes keep: what it is called, and the sheet it opens; or nothing when there is none. */
	public record Voce(Component nome, String foglio) {
	}

	private static final List<Function<ServerPlayer, List<Voce>>> VOCI = new ArrayList<>();

	private Campagna() {
	}

	static void register() {
		Pagine.app("campagna", new Campagna());
	}

	/** Adds lines to the first page: those of who plays. */
	public static void voci(Function<ServerPlayer, List<Voce>> more) {
		VOCI.add(more);
	}

	static Component t(String key, Object... args) {
		return Component.translatable(K + key, args);
	}

	private static long giorno(ServerPlayer p) {
		return CityCalendar.day(p.level().getServer().overworld().getOverworldClockTime());
	}

	private static String comune(ServerPlayer p) {
		Comuni.Profilo c = Comuni.at(p.getX(), p.getZ());
		return c == null ? "trapani" : c.id();
	}

	@Override
	public Pagina pagina(ServerPlayer p, String about) {
		String[] w = about.split(":");
		return switch (w[0]) {
			case "provincia" -> provincia();
			case "paese" -> w.length > 1 && Comuni.IDS.contains(w[1]) ? paese(w[1], giorno(p)) : provincia();
			default -> prima(p);
		};
	}

	private static Pagina prima(ServerPlayer p) {
		List<Voce> mine = new ArrayList<>();
		Terreni.di(p).forEach(o -> mine.add(new Voce(PaginaTerre.nome(o.dove()), "podere:" + o.id)));
		VOCI.forEach(f -> mine.addAll(f.apply(p)));
		return prima(mine, comune(p), giorno(p));
	}

	/** Pure. */
	static Pagina prima(List<Voce> mine, String town, long day) {
		Pagina.Penna w = new Pagina.Penna().titolo(t("mia"));
		if (mine.isEmpty()) {
			w.testo(t("niente"));
		}
		for (int k = 0; k < mine.size(); k++) {
			w.tasto(mine.get(k).nome(), "campagna:mio:" + k);
		}
		String name = Comuni.of(town).nome();
		w.riga().titolo(t("qui", name));
		w.tasto(t("tasto.terre", Particella.del(town).size()), "campagna:terre:" + town);
		w.tasto(t("tasto.nudi", Appezzamento.del(town).size()), "campagna:nudi:" + town);
		if (!Lotti.di(Comuni.of(town)).isEmpty()) {
			w.tasto(t("tasto.orti"), "campagna:orti").tasto(t("tasto.consorzio"), "campagna:consorzio");
		}
		w.tasto(t("tasto.paese", name), "campagna:paese:" + town);
		w.riga().tasto(t("tasto.provincia"), "campagna:provincia");
		return w.pagina("campagna");
	}

	/** What the province grows. Pure. */
	static Pagina provincia() {
		Pagina.Penna w = new Pagina.Penna().titolo(t("provincia")).piccolo(t("provincia_nota"));
		w.disegno(ColturePaese.mappa("campagna:paese:"));
		for (Filiera f : Filiera.tutte()) {
			long towns = Comuni.all().stream().filter(c -> !ColturePaese.del(c.id()).isEmpty() && ColturePaese.del(c.id()).getFirst().id().equals(f.id())).count();
			if (towns > 0) {
				w.dato(Component.translatable("trapani_mafia.campagna.filiera." + f.id()), t(towns == 1 ? "un_paese" : "paesi", towns), ColturePaese.COLORI.get(f.id()));
			}
		}
		return w.pagina("campagna/provincia");
	}

	/** What a town grows, and what it is worth today. Pure. */
	static Pagina paese(String town, long day) {
		Comuni.Profilo c = Comuni.of(town);
		Pagina.Penna w = new Pagina.Penna().titolo(t("paese", c.nome()));
		for (Filiera f : ColturePaese.del(town)) {
			w.riga().testo(Component.translatable("trapani_mafia.campagna.filiera." + f.id()));
			w.dato(t("parte"), Component.literal(f.parte(town) + "%"));
			w.dato(t("oggi"), t("al_chilo", Money.format(f.quota(day))));
			w.dato(t("annata"), t(f.annata(day) > 1.08 ? "annata.buona" : f.annata(day) < 0.92 ? "annata.magra" : "annata.solita"));
			w.piccolo(t(f.raccoglie(day) ? "ora" : f.lavora(day) ? "si_lavora" : "riposa"));
		}
		w.riga().titolo(t("terra"));
		for (Coltura k : Coltura.values()) {
			if (Particella.del(town).stream().anyMatch(p -> p.coltura() == k)) {
				w.dato(t("ettaro." + k.id()), Component.literal(Money.format(Math.round(k.ettaro * PrezzoTerra.indice(k, town, day) / 10_000) * 10_000)));
			}
		}
		if (Particella.del(town).isEmpty()) {
			w.testo(t("niente_terra"));
		} else {
			w.tasto(t("tasto.terre", Particella.del(town).size()), "campagna:terre:" + town);
		}
		return w.pagina("campagna/paese");
	}

	@Override
	public void tasto(ServerPlayer p, String about, String action) {
		String[] w = action.split(":");
		switch (w[0]) {
			case "indietro" -> Pagine.apri(p, about.startsWith("paese") ? "campagna:provincia" : "campagna:");
			case "provincia" -> Pagine.apri(p, "campagna:provincia");
			case "paese" -> Pagine.apri(p, "campagna:" + action);
			case "terre" -> {
				if (w.length > 1 && Comuni.IDS.contains(w[1])) {
					Pagine.mostra(p, "terre:" + w[1]);
				}
			}
			case "nudi" -> {
				if (w.length > 1 && Comuni.IDS.contains(w[1])) {
					Pagine.mostra(p, "frutteti:" + w[1]);
				}
			}
			case "mio" -> {
				List<Voce> mine = new ArrayList<>();
				Terreni.di(p).forEach(o -> mine.add(new Voce(PaginaTerre.nome(o.dove()), "podere:" + o.id)));
				VOCI.forEach(f -> mine.addAll(f.apply(p)));
				if (w.length > 1 && w[1].matches("\\d{1,2}") && Integer.parseInt(w[1]) < mine.size()) {
					Pagine.mostra(p, mine.get(Integer.parseInt(w[1])).foglio());
				}
			}
			case "orti" -> Lotti.di(Comuni.of(comune(p))).stream().min(Comparator.comparingDouble(a -> Math.hypot(a[0] - p.getX(), a[1] - p.getZ()))).ifPresent(a -> Pagine.portami(p, t("meta.orti"), a[0], a[1]));
			case "consorzio" -> {
				int[] at = ConsorzioAgrario.dove(comune(p));
				if (at != null) {
					Pagine.portami(p, t("meta.consorzio"), at[0], at[1]);
				}
			}
			default -> {
			}
		}
	}
}
