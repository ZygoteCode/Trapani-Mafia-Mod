package it.trapanimafia.ombre;

import com.mojang.serialization.Codec;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.ombre.Serata.Offerte;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.server.level.ServerPlayer;

/** What goes on round somebody, kept with them (phase 30): who offers, what is owed, what the master and those at home have said, what one has found and not yet handed in. Server thread. */
final class Taccuino {
	private static AttachmentType<Offerte> offerte;
	private static AttachmentType<Conti> conti;
	private static AttachmentType<Richiami> richiami;
	private static AttachmentType<Pensieri> pensieri;
	private static AttachmentType<Tasca> tasca;
	private static AttachmentType<Procedimento> procedimento;
	private static AttachmentType<Programma> programma;
	private static AttachmentType<Gruppo> gruppo;
	private static AttachmentType<Comunita> comunita;
	private static AttachmentType<Borsa> borsa;
	private static AttachmentType<Vicino> vicino;
	private static AttachmentType<Amico> amico;
	private static AttachmentType<Uscita.Diario> uscite;
	private static AttachmentType<Corso> corso;
	private static AttachmentType<Ragazzo> ragazzo;
	private static AttachmentType<Sguardo> sguardo;
	private static AttachmentType<Fortuna> fortuna;

	private Taccuino() {
	}

	private static <T> AttachmentType<T> di(String name, Codec<T> codec) {
		return AttachmentRegistry.create(TrapaniIds.id("ombre_" + name), b -> b.persistent(codec).copyOnDeath());
	}

	static void register() {
		offerte = di("offerte", Offerte.CODEC);
		conti = di("conti", Conti.CODEC);
		richiami = di("richiami", Richiami.CODEC);
		pensieri = di("pensieri", Pensieri.CODEC);
		tasca = di("tasca", Tasca.CODEC);
		procedimento = di("procedimento", Procedimento.CODEC);
		programma = di("programma", Programma.CODEC);
		gruppo = di("gruppo", Gruppo.CODEC);
		comunita = di("comunita", Comunita.CODEC);
		borsa = di("borsa", Borsa.CODEC);
		vicino = di("vicino", Vicino.CODEC);
		amico = di("amico", Amico.CODEC);
		uscite = di("uscite", Uscita.Diario.CODEC);
		corso = di("corso", Corso.CODEC);
		ragazzo = di("ragazzo", Ragazzo.CODEC);
		sguardo = di("sguardo", Sguardo.CODEC);
		fortuna = di("fortuna", Fortuna.CODEC);
	}

	static double ora(ServerPlayer p) {
		return CityCalendar.hour(Ombre.ora(p));
	}

	static Offerte offerte(ServerPlayer p) {
		return p.getAttachedOrElse(offerte, Offerte.NESSUNA);
	}

	static void salva(ServerPlayer p, Offerte o) {
		p.setAttached(offerte, o);
		Pagine.rinfresca(p, "aiuto");
	}

	static Conti conti(ServerPlayer p) {
		return p.getAttachedOrElse(conti, Conti.NIENTE);
	}

	static void salva(ServerPlayer p, Conti c) {
		p.setAttached(conti, c);
		Pagine.rinfresca(p, "aiuto");
	}

	static Richiami richiami(ServerPlayer p) {
		return p.getAttachedOrElse(richiami, Richiami.NESSUNO);
	}

	static void salva(ServerPlayer p, Richiami r) {
		p.setAttached(richiami, r);
		Pagine.rinfresca(p, "aiuto");
	}

	static Pensieri pensieri(ServerPlayer p) {
		return p.getAttachedOrElse(pensieri, Pensieri.NESSUNO);
	}

	static void salva(ServerPlayer p, Pensieri t) {
		p.setAttached(pensieri, t);
	}

	static Procedimento procedimento(ServerPlayer p) {
		return p.getAttachedOrElse(procedimento, Procedimento.NESSUNO);
	}

	static void salva(ServerPlayer p, Procedimento q) {
		p.setAttached(procedimento, q);
		Pagine.rinfresca(p, "aiuto");
	}

	static Programma programma(ServerPlayer p) {
		return p.getAttachedOrElse(programma, Programma.NESSUNO);
	}

	static void salva(ServerPlayer p, Programma q) {
		p.setAttached(programma, q);
		Pagine.rinfresca(p, "aiuto");
	}

	static Gruppo gruppo(ServerPlayer p) {
		return p.getAttachedOrElse(gruppo, Gruppo.MAI);
	}

	static void salva(ServerPlayer p, Gruppo g) {
		p.setAttached(gruppo, g);
		Pagine.rinfresca(p, "aiuto");
	}

	static Comunita comunita(ServerPlayer p) {
		return p.getAttachedOrElse(comunita, Comunita.FUORI);
	}

	static void salva(ServerPlayer p, Comunita c) {
		p.setAttached(comunita, c);
		Pagine.rinfresca(p, "aiuto");
	}

	static Borsa borsa(ServerPlayer p) {
		return p.getAttachedOrElse(borsa, Borsa.NESSUNA);
	}

	static void salva(ServerPlayer p, Borsa b) {
		p.setAttached(borsa, b);
	}

	static Vicino vicino(ServerPlayer p) {
		return p.getAttachedOrElse(vicino, Vicino.MAI);
	}

	static void salva(ServerPlayer p, Vicino v) {
		p.setAttached(vicino, v);
	}

	static Amico amico(ServerPlayer p) {
		return p.getAttachedOrElse(amico, Amico.NIENTE);
	}

	static void salva(ServerPlayer p, Amico a) {
		p.setAttached(amico, a);
	}

	static Uscita.Diario uscite(ServerPlayer p) {
		return p.getAttachedOrElse(uscite, Uscita.Diario.MAI);
	}

	static void salva(ServerPlayer p, Uscita.Diario d) {
		p.setAttached(uscite, d);
	}

	static Sguardo sguardo(ServerPlayer p) {
		return p.getAttachedOrElse(sguardo, Sguardo.NIENTE);
	}

	static void salva(ServerPlayer p, Sguardo s) {
		p.setAttached(sguardo, s);
		Pagine.rinfresca(p, "tempo");
	}

	static Fortuna fortuna(ServerPlayer p) {
		return p.getAttachedOrElse(fortuna, Fortuna.NIENTE);
	}

	static void salva(ServerPlayer p, Fortuna f) {
		p.setAttached(fortuna, f);
	}

	static Ragazzo ragazzo(ServerPlayer p) {
		return p.getAttachedOrElse(ragazzo, Ragazzo.NESSUNO);
	}

	static void salva(ServerPlayer p, Ragazzo r) {
		p.setAttached(ragazzo, r);
	}

	static Corso corso(ServerPlayer p) {
		return corso == null ? Corso.MAI : p.getAttachedOrElse(corso, Corso.MAI);
	}

	static void salva(ServerPlayer p, Corso c) {
		p.setAttached(corso, c);
	}

	static Tasca tasca(ServerPlayer p) {
		return p.getAttachedOrElse(tasca, Tasca.VUOTA);
	}

	static void salva(ServerPlayer p, Tasca t) {
		p.setAttached(tasca, t);
		Pagine.rinfresca(p, "aiuto");
	}
}
