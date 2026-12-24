package it.trapanimafia.provincia.pompieri;

import it.trapanimafia.personaggi.PersonaggiFeature;
import it.trapanimafia.personaggi.fauna.AnimaleEntity;
import it.trapanimafia.personaggi.fauna.AnimaleEntity.Atto;
import it.trapanimafia.provincia.pompieri.Pompieri.Chiamata;
import it.trapanimafia.provincia.pompieri.Pompieri.Stato;
import it.trapanimafia.world.CityTerrain;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;

/**
 * The other animals the fire brigade is called for (phase 26 [VF-18]): where each is and what it does while the crew works, tick by tick: the dog that comes up out of the well, the horse that the crane lifts out of the mud, the hedgehog in
 * its net, the snake that goes into the basket, the gull that flies away, the bees that follow their queen. None of them is ever lost. The cat has its own ways ({@link Pompieri}). Server thread.
 */
final class Bestie {
	private Bestie() {
	}

	private static EntityType<AnimaleEntity> tipo(Caso c) {
		return switch (c) {
			case POZZO -> PersonaggiFeature.CANE;
			case CAVALLO -> PersonaggiFeature.CAVALLO;
			case RICCIO -> PersonaggiFeature.RICCIO;
			case BISCIA -> PersonaggiFeature.BISCIA;
			case GABBIANO -> PersonaggiFeature.GABBIANO_FERITO;
			default -> null;
		};
	}

	/** Which coat the animal of a call has. */
	static int manto(Caso c, int id) {
		return c == Caso.GATTO ? Scena.manto(id) : c == Caso.POZZO || c == Caso.CAVALLO ? Scena.manto(id) & 1 : 0;
	}

	/** The middle of the first thing of a call, the well or the mud: its cells are on this or that side of the point it was put at. */
	private static double[] centro(Chiamata c) {
		if (c.centro == null) {
			var cells = Scena.tutte(c.posto).getFirst().blocchi().keySet();
			c.centro = new double[] {cells.stream().mapToInt(BlockPos::getX).average().orElse(c.posto.x()) + 0.5, cells.stream().mapToInt(BlockPos::getZ).average().orElse(c.posto.z()) + 0.5};
		}
		return c.centro;
	}

	private static void verso(ServerLevel city, Chiamata c, long now, SoundEvent what, int every, float loud, float pitch) {
		if (now % every == Math.floorMod(c.id * 31, every)) {
			city.playSound(null, new BlockPos(c.posto.x(), CityTerrain.standY(c.posto.x(), c.posto.z()), c.posto.z()), what, SoundSource.NEUTRAL, loud, pitch + city.getRandom().nextFloat() * 0.1f);
		}
	}

	private static float yaw(double dx, double dz) {
		return (float) Math.toDegrees(Math.atan2(-dx, dz));
	}

	/** Every tick. */
	static void tick(ServerLevel city, Chiamata c, long now) {
		Caso what = c.posto.caso();
		if (what == Caso.SCIAME) {
			api(city, c, now);
			return;
		}
		EntityType<AnimaleEntity> kind = tipo(what);
		if (kind == null || c.stato == Stato.GUIDATA && !c.guardato) {
			return;
		}
		Posto p = c.posto;
		boolean at = c.stato == Stato.AL_LAVORO, over = c.stato == Stato.VIA;
		int step = at ? c.lavoro.passo() : over ? 9 : 0;
		double k = at ? c.lavoro.delPasso() : over ? 1 : 0, since = now - c.da;
		if (what == Caso.POZZO && (step < 1 || step == 1 && k < 0.62)) { // at the bottom: one only hears it
			verso(city, c, now, PersonaggiFeature.ABBAIO, step == 1 ? 60 : 110, 0.9f, 0.62f);
			return;
		}
		if (over && since > 400 && (what == Caso.GABBIANO || what == Caso.RICCIO || what == Caso.BISCIA)) {
			return; // it has gone its way
		}
		if (c.gatto == null || c.gatto.isRemoved()) {
			c.gatto = kind.create(city, EntitySpawnReason.EVENT);
			if (c.gatto == null) {
				return;
			}
			c.gatto.look(manto(what, c.id));
			c.gatto.snapTo(p.x() + 0.5, CityTerrain.standY(p.x(), p.z()), p.z() + 0.5, yaw(p.wx(), p.wz()), 0);
			city.addFreshEntity(c.gatto);
		}
		AnimaleEntity e = c.gatto;
		boolean inside = what == Caso.POZZO || what == Caso.CAVALLO || what == Caso.RICCIO;
		double x = inside ? centro(c)[0] : p.x() + 0.5, z = inside ? centro(c)[1] : p.z() + 0.5, up = 0;
		float way = yaw(p.wx(), p.wz()), turn = 8;
		Atto act = Atto.RIPOSO;
		switch (what) {
			case POZZO -> {
				if (step == 1) { // up with the rope, under the tripod
					up = Mth.lerp((k - 0.62) / 0.38, -1.6, 1.15);
					act = Atto.SDRAIATA;
				} else { // set down beside it, then all over everybody
					double go = Math.min(1, step == 2 ? k * 1.6 : 1);
					x += (p.wx() * 1.6 + p.px() * 2.2) * go;
					z += (p.wz() * 1.6 + p.pz() * 2.2) * go;
					up = 1.15 * (1 - go);
					act = go < 1 ? Atto.SDRAIATA : over ? now / 60 % 3 == 0 ? Atto.BELA : Atto.RIPOSO : Atto.SDRAIATA;
					if (over) {
						verso(city, c, now, PersonaggiFeature.ABBAIO, 90, 1f, 1.1f);
					}
				}
			}
			case CAVALLO -> {
				boolean mud = step < 1 || step == 1 && k < 0.45;
				if (mud) {
					up = -0.72 + 0.05 * Math.sin(now * 0.12);
					act = step == 0 && now / 80 % 3 == 0 ? Atto.BELA : Atto.RIPOSO;
					verso(city, c, now, SoundEvents.HORSE_AMBIENT, 170, 1f, 0.8f);
				} else if (step == 1) { // the crane takes it up, and over
					double lift = Math.min(1, (k - 0.45) / 0.3), over1 = Math.clamp((k - 0.72) / 0.28, 0, 1);
					up = -0.72 + 1.9 * lift - 1.18 * over1;
					x += (p.wx() * 2 + p.px() * 3.4) * over1;
					z += (p.wz() * 2 + p.pz() * 3.4) * over1;
					act = Atto.RIPOSO;
				} else {
					x += p.wx() * 2 + p.px() * 3.4;
					z += p.wz() * 2 + p.pz() * 3.4;
					act = over ? Atto.BRUCA : Atto.RIPOSO;
					if (step == 2 && now % 10 == 0) {
						city.sendParticles(ParticleTypes.SPLASH, x, CityTerrain.standY(Mth.floor(x), Mth.floor(z)) + 1.1, z, 18, 0.5, 0.5, 0.5, 0.05);
					}
				}
				way = yaw(p.px(), p.pz());
			}
			case RICCIO -> {
				if (step == 0) {
					act = k > 0.6 ? Atto.BRUCA : Atto.BELA;
				} else if (!over) {
					x += (p.wx() + 2 * p.px()) * Math.min(1, k * 1.5);
					z += (p.wz() + 2 * p.pz()) * Math.min(1, k * 1.5);
					up = 0.35 * Math.min(1, k * 1.5);
					act = Atto.SDRAIATA;
				} else { // back to its hedge, at its own pace
					double go = Math.min(9, since * 0.035);
					x += p.wx() + 2 * p.px() - p.wx() * go;
					z += p.wz() + 2 * p.pz() - p.wz() * go;
					way = yaw(-p.wx(), -p.wz());
				}
			}
			case BISCIA -> {
				double go = !at ? over ? 1 : 0 : Math.clamp((k - 0.7) / 0.3, 0, 1);
				x += p.wx() * (1.1 + 0.9 * go) + p.px() * go;
				z += p.wz() * (1.1 + 0.9 * go) + p.pz() * go;
				up = 0.3 * go;
				way = go > 0 ? yaw(p.wx() + p.px(), p.wz() + p.pz()) : yaw(p.px(), p.pz());
				act = go >= 1 ? Atto.SDRAIATA : now / 70 % 3 == 0 ? Atto.BRUCA : Atto.RIPOSO;
			}
			case GABBIANO -> {
				if (over) { // free: a hop, then away over the houses
					double t = Math.max(0, since - 30) / 20.0;
					x += p.wx() * -t * 2.6 + p.px() * t * 1.8;
					z += p.wz() * -t * 2.6 + p.pz() * t * 1.8;
					up = Math.min(26, t * t * 0.55 + t * 0.7);
					way = yaw(-p.wx() * 2.6 + p.px() * 1.8, -p.wz() * 2.6 + p.pz() * 1.8);
					act = since < 30 ? Atto.RIPOSO : Atto.BELA;
				} else {
					act = at && k > 0.55 ? Atto.SDRAIATA : now / 34 % 4 == 0 ? Atto.BELA : now / 34 % 4 == 2 ? Atto.BRUCA : Atto.RIPOSO;
					verso(city, c, now, PersonaggiFeature.VERSO_GABBIANO, 130, 0.9f, 1f);
				}
			}
			default -> {
			}
		}
		e.keep(x, CityTerrain.standY(Mth.floor(x), Mth.floor(z)) + up, z, way, turn);
		e.act(act);
	}

	/** The bees: a cloud round the swarm, then more and more of them round the hive. */
	private static void api(ServerLevel city, Chiamata c, long now) {
		if (now % 4 != 0 || c.stato == Stato.GUIDATA && !c.guardato) {
			return;
		}
		Posto p = c.posto;
		boolean over = c.stato == Stato.VIA;
		double in = over ? 1 : c.stato == Stato.AL_LAVORO ? c.lavoro.parte() : 0, x = p.x() + 0.5, z = p.z() + 0.5, y = CityTerrain.standY(p.x() + p.wx(), p.z() + p.wz());
		int many = over ? 2 : 9;
		city.sendParticles(new DustParticleOptions(0xE0A72E, 0.45f), Mth.lerp(in, x + p.wx(), x + 2 * p.wx()), y + Mth.lerp(in, p.alto() + 0.4, 1.0), Mth.lerp(in, z + p.wz(), z + 2 * p.wz()), many, 0.35, 0.3, 0.35, 0.05);
		city.sendParticles(new DustParticleOptions(0x2A241C, 0.4f), Mth.lerp(in, x + p.wx(), x + 2 * p.wx()), y + Mth.lerp(in, p.alto() + 0.4, 1.0), Mth.lerp(in, z + p.wz(), z + 2 * p.wz()), many / 2, 0.4, 0.35, 0.4, 0.05);
		verso(city, c, now, SoundEvents.BEE_LOOP, 64, over ? 0.3f : 0.8f, 1f);
	}
}
