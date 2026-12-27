package it.trapanimafia.sanita;

import net.minecraft.server.level.ServerPlayer;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/** What a later feature may ask of the rescue (phase 30 [DD-12, DD-13]): that somebody feels ill, falls, is graver than they were; how they are; and to be told when a hospital lets them go. Server thread. */
public final class Malori {
	/** A bad turn; the same when help has been long in coming. */
	public static final String MALORE = "malore_da_sostanze", GRAVE = "malore_grave";

	/** A hospital has let somebody go. @return whether the letter is not to be opened by itself: somebody else has something to say first */
	public interface Dimesso {
		boolean via(ServerPlayer p, String condition, String hospital);
	}

	public static final List<Dimesso> DIMESSI = new CopyOnWriteArrayList<>();

	private Malori() {
	}

	/** They feel it: a word, what one sees of it, whom one can call. */
	public static void sente(ServerPlayer p, String condition) {
		SaluteServer.ammala(p, condition);
	}

	/** They fall to the ground: whoever sees it calls, and if nobody does the call goes by itself. */
	public static void cade(ServerPlayer p, String condition) {
		if (SaluteServer.qui(p)) {
			Soccorsi.sviene(p, condition);
		}
	}

	/** It has got worse. */
	public static void aggrava(ServerPlayer p, String condition) {
		SaluteServer.metti(p, SaluteServer.di(p).ammala(condition, SaluteServer.ora(p)));
	}

	/** 0 on one's feet, 1 on the ground alone, 2 on the ground with somebody by, 3 on a stretcher. */
	public static int stato(ServerPlayer p) {
		return Soccorsi.stato(p);
	}

	/** Whether others have them in their hands already. */
	public static boolean assistito(ServerPlayer p) {
		return Soccorsi.assistito(p);
	}

	/** What somebody has now and nobody has looked after yet; empty when nothing. */
	public static String condizione(ServerPlayer p) {
		Salute s = SaluteServer.di(p);
		return s.curato() ? "" : s.condizione();
	}

	/** One touch, no question: an ambulance for them. @return whether one has set off, or was already on its way */
	public static boolean chiama(ServerPlayer p) {
		String what = condizione(p);
		return !what.isEmpty() && SaluteServer.qui(p) && Soccorsi.chiama(p, p.getUUID(), what, false) != null;
	}

	/** The entrance of the hospital of the town, for whoever comes to see somebody: x, z. */
	public static int[] ingresso() {
		int[] door = Presidio.di("sant_antonio_abate").ingresso();
		return new int[] {door[0], door[1]};
	}

	/** The letter one has been given on leaving, in one's hand. */
	public static void lettera(ServerPlayer p) {
		it.trapanimafia.realestate.Pagine.mostra(p, PaginaSalute.LETTERA + ":0");
	}

	static boolean dimesso(ServerPlayer p, String condition, String hospital) {
		boolean taken = false;
		for (Dimesso d : DIMESSI) {
			taken |= d.via(p, condition, hospital);
		}
		return taken;
	}
}
