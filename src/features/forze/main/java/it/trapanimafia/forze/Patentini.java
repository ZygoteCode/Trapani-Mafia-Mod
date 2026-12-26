package it.trapanimafia.forze;

import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.forze.ParcoMezzi.Patentino;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.server.level.ServerPlayer;

/** What who plays has learned to drive in the training ground (phase 28 [FA-41]): kept with them, also when they leave the service. Server thread. */
final class Patentini {
	/** The bit of who knows the rules of the range [FA-23]. */
	static final int REGOLE = 1 << 8;
	private static AttachmentType<Integer> patentini;

	private Patentini() {
	}

	static void register() {
		patentini = AttachmentRegistry.create(TrapaniIds.id("forze_patentini"), b -> b.persistent(com.mojang.serialization.Codec.INT).copyOnDeath());
	}

	static int di(ServerPlayer p) {
		return patentini == null ? 0 : p.getAttachedOrElse(patentini, 0);
	}

	static boolean ha(ServerPlayer p, Patentino what) {
		return (di(p) & what.bit()) != 0;
	}

	/** Whether they have learned the rules of the range. */
	static boolean regole(ServerPlayer p) {
		return (di(p) & REGOLE) != 0;
	}

	static void sa(ServerPlayer p) {
		p.setAttached(patentini, di(p) | REGOLE);
	}

	static void impara(ServerPlayer p, Patentino what) {
		p.setAttached(patentini, di(p) | what.bit());
	}
}
