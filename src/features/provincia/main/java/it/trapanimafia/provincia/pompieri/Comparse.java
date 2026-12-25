package it.trapanimafia.provincia.pompieri;

import it.trapanimafia.civic.CivicFeature;
import it.trapanimafia.personaggi.CitizenAccessories;
import it.trapanimafia.realestate.InServizio;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.vehicles.VehicleEntity;
import it.trapanimafia.vehicles.VehicleType;
import it.trapanimafia.vehicles.VehiclesFeature;
import it.trapanimafia.world.CityTerrain;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntitySpawnReason;

import java.util.ArrayList;
import java.util.List;

/** What else one sees of a call (phase 26 [VF-20, VF-23, VF-24]): the smoke, the water, the sawdust, the cars, who has been got out of one of them. Server thread. */
final class Comparse {
	private final List<VehicleEntity> auto = new ArrayList<>();
	private boolean messe;

	/** Every second: {@code left} how much of the work is still to be done, 0 to 1. */
	void secondo(ServerLevel city, Pompieri.Chiamata c) {
		Posto p = c.posto;
		boolean there = c.stato == Pompieri.Stato.AL_LAVORO, over = c.stato == Pompieri.Stato.VIA;
		double left = over ? 0 : 1 - c.lavoro.parte(), x = p.x() + 0.5, z = p.z() + 0.5;
		switch (p.caso()) {
			case PENTOLA -> fumo(city, left > 0.35 ? ParticleTypes.LARGE_SMOKE : ParticleTypes.CLOUD, x + p.wx() * 0.75, CityTerrain.standY(p.x() + p.wx(), p.z() + p.wz()) + 4.4, z + p.wz() * 0.75, 14 * left,
					0.35 + 0.2 * Math.abs(p.wz()), 0.25, 0.35 + 0.2 * Math.abs(p.wx()), 0.012);
			case AUTO -> {
				mette(city, c, over);
				if (!auto.isEmpty() && left > 0.02) {
					VehicleEntity v = auto.getFirst();
					double yaw = Math.toRadians(v.getYRot()), fx = v.getX() - Math.sin(yaw) * 1.35, fz = v.getZ() + Math.cos(yaw) * 1.35, y = v.getY() + 1.0;
					fumo(city, there && left < 0.5 ? ParticleTypes.CLOUD : ParticleTypes.LARGE_SMOKE, fx, y, fz, 12 * left, 0.3, 0.1, 0.3, 0.015);
					if (!there || left > 0.6) {
						fumo(city, ParticleTypes.SMALL_FLAME, fx, y - 0.05, fz, 5, 0.25, 0.04, 0.25, 0.004);
					}
				}
			}
			case CANTINA -> {
				if (there && left > 0) {
					fumo(city, ParticleTypes.SPLASH, x + p.wx() * 3.4, CityTerrain.standY(p.x() + 3 * p.wx(), p.z() + 3 * p.wz()) + 0.1, z + p.wz() * 3.4, 26, 0.3, 0.05, 0.3, 0.1);
				}
			}
			case RAMO -> {
				if (there && left > 0.08) {
					sega(city, x, CityTerrain.standY(p.x(), p.z()), z);
				}
			}
			case ALBERO -> {
				if (there && c.lavoro.passo() == 1) {
					double k = (city.getGameTime() / 20 % 5) * 0.7 - 1.4;
					sega(city, x - p.wx() * k, CityTerrain.standY(p.x(), p.z()) + 0.4, z - p.wz() * k);
				}
			}
			case CASSONETTO -> {
				double y = CityTerrain.standY(p.x(), p.z()) + 1.05, mx = x + p.px() * 0.5, mz = z + p.pz() * 0.5;
				boolean burns = !over && (!there || c.lavoro.passo() == 0);
				if (left > 0.05) {
					fumo(city, there && left < 0.6 ? ParticleTypes.CLOUD : ParticleTypes.CAMPFIRE_COSY_SMOKE, mx, y + 0.2, mz, 5 * left + 1, 0.4, 0.1, 0.4, 0.02);
				}
				if (burns) {
					fumo(city, ParticleTypes.FLAME, mx, y, mz, 14 * left, 0.45, 0.08, 0.45, 0.01);
				}
			}
			case CORNICIONE -> {
				double y = CityTerrain.standY(p.x() + p.wx(), p.z() + p.wz()) + Math.min(p.cima(), 15) - 0.6;
				if (!over && (!there || c.lavoro.passo() < 2) && city.getGameTime() / 20 % 3 == 0) {
					fumo(city, ParticleTypes.WHITE_ASH, x + p.wx() * 0.8 + p.px() * 2, y, z + p.wz() * 0.8 + p.pz() * 2, 24, 0.5, 0.1, 0.5, 0.02);
				}
			}
			case CREPA -> {
				if (!over && (!there || c.lavoro.passo() < 2) && city.getGameTime() / 20 % 4 == 0) {
					fumo(city, ParticleTypes.WHITE_ASH, x + p.wx() * 0.7 + p.px() * 2.5, CityTerrain.standY(p.x() + p.wx(), p.z() + p.wz()) + 2.4, z + p.wz() * 0.7 + p.pz() * 2.5, 14, 0.4, 0.5, 0.4, 0.01);
				}
			}
			case INCIDENTE -> {
				mette(city, c, over);
				if (there && c.lavoro.passo() == 2 && auto.size() > 1) {
					VehicleEntity v = auto.get(1);
					fumo(city, ParticleTypes.CRIT, v.getX(), v.getY() + 0.9, v.getZ(), 6, 0.5, 0.2, 0.5, 0.05);
					if (city.getGameTime() / 20 % 3 == 0) {
						city.playSound(null, v.blockPosition(), Pompieri.CESOIA, SoundSource.NEUTRAL, 1f, 0.95f + city.getRandom().nextFloat() * 0.1f);
					}
				}
				if (there && c.lavoro.passo() == 3 || over) {
					fuori(city, c);
				}
			}
			case CHIUSA -> mette(city, c, over);
			case APPARTAMENTO -> casa(city, c, there, over);
			default -> {
			}
		}
	}

	/** A window with the smoke rolling out of it, the flames behind; the water of who stands in the basket of the ladder; the steam at the end. */
	private static void casa(ServerLevel city, Pompieri.Chiamata c, boolean there, boolean over) {
		Posto p = c.posto;
		int[] w = p.casa().finestra();
		double fire = c.casa.fuoco(c), thick = c.casa.fumo.massimo(), x = w[0] + 0.5 - p.wx() * 0.35, y = w[1] + 0.7, z = w[2] + 0.5 - p.wz() * 0.35, along = 0.3;
		if (thick > 0.06) {
			fumo(city, fire > 0.25 ? ParticleTypes.CAMPFIRE_SIGNAL_SMOKE : ParticleTypes.CLOUD, x, y, z, 1 + 4 * thick, along * Math.abs(p.wz()), 0.2, along * Math.abs(p.wx()), 0.018);
			fumo(city, ParticleTypes.LARGE_SMOKE, x, y, z, 16 * thick, along * Math.abs(p.wz()), 0.25, along * Math.abs(p.wx()), 0.03);
		}
		if (fire > 0.35) {
			fumo(city, ParticleTypes.FLAME, x, y - 0.3, z, 8 * fire, along * Math.abs(p.wz()), 0.15, along * Math.abs(p.wx()), 0.012);
		}
		double[] basket = Scena.mira(p);
		if (there && c.lavoro.passo() == 1 && fire > 0.02 && c.mezzi.scala()) {
			for (int k = 0; k < 6; k++) {
				double t = k / 6.0;
				fumo(city, ParticleTypes.SPLASH, basket[0] + (x - basket[0]) * t, basket[1] + 0.9 + (y - basket[1] - 0.9) * t, basket[2] + (z - basket[2]) * t, 6, 0.08, 0.06, 0.08, 0.04);
			}
		}
	}

	private static void fumo(ServerLevel city, ParticleOptions what, double x, double y, double z, double many, double dx, double dy, double dz, double speed) {
		if (many > 0) {
			city.sendParticles(what, x, y, z, (int) Math.ceil(many), dx, dy, dz, speed);
		}
	}

	private static void sega(ServerLevel city, double x, double y, double z) {
		fumo(city, ParticleTypes.WHITE_ASH, x, y + 0.6, z, 20, 0.6, 0.3, 0.6, 0.02);
		if (city.getGameTime() / 20 % 4 == 0) {
			city.playSound(null, BlockPos.containing(x, y, z), CivicFeature.MOTOSEGA, SoundSource.NEUTRAL, 0.9f, 0.95f + city.getRandom().nextFloat() * 0.1f);
		}
	}

	/** The cars of a call: one along the kerb with the pavement on its right; after a crash another before it, across the street, with somebody inside. */
	private void mette(ServerLevel city, Pompieri.Chiamata c, boolean over) {
		Posto p = c.posto;
		if (messe || over) {
			return;
		}
		messe = true;
		boolean crash = p.caso() == Caso.INCIDENTE;
		double yaw = Math.toDegrees(Math.atan2(-p.wz(), -p.wx())), x = p.x() + 0.5, z = p.z() + 0.5;
		una(city, x, z, (float) yaw, c.id, crash, false);
		if (crash) {
			una(city, x - p.px() * 3.7 - p.wx() * 1.0, z - p.pz() * 3.7 - p.wz() * 1.0, (float) yaw + 128, c.id + 1, true, true);
		}
	}

	private void una(ServerLevel city, double x, double z, float yaw, int colour, boolean crash, boolean somebody) {
		VehicleEntity v = VehiclesFeature.type(VehicleType.UTILITARIA).create(city, EntitySpawnReason.EVENT);
		if (v == null) {
			return;
		}
		v.snapTo(x, CityTerrain.surfaceY(city, x, z), z, yaw, 0f);
		v.setYBodyRot(yaw);
		v.setYHeadRot(yaw);
		v.setParked(true);
		v.setIncident(crash);
		v.setTraffic(somebody);
		v.setColor(Math.floorMod(colour, VehicleType.COLORS));
		if (city.addFreshEntity(v)) {
			auto.add(v);
		}
	}

	/** Out of the car, by the stretcher, on their own feet or nearly. */
	private void fuori(ServerLevel city, Pompieri.Chiamata c) {
		if (auto.size() > 1) {
			auto.get(1).setTraffic(false);
		}
		Posto p = c.posto;
		CittadinoEntity e = InServizio.tiene(city, c.key() + "/f", p.x() + p.wx() * 2 + p.px() * 3, p.z() + p.wz() * 2 + p.pz() * 3, null, null);
		if (e != null) {
			CitizenAccessories.part(e, null, null, null, null, Gesto.BRACCIA_CONSERTE);
		}
	}

	/** They are taken away: at once, or, when somebody has seen it through, as soon as nobody looks. */
	List<VehicleEntity> lascia(boolean seen) {
		if (!seen) {
			auto.forEach(VehicleEntity::discard);
			return List.of();
		}
		return List.copyOf(auto);
	}
}
