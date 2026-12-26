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

	private Carte() {
	}

	static void register() {
		documenti = AttachmentRegistry.create(TrapaniIds.id("armi_documenti"), b -> b.persistent(Documenti.CODEC).copyOnDeath());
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
