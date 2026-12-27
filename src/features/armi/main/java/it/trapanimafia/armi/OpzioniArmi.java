package it.trapanimafia.armi;

import it.trapanimafia.core.TrapaniScheduler;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.economy.Money;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.sanita.Custodi;
import it.trapanimafia.sanita.Turni;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;

/** What one says to who works round the licences (phase 29 [AR-8…AR-11, AR-16]): the commission, who runs the line, the desk of the section, the window at the Questura, a doctor, the neighbours one has been asked about. Server thread. */
final class OpzioniArmi implements DialogueOptions.Provider {
	private static final String K = "trapani_mafia.armi.";

	static void register() {
		DialogueOptions.register(new OpzioniArmi());
		DialogueOptions.register(new Fondina());
		Pagine.register("sezione", new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				return PaginaUffici.segreteria(Carte.di(p), Carte.giorno(p), Uffici.corso(Carte.giorno(p), Carte.ora(p)));
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				long day = Carte.giorno(p);
				if (action.equals("tessera") && !PaginaUffici.presto(Documento.TESSERA, Carte.di(p), day)) {
					if (it.trapanimafia.economy.EconomyService.pay(p, Dati.prezzo("tessera"), "trapani_mafia.ledger.sezione_tiro", "")) {
						Carte.salva(p, Carte.di(p).rilascia(Documento.TESSERA, day));
						p.level().playSound(null, p.blockPosition(), ArmiSuoni.TIMBRO, net.minecraft.sounds.SoundSource.PLAYERS, 0.8f, 1);
					} else {
						p.sendOverlayMessage(Component.translatable("trapani_mafia.armi.licenze.soldi"));
					}
				}
			}
		});
	}

	private static DialogueOptions.Option o(String id, int order, Object... args) {
		return new DialogueOptions.Option("armi_" + id, Component.translatable(K + "opzione." + id, args), order);
	}

	private static DialogueOptions.Reply r(String key, Object... args) {
		return DialogueOptions.Reply.of(Spoken.key(K + key, args));
	}

	private static DialogueOptions.Reply chiude(String key, Object... args) {
		return new DialogueOptions.Reply(Spoken.key(K + key, args), true);
	}

	/** A doctor of the town at work, not one of a hospital. */
	private static boolean medico(Resident r) {
		return r.profession() == Profession.MEDICO && r.activity == Activity.WORK && Turni.ruolo(r.id()) == null && Custodi.chiave(r.id()) == null;
	}

	/** Whether somebody stands in a station, or before it. */
	private static boolean inCaserma(CittadinoEntity npc) {
		int[] at = it.trapanimafia.justice.Caserme.vicina(npc.getX(), npc.getZ());
		return at != null && Math.hypot(at[0] - npc.getX(), at[1] - npc.getZ()) < 32;
	}

	@Override
	public boolean alone(ServerPlayer p, CittadinoEntity npc, Resident r) {
		return Sezione.parte(r.id()).startsWith("commissione");
	}

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		if (!Parte.MODULO.acceso()) {
			return;
		}
		String part = Sezione.parte(r.id());
		if (part.equals("commissione/0")) {
			out.add(o("esame", 0));
			out.add(o("esame_come", 1));
		} else if (part.startsWith("commissione/")) {
			out.add(o("commissario", 0));
		} else if (part.startsWith("candidato/")) {
			out.add(o("candidato", 0));
		} else if (part.equals("segreteria")) {
			out.add(o("segreteria", 0));
			out.add(o("gara_carta", 1));
			out.add(o("segreteria_chi", 2));
		} else if (part.equals("direttore")) {
			out.add(o("linea", 0));
			out.add(o("corso", 1));
			out.add(o("regole", 2));
			out.add(o("direttore_perche", 3));
		} else if (part.startsWith("socio/")) {
			out.add(o("socio", 0));
		} else if (part.startsWith("pubblico/")) {
			out.add(o("pubblico", 0));
		} else if (Ventobasso.parte(r.id()).equals("segreteria")) {
			out.add(o("piattelli", 0));
			out.add(o("gara_piattelli", 1));
			out.add(o("circolo_cucina", 2));
		} else if (Ventobasso.parte(r.id()).equals("direttore")) {
			out.add(o("piattelli", 0));
			out.add(o("piattelli_come", 1));
		} else if (Ventobasso.parte(r.id()).startsWith("tavola/")) {
			out.add(o("tavola", 0));
		} else if (Armerie.sua(r.id()) != null) {
			out.add(o("armeria", 0));
			out.add(o("armeria_curiosa", 1));
			out.add(o("armeria_prima", 2));
		} else if (Licenze.CUSTODE.equals(Custodi.chiave(r.id()))) {
			out.add(o("licenze", 0));
			out.add(o("licenze_quanto", 1));
		} else if (Custodi.ruolo(r.id()).equals("accertamenti")) {
			out.add(o("accertamenti", 0));
		} else if (Nonno.suo(p, r)) {
			out.add(o("nonno", 7));
		} else if (Prestito.chiede(p, r)) {
			out.add(o("prestito_come", 7));
			out.add(o("prestito_no", 8));
			out.add(o("prestito_si", 9));
		} else if (r.profession() == Profession.CARABINIERE && r.activity == Activity.WORK && !Carte.di(p).daDenunciare().isEmpty() && inCaserma(npc)) {
			out.add(o("denuncia", 2));
		} else if (medico(r)) {
			out.add(o("visita", 9, Money.format(Dati.prezzo("visita"))));
		} else if (Accertamenti.suDi(p) && (Custodi.ruolo(r.id()).equals("vicino_di_casa") || Accertamenti.vicino(p, r))) {
			out.add(o("vicino", 8));
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		if (!id.startsWith("armi_") || !Parte.MODULO.acceso()) {
			return null;
		}
		long day = Carte.giorno(p);
		int one = Math.floorMod(r.id().hashCode() + (int) day, 3);
		switch (id.substring(5)) {
			case "esame" -> {
				String how = Esame.presenta(p);
				return how.equals("presto") ? chiude("commissione.dice.presto", Carte.pratiche(p).riprova() - day) : how.equals("soldi") ? chiude("commissione.dice.soldi", Money.format(Dati.prezzo("esame"))) : chiude("commissione.dice." + how);
			}
			case "esame_come" -> {
				return r("commissione.come", (int) Dati.numero("esame.domande"), Esame.minimo());
			}
			case "commissario" -> {
				return r("commissario." + one);
			}
			case "candidato" -> {
				return r("candidato." + one);
			}
			case "segreteria" -> {
				TrapaniScheduler.later(12, s -> Pagine.mostra(p, "sezione:"));
				return chiude("segreteria.dice");
			}
			case "segreteria_chi" -> {
				return r("segreteria.chi." + one);
			}
			case "linea" -> {
				TrapaniScheduler.later(12, s -> Pagine.mostra(p, "linea:"));
				return chiude("direttore.linea");
			}
			case "gara_carta", "gara_piattelli" -> {
				String which = id.substring(10);
				TrapaniScheduler.later(12, s -> Pagine.mostra(p, "gara:" + which + "/iscrizione"));
				return chiude("gara.dice." + which);
			}
			case "pubblico" -> {
				return r("pubblico." + one);
			}
			case "piattelli" -> {
				TrapaniScheduler.later(12, s -> Pagine.mostra(p, "piattelli:"));
				return chiude("circolo.dice");
			}
			case "piattelli_come" -> {
				return r("circolo.come." + one);
			}
			case "circolo_cucina" -> {
				return r("circolo.cucina." + one);
			}
			case "tavola" -> {
				return r("circolo.tavola." + Math.floorMod(r.id().hashCode() + (int) day, 5));
			}
			case "armeria" -> {
				Armerie.Bottega b = Armerie.sua(r.id());
				if (b == null) {
					return null;
				}
				TrapaniScheduler.later(12, s -> Pagine.mostra(p, "armeria:" + b.id()));
				return chiude("armiere.prego." + one);
			}
			case "armeria_curiosa" -> {
				return r("armiere.curiosa." + one);
			}
			case "armeria_prima" -> {
				return r("armiere.prima");
			}
			case "corso" -> {
				String how = Corso.presenta(p);
				if (how.equals("tardi")) {
					return chiude("direttore.tardi");
				}
				return how.equals("soldi") ? chiude("direttore.soldi", Money.format(Dati.prezzo("corso"))) : chiude("direttore." + how);
			}
			case "regole" -> {
				return r("direttore.regole." + Math.floorMod(p.getRandom().nextInt(), 4));
			}
			case "direttore_perche" -> {
				return r("direttore.perche." + one);
			}
			case "socio" -> {
				return r("socio." + Math.floorMod(r.id().hashCode() + (int) day, 5));
			}
			case "licenze" -> {
				if (it.trapanimafia.usi.Usi.tocca(p)) {
					TrapaniScheduler.later(12, s -> Pagine.mostra(p, Licenze.LIBRO + ":"));
					return chiude("licenze.dice.prego");
				}
				return chiude(it.trapanimafia.usi.Usi.inFila(p) ? "licenze.dice.aspetti" : "licenze.dice.numero");
			}
			case "licenze_quanto" -> {
				return r("licenze.dice.quanto");
			}
			case "accertamenti" -> {
				return chiude("accertamenti." + one);
			}
			case "visita" -> {
				String how = Visita.chiede(p);
				if (how.equals("si")) {
					TrapaniScheduler.later(16, s -> Visita.apre(p));
				}
				return chiude("medico." + how, Money.format(Dati.prezzo("visita")));
			}
			case "nonno" -> {
				TrapaniScheduler.later(12, s -> Pagine.mostra(p, "nonno:"));
				return chiude("nonno.dice." + Carte.lascito(p).stato().name().toLowerCase(java.util.Locale.ROOT));
			}
			case "prestito_come" -> {
				return r("prestito.come." + (Carte.offerta(p).tieni() ? "tieni" : "prova"));
			}
			case "prestito_no", "prestito_si" -> {
				return Prestito.chiede(p, r) ? chiude("prestito.dice." + Prestito.risponde(p, r, id.endsWith("_si"))) : null;
			}
			case "denuncia" -> {
				boolean late = Licenze.denuncia(p, day);
				p.level().playSound(null, p.blockPosition(), ArmiSuoni.TIMBRO, net.minecraft.sounds.SoundSource.PLAYERS, 0.8f, 1);
				return chiude("denuncia." + (late ? "tardi" : "fatta"));
			}
			case "vicino" -> {
				return r("vicino." + Math.floorMod(r.id().hashCode() + (int) day, 5));
			}
			default -> {
				return null;
			}
		}
	}
}
