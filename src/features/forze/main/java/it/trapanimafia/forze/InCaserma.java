package it.trapanimafia.forze;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.CityWeather;
import it.trapanimafia.forze.Orario.Squillo;
import it.trapanimafia.forze.Posti.Posto;
import it.trapanimafia.forze.Rumori.Rumore;
import it.trapanimafia.residents.model.Abito;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.model.Vestire;
import it.trapanimafia.residents.sim.Programme;
import it.trapanimafia.sanita.Custodi;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.city.ZoneMilitari;
import it.trapanimafia.world.city.ZoneMilitari.Contorno;
import it.trapanimafia.world.city.ZoneMilitari.Tipo;
import it.trapanimafia.world.city.ZoneMilitari.Zona;
import it.trapanimafia.world.gen.monument.ZonaMilitare;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The life of the yards (phase 28 [FA-3, FA-4, FA-6]): whoever serves is at the place {@link Posti} gives them while a player is near enough to see, and what the bugle and the shed have to say is sent to who passes by, as loud as the fence, the
 * distance and the wind leave it. Server thread.
 */
public final class InCaserma {
	/** How near one must be to see people in the yard. */
	private static final double VEDE = 74;
	/** Where nobody of the census serves, how many neighbours are asked. */
	private static final int VICINI = 6;

	private static double sentito = -1;
	private static final Map<String, Long> TURNI = new HashMap<>();

	private InCaserma() {
	}

	static void clear() {
		sentito = -1;
		TURNI.clear();
	}

	static void register() {
		Programme.register(InCaserma::duty);
	}

	/** Whoever serves is in the yard on a working day, also when nobody looks; in the square of the town for a ceremony; at home on the day the yard is open, if they have nothing to do there. */
	private static Programme.Duty duty(Resident r, long day, double hour) {
		Organico.Dove at = Organico.dove(r.id());
		if (at == null) {
			return null;
		}
		if (at.zona().id().equals(CasermeAperte.ZONA) && Sistema.CERIMONIE.acceso()) {
			if (Cerimonia.inPiazza(at.numero(), day, hour)) {
				return new Programme.Duty(Activity.WORK, Cerimonia.MEZZO[0], Cerimonia.MEZZO[1]);
			}
			if (Partenze.lontano(at.numero(), day, hour) || CasermeAperte.aperto(day, hour) && CasermeAperte.servizio(at.numero()) == null) {
				return new Programme.Duty(Activity.HOME, r.home().doorX(), r.home().doorZ());
			}
		}
		Posto p = dove(at.zona(), at.numero(), at.quanti(), day, hour);
		return p == null ? null : new Programme.Duty(Activity.WORK, at.zona().x(p.u(), p.v()), at.zona().z(p.u(), p.v()));
	}

	/** Where one of a zone is: the day of the open yard for who comes, on the days of the ceremonies some of them in the square of the town; null when they are not in. */
	static Posto dove(Zona z, int k, int n, long day, double hour) {
		if (z.id().equals(CasermeAperte.ZONA)) {
			if (Sistema.CERIMONIE.acceso() && (Cerimonia.inPiazza(k, day, hour) || Partenze.lontano(k, day, hour))) {
				return null;
			}
			if (CasermeAperte.aperto(day, hour)) {
				return CasermeAperte.servizio(k);
			}
		}
		return Posti.di(k, n, day, hour);
	}

	/** Every second: who is where. */
	static void gente(ServerLevel city, long day, double hour) {
		for (Zona z : ZoneMilitari.aperte()) {
			int mx = z.x(0, 28), mz = z.z(0, 28);
			if (z.tipo() == Tipo.ADDESTRAMENTO || city.players().stream().noneMatch(p -> Math.hypot(p.getX() - mx, p.getZ() - mz) < VEDE)) {
				continue;
			}
			List<Resident> all = Organico.di(z);
			boolean air = z.tipo() == Tipo.AEROPORTO, fez = z.tipo() == Tipo.REGGIMENTO, neighbours = all.isEmpty();
			int n = neighbours ? VICINI : all.size();
			double ground = CityTerrain.standY(z.varco()[0], z.varco()[1]);
			String guard = "sentinella/" + z.id();
			boolean oath = z.id().equals(CasermeAperte.ZONA) && Giuramento.inCorso(city);
			for (int k = 0; k < n; k++) {
				String key = "militare/" + z.id() + "/" + k;
				Resident r = neighbours ? null : all.get(k);
				// while somebody swears the ground is theirs: only who works under a roof goes on
				Posto p = r != null && r.id().equals(Custodi.chi(guard)) || oath && (k == 0 || k > 6) ? null : dove(z, k, n, day, hour);
				if (p == null) {
					if (Custodi.chi(key) != null) {
						Custodi.lascia(key);
					}
					continue;
				}
				int x = z.x(p.u(), p.v()), zz = z.z(p.u(), p.v());
				double y = ground + p.piano() * ZonaMilitare.PIANO;
				Abito dress = p.cosa() == Posti.Cosa.CUCINA ? Abito.CUOCO : air ? Abito.AVIERE : Abito.MIMETICA;
				if (r != null) {
					Custodi.tieni(city, key, r, x, y, zz, z.way(p.verso()), dress, Posti.testa(p, air, fez), null, Posti.gesto(p, day, hour));
				} else {
					Custodi.tiene(city, key, 9_000, q -> Custodi.ADULTI.test(q) && q.identity().age() <= 45, x, y, zz, z.way(p.verso()), dress, Posti.testa(p, air, fez), null, Posti.gesto(p, day, hour));
				}
			}
		}
	}

	/** Every half second: what one hears. */
	static void suoni(ServerLevel city, long day, double hour) {
		if (!Sistema.SUONI.acceso()) {
			return;
		}
		double now = day * 24 + hour, before = sentito;
		sentito = now;
		// a jump of the clock (a night slept through) sounds nothing
		Squillo call = before < 0 || now < before || now - before > 0.5 ? null : Math.floor(before / 24) == day ? Orario.fra(day, before - day * 24, hour) : null;
		long turn = city.getGameTime() / Rumori.OGNI;
		for (Zona z : ZoneMilitari.aperte()) {
			if (z.tipo() == Tipo.ADDESTRAMENTO) {
				continue;
			}
			Rumore noise = null;
			if (call == null && TURNI.getOrDefault(z.id(), -1L) != turn) {
				TURNI.put(z.id(), turn);
				noise = Rumori.di(z.id(), day, hour, turn);
			}
			if (call == null && noise == null) {
				continue;
			}
			for (ServerPlayer p : city.players()) {
				suona(city, z, p, call, noise, day);
			}
		}
	}

	private static void suona(ServerLevel city, Zona z, ServerPlayer p, Squillo call, Rumore noise, long day) {
		int mx = z.x(0, 20), mz = z.z(0, 20);
		double dx = p.getX() - mx, dz = p.getZ() - mz;
		if (Math.hypot(dx, dz) > 900) {
			return;
		}
		CityRepository.Loaded l = CityRepository.ready(p.getBlockX(), p.getBlockZ());
		double far = 999;
		for (Contorno c : l == null ? List.<Contorno>of() : ZoneMilitari.contorni(l.data())) {
			far = c.zona().equals(z) ? Math.min(far, Rumori.distanza(c.forma(), p.getX(), p.getZ())) : far;
		}
		double loud = Rumori.forza(far, dx, dz, CityWeather.of(day));
		if (loud < 0.03) {
			return;
		}
		// it comes from the yard; beyond some tens of blocks the ear only knows the side
		double len = Math.hypot(dx, dz), reach = Math.min(len, 40), x = p.getX() - (len < 1 ? 0 : dx / len * reach), zz = p.getZ() - (len < 1 ? 0 : dz / len * reach);
		SoundEvent what = call != null ? ForzeSuoni.di(call) : ForzeSuoni.di(noise);
		Holder<SoundEvent> held = BuiltInRegistries.SOUND_EVENT.wrapAsHolder(what);
		p.connection.send(new ClientboundSoundPacket(held, SoundSource.AMBIENT, x, p.getY() + 2, zz, (float) (loud * (call != null ? 1 : 0.7)), 1, city.getRandom().nextLong()));
	}
}
