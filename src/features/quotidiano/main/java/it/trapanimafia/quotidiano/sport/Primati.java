package it.trapanimafia.quotidiano.sport;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.phone.NewsDesk;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.Paesani;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The best of a place at a thing (phase 32 [NC3-117]): the longest row of baskets at a hoop, the longest rally of a court, the most bowls touched. It always begins with that of somebody who lives there, and is one to be beaten; who equals it
 * has not beaten it. It is worth a line on the board and two in the Gazzetta. Kept with the world.
 */
public final class Primati {
	/** @param di whose, by name; {@code giocatore} whether one of us; {@code giorno} when */
	public record Primato(String di, int quanto, long giorno, boolean giocatore) {
		static final Codec<Primato> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.STRING.fieldOf("di").forGetter(Primato::di), Codec.INT.fieldOf("quanto").forGetter(Primato::quanto),
				Codec.LONG.optionalFieldOf("giorno", 0L).forGetter(Primato::giorno), Codec.BOOL.optionalFieldOf("giocatore", false).forGetter(Primato::giocatore)).apply(i, Primato::new));
	}

	private static final AttachmentType<Map<String, Primato>> DATO = AttachmentRegistry.create(TrapaniIds.id("primati"), b -> b.persistent(Codec.unboundedMap(Codec.STRING, Primato.CODEC)));
	/** What the Gazzetta says of the last one beaten. */
	private static volatile String notizia;
	private static volatile long delGiorno = -1;

	private Primati() {
	}

	static void init() {
		DATO.identifier();
		NewsDesk.addSpecial(day -> notizia != null && (day == delGiorno || day == delGiorno + 1) ? notizia : null);
	}

	static void clear() {
		notizia = null;
		delGiorno = -1;
	}

	/** How much the first of a place did at a thing: enough to be tried for, not too much. Pure. */
	static int primo(String key, int least, int most) {
		return least + Math.floorMod(key.hashCode() * 31, most - least + 1);
	}

	/** The one to beat at a place: that of somebody who lives near, as long as nobody of us has done better. */
	public static Primato di(MinecraftServer server, String key, double x, double z, int least, int most) {
		Map<String, Primato> all = server.overworld().getAttached(DATO);
		Primato had = all == null ? null : all.get(key);
		if (had != null) {
			return had;
		}
		long day = CityCalendar.day(server.overworld().getOverworldClockTime());
		List<Resident> near = Paesani.neighbours(x, z, 1_500, r -> r.identity().age() >= 14 && r.identity().age() <= 45 && r.faction.isEmpty(), 40);
		String who = near.isEmpty() ? "?" : near.get(Math.floorMod(key.hashCode(), near.size())).fullName();
		Primato first = new Primato(who, primo(key, least, most), day - 30 - Math.floorMod(key.hashCode(), 200), false);
		if (!near.isEmpty()) {
			mette(server, key, first);
		}
		return first;
	}

	/** All there are, by what and where. */
	public static Map<String, Primato> tutti(MinecraftServer server) {
		return server.overworld().getAttachedOrElse(DATO, Map.of());
	}

	private static void mette(MinecraftServer server, String key, Primato p) {
		Map<String, Primato> all = new HashMap<>(server.overworld().getAttachedOrElse(DATO, Map.of()));
		all.put(key, p);
		server.overworld().setAttached(DATO, Map.copyOf(all));
	}

	/** Somebody has done so much there. @return the one who had it, when it has been beaten; null otherwise */
	public static Primato prova(ServerPlayer p, String key, Primato had, int much, String news, Object... args) {
		if (much <= had.quanto) {
			return null;
		}
		MinecraftServer server = p.level().getServer();
		long day = CityCalendar.day(server.overworld().getOverworldClockTime());
		String name = p.getGameProfile().name();
		mette(server, key, new Primato(name, much, day, true));
		StringBuilder rest = new StringBuilder("|=" + much);
		for (Object a : args) {
			rest.append("|=").append(a);
		}
		it.trapanimafia.phone.Fatti.chi(p, who -> { // with their name, if they want it there
			notizia = "trapani_mafia.news.special." + news + "|" + who + rest;
			delGiorno = day;
		});
		return had;
	}
}
