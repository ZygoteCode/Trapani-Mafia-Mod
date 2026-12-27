package it.trapanimafia.sanita;

import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.core.Scelte;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.economy.Money;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;

/** What one says to who looks after people outside the wards (phase 27 [OS-33…OS-38]): the family doctor, the out-of-hours one, the nurse of the mobile unit, who sits in the armchair, the volunteers, who listens at the service for the addictions. */
final class OpzioniCura implements DialogueOptions.Provider {
	private static final String K = "trapani_mafia.cura.", V = "trapani_mafia.vento.";
	/** What one keeps company with, a sentence after the other, with who has a treatment. */
	private static final int COMPAGNIA = 3;
	private static final it.trapanimafia.core.Oggi SEDUTO = new it.trapanimafia.core.Oggi("cura_compagnia");

	static void register() {
		DialogueOptions.register(new OpzioniCura());
	}

	private static DialogueOptions.Option o(String id, int order, Object... args) {
		return new DialogueOptions.Option("cura_" + id, Component.translatable(K + "opzione." + id.replace('/', '.'), args), order);
	}

	private static DialogueOptions.Reply r(String key, Object... args) {
		return DialogueOptions.Reply.of(Spoken.key(K + key, args));
	}

	/** Whether somebody is a doctor of the town, and not at work in a hospital or on duty at night. */
	private static boolean medico(Resident r) {
		return r.profession() == Profession.MEDICO && Turni.ruolo(r.id()) == null && Custodi.chiave(r.id()) == null;
	}

	private static boolean malato(ServerPlayer p) {
		return SaluteServer.di(p).cosa() != null && !SaluteServer.di(p).curato();
	}

	@Override
	public boolean alone(ServerPlayer p, CittadinoEntity npc, Resident r) {
		String who = Custodi.ruolo(r.id());
		return who.equals("terapia") || who.equals("serd") || who.equals("uscito");
	}

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		Libretto mine = Cure.di(p);
		switch (Custodi.ruolo(r.id())) {
			case "guardia" -> {
				if (malato(p)) {
					out.add(o("male", 0));
				}
				if (Farmacia.notte(Cure.ora(p))) {
					out.add(o("notte", 5));
				}
				out.add(o("guardia_come", 6));
			}
			case "sangue" -> {
				out.add(o("dona", 0));
				out.add(o("dona_chi", 1));
			}
			case "goccia" -> {
				out.add(o("dona_perche", 0));
				out.add(o("dona_quando", 1));
			}
			case "donatore" -> out.add(o("donatore", 0));
			case "terapia" -> {
				out.add(o("compagnia", 0));
				Presidio there = Poltrone.dove(r.id());
				if (there != null && !Passaggio.porta(r.id()) && Passaggio.di(p.getUUID()) == null && Poltrone.manca(Cure.ora(p)) < 1.5) {
					out.add(o("passaggio", 1));
				}
			}
			case "parente" -> out.add(o("parente", 0));
			case "vento" -> {
				if (VentoAmico.inTurno(p)) {
					out.add(o("vento/basta", 0));
				} else if (mine.vento().pronto()) {
					out.add(o("vento/turno", 0));
				} else {
					out.add(o(mine.vento().iscritto() ? "vento/lezione" : "vento/iscrivi", 0));
				}
				out.add(o("vento/offerta", 2, Money.format(1_000)));
				out.add(o("vento/chi", 3));
			}
			case "serd" -> {
				for (int k = 0; k < 3; k++) {
					out.add(o("serd/" + k, k));
				}
			}
			case "uscito" -> out.add(o("uscito", 0));
			default -> {
				if (!medico(r)) {
					return;
				}
				boolean open = r.activity == Activity.WORK;
				if (!mine.medico().equals(r.id().toString())) {
					out.add(o("scegli", 8));
				}
				if (!open) {
					return;
				}
				if (malato(p)) {
					out.add(o("male", 0));
				}
				long day = Cure.giorno(p);
				if (mine.prenotazioni().stream().anyMatch(b -> b.privata() && Cup.adesso(b, day, Cure.ora(p)))) {
					out.add(o("privata", 1, Money.format(Territorio.di("cup").get("privato").getAsLong())));
				}
				if (mine.medico().equals(r.id().toString())) {
					out.add(o("impegnativa", 2));
					if (mine.impegnativa("analisi") == null && (mine.analisi() < 0 || day - mine.analisi() > 5)) {
						out.add(o("analisi", 3));
					}
					if (!malato(p) && mine.fino() < day) {
						out.add(o("certificato", 4, Money.format((long) Territorio.numero("medico", "certificato"))));
					}
					if (Territorio.stagioneVaccino(day) && !mine.protetto(day)) {
						out.add(o("vaccino", 5));
					}
				}
				out.add(o("consiglio", 6));
			}
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		if (!id.startsWith("cura_") || !(p.level() instanceof ServerLevel city)) {
			return null;
		}
		String what = id.substring(5);
		long day = Cure.giorno(p);
		double hour = Cure.ora(p);
		Libretto mine = Cure.di(p);
		int one = Math.floorMod(r.id().hashCode() + (int) day, 3);
		switch (what) {
			case "male" -> {
				return new DialogueOptions.Reply(Spoken.key(K + "medico.dice." + GuardiaMedica.visita(p, null)), true);
			}
			case "notte" -> {
				return r("notte." + one);
			}
			case "guardia_come" -> {
				return r("guardia.come");
			}
			case "scegli" -> {
				Cure.metti(p, mine.conMedico(r.id().toString(), r.fullName()));
				return r("medico.scelto", Territorio.orari(Territorio.di("medico").getAsJsonArray("ore")));
			}
			case "privata" -> {
				return r(SportelloCup.privata(p) ? "medico.privata" : "medico.privata.no");
			}
			case "impegnativa" -> {
				List<Scelte.Opzione> all = new java.util.ArrayList<>();
				for (Cup.Servizio s : Cup.servizi()) {
					if (mine.impegnativa(s.id()) == null && mine.prenotazioni().stream().noneMatch(b -> b.servizio().equals(s.id())) && all.size() < 6) {
						all.add(new Scelte.Opzione(Component.translatable(s.key()), q -> {
							Cure.metti(q, Cure.di(q).conImpegnativa(new Cup.Impegnativa(s.id(), Math.floorMod(q.getUUID().hashCode() + day, 3L) == 0 ? "P" : "D", Cure.giorno(q))));
							q.sendSystemMessage(Cure.t("impegnativa.fatta", Component.translatable(s.key())).copy().withStyle(net.minecraft.ChatFormatting.GREEN));
						}));
					}
				}
				if (all.isEmpty()) {
					return r("medico.impegnativa.basta");
				}
				Scelte.chiedi(p, Cure.t("impegnativa.titolo"), Cure.t("impegnativa.testo"), all);
				npc.gesture(Gesto.SCRIVE);
				return new DialogueOptions.Reply(Spoken.key(K + "medico.impegnativa"), true);
			}
			case "analisi" -> {
				Cure.metti(p, mine.conImpegnativa(new Cup.Impegnativa("analisi", "D", day)));
				npc.gesture(Gesto.SCRIVE);
				return r("medico.analisi");
			}
			case "certificato" -> {
				if (malato(p)) {
					return r("medico.certificato.no");
				}
				if (!EconomyService.pay(p, (long) Territorio.numero("medico", "certificato"), "trapani_mafia.ledger.certificato", r.fullName())) {
					return r("medico.certificato.dopo");
				}
				Cure.metti(p, mine.certificato(day + (long) Territorio.numero("medico", "certificato_vale")));
				npc.gesture(Gesto.TIMBRA);
				return r("medico.certificato");
			}
			case "vaccino" -> {
				Cure.metti(p, mine.vaccinato(day));
				npc.gesture(Gesto.SOCCORRE);
				return r("medico.vaccino");
			}
			case "consiglio" -> {
				int month = it.trapanimafia.core.provincia.Tempo.mese(day);
				return r("medico.consiglio." + (month >= 6 && month <= 9 ? "estate" : month >= 11 || month <= 2 ? "inverno" : "mezza") + "." + one % 2);
			}
			case "dona" -> {
				String why = Donatori.perche(p, true);
				if (why != null) {
					return DialogueOptions.Reply.of(Spoken.key("trapani_mafia.ospedale.dona.no." + why, Donazione.quando(mine.donazioni(), day) - day));
				}
				boolean in = Donatori.siede(p);
				return new DialogueOptions.Reply(Spoken.key(in ? "trapani_mafia.ospedale.dona.si" : K + "sangue.pieno"), in);
			}
			case "dona_chi" -> {
				return r("sangue.chi");
			}
			case "dona_perche" -> {
				return r("sangue.perche." + one);
			}
			case "dona_quando" -> {
				return r("sangue.quando", Donazione.prossima(day + 1) - day);
			}
			case "donatore" -> {
				return r("sangue.donatore." + Math.floorMod(r.id().hashCode(), 5));
			}
			case "compagnia" -> {
				boolean first = SEDUTO.getOrDefault(p.getUUID() + "/" + r.id(), Long.MIN_VALUE) != day;
				if (first) {
					SEDUTO.put(p.getUUID() + "/" + r.id(), day);
					r.relation(p.getUUID()).changeAffinity(5);
					r.relation(p.getUUID()).remember("compagnia");
				}
				int k = Math.floorMod((int) (p.level().getGameTime() / 120), COMPAGNIA);
				return r("compagnia." + Math.floorMod(r.id().hashCode(), 4) + "." + k);
			}
			case "passaggio" -> {
				Presidio there = Poltrone.dove(r.id());
				if (there == null || Passaggio.di(p.getUUID()) != null || Passaggio.porta(r.id())) {
					return null;
				}
				Passaggio.comincia(p, r, new int[] {there.ingresso()[0], there.ingresso()[1]}, new int[] {r.home().doorX(), r.home().doorZ()}, false, null, (q, jolts) -> {
					if (jolts >= 0) {
						it.trapanimafia.factions.FactionsFeature.setProfile(q, it.trapanimafia.factions.FactionsFeature.profile(q).withReputation(it.trapanimafia.factions.Profile.CITY, 1));
					}
				});
				return new DialogueOptions.Reply(Spoken.key(K + "passaggio.si"), true);
			}
			case "parente" -> {
				return r("parente." + Math.floorMod(r.id().hashCode() + (int) day, 4));
			}
			case "vento/iscrivi", "vento/lezione" -> {
				if (!VentoAmico.aperta(hour)) {
					return null;
				}
				if (mine.vento().ultima() == day) {
					return DialogueOptions.Reply.of(Spoken.key(V + "dice.domani"));
				}
				VentoAmico.corso(p);
				return new DialogueOptions.Reply(Spoken.key(V + "dice.corso"), true);
			}
			case "vento/turno" -> {
				String why = VentoAmico.perche(p);
				if (why != null) {
					return DialogueOptions.Reply.of(Spoken.key(V + "no." + why));
				}
				VentoAmico.inizia(p, city);
				return new DialogueOptions.Reply(Spoken.key(V + "dice.turno"), true);
			}
			case "vento/basta" -> {
				VentoAmico.smette(p, city);
				return DialogueOptions.Reply.of(Spoken.key(V + "dice.basta"));
			}
			case "vento/offerta" -> {
				return DialogueOptions.Reply.of(VentoAmico.offre(p, 1_000) ? Spoken.key(V + "dice.offerta", Money.format(VentoAmico.meta() - VentoAmico.cassa(city.getServer()))) : Spoken.key(V + "dice.offerta.no"));
			}
			case "vento/chi" -> {
				return DialogueOptions.Reply.of(Spoken.key(V + "dice.chi." + one % 2));
			}
			case "serd/0", "serd/1", "serd/2" -> {
				return r("serd.dice." + what.charAt(5), Serd.mattina(), Serd.pomeriggi());
			}
			case "uscito" -> {
				return r("serd.uscito." + one % 2);
			}
			default -> {
				return null;
			}
		}
	}
}
