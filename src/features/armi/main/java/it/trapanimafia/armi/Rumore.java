package it.trapanimafia.armi;

import it.trapanimafia.armi.Catalogo.Arma;
import it.trapanimafia.armi.Catalogo.Famiglia;
import it.trapanimafia.armi.ChiPuoPortare.Luogo;
import it.trapanimafia.core.TrapaniConfig;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

import java.util.function.Predicate;

/**
 * Who hears a shot, and how (phase 29 [AR-6]): near, a thud; from some way off, or with something over the ears, only what is deep of it, from the side it comes from. The range is under the ground: outside one hears almost nothing.
 */
final class Rumore {
	/** Up to where one hears it as it is, and up to where one hears it at all, in blocks: the thing for paper, the one for the country. */
	static final double VICINO_TIRO = 44, VICINO_CACCIA = 72, LONTANO_TIRO = 90, LONTANO_CACCIA = 420, DA_SOTTO_TERRA = 40;
	/** From how far away the far one seems to come. */
	private static final double DA = 26;

	/** Whether somebody has something over their ears. */
	static Predicate<ServerPlayer> cuffie = p -> false;

	/** What somebody hears: which sound, how loud. */
	record Sentito(int quale, double forte) {
	}

	private Rumore() {
	}

	/**
	 * What is heard so far away. Pure.
	 *
	 * @param country  the thing with two barrels
	 * @param buried   whether it is let go under the ground, and whoever listens is not there
	 * @param muffled  something over the ears
	 * @return null when nothing is
	 */
	static Sentito sente(boolean country, boolean buried, boolean muffled, double far) {
		double near = country ? VICINO_CACCIA : VICINO_TIRO, end = buried ? DA_SOTTO_TERRA : country ? LONTANO_CACCIA : LONTANO_TIRO;
		if (far > end) {
			return null;
		}
		if (buried) {
			return new Sentito(2, 0.22 * (1 - far / end));
		}
		if (far > near) {
			return new Sentito(2, 0.75 * Math.pow(1 - (far - near) / (end - near), 1.3));
		}
		return muffled ? new Sentito(2, 0.5) : new Sentito(country ? 1 : 0, 1 - 0.45 * far / near);
	}

	/** One goes off at a point; {@code where} says whether that is under the ground. */
	static void sparo(ServerLevel city, Vec3 by, Arma a, Luogo where) {
		double loud = TrapaniConfig.get().weapons.soundPercent / 100.0;
		if (loud <= 0) {
			return;
		}
		for (ServerPlayer p : city.players()) {
			double dx = p.getX() - by.x, dy = p.getEyeY() - by.y, dz = p.getZ() - by.z, far = Math.sqrt(dx * dx + dy * dy + dz * dz);
			boolean buried = where == Luogo.POLIGONO && Luoghi.di(p).luogo() != Luogo.POLIGONO;
			Sentito s = sente(a.famiglia() == Famiglia.CACCIA, buried, cuffie.test(p), far);
			if (s == null || !ServerPlayNetworking.canSend(p, Messaggi.Sente.TYPE)) {
				continue;
			}
			double reach = s.quale == 2 && far > DA ? DA / far : 1;
			ServerPlayNetworking.send(p, new Messaggi.Sente(s.quale, p.getX() - dx * reach, p.getEyeY() - dy * reach, p.getZ() - dz * reach, (float) (s.forte * loud)));
		}
	}
}
