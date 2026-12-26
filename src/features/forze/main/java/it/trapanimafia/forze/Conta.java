package it.trapanimafia.forze;

import it.trapanimafia.forze.Quesiti.Serie;
import it.trapanimafia.realestate.Pagine;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

/** The round of the fields with a sheet in the hand (phase 28 [FA-48]): four places marked by a cone, and at each of them who has done it: the vehicles, some animal, or the years. Anybody may do it, in uniform or not. Server thread. */
final class Conta extends Lavoro {
	/** Where the cones are, outside the gate: right of it, inward. */
	static final int[][] DOVE = {{-22, -9}, {-30, -21}, {-19, -33}, {-3, -25}};
	private static final double VICINO = 2.2;
	private static final int MASSIMO = 5_000;

	private final Fogli foglio;
	private int chiesto = -1;
	private boolean giu;

	Conta(ServerPlayer who, long seed) {
		super(who, Terrequiete.x(-16, -20), Terrequiete.z(-16, -20), 70);
		foglio = new Fogli(who, Terrequiete.x(-16, -20), Terrequiete.z(-16, -20), Serie.DANNI, seed);
		dice(who, ChatFormatting.GRAY, "conta");
	}

	/** The k-th place in the world: {x, z}. */
	static double[] tappa(int k) {
		return new double[] {Terrequiete.x(DOVE[k][0], DOVE[k][1]), Terrequiete.z(DOVE[k][0], DOVE[k][1])};
	}

	@Override
	Fogli fogli() {
		return chiesto == foglio.risposte() ? foglio : null;
	}

	@Override
	int punti() {
		return foglio.punti();
	}

	@Override
	int tick(ServerLevel city, long now) {
		if (lontano() || now - da > MASSIMO) {
			return -2;
		}
		int done = foglio.risposte();
		if (done >= DOVE.length) {
			dice(chi, ChatFormatting.WHITE, "conta.fine", foglio.punti() / 2, DOVE.length);
			return Quesiti.voto(Serie.DANNI, foglio.punti());
		}
		if (chiesto >= 0 && chiesto < done) { // answered: the next one
			chiesto = -1;
			Pagine.chiudi(chi);
			chi.closeContainer();
			city.playSound(null, chi.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 0.8f, 1f);
		}
		double[] at = tappa(done);
		if (Math.hypot(chi.getX() - at[0], chi.getZ() - at[1]) > VICINO) {
			if (now % 6 == 0) {
				double y = it.trapanimafia.world.CityTerrain.standY((int) Math.floor(at[0]), (int) Math.floor(at[1]));
				for (int k = 0; k < 5; k++) {
					city.sendParticles(chi, ParticleTypes.HAPPY_VILLAGER, true, false, at[0], y + 1.2 + k * 0.6, at[1], 1, 0.1, 0.05, 0.1, 0);
				}
				chi.sendOverlayMessage(Component.translatable(K + "conta.vai", done + 1, DOVE.length));
			}
			return -1;
		}
		boolean down = chi.isShiftKeyDown();
		if (chiesto != done || down && !giu) {
			chiesto = done;
			Pagine.mostra(chi, "quesito:");
		} else if (now % 40 == 0) {
			chi.sendOverlayMessage(Component.translatable(K + "manutenzione.foglio"));
		}
		giu = down;
		return -1;
	}
}
