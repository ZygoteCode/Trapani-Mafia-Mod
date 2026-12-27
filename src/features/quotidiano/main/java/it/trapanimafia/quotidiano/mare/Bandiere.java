package it.trapanimafia.quotidiano.mare;

import it.trapanimafia.core.DailyEvents;
import it.trapanimafia.quotidiano.QuotidianoSuoni;
import it.trapanimafia.quotidiano.Vita;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.live.Lidi;
import net.minecraft.ChatFormatting;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The flags of the beaches, for who is in the water (phase 32 [AD-21]): with the red one nobody goes in, and whoever does hears a whistle, then another, and at the third a wave decides for them; with the yellow one stays where one can stand. The flag
 * itself is that of {@link Lidi#bandiera}. Nobody drowns. Server thread.
 */
final class Bandiere {
	/** From how far a beach is somebody's business; how far out one may go with the yellow flag. */
	private static final double SPIAGGIA = 130, VICINO = 26;
	private static final int OGNI = 20 * 14;

	private static final class Richiamo {
		int volte;
		long quando = -10_000;
	}

	private static final Map<UUID, Richiamo> RICHIAMI = new HashMap<>();

	private Bandiere() {
	}

	static void clear() {
		RICHIAMI.clear();
	}

	static void secondo(ServerLevel city, long day, double hour) {
		if (!DailyEvents.bathing(day) || hour < 9 || hour >= 19) {
			return;
		}
		Lidi.Bandiera flag = Lidi.bandiera(day);
		if (flag == Lidi.Bandiera.VERDE) {
			return;
		}
		long now = city.getGameTime();
		for (ServerPlayer p : city.players()) {
			if (!p.isInWater() || p.isPassenger() || p.isCreative() || p.isSpectator()) {
				continue;
			}
			CityRepository.Loaded l = CityRepository.ready(p.getBlockX(), p.getBlockZ());
			List<Lidi.Stretch> all = l == null || CityTerrain.land(l.data(), p.getBlockX(), p.getBlockZ()) ? null : Lidi.note(p.getBlockX(), p.getBlockZ());
			Lidi.Stretch s = all == null ? null : all.stream().filter(o -> Math.hypot(o.x - p.getX(), o.z - p.getZ()) < SPIAGGIA).min(Comparator.comparingDouble(o -> Math.hypot(o.x - p.getX(), o.z - p.getZ()))).orElse(null);
			if (s == null) {
				continue;
			}
			double out = Math.hypot(s.x - p.getX(), s.z - p.getZ());
			if (flag == Lidi.Bandiera.GIALLA && out < VICINO) {
				continue;
			}
			Richiamo r = RICHIAMI.computeIfAbsent(p.getUUID(), k -> new Richiamo());
			if (now - r.quando < OGNI) {
				continue;
			}
			if (now - r.quando > 20 * 180) {
				r.volte = 0; // another swim, another story
			}
			r.quando = now;
			r.volte++;
			city.playSound(null, s.x, CityTerrain.standY(s.x, s.z) + 1.5, s.z, QuotidianoSuoni.FISCHIO, SoundSource.NEUTRAL, 3, 0.95f + 0.05f * r.volte);
			boolean red = flag == Lidi.Bandiera.ROSSA;
			Vita.scrive(p, red ? ChatFormatting.RED : ChatFormatting.YELLOW, "bandiere." + (red ? "rossa." : "gialla.") + Math.min(3, r.volte));
			if (red && r.volte >= 3) { // the sea, that has its own opinion
				Vec3 back = new Vec3(s.x - p.getX(), 0, s.z - p.getZ()).normalize().scale(1.1);
				p.push(back.x, 0.35, back.z);
				p.syncVelocity = true;
			}
		}
	}
}
