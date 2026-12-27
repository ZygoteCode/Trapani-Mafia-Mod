package it.trapanimafia.quotidiano.sportelli;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.Documento;
import it.trapanimafia.core.TrapaniConfig;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.phone.Agenda;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.provincia.Municipio;
import it.trapanimafia.quotidiano.QuotidianoFeature;
import it.trapanimafia.quotidiano.Vita;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.compra.Disegno;
import it.trapanimafia.realestate.compra.Pagina;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BiConsumer;

/**
 * The papers a player has, and the app that keeps them (phase 32 [AD-9, AD-10, AD-12]): until when the card is good, the number to switch it on, the certificates; once it is on, a certificate comes on the telephone and there is no queue
 * for it any more, which is what it was made for. What else falls due is told here by whoever keeps it. Server thread.
 */
public final class MieCarte {
	static final String APP = "carte", T = "trapani_mafia.carte.";
	private static AttachmentType<Carte> carte;
	/** What the other parts add to the page: the insurance, the inspection, the household figures. */
	public static final List<BiConsumer<ServerPlayer, Pagina.Penna>> SCADENZE = new CopyOnWriteArrayList<>();

	private MieCarte() {
	}

	static void register() {
		carte = AttachmentRegistry.create(TrapaniIds.id("carte_cittadino"), b -> b.persistent(Carte.CODEC).copyOnDeath());
		Documento.valido = p -> !TrapaniConfig.get().everyday.documents || di(p).valida(Vita.giorno(p));
		Pagine.app(APP, new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				Pagina.Penna w = scritta(di(p), Vita.giorno(p), p.getGameProfile().name());
				SCADENZE.forEach(s -> s.accept(p, w));
				return w.pagina(APP);
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				MieCarte.tasto(p, action);
			}
		});
	}

	static Carte di(ServerPlayer p) {
		return p.getAttachedOrElse(carte, Carte.NIENTE);
	}

	static void metti(ServerPlayer p, Carte c) {
		p.setAttached(carte, c);
		Pagine.rinfresca(p, APP);
	}

	static long seme(UUID who) {
		return who.getMostSignificantBits() ^ who.getLeastSignificantBits();
	}

	/** The town one is registered in; that of the city for who has never asked. */
	static String comune(ServerPlayer p) {
		String home = p.getAttachedOrElse(Municipio.FASCICOLO, Municipio.Fascicolo.VUOTO).residenza();
		Comuni.Profilo c = home.isEmpty() ? null : Comuni.of(home);
		return c == null ? "Trapani" : c.nome();
	}

	/** Every five seconds: the first card, what is about to expire, what is ready. */
	static void tick(ServerPlayer p, long day) {
		Carte c = di(p);
		if (!c.vista()) {
			metti(p, Carte.prima(day, seme(p.getUUID())));
			return;
		}
		if (!TrapaniConfig.get().everyday.documents) {
			return;
		}
		boolean soon = c.chiesta() < 0 && (c.emessa() < 0 ? c.vecchia() - day == 3 : c.fino() - day == 5);
		if (soon && AVVISI.getOrDefault(p.getUUID(), -1L) != day) {
			AVVISI.put(p.getUUID(), day);
			PhoneService.notify(p, Component.translatable(T + "mittente"), "comune", Component.translatable(T + (c.emessa() < 0 ? "sms.vecchia" : "sms.scade"), Agenda.data(c.emessa() < 0 ? c.vecchia() : c.fino())));
		}
		if (c.pronta(day) && PRONTE.getOrDefault(p.getUUID(), -1L) != c.pronta()) {
			PRONTE.put(p.getUUID(), c.pronta());
			PhoneService.notify(p, Component.translatable(T + "mittente"), "comune", Component.translatable(T + "sms.pronta"));
		}
	}

	private static final it.trapanimafia.core.Oggi AVVISI = new it.trapanimafia.core.Oggi("carta_avviso"), PRONTE = new it.trapanimafia.core.Oggi("carta_pronta");

	/** The card in the hand: its own, one looks at it; somebody else's, one takes it back. */
	static void mostra(ServerPlayer p, ItemStack stack) {
		UUID whose = stack.get(CartaItem.TITOLARE);
		Carte c = di(p);
		if (whose == null || !whose.equals(p.getUUID())) {
			Vita.scrive(p, ChatFormatting.GRAY, "carta.di_altri");
			return;
		}
		if (c.emessa() < 0) {
			Vita.scrive(p, ChatFormatting.GRAY, "carta.annullata");
			return;
		}
		ServerPlayNetworking.send(p, new Messaggi.Mostra(p.getUUID(), p.getGameProfile().name(), comune(p), Agenda.breve(c.emessa()) + ", " + anno(c.emessa()), Agenda.breve(c.fino()) + ", " + anno(c.fino()), c.serie(seme(p.getUUID()))));
	}

	/** The years of the game have a number of their own: the first is one. */
	static String anno(long day) {
		return "anno " + (Math.floorDiv(day, (long) CityCalendar.CYCLE) + 1);
	}

	static ItemStack carta(ServerPlayer p) {
		ItemStack out = new ItemStack(QuotidianoFeature.CARTA);
		out.set(CartaItem.TITOLARE, p.getUUID());
		return out;
	}

	private static void tasto(ServerPlayer p, String action) {
		Carte c = di(p);
		long day = Vita.giorno(p);
		if (action.startsWith("attiva/")) {
			if (c.emessa() < 0 || c.attiva() || c.bloccata()) {
				return;
			}
			Carte then = c.prova(action.substring(7));
			metti(p, then);
			Vita.scrive(p, then.attiva() ? ChatFormatting.GREEN : ChatFormatting.GOLD, then.attiva() ? "carte.msg.attiva" : then.bloccata() ? "carte.msg.bloccata" : "carte.msg.sbagliato", Carte.TENTATIVI - then.sbagli());
			return;
		}
		if (action.startsWith("scarica/") && c.attiva() && c.elettronica(day)) {
			String kind = action.substring(8);
			if (List.of(Carte.NASCITA, Carte.RESIDENZA, Carte.FAMIGLIA).contains(kind)) {
				metti(p, c.certificato(kind, day));
				Vita.scrive(p, ChatFormatting.GREEN, "carte.msg.scaricato", Component.translatable(T + "certificato." + kind));
			}
			return;
		}
		if (action.equals("dove")) {
			Anagrafe.portami(p);
		}
	}

	// ------------------------------------------------------------------ the page

	/** The card as it is drawn on the telephone: grey the one of paper, light blue the other. */
	static Disegno figura(boolean plastic, String name) {
		int w = Disegno.LARGO;
		Disegno d = new Disegno(66);
		int paper = plastic ? 0xDCEBF1 : 0xE9DDC0, ink = plastic ? 0x2C6E8C : 0x8A6A3E;
		d.pieno(24, 3, w - 24, 63, paper).pieno(24, 3, w - 24, 12, ink).cornice(24, 3, w - 24, 63, ink);
		d.pieno(32, 18, 58, 48, 0xF7F3E8).pieno(39, 22, 51, 34, 0xD6A07A).pieno(38, 20, 52, 25, 0x4A2E1E).pieno(35, 36, 55, 48, 0x3F78B8).pieno(42, 27, 44, 29, 0x24262B).pieno(47, 27, 49, 29, 0x24262B);
		d.parola(66, 18, name.length() > 16 ? name.substring(0, 16) : name, 0x24262B);
		for (int k = 0; k < 3; k++) {
			d.pieno(66, 32 + 7 * k, 140 - 18 * k, 34 + 7 * k, plastic ? 0x9DB9C6 : 0xC4B184);
		}
		if (plastic) {
			d.pieno(134, 46, 150, 57, 0xD9B85A).linea(0x9C7F32, 134, 51, 150, 51).linea(0x9C7F32, 142, 46, 142, 57);
		} else {
			d.pieno(128, 42, 148, 58, 0xC9B98E).cornice(128, 42, 148, 58, 0xA3392E);
		}
		return d;
	}

	/** What one has, until when. Pure. */
	static Pagina.Penna scritta(Carte c, long day, String name) {
		boolean plastic = c.emessa() >= 0;
		Pagina.Penna w = new Pagina.Penna().titolo(t("titolo")).disegno(figura(plastic, name));
		long until = plastic ? c.fino() : c.vecchia();
		w.dato(t(plastic ? "elettronica" : "di_carta"), day <= until ? t("fino", Agenda.breve(until)) : t("scaduta"));
		if (c.chiesta() >= 0) {
			w.buono(t(c.pronta(day) ? "pronta" : "in_arrivo", Agenda.data(c.pronta()))).piccolo(t("ricevuta"));
		} else if (day > until) {
			w.male(t("serve")).tasto(t("dove"), APP + ":dove");
		}
		if (plastic && !c.attiva()) {
			if (c.bloccata()) {
				w.male(t("bloccata"));
			} else {
				w.testo(t("attiva.come")).tasto(t("attiva.tasto"), APP + ":attiva/*").piccolo(t("attiva.tentativi", Carte.TENTATIVI - c.sbagli()));
			}
		}
		w.riga().titolo(t("certificati"));
		boolean any = false;
		for (String kind : List.of(Carte.NASCITA, Carte.RESIDENZA, Carte.FAMIGLIA, Carte.GIACENZA)) {
			boolean has = c.ha(kind, day);
			any |= has;
			if (has) {
				w.dato(t("certificato." + kind), t("giorni", c.certificati().get(kind) - day));
			} else if (c.attiva() && c.elettronica(day) && !kind.equals(Carte.GIACENZA)) {
				w.tasto(t("scarica", t("certificato." + kind)), APP + ":scarica/" + kind);
			}
		}
		if (!any && !c.attiva()) {
			w.piccolo(t("certificati.niente"));
		}
		return w;
	}

	static Component t(String key, Object... args) {
		return Component.translatable(T + key, args);
	}
}
