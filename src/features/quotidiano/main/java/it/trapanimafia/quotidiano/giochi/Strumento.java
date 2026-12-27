package it.trapanimafia.quotidiano.giochi;

import com.mojang.serialization.Codec;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.personaggi.Accessorio;
import it.trapanimafia.provincia.giornate.Giornate;
import it.trapanimafia.provincia.giornate.Momento;
import it.trapanimafia.quotidiano.Corpo;
import it.trapanimafia.quotidiano.QuotidianoSuoni;
import it.trapanimafia.quotidiano.Vita;
import it.trapanimafia.quotidiano.ritmo.AlTempo;
import it.trapanimafia.quotidiano.ritmo.Ritmo;
import it.trapanimafia.residents.model.Gesto;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;

/**
 * The drum of the band (phase 32 [AD-34]): in the room where they rehearse there is always a drum too many. One learns a march after the other, each with more strokes than the one before; who knows them all plays with the others at the concert.
 */
final class Strumento {
	/** The marches: on which of the eight half beats of a bar one strikes. */
	static final String[] MARCE = {"x...x...", "x...x.x.", "x.x.x.x.", "x..xx.x.", "x.xxx.xx"};
	static final int BATTUTE = 6, PASSO = 6;
	private static final AttachmentType<Integer> BRAVURA = AttachmentRegistry.create(TrapaniIds.id("bravura_tamburo"), b -> b.persistent(Codec.INT).copyOnDeath());

	private Strumento() {
	}

	static void init() {
		BRAVURA.identifier();
	}

	/** How many marches one knows. */
	static int bravura(ServerPlayer p) {
		return p.getAttachedOrElse(BRAVURA, 0);
	}

	/** The strokes of a march, bar after bar. Pure. */
	static boolean[] colpi(int march) {
		boolean[] out = new boolean[BATTUTE * 8];
		for (int k = 0; k < out.length; k++) {
			out[k] = MARCE[march].charAt(k % 8) == 'x';
		}
		return out;
	}

	static void comincia(ServerPlayer p, Momento m) {
		int known = bravura(p), march = Math.min(known, MARCE.length - 1);
		ServerLevel city = (ServerLevel) p.level();
		Corpo.presta(p, Accessorio.BACCHETTA.id());
		Vita.scrive(p, ChatFormatting.YELLOW, "giochi.tamburo.marcia." + march);
		AlTempo.comincia(p, m.chiave("nome"), new Ritmo(city.getGameTime() + 60, PASSO, colpi(march), 4), Gesto.TAMBURO, p.getX(), p.getY(), p.getZ(), 8, new AlTempo.Ascolto() {
			@Override
			public void suona(ServerPlayer who, int beat, boolean pull) {
				if (pull) { // the others play it: one hears where the strokes are
					city.playSound(null, who.blockPosition(), QuotidianoSuoni.TAMBURELLO, SoundSource.RECORDS, 0.5f, 0.9f);
				} else if (beat % 4 == 0) {
					city.playSound(null, who.blockPosition(), net.minecraft.sounds.SoundEvents.NOTE_BLOCK_HAT.value(), SoundSource.RECORDS, 0.3f, 1.4f);
				}
			}

			@Override
			public void mossa(ServerPlayer who, double how) {
				if (how > 0) {
					city.playSound(null, who.blockPosition(), QuotidianoSuoni.TAMBURELLO, SoundSource.PLAYERS, 1, 0.8f + (float) how * 0.25f);
				}
			}

			@Override
			public void fine(ServerPlayer who, double how, boolean stayed) {
				if (!stayed) {
					return;
				}
				boolean learnt = how >= 0.62;
				if (learnt && known < MARCE.length) {
					who.setAttached(BRAVURA, known + 1);
				}
				Vita.scrive(who, learnt ? ChatFormatting.GREEN : ChatFormatting.YELLOW, learnt ? known + 1 >= MARCE.length ? "giochi.tamburo.tutte" : "giochi.tamburo.imparata" : "giochi.tamburo.ancora", Math.round(how * 100), Math.min(MARCE.length, known + 1),
						MARCE.length);
				if (learnt) {
					Giornate.compiuta(who, m.id(), Vita.giorno(who));
				}
			}
		});
	}

	static Component grado(ServerPlayer p) {
		return Component.translatable("trapani_mafia.giochi.tamburo.grado", bravura(p), MARCE.length);
	}
}
