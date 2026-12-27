package it.trapanimafia.silvestro;

import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.factions.FactionsFeature;
import it.trapanimafia.factions.Profile;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.server.level.ServerPlayer;

import java.util.function.UnaryOperator;

/** The {@link Diario} of each player, kept with them (phase 31). Server thread. */
final class Annali {
	private static AttachmentType<Diario> diario;

	private Annali() {
	}

	static void register() {
		diario = AttachmentRegistry.create(TrapaniIds.id("silvestro_diario"), b -> b.persistent(Diario.CODEC).copyOnDeath());
	}

	static Diario di(ServerPlayer p) {
		return p.getAttachedOrElse(diario, Diario.BIANCO).del(Libretto.giorno(p));
	}

	static void cambia(ServerPlayer p, UnaryOperator<Diario> how) {
		p.setAttached(diario, how.apply(di(p)));
	}

	/** What the town thinks of somebody goes up or down. */
	static void stima(ServerPlayer p, int by) {
		FactionsFeature.setProfile(p, FactionsFeature.profile(p).withReputation(Profile.CITY, by));
	}
}
