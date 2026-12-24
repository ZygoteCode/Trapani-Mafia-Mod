package it.trapanimafia.provincia.pompieri;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.TrapaniSounds;
import it.trapanimafia.core.provincia.Tempo;
import it.trapanimafia.personaggi.Accessorio;
import it.trapanimafia.personaggi.CitizenAccessories;
import it.trapanimafia.personaggi.PersonaggiFeature;
import it.trapanimafia.personaggi.fauna.AnimaleEntity;
import it.trapanimafia.personaggi.fauna.AnimaleEntity.Atto;
import it.trapanimafia.provincia.pompieri.Pompieri.Chiamata;
import it.trapanimafia.provincia.pompieri.Pompieri.Stato;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Abito;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.Paesani;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.geo.TrapaniGrid;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;

import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

/**
 * Somebody the wind has taken out to sea (phase 26 [VF-29]): on a pink flamingo, on an air bed, in a canoe with no paddle. The van of the divers comes to the shore, the dinghy goes into the water, and who has done the course of the
 * volunteers may take the wheel; the others come along. One goes near slowly, throws the ring, and brings them back, with what they were on in tow. Nobody stays out there: without a player the crew does it all. Server thread.
 */
final class InMare {
	private enum Fase {
		/** By the shore; on the way out; the ring is thrown; on the way back; ashore. */
		RIVA, ANDATA, LANCIO, RITORNO, SALVO
	}

	private static final SoundEvent FUORIBORDO = TrapaniSounds.register("fuoribordo");
	private static final String K = Pompieri.K + "mare.";
	/** How fast the crew goes, in blocks a tick; how near one throws the ring, how slowly; how near the shore one is back; the level of the sea. */
	private static final double VELOCE = 0.29, TIRO = 7, ADAGIO = 0.16, RIVA = 8, PELO = TrapaniGrid.SEA_SURFACE_Y + 0.9;
	/** The seconds nobody may be at the wheel before the crew takes it; the ticks the throw takes; the most it all takes, in seconds. */
	private static final int SENZA = 6, LANCIO = 50, TROPPO = 420;

	private final SoccorsoMare.Cosa cosa;
	private SoccorsoMare via;
	private boolean cercata, caricata;
	private Fase fase = Fase.RIVA;
	private GommoneEntity barca;
	private AnimaleEntity sopra;
	private UUID persona, timone;
	private double s, deriva;
	private long da;
	private int senza, durata;

	private InMare(long day, long seed) {
		cosa = SoccorsoMare.Cosa.di(Tempo.mese(day), seed);
	}

	static InMare di(Posto p, long clock) {
		return p.caso() == Caso.MARE ? new InMare(CityCalendar.day(clock), Posto.seme(p.x(), p.z())) : null;
	}

	static void register() {
		UseEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
			if (hand != InteractionHand.MAIN_HAND || !(player instanceof ServerPlayer p)) {
				return InteractionResult.PASS;
			}
			for (Chiamata c : Pompieri.ATTIVE) {
				if (c.mare != null && c.mare.tocca(p, entity, c)) {
					return InteractionResult.SUCCESS;
				}
			}
			return InteractionResult.PASS;
		});
	}

	// ------------------------------------------------------------------ the one that waits in the harbour

	/** The dinghy moored by the station of the harbour, while somebody is about. */
	private static GommoneEntity ormeggiato;
	private static double[] posto;
	private static boolean guardato;

	static void porto(ServerLevel city, long now) {
		Sedi.Sede s = Sedi.di("porto");
		if (now % 20 == 7) {
			boolean near = city.players().stream().anyMatch(p -> Math.hypot(p.getX() - s.x(), p.getZ() - s.z()) < 110) && city.getChunkSource().getChunkNow(s.x() >> 4, s.z() >> 4) != null;
			if (near && !guardato) {
				guardato = true;
				posto = SoccorsoMare.vicina(acqua(city), s.x(), s.z(), 70);
			}
			if (near && posto != null && (ormeggiato == null || ormeggiato.isRemoved()) && city.getChunkSource().getChunkNow(Mth.floor(posto[0]) >> 4, Mth.floor(posto[1]) >> 4) != null) {
				ormeggiato = GommoneEntity.TIPO.create(city, EntitySpawnReason.EVENT);
				if (ormeggiato != null) {
					ormeggiato.snapTo(posto[0], PELO - GommoneEntity.PESCAGGIO, posto[1], yaw(s.x() - posto[0], s.z() - posto[1]) + 90, 0);
					city.addFreshEntity(ormeggiato);
				}
			} else if (!near && ormeggiato != null) {
				ormeggiato.discard();
				ormeggiato = null;
			}
		}
		if (ormeggiato != null && !ormeggiato.isRemoved()) {
			ormeggiato.conduce(posto[0], PELO - GommoneEntity.PESCAGGIO + 0.03 * Math.sin(now * 0.08), posto[1], ormeggiato.getYRot(), 0);
		}
	}

	static void clear() {
		ormeggiato = null;
		posto = null;
		guardato = false;
	}

	// ------------------------------------------------------------------ the water, the people

	/** The sea as it is: water at its level, nothing over it. What is too far to be looked at is as the map has it. */
	private static SoccorsoMare.Acqua acqua(ServerLevel city) {
		BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
		return (x, z) -> {
			if (city.getChunkSource().getChunkNow(x >> 4, z >> 4) == null) {
				CityRepository.Loaded data = CityRepository.ready(x, z);
				return data != null && Posto.mareQui(data, x, z);
			}
			return city.getFluidState(at.set(x, TrapaniGrid.SEA_SURFACE_Y, z)).is(FluidTags.WATER) && city.getBlockState(at.set(x, TrapaniGrid.SEA_SURFACE_Y + 1, z)).isAir();
		};
	}

	private void prepara(ServerLevel city, Chiamata c) {
		cercata = true;
		Posto p = c.posto;
		via = SoccorsoMare.di(acqua(city), p.x(), p.z(), Posto.seme(p.x(), p.z()));
		if (via == null) {
			return;
		}
		for (Resident r : Paesani.neighbours(p.x(), p.z(), 2_500, r -> r.faction.isEmpty() && !r.profession().lawEnforcement() && r.identity().age() >= 19 && r.identity().age() <= 64 && ResidentsFeature.director().entityOf(r.id()) == null, 12)) {
			persona = r.id();
			break;
		}
	}

	private CittadinoEntity loro() {
		return persona == null ? null : ResidentsFeature.director().entityOf(persona);
	}

	/** Whether the clock of the crew stands still: this lasts as long as the sea is wide. */
	boolean piano(Chiamata c) {
		return c.lavoro.passo() == 1 && via != null && fase != Fase.SALVO;
	}

	/** Somebody comes along: at the wheel, if they have done the course and nobody else is; or else as a passenger. @return whether there is a boat to get on */
	boolean sale(ServerPlayer p, Chiamata c) {
		if (via == null || barca == null || c.lavoro.passo() != 1 || fase == Fase.SALVO) {
			return false;
		}
		if (p.getVehicle() == barca) {
			return true;
		}
		if (barca.distanceTo(p) > 18) {
			p.sendOverlayMessage(Component.translatable(K + "partito").withStyle(ChatFormatting.YELLOW));
			return true;
		}
		boolean wheel = Pompieri.volontario(p) && timone == null && barca.getPassengers().isEmpty();
		if (wheel) {
			timone = p.getUUID();
			senza = 0;
			barca.affida(true);
		}
		if (!p.startRiding(barca, true, true)) {
			if (wheel) {
				timone = null;
				barca.affida(false);
			}
			return true;
		}
		if (fase == Fase.RIVA) {
			fase = Fase.ANDATA;
			da = p.level().getGameTime();
		}
		c.lavoro.mani.merge(p.getUUID(), wheel ? 3 : 1, Integer::sum);
		p.sendSystemMessage(Component.translatable(K + (wheel ? "timone" : "passeggero")).withStyle(ChatFormatting.GREEN));
		return true;
	}

	/** A click on who is out there, or on what they are on. */
	private boolean tocca(ServerPlayer p, Entity e, Chiamata c) {
		if (barca == null || e != sopra && !e.getUUID().equals(persona) || p.getVehicle() != barca) {
			return e == barca || e == sopra; // nothing else is done with these
		}
		if (fase == Fase.ANDATA) {
			lancia(p, c);
		}
		return true;
	}

	private void lancia(ServerPlayer p, Chiamata c) {
		if (sopra == null || barca.distanceTo(sopra) > TIRO) {
			p.sendOverlayMessage(Component.translatable(K + "vicino").withStyle(ChatFormatting.YELLOW));
			return;
		}
		if (barca.getDeltaMovement().horizontalDistance() > ADAGIO && timone != null) {
			p.sendOverlayMessage(Component.translatable(K + "adagio").withStyle(ChatFormatting.YELLOW));
			return;
		}
		c.lavoro.mani.merge(p.getUUID(), 2, Integer::sum);
		tiro((ServerLevel) p.level());
	}

	/** The ring flies, with its line. */
	private void tiro(ServerLevel city) {
		fase = Fase.LANCIO;
		da = city.getGameTime();
		city.playSound(null, barca.blockPosition(), SoundEvents.FISHING_BOBBER_THROW, SoundSource.PLAYERS, 1f, 0.7f);
	}

	private void aBordo(ServerLevel city) {
		fase = Fase.RITORNO;
		da = city.getGameTime();
		CittadinoEntity e = loro();
		if (e != null) {
			e.stopRiding();
			e.startRiding(barca, true, true);
			CitizenAccessories.part(e, null, Accessorio.COPERTA_SPALLE, null, null, null);
		}
		city.playSound(null, barca.blockPosition(), SoundEvents.GENERIC_SPLASH, SoundSource.PLAYERS, 0.8f, 1f);
		for (Entity q : barca.getPassengers()) {
			if (q instanceof ServerPlayer p) {
				p.sendSystemMessage(Component.translatable(K + "preso." + cosa.name().toLowerCase(Locale.ROOT)).withStyle(ChatFormatting.GREEN));
			}
		}
	}

	/** Ashore, all of them. */
	private void aRiva(ServerLevel city, Chiamata c) {
		fase = Fase.SALVO;
		da = city.getGameTime();
		barca.affida(false);
		Posto p = c.posto;
		for (Entity q : List.copyOf(barca.getPassengers())) {
			q.stopRiding();
			int x = p.x() + p.wx() + (q instanceof ServerPlayer ? 0 : 2 * p.px()), z = p.z() + p.wz() + (q instanceof ServerPlayer ? 0 : 2 * p.pz());
			if (q instanceof ServerPlayer one) {
				one.teleportTo(city, x + 0.5, CityTerrain.standY(x, z), z + 0.5, Set.of(), one.getYRot(), one.getXRot(), true);
				one.sendSystemMessage(Component.translatable(K + "salvo").withStyle(ChatFormatting.GREEN));
			} else {
				q.snapTo(x + 0.5, CityTerrain.standY(x, z), z + 0.5, 0, 0);
			}
		}
		timone = null;
		c.lavoro.avanza(999);
	}

	// ------------------------------------------------------------------ second by second

	void secondo(ServerLevel city, Chiamata c, long now) {
		if (!cercata && city.players().stream().anyMatch(p -> c.far(p) < 150)) {
			prepara(city, c);
		}
		if (via == null) {
			return;
		}
		boolean at = c.stato == Stato.AL_LAVORO, over = c.stato == Stato.VIA;
		persona(city, c, now);
		if (!at || barca == null || c.lavoro.passo() != 1) {
			return;
		}
		durata++;
		if (fase == Fase.RIVA && durata > 8) { // nobody has come: they go
			fase = Fase.ANDATA;
			da = now;
		}
		ServerPlayer who = timone == null ? null : city.getServer().getPlayerList().getPlayer(timone);
		if (timone != null) {
			senza = who != null && who.getVehicle() == barca ? 0 : senza + 1;
			if (senza > SENZA || durata > TROPPO) {
				timone = null;
				barca.affida(false);
				s = via.presso(barca.getX(), barca.getZ());
				dice(Component.translatable(K + "ripreso").withStyle(ChatFormatting.YELLOW), false);
			}
		}
		if (over || who == null || timone == null) {
			return;
		}
		if (fase == Fase.ANDATA && sopra != null) {
			double far = barca.distanceTo(sopra);
			boolean fast = barca.getDeltaMovement().horizontalDistance() > ADAGIO;
			who.sendOverlayMessage((far > TIRO + 3 ? Component.translatable(K + "dove." + cosa.name().toLowerCase(Locale.ROOT), (int) far, verso(who, sopra.getX(), sopra.getZ()))
					: Component.translatable(K + (fast ? "adagio" : far > TIRO ? "vicino" : "tira"))).withStyle(far > TIRO + 3 ? ChatFormatting.AQUA : fast ? ChatFormatting.RED : ChatFormatting.GOLD));
		} else if (fase == Fase.RITORNO) {
			double[] home = via.varo();
			double far = Math.hypot(barca.getX() - home[0], barca.getZ() - home[1]);
			who.sendOverlayMessage(Component.translatable(K + "riva", (int) far, verso(who, home[0], home[1])).withStyle(ChatFormatting.AQUA));
		}
		if (c.far(barca) > 165) {
			who.sendOverlayMessage(Component.translatable(K + "lontano").withStyle(ChatFormatting.RED));
		}
	}

	private static Component verso(ServerPlayer p, double x, double z) {
		return Component.translatable(Pompieri.K + "verso." + Idranti.verso(x - p.getX(), z - p.getZ()));
	}

	private void dice(Component what, boolean overlay) {
		for (Entity q : barca.getPassengers()) {
			if (q instanceof ServerPlayer p) {
				if (overlay) {
					p.sendOverlayMessage(what);
				} else {
					p.sendSystemMessage(what);
				}
			}
		}
	}

	private void persona(ServerLevel city, Chiamata c, long now) {
		CittadinoEntity e = loro();
		if (e == null) {
			Resident r = persona == null || sopra == null || fase.ordinal() > Fase.ANDATA.ordinal() ? null : Paesani.get(persona) != null ? Paesani.get(persona) : ResidentsFeature.census() == null ? null : ResidentsFeature.census().get(persona);
			if (r != null && city.getNearestPlayer(sopra, 120) != null) {
				e = ResidentsFeature.director().carry(city, r, sopra, 400);
				caricata |= e != null;
			}
			if (e == null) {
				return;
			}
		}
		e.pinnedUntil = Math.max(e.pinnedUntil, now + 300);
		if (fase == Fase.SALVO || c.stato == Stato.VIA) {
			Posto p = c.posto;
			int x = p.x() + 3 * p.wx() + 2 * p.px(), z = p.z() + 3 * p.wz() + 2 * p.pz();
			boolean here = Math.hypot(e.getX() - x - 0.5, e.getZ() - z - 0.5) < 2;
			if (!here) {
				e.setTarget(x, z, e.activity(), 0);
			}
			CitizenAccessories.part(e, null, Accessorio.COPERTA_SPALLE, null, null, here ? Gesto.BRACCIA_CONSERTE : null);
			return;
		}
		if (fase == Fase.RITORNO || fase == Fase.LANCIO) {
			return;
		}
		CitizenAccessories.part(e, cosa == SoccorsoMare.Cosa.CANOA ? null : e.resident() != null && e.resident().identity().female() ? Abito.MARE_DONNA : Abito.MARE_UOMO, null, null, null, null);
		if (now / 20 % 4 == 0) {
			e.gesture(Gesto.SALUTA);
		}
	}

	// ------------------------------------------------------------------ tick by tick

	void tick(ServerLevel city, Chiamata c, long now) {
		if (via == null || c.stato == Stato.VIA && now - c.da > 500) {
			return;
		}
		boolean at = c.stato == Stato.AL_LAVORO;
		sopra(city, now);
		if (!at && barca == null) {
			return;
		}
		double[] home = via.varo();
		if (barca == null || barca.isRemoved()) {
			if (city.getChunkSource().getChunkNow(Mth.floor(home[0]) >> 4, Mth.floor(home[1]) >> 4) == null) {
				return;
			}
			barca = GommoneEntity.TIPO.create(city, EntitySpawnReason.EVENT);
			if (barca == null) {
				return;
			}
			double[] out = via.punto(6);
			barca.snapTo(home[0], PELO - GommoneEntity.PESCAGGIO, home[1], yaw(out[0] - home[0], out[1] - home[1]), 0);
			city.addFreshEntity(barca);
		}
		barca.resta();
		barca.lampi(at && fase != Fase.SALVO);
		double speed = Math.hypot(barca.getX() - barca.xo, barca.getZ() - barca.zo);
		if (now % 26 == 0 && at) {
			city.playSound(null, barca.blockPosition(), FUORIBORDO, SoundSource.NEUTRAL, speed > 0.05 ? 1.1f : 0.45f, (float) (0.8 + Math.min(0.5, speed * 1.3)));
		}
		if (fase == Fase.LANCIO) {
			lancio(city, now);
		}
		if (timone != null && barca.getControllingPassenger() != null) {
			if (fase == Fase.RITORNO && Math.hypot(barca.getX() - home[0], barca.getZ() - home[1]) < RIVA) {
				aRiva(city, c);
			}
			return;
		}
		// the crew at the wheel
		double way = 0;
		if (fase == Fase.ANDATA) {
			s = Math.min(via.lungo() - 3, s + VELOCE);
			way = 1;
			if (s >= via.lungo() - 3) {
				tiro(city);
			}
		} else if (fase == Fase.RITORNO) {
			s = Math.max(0, s - VELOCE);
			way = -1;
			if (s <= 0.5) {
				aRiva(city, c);
			}
		}
		double[] p = via.punto(s), next = via.punto(way == 0 ? Math.min(via.lungo(), s + 3) : s + way * 2);
		boolean still = way == 0 && fase != Fase.LANCIO;
		// where a player has left it, it comes back on its way a little at a time
		double k = Math.min(1, 0.6 / Math.max(0.6, Math.hypot(p[0] - barca.getX(), p[1] - barca.getZ())));
		barca.conduce(Mth.lerp(k, barca.getX(), p[0]), PELO - GommoneEntity.PESCAGGIO + 0.04 * Math.sin(now * 0.11), Mth.lerp(k, barca.getZ(), p[1]), still ? barca.getYRot() : yaw(next[0] - p[0], next[1] - p[1]), 6);
	}

	private static float yaw(double dx, double dz) {
		return (float) Math.toDegrees(Math.atan2(-dx, dz));
	}

	/** The ring in the air with its line, then it is pulled in. */
	private void lancio(ServerLevel city, long now) {
		int t = (int) (now - da);
		if (sopra != null && t < LANCIO && t % 2 == 0) {
			double k = Math.min(1, t / 16.0);
			for (int n = 0; n <= 8; n++) {
				double q = k * n / 8;
				city.sendParticles(new net.minecraft.core.particles.DustParticleOptions(0xE9DFC4, 0.35f), Mth.lerp(q, barca.getX(), sopra.getX()), PELO + 1.2 + Math.sin(q * Math.PI) * 1.4 - q * 0.9, Mth.lerp(q, barca.getZ(), sopra.getZ()), 1, 0, 0, 0, 0);
			}
			city.sendParticles(new net.minecraft.core.particles.DustParticleOptions(0xE8682A, 1.2f), Mth.lerp(k, barca.getX(), sopra.getX()), PELO + 1.2 + Math.sin(k * Math.PI) * 1.4 - k * 0.9, Mth.lerp(k, barca.getZ(), sopra.getZ()), 3, 0.12, 0.05, 0.12, 0);
		}
		if (t == 16 && sopra != null) {
			city.sendParticles(ParticleTypes.SPLASH, sopra.getX(), PELO, sopra.getZ(), 24, 0.6, 0.1, 0.6, 0.1);
		}
		if (t >= LANCIO) {
			aBordo(city);
		}
	}

	/** What they are on: adrift, then in tow, then by the shore. */
	private void sopra(ServerLevel city, long now) {
		double[] first = via.loro(), before = via.punto(via.lungo() - 6);
		double out = Math.max(1e-6, Math.hypot(first[0] - before[0], first[1] - before[1]));
		deriva = fase.ordinal() < Fase.LANCIO.ordinal() ? Math.min(9, deriva + 0.004) : deriva;
		double x = first[0] + (first[0] - before[0]) / out * deriva, z = first[1] + (first[1] - before[1]) / out * deriva;
		float way = sopra == null ? 0 : sopra.getYRot() + 0.12f, turn = 1;
		if (fase.ordinal() >= Fase.RITORNO.ordinal() && barca != null) { // in tow, behind
			double a = Math.toRadians(barca.getYRot()), tx = barca.getX() + Math.sin(a) * 4.6, tz = barca.getZ() - Math.cos(a) * 4.6;
			if (sopra != null) {
				double d = Math.hypot(tx - sopra.getX(), tz - sopra.getZ()), k = Math.min(1, Math.max(0.05, 0.4 / Math.max(0.4, d)));
				tx = Mth.lerp(k, sopra.getX(), tx);
				tz = Mth.lerp(k, sopra.getZ(), tz);
				way = d > 0.1 ? yaw(barca.getX() - sopra.getX(), barca.getZ() - sopra.getZ()) : sopra.getYRot();
			}
			x = tx;
			z = tz;
			turn = 5;
		}
		if (city.getChunkSource().getChunkNow(Mth.floor(x) >> 4, Mth.floor(z) >> 4) == null) {
			if (sopra != null) {
				sopra.discard();
				sopra = null;
			}
			return;
		}
		double y = PELO - 0.14 + 0.05 * Math.sin(now * 0.09);
		if (sopra == null || sopra.isRemoved()) {
			sopra = (cosa == SoccorsoMare.Cosa.FENICOTTERO ? PersonaggiFeature.FENICOTTERO_GONFIABILE : cosa == SoccorsoMare.Cosa.MATERASSINO ? PersonaggiFeature.MATERASSINO : PersonaggiFeature.CANOA).create(city, EntitySpawnReason.EVENT);
			if (sopra == null) {
				return;
			}
			sopra.look((int) (Math.abs(x * 7 + z * 3) % 2));
			sopra.snapTo(x, y, z, 0, 0);
			city.addFreshEntity(sopra);
		}
		sopra.keep(x, y, z, way, turn);
		sopra.act(fase == Fase.LANCIO ? Atto.BELA : Atto.RIPOSO);
	}

	void chiude(Chiamata c) {
		if (barca != null) {
			barca.ejectPassengers();
			barca.discard();
		}
		if (sopra != null) {
			sopra.ejectPassengers();
			sopra.discard();
		}
		CittadinoEntity e = caricata ? loro() : null;
		if (e != null) {
			e.pinnedUntil = Long.MIN_VALUE;
			CitizenAccessories.release(e);
			if (c.far(e) > 30) {
				e.discard(); // still out there when nobody was left to look
			}
		}
	}
}
