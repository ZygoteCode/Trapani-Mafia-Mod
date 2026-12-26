package it.trapanimafia.forze;

import it.trapanimafia.forze.Quesiti.Serie;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.vehicles.VehicleEntity;
import it.trapanimafia.vehicles.VehicleType;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.city.ZoneMilitari.Zona;
import it.trapanimafia.world.gen.monument.CampoManovra;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

/**
 * An hour with one's hands on a vehicle that has come back (phase 28 [FA-50]): one goes round it, looks at the oil, at a tyre, at the lamps, at the water, says whether each is as it should be, and what is not is put right: one pours, or
 * pumps, and lets go at the right moment. In a yard it stands before the shed, in the training ground over the pit. Server thread.
 */
final class Manutenzione extends Lavoro {
	/** Where one stands for each of the four, from the middle of the vehicle: ahead, to its right, in blocks. */
	static final double[][] DOVE = {{4.6, 1.9}, {2.7, -2.4}, {-5.0, 1.4}, {-1.4, 2.4}};
	/** How long it takes the mark to go from one end of the bar to the other while one pours. */
	static final int VERSA = 46;
	private static final double VICINO = 1.5;
	private static final int MASSIMO = 6_000;

	private final double[] posto;
	private final Fogli foglio;
	private VehicleEntity mezzo;
	private int fatte, punti, prima, chiesto = -1;
	/** Pouring: whether one has to, and since when the key is held. */
	private boolean versa, giu;
	private long tiene = Long.MIN_VALUE;

	Manutenzione(ServerPlayer who, Zona zone, long seed) {
		super(who, dove(zone)[0], dove(zone)[2], 40);
		posto = dove(zone);
		foglio = new Fogli(who, posto[0], posto[2], Serie.MANUTENZIONE, seed);
		if (who.level() instanceof ServerLevel city) {
			VehicleType kind = tipo(zone, seed);
			mezzo = Rimessa.mette(city, kind, (int) Math.floorMod(seed >> 3, 2L), posto);
			if (mezzo != null) {
				mezzo.setParked(true);
				city.addFreshEntity(mezzo);
			}
		}
		dice(who, ChatFormatting.GRAY, "manutenzione");
	}

	/** Where it stands: {x, y, z, yaw}. Pure. */
	static double[] dove(Zona zone) {
		if (Terrequiete.qui(zone)) {
			double u = (CampoManovra.FOSSA_U0 + CampoManovra.FOSSA_U1) / 2.0, v = 15.4;
			return new double[] {Terrequiete.x(u, v), Terrequiete.livello(), Terrequiete.z(u, v), Terrequiete.yaw(0, 1)};
		}
		double u = -15.6, v = 21;
		double x = zone.x(0, 0) + 0.5 + (zone.x(1, 0) - zone.x(0, 0)) * u + (zone.x(0, 1) - zone.x(0, 0)) * v, z = zone.z(0, 0) + 0.5 + (zone.z(1, 0) - zone.z(0, 0)) * u + (zone.z(0, 1) - zone.z(0, 0)) * v;
		return new double[] {x, CityTerrain.standY(zone.varco()[0], zone.varco()[1]), z, zone.yaw(0)};
	}

	static VehicleType tipo(Zona zone, long seed) {
		int turn = (int) Math.floorMod(seed, 3L);
		return Terrequiete.qui(zone) ? turn == 0 ? VehicleType.CINGOLATO : turn == 1 ? VehicleType.BLINDATO : VehicleType.CAMION_TELONATO : turn == 0 ? VehicleType.FUORISTRADA_TELONATO : VehicleType.CAMION_TELONATO;
	}

	/** The k-th place to stand, in the world: {x, z}. */
	double[] tappa(int k) {
		double a = Math.toRadians(posto[3]), fx = -Math.sin(a), fz = Math.cos(a);
		return new double[] {posto[0] + fx * DOVE[k][0] - fz * DOVE[k][1], posto[2] + fz * DOVE[k][0] + fx * DOVE[k][1]};
	}

	@Override
	Fogli fogli() {
		return chiesto == fatte && !versa && foglio.risposte() == fatte ? foglio : null;
	}

	@Override
	int punti() {
		return punti;
	}

	/** How it went, by the points: two for each right answer, up to two for each thing put right; {@code most} what there was to have. Pure. */
	static int voto(int points, int most) {
		return points * 100 >= most * 78 ? 2 : points * 100 >= most * 45 ? 1 : 0;
	}

	private int massimo = 2 * DOVE.length;

	@Override
	int tick(ServerLevel city, long now) {
		if (mezzo == null || mezzo.isRemoved() || lontano() || now - da > MASSIMO) {
			return -2;
		}
		if (fatte >= DOVE.length) {
			dice(chi, ChatFormatting.WHITE, "manutenzione.fine", punti, massimo);
			return voto(punti, massimo);
		}
		if (versa) {
			return pompa(city, now);
		}
		if (foglio.risposte() > fatte) { // answered: was it as it should be?
			int got = foglio.punti() - prima;
			prima = foglio.punti();
			punti += got;
			Pagine.chiudi(chi);
			chi.closeContainer();
			boolean good = Quesiti.di(Serie.MANUTENZIONE, foglio.seme(), fatte).vale()[0] > 0;
			if (good) {
				avanti(city);
			} else {
				versa = true;
				massimo += 2;
				tiene = Long.MIN_VALUE;
				dice(chi, ChatFormatting.GRAY, "manutenzione.rimedia." + fatte);
			}
			return -1;
		}
		double[] at = tappa(fatte);
		double off = Math.hypot(chi.getX() - at[0], chi.getZ() - at[1]);
		if (off > VICINO) {
			if (now % 5 == 0) {
				for (int k = 0; k < 4; k++) {
					city.sendParticles(chi, ParticleTypes.HAPPY_VILLAGER, true, false, at[0], posto[1] + 0.3 + k * 0.5, at[1], 1, 0.1, 0.05, 0.1, 0);
				}
				chi.sendOverlayMessage(Component.translatable(K + "manutenzione.vai", Component.translatable(K + "manutenzione.cosa." + fatte), fatte + 1, DOVE.length));
			}
			return -1;
		}
		boolean down = chi.isShiftKeyDown();
		if (chiesto != fatte || down && !giu) { // the sheet; again when one has put it away, by crouching
			chiesto = fatte;
			city.playSound(null, chi.blockPosition(), SoundEvents.IRON_TRAPDOOR_OPEN, SoundSource.PLAYERS, 0.5f, 1.2f);
			Pagine.mostra(chi, "quesito:");
		} else if (now % 40 == 0) {
			chi.sendOverlayMessage(Component.translatable(K + "manutenzione.foglio"));
		}
		giu = down;
		return -1;
	}

	/** One holds the key and lets it go when the mark is in the green. */
	private int pompa(ServerLevel city, long now) {
		boolean down = chi.isShiftKeyDown();
		if (tiene == Long.MIN_VALUE) {
			if (down) {
				tiene = now;
			}
			if (now % 10 == 0) {
				chi.sendOverlayMessage(Component.translatable(K + "manutenzione.tieni"));
			}
			return -1;
		}
		int at = livello(now - tiene);
		if (down && at < Barra.LARGA - 1) {
			chi.sendOverlayMessage(Barra.disegno(at));
			if (now % 6 == 0) {
				city.playSound(null, chi.blockPosition(), fatte == 1 ? SoundEvents.FIRE_EXTINGUISH : SoundEvents.BOTTLE_FILL, SoundSource.PLAYERS, fatte == 1 ? 0.15f : 0.4f, 0.8f + at * 0.03f);
			}
			return -1;
		}
		int got = Barra.voto(at);
		punti += got;
		dice(chi, got == 2 ? ChatFormatting.GREEN : got == 1 ? ChatFormatting.YELLOW : ChatFormatting.GRAY, "manutenzione.fatto." + got);
		versa = false;
		avanti(city);
		return -1;
	}

	/** Where the mark is after so many ticks of pouring: it only goes on. Pure. */
	static int livello(long ticks) {
		return (int) Math.min(Barra.LARGA - 1, ticks * (Barra.LARGA - 1) / VERSA);
	}

	private void avanti(ServerLevel city) {
		fatte++;
		city.playSound(null, chi.blockPosition(), SoundEvents.NOTE_BLOCK_HAT.value(), SoundSource.PLAYERS, 0.7f, 1f + fatte * 0.1f);
	}

	@Override
	void finisce(ServerLevel city) {
		if (mezzo != null) {
			mezzo.discard();
		}
	}
}
