package it.trapanimafia.quotidiano.sportelli;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.economy.Money;
import it.trapanimafia.economy.Wallet;
import it.trapanimafia.phone.Agenda;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.quotidiano.QuotidianoSuoni;
import it.trapanimafia.quotidiano.Vita;
import it.trapanimafia.quotidiano.sportelli.Sede.Tipo;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.RealEstateService;
import it.trapanimafia.realestate.abitare.Abitare;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.world.gen.OurPlaces;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/**
 * «CAF Penna e Pazienza» (phase 32 [AD-13]): somebody with a pen and a lot of patience, a folder, three papers to bring. The figure of the household, for the bills; the yearly return, in its season. Who has all the papers is done in a
 * morning; who lacks one is told which and where. Server thread.
 */
final class Caf {
	static final String KIND = "caf_sportello", T = "trapani_mafia.caf.";
	private static AttachmentType<Conti> conti;

	private Caf() {
	}

	static Component t(String key, Object... args) {
		return Component.translatable(T + key, args);
	}

	static Conti di(ServerPlayer p) {
		return p.getAttachedOrElse(conti, Conti.NIENTE);
	}

	private static void metti(ServerPlayer p, Conti c) {
		p.setAttached(conti, c);
	}

	static void register() {
		conti = AttachmentRegistry.create(TrapaniIds.id("conti_famiglia"), b -> b.persistent(Conti.CODEC).copyOnDeath());
		Abitare.sociale = p -> di(p).sconto(Vita.giorno(p));
		Pagine.register(KIND, new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				return Uffici.allo(p, Tipo.CAF) == null ? null : ingresso(di(p), MieCarte.di(p), Vita.giorno(p), stima(p));
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				if (Uffici.allo(p, Tipo.CAF) != null) {
					fa(p, action);
				}
			}
		});
		MieCarte.SCADENZE.add((p, w) -> {
			Conti c = di(p);
			long day = Vita.giorno(p);
			if (c.isee() >= 0 && day <= c.fino()) {
				w.riga().dato(t("isee"), Component.literal(Money.format(c.isee()))).piccolo(t(c.sconto(day) > 0 ? "isee.sconto" : "isee.niente", c.sconto(day)));
			}
		});
	}

	/** Since when a year of the game is counted, in ticks. */
	private static long unAnno(ServerPlayer p) {
		return p.level().getGameTime() - 24_000L * CityCalendar.CYCLE;
	}

	/** At what tick somebody made their last return. */
	private static final it.trapanimafia.core.Oggi DICHIARATE = new it.trapanimafia.core.Oggi("caf_dichiarazione");

	/** What the return of this year would give back. */
	private static long stima(ServerPlayer p) {
		Wallet w = EconomyService.wallet(p);
		long since = Math.max(unAnno(p), DICHIARATE.getOrDefault(p.getUUID(), Long.MIN_VALUE)); // what has been in a return is not in the next one
		return Conti.detrazione(Conti.salute(w.ledger(), since), Conti.rate(w.ledger(), since));
	}

	private static long isee(ServerPlayer p) {
		MinecraftServer server = p.level().getServer();
		Wallet w = EconomyService.wallet(p);
		long first = 0, others = 0;
		for (var e : RealEstateService.holdings(server, p.getUUID())) {
			if (RealEstateService.casa(e.getValue()) && RealEstateService.posseduta(e.getValue())) {
				long worth = RealEstateService.valore(server, e.getKey(), e.getValue());
				others += Math.min(first, worth);
				first = Math.max(first, worth);
			}
		}
		return Conti.calcola(Conti.reddito(w.ledger(), unAnno(p)), w.total(), first, others, 1);
	}

	private static void fa(ServerPlayer p, String action) {
		long day = Vita.giorno(p);
		Conti c = di(p);
		Carte papers = MieCarte.di(p);
		CittadinoEntity who = Uffici.impiegato(p);
		if (action.equals("isee") && c.pronto() < 0 && manca(papers, day) == null) {
			metti(p, c.chiede(day, isee(p)));
			MieCarte.metti(p, papers.senza(Carte.GIACENZA));
			Agenda.segna(p, di(p).pronto(), 9, T + "agenda");
			Vita.scrive(p, ChatFormatting.GREEN, "caf.msg.isee", Agenda.data(di(p).pronto()));
		} else if (action.equals("dichiarazione") && Conti.stagione(day) && c.anno() != Conti.annoDi(day) && papers.valida(day)) {
			long back = stima(p);
			DICHIARATE.put(p.getUUID(), p.level().getGameTime());
			metti(p, c.dichiara(day, back));
			Vita.scrive(p, ChatFormatting.GREEN, back > 0 ? "caf.msg.dichiarazione" : "caf.msg.dichiarazione_zero", Money.format(back), back > 0 ? Agenda.data(di(p).quando()) : "");
		} else {
			return;
		}
		if (who != null) {
			who.gesture(Gesto.SCRIVE);
		}
		Vita.suona(p, QuotidianoSuoni.TIMBRO, 0.8f, 0.94f);
	}

	/** Which paper is missing for the figure of the household, or null when they are all there. Pure. */
	static String manca(Carte c, long day) {
		return !c.valida(day) ? "carta" : !c.ha(Carte.FAMIGLIA, day) ? Carte.FAMIGLIA : !c.ha(Carte.GIACENZA, day) ? Carte.GIACENZA : null;
	}

	/** Every five seconds: what is ready, what comes back. */
	static void tick(ServerPlayer p, long day) {
		Conti c = di(p);
		if (c.pronto() >= 0 && day >= c.pronto()) {
			Conti now = c.arriva(day);
			metti(p, now);
			PhoneService.notify(p, Component.literal(OurPlaces.CAF), "caf", t(Conti.basso(now.isee()) ? "sms.basso" : "sms.alto", Money.format(now.isee()), now.sconto(day)));
			Pagine.rinfresca(p, MieCarte.APP);
		}
		if (c.quando() >= 0 && day >= c.quando()) {
			long back = c.rimborso();
			metti(p, di(p).rimborsato());
			EconomyService.earn(p, back, true, "trapani_mafia.ledger.dichiarazione", OurPlaces.CAF);
			PhoneService.notify(p, Component.literal(OurPlaces.CAF), "caf", t("sms.rimborso", Money.format(back)));
		}
	}

	/** What there is on the table. Pure. */
	static Pagina ingresso(Conti c, Carte papers, long day, long back) {
		Pagina.Penna w = new Pagina.Penna().titolo(Component.literal(OurPlaces.CAF)).testo(t("prego")).riga().titolo(t("isee"));
		if (c.pronto() >= 0) {
			w.buono(t("isee.aspetta", Agenda.data(c.pronto())));
		} else {
			if (c.isee() >= 0 && day <= c.fino()) {
				w.dato(t("isee.tuo"), Component.literal(Money.format(c.isee()))).piccolo(t(c.sconto(day) > 0 ? "isee.sconto" : "isee.niente", c.sconto(day)));
			}
			w.testo(t("isee.serve"));
			for (String paper : java.util.List.of("carta", Carte.FAMIGLIA, Carte.GIACENZA)) {
				boolean has = paper.equals("carta") ? papers.valida(day) : papers.ha(paper, day);
				Component line = t("serve." + paper);
				if (has) {
					w.buono(line);
				} else {
					w.male(line).piccolo(t("dove." + paper));
				}
			}
			if (manca(papers, day) == null) {
				w.tasto(t("isee.fai"), KIND + ":isee");
			}
		}
		w.riga().titolo(t("dichiarazione"));
		if (c.anno() == Conti.annoDi(day)) {
			w.buono(t(c.rimborso() > 0 ? "dichiarazione.arriva" : "dichiarazione.fatta", Money.format(c.rimborso())));
		} else if (!Conti.stagione(day)) {
			w.piccolo(t("dichiarazione.fuori"));
		} else {
			w.testo(t("dichiarazione.testo")).dato(t("dichiarazione.stima"), Component.literal(Money.format(back))).tasto(t("dichiarazione.fai"), KIND + ":dichiarazione");
		}
		return w.pagina("caf");
	}
}
