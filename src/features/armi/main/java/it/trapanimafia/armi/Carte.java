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

	private Carte() {
	}

	static void register() {
		documenti = AttachmentRegistry.create(TrapaniIds.id("armi_documenti"), b -> b.persistent(Documenti.CODEC).copyOnDeath());
		pratiche = AttachmentRegistry.create(TrapaniIds.id("armi_pratiche"), b -> b.persistent(Pratiche.CODEC).copyOnDeath());
		quaderno = AttachmentRegistry.create(TrapaniIds.id("armi_quaderno"), b -> b.persistent(Quaderno.CODEC).copyOnDeath());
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
