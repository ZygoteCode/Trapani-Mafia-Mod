package it.trapanimafia.forze;

import it.trapanimafia.events.processioni.Percorso;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

/** The run of the trials (phase 28 [FA-19]): some four hundred metres along the seafront, one mark after the other, on one's own legs. The time counts, and nothing of it comes from a real table. Server thread, the way and the marks are pure. */
final class ProvaCorsa extends Lavoro {
	/** How far from one mark to the next, how near one has to pass, how fast nobody runs: in blocks a tick. */
	static final double OGNI = 40, VICINO = 9, ARRIVO = 6.5, TROPPO = 0.62;
	/** The pavement of the side of the sea: to the left of who runs. */
	static final double LATO = -6.6;
	private static final int CONTO = 70, MASSIMO = 5_000;

	private static CityRepository.Loaded di;
	private static Percorso via;

	private final Percorso strada;
	private int prossimo = 1;
	private double fatti;
	private net.minecraft.world.phys.Vec3 prima;
	private int decimi;

	ProvaCorsa(ServerPlayer who, Percorso way) {
		super(who, null);
		strada = way;
		dice(who, ChatFormatting.GRAY, "corsa", Math.round(way.length()));
	}

	/** The way of the run in the city as it is loaded, or null. */
	static synchronized Percorso via(CityRepository.Loaded city) {
		if (city != null && di != city) {
			di = city;
			via = Percorso.lungo(city, Ferma.regole().via());
		}
		return city == null ? null : via;
	}

	/** Where it begins: {x, z}. */
	static double[] partenza(Percorso way) {
		return way.point(1, LATO);
	}

	static int segni(Percorso way) {
		return (int) Math.ceil(way.length() / OGNI);
	}

	/** The k-th mark: the last is the end. */
	static double[] segno(Percorso way, int k) {
		return way.point(Math.min(way.length() - 1, k * OGNI), LATO);
	}

	@Override
	int tick(ServerLevel city, long now) {
		long gone = now - da;
		if (gone < CONTO) {
			double[] s = partenza(strada);
			if (Math.hypot(chi.getX() - s[0], chi.getZ() - s[1]) > 5) {
				dice(chi, ChatFormatting.YELLOW, "corsa.falsa");
				return -2;
			}
			if (gone % 20 == 0) {
				chi.sendOverlayMessage(Component.literal(String.valueOf(3 - gone / 20)).withStyle(ChatFormatting.WHITE));
				chi.level().playSound(null, chi.blockPosition(), SoundEvents.NOTE_BLOCK_HAT.value(), SoundSource.PLAYERS, 1f, 0.8f);
			}
			return -1;
		}
		if (gone == CONTO) {
			city.playSound(null, chi.blockPosition(), SoundEvents.NOTE_BLOCK_PLING.value(), SoundSource.PLAYERS, 1.4f, 1.4f);
			chi.sendOverlayMessage(Component.translatable(K + "corsa.via").withStyle(ChatFormatting.GREEN));
			prima = chi.position();
		}
		// on one's own legs
		double step = prima == null ? 0 : Math.hypot(chi.getX() - prima.x, chi.getZ() - prima.z);
		prima = chi.position();
		fatti = fatti * 0.95 + step * 0.05;
		if (chi.isPassenger() || chi.getAbilities().flying || chi.isFallFlying() || fatti > TROPPO) {
			dice(chi, ChatFormatting.YELLOW, "corsa.non_vale");
			return -2;
		}
		double[] s = segno(strada, prossimo);
		boolean last = prossimo >= segni(strada);
		double off = Math.hypot(chi.getX() - s[0], chi.getZ() - s[1]);
		if (off < (last ? ARRIVO : VICINO)) {
			if (last) {
				decimi = (int) ((gone - CONTO) / 2);
				dice(chi, ChatFormatting.WHITE, "corsa.fine", secondi(gone - CONTO));
				return Ferma.puntiCorsa(decimi) >= 8 ? 2 : Ferma.puntiCorsa(decimi) >= 4 ? 1 : 0;
			}
			prossimo++;
			city.playSound(null, chi.blockPosition(), SoundEvents.NOTE_BLOCK_HAT.value(), SoundSource.PLAYERS, 0.8f, 1.2f);
		}
		if (off > OGNI * 2.6 || gone > MASSIMO) {
			dice(chi, ChatFormatting.YELLOW, "corsa.persa");
			return -2;
		}
		if (now % 4 == 0) {
			double y = CityTerrain.standY(s[0], s[1]);
			for (int k = 0; k < 6; k++) {
				city.sendParticles(chi, ParticleTypes.HAPPY_VILLAGER, true, false, s[0], y + 0.4 + k * 0.5, s[1], 1, 0.12, 0.05, 0.12, 0);
			}
			chi.sendOverlayMessage(Component.translatable(K + "corsa.tempo", secondi(gone - CONTO), Math.round(Math.max(0, strada.length() - (prossimo - 1) * OGNI - Math.max(0, OGNI - off)))));
		}
		return -1;
	}

	@Override
	boolean lontano() {
		return false;
	}

	@Override
	int punti() {
		return Ferma.puntiCorsa(decimi);
	}
}
