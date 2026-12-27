package it.trapanimafia.silvestro;

import it.trapanimafia.core.SanSilvestro;
import it.trapanimafia.core.TrapaniConfig;
import it.trapanimafia.world.geo.TrapaniGrid;
import it.trapanimafia.world.live.Pieces;
import it.trapanimafia.world.live.SetUps;
import it.trapanimafia.world.live.SetUps.SetUp;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;

import java.util.List;

/**
 * The barge the show comes from (phase 31 [CB-17, CB-40]): out on the water, never by a quay nor by a wall, with its shut boxes under their sheets; on the thirty-first it is there, on the second it is gone. Nobody goes near it. Server thread.
 */
final class Barca {
	/** Where it lies: beyond the breakwater, before the beach where the Lungomare begins: some four hundred metres from the square, and one sees it from the walls too. */
	static final int X = 200, Z = -490;
	/** Half its length and half its width; the level of its deck: its hull lies in the topmost water. */
	private static final int LUNGA = 9, LARGA = 3, PONTE = TrapaniGrid.SEA_SURFACE_Y + 1;
	private static long partito = Long.MIN_VALUE;

	private Barca() {
	}

	static void clear() {
		partito = Long.MIN_VALUE;
	}

	static void register() {
		SetUps.register(Barca::cose);
	}

	static List<SetUp> cose(long day) {
		return Palchi.giorno(day) && TrapaniConfig.get().newYear.show ? List.of(new SetUp("silvestro/barca", X, Z, 0, 24, () -> pezzi().blocks())) : List.of();
	}

	/** A flat hull of old boards, a white cabin, the boxes in a row. */
	static Pieces pezzi() {
		Pieces p = new Pieces();
		for (int dx = -LUNGA; dx <= LUNGA; dx++) {
			for (int dz = -LARGA; dz <= LARGA; dz++) {
				if (Math.abs(dx) == LUNGA && Math.abs(dz) == LARGA) {
					continue;
				}
				boolean edge = Math.abs(dx) == LUNGA || Math.abs(dz) == LARGA;
				p.add((edge ? Blocks.DARK_OAK_PLANKS : Blocks.SPRUCE_PLANKS).defaultBlockState(), X + dx, PONTE - 1, Z + dz);
				if (edge && (dx + dz) % 2 == 0) {
					p.add(Blocks.DARK_OAK_FENCE.defaultBlockState(), X + dx, PONTE, Z + dz);
				}
			}
		}
		for (int dx = -7; dx <= -5; dx++) { // the cabin, with a window all round and a lamp over it
			for (int dz = -1; dz <= 1; dz++) {
				boolean wall = dx != -6 || dz != 0;
				if (wall) {
					p.add(Blocks.SMOOTH_QUARTZ.defaultBlockState(), X + dx, PONTE, Z + dz);
					p.add((Math.abs(dz) == 1 && dx != -6 ? Blocks.SMOOTH_QUARTZ : Blocks.GLASS).defaultBlockState(), X + dx, PONTE + 1, Z + dz);
				}
				p.add(Blocks.SMOOTH_QUARTZ_SLAB.defaultBlockState(), X + dx, PONTE + 2, Z + dz);
			}
		}
		for (int k = 0; k < 4; k++) {
			p.add("casse_spettacolo", X - 3 + 3 * k, PONTE, Z + (k % 2 == 0 ? 1 : -1), 2);
		}
		return p;
	}

	/** Every second of the first hours of the year: at its moment every screen is told that it begins. */
	static void tick(ServerLevel city, long day, int left) {
		if (!TrapaniConfig.get().newYear.show || !SanSilvestro.primeOre(day)) {
			return;
		}
		int since = 24_000 - left;
		if (since >= Spettacolo.DOPO && since < Spettacolo.DOPO + Spettacolo.DURA && partito != day) {
			partito = day;
			comincia(city, day, since - Spettacolo.DOPO);
		}
	}

	static void comincia(ServerLevel city, long day, int already) {
		Messaggi.Spettacolo m = new Messaggi.Spettacolo((int) Diario.anno(day), X + 0.5, PONTE, Z + 0.5, already);
		for (ServerPlayer p : city.players()) {
			manda(p, m);
		}
	}

	private static void manda(ServerPlayer p, Messaggi.Spettacolo m) {
		if (ServerPlayNetworking.canSend(p, Messaggi.Spettacolo.TYPE)) {
			ServerPlayNetworking.send(p, m);
		}
	}

	/** Whoever comes in while it is on sees the rest of it. */
	static void entra(ServerPlayer p, long day, int left) {
		int since = 24_000 - left - Spettacolo.DOPO;
		if (partito == day && since > 0 && since < Spettacolo.DURA) {
			manda(p, new Messaggi.Spettacolo((int) Diario.anno(day), X + 0.5, PONTE, Z + 0.5, since));
		}
	}

	/** Whether it is on now. */
	static boolean incorso(long day, int left) {
		int since = 24_000 - left - Spettacolo.DOPO;
		return partito == day && since >= 0 && since < Spettacolo.DURA;
	}
}
