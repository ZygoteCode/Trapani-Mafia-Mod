package it.trapanimafia.quotidiano.giochi;

import it.trapanimafia.provincia.giornate.Giornate;
import it.trapanimafia.provincia.giornate.Momento;
import it.trapanimafia.quotidiano.Corpo;
import it.trapanimafia.quotidiano.Vita;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.live.OpenGround;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Hide and seek (phase 32 [AD-46]): one counts with the face in the arms, the children of the street hide behind the corners, and one has a minute and a half to find them all. Never farther than the corner. */
final class Nascondino {
	private static final int CONTA = 20 * 11, CERCA = 20 * 95;
	private static final double LONTANO = 24, TROVA = 2.4;

	private static final class Giro {
		final Momento m;
		final long da;
		final List<CittadinoEntity> bimbi = new ArrayList<>();
		final List<BlockPos> tane = new ArrayList<>();
		int trovati;
		/** Those who have gone home by themselves: nobody has found them. */
		int andati;

		Giro(Momento m, long now) {
			this.m = m;
			da = now;
		}
	}

	private static final Map<UUID, Giro> IN_GIOCO = new HashMap<>();

	private Nascondino() {
	}

	static void comincia(ServerPlayer p, Momento m) {
		ServerLevel city = (ServerLevel) p.level();
		if (IN_GIOCO.values().stream().anyMatch(g -> g.m == m)) {
			return;
		}
		Giro g = new Giro(m, city.getGameTime());
		for (CittadinoEntity e : Giornate.chi(city, m)) {
			if (e.resident() != null && e.resident().identity().age() < 14 && g.bimbi.size() < 4) {
				g.bimbi.add(e);
			}
		}
		List<BlockPos> places = tane(city, p);
		if (g.bimbi.isEmpty() || places.size() < g.bimbi.size()) {
			Vita.sotto(p, ChatFormatting.GRAY, "giochi.nascondino.nessuno");
			return;
		}
		Giornate.libera(m, true); // they do not go back to their places meanwhile
		for (int k = 0; k < g.bimbi.size(); k++) {
			BlockPos at = places.get(k);
			g.tane.add(at);
			g.bimbi.get(k).setTarget(at.getX(), at.getZ(), Activity.PASSEGGIATA, 0);
			g.bimbi.get(k).habit(null);
		}
		IN_GIOCO.put(p.getUUID(), g);
		Corpo.tiene(p, Gesto.CONTA);
		Vita.scrive(p, ChatFormatting.YELLOW, "giochi.nascondino.conta");
	}

	/** Where a child would hide: free ground near a wall, out of sight of who counts, each away from the others. */
	private static List<BlockPos> tane(ServerLevel city, ServerPlayer p) {
		CityRepository.Loaded data = CityRepository.at(p.getBlockX(), p.getBlockZ());
		List<BlockPos> out = new ArrayList<>();
		if (data == null) {
			return out;
		}
		for (int t = 0; t < 600 && out.size() < 4; t++) {
			double a = p.getRandom().nextDouble() * Math.PI * 2, r = 9 + p.getRandom().nextDouble() * (LONTANO - 9);
			int x = (int) Math.floor(p.getX() + Math.cos(a) * r), z = (int) Math.floor(p.getZ() + Math.sin(a) * r);
			if (!OpenGround.free(data.data(), data.index(), x, z, OpenGround.Where.PEOPLE)) {
				continue;
			}
			BlockPos at = new BlockPos(x, CityTerrain.standY(x, z), z);
			boolean wall = false;
			for (net.minecraft.core.Direction d : net.minecraft.core.Direction.Plane.HORIZONTAL) {
				wall |= CityTerrain.built(data.data(), data.index(), x + d.getStepX(), z + d.getStepZ()) || CityTerrain.built(data.data(), data.index(), x + 2 * d.getStepX(), z + 2 * d.getStepZ());
			}
			boolean seen = city.clip(new net.minecraft.world.level.ClipContext(p.getEyePosition(), net.minecraft.world.phys.Vec3.atCenterOf(at).add(0, 0.6, 0), net.minecraft.world.level.ClipContext.Block.VISUAL, net.minecraft.world.level.ClipContext.Fluid.NONE, p)).getType() == net.minecraft.world.phys.HitResult.Type.MISS;
			if ((wall || t > 400) && (!seen || t > 300) && out.stream().allMatch(o -> o.distSqr(at) > 36)) {
				out.add(at);
			}
		}
		return out;
	}

	static void tick(ServerLevel city, long now) {
		for (Map.Entry<UUID, Giro> e : Map.copyOf(IN_GIOCO).entrySet()) {
			Giro g = e.getValue();
			long t = now - g.da;
			if (!(city.getPlayerByUUID(e.getKey()) instanceof ServerPlayer p)) {
				finisce(g);
				IN_GIOCO.remove(e.getKey());
				continue;
			}
			if (t < CONTA) {
				if (t % 20 == 0) {
					Vita.sotto(p, ChatFormatting.AQUA, "giochi.nascondino.numero", t / 20 + 1);
				}
				if (Corpo.numero(p) == 0) {
					Corpo.tiene(p, Gesto.CONTA);
				}
				continue;
			}
			if (t == CONTA) {
				Corpo.tiene(p, null);
				Vita.scrive(p, ChatFormatting.YELLOW, "giochi.nascondino.via", g.bimbi.size());
			}
			for (int k = 0; k < g.bimbi.size(); k++) {
				CittadinoEntity c = g.bimbi.get(k);
				if (c == null) {
					continue;
				}
				if (c.isRemoved()) {
					g.bimbi.set(k, null);
					g.andati++;
					continue;
				}
				if (c.distanceToSqr(p) < TROVA * TROVA && p.hasLineOfSight(c)) {
					g.bimbi.set(k, null);
					g.trovati++;
					Vita.dice(c, "giochi.nascondino.trovato." + p.getRandom().nextInt(3));
					c.gesture(Gesto.RIDE);
					BlockPos home = p.blockPosition();
					c.setTarget(g.m.posto().x() + k - 1, g.m.posto().z() + 2, Activity.PASSEGGIATA, 1);
					city.playSound(null, home, net.minecraft.sounds.SoundEvents.NOTE_BLOCK_PLING.value(), net.minecraft.sounds.SoundSource.PLAYERS, 0.6f, 1.2f + 0.15f * g.trovati);
					Vita.sotto(p, ChatFormatting.GREEN, "giochi.nascondino.tana", g.trovati, g.tane.size());
				}
			}
			if (now % 200 == 0) { // one of them cannot keep from laughing
				for (int k = 0; k < g.bimbi.size(); k++) {
					CittadinoEntity c = g.bimbi.get(k);
					if (c != null && p.getRandom().nextInt(3) == 0) {
						city.playSound(null, c.blockPosition(), it.trapanimafia.quotidiano.QuotidianoSuoni.RISATINA, net.minecraft.sounds.SoundSource.NEUTRAL, 1.1f, 0.95f + 0.1f * k);
						break;
					}
				}
			}
			if (g.trovati > 0 && g.trovati + g.andati >= g.tane.size()) {
				IN_GIOCO.remove(e.getKey());
				finisce(g);
				Vita.scrive(p, ChatFormatting.GREEN, "giochi.nascondino.tutti", (t - CONTA) / 20);
				Giornate.compiuta(p, g.m.id(), Vita.giorno(p));
			} else if (g.andati >= g.tane.size() || t > CONTA + CERCA || p.distanceToSqr(g.m.posto().x(), p.getY(), g.m.posto().z()) > 60 * 60) {
				IN_GIOCO.remove(e.getKey());
				finisce(g);
				Vita.scrive(p, ChatFormatting.GOLD, "giochi.nascondino.tana_libera", g.tane.size() - g.trovati);
			}
		}
	}

	private static void finisce(Giro g) {
		Giornate.libera(g.m, false);
	}

	static void clear() {
		IN_GIOCO.clear();
	}
}
