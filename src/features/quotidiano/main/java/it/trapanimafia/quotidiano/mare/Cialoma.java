package it.trapanimafia.quotidiano.mare;

import it.trapanimafia.provincia.giornate.Giornate;
import it.trapanimafia.provincia.giornate.Momento;
import it.trapanimafia.quotidiano.QuotidianoSuoni;
import it.trapanimafia.quotidiano.ritmo.AlTempo;
import it.trapanimafia.quotidiano.ritmo.Ritmo;
import it.trapanimafia.residents.model.Gesto;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

/**
 * The song that gave the time to the nets (phase 32 [NC3-112]): an old man of the tuna works shows the children how one pulled. He gives the voice, the others answer, and at every answer all pull together; who is out of time lets the net slip
 * a little, and nobody loses. The net that comes up is empty: it is only shown. Then he tells how the work was, why it is over, what is left. The words and the tune are ours, written for this mod, and the sheet says so.
 */
public final class Cialoma {
	/** The verses, the beats of each, the ticks of a beat. */
	static final int STROFE = 9, TEMPI = 4, PASSO = 21;

	private Cialoma() {
	}

	public static void comincia(ServerPlayer p, Momento m) {
		ServerLevel city = (ServerLevel) p.level();
		Vec3 at = p.position();
		long from = city.getGameTime() + 50;
		int[] pulled = {0};
		AlTempo.comincia(p, m.chiave("nome"), Ritmo.giri(from, PASSO, STROFE, TEMPI, 6), Gesto.TIRA_RETE, at.x, at.y, at.z, 14, new AlTempo.Ascolto() {
			@Override
			public void suona(ServerPlayer who, int beat, boolean pull) {
				int verse = beat / TEMPI;
				if (beat % TEMPI == 0) {
					Giornate.dice(city, m, "canto." + verse, 60);
					voce(city, m, QuotidianoSuoni.CIALOMA_VOCE, 1 + 0.03f * (verse % 3 - 1));
				} else if (pull) {
					voce(city, m, QuotidianoSuoni.CIALOMA_CORO, 1 + 0.03f * (verse % 3 - 1));
				}
			}

			@Override
			public void mossa(ServerPlayer who, double how) {
				pulled[0] += how >= 0.45 ? 1 : 0;
			}

			@Override
			public void fine(ServerPlayer who, double how, boolean stayed) {
				if (stayed) { // whoever stays hears the rest, in time or not
					it.trapanimafia.quotidiano.Vita.scrive(who, net.minecraft.ChatFormatting.AQUA, "sport.cialoma.fine", pulled[0], STROFE);
					Giornate.narra(city, m);
				}
			}
		});
	}

	private static void voce(ServerLevel city, Momento m, SoundEvent what, float pitch) {
		city.playSound(null, m.posto().x() + 0.5, it.trapanimafia.world.CityTerrain.standY(m.posto().x(), m.posto().z()) + 1, m.posto().z() + 0.5, what, SoundSource.NEUTRAL, 1.6f, pitch);
	}
}
