package it.trapanimafia.quotidiano;

import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.residents.model.Gesti;
import it.trapanimafia.residents.model.Gesto;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Avatar;

/** What a player does with the hands, as the citizens have always done (phase 32): a shot, a stroke, a haul at a net; and what they hold only for the time of a game, that is in no pocket. Everybody near sees it. Never saved. */
public final class Corpo {
	/** The gestures in one number, as {@link Gesti} writes them. */
	private static final AttachmentType<Integer> MANI = AttachmentRegistry.create(TrapaniIds.id("gesti_giocatore"), b -> b.syncWith(ByteBufCodecs.INT, AttachmentSyncPredicate.all()));
	/** The name of the thing in the right hand, that is only lent: nothing when there is none. */
	private static final AttachmentType<String> PRESTITO = AttachmentRegistry.create(TrapaniIds.id("cosa_in_prestito"), b -> b.syncWith(ByteBufCodecs.stringUtf8(48), AttachmentSyncPredicate.all()));

	private Corpo() {
	}

	static void init() {
		MANI.identifier();
	}

	/** Once: a stroke, a shot. */
	public static void fa(ServerPlayer p, Gesto what) {
		p.setAttached(MANI, Gesti.once(numero(p), what));
	}

	/** From now on, or nothing any more. */
	public static void tiene(ServerPlayer p, Gesto what) {
		int now = numero(p), next = Gesti.keep(now, what);
		if (next != now) {
			p.setAttached(MANI, next);
		}
	}

	/** Lends something to be seen in the right hand, by the name of its model; null takes it back. */
	public static void presta(ServerPlayer p, String thing) {
		String had = p.getAttached(PRESTITO), next = thing == null ? "" : thing;
		if (!next.equals(had == null ? "" : had)) {
			p.setAttached(PRESTITO, next);
		}
	}

	/** The hands are one's own again. */
	public static void libera(ServerPlayer p) {
		tiene(p, null);
		presta(p, null);
	}

	/** On both sides: what the hands do. */
	public static int numero(Avatar p) {
		Integer n = p.getAttached(MANI);
		return n == null ? 0 : n;
	}

	/** On both sides: what is lent, or nothing. */
	public static String prestito(Avatar p) {
		String s = p.getAttached(PRESTITO);
		return s == null ? "" : s;
	}
}
