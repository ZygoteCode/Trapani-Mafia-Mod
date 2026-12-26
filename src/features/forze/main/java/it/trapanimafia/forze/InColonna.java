package it.trapanimafia.forze;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.Oggi;
import it.trapanimafia.core.TalkOfTheTown;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.dialogue.Dialogue;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.factions.FactionsFeature;
import it.trapanimafia.factions.Profile;
import it.trapanimafia.forze.ParcoMezzi.Fermo;
import it.trapanimafia.forze.ParcoMezzi.Settimana;
import it.trapanimafia.personaggi.Accessorio;
import it.trapanimafia.phone.NewsDesk;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Abito;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.sanita.Custodi;
import it.trapanimafia.vehicles.VehicleEntity;
import it.trapanimafia.vehicles.VehiclesFeature;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.city.ZoneMilitari;
import it.trapanimafia.world.route.Closures;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * The column of the week in the streets (phase 28 [FA-43, FA-50]): {@link Colonna} says where it goes, here the vehicles are put there while somebody can see them, they stop for whoever is in the way, somebody at the crossings holds the
 * cars back, the children wave. Who serves and has learned to drive the wheeled one may drive the last of them; anybody may lend a hand at a crossing. Server thread.
 */
final class InColonna implements DialogueOptions.Provider {
	static final String K = "trapani_mafia.forze.colonna.";
	private static final double VEDE = 120, LASCIA = 150;
	/** How far ahead of its nose each of them looks, how long it waits for who does not move, how often it sounds its horn meanwhile: blocks and ticks. */
	private static final double GUARDA = 5.5;
	private static final int ASPETTA = 600, CLACSON = 120;
	/** Half the length of one of them. */
	static final double META = 3.5;

	private static final VehicleEntity[] MEZZI = new VehicleEntity[8];
	private static double testa = Double.NaN;
	private static long giorno = Long.MIN_VALUE;
	/** Whether they have arrived, and stand in the yard at the other end; whether the cars are being held. */
	private static boolean finita, chiuse;
	private static long arrivata = Long.MIN_VALUE;
	private static int ferma;
	/** Who drives the last of them, and with what. */
	private static UUID ultimo;
	private static VehicleEntity suo;
	private static final Set<UUID> DETTO = new HashSet<>();
	private static final Set<Integer> SALUTATI = new HashSet<>();
	private static final Oggi AIUTO = new Oggi("colonna_aiuto");
	/** How many times each has lent a hand. */
	private static AttachmentType<Integer> aiuti;

	private InColonna() {
	}

	static void clear() {
		java.util.Arrays.fill(MEZZI, null);
		testa = Double.NaN;
		giorno = Long.MIN_VALUE;
		finita = false;
		chiuse = false;
		arrivata = Long.MIN_VALUE;
		ferma = 0;
		ultimo = null;
		suo = null;
		DETTO.clear();
		SALUTATI.clear();
	}

	static void register() {
		aiuti = AttachmentRegistry.create(TrapaniIds.id("forze_colonna"), b -> b.persistent(com.mojang.serialization.Codec.INT).copyOnDeath());
		Onorificenze.merito(p -> p.getAttachedOrElse(aiuti, 0) >= 2 ? "traffico" : null);
		DialogueOptions.register(new InColonna());
		NewsDesk.addSpecial(day -> Sistema.MEZZI.acceso() && Colonna.giorno(day + 1) ? "trapani_mafia.news.special.colonna" : null);
		TalkOfTheTown.register(day -> Sistema.MEZZI.acceso() && Colonna.giorno(day) ? "forze_colonna" : null);
	}

	private static Colonna oggi(long day) {
		return Sistema.MEZZI.acceso() && Sistema.ZONE.acceso() && Colonna.giorno(day) ? Colonna.di(CityRepository.get()) : null;
	}

	/** How far along the first of them is now, or not a number when it is not about. */
	static double testa() {
		return testa;
	}

	/** Every tick. */
	static void tick(ServerLevel city, long now) {
		long clock = city.getServer().overworld().getOverworldClockTime(), day = CityCalendar.day(clock);
		double hour = CityCalendar.hour(clock);
		Settimana week = ParcoMezzi.settimana();
		Colonna c = hour < week.raduno() || hour > 19 ? null : oggi(day);
		if (c == null) {
			if (!Double.isNaN(testa)) {
				via();
				testa = Double.NaN;
				finita = false;
				giorno = Long.MIN_VALUE;
			}
			return;
		}
		if (giorno != day || Double.isNaN(testa)) {
			giorno = day;
			finita = false;
			DETTO.clear();
			SALUTATI.clear();
			testa = c.testa(hour);
		}
		int n = week.mezzi().size();
		if (!finita && hour >= week.parte() && !fermi(city, c, week, now)) {
			testa = Math.min(c.arrivo(), testa + week.passo());
			if (testa >= c.arrivo()) {
				finita = true;
				arrivata = now;
				strade(null, week, hour);
			}
		}
		for (int k = 0; k < n; k++) {
			if (k == n - 1 && ultimo != null) {
				continue;
			}
			mezzo(city, c, week.mezzi().get(k), k, testa - week.distanza() * k);
		}
		if (now % 20 == 13) {
			if (!finita) {
				strade(c, week, hour);
				dice(city, c);
			}
			gente(city, c, week, now);
		}
	}

	/** One of them where it has to be, or nowhere when nobody can see it. */
	private static void mezzo(ServerLevel city, Colonna c, Fermo f, int k, double w) {
		double[] at = c.dove(w);
		double near = city.players().stream().mapToDouble(p -> Math.hypot(p.getX() - at[0], p.getZ() - at[1])).min().orElse(9999);
		VehicleEntity v = MEZZI[k];
		if (v != null && (v.isRemoved() || near > LASCIA)) {
			v.discard();
			MEZZI[k] = v = null;
		}
		if (v == null && (near > VEDE || city.getChunkSource().getChunkNow(Mth.floor(at[0]) >> 4, Mth.floor(at[1]) >> 4) == null)) {
			return;
		}
		double y = alto(city, c, w, at);
		if (v == null) {
			v = Rimessa.mette(city, f.tipo(), f.livrea(), new double[] {at[0], y, at[1], c.yaw(w)});
			if (v == null) {
				return;
			}
			v.setTraffic(true);
			if (!city.addFreshEntity(v)) {
				return;
			}
			MEZZI[k] = v;
		}
		float yaw = Mth.approachDegrees(v.getYRot(), c.yaw(w), 5);
		v.setPos(at[0], Math.abs(v.getY() - y) > 2 ? y : v.getY() + (y - v.getY()) * 0.3, at[1]);
		v.setYRot(yaw);
		v.setYBodyRot(yaw);
		v.setYHeadRot(yaw);
	}

	static double alto(ServerLevel city, Colonna c, double w, double[] at) {
		var yard = ZoneMilitari.di(w < 22 ? CasermeAperte.ZONA : ParcoMezzi.settimana().arrivo());
		return w < 22 || w > c.strade() + 4 ? CityTerrain.standY(yard.varco()[0], yard.varco()[1]) : CityTerrain.surfaceY(city, at[0], at[1]);
	}

	/** Whether something keeps them: somebody in the street before one of them, or the last one that has fallen behind. */
	private static boolean fermi(ServerLevel city, Colonna c, Settimana week, long now) {
		boolean kept = false;
		int n = week.mezzi().size();
		for (int k = 0; k < n && !kept; k++) {
			VehicleEntity v = MEZZI[k];
			if (v == null || k == n - 1 && ultimo != null) {
				continue;
			}
			double w = testa - week.distanza() * k;
			double[] a = c.dove(w + META + 1.5), b = c.dove(w + META + GUARDA);
			AABB box = new AABB(Math.min(a[0], b[0]) - 1.2, v.getY() - 0.4, Math.min(a[1], b[1]) - 1.2, Math.max(a[0], b[0]) + 1.2, v.getY() + 2, Math.max(a[1], b[1]) + 1.2);
			kept = !city.getEntities(v, box, e -> (e instanceof LivingEntity || e instanceof it.trapanimafia.personaggi.fauna.AnimaleEntity) && !(e.getVehicle() instanceof VehicleEntity) && !(e instanceof VehicleEntity o && (o.isParked() || nostro(o))) && !e.isSpectator()).isEmpty();
			if (kept && ferma % CLACSON == CLACSON - 1) {
				city.playSound(null, v.blockPosition(), VehiclesFeature.CLACSON, SoundSource.NEUTRAL, 1f, 0.7f);
			}
		}
		if (!kept && suo != null && ultimo != null) {
			double behind = testa - week.distanza() * (n - 2) - c.vicino(suo.getX(), suo.getZ(), Math.max(0, testa - 160), testa);
			kept = behind > 44;
		}
		ferma = kept ? ferma + 1 : 0;
		return kept && ferma < ASPETTA;
	}

	private static boolean nostro(VehicleEntity v) {
		return v == suo || java.util.Arrays.asList(MEZZI).contains(v);
	}

	private static void via() {
		for (int k = 0; k < MEZZI.length; k++) {
			if (MEZZI[k] != null) {
				MEZZI[k].discard();
				MEZZI[k] = null;
			}
		}
		if (chiuse) {
			Closures.passing("colonna", Set.of());
			chiuse = false;
		}
	}

	/** The cars wait round them, and at a crossing from a little before. */
	private static void strade(Colonna c, Settimana week, double hour) {
		CityRepository.Loaded l = CityRepository.get();
		if (c == null) {
			Closures.passing("colonna", Set.of());
			chiuse = false;
			return;
		}
		if (l == null || hour < week.parte() - 0.1) {
			return;
		}
		Set<Long> legs = new HashSet<>();
		double tail = testa - week.distanza() * (week.mezzi().size() - 1);
		for (double w = Math.max(tail - 10, 20); w < testa + 34; w += 18) {
			double[] at = c.punto(w, 0);
			legs.addAll(Closures.intorno(l, at[0], at[1], 12));
		}
		for (double[] v : c.vigili()) {
			if (v[2] - testa < 90 && tail - v[2] < 12) {
				double[] at = c.punto(v[2], 0);
				legs.addAll(Closures.intorno(l, at[0], at[1], 24));
			}
		}
		Closures.passing("colonna", legs);
		chiuse = true;
	}

	private static int verso(double dx, double dz) {
		return Math.abs(dx) > Math.abs(dz) ? dx > 0 ? 1 : 3 : dz > 0 ? 2 : 0;
	}

	/** Who stops the cars, who waves. */
	private static void gente(ServerLevel city, Colonna c, Settimana week, long now) {
		double tail = testa - week.distanza() * (week.mezzi().size() - 1), early = Colonna.PRIMA * 1000 * week.passo(), late = Colonna.DOPO * 1000 * week.passo();
		for (int i = 0; i < c.vigili().size(); i++) {
			double[] v = c.vigili().get(i);
			String key = "colonna/vigile/" + i;
			if (v[2] - testa > early || tail - v[2] > late) {
				if (Custodi.chi(key) != null) {
					Custodi.lascia(key);
				}
				continue;
			}
			double[] mid = c.punto(v[2], 0);
			int x = (int) v[0], z = (int) v[1];
			CittadinoEntity e = Custodi.tiene(city, key, 9_000, r -> r.faction.isEmpty() && r.identity().age() >= 26 && r.identity().age() <= 58, x, CityTerrain.standY(x, z), z, verso(mid[0] - x, mid[1] - z), Abito.VIGILE, Accessorio.BERRETTO_VIGILE, Accessorio.PALETTA_VIGILE, null);
			if (e != null && v[2] - testa < 60 && now % 80 < 20) {
				e.gesture(Gesto.ALT);
				if (v[2] - testa > 30) {
					city.playSound(null, e.blockPosition(), it.trapanimafia.personaggi.PersonaggiFeature.FISCHIETTO, SoundSource.NEUTRAL, 0.8f, 1f);
				}
			}
		}
		int brought = 0;
		for (int k = 0; k < c.salutano().size(); k++) {
			int[] at = c.salutano().get(k);
			String key = "colonna/saluta/" + k;
			double w = c.vicino(at[0], at[1], 0, c.length());
			boolean there = Custodi.chi(key) != null;
			if (w - testa > early || tail - w > late) {
				if (there) {
					Custodi.lascia(key);
				}
				continue;
			}
			double y = CityTerrain.standY(at[0], at[1]);
			if (!there && brought >= 4 || !Custodi.vicino(city, at[0], y, at[1])) {
				continue;
			}
			brought += there ? 0 : 1;
			double[] mid = c.punto(w, 0);
			boolean child = k % 5 != 0, near = w - testa < 24 && tail - w < 14;
			CittadinoEntity e = Custodi.tiene(city, key, 1_600, r -> child ? r.identity().age() >= 5 && r.identity().age() <= 11 : r.faction.isEmpty() && r.identity().age() >= 28 && r.identity().age() <= 74, at[0], y, at[1], verso(mid[0] - at[0], mid[1] - at[1]), null, null, null,
					near ? Gesto.AGITA : null);
			if (e != null && near) {
				for (VehicleEntity v : MEZZI) {
					if (v != null && v.distanceTo(e) < 16) {
						e.face(v, 30);
						if (SALUTATI.add(k / 5)) { // two short notes back
							city.playSound(null, v.blockPosition(), VehiclesFeature.CLACSON, SoundSource.NEUTRAL, 0.7f, 0.9f);
						}
						break;
					}
				}
			}
		}
	}

	private static void dice(ServerLevel city, Colonna c) {
		double[] at = c.punto(testa, 0);
		for (ServerPlayer p : city.players()) {
			if (Math.hypot(p.getX() - at[0], p.getZ() - at[1]) < 40 && !p.getUUID().equals(ultimo) && DETTO.add(p.getUUID())) {
				p.sendSystemMessage(Component.translatable(K + "passa").withStyle(ChatFormatting.GRAY));
			}
		}
	}

	// ------------------------------------------------------------------ the last one, driven by who plays

	/** Whether one may ask to drive in it now: on the morning, before it sets off, when nobody else has. */
	static boolean guidabile(long day, double hour) {
		Settimana week = ParcoMezzi.settimana();
		return oggi(day) != null && !finita && ultimo == null && hour >= week.raduno() - 0.5 && hour < week.parte() - 0.03;
	}

	/** The last of the column, with somebody who plays at the wheel: neither too near the one before nor too far. */
	static final class InCoda extends Lavoro {
		/** The gap that is good, between the tail of the one before and one's nose; where one is lost. */
		static final double POCO = 3, TROPPO = 24, PERSO = 70;
		private final int mio = ParcoMezzi.settimana().mezzi().size() - 1;
		private int bene, contati, lontano;

		InCoda(ServerPlayer who) {
			super(who, 0, 0, 1e9);
			dice(who, ChatFormatting.GRAY, "colonna");
		}

		/** Whether a gap is a good one. Pure. */
		static int giudica(double gap) {
			return gap < POCO ? -1 : gap > TROPPO ? 1 : 0;
		}

		static int voto(int good, int all) {
			double share = good / (double) Math.max(1, all);
			return share >= 0.72 ? 2 : share >= 0.4 ? 1 : 0;
		}

		@Override
		int punti() {
			return contati == 0 ? 0 : 100 * bene / contati;
		}

		@Override
		int tick(ServerLevel city, long now) {
			long clock = city.getServer().overworld().getOverworldClockTime(), day = CityCalendar.day(clock);
			double hour = CityCalendar.hour(clock);
			Settimana week = ParcoMezzi.settimana();
			Colonna c = oggi(day);
			if (c == null || finita && suo == null) {
				return -2;
			}
			if (suo == null) {
				if (hour < week.raduno()) {
					if (now % 20 == 0) {
						chi.sendOverlayMessage(Component.translatable(K + "raduno", CityCalendar.clock(week.raduno())));
					}
					return -1;
				}
				if (Double.isNaN(testa)) {
					return now - da > 4_000 ? -2 : -1;
				}
				if (MEZZI[mio] != null) {
					MEZZI[mio].discard();
					MEZZI[mio] = null;
				}
				double w = Math.max(0.5, testa - week.distanza() * mio);
				double[] at = c.dove(w);
				Fermo f = week.mezzi().get(mio);
				VehicleEntity v = Rimessa.mette(city, f.tipo(), f.livrea(), new double[] {at[0], alto(city, c, w, at), at[1], c.yaw(w)});
				if (v == null) {
					return -2;
				}
				VehiclesFeature.affida(v, chi.getUUID());
				if (!city.addFreshEntity(v)) {
					VehiclesFeature.ritira(v.getUUID());
					return -2;
				}
				suo = v;
				ultimo = chi.getUUID();
				if (chi.distanceTo(v) < 40) {
					chi.startRiding(v);
				}
			}
			if (suo.isRemoved()) {
				return -2;
			}
			if (finita && (now - arrivata > 300 || c.vicino(suo.getX(), suo.getZ(), c.length() - 90, c.length()) > c.strade() + 5)) { // in the yard at the other end: the rest is a country road
				return voto(bene, contati);
			}
			if (hour < week.parte()) {
				if (now % 20 == 0) {
					chi.sendOverlayMessage(Component.translatable(K + "aspetta", CityCalendar.clock(week.parte())));
				}
				return -1;
			}
			double ahead = testa - week.distanza() * (mio - 1), mine = c.vicino(suo.getX(), suo.getZ(), Math.max(0, ahead - 200), ahead + 20), gap = ahead - mine - 2 * META;
			double[] on = c.punto(mine, 0);
			boolean off = Math.hypot(on[0] - suo.getX(), on[1] - suo.getZ()) > 7;
			if (testa > c.inizio() + 24) {
				int how = off ? 1 : giudica(gap);
				contati++;
				bene += how == 0 ? 1 : 0;
				if (now % 10 == 0) {
					chi.sendOverlayMessage(Component.translatable(K + (off ? "fuori" : how < 0 ? "vicino" : how > 0 ? "lontano" : "bene"), Math.round(Math.max(0, gap)), punti()).withStyle(how == 0 ? ChatFormatting.GREEN : how < 0 ? ChatFormatting.RED : ChatFormatting.YELLOW));
				}
			}
			lontano = gap > PERSO ? lontano + 1 : 0;
			if (lontano > 400) {
				chi.sendSystemMessage(Component.translatable(K + "perso").withStyle(ChatFormatting.YELLOW));
				return -2;
			}
			return -1;
		}

		@Override
		void finisce(ServerLevel city) {
			if (suo != null) {
				boolean there = finita;
				suo.ejectPassengers();
				VehiclesFeature.ritira(suo.getUUID());
				suo.discard();
				suo = null;
				if (there && contati > 0 && voto(bene, contati) > 0 && chi.isAlive()) {
					InCampo.alCampo(chi, city, "colonna");
				}
			}
			ultimo = null;
		}
	}

	// ------------------------------------------------------------------ a hand at the crossing

	/** One stands on the other side of a crossing while they go by; three times somebody loses patience, and one turns that way and raises a hand. */
	static final class AlPassaggio extends Lavoro {
		static final int VOLTE = 3, TEMPO = 100;
		private static final double SPOT = 2.6;
		private final int incrocio;
		private final double way;
		private final double[] posto;
		private int chiamate, fatte;
		private long chiamata = Long.MIN_VALUE;
		private boolean destra, giu;

		AlPassaggio(ServerPlayer who, Colonna c, int crossing) {
			super(who, c.punto(c.vigili().get(crossing)[2], 0)[0], c.punto(c.vigili().get(crossing)[2], 0)[1], 60);
			incrocio = crossing;
			way = c.vigili().get(crossing)[2];
			posto = c.punto(way + 7, -4.6);
			who.sendSystemMessage(Component.translatable(K + "aiuto.inizio").withStyle(ChatFormatting.AQUA));
		}

		/** Whether a look is towards a side of the way: within so many degrees. Pure. */
		static boolean guarda(float look, float way, boolean right) {
			return Math.abs(Mth.wrapDegrees(look - way - (right ? 90 : -90))) < 50;
		}

		@Override
		int punti() {
			return fatte;
		}

		@Override
		int tick(ServerLevel city, long now) {
			CityRepository.Loaded l = CityRepository.get();
			Colonna c = l == null ? null : Colonna.di(l);
			double head = InColonna.testa(), tail = head - ParcoMezzi.settimana().distanza() * (ParcoMezzi.settimana().mezzi().size() - 1);
			if (c == null || lontano()) {
				return -2;
			}
			if (Double.isNaN(head) || finita || tail > way + 10) {
				return chiamate == 0 ? -2 : fatte >= VOLTE ? 2 : fatte >= 1 ? 1 : 0;
			}
			boolean there = Math.hypot(chi.getX() - posto[0], chi.getZ() - posto[1]) < SPOT;
			boolean down = chi.isShiftKeyDown(), pressed = down && !giu;
			giu = down;
			if (!there) {
				if (now % 6 == 0) {
					double y = CityTerrain.standY(posto[0], posto[1]);
					for (int k = 0; k < 5; k++) {
						city.sendParticles(chi, net.minecraft.core.particles.ParticleTypes.HAPPY_VILLAGER, true, false, posto[0], y + 0.3 + k * 0.5, posto[1], 1, 0.1, 0.05, 0.1, 0);
					}
					chi.sendOverlayMessage(Component.translatable(K + "aiuto.posto"));
				}
				return -1;
			}
			// three calls while they go by: when the head is near, in the middle, when the last one comes
			double far = way - head;
			if (chiamate < VOLTE && far < 26 - 22 * chiamate && now - chiamata > TEMPO + 20) {
				chiamate++;
				chiamata = now;
				destra = it.trapanimafia.world.gen.CityHash.mix(now * 31 + incrocio) % 2 == 0;
				double[] from = c.punto(way, destra ? 16 : -16);
				city.playSound(null, from[0], CityTerrain.standY(from[0], from[1]) + 1, from[1], VehiclesFeature.CLACSON, SoundSource.NEUTRAL, 1.4f, 1.05f);
			}
			boolean asks = chiamate > 0 && now - chiamata < TEMPO;
			if (asks && pressed && guarda(chi.getYRot(), c.yaw(way), destra)) {
				fatte++;
				chiamata = now - TEMPO;
				city.playSound(null, chi.blockPosition(), SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.PLAYERS, 0.7f, 1.2f);
				chi.sendOverlayMessage(Component.translatable(K + "aiuto.bravo", fatte, VOLTE).withStyle(ChatFormatting.GREEN));
			} else if (now % 10 == 0 && now - chiamata != TEMPO) {
				chi.sendOverlayMessage(asks ? Component.translatable(K + "aiuto." + (destra ? "destra" : "sinistra")).withStyle(ChatFormatting.YELLOW) : Component.translatable(K + "aiuto.fermo", Math.max(0, Math.round(far))));
			}
			return -1;
		}
	}

	private static int incrocio(UUID who) {
		String key = Custodi.chiave(who);
		return key == null || !key.startsWith("colonna/vigile/") ? -1 : Integer.parseInt(key.substring(15));
	}

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		String key = Custodi.chiave(r.id());
		if (key == null || !key.startsWith("colonna/")) {
			return;
		}
		out.add(new DialogueOptions.Option("colonna_parla", Component.translatable(K + "chiedi.parla"), 1));
		int i = incrocio(r.id());
		Colonna c = Colonna.di(CityRepository.get());
		if (i >= 0 && c != null && !Double.isNaN(testa()) && c.vigili().get(i)[2] - testa > 34 && !InCorso.occupato(p) && AIUTO.getOrDefault(p.getUUID(), -1L) != giorno) {
			out.add(new DialogueOptions.Option("colonna_aiuto", Component.translatable(K + "chiedi.aiuto"), 0));
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		if (id.equals("colonna_parla")) {
			return DialogueOptions.Reply.of(Dialogue.sayWith(npc, r, p, incrocio(r.id()) >= 0 ? "colonna_vigile" : "colonna_saluta", Map.of()).orElse(null));
		}
		int i = id.equals("colonna_aiuto") ? incrocio(r.id()) : -1;
		Colonna c = i < 0 ? null : Colonna.di(CityRepository.get());
		if (c == null || InCorso.occupato(p)) {
			return null;
		}
		AIUTO.put(p.getUUID(), giorno);
		InCorso.comincia(p, new AlPassaggio(p, c, i), (q, city, w, vote, points) -> {
			if (vote > 0) {
				FactionsFeature.setProfile(q, FactionsFeature.profile(q).withReputation(Profile.CITY, vote));
				q.setAttached(aiuti, q.getAttachedOrElse(aiuti, 0) + 1);
			}
			q.sendSystemMessage(Component.translatable(K + "aiuto.fine." + vote, points, AlPassaggio.VOLTE).withStyle(vote > 0 ? ChatFormatting.GREEN : ChatFormatting.YELLOW));
		});
		return new DialogueOptions.Reply(Spoken.key(K + "aiuto.si"), true);
	}

	static boolean eDiTurno(UUID who) {
		return who.equals(ultimo);
	}

	static CittadinoEntity vigile(int i) {
		UUID who = Custodi.chi("colonna/vigile/" + i);
		return who == null ? null : ResidentsFeature.director().entityOf(who);
	}
}
