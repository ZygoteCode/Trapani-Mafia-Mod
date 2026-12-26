package it.trapanimafia.forze;

import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.provincia.pompieri.Posto;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.Paesani;
import it.trapanimafia.sanita.Custodi;
import it.trapanimafia.usi.quartiere.Banco;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import it.trapanimafia.world.city.CityFeatures.Poi;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.guide.Luoghi;
import it.trapanimafia.world.live.Pieces;
import it.trapanimafia.world.live.SetUps;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.SplittableRandom;
import java.util.UUID;

/**
 * What one does in the streets for a project of the civil service (phase 28 [FA-28]): what lies along a path is picked up and its marks put back on their feet; books and boxes are taken to three doors, where somebody waits; an old person
 * is walked to a shop and back, at their pace; and one sits and listens to a story, to say it back afterwards. Server thread.
 */
abstract class Fuori extends Lavoro {
	Fuori(ServerPlayer who, double x, double z, double reach) {
		super(who, x, z, reach);
	}

	/** «North-east, 40 steps». */
	static Component verso(ServerPlayer p, double x, double z) {
		double dx = x - p.getX(), dz = z - p.getZ();
		return Component.translatable(K + "verso", Component.translatable("trapani_mafia.forze.quesito.verso." + QuesitiCivili.verso(dx, dz)), Math.round(Math.hypot(dx, dz)));
	}

	private static String mio(ServerPlayer p) {
		return p.getStringUUID().substring(0, 8);
	}

	// ------------------------------------------------------------------ along a path

	/** Things on the ground to be seen to one by one: each goes away, or becomes something else that stays until the evening. */
	static final class Raccolta extends Fuori {
		private final Map<String, int[]> restano = new LinkedHashMap<>();
		private final String cosa, dopo;
		private final int quanti;
		private final double hour;

		/** @param what what it is called in the messages; {@code far} how far from the middle they can be; {@code after} the piece each becomes, or null; {@code pieces} what they look like */
		Raccolta(ServerPlayer who, double x, double z, long seed, String what, int many, double far, double apart, String after, String... pieces) {
			super(who, x, z, far + 60);
			cosa = what;
			dopo = after;
			hour = it.trapanimafia.core.CityCalendar.hour(who.level().getServer().overworld().getOverworldClockTime());
			int k = 0;
			for (int[] at : posti(x, z, seed, many, far, apart)) {
				String id = "civile/" + what + "/" + mio(who) + "/" + k, piece = pieces[k % pieces.length];
				int turn = (int) Math.floorMod(seed + k * 3L, 4L);
				restano.put(id, at);
				SetUps.add(new SetUps.SetUp(id, at[0], at[1], 0, 24, () -> new Pieces().add(piece, at[0], CityTerrain.standY(at[0], at[1]), at[1], turn).blocks()));
				k++;
			}
			quanti = restano.size();
			dice(who, ChatFormatting.GRAY, what, quanti);
		}

		/** Where they are: on the open ground about a point, apart from one another. */
		static List<int[]> posti(double x, double z, long seed, int many, double far, double apart) {
			CityRepository.Loaded data = CityRepository.ready((int) Math.floor(x), (int) Math.floor(z));
			List<int[]> out = new ArrayList<>();
			SplittableRandom rng = new SplittableRandom(CityHash.mix(seed ^ 0x9A7AL));
			for (int k = 0; data != null && k < 900 && out.size() < many; k++) {
				double a = rng.nextDouble() * Math.PI * 2, r = 9 + (far - 9) * Math.sqrt(rng.nextDouble());
				int px = (int) Math.floor(x + Math.cos(a) * r), pz = (int) Math.floor(z + Math.sin(a) * r);
				if (Posto.siSta(data, px, pz) && out.stream().noneMatch(o -> Math.hypot(o[0] - px, o[1] - pz) < apart)) {
					out.add(new int[] {px, pz});
				}
			}
			return out;
		}

		boolean tocca(ServerLevel city, BlockPos pos) {
			for (Map.Entry<String, int[]> e : List.copyOf(restano.entrySet())) {
				BlockPos at = SetUps.posto(e.getKey());
				if (at != null && at.equals(pos)) {
					restano.remove(e.getKey());
					SetUps.toglie(e.getKey());
					if (dopo != null) {
						int[] c = e.getValue();
						SetUps.add(new SetUps.SetUp("civile/fatto/" + cosa + "/" + c[0] + "," + c[1], c[0], c[1], hour, 24, () -> new Pieces().add(dopo, c[0], CityTerrain.standY(c[0], c[1]), c[1], 0).blocks()));
					}
					city.playSound(null, pos, dopo != null ? SoundEvents.ITEM_FRAME_PLACE : Banco.SCOPA, SoundSource.PLAYERS, 0.8f, 1f);
					return true;
				}
			}
			return false;
		}

		@Override
		int tick(ServerLevel city, long now) {
			long gone = now - da;
			if (restano.isEmpty()) {
				return gone < 260L * quanti + 600 ? 2 : gone < 520L * quanti + 600 ? 1 : 0;
			}
			if (lontano() || gone > 9_600) {
				return -2;
			}
			if (now % 10 == 0) {
				int[] near = restano.values().stream().min(java.util.Comparator.comparingDouble(c -> Math.hypot(c[0] - chi.getX(), c[1] - chi.getZ()))).orElseThrow();
				chi.sendOverlayMessage(Component.translatable(K + "restano", restano.size(), verso(chi, near[0] + 0.5, near[1] + 0.5)));
				for (int[] c : restano.values()) {
					if (Math.hypot(c[0] - chi.getX(), c[1] - chi.getZ()) < 26) {
						city.sendParticles(chi, ParticleTypes.HAPPY_VILLAGER, false, false, c[0] + 0.5, CityTerrain.standY(c[0], c[1]) + 0.7, c[1] + 0.5, 1, 0.2, 0.15, 0.2, 0);
					}
				}
			}
			return -1;
		}

		@Override
		void finisce(ServerLevel city) {
			restano.keySet().forEach(SetUps::toglie);
		}
	}

	// ------------------------------------------------------------------ from door to door

	/** Three doors, and somebody at each who has asked for it. */
	static final class Consegne extends Fuori {
		record Porta(UUID chi, int x, int z, int outX, int outZ) {
			/** The way somebody who comes out looks. */
			int way() {
				return outX > x ? 1 : outX < x ? 3 : outZ > z ? 2 : 0;
			}
		}

		private final List<Porta> porte;
		private final String cosa;
		private final double lungo;
		private int fatte;
		private boolean detto;

		Consegne(ServerPlayer who, double x, double z, long seed, String what, java.util.function.Predicate<Resident> fit) {
			super(who, x, z, 420);
			cosa = what;
			porte = porte(x, z, seed, fit);
			double far = 0, px = x, pz = z;
			for (Porta p : porte) {
				far += Math.hypot(p.outX - px, p.outZ - pz);
				px = p.outX;
				pz = p.outZ;
			}
			lungo = far;
			dice(who, ChatFormatting.GRAY, what, porte.size());
			verso();
		}

		/** Three of the neighbourhood, not in the same house, the nearest to each other one after the other. */
		static List<Porta> porte(double x, double z, long seed, java.util.function.Predicate<Resident> fit) {
			CityRepository.Loaded data = CityRepository.ready((int) Math.floor(x), (int) Math.floor(z));
			List<Porta> out = new ArrayList<>();
			if (data == null) {
				return out;
			}
			List<Resident> about = new ArrayList<>(Paesani.neighbours(x, z, 230, r -> r.faction.isEmpty() && fit.test(r) && Math.hypot(r.home().doorX() - x, r.home().doorZ() - z) > 24, 60));
			about.sort(java.util.Comparator.comparingLong(r -> CityHash.mix(r.id().getLeastSignificantBits() ^ seed)));
			for (Resident r : about) {
				int dx = r.home().doorX(), dz = r.home().doorZ();
				int[] side = out.stream().anyMatch(p -> Math.hypot(p.x - dx, p.z - dz) < 12) ? null : CityTerrain.doorSide(data.data(), data.index(), dx, dz);
				if (side != null) {
					out.add(new Porta(r.id(), dx, dz, side[0], side[1]));
					if (out.size() == 3) {
						break;
					}
				}
			}
			out.sort(java.util.Comparator.comparingDouble(p -> Math.hypot(p.outX - x, p.outZ - z)));
			return out;
		}

		private void verso() {
			if (fatte < porte.size()) {
				Porta p = porte.get(fatte);
				Resident r = ResidentsFeature.resident(p.chi);
				Pagine.portami(chi, Component.literal(r == null ? "" : r.fullName()), p.outX, p.outZ);
			}
		}

		@Override
		int tick(ServerLevel city, long now) {
			long gone = now - da;
			if (fatte >= porte.size()) {
				return gone < lungo * 9 + 900 ? 2 : gone < lungo * 16 + 1_600 ? 1 : 0;
			}
			if (lontano() || gone > 12_000) {
				return -2;
			}
			Porta p = porte.get(fatte);
			Resident r = ResidentsFeature.resident(p.chi);
			if (r == null || !r.alive) {
				fatte++;
				verso();
				return -1;
			}
			double far = Math.hypot(chi.getX() - p.outX - 0.5, chi.getZ() - p.outZ - 0.5);
			if (now % 10 == 0) {
				chi.sendOverlayMessage(Component.translatable(K + "consegne", fatte, porte.size(), r.fullName(), verso(chi, p.outX + 0.5, p.outZ + 0.5)));
			}
			if (far < 30 && now % 20 == 0) {
				String key = "consegna/" + mio(chi) + "/" + fatte;
				int y = CityTerrain.standY(p.outX, p.outZ);
				CittadinoEntity e = Custodi.tieni(city, key, r, p.outX, y, p.outZ, p.way(), null, null, null, null);
				if (far < 3.2 && Math.abs(chi.getY() - y) < 3) {
					if (e != null) {
						e.face(chi, 100);
						Spoken.key("trapani_mafia.forze.civile." + cosa + ".grazie." + (int) Math.floorMod(CityHash.mix(r.id().getLeastSignificantBits()), 4L)).aloud(e, 90);
						r.relation(chi.getUUID()).changeAffinity(3);
						r.relation(chi.getUUID()).remember("servizio_civile");
						ResidentsFeature.markDirty();
					}
					city.playSound(null, chi.blockPosition(), SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.8f, 0.9f);
					fatte++;
					verso();
				} else if (e != null && !detto && far < 14) {
					detto = true;
					e.face(chi, 60);
				}
			}
			return -1;
		}

		@Override
		void finisce(ServerLevel city) {
			for (int k = fatte; k < porte.size(); k++) { // who has been served stays at the door a moment more
				Custodi.lascia("consegna/" + mio(chi) + "/" + k);
			}
		}
	}

	// ------------------------------------------------------------------ arm in arm

	/** To the shop and back with somebody who walks slowly: who goes ahead is called back. */
	static final class Accompagno extends Fuori {
		private static final double PIANO = 0.62, PERSO = 9.5;
		private final int casaX, casaZ;
		private final int[] bottega;
		private final Resident anziano;
		private CittadinoEntity lei;
		private int fase, richiami, frase;
		private long aspetta, parla;
		private boolean ferma;

		Accompagno(ServerPlayer who, int x, int z, long seed) {
			super(who, x, z, 260);
			casaX = x;
			casaZ = z;
			bottega = bottega(x, z);
			anziano = Paesani.neighbours(x, z, 500, r -> r.faction.isEmpty() && r.identity().age() >= 73 && ResidentsFeature.director().entityOf(r.id()) == null && Custodi.chiave(r.id()) == null, 24).stream()
					.min(java.util.Comparator.comparingLong(r -> CityHash.mix(r.id().getLeastSignificantBits() ^ seed))).orElse(null);
			if (anziano != null && bottega != null) {
				dice(who, ChatFormatting.GRAY, "spesa", anziano.fullName());
				Pagine.portami(who, Component.translatable(K + "spesa.bottega"), bottega[0], bottega[1]);
			}
		}

		/** The nearest shop of food that is a little walk away: where one stands before it. */
		static int[] bottega(int x, int z) {
			for (Poi p : Luoghi.vicini(x, z, 190, k -> k == PoiKind.GREENGROCER || k == PoiKind.BAKERY || k == PoiKind.BUTCHER || k == PoiKind.SUPERMARKET || k == PoiKind.CONVENIENCE || k == PoiKind.FISHMONGER)) {
				int[] at = Luoghi.davanti(p, x, z);
				if (Math.hypot(at[0] - x, at[1] - z) > 28) {
					return at;
				}
			}
			return null;
		}

		private void dice(String key, Object... args) {
			Spoken.key("trapani_mafia.forze.civile.spesa." + key, args).aloud(lei, 100);
		}

		@Override
		int tick(ServerLevel city, long now) {
			if (anziano == null || bottega == null) {
				return -2;
			}
			if (lei == null || lei.isRemoved()) {
				if (now - da > 60 && lei != null) {
					return -2; // they have been taken elsewhere: nobody is left in the street
				}
				lei = ResidentsFeature.director().materializeAt(city, anziano, new BlockPos(casaX, CityTerrain.standY(casaX, casaZ), casaZ), 1_200);
				if (lei == null) {
					return now - da > 100 ? -2 : -1;
				}
				lei.standUp();
				lei.face(chi, 60);
				dice("inizio");
				parla = now + 260;
				return -1;
			}
			double far = lei.distanceTo(chi);
			if (far > 70 || now - da > 12_000) {
				return -2;
			}
			if (now % 10 != 0) {
				return -1;
			}
			lei.pinnedUntil = Math.max(lei.pinnedUntil, now + 200);
			int[] to = fase < 2 ? bottega : new int[] {casaX, casaZ};
			double left = Math.hypot(lei.getX() - to[0], lei.getZ() - to[1]);
			chi.sendOverlayMessage(Component.translatable(K + (fase == 1 ? "spesa.aspetta" : ferma ? "spesa.ferma" : "spesa.vai"), verso(chi, to[0] + 0.5, to[1] + 0.5)).withStyle(ferma ? ChatFormatting.YELLOW : ChatFormatting.WHITE));
			if (fase == 1) {
				if (now >= aspetta) {
					fase = 2;
					dice("comprato." + (int) Math.floorMod(da, 3L));
					parla = now + 240;
					Pagine.portami(chi, Component.translatable(K + "spesa.banco"), casaX, casaZ);
				}
				return -1;
			}
			if (left < 5.5 && far < PERSO) {
				if (fase == 2) {
					dice("grazie." + (richiami == 0 ? 0 : 1));
					anziano.relation(chi.getUUID()).changeAffinity(5);
					anziano.relation(chi.getUUID()).remember("servizio_civile");
					ResidentsFeature.markDirty();
					return richiami <= 1 ? 2 : richiami <= 4 ? 1 : 0;
				}
				fase = 1;
				aspetta = now + 130;
				dice("arrivo");
				lei.getNavigation().stop();
				return -1;
			}
			if (far > PERSO) {
				if (!ferma) {
					ferma = true;
					richiami++;
					lei.getNavigation().stop();
					lei.follow(chi, PIANO, 0);
					lei.face(chi, 80);
					dice("piano." + (int) Math.floorMod(richiami, 3L));
				}
				return -1;
			}
			if (far < 5.5 || !ferma) {
				ferma = false;
				lei.follow(chi, PIANO, 40);
			}
			if (now >= parla && !ferma) {
				dice("parla." + (int) Math.floorMod(CityHash.mix(da) + frase++, 8L));
				parla = now + 320;
			}
			return -1;
		}

		@Override
		void finisce(ServerLevel city) {
			if (lei != null && !lei.isRemoved()) {
				lei.pinnedUntil = Long.MIN_VALUE;
			}
		}
	}

	// ------------------------------------------------------------------ a story

	/** Four sentences, one after the other, from who sits in the rocking chair; then what one remembers of them. */
	static final class Racconto extends Fuori {
		static final String DOVE = "civile/1/anziano";
		private static final int PAUSA = 105;
		private final int storia;
		private int frase;
		private long prossima;
		private Fogli dentro;

		Racconto(ServerPlayer who, double x, double z, long seed) {
			super(who, x, z, 26);
			storia = (int) Math.floorMod(seed, (long) QuesitiCivili.RACCONTI.length);
			prossima = da + 20;
			dice(who, ChatFormatting.GRAY, "racconto");
		}

		@Override
		Fogli fogli() {
			return dentro;
		}

		@Override
		int tick(ServerLevel city, long now) {
			if (dentro != null) {
				return dentro.tick(city, now);
			}
			if (lontano()) {
				return -2;
			}
			if (now < prossima) {
				return -1;
			}
			if (frase >= QuesitiCivili.FRASI) {
				dentro = new Fogli(chi, chi.getX(), chi.getZ(), Quesiti.Serie.RACCONTO, storia);
				Pagine.mostra(chi, "quesito:");
				return -1;
			}
			UUID who = Custodi.chi(DOVE);
			CittadinoEntity e = who == null ? null : ResidentsFeature.director().entityOf(who);
			Spoken said = Spoken.key("trapani_mafia.forze.civile.racconto." + storia + "." + frase);
			if (e != null) {
				e.face(chi, PAUSA);
				said.aloud(e, PAUSA - 10);
			}
			frase++;
			prossima = now + PAUSA;
			return -1;
		}

		@Override
		int punti() {
			return dentro == null ? 0 : dentro.punti();
		}
	}

	// ------------------------------------------------------------------ on watch

	/** From one height to the next with the pick-up: at each one stops, looks, and says what it is that goes up over there. */
	static class Vedette extends Fuori {
		private static final double SUL_POSTO = 16;
		private final List<int[]> punti;
		private final Fogli carta;
		private int fatti;
		private boolean aperta;

		Vedette(ServerPlayer who, double x, double z, long seed, List<int[]> points) {
			super(who, x, z, 12_000);
			punti = points;
			carta = new Fogli(who, x, z, Quesiti.Serie.VEDETTA, seed);
			dice(who, ChatFormatting.GRAY, "vedette", points.size());
			verso();
		}

		private void verso() {
			Pagine.portami(chi, Component.translatable(K + "vedette.punto", fatti + 1), punti.get(fatti)[0], punti.get(fatti)[1]);
		}

		@Override
		Fogli fogli() {
			return aperta && carta.risposte() == fatti ? carta : null;
		}

		@Override
		int tick(ServerLevel city, long now) {
			if (now - da > 30_000) {
				return -2;
			}
			if (carta.risposte() > fatti) { // said: on to the next
				aperta = false;
				Pagine.chiudi(chi);
				chi.closeContainer();
				city.playSound(null, chi.blockPosition(), SoundEvents.NOTE_BLOCK_BIT.value(), SoundSource.PLAYERS, 0.6f, 1.2f);
				if (++fatti >= punti.size()) {
					return Quesiti.voto(Quesiti.Serie.VEDETTA, carta.punti());
				}
				verso();
			}
			int[] to = punti.get(fatti);
			double far = Math.hypot(chi.getX() - to[0], chi.getZ() - to[1]);
			if (!aperta && far < SUL_POSTO && !(chi.getVehicle() instanceof it.trapanimafia.vehicles.VehicleEntity v && v.passo() > 0.05)) {
				aperta = true;
				Pagine.mostra(chi, "quesito:");
			} else if (aperta && far > SUL_POSTO * 2) {
				aperta = false;
			}
			if (now % 10 == 0) {
				chi.sendOverlayMessage(Component.translatable(K + "vedette.vai", fatti + 1, punti.size(), verso(chi, to[0], to[1])));
			}
			return -1;
		}
	}

	// ------------------------------------------------------------------ a cup of water

	/** Something to drink for some of those who sit and wait, one after the other. */
	static final class Acqua extends Fuori {
		private final List<String> assetati;
		private int fatti;
		private long prossimo;

		Acqua(ServerPlayer who, List<String> keys) {
			super(who, who.getX(), who.getZ(), 40);
			assetati = keys;
			dice(who, ChatFormatting.GRAY, "acqua", keys.size());
		}

		@Override
		int tick(ServerLevel city, long now) {
			if (fatti >= assetati.size()) {
				return 2;
			}
			if (lontano() || now - da > 4_800) {
				return -2;
			}
			UUID id = Custodi.chi(assetati.get(fatti));
			CittadinoEntity e = id == null ? null : ResidentsFeature.director().entityOf(id);
			if (e == null) { // they have got up for a moment
				if (now - da > 100) {
					fatti++;
				}
				return -1;
			}
			if (now % 5 == 0) {
				chi.sendOverlayMessage(Component.translatable(K + "acqua.a", fatti, assetati.size(), e.resident() == null ? "" : e.resident().fullName(), verso(chi, e.getX(), e.getZ())));
			}
			if (now >= prossimo && e.distanceTo(chi) < 2.6) {
				prossimo = now + 40;
				e.face(chi, 80);
				Spoken.key("trapani_mafia.forze.residuato.grazie." + (int) Math.floorMod(CityHash.mix(id.getLeastSignificantBits()), 6L)).aloud(e, 80);
				city.playSound(null, e.blockPosition(), SoundEvents.BOTTLE_FILL, SoundSource.PLAYERS, 0.6f, 1.1f);
				fatti++;
			}
			return -1;
		}
	}
}
