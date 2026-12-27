package it.trapanimafia.usi;

import it.trapanimafia.factions.FactionsFeature;
import it.trapanimafia.residents.model.Resident;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Who else takes a player on, besides the masters who are of that profession (phase 29 [AR-40]): somebody who keeps a place that has none of its own, as the gunsmith's. Whoever has such a place says who, and where one works; the catalogue has the
 * trade with its {@code luogo} instead of its {@code mastro}. And what the counter of such a place needs to know of a shift under way.
 */
public final class Maestri {
	/** Where a trade is taught now: its name in the catalogue, the column one works about, the number of the shop. */
	public record Bottega(String mestiere, int x, int z, long ref) {
	}

	/** Somebody's place, or null when they teach nothing now. */
	@FunctionalInterface
	public interface Chi {
		Bottega di(Resident r);
	}

	private static final List<Chi> ALTRI = new CopyOnWriteArrayList<>();

	private Maestri() {
	}

	public static void register(Chi who) {
		ALTRI.add(who);
	}

	static Bottega di(Resident r) {
		for (Chi c : ALTRI) {
			Bottega b = c.di(r);
			if (b != null) {
				return b;
			}
		}
		return null;
	}

	/** The trade somebody teaches at this hour, or null. */
	public static String insegna(Resident r, long clock) {
		Mestieri.Mestiere m = Mestieri.di(r, clock);
		return m == null ? null : m.id();
	}

	/** The trade somebody learns, as it is written in their profile, or null. */
	public static String impara(it.trapanimafia.factions.Profile p) {
		String[] l = Mestieri.learning(p);
		return l == null ? null : l[2];
	}

	/** The trade somebody is at work in now, or null. */
	public static String inTurno(ServerPlayer p) {
		return Mestieri.inTurno(p);
	}

	/** Something done well with one's hands, or with one's head: the shift goes on by so many ticks. */
	public static void gesto(ServerPlayer p, int ticks) {
		Mestieri.avanza(p, ticks);
	}

	/** How far somebody has got in a trade: 0 at the beginning, -1 who does not learn it. */
	public static int grado(ServerPlayer p, String trade) {
		String[] l = Mestieri.learning(FactionsFeature.profile(p));
		Mestieri.Mestiere m = Mestieri.byId(trade);
		return l == null || m == null || !l[0].equals(trade) ? -1 : m.grade(Integer.parseInt(l[1]));
	}
}
