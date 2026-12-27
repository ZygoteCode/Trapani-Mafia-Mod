package it.trapanimafia.quotidiano.sportelli;

import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.economy.Money;
import it.trapanimafia.phone.Agenda;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.provincia.Piazze;
import it.trapanimafia.quotidiano.Dati;
import it.trapanimafia.quotidiano.Vita;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.compra.Pagina;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * The competition, for a player (phase 32 [AD-64]): the name put down at the window with ten euros and thirty-three, the morning of the ten questions at the town hall of Trapani, the list the day after. Server thread.
 */
final class InAula {
	/** A test under way: which question, how many right. */
	private static final class Prova {
		int n, giuste;
		Boolean ultima;
	}

	static final String KIND = "concorso_comune", T = "trapani_mafia.concorso.";
	private static final int VICINO = 34;
	private static AttachmentType<Concorso> concorso;
	private static final Map<UUID, Prova> PROVE = new HashMap<>();

	private InAula() {
	}

	static void clear() {
		PROVE.clear();
	}

	private static Component t(String key, Object... args) {
		return Component.translatable(T + key, args);
	}

	static Concorso di(ServerPlayer p) {
		return p.getAttachedOrElse(concorso, Concorso.NIENTE);
	}

	static void metti(ServerPlayer p, Concorso c) {
		p.setAttached(concorso, c);
	}

	static void register() {
		concorso = AttachmentRegistry.create(TrapaniIds.id("concorso_comune"), b -> b.persistent(Concorso.CODEC).copyOnDeath());
		Pagine.register(KIND, new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				if (about.equals("lista")) {
					return lista(di(p), p.getGameProfile().name());
				}
				Prova now = PROVE.get(p.getUUID());
				return now == null ? null : domanda(p.getUUID(), Conti.annoDi(Vita.giorno(p)), now.n, now.ultima);
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				Prova now = PROVE.get(p.getUUID());
				if (now != null && action.matches("[0-2]")) {
					risponde(p, now, Integer.parseInt(action));
				}
			}
		});
	}

	/** What the window of the registry says of it, and the button to put one's name down. */
	static void voce(ServerPlayer p, Pagina.Penna w) {
		long day = Vita.giorno(p), next = Concorso.prossimo(day);
		Concorso c = di(p);
		if (c.assunto()) {
			w.piccolo(t("sei_dei_nostri", c.turni()));
		} else if (c.iscritto() == Conti.annoDi(next)) {
			w.buono(t("iscritto", Agenda.data(next)));
		} else if (Concorso.aperto(day)) {
			w.testo(t("bando", Concorso.posti(), Agenda.data(next))).tasto(t("iscriviti", Money.format((long) Dati.numero("sportelli", "concorso", "tassa"))), Anagrafe.KIND + ":concorso");
		}
	}

	static void iscrive(ServerPlayer p) {
		long day = Vita.giorno(p), next = Concorso.prossimo(day);
		Concorso c = di(p);
		if (c.assunto() || c.iscritto() == Conti.annoDi(next) || !Concorso.aperto(day)) {
			return;
		}
		if (!MieCarte.di(p).valida(day)) {
			Vita.scrive(p, ChatFormatting.GOLD, "concorso.msg.carta");
			return;
		}
		if (!EconomyService.pay(p, (long) Dati.numero("sportelli", "concorso", "tassa"), "trapani_mafia.ledger.tassa_concorso", "Trapani")) {
			Vita.sotto(p, ChatFormatting.YELLOW, "anagrafe.msg.soldi");
			return;
		}
		metti(p, c.iscrive(Conti.annoDi(next)));
		Agenda.segna(p, next, Concorso.DALLE, T + "agenda");
		Vita.scrive(p, ChatFormatting.GREEN, "concorso.msg.iscritto", Agenda.data(next));
	}

	/** Every second or so: the morning of the test, and the list. */
	static void tick(ServerPlayer p, long day, double hour) {
		Concorso c = di(p);
		if (c.iscritto() == Conti.annoDi(day) && Concorso.giorno(day) == day) {
			int[] hall = Piazze.municipio("trapani");
			boolean there = hall != null && Math.hypot(p.getX() - hall[0], p.getZ() - hall[1]) < VICINO;
			if (hour >= Concorso.DALLE && hour < Concorso.ALLE && there && !PROVE.containsKey(p.getUUID())) {
				PROVE.put(p.getUUID(), new Prova());
				Vita.scrive(p, ChatFormatting.AQUA, "concorso.msg.comincia", Concorso.candidati());
				Pagine.mostra(p, KIND + ":");
			} else if (hour >= 7.5 && hour < 8 && AVVISATO.getOrDefault(p.getUUID(), -1L) != day) {
				AVVISATO.put(p.getUUID(), day);
				PhoneService.notify(p, t("mittente"), "comune", t("sms.oggi"));
			}
		}
		if (c.fatto() >= 0 && c.saputo() < 0 && day > Concorso.giorno(c.fatto() * it.trapanimafia.core.CityCalendar.CYCLE)) {
			Concorso now = c.sa(day);
			metti(p, now);
			String how = now.assunto() && !c.assunto() ? "vinto" : now.voto() >= Concorso.IDONEO ? "idoneo" : "no";
			PhoneService.notify(p, t("mittente"), "comune", t("sms." + how, now.posto(), now.voto()));
			if (p.containerMenu == p.inventoryMenu && !p.isPassenger()) {
				Pagine.mostra(p, KIND + ":lista");
			}
		}
	}

	private static final it.trapanimafia.core.Oggi AVVISATO = new it.trapanimafia.core.Oggi("concorso_oggi");

	private static void risponde(ServerPlayer p, Prova now, int button) {
		long year = Conti.annoDi(Vita.giorno(p));
		int question = Concorso.domande(p.getUUID(), year)[now.n];
		now.ultima = Concorso.risposte(p.getUUID(), year, question)[button] == 0;
		now.giuste += now.ultima ? 1 : 0;
		now.n++;
		if (now.n >= Concorso.domande()) {
			PROVE.remove(p.getUUID());
			metti(p, di(p).sostiene(year, now.giuste));
			Pagine.chiudi(p);
			Vita.scrive(p, ChatFormatting.GREEN, "concorso.msg.consegnato");
		}
	}

	// ------------------------------------------------------------------ the sheets

	/** A question. Pure. */
	static Pagina domanda(UUID who, long year, int n, Boolean last) {
		int q = Concorso.domande(who, year)[Math.min(n, Concorso.domande() - 1)];
		Pagina.Penna w = new Pagina.Penna().titolo(t("prova", n + 1, Concorso.domande()));
		if (last != null) {
			w.piccolo(t(last ? "giusta" : "sbagliata"));
		}
		w.testo(t("domanda." + q));
		int[] order = Concorso.risposte(who, year, q);
		for (int k = 0; k < order.length; k++) {
			w.tasto(t("domanda." + q + "." + order[k]), KIND + ":" + k);
		}
		return w.pagina("concorso");
	}

	/** The list: the first ones by their number, as such lists are, and oneself. Pure. */
	static Pagina lista(Concorso c, String name) {
		double[] others = Concorso.altri(c.fatto());
		Pagina.Penna w = new Pagina.Penna().titolo(t("lista")).piccolo(t("lista.testo", Concorso.candidati() + 1, Concorso.posti()));
		boolean mine = false;
		for (int k = 0, row = 1; k < 7; row++) {
			if (row == c.posto()) {
				w.buono(t("lista.riga", row, name, c.voto()));
				mine = true;
				continue;
			}
			w.dato(t("lista.numero", row, 1000 + (int) Math.floorMod(it.trapanimafia.world.gen.CityHash.mix(c.fatto() * 977 + k), 9_000L)), Component.literal(String.valueOf(others[k])));
			k++;
		}
		if (!mine) {
			w.piccolo(Component.literal("…")).testo(t("lista.riga", c.posto(), name, c.voto()));
		}
		return w.riga().testo(t(c.assunto() ? "lista.vinto" : c.voto() >= Concorso.IDONEO ? "lista.idoneo" : "lista.no")).pagina("concorso");
	}
}
