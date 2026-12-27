package it.trapanimafia.sanita;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.Oggi;
import it.trapanimafia.core.TrapaniScheduler;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.food.FoodFeature;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.sanita.Accoglienza.Permanenza;
import it.trapanimafia.sanita.Percorso.Tappa;
import it.trapanimafia.sanita.Personale.Ruolo;
import it.trapanimafia.sanita.Reparti.Sala;
import it.trapanimafia.world.gen.interior.Ospedale.Stanza;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.Locale;

/**
 * What one may say to the people of a hospital (phase 27 [OS-7, OS-8, OS-9, OS-13]): to the nurse of the triage, to who examines, to the porter who knows where everything is, to who waits beside one
 * with a wrist in a bandage. Server thread.
 */
final class OpzioniOspedale implements DialogueOptions.Provider {
	private static final String K = "trapani_mafia.ospedale.";
	/** Where the porter sends people, in the order one asks. */
	/** How many wards one is offered to ask about at the desk. */
	private static final int MOSTRATI = 5;
	private static final Stanza[] DOVE = {Stanza.CUP, Stanza.PRELIEVI, Stanza.RADIOLOGIA, Stanza.BAR, Stanza.CAPPELLA};
	private static final long CAFFE = 110;
	/** Whom one has brought water to today. */
	private static final Oggi ACQUA = new Oggi("ospedale_acqua");

	static void register() {
		DialogueOptions.register(new OpzioniOspedale());
	}

	private static DialogueOptions.Option o(String id, int order, Component label) {
		return new DialogueOptions.Option("osp_" + id, label, order);
	}

	private static Component t(String key, Object... args) {
		return Component.translatable(K + key, args);
	}

	private static DialogueOptions.Reply r(String key, Object... args) {
		return DialogueOptions.Reply.of(Spoken.key(K + key, args));
	}

	/** Whether the step somebody is at is done by who has this place. */
	private static boolean serve(Permanenza mine, Ruolo who) {
		Tappa now = mine.tappa();
		if (mine.cup != null && now.fase() == Percorso.Fase.VISITA) {
			return who == Ruolo.SPECIALISTA;
		}
		return switch (now.fase()) {
			case VISITA, ESITO -> who == Ruolo.VISITA;
			case ESAME -> switch (now.esame()) {
				case RADIOGRAFIA -> who == Ruolo.RADIOLOGIA;
				case PRELIEVO -> who == Ruolo.PRELIEVI || who == Ruolo.VISITA && mine.sala != null && mine.sala.stanza() == Stanza.VISITA;
				case ECOGRAFIA -> who == Ruolo.ECOGRAFIA;
				case TAC -> who == Ruolo.TAC;
				case ELETTROCARDIOGRAMMA -> who == Ruolo.VISITA;
			};
			case OSSERVAZIONE -> who == Ruolo.OSSERVAZIONE;
			default -> false;
		};
	}

	/** Whether it is this one of them: there is a doctor in each of the surgeries, and one is called to one of them. */
	private static boolean proprio(Permanenza mine, CittadinoEntity npc) {
		return mine.cup == null || mine.sala == null || Math.hypot(npc.getX() - mine.sala.x(), npc.getZ() - mine.sala.z()) < 9;
	}

	@Override
	public boolean alone(ServerPlayer p, CittadinoEntity npc, Resident r) {
		Permanenza mine = Accoglienza.di(p);
		Ruolo who = Turni.ruolo(r.id());
		return mine != null && who != null && !mine.dentro && serve(mine, who) && proprio(mine, npc);
	}

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		Ruolo who = Turni.ruolo(r.id());
		Permanenza mine = Accoglienza.di(p);
		if (who != null) {
			if (mine != null && !mine.dentro && serve(mine, who) && proprio(mine, npc)) {
				out.add(o("eccomi", 0, t("opzione.eccomi", mine.numero)));
				out.add(o("paura", 1, t("opzione.paura")));
				return;
			}
			switch (who) {
				case TRIAGE -> {
					if (mine == null) {
						boolean ill = SaluteServer.di(p).cosa() != null && !SaluteServer.di(p).curato();
						out.add(o("triage", 0, t(ill ? "opzione.triage" : "opzione.controllo")));
					}
					out.add(o("quanto", 1, t("opzione.quanto")));
				}
				case PORTINERIA, VOLONTARIO -> {
					for (int k = 0; k < DOVE.length; k++) {
						out.add(o("dove/" + DOVE[k].name(), 2 + k, t("opzione.dove", t("luogo." + DOVE[k].name().toLowerCase(Locale.ROOT)))));
					}
					Presidio here = Turni.presidio(r.id());
					for (int k = 0; here != null && k < Math.min(MOSTRATI, here.reparti().size()); k++) {
						out.add(o("reparto/" + here.reparti().get(k), 10 + k, t("opzione.dove", Component.translatable("trapani_mafia.reparto." + here.reparti().get(k)))));
					}
					if (here != null) { // there are more of them than one can ask about: the board says them all
						out.add(o("tabella", 10 + MOSTRATI, t("opzione.tabella")));
					}
					out.add(o("visite", 9, t("opzione.visite")));
					out.add(o("lavoro", 22, t("opzione.lavoro")));
				}
				case INFERMIERE, MEDICO, NIDO -> out.add(o("visite", 2, t("opzione.visite")));
				case CUP -> {
					List<Cup.Impegnativa> letters = Cure.di(p).impegnative().stream().filter(l -> Cup.servizio(l.servizio()) != null).toList();
					for (int k = 0; k < letters.size(); k++) {
						out.add(o("cup/" + letters.get(k).servizio(), k, t("opzione.cup", Component.translatable(Cup.servizio(letters.get(k).servizio()).key()))));
					}
					List<Cup.Prenotazione> had = Cure.di(p).prenotazioni();
					for (int k = 0; k < Math.min(3, had.size()); k++) {
						out.add(o("disdici/" + k, 7 + k, t("opzione.disdici", Component.translatable(Cup.servizio(had.get(k).servizio()).key()), Cure.fra(had.get(k).giorno(), giorno(p)))));
					}
					if (letters.isEmpty()) {
						out.add(o("cup_come", 0, t("opzione.cup_come")));
					}
				}
				case PRELIEVI -> {
					if (mine == null && Cure.di(p).impegnativa("analisi") != null) {
						out.add(o("analisi", 0, t("opzione.analisi")));
					}
					Presidio here = Turni.presidio(r.id());
					if (mine == null && here != null && Territorio.di("sangue").getAsJsonArray("presidi").toString().contains('"' + here.id() + '"')) {
						out.add(o("dona", 1, t("opzione.dona")));
					}
				}
				case BAR -> out.add(o("caffe", 0, t("opzione.caffe")));
				case CAPPELLA -> out.add(o("silenzio", 0, t("opzione.silenzio")));
				default -> {
				}
			}
			out.add(o("come_va", 20, t("opzione.come_va")));
			out.add(o("cosa", 21, t("opzione.cosa")));
			if (who == Ruolo.NIDO) {
				out.add(o("nati", 0, t("opzione.nati")));
			}
			if (who == Ruolo.VOLONTARIO) {
				out.add(o("volontari", 0, t("opzione.volontari")));
			}
			return;
		}
		if (Turni.storia(r.id()) != null) {
			out.add(o("storia", 0, t("opzione.storia")));
			out.add(o("acqua", 1, t("opzione.acqua")));
		} else if (Turni.degente(r.id())) {
			out.add(o("degente", 0, t("opzione.degente")));
		} else if (Turni.nascita(r.id())) {
			out.add(o("auguri", 0, t("opzione.auguri")));
		} else if (Turni.visita(r.id()) && Ricoveri.segno(r.id(), Ricoveri.ora(p.level().getServer())).isEmpty()) {
			out.add(o("visitatore", 0, t("opzione.visitatore")));
		} else {
			Presidio near = suo(r, npc);
			if (near != null) {
				out.add(o("cosa", 36, t("opzione.cosa_gente")));
			}
		}
	}

	private static com.google.gson.JsonArray orario(String part) {
		com.google.gson.JsonArray out = new com.google.gson.JsonArray();
		out.add(Territorio.di(part).getAsJsonArray("ore"));
		return out;
	}

	/** The hospital near which somebody of its town is met: they have something to say of it. */
	private static Presidio suo(Resident r, CittadinoEntity npc) {
		Presidio near = Presidio.presso(npc.getX(), npc.getZ(), 260);
		if (near == null) {
			return null;
		}
		String home = it.trapanimafia.residents.sim.Paesani.town(r.id());
		return near.comune().equals(home) || home == null && near.id().equals(Presidio.TRAPANI) ? near : null;
	}

	private static long giorno(ServerPlayer p) {
		return CityCalendar.day(p.level().getServer().overworld().getOverworldClockTime());
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		if (!id.startsWith("osp_") || !(p.level() instanceof ServerLevel city)) {
			return null;
		}
		String what = id.substring(4);
		Ruolo who = Turni.ruolo(r.id());
		Presidio here = Turni.presidio(r.id());
		Permanenza mine = Accoglienza.di(p);
		if (what.equals("cosa")) {
			Presidio about = here != null ? here : suo(r, npc);
			return about == null ? null : r("cosa." + about.id() + "." + Math.floorMod(r.id().hashCode() + giorno(p), 3));
		}
		if (here == null) {
			return null;
		}
		long day = giorno(p);
		if (what.startsWith("dove/")) {
			Sala there = Reparti.prima(here, Stanza.valueOf(what.substring(5)));
			return dove(p, there, K + "luogo." + what.substring(5).toLowerCase(Locale.ROOT));
		}
		if (what.equals("tabella")) {
			TrapaniScheduler.later(10, server -> Pagine.mostra(p, Cartelli.REPARTI + ":" + here.id()));
			return new DialogueOptions.Reply(Spoken.key(K + "tabella"), true);
		}
		if (what.startsWith("reparto/")) {
			String ward = what.substring(8);
			Sala there = Reparti.reparto(here, ward).stream().filter(s -> s.stanza() == Stanza.INFERMIERI).findFirst().orElse(Reparti.reparto(here, ward).stream().findFirst().orElse(null));
			return dove(p, there, "trapani_mafia.reparto." + ward);
		}
		if (what.startsWith("cup/")) {
			Cup.Impegnativa letter = Cure.di(p).impegnativa(what.substring(4));
			if (letter == null) {
				return null;
			}
			SportelloCup.offre(p, letter);
			npc.gesture(Gesto.BATTE_A_MACCHINA);
			return new DialogueOptions.Reply(Spoken.key(K + "cup.cerco"), true);
		}
		if (what.startsWith("disdici/")) {
			SportelloCup.disdici(p, what.charAt(8) - '0');
			return r("cup.disdetta");
		}
		switch (what) {
			case "lavoro" -> {
				PaginaSalute.apri(p, "cura/lavoro");
				return new DialogueOptions.Reply(Spoken.key(K + "lavoro"), true);
			}
			case "cup_come" -> {
				return r("cup.come." + Math.floorMod(day, 2));
			}
			case "analisi" -> {
				if (CityCalendar.weekday(day) == 6 || !Territorio.dentro(orario("analisi"), CityCalendar.hour(p.level().getServer().overworld().getOverworldClockTime()))) {
					return r("cup.analisi.ora");
				}
				SportelloCup.subito(p, here, "analisi");
				return new DialogueOptions.Reply(Spoken.key(K + "cup.analisi.si"), true);
			}
			case "dona" -> {
				String why = Donatori.perche(p, false);
				if (why != null) {
					return r("dona.no." + why, Donazione.quando(Cure.di(p).donazioni(), day) - day);
				}
				SportelloCup.subito(p, here, "sangue");
				return new DialogueOptions.Reply(Spoken.key(K + "dona.si"), true);
			}
			case "eccomi", "paura" -> {
				if (mine == null || who == null || !serve(mine, who)) {
					return null;
				}
				mine.paura = what.equals("paura");
				Accoglienza.comincia(city, p, mine);
				return new DialogueOptions.Reply(Spoken.key(K + (mine.paura ? "non_e_niente." + Math.floorMod(p.getUUID().hashCode() + mine.k, 3) : "bene")), true);
			}
			case "triage" -> {
				if (mine != null) {
					return r("triage.gia", mine.numero);
				}
				Accoglienza.triage(p, here);
				Permanenza now = Accoglienza.di(p);
				npc.gesture(Gesto.INDICA);
				return new DialogueOptions.Reply(Spoken.key(K + (now == null ? "triage.fatto" : "triage.codice." + now.codice)), true);
			}
			case "quanto" -> {
				if (it.trapanimafia.core.CityCalendar.cycleDay(day) == 0 && CityCalendar.hour(p.level().getServer().overworld().getOverworldClockTime()) < 8) {
					return r("triage.capodanno");
				}
				int people = TriageSala.presenti(here.id(), day, CityCalendar.hour(p.level().getServer().overworld().getOverworldClockTime()));
				return r(people == 0 ? "quanto.nessuno" : people < 6 ? "quanto.pochi" : "quanto.tanti", people);
			}
			case "visite" -> {
				List<double[]> hours = Degenza.orari();
				return r("visite", Degenza.orologio(hours.get(0)[0]), Degenza.orologio(hours.get(0)[1]), Degenza.orologio(hours.get(1)[0]), Degenza.orologio(hours.get(1)[1]));
			}
			case "caffe" -> {
				if (!EconomyService.pay(p, CAFFE, "trapani_mafia.ledger.bar_ospedale", here.nome())) {
					return r("caffe.dopo");
				}
				p.getInventory().placeItemBackInInventory(new ItemStack(FoodFeature.CAFFE), net.minecraft.util.Prediction.SERVER_ONLY);
				npc.gesture(Gesto.SERVE);
				return r("caffe." + Math.floorMod(day, 3));
			}
			case "silenzio" -> {
				return new DialogueOptions.Reply(Spoken.key(K + "silenzio"), true);
			}
			case "come_va" -> {
				return r("come_va." + Math.floorMod(r.id().hashCode() + day, 5));
			}
			case "storia" -> {
				Storie s = Turni.storia(r.id());
				return s == null ? null : DialogueOptions.Reply.of(Spoken.key(s.key((int) Math.floorMod(day + p.tickCount / 200, 2L))));
			}
			case "acqua" -> {
				boolean first = ACQUA.getOrDefault(r.id(), Long.MIN_VALUE) != day;
				ACQUA.put(r.id(), day);
				if (first) {
					it.trapanimafia.factions.FactionsFeature.setProfile(p, it.trapanimafia.factions.FactionsFeature.profile(p).withReputation(it.trapanimafia.factions.Profile.CITY, 1));
				}
				return r(first ? "acqua." + Math.floorMod(r.id().hashCode(), 3) : "acqua.gia");
			}
			case "visitatore" -> {
				return r("visitatore." + Math.floorMod(r.id().hashCode() + day, 5));
			}
			case "nati" -> {
				Ricoveri.Ricovero last = Ricoveri.dentro(here, Ricoveri.ora(p.level().getServer())).stream().filter(q -> q.condizione().equals("travaglio")).findFirst().orElse(null);
				Resident mother = last == null ? null : it.trapanimafia.residents.ResidentsFeature.resident(last.chi());
				if (mother != null) {
					String child = Ricoveri.nato(mother);
					return r("nido." + child.charAt(0), child.substring(1));
				}
				return r("nido.oggi", 3 + Math.floorMod(day * 7, 6L));
			}
			case "auguri" -> {
				return r("nascita.parente." + Math.floorMod(r.id().hashCode() + day, 3L));
			}
			case "volontari" -> {
				return new DialogueOptions.Reply(Spoken.key(K + "volontari"), true);
			}
			case "degente" -> {
				return r("degente." + Math.floorMod(r.id().hashCode() + day / 3, 6));
			}
			default -> {
				return null;
			}
		}
	}

	/** Where something is: the navigator goes there, and one is told which floor. */
	private static DialogueOptions.Reply dove(ServerPlayer p, Sala there, String name) {
		if (there == null) {
			return r("dove.non_c_e");
		}
		Pagine.portami(p, Component.translatable(name), there.x(), there.z());
		return there.piano() == 0 ? r("dove.terra", name) : r("dove.piano", name, there.piano());
	}
}
