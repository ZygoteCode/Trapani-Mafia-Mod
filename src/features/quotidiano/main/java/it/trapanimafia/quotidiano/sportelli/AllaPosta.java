package it.trapanimafia.quotidiano.sportelli;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.economy.Money;
import it.trapanimafia.events.posta.SportelloPosta;
import it.trapanimafia.quotidiano.QuotidianoSuoni;
import it.trapanimafia.quotidiano.Vita;
import it.trapanimafia.quotidiano.sportelli.Sede.Tipo;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.abitare.Abitare;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.usi.Usi;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;

/** At a window of the post office (phase 32 [AD-7]): the bills, one's money, the paper that says how much one has had on average, the days of the pension, and the pension of who has been brought here. Server thread. */
final class AllaPosta {
	static final String KIND = "posta_sportello", T = "trapani_mafia.alla_posta.";

	private AllaPosta() {
	}

	private static Component t(String key, Object... args) {
		return Component.translatable(T + key, args);
	}

	static void register() {
		Pagine.register(KIND, new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				if (about.equals("turni")) {
					return turni(Vita.giorno(p));
				}
				return Uffici.allo(p, Tipo.POSTA) == null ? null : ingresso(p);
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				if (action.equals("indietro") || action.equals("turni")) {
					Pagine.apri(p, KIND + ":" + (action.equals("turni") ? "turni" : ""));
				} else if (Uffici.allo(p, Tipo.POSTA) != null) {
					fa(p, action);
				}
			}
		});
	}

	private static Pagina ingresso(ServerPlayer p) {
		long day = Vita.giorno(p);
		Pagina.Penna w = new Pagina.Penna().titolo(Tipo.POSTA.nome()).testo(t("prego"));
		Accompagna.voce(p, w);
		List<Abitare.DaPagare> bills = Abitare.daPagare(p);
		w.riga().titolo(t("bollettini"));
		if (bills.isEmpty()) {
			w.piccolo(t("bollettini.niente"));
		}
		for (int k = 0; k < bills.size() && k < 12; k++) {
			Abitare.DaPagare b = bills.get(k);
			w.tasto(t("bollettino", Component.translatable("trapani_mafia.abitare.voce." + b.voce()), Money.format(b.cents() + SportelloPosta.COMMISSIONE)), KIND + ":paga/" + k).piccolo(Component.literal(b.dove()));
		}
		w.riga().tasto(t("contanti"), KIND + ":contanti");
		if (MieCarte.di(p).ha(Carte.GIACENZA, day)) {
			w.piccolo(t("giacenza.gia"));
		} else {
			w.tasto(t("giacenza"), KIND + ":giacenza");
		}
		return w.tasto(t("turni"), KIND + ":turni").pagina("posta");
	}

	/** The sheet by the door: which letters on which day. Pure. */
	static Pagina turni(long day) {
		Pagina.Penna w = new Pagina.Penna().titolo(t("turni")).testo(t("turni.testo"));
		for (int k = 0; k < Pensioni.TURNI.size(); k++) {
			String letters = Pensioni.TURNI.get(k);
			long at = Pensioni.giorno(k, day);
			Component when = Component.translatable("trapani_mafia.giorno." + CityCalendar.weekday(at));
			Component who = Component.literal(letters.length() == 1 ? letters : letters.charAt(0) + " - " + letters.charAt(letters.length() - 1));
			w.dato(at == day ? t("turni.oggi", when) : when, who);
		}
		return w.piccolo(t("turni.nota")).tasto(t("indietro"), KIND + ":indietro").pagina("posta");
	}

	private static void fa(ServerPlayer p, String action) {
		long day = Vita.giorno(p);
		if (action.startsWith("paga/") && action.substring(5).matches("\\d{1,2}")) {
			List<Abitare.DaPagare> bills = Abitare.daPagare(p);
			int k = Integer.parseInt(action.substring(5));
			if (k < bills.size() && Abitare.paga(p, bills.get(k), SportelloPosta.COMMISSIONE)) {
				Vita.suona(p, QuotidianoSuoni.TIMBRO, 0.8f, 1);
				Vita.scrive(p, ChatFormatting.GREEN, "alla_posta.msg.pagato", Money.format(bills.get(k).cents()));
			} else {
				Vita.sotto(p, ChatFormatting.YELLOW, "anagrafe.msg.soldi");
			}
			return;
		}
		switch (action) {
			case "contanti" -> {
				Pagine.chiudi(p);
				Usi.contanti(p, p.blockPosition());
			}
			case "giacenza" -> {
				MieCarte.metti(p, MieCarte.di(p).certificato(Carte.GIACENZA, day));
				Vita.suona(p, QuotidianoSuoni.BIGLIETTO, 0.7f, 0.9f);
				Vita.scrive(p, ChatFormatting.GREEN, "alla_posta.msg.giacenza", Money.format(EconomyService.wallet(p).total()));
			}
			case "pensione" -> Accompagna.riscuote(p);
			default -> {
			}
		}
	}
}
