package it.trapanimafia.usi.quartiere;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.ModLang;
import it.trapanimafia.core.Oggi;
import it.trapanimafia.core.Scelte;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.economy.Money;
import it.trapanimafia.economy.shop.Aspetto;
import it.trapanimafia.phone.NewsDesk;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.abitare.Abitare;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import it.trapanimafia.world.city.CityFeatures.Poi;
import it.trapanimafia.world.guide.Luoghi;
import it.trapanimafia.world.guide.Orari;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * What one can ask over some counters besides what they sell: at the tobacconist's the bills and the stamps, no lottery and no bets (phase 22 [CO-43]); at the newsagent's what the paper says, and
 * a voice more for who has bought it (CO-10); at the barber's an appointment, at the beautician's half an hour for one's face (CO-40). Server thread.
 */
public final class Sportelli implements DialogueOptions.Provider {
	private static final String K = "trapani_mafia.sportelli.";
	static final long COMMISSIONE = 150, FRANCOBOLLO = 130, VISO = 2_500, SCONTO_TURNO = 300;
	private static final Oggi SPEDITA = new Oggi("cartolina_spedita"), VOCE = new Oggi("voce_edicola");
	/** Who has an appointment with a barber: with whom, on which day, at what hour. */
	record Turno(UUID chi, long day, double hour) {
	}

	private static final Map<UUID, Turno> TURNI = new HashMap<>();

	private Sportelli() {
	}

	public static void register() {
		DialogueOptions.register(new Sportelli());
		net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STOPPED.register(s -> TURNI.clear());
		Pagine.register("tabacchi", new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				return tabacchi(p);
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				Sportelli.tasto(p, action);
			}
		});
	}

	private static MutableComponent t(String key, Object... args) {
		return Component.translatable(K + key, args);
	}

	private static long giorno(ServerPlayer p) {
		return CityCalendar.day(p.level().getServer().overworld().getOverworldClockTime());
	}

	private static double ora(ServerPlayer p) {
		return CityCalendar.hour(p.level().getServer().overworld().getOverworldClockTime());
	}

	/** The kind of place somebody is working at now, or null. */
	private static PoiKind banco(CittadinoEntity npc, Resident r) {
		if (npc.activity() != Activity.WORK || r.work().poiRef() == 0) {
			return null;
		}
		Poi at = Luoghi.di(r.work().poiRef(), r.work().x(), r.work().z());
		return at == null ? null : at.kind();
	}

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		PoiKind at = banco(npc, r);
		if (at == null) {
			return;
		}
		switch (at) {
			case TOBACCO -> out.add(new DialogueOptions.Option("tabacchi_apri", t("opzione.tabacchi"), 66));
			case NEWSAGENT -> out.add(new DialogueOptions.Option("edicola_notizie", t("opzione.edicola"), 66));
			case HAIRDRESSER -> {
				if (!TURNI.containsKey(p.getUUID()) || TURNI.get(p.getUUID()).day < giorno(p)) {
					out.add(new DialogueOptions.Option("barbiere_turno", t("opzione.barbiere"), 66));
				}
			}
			case BEAUTY -> out.add(new DialogueOptions.Option("estetista_viso", t("opzione.viso", Money.format(VISO)), 66));
			default -> {
			}
		}
	}

	private static DialogueOptions.Reply dice(String key, Object... args) {
		return DialogueOptions.Reply.of(Spoken.of(ModLang.text(ModLang.SICILIAN, K + key, args), ModLang.text(ModLang.ITALIAN, K + key, args), ModLang.text(ModLang.ENGLISH, K + key, args), "bottega"));
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		return switch (id) {
			case "tabacchi_apri" -> {
				Pagine.mostra(p, "tabacchi:");
				yield dice("tabacchi.prego");
			}
			case "edicola_notizie" -> edicola(p, r);
			case "barbiere_turno" -> {
				double at = turno(ora(p), r.id().getLeastSignificantBits());
				if (at < 0) {
					yield dice("barbiere.domani");
				}
				TURNI.put(p.getUUID(), new Turno(r.id(), giorno(p), at));
				it.trapanimafia.phone.Agenda.segna(p, giorno(p), at, K + "barbiere.agenda");
				yield dice("barbiere.segnato", Orari.clock(at));
			}
			case "estetista_viso" -> {
				if (!EconomyService.pay(p, VISO, "trapani_mafia.ledger.estetista", r.fullName())) {
					yield dice("viso.credito");
				}
				Aspetto.cura(p, Aspetto.Cura.VISO);
				yield dice("viso.fatto");
			}
			default -> null;
		};
	}

	/** The next free place of a barber after an hour: every half hour from nine to seven, two in five are taken; -1 when the day is over. Pure. */
	static double turno(double hour, long seed) {
		for (double at = Math.max(9, Math.ceil(hour * 2 + 1) / 2); at <= 19; at += 0.5) {
			if (at >= 13 && at < 16 || Math.floorMod(it.trapanimafia.world.gen.CityHash.mix(seed ^ (long) (at * 2)), 5L) < 2) {
				continue;
			}
			return at;
		}
		return -1;
	}

	/** Whether somebody has come at their hour: a quarter before, a quarter after; the appointment is over then. How much less they pay. */
	public static long puntuale(ServerPlayer p, UUID barber) {
		Turno t = TURNI.get(p.getUUID());
		if (t == null || !t.chi.equals(barber) || t.day != giorno(p) || Math.abs(ora(p) - t.hour) > 0.3) {
			return 0;
		}
		TURNI.remove(p.getUUID());
		return SCONTO_TURNO;
	}

	/** Whether somebody with an appointment has come long after it: they wait like the others. */
	public static boolean inRitardo(ServerPlayer p, UUID barber) {
		Turno t = TURNI.get(p.getUUID());
		return t != null && t.chi.equals(barber) && t.day == giorno(p) && ora(p) > t.hour + 0.3 && TURNI.remove(p.getUUID()) != null;
	}

	// ------------------------------------------------------------------ the newsagent

	/** What the newsagent has to say of a headline, by what it is about. Pure. */
	static String commento(String headline, long day) {
		for (String[] about : new String[][] {{"comitato", "coraggio"}, {"protezione", "coraggio"}, {"commercio_libero", "coraggio"}, {"bene_confiscato", "coraggio"}, {"strada", "strade"}, {"lavori", "strade"}, {"autovelox", "strade"}, {"acqua", "acqua"},
				{"relazione_dia", "serio"}, {"memoria", "serio"}, {"ventuno", "serio"}, {"granata", "palla"}, {"trapani_calcio", "palla"}, {"basket", "palla"}, {"patto_rumore", "rumore"}, {"scursunera", "gola"}, {"sagra", "gola"}}) {
			if (headline.contains(about[0])) {
				return about[1];
			}
		}
		return String.valueOf(Math.floorMod(headline.hashCode() * 31L + day, 6L));
	}

	private static DialogueOptions.Reply edicola(ServerPlayer p, Resident r) {
		long day = giorno(p);
		String head = NewsDesk.words(NewsDesk.headlines(day, p.level().getServer().overworld().getSeed()).getFirst());
		boolean paper = java.util.stream.IntStream.range(0, p.getInventory().getContainerSize()).anyMatch(i -> BuiltInRegistries.ITEM.getKey(p.getInventory().getItem(i).getItem()).getPath().equals("giornale"));
		if (paper && VOCE.getOrDefault(p.getUUID(), Long.MIN_VALUE) != day) {
			VOCE.put(p.getUUID(), day);
			p.sendSystemMessage(t("edicola.in_piu." + Math.floorMod(day + r.id().getLeastSignificantBits(), 6L)).withStyle(ChatFormatting.YELLOW));
		}
		p.sendSystemMessage(Component.translatable(head).withStyle(ChatFormatting.GRAY));
		return dice("edicola." + commento(head, day));
	}

	// ------------------------------------------------------------------ the tobacconist

	private static Pagina tabacchi(ServerPlayer p) {
		Pagina.Penna w = new Pagina.Penna().titolo(t("tabacchi")).testo(t("tabacchi.testo"));
		List<Abitare.DaPagare> bills = Abitare.daPagare(p);
		w.riga().titolo(t("bollette"));
		if (bills.isEmpty()) {
			w.piccolo(t("bollette.niente"));
		}
		for (int k = 0; k < bills.size() && k < 12; k++) {
			Abitare.DaPagare b = bills.get(k);
			w.tasto(t("bolletta", Component.translatable("trapani_mafia.abitare.voce." + b.voce()), Money.format(b.cents() + COMMISSIONE)), "tabacchi:paga:" + k).piccolo(Component.literal(b.dove()));
		}
		w.riga().titolo(t("posta")).tasto(t("cartolina", Money.format(FRANCOBOLLO)), "tabacchi:cartolina").piccolo(t("niente_lotto"));
		return w.pagina("tabacchi");
	}

	private static boolean vicino(ServerPlayer p) {
		return !Luoghi.vicini(p.getX(), p.getZ(), 24, k -> k == PoiKind.TOBACCO).isEmpty();
	}

	private static void tasto(ServerPlayer p, String action) {
		if (!vicino(p)) {
			p.sendSystemMessage(t("lontano").withStyle(ChatFormatting.GRAY));
			return;
		}
		String[] w = action.split(":");
		if (w[0].equals("paga") && w.length > 1 && w[1].matches("\\d{1,2}")) {
			List<Abitare.DaPagare> bills = Abitare.daPagare(p);
			int k = Integer.parseInt(w[1]);
			if (k < bills.size() && Abitare.paga(p, bills.get(k), COMMISSIONE)) {
				p.level().playSound(null, p.blockPosition(), Banco.CASSA, SoundSource.PLAYERS, 0.4f, 1);
				p.sendSystemMessage(t("pagata", Money.format(bills.get(k).cents())).withStyle(ChatFormatting.GREEN));
			}
			return;
		}
		if (w[0].equals("cartolina")) {
			cartolina(p);
		}
	}

	private static boolean cartolina(ItemStack s) {
		return !s.isEmpty() && BuiltInRegistries.ITEM.getKey(s.getItem()).getPath().startsWith("cartolina_");
	}

	/** To whom one writes: those one gets on with best, three of them. */
	private static void cartolina(ServerPlayer p) {
		int slot = java.util.stream.IntStream.range(0, p.getInventory().getContainerSize()).filter(i -> cartolina(p.getInventory().getItem(i))).findFirst().orElse(-1);
		if (slot < 0) {
			p.sendSystemMessage(t("cartolina.serve").withStyle(ChatFormatting.GOLD));
			return;
		}
		if (SPEDITA.getOrDefault(p.getUUID(), Long.MIN_VALUE) == giorno(p) || ResidentsFeature.census() == null) {
			p.sendSystemMessage(t("cartolina.domani").withStyle(ChatFormatting.GRAY));
			return;
		}
		List<Resident> dear = ResidentsFeature.census().residents().stream().filter(r -> r.alive && r.relationOrNull(p.getUUID()) != null && r.relationOrNull(p.getUUID()).affinity > 0)
				.sorted(Comparator.comparingInt((Resident r) -> -r.relationOrNull(p.getUUID()).affinity)).limit(3).toList();
		if (dear.isEmpty()) {
			p.sendSystemMessage(t("cartolina.nessuno").withStyle(ChatFormatting.GRAY));
			return;
		}
		List<Scelte.Opzione> options = new ArrayList<>();
		for (Resident r : dear) {
			options.add(new Scelte.Opzione(Component.literal(r.fullName()), q -> {
				if (cartolina(q.getInventory().getItem(slot)) && EconomyService.pay(q, FRANCOBOLLO, "trapani_mafia.ledger.francobollo", r.fullName())) {
					q.getInventory().getItem(slot).shrink(1);
					SPEDITA.put(q.getUUID(), giorno(q));
					r.relation(q.getUUID()).changeAffinity(3);
					ResidentsFeature.markDirty();
					q.level().playSound(null, q.blockPosition(), SoundEvents.BOOK_PAGE_TURN.value(), SoundSource.PLAYERS, 0.7f, 1.2f);
					q.sendSystemMessage(t("cartolina.spedita", r.fullName()).withStyle(ChatFormatting.GREEN));
				}
			}));
		}
		Scelte.chiedi(p, t("posta"), t("cartolina.a_chi"), options);
	}
}
