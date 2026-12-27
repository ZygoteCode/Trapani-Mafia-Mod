package it.trapanimafia.armi;

import it.trapanimafia.armi.Associazioni.Quale;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.compra.Pagina;
import net.minecraft.ChatFormatting;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;

/**
 * Somebody goes out to count (phase 29 [AR-42]): three stops in the country, far enough one from the other; at each one stands still for a while, and whoever can be seen from there is written down, by species. Nothing is taken, nothing is
 * chased; a stop at which there is nobody counts too. Server thread.
 */
final class Censimento {
	private static final class Giro {
		final long giorno;
		final List<int[]> soste = new ArrayList<>();
		final Map<String, Integer> visti = new TreeMap<>();
		Vec3 prima;
		int fermo;
		boolean finito;

		Giro(long day) {
			giorno = day;
		}
	}

	private static final Map<UUID, Giro> GIRI = new HashMap<>();

	private Censimento() {
	}

	static void clear() {
		GIRI.clear();
	}

	private static int n(String what) {
		return Associazioni.parte("censimento").get(what).getAsInt();
	}

	static boolean inGiro(ServerPlayer p) {
		Giro g = GIRI.get(p.getUUID());
		return g != null && !g.finito;
	}

	/** Whether it is the open country: not a village, not among houses. */
	static boolean aperto(Zone.Dove here) {
		return here.che() != Zone.Che.ABITATO && here.che() != Zone.Che.CASE;
	}

	/** Whether a point is far enough from the stops there have been. Pure. */
	static boolean lontano(List<int[]> stops, double x, double z, double least) {
		return manca(stops, x, z, least) <= 0;
	}

	/** How many blocks are missing to the next stop. Pure. */
	static double manca(List<int[]> stops, double x, double z, double least) {
		return stops.stream().mapToDouble(s -> least - Math.hypot(s[0] - x, s[1] - z)).max().orElse(0);
	}

	static void comincia(ServerPlayer p, long day, double hour) {
		Socio s = Carte.socio(p);
		if (!s.di(Quale.ZAMPA, day) || s.giro() == day || !Associazioni.conta(hour) || !aperto(Caccia.dove(p))) {
			return;
		}
		GIRI.put(p.getUUID(), new Giro(day));
		Carte.salva(p, s.esce(day));
		Pagine.chiudi(p);
		p.closeContainer();
		p.sendSystemMessage(Associazioni.t("conta.come", n("soste"), n("lontane"), n("fermo")).copy().withStyle(ChatFormatting.AQUA));
	}

	static void basta(ServerPlayer p) {
		GIRI.remove(p.getUUID());
	}

	/** The sheet, once the three stops are done; null otherwise. */
	static Pagina foglio(ServerPlayer p) {
		Giro g = GIRI.get(p.getUUID());
		return g == null || !g.finito ? null : PaginaSedi.censimento(g.visti, g.soste);
	}

	static void consegna(ServerPlayer p) {
		Giro g = GIRI.get(p.getUUID());
		if (g == null || !g.finito) {
			return;
		}
		GIRI.remove(p.getUUID());
		Carte.salva(p, Carte.socio(p).conta(g.visti.size()));
		Sedi.stima(p, 1);
		p.level().playSound(null, p.blockPosition(), ArmiSuoni.FOGLIO, SoundSource.PLAYERS, 0.7f, 1);
		p.sendSystemMessage(Associazioni.t("conta.grazie", g.visti.size()).copy().withStyle(ChatFormatting.GREEN));
	}

	/** Every half second, for each player. */
	static void tick(ServerLevel city, ServerPlayer p, long day) {
		Giro g = GIRI.get(p.getUUID());
		if (g == null || g.finito) {
			return;
		}
		if (g.giorno != day) {
			GIRI.remove(p.getUUID());
			return;
		}
		Vec3 here = p.position();
		boolean still = g.prima != null && g.prima.distanceTo(here) < 0.12 && !p.isPassenger();
		g.prima = here;
		if (!aperto(Caccia.dove(p))) {
			p.sendOverlayMessage(Associazioni.t("conta.campagna").copy().withStyle(ChatFormatting.YELLOW));
			g.fermo = 0;
			return;
		}
		double more = manca(g.soste, p.getX(), p.getZ(), n("lontane"));
		if (more > 0) {
			g.fermo = 0;
			p.sendOverlayMessage(Associazioni.t("conta.cammina", g.soste.size() + 1, n("soste"), (int) Math.ceil(more)));
			return;
		}
		g.fermo = still ? g.fermo + 1 : 0;
		int left = n("fermo") - g.fermo / 2;
		p.sendOverlayMessage(g.fermo == 0 ? Associazioni.t("conta.ferma", g.soste.size() + 1, n("soste")) : Associazioni.t("conta.zitto", Math.max(0, left)));
		if (left > 0) {
			return;
		}
		g.fermo = 0;
		g.soste.add(new int[] {p.getBlockX(), p.getBlockZ()});
		int before = g.visti.values().stream().mapToInt(m -> m).sum();
		vede(city, p).forEach((id, many) -> g.visti.merge(id, many, Integer::sum));
		int now = g.visti.values().stream().mapToInt(m -> m).sum();
		p.level().playSound(null, p.blockPosition(), ArmiSuoni.FOGLIO, SoundSource.PLAYERS, 0.5f, 1.2f);
		p.sendSystemMessage(Associazioni.t(now > before ? "conta.scritti" : "conta.nessuno", g.soste.size(), now - before));
		if (g.soste.size() >= n("soste")) {
			g.finito = true;
			Pagine.mostra(p, "sede:");
		}
	}

	/** Who can be seen from where somebody stands, species by species: whoever is behind a hill or a wall is not there. */
	private static Map<String, Integer> vede(ServerLevel city, ServerPlayer p) {
		Map<String, Integer> out = new TreeMap<>();
		double far = n("vista");
		for (SelvaticoEntity e : city.getEntitiesOfClass(SelvaticoEntity.class, new AABB(p.blockPosition()).inflate(far), e -> !(e instanceof CaneEntity) && !Selvatici.giace(e))) {
			Vec3 at = e.getBoundingBox().getCenter();
			if (at.distanceTo(p.getEyePosition()) <= far && Sicura.siVede(city, p, p.getEyePosition(), at)) {
				out.merge(e.specie().id(), 1, Integer::sum);
			}
		}
		return out;
	}
}
