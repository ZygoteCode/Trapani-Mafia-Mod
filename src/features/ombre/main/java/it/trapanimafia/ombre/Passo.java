package it.trapanimafia.ombre;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.TrapaniScheduler;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.factions.FactionsFeature;
import it.trapanimafia.factions.Profile;
import it.trapanimafia.food.FoodFeature;
import it.trapanimafia.ombre.Prevenzione.Giro;
import it.trapanimafia.ombre.Uscita.Bisogno;
import it.trapanimafia.personaggi.Accessorio;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Abito;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.sanita.Custodi;
import it.trapanimafia.sanita.Malori;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.live.Pieces;
import it.trapanimafia.world.live.SetUps;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Prediction;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * «Passo Accanto» (phase 30 [DD-31]), an invented name: Fridays along Via Torrearsa, Saturdays on the sea front, from nine to eleven, two people in a yellow waistcoat with a bag. Whoever wants to goes with them: four people on the way, each
 * with something they do not ask for. Nothing that has to do with any substance is ever carried, given or shown; it is not paid. Server thread.
 */
final class Passo implements DialogueOptions.Provider {
	static final String T = "trapani_mafia.ombre.passo.";
	static final String INSIEME = "passo/compagno", RESTA = "passo/altro";
	private static final double VEDE = 70, LI = 6;
	/** How long after the hour of going home an evening is still finished. */
	private static final double TARDI = 1.0;

	/** An evening of somebody who has gone along. */
	private static final class Sera {
		final long giorno;
		final Giro giro;
		final List<Integer> chi;
		int k, bene;
		/** What one has offered and they did not need; whether they have been answered, and at which tick; who is unwell. */
		Bisogno no;
		boolean fatto, detto;
		/** Whether the one with the bag walks with them: with the first who has asked, that evening. */
		final boolean insieme;
		long quando;
		UUID malato;

		Sera(long day, Giro g) {
			giorno = day;
			giro = g;
			chi = Uscita.stasera(day);
			insieme = SERE.values().stream().noneMatch(o -> o.insieme && o.giorno == day && o.k < Uscita.SERA);
		}
	}

	private static final Map<UUID, Sera> SERE = new HashMap<>();

	static void clear() {
		SERE.clear();
	}

	static void register() {
		DialogueOptions.register(new Passo());
		Custodi.veduta("passo", 60, 12);
		SetUps.register(Passo::panchine);
		Pagine.register("passo", new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				Sera s = SERE.get(p.getUUID());
				return s == null || s.k >= Uscita.SERA ? null : PaginaStrada.incontro(s.chi.get(s.k), s.k, s.no, s.fatto);
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				Sera s = SERE.get(p.getUUID());
				if (s == null || s.k >= Uscita.SERA || s.fatto || !accanto(p, s)) {
					return;
				}
				for (Bisogno b : Bisogno.values()) {
					if (b.id().equals(action)) {
						offre(p, s, b);
						Pagine.apri(p, "passo:");
					}
				}
			}
		});
	}

	private static Component t(String key, Object... args) {
		return Component.translatable(T + key, args);
	}

	/** A bench for whoever of the four is sitting: somebody has put it there, or it has always been there. */
	static List<SetUps.SetUp> panchine(long day) {
		Giro g = Prevenzione.giro(day);
		List<SetUps.SetUp> out = new ArrayList<>();
		List<Integer> all = g == null ? List.of() : Uscita.stasera(day);
		for (int k = 0; k < all.size(); k++) {
			if (Uscita.siede(all.get(k))) {
				out.add(panchina(g, k));
			}
		}
		return out;
	}

	static SetUps.SetUp panchina(Giro g, int k) {
		int[] at = g.posti().get(k + 1);
		return new SetUps.SetUp("passo/panchina/" + g.id() + "/" + k, at[0], at[1], Prevenzione.oreStrada()[0] - 0.5, 24, () -> new Pieces().add("panchina_pietra", at[0], CityTerrain.standY(at[0], at[1]), at[1], at[2]).blocks());
	}

	private static String chiave(ServerPlayer p, int k) {
		return "passo/persona/" + p.getUUID().toString().substring(0, 8) + "/" + k;
	}

	private static CittadinoEntity persona(ServerPlayer p, Sera s) {
		UUID who = s.malato != null ? s.malato : Custodi.chi(chiave(p, s.k));
		return who == null ? null : ResidentsFeature.director().entityOf(who);
	}

	private static boolean accanto(ServerPlayer p, Sera s) {
		CittadinoEntity e = persona(p, s);
		return e != null && e.distanceTo(p) < LI + 3;
	}

	// ------------------------------------------------------------------ by the clock

	/** Every second: the two of them, at the place where one starts. */
	static void gente(ServerLevel city, long day, double hour) {
		Giro g = Prevenzione.inStrada(hour) ? Prevenzione.giro(day) : null;
		if (g == null) {
			return;
		}
		int[] at = g.via();
		double y = CityTerrain.standY(at[0], at[1]);
		if (SERE.values().stream().noneMatch(s -> s.insieme && s.giorno == day && s.k < Uscita.SERA)) {
			Custodi.tiene(city, INSIEME, 60_000, Custodi.ADULTI, at[0], y, at[1], at[2], Abito.PASSO_ACCANTO, Accessorio.ZAINO_SOCCORSO, null, Gesto.CHIACCHIERA);
		}
		Custodi.tiene(city, RESTA, 60_000, Custodi.ADULTI, at[0] + 1, y, at[1] + 1, at[2] + 3 & 3, Abito.PASSO_ACCANTO, null, Accessorio.OPUSCOLO, Gesto.BRACCIA_CONSERTE);
	}

	/** Every second, for each player. */
	static void tick(ServerPlayer p, ServerLevel city) {
		Sera s = SERE.get(p.getUUID());
		if (s == null) {
			return;
		}
		long day = Ombre.giorno(p);
		double hour = Taccuino.ora(p);
		if (day != s.giorno || hour >= Prevenzione.oreStrada()[1] + TARDI || hour < Prevenzione.oreStrada()[0] - 0.1) {
			fine(p, s);
			return;
		}
		if (s.k >= Uscita.SERA) {
			return;
		}
		CittadinoEntity mate = s.insieme ? Custodi.accompagna(city, INSIEME, p, Abito.PASSO_ACCANTO, Accessorio.ZAINO_SOCCORSO, null) : null;
		int[] at = s.giro.posti().get(s.k + 1);
		int who = s.chi.get(s.k);
		boolean unwell = Uscita.serve(who) == Bisogno.SOCCORSO;
		double far = Math.hypot(p.getX() - at[0], p.getZ() - at[1]);
		if (s.fatto && city.getGameTime() - s.quando > 100) { // a word, and on
			avanti(p, s, mate);
			return;
		}
		if (far > VEDE) {
			return;
		}
		if (unwell) {
			malato(p, city, s, at, mate);
			return;
		}
		CittadinoEntity e = Custodi.tiene(city, chiave(p, s.k), 60_000, Custodi.ADULTI, at[0], CityTerrain.standY(at[0], at[1]), at[1], at[2], null, null, null, s.fatto ? Gesto.SALUTA : who == 1 ? Gesto.BRACCIA_CONSERTE : who == 3 || who == 9 ? Gesto.GUARDA_OROLOGIO : null);
		if (e != null && !s.detto && e.distanceTo(p) < LI + 2) {
			s.detto = true;
			Spoken.key(T + "incontro." + who + ".voce").aloud(e, 110);
		}
	}

	/** Somebody is not well: it is the business of an ambulance, and of whoever stays until it comes. */
	private static void malato(ServerPlayer p, ServerLevel city, Sera s, int[] at, CittadinoEntity mate) {
		if (s.malato == null) {
			Resident r = Custodi.scegli(chiave(p, s.k), at[0], at[1], 60_000, Custodi.ADULTI);
			if (r != null && Malori.perStrada(city, "passo/" + s.giorno, r, new int[] {at[0], CityTerrain.standY(at[0], at[1]), at[1]})) {
				s.malato = r.id();
			} else if (s.quando == 0) {
				s.quando = city.getGameTime();
			} else if (city.getGameTime() - s.quando > 400) {
				avanti(p, s, mate); // nobody can be there now: one goes on
			}
			return;
		}
		int how = Malori.perStrada(s.malato, p.getUUID());
		if (how == 1 && !s.detto && Math.hypot(p.getX() - at[0], p.getZ() - at[1]) < 14) {
			s.detto = true;
			dice(p, mate, "malato");
		} else if (how >= 2 && s.no == null) {
			s.no = Bisogno.SOCCORSO; // said once
			s.bene += how == 3 ? 1 : 0;
			dice(p, mate, how == 3 ? "malato.chiamato" : "malato.altri");
		} else if (how == 0) {
			avanti(p, s, mate);
		}
	}

	private static void dice(ServerPlayer p, CittadinoEntity mate, String key, Object... args) {
		if (mate != null && mate.distanceTo(p) < 24) {
			Spoken.key(T + key, args).aloud(mate, 110);
		} else {
			p.sendSystemMessage(t(key, args).copy().withStyle(ChatFormatting.GOLD));
		}
	}

	private static void offre(ServerPlayer p, Sera s, Bisogno what) {
		int who = s.chi.get(s.k);
		if (!Uscita.basta(who, what)) {
			s.no = what;
			return;
		}
		s.fatto = true;
		s.bene++;
		s.quando = p.level().getGameTime();
		CittadinoEntity e = persona(p, s);
		if (e != null) {
			Spoken.key(T + "incontro." + who + ".grazie").aloud(e, 110);
			Resident r = e.resident();
			if (r != null) {
				r.relation(p.getUUID()).changeTrust(5);
				r.relation(p.getUUID()).changeAffinity(3);
				r.relation(p.getUUID()).remember("ombre_passo");
				ResidentsFeature.markDirty();
			}
		}
	}

	/** On to the next one, or home. */
	private static void avanti(ServerPlayer p, Sera s, CittadinoEntity mate) {
		Custodi.lascia(chiave(p, s.k));
		s.k++;
		s.no = null;
		s.fatto = false;
		s.detto = false;
		s.quando = 0;
		s.malato = null;
		if (s.k >= Uscita.SERA) {
			dice(p, mate, "basta");
			fine(p, s);
			return;
		}
		int[] at = s.giro.posti().get(s.k + 1);
		dice(p, mate, "avanti." + (s.k - 1));
		Pagine.portami(p, t("prossimo"), at[0], at[1]);
	}

	private static void fine(ServerPlayer p, Sera s) {
		SERE.remove(p.getUUID());
		if (s.k < Uscita.SERA) {
			Custodi.lascia(chiave(p, s.k));
		}
		if (s.bene == 0) {
			return;
		}
		Uscita.Diario d = Taccuino.uscite(p).torna(s.giorno, s.bene);
		Taccuino.salva(p, d);
		FactionsFeature.setProfile(p, FactionsFeature.profile(p).withReputation(Profile.CITY, 1 + s.bene / 2));
		Ombre.salva(p, Ombre.di(p).aiuta(10, Ombre.di(p).mai() ? 0 : 3));
		p.getInventory().placeItemBackInInventory(new ItemStack(FoodFeature.ARANCINA), Prediction.SERVER_ONLY);
		p.sendSystemMessage(t(s.bene == 1 ? "fine.uno" : "fine", s.bene).copy().withStyle(ChatFormatting.GREEN));
		if (d.volte() == 3) {
			PhoneService.notify(p, t("mittente"), "asp", t("mestiere"));
		}
	}

	// ------------------------------------------------------------------ what one says

	private static boolean diPasso(Resident r) {
		String key = Custodi.chiave(r.id());
		return INSIEME.equals(key) || RESTA.equals(key);
	}

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		Sera s = SERE.get(p.getUUID());
		long day = Ombre.giorno(p);
		if (diPasso(r)) {
			if (s == null && Taccuino.uscite(p).ultima() != day && Prevenzione.inStrada(Taccuino.ora(p))) {
				out.add(new DialogueOptions.Option("passo_vengo", t("opzione.vengo"), 0));
			}
			out.add(new DialogueOptions.Option("passo_chi", t("opzione.chi"), 1));
			if (s != null) {
				out.add(new DialogueOptions.Option("passo_casa", t("opzione.casa"), 2));
			}
		} else if (s != null && s.k < Uscita.SERA && !s.fatto && s.malato == null && r.id().equals(Custodi.chi(chiave(p, s.k)))) {
			out.add(new DialogueOptions.Option("passo_parla", t("opzione.parla"), 0));
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		if (!id.startsWith("passo_")) {
			return null;
		}
		long day = Ombre.giorno(p);
		Sera s = SERE.get(p.getUUID());
		switch (id) {
			case "passo_vengo" -> {
				Giro g = Prevenzione.giro(day);
				if (!diPasso(r) || s != null || g == null) {
					return null;
				}
				Sera mine = new Sera(day, g);
				SERE.put(p.getUUID(), mine);
				int[] at = g.posti().get(1);
				TrapaniScheduler.later(10, server -> Pagine.portami(p, t("prossimo"), at[0], at[1]));
				return new DialogueOptions.Reply(Spoken.key(T + (!mine.insieme ? "vieni.altri" : Taccuino.uscite(p).volte() == 0 ? "vieni" : "vieni.ancora")), true);
			}
			case "passo_chi" -> {
				return diPasso(r) ? DialogueOptions.Reply.of(Spoken.key(T + "chi." + Math.floorMod(day + r.id().hashCode(), 3))) : null;
			}
			case "passo_casa" -> {
				if (s == null || !diPasso(r)) {
					return null;
				}
				fine(p, s);
				return new DialogueOptions.Reply(Spoken.key(T + "casa"), true);
			}
			case "passo_parla" -> {
				if (s == null || s.fatto) {
					return null;
				}
				int who = s.chi.get(s.k);
				TrapaniScheduler.later(10, server -> Pagine.mostra(p, "passo:"));
				return new DialogueOptions.Reply(Spoken.key(T + "incontro." + who + ".voce"), true);
			}
			default -> {
				return null;
			}
		}
	}
}
