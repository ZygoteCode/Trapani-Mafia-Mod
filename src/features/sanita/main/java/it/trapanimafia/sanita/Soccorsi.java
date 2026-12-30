package it.trapanimafia.sanita;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.ModLang;
import it.trapanimafia.core.Scelte;
import it.trapanimafia.personaggi.CitizenAccessories;
import it.trapanimafia.provincia.pompieri.Posto;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.sanita.CentraleOperativa.Assegnazione;
import it.trapanimafia.vehicles.VehicleEntity;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * The rescues that are going on (phase 27 [OS-3, OS-5, OS-28]): who lies on the ground, who has called for them, which ambulances are out. Help always comes; whoever would rather not wait wakes up at the hospital. Server thread.
 */
public final class Soccorsi {
	/** A player on the ground. */
	private static final class ATerra {
		final long da;
		BarellaEntity letto;
		boolean chiamato, chiesto;
		UUID passante;

		ATerra(long da) {
			this.da = da;
		}
	}

	static final List<Soccorso> ATTIVI = new ArrayList<>();
	private static final Map<UUID, ATerra> TERRA = new HashMap<>();
	/** The ambulances that are out for somebody nobody sees (block of the cases of the day): their names. */
	static final Set<String> FUORI = new HashSet<>();
	private static int next = 1;
	/** How far out at sea one is still brought ashore; how often the centre looks again when every ambulance is out. */
	private static final int RIVA = 70, RIPROVA = 100;

	private Soccorsi() {
	}

	static void clear() {
		ATTIVI.clear();
		TERRA.clear();
		FUORI.clear();
	}

	// ------------------------------------------------------------------ who is where

	/** The rescue for somebody, or null. */
	static Soccorso di(UUID who) {
		return ATTIVI.stream().filter(s -> s.chi.equals(who) && s.fase != Intervento.Fase.RIENTRO && s.fase != Intervento.Fase.FINE).findFirst().orElse(null);
	}

	/** Whether a player is on the ground, on a stretcher, in the hands of a hospital: nothing hurts them meanwhile. */
	static boolean assistito(ServerPlayer p) {
		return TERRA.containsKey(p.getUUID()) || p.getVehicle() instanceof BarellaEntity || Accoglienza.inCorso(p);
	}

	/** 0 on one's feet, 1 fainted, 2 fainted with somebody by, 3 awake on a stretcher. */
	static int stato(ServerPlayer p) {
		if (!TERRA.containsKey(p.getUUID())) {
			return p.getVehicle() instanceof BarellaEntity ? 3 : 0;
		}
		Soccorso s = di(p.getUUID());
		return s != null && s.accanto() ? 2 : 1;
	}

	static int daQuanto(ServerPlayer p) {
		ATerra t = TERRA.get(p.getUUID());
		return t == null ? 0 : (int) (p.level().getGameTime() - t.da);
	}

	static Set<String> fuori() {
		Set<String> out = new HashSet<>(FUORI);
		for (Soccorso s : ATTIVI) {
			out.add(s.mezzo.mezzo());
			if (s.mezzo.automedica()) {
				out.add(CentraleOperativa.MEZZO_AUTO);
			}
		}
		return out;
	}

	// ------------------------------------------------------------------ to faint

	/** Somebody falls to the ground, and waits there. */
	static void sviene(ServerPlayer p, String condition) {
		if (!(p.level() instanceof ServerLevel city) || TERRA.containsKey(p.getUUID()) || Accoglienza.inCorso(p)) {
			return;
		}
		Salute s = SaluteServer.di(p).ammala(condition, SaluteServer.ora(p));
		SaluteServer.metti(p, s);
		if (s.vuole(Tutela.SENZA_CURE)) {
			Accoglienza.riassunto(p, condition);
			return;
		}
		p.stopRiding();
		p.setHealth(Math.max(p.getHealth(), Svenimento.TENUTO));
		ATerra t = new ATerra(city.getGameTime());
		TERRA.put(p.getUUID(), t);
		double[] at = suolo(city, p);
		if (at == null) { // too far out at sea for anybody to lie there: they are fished out, and wake up at the hospital
			chiama(p, null, condition, true);
			salta(p);
			return;
		}
		stendi(city, p, t, at);
		p.sendSystemMessage(Component.translatable("trapani_mafia.sanita.svieni").withStyle(ChatFormatting.RED));
		Soccorso had = di(p.getUUID());
		if (had != null) {
			had.svenuto = true; // they were already on their way
			t.chiamato = true;
		}
		SaluteServer.dici(p);
	}

	private static void stendi(ServerLevel city, ServerPlayer p, ATerra t, double[] at) {
		BarellaEntity bed = BarellaEntity.TIPO.create(city, EntitySpawnReason.EVENT);
		if (bed == null) {
			return;
		}
		bed.snapTo(at[0], at[1], at[2], p.getYRot() + 180, 0);
		bed.come(BarellaEntity.Come.TERRA);
		city.addFreshEntity(bed);
		t.letto = bed;
		p.startRiding(bed, true, true);
		p.forceSetRotation(p.getYRot(), false, -55f, false);
	}

	/** The ground under somebody: where they are, or the nearest shore; {x, y, z}, or null. */
	private static double[] suolo(ServerLevel city, ServerPlayer p) {
		BlockPos at = p.blockPosition();
		if (!p.isInWater() && city.getFluidState(at).isEmpty()) {
			for (int down = 0; down < 24; down++) {
				BlockPos below = at.below(down + 1);
				if (!city.getFluidState(below).isEmpty()) {
					break;
				}
				if (!city.getBlockState(below).getCollisionShape(city, below).isEmpty()) {
					return new double[] {p.getX(), below.getY() + city.getBlockState(below).getCollisionShape(city, below).max(net.minecraft.core.Direction.Axis.Y), p.getZ()};
				}
			}
		}
		CityRepository.Loaded data = CityRepository.ready(at.getX(), at.getZ());
		for (int r = 1; r <= RIVA && data != null; r++) {
			for (int k = 0; k < 8 * r; k++) {
				double a = k * Math.PI / (4 * r);
				int x = at.getX() + (int) Math.round(Math.cos(a) * r), z = at.getZ() + (int) Math.round(Math.sin(a) * r);
				if (Posto.libero(data, x, z) && city.getChunkSource().getChunkNow(x >> 4, z >> 4) != null) {
					return new double[] {x + 0.5, CityTerrain.surfaceY(city, x + 0.5, z + 0.5), z + 0.5};
				}
			}
		}
		return null;
	}

	// ------------------------------------------------------------------ to call

	/**
	 * Somebody is sent for.
	 *
	 * @param caller who has telephoned, or null when nobody in particular
	 * @return the rescue, or null when every ambulance is out: the centre looks again by itself
	 */
	static Soccorso chiama(ServerPlayer p, UUID caller, String condition, boolean fainted) {
		if (!(p.level() instanceof ServerLevel city)) {
			return null;
		}
		Soccorso s = chiama(city, p.getUUID(), true, caller, condition, p.getX(), p.getZ(), fainted);
		if (s != null && s.atteso == 0 && !SaluteServer.di(p).condizione().isEmpty()) {
			s.atteso = Math.max(0, SaluteServer.ora(p) - SaluteServer.di(p).da());
		}
		return s;
	}

	static Soccorso chiama(ServerLevel city, UUID who, boolean player, UUID caller, String condition, double x, double z, boolean fainted) {
		Soccorso had = di(who);
		if (had != null) {
			return had;
		}
		Condizione c = Condizione.di(condition);
		long clock = city.getOverworldClockTime(), day = CityCalendar.day(clock);
		Assegnazione sent = CentraleOperativa.assegna(x, z, c == null ? 3 : c.livello(), fuori(), day, CityCalendar.hour(clock));
		if (sent == null) {
			return null;
		}
		Destinazione.Scelta to = Destinazione.scegli(c == null ? Condizione.di("svenimento") : c, x, z, day);
		Soccorso s = new Soccorso(next++, who, player, caller, condition, sent, to, x, z, fainted, city.getGameTime());
		ATTIVI.add(s);
		return s;
	}

	/** Called off before it is in sight. @return whether there was anything to call off */
	static boolean annulla(ServerLevel city, UUID who) {
		Soccorso s = di(who);
		if (s == null || s.fase != Intervento.Fase.ATTESA || s.svenuto) {
			return false;
		}
		s.chiudi(city);
		ATTIVI.remove(s);
		return true;
	}

	/** A player on the ground near somebody, whom nobody has called for yet. */
	static ServerPlayer aTerraPresso(ServerPlayer p, double within) {
		return p.level().players().stream().filter(q -> q != p && TERRA.containsKey(q.getUUID()) && q.distanceTo(p) < within).map(q -> (ServerPlayer) q).findFirst().orElse(null);
	}

	/** Somebody has called for a player on the ground: nobody else needs to. */
	static void chiamato(ServerPlayer patient) {
		ATerra t = TERRA.get(patient.getUUID());
		if (t != null) {
			t.chiamato = true;
		}
	}

	// ------------------------------------------------------------------ the questions

	static void chiediTrasporto(ServerPlayer p, Soccorso s) {
		Scelte.chiedi(p, Component.translatable("trapani_mafia.sanita.chiede.titolo"), Component.translatable("trapani_mafia.sanita.chiede.vieni", s.dove.verso().nome()),
				List.of(new Scelte.Opzione(Component.translatable("trapani_mafia.sanita.chiede.vengo"), q -> s.risponde(true)), Scelte.Opzione.esce(Component.translatable("trapani_mafia.sanita.chiede.no"), q -> s.risponde(false))));
	}

	static void chiediSveglio(ServerPlayer p, Soccorso s, Trasporto.Viaggio v) {
		Scelte.chiedi(p, Component.translatable("trapani_mafia.sanita.strada.titolo"), Component.translatable(v.tutto() ? "trapani_mafia.sanita.strada.lunga" : "trapani_mafia.sanita.strada.lontana", v.minuti()),
				List.of(new Scelte.Opzione(Component.translatable("trapani_mafia.sanita.strada.occhi"), q -> {
				}), Scelte.Opzione.esce(Component.translatable("trapani_mafia.sanita.strada.sveglio"), q -> s.sveglio())));
	}

	/** One would rather not wait: one opens one's eyes at the hospital. */
	static void salta(ServerPlayer p) {
		if (!TERRA.containsKey(p.getUUID()) || !(p.level() instanceof ServerLevel city)) {
			return;
		}
		Soccorso s = di(p.getUUID());
		if (s == null) {
			s = chiama(p, null, SaluteServer.di(p).condizione(), true);
		}
		if (s != null) {
			s.chiudi(city);
			ATTIVI.remove(s);
		}
		sveglia(p);
		Accoglienza.salta(p, s);
	}

	/** Not on the ground any more: somebody else has them in their hands. */
	static void sveglia(ServerPlayer p) {
		ATerra t = TERRA.remove(p.getUUID());
		if (t != null && t.letto != null) {
			if (p.getVehicle() == t.letto) {
				p.stopRiding();
			}
			t.letto.discard();
		}
	}

	// ------------------------------------------------------------------ tick by tick

	static void tick(ServerLevel city) {
		long now = city.getGameTime();
		for (Iterator<Soccorso> i = ATTIVI.iterator(); i.hasNext(); ) {
			Soccorso s = i.next();
			if (s.tick(city, now)) {
				i.remove();
			}
		}
		for (Map.Entry<UUID, ATerra> e : List.copyOf(TERRA.entrySet())) {
			ServerPlayer p = city.getServer().getPlayerList().getPlayer(e.getKey());
			if (p != null && p.level() == city) {
				aTerra(city, p, e.getValue(), now);
			}
		}
	}

	private static void aTerra(ServerLevel city, ServerPlayer p, ATerra t, long now) {
		Soccorso s = di(p.getUUID());
		boolean taken = s != null && (s.aBordo() || s.fase == Intervento.Fase.RITORNO || s.fase == Intervento.Fase.CARICO && p.getVehicle() instanceof BarellaEntity b && b != t.letto);
		if (taken) {
			if (t.letto != null) {
				t.letto.discard();
				t.letto = null;
			}
		} else if (t.letto != null && !t.letto.isRemoved()) {
			t.letto.resta();
			if (p.getVehicle() != t.letto) {
				p.startRiding(t.letto, true, true); // one cannot get up yet
			}
		}
		long gone = now - t.da;
		if (gone == 50 && !t.chiesto) {
			t.chiesto = true;
			Scelte.chiedi(p, Component.translatable("trapani_mafia.sanita.svieni.titolo"), Component.translatable("trapani_mafia.sanita.svieni.testo"), List.of(Scelte.Opzione.esce(Component.translatable("trapani_mafia.sanita.svieni.aspetta"), q -> {
			}), new Scelte.Opzione(Component.translatable("trapani_mafia.sanita.svieni.salta"), Soccorsi::salta)));
		}
		if (now % 20 == 5) {
			if (!t.chiamato) {
				passante(city, p, t, gone);
			} else if (s == null && gone % RIPROVA < 20) {
				chiama(p, t.passante, SaluteServer.di(p).condizione(), true);
			}
			SaluteServer.dici(p);
		}
		if (gone % 70 == 20 && s == null || gone % 140 == 20) {
			p.connection.send(new net.minecraft.network.protocol.game.ClientboundSoundPacket(net.minecraft.core.registries.BuiltInRegistries.SOUND_EVENT.wrapAsHolder(gone % 280 < 140 ? SanitaSuoni.RESPIRO : SanitaSuoni.BATTITO), net.minecraft.sounds.SoundSource.PLAYERS,
					p.getX(), p.getEyeY(), p.getZ(), 0.7f, 1f, gone));
		}
	}

	/** Whoever sees it goes near, telephones and stays; with nobody about the call goes by itself after a minute. */
	private static void passante(ServerLevel city, ServerPlayer p, ATerra t, long gone) {
		List<CittadinoEntity> about = city.getEntitiesOfClass(CittadinoEntity.class, new AABB(p.blockPosition()).inflate(Svenimento.VEDE, 8, Svenimento.VEDE), e -> e.resident() != null && e.resident().identity().age() >= 16 && !e.isPassenger());
		CittadinoEntity near = about.stream().min(Comparator.comparingDouble(e -> e.distanceToSqr(p))).orElse(null);
		if (near != null) {
			near.pinnedUntil = Math.max(near.pinnedUntil, city.getGameTime() + 400);
			near.setTarget(p.getBlockX() + 1, p.getBlockZ() + 1, near.activity(), 1);
			near.getLookControl().setLookAt(p.getX(), p.getY() + 0.3, p.getZ());
			if (gone > 60) {
				CitizenAccessories.part(near, null, null, null, null, Gesto.TELEFONO);
			}
		}
		if (gone < Svenimento.chiama(near != null)) {
			return;
		}
		t.chiamato = true;
		if (near != null) {
			t.passante = near.residentId();
			String key = "trapani_mafia.sanita.passante." + Math.floorMod(p.getId() + gone, 3);
			near.say(ModLang.text(ModLang.SICILIAN, key), ModLang.text(ModLang.ITALIAN, key), ModLang.text(ModLang.ENGLISH, key), 100);
			p.sendSystemMessage(Component.translatable("trapani_mafia.sanita.chiamano", near.resident().displayName()).withStyle(ChatFormatting.AQUA));
		} else {
			p.sendSystemMessage(Component.translatable("trapani_mafia.sanita.chiama_sola").withStyle(ChatFormatting.AQUA));
		}
		chiama(p, t.passante, SaluteServer.di(p).condizione(), true);
	}

	/** A friend by an ambulance: they come along. */
	static boolean accompagna(VehicleEntity v, ServerPlayer p) {
		Soccorso s = ATTIVI.stream().filter(o -> o.ambulanza() == v).findFirst().orElse(null);
		return s != null && s.accompagna(p);
	}

	// ------------------------------------------------------------------ to come and to go

	/** Somebody leaves the game while others have them in their hands: they will wake up at the hospital. */
	static void esce(ServerPlayer p) {
		Soccorso s = di(p.getUUID());
		if (TERRA.containsKey(p.getUUID()) || s != null && s.fase.ordinal() >= Intervento.Fase.CARICO.ordinal() || Accoglienza.inCorso(p)) {
			String where = s != null ? s.dove.verso().id() : Accoglienza.dove(p);
			SaluteServer.metti(p, SaluteServer.di(p).affidata(where.isEmpty() ? Presidio.TRAPANI : where));
		}
		if (s != null && p.level() instanceof ServerLevel city) {
			s.chiudi(city);
			ATTIVI.remove(s);
		}
		sveglia(p);
		Accoglienza.esce(p);
	}

	static void entra(ServerPlayer p) {
		if (!SaluteServer.di(p).affidato().isEmpty()) {
			it.trapanimafia.core.TrapaniScheduler.later(30, server -> {
				ServerPlayer q = server.getPlayerList().getPlayer(p.getUUID());
				if (q != null) {
					Accoglienza.riprende(q);
				}
			});
		}
	}
}
