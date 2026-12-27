package it.trapanimafia.silvestro;

import it.trapanimafia.core.SanSilvestro;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.provincia.Piazze;
import it.trapanimafia.silvestro.Catalogo.Prodotto;
import it.trapanimafia.silvestro.Ordinanza.Regola;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.city.CityFeatures.Building;
import it.trapanimafia.world.city.CityFeatures.Lot;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.SplittableRandom;

/**
 * What the rest of the town lets off (phase 31 [CB-18, CB-19]): round whoever plays, from the doors of the houses that are really there, as much as {@link Curva} says for that moment and that place. Each screen draws them by itself; here it is
 * only decided what, where and when. Server thread.
 */
final class Cielo {
	/** How near and how far from somebody. */
	private static final int VICINO = 14, LONTANO = 170;

	private Cielo() {
	}

	/** Every second of the night. */
	static void tick(ServerLevel city, long day, double hour) {
		double h = SanSilvestro.daMezzanotte(day, hour);
		if (Curva.parte(h) <= 0) {
			return;
		}
		boolean quiet = Esposti.tranquilla();
		List<ServerPlayer> done = new ArrayList<>();
		for (ServerPlayer p : city.players()) {
			if (done.stream().anyMatch(q -> q.distanceToSqr(p) < 120 * 120)) {
				continue; // two who are together have the same sky
			}
			done.add(p);
			intorno(city, p, day, h, quiet);
		}
	}

	private static void intorno(ServerLevel city, ServerPlayer p, long day, double h, boolean quiet) {
		int px = p.getBlockX(), pz = p.getBlockZ();
		CityRepository.Loaded l = CityRepository.ready(px, pz);
		if (l == null) {
			return;
		}
		Comuni.Profilo town = Comuni.at(px, pz);
		String name = town == null ? "trapani" : town.id();
		int[] middle = Piazze.centro(name), near = l.index().buildings(px - 120, pz - 120, px + 120, pz + 120), all = l.index().buildings(px - LONTANO, pz - LONTANO, px + LONTANO, pz + LONTANO);
		double far = middle == null ? 1_000 : Math.hypot(px - middle[0], pz - middle[1]);
		Regola rule = Ordinanza.regola(name, day);
		SplittableRandom r = new SplittableRandom(city.getGameTime() * 31 + p.getId());
		int many = all.length == 0 ? 0 : Curva.quanti(Curva.alSecondo(h, Curva.zona(far, near.length), rule, quiet), r);
		List<Messaggi.Lancio> out = new ArrayList<>();
		for (int k = 0; k < many && out.size() < 12; k++) {
			Vec3 at = porta(l, all[r.nextInt(all.length)], r);
			if (at == null || Math.hypot(at.x - p.getX(), at.z - p.getZ()) < VICINO) {
				continue;
			}
			boolean hush = quiet || Comitato.quieto(at.x, at.z, day); // a quarter that has given its word
			if (hush && !quiet && r.nextInt(3) > 0) {
				continue;
			}
			Prodotto what = Curva.cosa(r, hush && rule == Regola.NESSUNA ? Regola.SCOPPI : rule, hush, near.length > 90);
			if (what.vietato() && Luogo.di(at.x, at.z, true) != Luogo.Che.LIBERO) {
				continue; // not by a church, not by a hospital, nobody
			}
			out.add(new Messaggi.Lancio(Catalogo.tutti().indexOf(what), r.nextInt(1 << 24), at.x, at.y, at.z, r.nextInt(20)));
			if (what.botto() > 1) {
				Botti.scoppia(city, at, what.botto(), null);
			}
		}
		if (!out.isEmpty()) {
			Messaggi.Parte m = new Messaggi.Parte(out);
			for (ServerPlayer q : city.players()) {
				if (q.distanceToSqr(p) < 120 * 120 && ServerPlayNetworking.canSend(q, Messaggi.Parte.TYPE)) {
					ServerPlayNetworking.send(q, m);
				}
			}
		}
	}

	/** Two steps out of one of the doors of a house; null where it has none on the street. */
	private static Vec3 porta(CityRepository.Loaded l, int b, SplittableRandom r) {
		Building house = l.data().buildings().get(b);
		if (house.lots().isEmpty()) {
			return null;
		}
		Lot lot = house.lots().get(r.nextInt(house.lots().size()));
		int[] out = lot.doorX() == Integer.MIN_VALUE ? null : CityTerrain.doorSide(l.data(), l.index(), lot.doorX(), lot.doorZ());
		if (out == null) {
			return null;
		}
		int x = out[0] + Integer.signum(out[0] - lot.doorX()), z = out[1] + Integer.signum(out[1] - lot.doorZ());
		return new Vec3(x + 0.5, CityTerrain.standY(x, z), z + 0.5);
	}
}
