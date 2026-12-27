package it.trapanimafia.quotidiano.giochi;

import it.trapanimafia.provincia.giornate.Giornate;
import it.trapanimafia.provincia.giornate.Momento;
import it.trapanimafia.quotidiano.Vita;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.live.SetUps;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Hopscotch (phase 32 [AD-46]): eight squares and heaven on the pavement. The stone lies on one of them; one hops the others in order, turns round in heaven and comes back. Who steps on the stone, on the wrong square or outside has lost the
 * turn, and the children saw it.
 */
final class Campana {
	/** The squares, {to the right, away} from the first; the last is heaven. */
	static final int[][] CASELLE = {{0, 0}, {0, 1}, {0, 2}, {-1, 3}, {1, 3}, {0, 4}, {-1, 5}, {1, 5}, {0, 6}};
	private static final int GIRI = 3, FERMO = 20 * 12;

	private static final class Salto {
		final Momento m;
		final BlockPos prima;
		final int way;
		int giro, passo, sbagli;
		long ultimo;

		Salto(Momento m, BlockPos first, int way, long now) {
			this.m = m;
			prima = first;
			this.way = way;
			ultimo = now;
		}
	}

	private static final Map<UUID, Salto> IN_GIOCO = new HashMap<>();

	private Campana() {
	}

	/** The squares to touch in a turn, with the stone on one: there and back, without it. Pure. */
	static List<Integer> strada(int stone) {
		List<Integer> out = new ArrayList<>();
		for (int k = 0; k < CASELLE.length; k++) {
			if (k != stone) {
				out.add(k);
			}
		}
		for (int k = CASELLE.length - 2; k >= 0; k--) {
			if (k != stone) {
				out.add(k);
			}
		}
		return out;
	}

	/** Which square a point is on, {@code u} to the right and {@code v} away from the first one, or -1. Pure. */
	static int casella(int u, int v) {
		for (int k = 0; k < CASELLE.length; k++) {
			if (CASELLE[k][0] == u && CASELLE[k][1] == v) {
				return k;
			}
		}
		return -1;
	}

	static void comincia(ServerPlayer p, Momento m) {
		BlockPos at = SetUps.posto(Giornate.pezzo(m, 0));
		if (at == null) {
			Vita.sotto(p, ChatFormatting.GRAY, "giochi.campana.niente_gesso");
			return;
		}
		// the piece is seven deep and three wide: its middle column, from the side of who looks at it
		IN_GIOCO.put(p.getUUID(), new Salto(m, at, m.posto().way(), p.level().getGameTime()));
		Vita.scrive(p, ChatFormatting.YELLOW, "giochi.campana.comincia");
		pietra(p, IN_GIOCO.get(p.getUUID()));
	}

	/** Where a square is in the world: the first is the nearest to who comes. */
	private static BlockPos dove(Salto s, int k) {
		int[] dx = {0, 1, 0, -1}, dz = {-1, 0, 1, 0};
		int out = s.way, right = s.way + 1 & 3, u = CASELLE[k][0], v = CASELLE[k][1];
		int x = s.prima.getX() + dx[right] * u - dx[out] * v, z = s.prima.getZ() + dz[right] * u - dz[out] * v;
		return new BlockPos(x, CityTerrain.standY(x, z), z);
	}

	private static int pietra(Salto s) {
		return 1 + s.giro * 2; // the second, the fourth, the sixth
	}

	private static void pietra(ServerPlayer p, Salto s) {
		Vita.sotto(p, ChatFormatting.AQUA, "giochi.campana.pietra", pietra(s) + 1, s.giro + 1, GIRI);
	}

	static void tick(ServerLevel city, long now) {
		for (Map.Entry<UUID, Salto> e : Map.copyOf(IN_GIOCO).entrySet()) {
			Salto s = e.getValue();
			if (!(city.getPlayerByUUID(e.getKey()) instanceof ServerPlayer p) || p.blockPosition().distSqr(s.prima) > 14 * 14 || now - s.ultimo > FERMO) {
				IN_GIOCO.remove(e.getKey());
				continue;
			}
			if (now % 8 == 0) { // the stone, and where to go next
				List<Integer> road = strada(pietra(s));
				BlockPos stone = dove(s, pietra(s)), next = dove(s, road.get(Math.min(s.passo, road.size() - 1)));
				city.sendParticles(ParticleTypes.SMALL_FLAME, stone.getX() + 0.5, stone.getY() + 0.15, stone.getZ() + 0.5, 1, 0, 0, 0, 0);
				city.sendParticles(ParticleTypes.HAPPY_VILLAGER, next.getX() + 0.5, next.getY() + 0.3, next.getZ() + 0.5, 2, 0.15, 0.05, 0.15, 0);
			}
			if (!p.onGround()) {
				continue;
			}
			int now_ = -1;
			for (int k = 0; k < CASELLE.length; k++) {
				BlockPos c = dove(s, k);
				if (c.getX() == p.getBlockX() && c.getZ() == p.getBlockZ()) {
					now_ = k;
				}
			}
			List<Integer> road = strada(pietra(s));
			int last = s.passo == 0 ? -1 : road.get(s.passo - 1);
			if (now_ == last) {
				continue;
			}
			if (now_ == road.get(s.passo)) {
				s.passo++;
				s.ultimo = now;
				p.level().playSound(null, p.blockPosition(), SoundEvents.NOTE_BLOCK_HAT.value(), net.minecraft.sounds.SoundSource.PLAYERS, 0.5f, 1 + 0.05f * s.passo);
				if (s.passo >= road.size()) {
					s.passo = 0;
					s.giro++;
					if (s.giro >= GIRI) {
						IN_GIOCO.remove(e.getKey());
						Vita.scrive(p, ChatFormatting.GREEN, s.sbagli == 0 ? "giochi.campana.pulita" : "giochi.campana.fatta", s.sbagli);
						Giornate.compiuta(p, s.m.id(), Vita.giorno(p));
					} else {
						pietra(p, s);
					}
				}
			} else if (s.passo > 0) {
				s.passo = 0;
				s.sbagli++;
				s.ultimo = now;
				grida(city, s.m, "giochi.campana.riga." + p.getRandom().nextInt(3));
				Vita.sotto(p, ChatFormatting.GOLD, now_ == pietra(s) ? "giochi.campana.sulla_pietra" : "giochi.campana.fuori");
			}
		}
	}

	private static void grida(ServerLevel city, Momento m, String key) {
		List<CittadinoEntity> here = Giornate.chi(city, m);
		List<CittadinoEntity> kids = here.stream().filter(e -> e.resident() != null && e.resident().identity().age() < 14).toList();
		if (!kids.isEmpty()) {
			CittadinoEntity e = kids.get(city.getRandom().nextInt(kids.size()));
			Vita.dice(e, key);
			e.gesture(Gesto.INDICA);
		}
	}

	static void clear() {
		IN_GIOCO.clear();
	}
}
