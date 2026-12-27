package it.trapanimafia.quotidiano.sport;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.trapanimafia.core.TrapaniIds;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashMap;
import java.util.Map;

/**
 * What a player has done on the pitches (phase 32 [NC3-103, NC3-110]): the last five of each game, that say how good the others are, how many have been played and won. Nothing of it is worth money. Kept with the player.
 */
public record Carriera(Map<String, Bravura> ultime, Map<String, Integer> giocate, Map<String, Integer> vinte) {
	private static final Codec<Map<String, Integer>> CONTI = Codec.unboundedMap(Codec.STRING, Codec.INT);
	private static final Codec<Carriera> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.unboundedMap(Codec.STRING, Bravura.CODEC).optionalFieldOf("ultime", Map.of()).forGetter(Carriera::ultime),
			CONTI.optionalFieldOf("giocate", Map.of()).forGetter(Carriera::giocate), CONTI.optionalFieldOf("vinte", Map.of()).forGetter(Carriera::vinte)).apply(i, Carriera::new));
	private static final AttachmentType<Carriera> DATO = AttachmentRegistry.create(TrapaniIds.id("carriera_sportiva"), b -> b.persistent(CODEC).copyOnDeath());
	private static final Carriera NUOVA = new Carriera(Map.of(), Map.of(), Map.of());

	static void init() {
		DATO.identifier();
	}

	public static Carriera di(ServerPlayer p) {
		Carriera c = p.getAttached(DATO);
		return c == null ? NUOVA : c;
	}

	/** How good who plays against them is, at a game. */
	public static double grado(ServerPlayer p, String game) {
		return di(p).ultime.getOrDefault(game, Bravura.NUOVA).grado();
	}

	public int vinte(String game) {
		return vinte.getOrDefault(game, 0);
	}

	public int giocate(String game) {
		return giocate.getOrDefault(game, 0);
	}

	/** One more has been played. */
	public static void giocata(ServerPlayer p, String game, boolean won) {
		Carriera c = di(p);
		Map<String, Bravura> last = new HashMap<>(c.ultime);
		last.merge(game, Bravura.NUOVA.con(won), (a, b) -> a.con(won));
		Map<String, Integer> played = new HashMap<>(c.giocate), wins = new HashMap<>(c.vinte);
		played.merge(game, 1, Integer::sum);
		if (won) {
			wins.merge(game, 1, Integer::sum);
		}
		p.setAttached(DATO, new Carriera(Map.copyOf(last), Map.copyOf(played), Map.copyOf(wins)));
	}
}
