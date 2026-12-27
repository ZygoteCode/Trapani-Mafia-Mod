package it.trapanimafia.silvestro;

import it.trapanimafia.core.DelMondo;
import it.trapanimafia.core.Oggi;
import it.trapanimafia.core.SanSilvestro;
import it.trapanimafia.core.SanSilvestro.Fase;
import it.trapanimafia.personaggi.PersonaggiFeature;
import it.trapanimafia.personaggi.fauna.AnimaleEntity;
import it.trapanimafia.personaggi.fauna.AnimaleEntity.Atto;
import it.trapanimafia.personaggi.fauna.Fauna;
import it.trapanimafia.phone.Agenda;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.provincia.pompieri.Ospiti;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.compra.Disegno;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.Paesani;
import it.trapanimafia.sanita.Custodi;
import it.trapanimafia.silvestro.Bilancio.Che;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.guide.Guida;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Util;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * The dogs on the last night of the year (phase 31 [CB-22, CB-33]): by day they lie before their doors, in the evening one hears them behind them. A bang makes them tremble, somebody who gets down beside them calms them, too many bangs and
 * one of them runs away; the morning after one looks for it, slowly, and it comes home on one's heels. None is ever hurt and none is ever lost. Server thread, but for looking for the place.
 */
final class Cani {
	private static final String T = "trapani_mafia.silvestro.cane.", KIND = "cane_scappato";
	/** One door in so many has a dog; so many of them are about at once. */
	private static final long UNA_SU = 9;
	private static final int INSIEME = 4;
	/** As near as this one is beside it; as long as this one has to stay, in ticks, for it to trust one. */
	static final double ACCANTO = 3.4;
	static final int FIDUCIA = 90;

	/** One that lies before its door. */
	private static final class Alla {
		private final int doorX, doorZ;
		private AnimaleEntity corpo;
		private Paura paura = Paura.CALMA;

		private Alla(int x, int z) {
			doorX = x;
			doorZ = z;
		}
	}

	/** One that has run away, while somebody is near it. */
	private static final class Nascosto {
		private AnimaleEntity corpo;
		private int accanto;
		private UUID segue;
		/** Where whoever it follows has walked: it takes the same way, and so never goes through a wall. */
		private final Deque<double[]> orma = new ArrayDeque<>();
		private double x, y, z;
	}

	private static DelMondo<List<Fuga>> fughe;
	private static final Oggi DETTO = new Oggi("cane_scappato");
	private static final Map<Long, Alla> ALLE_PORTE = new HashMap<>();
	private static final Map<Integer, Nascosto> NASCOSTI = new HashMap<>();
	private static CompletableFuture<Fuga> scappa;
	private static long abbaiato;

	private Cani() {
	}

	static void clear() {
		ALLE_PORTE.clear();
		NASCOSTI.clear();
		scappa = null;
		abbaiato = 0;
	}

	static void register() {
		fughe = new DelMondo<>("silvestro_cani", Fuga.CODEC.listOf(), List.of());
		Botti.quandoScoppia((city, at, loud, by) -> scoppia(city, at, loud));
		Pagine.register(KIND, new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				Fuga f = quale(p, about);
				Resident who = f == null ? null : padrone(f);
				CityRepository.Loaded l = f == null ? null : CityRepository.at(f.x(), f.z());
				return f == null ? null : manifesto(f, who == null ? "" : who.fullName(), l == null ? "" : Guida.street(l, f.x(), f.z()), l == null ? "" : Guida.street(l, f.doorX(), f.doorZ()));
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				Fuga f = quale(p, about);
				if (f != null && action.equals("visto")) { // where it was seen, not where it is
					int[] near = visto(f);
					Pagine.portami(p, Component.translatable(T + "visto_qui"), near[0], near[1]);
				} else if (f != null && action.equals("casa")) {
					Pagine.portami(p, Component.translatable(T + "casa_sua", nome(f)), f.doorX(), f.doorZ());
				}
				Pagine.chiudi(p);
			}
		});
	}

	private static Fuga quale(ServerPlayer p, String about) {
		return Fuga.di(fughe.di(p.level().getServer()), Diario.anno(Libretto.giorno(p))).stream().filter(f -> String.valueOf(f.numero()).equals(about)).findFirst().orElse(null);
	}

	/** Some steps from where it hides: one has to look about. Pure. */
	static int[] visto(Fuga f) {
		double a = Math.floorMod(CityHash.mix(f.x() * 31L + f.z()), 360L) * Math.PI / 180;
		return new int[] {f.x() + (int) Math.round(Math.cos(a) * 14), f.z() + (int) Math.round(Math.sin(a) * 14)};
	}

	private static Component nome(Fuga f) {
		return Component.translatable("trapani_mafia.vvf.ospiti.nome." + f.nome());
	}

	private static Resident padrone(Fuga f) {
		UUID id = UUID.fromString(f.padrone());
		Resident r = Paesani.get(id);
		return r != null ? r : ResidentsFeature.census() == null ? null : ResidentsFeature.census().get(id);
	}

	/** Whether somebody at that door has a dog. Pure. */
	static boolean haCane(int doorX, int doorZ) {
		return Math.floorMod(CityHash.mix(doorX * 73_856_093L ^ doorZ * 19_349_663L ^ 0xCA4EL), UNA_SU) == 0;
	}

	/** Whether they are out before their doors: in those days, by day; from seven on the last evening everybody keeps theirs in. Pure. */
	static boolean fuori(long day, double hour) {
		Fase f = SanSilvestro.di(day);
		return f == Fase.STAGIONE && hour >= 7 && hour < 22 || f == Fase.SILVESTRO && hour >= 7 && hour < 19 || (f == Fase.PRIMO || f == Fase.FESTE) && hour >= 9 && hour < 21;
	}

	// ------------------------------------------------------------------ a bang

	private static void scoppia(ServerLevel city, Vec3 at, int loud) {
		if (loud < Paura.SOGLIA) {
			return;
		}
		long now = city.getGameTime();
		for (Alla a : ALLE_PORTE.values()) {
			a.paura = a.corpo == null ? a.paura : a.paura.scoppio(loud, Math.hypot(a.corpo.getX() - at.x, a.corpo.getZ() - at.z), now);
		}
		for (Nascosto n : NASCOSTI.values()) {
			if (n.corpo != null && Math.hypot(n.x - at.x, n.z - at.z) < Paura.arriva(loud)) {
				n.accanto = 0; // from the beginning
			}
		}
		Ospiti.spavento(city, at.x, at.z, Paura.arriva(loud), now + Paura.PASSA);
		if (loud >= 3) {
			Fauna.boato(city, at.x, at.z, 30 + 12 * loud);
		}
		if (now - abbaiato > 36 && city.getRandom().nextInt(3) == 0) { // behind a door
			for (Resident r : Paesani.neighbours(at.x, at.z, 34, r -> haCane(r.home().doorX(), r.home().doorZ()), 1)) {
				abbaiato = now;
				city.playSound(null, new net.minecraft.core.BlockPos(r.home().doorX(), CityTerrain.standY(r.home().doorX(), r.home().doorZ()) + 1, r.home().doorZ()), PersonaggiFeature.ABBAIO, SoundSource.NEUTRAL, 0.7f, 0.8f + city.getRandom().nextFloat() * 0.5f);
			}
		}
	}

	// ------------------------------------------------------------------ every second

	static void tick(ServerLevel city, long day, double hour) {
		long now = city.getGameTime();
		porte(city, day, hour, now);
		if (scappa != null && scappa.isDone()) {
			Fuga f = scappa.join();
			scappa = null;
			if (f != null) {
				fughe.salva(city.getServer(), Fuga.con(fughe.di(city.getServer()), f));
				Bilancio.segna(city.getServer(), day, Che.SCAPPATO, 1);
			}
		}
		List<Fuga> mine = Fuga.di(fughe.di(city.getServer()), Diario.anno(day));
		double h = SanSilvestro.daMezzanotte(day, hour);
		if (h > 0.4 && h < 6 && mine.isEmpty() && scappa == null && !Esposti.tranquilla() && !city.players().isEmpty()) { // one in every year, whatever one has done oneself
			ServerPlayer p = city.players().get(city.getRandom().nextInt(city.players().size()));
			Paesani.neighbours(p.getX(), p.getZ(), 420, r -> r.identity().age() >= 24 && r.faction.isEmpty() && !r.profession().lawEnforcement() && haCane(r.home().doorX(), r.home().doorZ()), 14).stream()
					.min(java.util.Comparator.comparingLong(r -> CityHash.mix(r.id().getLeastSignificantBits() ^ Diario.anno(day)))).ifPresent(r -> fugge(city, day, r, 0));
		}
		Fase f = SanSilvestro.di(day);
		for (Fuga one : mine) {
			if (one.casa()) {
				continue;
			}
			if (f == Fase.NIENTE || f == Fase.EPIFANIA || f == Fase.FESTE && hour > 12) { // nobody has found it: it has come home by itself
				aCasa(city, one, null, day);
				continue;
			}
			avvisa(city, one, day, hour);
		}
	}

	/** Those before the doors round whoever plays. */
	private static void porte(ServerLevel city, long day, double hour, long now) {
		if (!fuori(day, hour)) {
			ALLE_PORTE.clear(); // without anybody to keep them they go by themselves
			return;
		}
		Set<Long> wanted = new HashSet<>();
		List<Fuga> gone = Fuga.di(fughe.di(city.getServer()), Diario.anno(day));
		for (ServerPlayer p : city.players()) {
			for (Resident r : Paesani.neighbours(p.getX(), p.getZ(), 40, r -> haCane(r.home().doorX(), r.home().doorZ()), 60)) {
				int x = r.home().doorX(), z = r.home().doorZ();
				if (wanted.size() < INSIEME && gone.stream().noneMatch(f -> !f.casa() && f.doorX() == x && f.doorZ() == z)) {
					wanted.add((long) x << 32 | z & 0xFFFFFFFFL);
					ALLE_PORTE.computeIfAbsent((long) x << 32 | z & 0xFFFFFFFFL, k -> new Alla(x, z));
				}
			}
		}
		ALLE_PORTE.keySet().retainAll(wanted);
		for (Alla a : List.copyOf(ALLE_PORTE.values())) {
			CityRepository.Loaded l = CityRepository.ready(a.doorX, a.doorZ);
			int[] out = l == null || city.getChunkSource().getChunkNow(a.doorX >> 4, a.doorZ >> 4) == null ? null : CityTerrain.doorSide(l.data(), l.index(), a.doorX, a.doorZ);
			if (out == null) {
				continue;
			}
			int wx = Integer.signum(out[0] - a.doorX), wz = Integer.signum(out[1] - a.doorZ);
			double x = out[0] + 0.5 - wz * 1.2, z = out[1] + 0.5 + wx * 1.2;
			double y = CityTerrain.standY((int) Math.floor(x), (int) Math.floor(z));
			a.corpo = corpo(city, a.corpo, x, y, z, manto(a.doorX, a.doorZ));
			if (a.corpo == null) {
				continue;
			}
			ServerPlayer near = city.players().stream().filter(p -> p.distanceToSqr(x, y, z) < ACCANTO * ACCANTO).findFirst().orElse(null);
			boolean trembles = a.paura.trema(now);
			if (trembles && near != null && near.isShiftKeyDown()) {
				a.paura = a.paura.accanto(20, now);
				if (!a.paura.trema(now)) {
					city.sendParticles(ParticleTypes.HEART, x, y + 0.9, z, 3, 0.2, 0.15, 0.2, 0);
					near.sendOverlayMessage(Component.translatable(T + "calmo").withStyle(ChatFormatting.GREEN));
				} else {
					near.sendOverlayMessage(Component.translatable(T + "resta").withStyle(ChatFormatting.AQUA));
				}
			} else if (trembles && near != null) {
				near.sendOverlayMessage(Component.translatable(T + "trema").withStyle(ChatFormatting.YELLOW));
			}
			if (a.paura.scappa(now) && scappa == null && gone.size() < Fuga.AL_MASSIMO) {
				ALLE_PORTE.remove((long) a.doorX << 32 | a.doorZ & 0xFFFFFFFFL);
				Paesani.neighbours(a.doorX, a.doorZ, 3, r -> r.identity().age() >= 18, 1).forEach(r -> fugge(city, day, r, gone.size()));
				for (ServerPlayer p : city.players()) {
					if (p.distanceToSqr(x, y, z) < 40 * 40) {
						p.sendSystemMessage(Component.translatable(T + "via").withStyle(ChatFormatting.RED));
					}
				}
				continue;
			}
			a.corpo.keep(x, y, z, (float) Math.toDegrees(Math.atan2(-wx, wz)), 12);
			a.corpo.trema(trembles);
			a.corpo.act(trembles ? now / 40 % 5 == 0 ? Atto.BELA : Atto.SDRAIATA : near != null ? Atto.RIPOSO : now / 700 % 2 == 0 ? Atto.SDRAIATA : Atto.BRUCA);
		}
	}

	private static int manto(int x, int z) {
		return (int) Math.floorMod(CityHash.mix(x * 7L + z * 13L), (long) Fuga.MANTI);
	}

	private static AnimaleEntity corpo(ServerLevel city, AnimaleEntity was, double x, double y, double z, int coat) {
		if (was != null && !was.isRemoved()) {
			return was;
		}
		AnimaleEntity e = PersonaggiFeature.CANE.create(city, EntitySpawnReason.EVENT);
		if (e == null) {
			return null;
		}
		e.look(coat);
		e.snapTo(x, y, z, 0, 0);
		return city.addFreshEntity(e) ? e : null;
	}

	/** One runs away: where to is looked for aside. */
	private static void fugge(ServerLevel city, long day, Resident r, int number) {
		int x = r.home().doorX(), z = r.home().doorZ();
		CityRepository.Loaded l = CityRepository.ready(x, z);
		if (l == null) {
			return;
		}
		String who = r.id().toString();
		long year = Diario.anno(day), seed = CityHash.mix(x * 31L ^ z * 17L ^ year);
		scappa = CompletableFuture.supplyAsync(() -> {
			int[] at = Nascondiglio.cerca(l.data(), l.index(), x, z, seed);
			return new Fuga(year, number, who, (int) Math.floorMod(seed, (long) Fuga.NOMI), manto(x, z), x, z, at[0], at[1], false);
		}, Util.backgroundExecutor()).exceptionally(e -> null);
	}

	/** The one it belongs to writes, once: at night only to whoever is up, in the morning to everybody about. */
	private static void avvisa(ServerLevel city, Fuga f, long day, double hour) {
		Resident who = padrone(f);
		for (ServerPlayer p : city.players()) {
			String key = p.getUUID() + "/" + f.anno() + "/" + f.numero();
			if (who == null || Math.hypot(p.getX() - f.doorX(), p.getZ() - f.doorZ()) > 900 || DETTO.getOrDefault(key, -1L) >= 0 || SanSilvestro.di(day) == Fase.PRIMO && hour < 7) {
				continue;
			}
			DETTO.put(key, day);
			PhoneService.notify(p, Component.literal(who.fullName()), f.padrone(), Component.translatable(T + "sms", nome(f)));
			Agenda.segna(p, day, Math.min(23, hour + 0.5), T + "agenda", who.identity().firstName());
			if (p.containerMenu == p.inventoryMenu && !p.isPassenger()) {
				Pagine.mostra(p, KIND + ":" + f.numero());
			}
		}
	}

	private static void aCasa(ServerLevel city, Fuga f, ServerPlayer by, long day) {
		fughe.salva(city.getServer(), Fuga.con(fughe.di(city.getServer()), f.tornato()));
		NASCOSTI.remove(f.numero());
		Bilancio.segna(city.getServer(), day, Che.TORNATO, 1);
		if (by == null) {
			for (ServerPlayer p : city.players()) {
				if (DETTO.getOrDefault(p.getUUID() + "/" + f.anno() + "/" + f.numero(), -1L) >= 0) {
					PhoneService.notify(p, Component.literal(padrone(f) == null ? "" : padrone(f).fullName()), f.padrone(), Component.translatable(T + "da_solo", nome(f)));
				}
			}
		}
	}

	// ------------------------------------------------------------------ the one that hides, tick by tick

	static void passo(ServerLevel city, long day) {
		if (city.players().isEmpty() || fughe == null) {
			return;
		}
		long now = city.getGameTime();
		for (Fuga f : Fuga.di(fughe.di(city.getServer()), Diario.anno(day))) {
			Nascosto n = NASCOSTI.get(f.numero());
			if (f.casa() || city.players().stream().noneMatch(p -> Math.hypot(p.getX() - (n == null ? f.x() : n.x), p.getZ() - (n == null ? f.z() : n.z)) < 64)) {
				if (n != null) {
					NASCOSTI.remove(f.numero());
				}
				continue;
			}
			uno(city, f, NASCOSTI.computeIfAbsent(f.numero(), k -> {
				Nascosto fresh = new Nascosto();
				fresh.x = f.x() + 0.5;
				fresh.y = CityTerrain.standY(f.x(), f.z());
				fresh.z = f.z() + 0.5;
				return fresh;
			}), now, day);
		}
	}

	private static void uno(ServerLevel city, Fuga f, Nascosto n, long now, long day) {
		if (city.getChunkSource().getChunkNow((int) Math.floor(n.x) >> 4, (int) Math.floor(n.z) >> 4) == null) {
			return;
		}
		n.corpo = corpo(city, n.corpo, n.x, n.y, n.z, f.manto());
		if (n.corpo == null) {
			return;
		}
		if (n.segue != null) {
			segue(city, f, n, day);
			return;
		}
		ServerPlayer near = null;
		for (ServerPlayer p : city.players()) {
			near = !p.isSpectator() && p.distanceToSqr(n.x, n.y, n.z) < 81 && (near == null || p.distanceToSqr(n.x, n.y, n.z) < near.distanceToSqr(n.x, n.y, n.z)) ? p : near;
		}
		double far = near == null ? 99 : Math.sqrt(near.distanceToSqr(n.x, n.y, n.z));
		float yaw = near == null ? n.corpo.getYRot() : (float) Math.toDegrees(Math.atan2(-(near.getX() - n.x), near.getZ() - n.z));
		boolean gently = near != null && far < ACCANTO && near.isShiftKeyDown();
		n.accanto = gently ? n.accanto + 1 : Math.max(0, n.accanto - 2);
		n.corpo.trema(!gently || n.accanto < FIDUCIA / 2);
		n.corpo.keep(n.x, n.y, n.z, yaw, 6);
		n.corpo.act(near != null && far < 4.5 && !near.isShiftKeyDown() ? Atto.BELA : Atto.SDRAIATA);
		if (now % 130 == Math.floorMod(f.x(), 130L)) { // one hears it before one sees it
			city.playSound(null, n.corpo.blockPosition(), SilvestroSuoni.GUAITO, SoundSource.NEUTRAL, 0.9f, 0.95f + city.getRandom().nextFloat() * 0.15f);
		}
		if (near == null || now % 20 != 0) {
			return;
		}
		if (n.accanto >= FIDUCIA) {
			n.segue = near.getUUID();
			n.orma.clear();
			city.sendParticles(ParticleTypes.HEART, n.x, n.y + 0.9, n.z, 4, 0.25, 0.2, 0.25, 0);
			city.playSound(null, n.corpo.blockPosition(), PersonaggiFeature.ABBAIO, SoundSource.NEUTRAL, 0.8f, 1.25f);
			near.sendSystemMessage(Component.translatable(T + "fiducia", nome(f)).withStyle(ChatFormatting.GREEN));
			Pagine.portami(near, Component.translatable(T + "casa_sua", nome(f)), f.doorX(), f.doorZ());
		} else {
			near.sendOverlayMessage(Component.translatable(T + (gently ? "resta" : "trovato")).withStyle(gently ? ChatFormatting.AQUA : ChatFormatting.YELLOW));
		}
	}

	/** On somebody's heels, by the way they came. */
	private static void segue(ServerLevel city, Fuga f, Nascosto n, long day) {
		ServerPlayer p = city.getServer().getPlayerList().getPlayer(n.segue);
		double far = p == null || p.level() != city ? 99 : Math.hypot(p.getX() - n.x, p.getZ() - n.z);
		if (far > 48) { // too fast for it, or gone: back to its corner
			if (p != null) {
				p.sendSystemMessage(Component.translatable(T + "perso", nome(f)).withStyle(ChatFormatting.YELLOW));
			}
			NASCOSTI.remove(f.numero());
			n.corpo.discard();
			return;
		}
		if (n.orma.isEmpty() || Math.hypot(n.orma.peekLast()[0] - p.getX(), n.orma.peekLast()[2] - p.getZ()) > 0.4) {
			n.orma.addLast(new double[] {p.getX(), p.getY(), p.getZ()});
		}
		double left = far > 1.9 ? Math.min(0.34, 0.12 + far * 0.03) : 0;
		float yaw = n.corpo.getYRot();
		while (left > 0 && !n.orma.isEmpty()) {
			double[] to = n.orma.peekFirst();
			double dx = to[0] - n.x, dz = to[2] - n.z, d = Math.hypot(dx, dz);
			if (d <= left) {
				n.x = to[0];
				n.y = to[1];
				n.z = to[2];
				n.orma.removeFirst();
				left -= Math.max(d, 0.001);
				continue;
			}
			n.x += dx / d * left;
			n.z += dz / d * left;
			n.y += (to[1] - n.y) * Math.min(1, left / d);
			yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
			left = 0;
		}
		n.corpo.trema(false);
		n.corpo.keep(n.x, n.y, n.z, yaw, 24);
		n.corpo.act(Atto.RIPOSO);
		if (Math.hypot(p.getX() - f.doorX(), p.getZ() - f.doorZ()) < 6.5) {
			consegna(city, f, n, p, day);
		}
	}

	/** Before the door it knows: whoever it belongs to is already out on the step. */
	private static void consegna(ServerLevel city, Fuga f, Nascosto n, ServerPlayer p, long day) {
		aCasa(city, f, p, day);
		Annali.cambia(p, Diario::cane);
		Annali.stima(p, 2);
		city.sendParticles(ParticleTypes.HEART, n.x, n.y + 1, n.z, 8, 0.4, 0.3, 0.4, 0);
		city.playSound(null, n.corpo.blockPosition(), PersonaggiFeature.ABBAIO, SoundSource.NEUTRAL, 1.1f, 1.2f);
		ItemStack sweet = new ItemStack(BuiltInRegistries.ITEM.getValue(it.trapanimafia.core.TrapaniIds.id("cassatella")), 2);
		if (!p.getInventory().add(sweet)) {
			p.drop(sweet, false, net.minecraft.util.Prediction.SERVER_ONLY);
		}
		Resident who = padrone(f);
		CityRepository.Loaded l = CityRepository.at(f.doorX(), f.doorZ());
		int[] out = l == null ? null : CityTerrain.doorSide(l.data(), l.index(), f.doorX(), f.doorZ());
		if (who != null) {
			who.relation(p.getUUID()).changeAffinity(10);
			who.relation(p.getUUID()).changeTrust(6);
			ResidentsFeature.markDirty();
			CittadinoEntity e = out == null ? null : Custodi.tieni(city, "cane/" + f.numero(), who, out[0], CityTerrain.standY(out[0], out[1]), out[1], it.trapanimafia.armi.Largo.verso(p.getX() - out[0], p.getZ() - out[1]), null, null, null, null);
			if (e != null) {
				Mezzanotte.dice(e, "cane.grazie." + Math.floorMod(f.nome(), 3));
				e.gesture(Gesto.ABBRACCIA);
				e.face(p, 100);
			}
		}
		p.sendSystemMessage(Component.translatable(T + "tornato", nome(f)).withStyle(ChatFormatting.GREEN));
	}

	// ------------------------------------------------------------------ the poster

	/** The sheet one finds on the lamp posts. Pure. */
	static Pagina manifesto(Fuga f, String owner, String seen, String home) {
		int w = Disegno.LARGO, coat = new int[] {0xC08A4A, 0x4A4038, 0xE6DCC8}[f.manto() % 3], dark = new int[] {0x8A5E2E, 0x2C2620, 0xB8A98C}[f.manto() % 3];
		Disegno d = new Disegno(78).pieno(0, 0, w, 78, 0xF6F1E2).cornice(3, 3, w - 3, 75, 0xC8362E).pieno(8, 8, w - 8, 12, 0xC8362E);
		// a dog that looks at one with its head to one side
		d.pieno(74, 44, 108, 62, coat).pieno(76, 60, 82, 70, coat).pieno(99, 60, 105, 70, coat).poligono(coat, 106, 46, 118, 34, 121, 37, 110, 50).pieno(64, 26, 88, 46, coat).poligono(dark, 62, 24, 70, 24, 66, 42, 60, 40).poligono(dark, 84, 24,
				92, 24, 93, 41, 86, 42).pieno(70, 33, 73, 37, 0x14100C).pieno(80, 33, 83, 37, 0x14100C).pieno(71, 33, 72, 34, 0xFFFFFF).pieno(81, 33, 82, 34, 0xFFFFFF).pieno(72, 39, 81, 46, 0xF3E9D6).pieno(75, 38, 79, 41, 0x14100C);
		d.pieno(66, 45, 88, 48, 0x2E7DB8).pieno(76, 47, 79, 51, 0xE8C24A); // its collar
		for (int k = 0; k < 9; k++) { // the strips one tears off
			d.pieno(14 + 17 * k, 71, 28 + 17 * k, 75, k == 3 || k == 6 ? 0xD9D2BE : 0xFFFFFF);
		}
		Pagina.Penna q = new Pagina.Penna().titolo(Component.translatable(T + (f.casa() ? "titolo.casa" : "titolo"), nome(f))).disegno(d);
		if (f.casa()) {
			return q.buono(Component.translatable(T + "casa.testo", nome(f), owner)).pagina("cane_scappato");
		}
		return q.testo(Component.translatable(T + "testo", owner)).dato(Component.translatable(T + "visto"), Component.literal(seen.isBlank() ? "—" : seen)).dato(Component.translatable(T + "abita"), Component.literal(home.isBlank() ? "—" : home))
				.avviso(Component.translatable(T + "come")).tasto(Component.translatable(T + "portami"), KIND + ":visto").tasto(Component.translatable(T + "portami_casa"), KIND + ":casa").pagina("cane_scappato");
	}
}
