package it.trapanimafia.armi;

import it.trapanimafia.armi.VoloForestale.Visto;
import it.trapanimafia.core.Oggi;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.factions.FactionsFeature;
import it.trapanimafia.factions.Profile;
import it.trapanimafia.personaggi.Accessorio;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Abito;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.sanita.Custodi;
import it.trapanimafia.sanita.Giro;
import it.trapanimafia.sanita.Rotta;
import it.trapanimafia.sanita.VoloEntity;
import it.trapanimafia.usi.Usi;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.live.Pieces;
import it.trapanimafia.world.live.SetUps;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * What is seen from above (phase 29 [AR-44]): the helicopter of the foresters comes over whoever is out in the country, goes round something and goes away; then the 1515 says on which side. One walks there, tells them what it is and
 * two of them come to take it away; or it is a gentleman picking wild greens, who waves. Whoever has a gun out where they must not is seen too. Server thread.
 */
final class DallAlto {
	private static final String T = "trapani_mafia.armi.dallalto.";
	/** How far whoever is about is told; how near one must be to whatever it is to call from there; how far off the next helicopter would be. */
	private static final double SENTONO = 280, QUI = 40, ALTRO = 420;

	/** One that is up there now. */
	private static final class Volo {
		final Cosa cosa;
		final Giro via;
		final VoloEntity mezzo;
		boolean detto;

		Volo(Cosa what, Giro way, VoloEntity it) {
			cosa = what;
			via = way;
			mezzo = it;
		}
	}

	/** What it went round. */
	private static final class Cosa {
		final String id;
		final Visto visto;
		final long giorno;
		final int x, z;
		UUID segnalata;
		long arrivano = Long.MAX_VALUE;
		boolean detto, ringraziati;

		Cosa(String id, Visto what, long day, int x, int z) {
			this.id = id;
			visto = what;
			giorno = day;
			this.x = x;
			this.z = z;
		}
	}

	private static final List<Volo> VOLI = new ArrayList<>();
	private static final Map<String, Cosa> COSE = new LinkedHashMap<>();
	private static final Map<UUID, String> DAVANTI = new HashMap<>();
	private static final Oggi FATTO = new Oggi("armi_dallalto");

	private DallAlto() {
	}

	static void clear() {
		VOLI.clear();
		COSE.clear();
		DAVANTI.clear();
	}

	static void register() {
		Custodi.veduta("dallalto", 86, 40);
		Usi.on((p, city, pos, state) -> {
			for (Cosa c : COSE.values()) {
				BlockPos at = SetUps.dove(c.id);
				if (at != null && at.distManhattan(pos) <= 6) {
					DAVANTI.put(p.getUUID(), c.id);
					Pagine.mostra(p, "guardia:dallalto");
					return true;
				}
			}
			return false;
		}, "rete_frodo", "capanno_frodo", "tracce_frodo");
	}

	/** What one has in front of one's eyes; null when there is nothing any more. */
	static Pagina pagina(ServerPlayer p) {
		Cosa c = COSE.get(DAVANTI.get(p.getUUID()));
		return c == null ? null : PaginaGuardia.dallalto(c.visto, c.segnalata != null, Carte.vigile(p).decreto() >= 0);
	}

	static void tasto(ServerPlayer p, String action) {
		Cosa c = COSE.get(DAVANTI.get(p.getUUID()));
		if (c != null && action.equals("segnala")) {
			chiama(p, c);
			Pagine.mostra(p, "guardia:dallalto");
		}
	}

	private static void chiama(ServerPlayer p, Cosa c) {
		if (c.segnalata == null) {
			c.segnalata = p.getUUID();
			c.arrivano = p.level().getGameTime() + VoloForestale.n("arrivano") + p.getRandom().nextInt(300);
		}
	}

	/** Somebody calls the 1515 standing by it. @return whether there is anything to come for */
	static boolean segnala(ServerPlayer p) {
		for (Cosa c : COSE.values()) {
			if (c.visto.pezzo != null && Math.hypot(p.getX() - c.x, p.getZ() - c.z) < QUI) {
				chiama(p, c);
				return true;
			}
		}
		return false;
	}

	/** What the app says of the last one, from where somebody is: what it is, which side, how far; null when there is nothing one could go and see. */
	static Component resta(ServerPlayer p) {
		return COSE.values().stream().filter(c -> c.detto && c.visto != Visto.NIENTE && !c.ringraziati && Math.hypot(p.getX() - c.x, p.getZ() - c.z) < ALTRO).findFirst().map(c -> dove("resta." + c.visto.id(), p, c)).orElse(null);
	}

	private static Component dove(String key, ServerPlayer p, Cosa c) {
		double dx = c.x - p.getX(), dz = c.z - p.getZ();
		return Component.translatable(T + key, Component.translatable(T + "verso." + VoloForestale.verso(dx, dz)), VoloForestale.passi(Math.hypot(dx, dz)));
	}

	// ------------------------------------------------------------------ up there

	/** Open country the map and the world are in memory of, level for as wide as the thing is. */
	private static boolean buona(ServerLevel city, int x, int z) {
		if (CityRepository.ready(x, z) == null || city.getChunkSource().getChunkNow(x >> 4, z >> 4) == null) {
			return false;
		}
		int y = CityTerrain.standY(x, z);
		for (int k = -1; k <= 1; k++) {
			if (CityTerrain.standY(x + k, z) != y || CityTerrain.standY(x, z + k) != y) {
				return false;
			}
		}
		if (Habitat.di(x, z) == null) {
			return false;
		}
		Zone.Dove what = Zone.di(x, z); // the slowest to say, last
		return Censimento.aperto(what) && what.che() != Zone.Che.ACQUA;
	}

	/** Its way over somebody and round a point, as long as the world goes on, over whatever stands under it; null when there is not enough of it. */
	private static Giro via(ServerLevel city, ServerPlayer p, int[] to, int hand, long now) {
		double r = VoloForestale.d("raggio"), turns = VoloForestale.d("giri");
		double behind = 0, after = 0;
		for (double far = 200; far >= 40 && (behind == 0 || after == 0); far -= 10) { // from as far as the world goes on by itself
			Giro way = Giro.sopra(p.getX(), p.getZ(), to[0], to[1], p.getY() + 40, r, hand, far, far, turns, now);
			behind = behind == 0 && gira(city, way.at(0)) ? far : behind;
			after = after == 0 && gira(city, way.at(way.lungo())) ? far : after;
		}
		if (behind == 0 || after == 0) {
			return null;
		}
		Giro flat = Giro.sopra(p.getX(), p.getZ(), to[0], to[1], 0, r, hand, behind, after, turns, now);
		double ground = p.getY();
		for (int t = 0; t <= flat.lungo(); t += 6) {
			Rotta.Punto at = flat.at(t);
			int x = (int) Math.floor(at.x()), z = (int) Math.floor(at.z());
			ground = Math.max(ground, city.getChunkSource().getChunkNow(x >> 4, z >> 4) == null ? ground : city.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z));
		}
		return Giro.sopra(p.getX(), p.getZ(), to[0], to[1], ground + VoloForestale.d("quota"), r, hand, behind, after, turns, now);
	}

	private static boolean gira(ServerLevel city, Rotta.Punto at) {
		return city.isPositionEntityTicking(BlockPos.containing(at.x(), at.y(), at.z()));
	}

	private static void parte(ServerLevel city, ServerPlayer p, long now, long day, double hour) {
		long seed = CityHash.mix(p.getUUID().getLeastSignificantBits() ^ day * 0x9E3779B9L ^ now);
		int[] to = VoloForestale.posto(seed, p.getX(), p.getZ(), (x, z) -> buona(city, x, z));
		Giro way = to == null ? null : via(city, p, to, (seed & 1) == 0 ? 1 : -1, now + 5);
		VoloEntity it = way == null ? null : VoloEntity.ELICOTTERO.create(city, EntitySpawnReason.EVENT);
		if (it == null) {
			return; // another time, from another place
		}
		Rotta.Punto from = way.at(0);
		it.snapTo(from.x(), from.y(), from.z(), from.yaw(), 0);
		if (!city.addFreshEntity(it.livrea(VoloEntity.FORESTALE))) {
			return;
		}
		it.segue(way);
		Cosa c = new Cosa("dallalto/" + day + "/" + to[0] + "_" + to[1], VoloForestale.visto(seed), day, to[0], to[1]);
		COSE.put(c.id, c);
		if (c.visto.pezzo != null) {
			SetUps.add(cosa(c.id, c.visto, c.x, c.z, (int) Math.floorMod(seed >>> 8, 4L), Math.max(0, hour - 0.1)));
		}
		VOLI.add(new Volo(c, way, it));
		FATTO.put(p.getUUID(), day);
	}

	/** The thing it has seen, with its middle at a point: a wide piece runs from its first cell to the right of who looks at it from behind. */
	static SetUps.SetUp cosa(String id, Visto what, int x, int z, int way, double from) {
		Direction side = Pieces.way(way).getClockWise();
		int out = what.largo() / 2;
		return new SetUps.SetUp(id, x, z, from, VoloForestale.d("resta"), () -> new Pieces().add(what.pezzo, x - side.getStepX() * out, CityTerrain.standY(x, z), z - side.getStepZ() * out, way).blocks()).vicino(4);
	}

	/** A tick of one that is up there. @return whether it is still there */
	private static boolean vola(ServerLevel city, Volo v, long now) {
		long gone = now - v.via.parte();
		if (v.mezzo.isRemoved() || gone > v.via.lungo()) {
			v.mezzo.discard();
			racconta(city, v); // it has gone where nobody looks: what it has seen it has seen
			return false;
		}
		v.mezzo.resta();
		if (now % 20 < 10) { // the birds know before anybody
			Selvatici.rumore(city, v.mezzo.getX(), v.mezzo.getZ(), 40);
		}
		if (gone >= v.via.visto()) {
			racconta(city, v);
		}
		return true;
	}

	private static void racconta(ServerLevel city, Volo v) {
		if (v.detto) {
			return;
		}
		v.detto = v.cosa.detto = true;
		for (ServerPlayer p : city.players()) {
			if (Math.hypot(p.getX() - v.cosa.x, p.getZ() - v.cosa.z) < SENTONO) {
				FATTO.put(p.getUUID(), v.cosa.giorno);
				dice(p, v.cosa);
			}
		}
	}

	private static void dice(ServerPlayer p, Cosa c) {
		long day = Carte.giorno(p);
		boolean out = Controllo.addosso(p).stream().anyMatch(g -> !g.custodia());
		Set<String> wrong = p.isCreative() || Squadra.inCorso(p) ? Set.of() : VoloForestale.male(Caccia.dove(p).che(), Calendario.giornata(day, Caccia.sospesa.test(day)), out);
		Component from = Component.translatable(Vigilanza.T + "1515");
		if (!wrong.isEmpty() && Vigilanza.chiamate(p, wrong)) {
			PhoneService.notify(p, from, "caccia", Component.translatable(T + "tu"));
			return;
		}
		PhoneService.notify(p, from, "caccia", c.visto == Visto.NIENTE ? Component.translatable(T + "visto.niente", Vigilanza.luogo(p)) : dove("visto." + c.visto.id(), p, c));
		if (c.visto.pezzo != null && Carte.vigile(p).decreto() >= 0) {
			p.sendSystemMessage(Component.translatable(T + "volontario").withStyle(net.minecraft.ChatFormatting.AQUA));
		}
	}

	// ------------------------------------------------------------------ on the ground

	/** The gentleman with his basket; the two who come to take the thing away. @return whether there is still something to look after */
	private static boolean cura(ServerLevel city, Cosa c, long now, long day, double hour) {
		boolean over = day != c.giorno || hour > VoloForestale.d("resta") || c.arrivano != Long.MAX_VALUE && now > c.arrivano + VoloForestale.n("fermi");
		double near = city.players().stream().mapToDouble(p -> Math.hypot(p.getX() - c.x, p.getZ() - c.z)).min().orElse(Double.MAX_VALUE);
		if (over) {
			SetUps.toglie(c.id);
			for (String who : List.of("/verdura", "/0", "/1")) {
				Custodi.lascia(c.id + who);
			}
			return false;
		}
		if (now >= c.arrivano && !c.ringraziati) {
			c.ringraziati = true;
			grazie(city, c);
		}
		if (near > 96) {
			return true;
		}
		if (c.visto == Visto.VERDURA) {
			CittadinoEntity e = Custodi.tiene(city, c.id + "/verdura", 9_000, Altri.anni(52, 78), c.x, CityTerrain.standY(c.x, c.z), c.z, 2, Abito.CONTADINO, Accessorio.CAPPELLO_PAGLIA, Accessorio.PANARU, null);
			Volo v = VOLI.stream().filter(o -> o.cosa == c).findFirst().orElse(null);
			if (e != null && v != null && now % 40 < 10) {
				e.face(v.mezzo, 40);
				e.gesture(Gesto.SALUTA);
			} else if (e != null && v == null && near < 9 && !c.ringraziati) {
				c.ringraziati = true;
				Spoken.key(T + "verdura." + Math.floorMod(c.x * 31 + c.z, 3)).aloud(e, 110);
			}
			return true;
		}
		if (c.visto.pezzo == null || now < c.arrivano) {
			return true;
		}
		BlockPos at = SetUps.dove(c.id);
		int x = at == null ? c.x : at.getX(), z = at == null ? c.z : at.getZ();
		for (int k = 0; k < 2; k++) {
			Custodi.tiene(city, c.id + "/" + k, 14_000, Altri.anni(28, 58), x - 1 + 2 * k, CityTerrain.standY(x - 1 + 2 * k, z + 2), z + 2, 2, Abito.FORESTALE, null, k == 0 ? Accessorio.TACCUINO : null, k == 0 ? Gesto.SCRIVE : null);
		}
		return true;
	}

	/** They are there: whoever has called is told what has become of it. */
	private static void grazie(ServerLevel city, Cosa c) {
		ServerPlayer p = c.segnalata == null ? null : city.getServer().getPlayerList().getPlayer(c.segnalata);
		if (p != null) {
			Carte.salva(p, Carte.vigile(p).segnala());
			FactionsFeature.setProfile(p, FactionsFeature.profile(p).withReputation(Profile.CITY, 2));
			PhoneService.notify(p, Component.translatable(Vigilanza.T + "1515"), "caccia", Component.translatable(T + "fatto." + c.visto.id(), Vigilanza.luogo(p)));
		}
	}

	/** Every half second. */
	static void tick(ServerLevel city, long now, long day, double hour) {
		if (!Parte.CACCIA.acceso()) {
			VOLI.forEach(v -> v.mezzo.discard());
			COSE.keySet().forEach(SetUps::toglie);
			clear();
			return;
		}
		VOLI.removeIf(v -> !vola(city, v, now));
		COSE.values().removeIf(c -> !cura(city, c, now, day, hour));
		if (!VoloForestale.vola(day) || hour < VoloForestale.ora(day) || hour > VoloForestale.d("alle") + 0.7) {
			return;
		}
		for (ServerPlayer p : city.players()) {
			if (FATTO.getOrDefault(p.getUUID(), -1L) == day || p.isSpectator() || p.getRandom().nextInt(12) != 0 || !city.canSeeSky(p.blockPosition()) || !Censimento.aperto(Caccia.dove(p)) || Caccia.dove(p).che() == Zone.Che.ACQUA) {
				continue;
			}
			if (VOLI.stream().noneMatch(v -> Math.hypot(p.getX() - v.cosa.x, p.getZ() - v.cosa.z) < ALTRO)) {
				parte(city, p, now, day, hour);
				return; // one in a tick
			}
		}
	}
}
