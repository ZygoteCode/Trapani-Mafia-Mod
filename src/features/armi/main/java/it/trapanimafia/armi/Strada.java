package it.trapanimafia.armi;

import it.trapanimafia.phone.Agenda;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.Paesani;
import it.trapanimafia.sanita.Turni;
import it.trapanimafia.world.city.Telaio;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.Comparator;
import java.util.List;

/** The way to the offices (phase 29 [AR-8…AR-11]): the navigator goes to where the next step is; the diary of the phone knows the day of the exam and when a paper runs out. Server thread. */
final class Strada {
	private static final List<Documento> SCADENZE = List.of(Documento.PORTO_CACCIA, Documento.PORTO_SPORTIVO, Documento.TESSERA, Documento.MANEGGIO, Documento.ASSICURAZIONE, Documento.TRASPORTO, Documento.NULLA_OSTA);

	private Strada() {
	}

	static void register() {
		Portafoglio.dove((p, step) -> {
			switch (step) {
				case "caccia/esame", "tiro/tessera", "tiro/corso" -> {
					Telaio t = Sezione.telaio();
					if (t == null) {
						return false;
					}
					Pagine.portami(p, Component.translatable("trapani_mafia.armi.sezione.nome"), t.gateX(), t.gateZ());
				}
				case "caccia/visita", "tiro/visita" -> {
					Resident doctor = medico(p);
					if (doctor == null) {
						return false;
					}
					Pagine.portami(p, Component.translatable("trapani_mafia.armi.visita.dove", doctor.fullName()), doctor.work().x(), doctor.work().z());
				}
				case "caccia/denuncia", "tiro/denuncia" -> { // at the nearest station, or at the Questura when that is nearer
					int[] at = it.trapanimafia.justice.Caserme.vicina(p.getX(), p.getZ());
					int x = Licenze.posto().x() + 5, z = Licenze.posto().z() + 11;
					boolean station = at != null && Math.hypot(at[0] - p.getX(), at[1] - p.getZ()) < Math.hypot(x - p.getX(), z - p.getZ());
					Pagine.portami(p, station ? Component.literal(it.trapanimafia.justice.Caserme.nome(p.getX(), p.getZ())) : Component.translatable("trapani_mafia.armi.licenze.titolo"), station ? at[0] : x, station ? at[1] : z);
				}
				case "caccia/questura", "tiro/questura", "tiro/trasporto" -> Pagine.portami(p, Component.translatable("trapani_mafia.armi.licenze.titolo"), Licenze.posto().x() + 5, Licenze.posto().z() + 11);
				case "caccia/tesserino" -> { // the town hall of the town one is in
					it.trapanimafia.world.city.CityFeatures.Poi hall = it.trapanimafia.world.guide.Luoghi.vicini(p.getX(), p.getZ(), 9_000, k -> k == it.trapanimafia.world.city.CityEnums.PoiKind.TOWNHALL).stream().findFirst().orElse(null);
					if (hall == null) {
						return false;
					}
					Pagine.portami(p, Component.translatable("trapani_mafia.armi.caccia.comune"), hall.blockX(), hall.blockZ());
				}
				case "caccia/armeria", "tiro/armeria" -> {
					Armerie.Bottega b = Armerie.vicina(p);
					it.trapanimafia.world.gen.OurPlaces.Place door = b == null ? null : Armerie.luogo(b);
					if (b == null) {
						return false;
					}
					Pagine.portami(p, Component.literal(b.nome()), door == null ? b.x() : door.doorX(), door == null ? b.z() : door.doorZ());
				}
				default -> {
					return false;
				}
			}
			return true;
		});
		Agenda.register((p, from, to, out) -> {
			if (!Parte.MODULO.acceso()) {
				return;
			}
			long exam = Carte.pratiche(p).prenotato();
			if (exam >= from && exam <= to) {
				out.accept(new Agenda.Impegno(exam, Dati.numero("esame.dalle"), Agenda.Tipo.IMPEGNO, Component.translatable("trapani_mafia.armi.agenda.esame")));
			}
			Documenti d = Carte.di(p);
			for (Documento what : SCADENZE) {
				Documenti.Carta c = d.carta(what);
				if (c != null && !c.perSempre() && c.al() >= from && c.al() <= to) {
					out.accept(new Agenda.Impegno(c.al(), -1, Agenda.Tipo.SCADENZA, Component.translatable("trapani_mafia.armi.agenda.scade", Component.translatable(what.key()))));
				}
			}
			for (Documenti.Detenuta a : d.daDenunciare()) {
				long last = a.presa() + Documenti.DENUNCIA;
				if (last >= from && last <= to) {
					out.accept(new Agenda.Impegno(last, 12, Agenda.Tipo.SCADENZA, Component.translatable("trapani_mafia.armi.agenda.denuncia")));
				}
			}
		});
	}

	/** The nearest doctor who has a surgery of their own. */
	private static Resident medico(ServerPlayer p) {
		if (ResidentsFeature.director() == null) {
			return null;
		}
		return Paesani.neighbours(p.getX(), p.getZ(), 40_000, r -> r.profession() == Profession.MEDICO && r.work().hasPlace() && Turni.ruolo(r.id()) == null, 400).stream()
				.min(Comparator.comparingDouble(r -> Math.hypot(r.work().x() - p.getX(), r.work().z() - p.getZ()))).orElse(null);
	}
}
