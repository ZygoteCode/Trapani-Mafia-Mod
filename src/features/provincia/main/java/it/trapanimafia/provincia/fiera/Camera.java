package it.trapanimafia.provincia.fiera;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.dialogue.Dialogue;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.economy.Money;
import it.trapanimafia.provincia.Tabella;
import it.trapanimafia.provincia.impresa.Impresa;
import it.trapanimafia.provincia.impresa.Imprese;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Census;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.Programme;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.gen.OurPlaces;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemLore;

import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/**
 * The counter of the Chamber of Commerce (phase 25 [IT-54]), in Corso Italia: the extract of one's enterprise, what a denomination asks for, a place at the fair. One clerk, the mornings and two afternoons.
 * Server thread, but for the page.
 */
public final class Camera implements DialogueOptions.Provider {
	public static final String NAME = "Camera di Commercio";
	private static final String K = "trapani_mafia.camera_commercio.";
	private static UUID clerk;
	private static Object clerkOf;

	private Camera() {
	}

	static Component t(String key, Object... args) {
		return Component.translatable(K + key, args);
	}

	public static void register() {
		DialogueOptions.register(new Camera());
		Programme.register(Camera::duty);
		Pagine.register("camera", new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				long day = CityCalendar.day(p.level().getServer().overworld().getOverworldClockTime());
				return Camera.pagina(Imprese.mia(p.getUUID().toString()), Fiere.di(p), it.trapanimafia.provincia.podere.Terreni.denominazioni(p), day);
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				if (action.equals("fiera")) {
					Pagine.mostra(p, "fiera:");
				} else if (action.equals("visura")) {
					visura(p);
				}
			}
		});
	}

	/** Its hours: every morning of work, the afternoon on Tuesday and on Thursday. Pure. */
	public static boolean aperta(long day, double hour) {
		int w = CityCalendar.weekday(day);
		return w < 5 && !CityCalendar.holiday(day) && (hour >= 8.5 && hour < 13 || (w == 1 || w == 3) && hour >= 15 && hour < 17);
	}

	static OurPlaces.Place place() {
		CityRepository.Loaded city = CityRepository.get();
		return city == null ? null : OurPlaces.all(city.data(), city.index()).stream().filter(p -> NAME.equals(p.name())).findFirst().orElse(null);
	}

	/** The clerk: somebody of the offices of the town, the same every time. */
	private static synchronized UUID impiegato() {
		Census census = ResidentsFeature.census();
		if (census != null && clerkOf != census) {
			clerkOf = census;
			clerk = census.residents().stream().filter(r -> r.alive && r.profession() == Profession.IMPIEGATO && r.identity().age() >= 30 && r.identity().age() <= 64 && r.faction.isEmpty())
					.min(Comparator.comparingLong(r -> CityHash.mix(r.id().getLeastSignificantBits() ^ 0xCA3E2AL))).map(Resident::id).orElse(null);
		}
		return clerk;
	}

	private static Programme.Duty duty(Resident r, long day, double hour) {
		if (!r.id().equals(impiegato()) || !aperta(day, hour)) {
			return null;
		}
		OurPlaces.Place p = place();
		return p == null ? null : new Programme.Duty(Activity.WORK, p.doorX(), p.doorZ());
	}

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		if (r.id().equals(impiegato()) && npc.distanceTo(p) <= 8 && r.activity == Activity.WORK) {
			out.add(new DialogueOptions.Option("camera_sportello", t("opzione"), 20));
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		if (!id.equals("camera_sportello") || !r.id().equals(impiegato())) {
			return null;
		}
		Pagine.mostra(p, "camera:");
		return Dialogue.say(npc, r, p, "camera.sportello", null).map(DialogueOptions.Reply::of).orElse(null);
	}

	/** The number an enterprise has in the register of the province. Pure. */
	static long rea(String who) {
		return Tabella.intero("camera.rea") + Math.floorMod(CityHash.mix(who.hashCode() * 31L), 9_999L);
	}

	/** The lines of an extract. */
	private static List<Component> righe(Impresa i) {
		return List.of(t("riga.nome", i.nome), t("riga.forma", Component.translatable("trapani_mafia.impresa.forma." + i.forma)), t("riga.sede", it.trapanimafia.core.provincia.Comuni.of(i.comune).nome()),
				t("riga.attivita", Component.translatable("trapani_mafia.impresa.settore." + i.settore().id())), t("riga.rea", rea(i.chi)), t("riga.addetti", i.addetti.size()), t("riga.stato", t(i.sospesa() ? "sospesa" : "attiva")));
	}

	/** Pure. @param names how many barrels have the name of the zone */
	static Pagina pagina(Impresa i, Iscrizione fair, int names, long day) {
		Pagina.Penna w = new Pagina.Penna().titolo(t("titolo")).piccolo(t("orari"));
		w.riga().titolo(t("registro"));
		if (i == null || !i.attiva()) {
			w.testo(t("nessuna"));
		} else {
			righe(i).forEach(w::testo);
			w.tasto(t("tasto.visura", Money.format(Tabella.cents("camera.visura"))), "camera:visura");
		}
		w.riga().titolo(t("denominazioni")).testo(t("denominazioni_come", Tabella.intero("cantina.punteggio")));
		if (names > 0) {
			w.buono(t(names == 1 ? "una_botte" : "botti", names));
		}
		long next = Fiera.prossima(day);
		w.riga().titolo(PaginaFiera.t("titolo")).testo(t("fiera", it.trapanimafia.provincia.podere.PaginaTerre.giorni(next - day))).tasto(t("tasto.fiera"), "camera:fiera");
		PaginaFiera.premi(w, fair);
		return w.pagina("camera");
	}

	private static void visura(ServerPlayer p) {
		Impresa i = Imprese.mia(p.getUUID().toString());
		if (i == null || !i.attiva() || !EconomyService.pay(p, Tabella.cents("camera.visura"), "trapani_mafia.ledger.camera", NAME)) {
			return;
		}
		ItemStack sheet = new ItemStack(Items.PAPER);
		sheet.set(DataComponents.CUSTOM_NAME, t("visura", i.nome).copy().withStyle(s -> s.withItalic(false)));
		sheet.set(DataComponents.LORE, new ItemLore(righe(i).stream().map(c -> (Component) c.copy().withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY))).toList()));
		if (!p.getInventory().add(sheet)) {
			p.drop(sheet, false, net.minecraft.util.Prediction.SERVER_ONLY);
		}
	}
}
