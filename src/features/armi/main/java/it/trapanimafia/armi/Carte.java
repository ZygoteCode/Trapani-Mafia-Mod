package it.trapanimafia.armi;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.realestate.Pagine;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.server.level.ServerPlayer;

/** Where the papers of who plays are kept (phase 29 [AR-4]): with them, also when they die. Server thread. */
final class Carte {
	private static AttachmentType<Documenti> documenti;
	private static AttachmentType<Pratiche> pratiche;
	private static AttachmentType<Quaderno> quaderno;
	private static AttachmentType<Fascicolo> fascicolo;
	private static AttachmentType<Nonno.Lascito> lascito;
	private static AttachmentType<Prestito.Offerta> offerta;
	private static AttachmentType<Tesserino> tesserino;
	private static AttachmentType<Uscita> uscita;
	private static AttachmentType<Vigilato> vigilato;
	private static AttachmentType<Vigile> vigile;
	private static AttachmentType<Giurato> giurato;
	private static AttachmentType<Socio> socio;
	private static AttachmentType<Riscatto> riscatto;

	private Carte() {
	}

	static void register() {
		documenti = AttachmentRegistry.create(TrapaniIds.id("armi_documenti"), b -> b.persistent(Documenti.CODEC).copyOnDeath());
		pratiche = AttachmentRegistry.create(TrapaniIds.id("armi_pratiche"), b -> b.persistent(Pratiche.CODEC).copyOnDeath());
		quaderno = AttachmentRegistry.create(TrapaniIds.id("armi_quaderno"), b -> b.persistent(Quaderno.CODEC).copyOnDeath());
		fascicolo = AttachmentRegistry.create(TrapaniIds.id("armi_fascicolo"), b -> b.persistent(Fascicolo.CODEC).copyOnDeath());
		lascito = AttachmentRegistry.create(TrapaniIds.id("armi_lascito"), b -> b.persistent(Nonno.Lascito.CODEC).copyOnDeath());
		tesserino = AttachmentRegistry.create(TrapaniIds.id("armi_tesserino"), b -> b.persistent(Tesserino.CODEC).copyOnDeath());
		uscita = AttachmentRegistry.create(TrapaniIds.id("armi_uscita"), b -> b.persistent(Uscita.CODEC).copyOnDeath());
		vigilato = AttachmentRegistry.create(TrapaniIds.id("armi_vigilato"), b -> b.persistent(Vigilato.CODEC).copyOnDeath());
		vigile = AttachmentRegistry.create(TrapaniIds.id("armi_vigile"), b -> b.persistent(Vigile.CODEC).copyOnDeath());
		giurato = AttachmentRegistry.create(TrapaniIds.id("armi_giurato"), b -> b.persistent(Giurato.CODEC).copyOnDeath());
		socio = AttachmentRegistry.create(TrapaniIds.id("armi_socio"), b -> b.persistent(Socio.CODEC).copyOnDeath());
		riscatto = AttachmentRegistry.create(TrapaniIds.id("armi_riscatto"), b -> b.persistent(Riscatto.CODEC).copyOnDeath());
		offerta = AttachmentRegistry.create(TrapaniIds.id("armi_prestito"), b -> b.persistent(Prestito.Offerta.CODEC).copyOnDeath());
	}

	static Fascicolo fascicolo(ServerPlayer p) {
		return fascicolo == null ? Fascicolo.VUOTO : p.getAttachedOrElse(fascicolo, Fascicolo.VUOTO);
	}

	static void salva(ServerPlayer p, Fascicolo f) {
		p.setAttached(fascicolo, f);
	}

	static Nonno.Lascito lascito(ServerPlayer p) {
		return lascito == null ? Nonno.NIENTE : p.getAttachedOrElse(lascito, Nonno.NIENTE);
	}

	static void salva(ServerPlayer p, Nonno.Lascito l) {
		p.setAttached(lascito, l);
	}

	static Prestito.Offerta offerta(ServerPlayer p) {
		return offerta == null ? Prestito.NIENTE : p.getAttachedOrElse(offerta, Prestito.NIENTE);
	}

	static void salva(ServerPlayer p, Prestito.Offerta o) {
		p.setAttached(offerta, o);
	}

	static Tesserino tesserino(ServerPlayer p) {
		return tesserino == null ? Tesserino.BIANCO : p.getAttachedOrElse(tesserino, Tesserino.BIANCO);
	}

	static void salva(ServerPlayer p, Tesserino t) {
		p.setAttached(tesserino, t);
		Pagine.rinfresca(p, "caccia");
	}

	static Vigilato vigilato(ServerPlayer p) {
		return vigilato == null ? Vigilato.NESSUNO : p.getAttachedOrElse(vigilato, Vigilato.NESSUNO);
	}

	static void salva(ServerPlayer p, Vigilato v) {
		p.setAttached(vigilato, v);
	}

	static Vigile vigile(ServerPlayer p) {
		return vigile == null ? Vigile.NESSUNO : p.getAttachedOrElse(vigile, Vigile.NESSUNO);
	}

	static void salva(ServerPlayer p, Vigile v) {
		p.setAttached(vigile, v);
		Pagine.rinfresca(p, "caccia");
	}

	static Socio socio(ServerPlayer p) {
		return socio == null ? Socio.NESSUNO : p.getAttachedOrElse(socio, Socio.NESSUNO);
	}

	static void salva(ServerPlayer p, Socio s) {
		p.setAttached(socio, s);
	}

	static Riscatto riscatto(ServerPlayer p) {
		return riscatto == null ? Riscatto.NIENTE : p.getAttachedOrElse(riscatto, Riscatto.NIENTE);
	}

	static void salva(ServerPlayer p, Riscatto r) {
		p.setAttached(riscatto, r);
	}

	static Giurato giurato(ServerPlayer p) {
		return giurato == null ? Giurato.NESSUNO : p.getAttachedOrElse(giurato, Giurato.NESSUNO);
	}

	static void salva(ServerPlayer p, Giurato g) {
		p.setAttached(giurato, g);
	}

	static Uscita uscita(ServerPlayer p) {
		return uscita == null ? Uscita.NESSUNA : p.getAttachedOrElse(uscita, Uscita.NESSUNA);
	}

	static void salva(ServerPlayer p, Uscita u) {
		p.setAttached(uscita, u);
		Pagine.rinfresca(p, "caccia");
	}

	static Quaderno quaderno(ServerPlayer p) {
		return quaderno == null ? Quaderno.BIANCO : p.getAttachedOrElse(quaderno, Quaderno.BIANCO);
	}

	static void salva(ServerPlayer p, Quaderno q) {
		p.setAttached(quaderno, q);
		Pagine.rinfresca(p, "documenti");
	}

	static Pratiche pratiche(ServerPlayer p) {
		return pratiche == null ? Pratiche.NIENTE : p.getAttachedOrElse(pratiche, Pratiche.NIENTE);
	}

	static void salva(ServerPlayer p, Pratiche q) {
		p.setAttached(pratiche, q);
		Pagine.rinfresca(p, "documenti");
	}

	static Documenti di(ServerPlayer p) {
		return documenti == null ? Documenti.NIENTE : p.getAttachedOrElse(documenti, Documenti.NIENTE);
	}

	static void salva(ServerPlayer p, Documenti d) {
		p.setAttached(documenti, d);
		Pagine.rinfresca(p, "documenti");
	}

	static long giorno(ServerPlayer p) {
		return CityCalendar.day(p.level().getServer().overworld().getOverworldClockTime());
	}

	static double ora(ServerPlayer p) {
		return CityCalendar.hour(p.level().getServer().overworld().getOverworldClockTime());
	}

	static boolean ha(ServerPlayer p, Documento what) {
		return di(p).ha(what, giorno(p));
	}
}
