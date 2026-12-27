package it.trapanimafia.quotidiano.giochi;

import it.trapanimafia.provincia.giornate.Giornate;
import it.trapanimafia.provincia.giornate.Momento;
import it.trapanimafia.quotidiano.QuotidianoSuoni;
import it.trapanimafia.quotidiano.Vita;
import it.trapanimafia.quotidiano.ritmo.AlTempo;
import it.trapanimafia.quotidiano.ritmo.Ritmo;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Gesto;
import net.minecraft.ChatFormatting;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;

import java.util.List;

/** The waltz of the Fridays (phase 32 [AD-44]): one two three, and the step falls on the one. */
final class Ballo {
	/** Three beats to the bar, eleven ticks to the beat; the tune is {@code valzer}, as long as the bars. */
	static final int PASSO = 11, BATTUTE = 24;

	private Ballo() {
	}

	static void comincia(ServerPlayer p, Momento m) {
		ServerLevel city = (ServerLevel) p.level();
		boolean[] steps = new boolean[BATTUTE * 3];
		for (int k = 0; k < steps.length; k++) {
			steps[k] = k % 3 == 0;
		}
		int[] music = {0};
		AlTempo.comincia(p, m.chiave("nome"), new Ritmo(city.getGameTime() + 40, PASSO, steps, 5), Gesto.BALLA, p.getX(), p.getY(), p.getZ(), 9, new AlTempo.Ascolto() {
			@Override
			public void suona(ServerPlayer who, int beat, boolean pull) {
				if (beat == 0) {
					city.playSound(null, who.blockPosition(), QuotidianoSuoni.VALZER, SoundSource.RECORDS, 1.2f, 1);
				}
				if (pull) {
					music[0]++;
				}
			}

			@Override
			public void fine(ServerPlayer who, double how, boolean stayed) {
				if (!stayed) {
					return;
				}
				List<CittadinoEntity> here = Giornate.chi(city, m);
				if (!here.isEmpty()) {
					Vita.dice(here.get(music[0] % here.size()), "giochi.ballo." + (how > 0.75 ? "bene" : how > 0.4 ? "cosi" : "male"));
				}
				Vita.scrive(who, ChatFormatting.AQUA, "giochi.ballo.fine", Math.round(how * 100));
				if (how > 0.3) {
					Giornate.compiuta(who, m.id(), Vita.giorno(who));
				}
			}
		});
	}
}
