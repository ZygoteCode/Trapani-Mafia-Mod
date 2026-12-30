package it.trapanimafia.sanita;

import it.trapanimafia.core.ModLang;
import it.trapanimafia.core.Scelte;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.sanita.Reparti.Posto;
import it.trapanimafia.sanita.Reparti.Sala;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.gen.interior.Ospedale.Stanza;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * A shift in the wards (phase 27 [OS-39]): the round of the beds, lunch, a bell that rings, clean linen, somebody to be pushed on a stretcher from their bed to the X-rays and back, the questions of who comes in lost. Nothing of what a
 * nurse knows is done here: one is there, and does things for people. Server thread.
 */
final class TurnoCorsia {
	/** What there is to do. */
	enum Tipo {
		CONSEGNE, LETTI, PRANZO, CHIAMATA, BARELLA, BIANCHERIA, ACCOGLIENZA;

		String key() {
			return name().toLowerCase(Locale.ROOT);
		}
	}

	/** One thing to do: the points one goes to, {x, y, z}, one after the other; the words for the room. */
	record Compito(Tipo tipo, List<int[]> punti, List<Integer> stanze) {
		/** How many ticks somebody who does not run takes. */
		int attesi(double fromX, double fromY, double fromZ) {
			double way = 0, x = fromX, y = fromY, z = fromZ;
			for (int[] at : punti) {
				way += Math.abs(at[0] - x) + Math.abs(at[2] - z) + Math.abs(at[1] - y) * 6; // along the corridors, and the stairs
				x = at[0];
				y = at[1];
				z = at[2];
			}
			return (int) (way * 6.5) + 90 * punti.size() + 160;
		}
	}

	/** Somebody on a shift. */
	private static final class Turno {
		final Mestiere mestiere;
		final Presidio dove;
		final List<Compito> compiti;
		int k, punto, fermo, urti, sbagli, somma, attesi, domande;
		long da, urtato;
		BarellaEntity letto;
		boolean chiede;

		Turno(Mestiere m, Presidio where, List<Compito> what) {
			mestiere = m;
			dove = where;
			compiti = what;
		}
	}

	private static final Map<UUID, Turno> TURNI = new HashMap<>();
	private static final double VICINO = 2.3;
	/** How long one stays by somebody; how far away the shift is over. */
	private static final int RESTA = 30;
	private static final double LONTANO = 150;
	/** The questions of who comes in lost, and where each is sent. */
	static final Stanza[][] DOMANDE = {{Stanza.PRELIEVI, Stanza.CUP, Stanza.BAR}, {Stanza.CUP, Stanza.CAPPELLA, Stanza.RADIOLOGIA}, {Stanza.BAR, Stanza.TRIAGE, Stanza.CUP}, {Stanza.RADIOLOGIA, Stanza.PRELIEVI, Stanza.VOLONTARI}, {Stanza.CAPPELLA, Stanza.BAR, Stanza.TRIAGE}, {Stanza.TRIAGE, Stanza.CUP, Stanza.BAR}};

	private TurnoCorsia() {
	}

	static void clear() {
		TURNI.clear();
	}

	static boolean di(UUID who) {
		return TURNI.containsKey(who);
	}

	// ------------------------------------------------------------------ what there is to do

	private static int[] presso(Posto at) {
		int[] by = at.davanti(1);
		return new int[] {by[0], at.y(), by[1]};
	}

	private static int[] mezzo(Sala s) {
		return s.lavora().isEmpty() ? new int[] {s.x(), s.y(), s.z()} : presso(s.lavora().getFirst());
	}

	/** The things to do in a shift, in a ward of a hospital. Pure. */
	static List<Compito> compiti(List<Sala> rooms, Mestiere m, long seed, double hour) {
		List<String> wards = rooms.stream().filter(s -> s.stanza() == Stanza.DEGENZA && !s.pezzi("letto_ospedale").isEmpty()).map(Sala::reparto).distinct().sorted().toList();
		if (wards.isEmpty()) {
			return List.of();
		}
		String ward = wards.get((int) Math.floorMod(CityHash.mix(seed), (long) wards.size()));
		List<int[]> beds = new ArrayList<>();
		List<Integer> numbers = new ArrayList<>();
		for (Sala s : rooms) {
			if (s.stanza() == Stanza.DEGENZA && s.reparto().equals(ward)) {
				for (Posto bed : s.pezzi("letto_ospedale")) {
					beds.add(presso(bed));
					numbers.add(s.numero());
				}
			}
		}
		Sala desk = rooms.stream().filter(s -> s.stanza() == Stanza.INFERMIERI && s.reparto().equals(ward)).findFirst().orElse(rooms.stream().filter(s -> s.stanza() == Stanza.INFERMIERI).findFirst().orElse(null));
		int[] home = desk == null ? beds.getFirst() : mezzo(desk);
		int homeNumber = desk == null ? numbers.getFirst() : desk.numero();
		Sala rays = primo(rooms, Stanza.RADIOLOGIA, home), store = primo(rooms, Stanza.DEPOSITO, home), door = rooms.stream().filter(s -> s.stanza() == Stanza.TRIAGE).findFirst().orElse(null);
		List<Compito> out = new ArrayList<>();
		out.add(new Compito(Tipo.CONSEGNE, List.of(home), List.of(homeNumber)));
		boolean lunch = hour >= 11 && hour < 14 || hour >= 18 && hour < 20;
		Tipo[] order = m.id().equals(Mestiere.OSS) ? new Tipo[] {lunch ? Tipo.PRANZO : Tipo.LETTI, Tipo.BARELLA, Tipo.BIANCHERIA, Tipo.CHIAMATA, Tipo.LETTI} : new Tipo[] {Tipo.LETTI, Tipo.CHIAMATA, lunch ? Tipo.PRANZO : Tipo.ACCOGLIENZA, Tipo.LETTI, Tipo.CHIAMATA, Tipo.ACCOGLIENZA};
		for (int n = 0; out.size() < m.quanti() && n < order.length * 2; n++) {
			Tipo what = order[n % order.length];
			int from = (int) Math.floorMod(CityHash.mix(seed + n * 977L), (long) beds.size());
			List<int[]> points = new ArrayList<>();
			List<Integer> where = new ArrayList<>();
			switch (what) {
				case LETTI, PRANZO -> {
					if (what == Tipo.PRANZO) {
						points.add(home);
						where.add(homeNumber);
					}
					for (int k = 0; k < Math.min(4, beds.size()); k++) {
						points.add(beds.get((from + k) % beds.size()));
						where.add(numbers.get((from + k) % beds.size()));
					}
				}
				case CHIAMATA -> {
					points.add(beds.get(from));
					where.add(numbers.get(from));
				}
				case BARELLA -> {
					if (rays != null) {
						points.addAll(List.of(beds.get(from), mezzo(rays), beds.get(from)));
						where.addAll(List.of(numbers.get(from), rays.numero(), numbers.get(from)));
					}
				}
				case BIANCHERIA -> {
					if (store != null) {
						points.addAll(List.of(new int[] {store.x(), store.y(), store.z()}, beds.get(from), beds.get((from + beds.size() / 2) % beds.size())));
						where.addAll(List.of(store.numero(), numbers.get(from), numbers.get((from + beds.size() / 2) % beds.size())));
					}
				}
				case ACCOGLIENZA -> {
					if (door != null) {
						points.add(mezzo(door));
						where.add(door.numero());
					}
				}
				default -> {
				}
			}
			if (!points.isEmpty()) {
				out.add(new Compito(what, List.copyOf(points), List.copyOf(where)));
			}
		}
		return List.copyOf(out);
	}

	private static Sala primo(List<Sala> rooms, Stanza what, int[] near) {
		return rooms.stream().filter(s -> s.stanza() == what).min(java.util.Comparator.comparingDouble(s -> Math.hypot(s.x() - near[0], s.z() - near[2]) + Math.abs(s.y() - near[1]) * 6)).orElse(null);
	}

	/** The marks of a thing done, from 0 to 100. Pure. */
	static int voto(int ticks, int expected, int jolts, int wrong) {
		double late = Math.max(0, ticks / (double) Math.max(1, expected) - 1);
		return (int) Math.clamp(Math.round(100 - late * 55 - jolts * 6 - wrong * 18), 20, 100);
	}

	// ------------------------------------------------------------------ the shift

	static void inizia(ServerPlayer p, ServerLevel city, Mestiere m, Presidio where) {
		List<Compito> what = compiti(Reparti.sale(where), m, p.getUUID().getLeastSignificantBits() ^ city.getGameTime(), Cure.ora(p));
		if (what.isEmpty()) {
			Carriere.dice(p, ChatFormatting.GRAY, "no.luogo.corsia");
			return;
		}
		Turno t = new Turno(m, where, what);
		TURNI.put(p.getUUID(), t);
		Carriere.dice(p, ChatFormatting.AQUA, "corsia.inizio", what.size());
		comincia(p, t);
	}

	static void smette(ServerPlayer p) {
		Turno t = TURNI.get(p.getUUID());
		if (t != null) {
			finisce(p, t, true);
		}
	}

	private static void comincia(ServerPlayer p, Turno t) {
		Compito c = t.compiti.get(t.k);
		t.punto = t.fermo = t.urti = t.sbagli = t.domande = 0;
		t.chiede = false;
		t.da = p.level().getGameTime();
		t.attesi = c.attesi(p.getX(), p.getY(), p.getZ());
		Carriere.dice(p, ChatFormatting.AQUA, "compito." + c.tipo.key(), t.k + 1, t.compiti.size());
		guida(p, c, 0);
		if (c.tipo == Tipo.CHIAMATA) {
			Accoglienza.suono(p, SanitaSuoni.CHIAMATA, 0.9f);
		}
	}

	private static void guida(ServerPlayer p, Compito c, int k) {
		int[] at = c.punti.get(k);
		Pagine.portami(p, Carriere.t("stanza", c.stanze.get(k)), at[0], at[2]);
	}

	/** Every tick: the stretcher goes before who pushes it; every five the rest. */
	static void tick(ServerLevel city) {
		for (Map.Entry<UUID, Turno> e : List.copyOf(TURNI.entrySet())) {
			ServerPlayer p = city.getServer().getPlayerList().getPlayer(e.getKey());
			Turno t = e.getValue();
			if (p == null || p.level() != city) {
				posa(t);
				TURNI.remove(e.getKey());
				continue;
			}
			if (t.letto != null) {
				spinge(city, p, t);
			}
			if (city.getGameTime() % 5 == 0) {
				passo(city, p, t);
			}
		}
	}

	private static void passo(ServerLevel city, ServerPlayer p, Turno t) {
		if (Math.hypot(p.getX() - t.dove.x(), p.getZ() - t.dove.z()) > LONTANO) {
			Carriere.dice(p, ChatFormatting.YELLOW, "corsia.via");
			finisce(p, t, true);
			return;
		}
		if (t.chiede) {
			return;
		}
		Compito c = t.compiti.get(t.k);
		int[] at = c.punti.get(t.punto);
		double far = Math.hypot(p.getX() - at[0] - 0.5, p.getZ() - at[2] - 0.5);
		int storeys = (int) Math.round((at[1] - p.getY()) / 4.5);
		boolean there = far < (t.letto == null ? VICINO : VICINO + 1) && Math.abs(p.getY() - at[1]) < 2.2;
		t.fermo = there ? t.fermo + 5 : 0;
		if (city.getGameTime() % 20 == 0) {
			p.sendOverlayMessage(there ? Carriere.t("corsia.resta") : storeys != 0 ? Carriere.t(storeys > 0 ? "corsia.sali" : "corsia.scendi", Carriere.t("stanza", c.stanze.get(t.punto)), Math.abs(storeys)) : Carriere.t("corsia.vai", Carriere.t("stanza", c.stanze.get(t.punto)), t.punto + 1, c.punti.size(), (int) far));
		}
		if (t.fermo < RESTA) {
			return;
		}
		t.fermo = 0;
		if (c.tipo == Tipo.ACCOGLIENZA) {
			domanda(p, t);
			return;
		}
		parla(city, p, c.tipo, t.punto, at);
		if (c.tipo == Tipo.BARELLA) {
			if (t.punto == 0) {
				carica(city, p, t, at);
			} else if (t.punto == 2) {
				posa(t);
			}
		}
		t.punto++;
		if (t.punto >= c.punti.size()) {
			fatto(p, t);
		} else {
			guida(p, c, t.punto);
		}
	}

	/** Whoever is in the bed, or at the desk, says something. */
	private static void parla(ServerLevel city, ServerPlayer p, Tipo what, int point, int[] at) {
		String key = Carriere.K + "dice." + what.key() + "." + Math.floorMod(at[0] * 31 + at[2] * 17 + city.getGameTime() / 400, 3L);
		CittadinoEntity near = city.getEntitiesOfClass(CittadinoEntity.class, new AABB(new BlockPos(at[0], at[1], at[2])).inflate(3.2)).stream().min(java.util.Comparator.comparingDouble(e -> e.distanceToSqr(at[0] + 0.5, at[1], at[2] + 0.5))).orElse(null);
		if (near != null) {
			near.say(ModLang.text(ModLang.SICILIAN, key), ModLang.text(ModLang.ITALIAN, key), ModLang.text(ModLang.ENGLISH, key), 80);
		}
		p.sendSystemMessage(Component.translatable(key).withStyle(ChatFormatting.WHITE));
	}

	// ------------------------------------------------------------------ the stretcher

	private static void carica(ServerLevel city, ServerPlayer p, Turno t, int[] at) {
		BarellaEntity bed = BarellaEntity.TIPO.create(city, EntitySpawnReason.EVENT);
		if (bed == null) {
			return;
		}
		bed.snapTo(p.getX(), p.getY(), p.getZ(), p.getYRot(), 0);
		bed.come(BarellaEntity.Come.ALTA);
		bed.copri(true);
		bed.resta();
		city.addFreshEntity(bed);
		t.letto = bed;
		Resident who = Custodi.scegli("barella/" + at[0] + "/" + at[2], at[0], at[2], 4_000, r -> r.faction.isEmpty() && r.identity().age() >= 50);
		if (who != null) {
			ResidentsFeature.director().carry(city, who, bed, 6_000);
		}
		Carriere.dice(p, ChatFormatting.GRAY, "barella.spingi");
	}

	/** It rolls before who pushes it; where there is a wall it stops, and whoever lies on it says so. */
	private static void spinge(ServerLevel city, ServerPlayer p, Turno t) {
		double a = Math.toRadians(p.getYRot()), fx = -Math.sin(a), fz = Math.cos(a), ahead = 1.55;
		for (; ahead > 0.35; ahead -= 0.4) {
			BlockPos to = BlockPos.containing(p.getX() + fx * (ahead + 0.85), p.getY() + 0.6, p.getZ() + fz * (ahead + 0.85));
			if (city.getBlockState(to).getCollisionShape(city, to).isEmpty()) {
				break;
			}
		}
		if (ahead < 1.1 && p.getDeltaMovement().horizontalDistance() > 0.09 && city.getGameTime() - t.urtato > 60) {
			t.urtato = city.getGameTime();
			t.urti++;
			String key = Carriere.K + "barella.urto." + t.urti % 3;
			p.sendSystemMessage(Component.translatable(key).withStyle(ChatFormatting.YELLOW));
		}
		t.letto.porta(p.getX() + fx * ahead, p.getY(), p.getZ() + fz * ahead, net.minecraft.util.Mth.rotLerp(0.35f, t.letto.getYRot(), p.getYRot() + 180f));
		if (city.getGameTime() % 32 == 0 && p.getDeltaMovement().horizontalDistance() > 0.04) {
			city.playSound(null, t.letto, SanitaSuoni.RUOTE, SoundSource.NEUTRAL, 0.5f, 1f);
		}
	}

	private static void posa(Turno t) {
		if (t.letto != null) {
			for (var e : List.copyOf(t.letto.getPassengers())) {
				e.stopRiding();
				if (e instanceof CittadinoEntity c) {
					c.discard(); // in their bed again: it is the ward that keeps them from here
				}
			}
			t.letto.discard();
			t.letto = null;
		}
	}

	// ------------------------------------------------------------------ who comes in lost

	private static void domanda(ServerPlayer p, Turno t) {
		t.chiede = true;
		int q = (int) Math.floorMod(CityHash.mix(t.da + t.domande * 131L), (long) DOMANDE.length), n = t.domande;
		List<Stanza> names = new ArrayList<>(List.of(DOMANDE[q]));
		java.util.Collections.rotate(names, (int) Math.floorMod(t.da + n, 3L));
		List<Scelte.Opzione> out = new ArrayList<>();
		names.add(null); // who does not know says so, and asks a colleague: nobody is sent about the hospital at random
		for (Stanza s : names) {
			out.add(new Scelte.Opzione(s == null ? Carriere.t("accoglienza.non_so") : Component.translatable("trapani_mafia.ospedale.luogo." + s.name().toLowerCase(Locale.ROOT)), w -> {
				Turno now = TURNI.get(w.getUUID());
				if (now != t || !t.chiede || t.domande != n) {
					return;
				}
				boolean right = s == DOMANDE[q][0];
				t.sbagli += right ? 0 : 1;
				Carriere.dice(w, right ? ChatFormatting.GREEN : ChatFormatting.YELLOW, right ? "accoglienza.giusto." + n % 3 : s == null ? "accoglienza.non_so.dopo" : "accoglienza.sbagliato");
				t.domande++;
				if (t.domande < 3) {
					domanda(w, t);
				} else {
					t.chiede = false;
					fatto(w, t);
				}
			}, s == null));
		}
		Scelte.chiedi(p, Carriere.t("accoglienza.titolo"), Carriere.t("accoglienza." + q), out);
	}

	// ------------------------------------------------------------------ the end

	private static void fatto(ServerPlayer p, Turno t) {
		int mark = voto((int) (p.level().getGameTime() - t.da), t.attesi, t.urti, t.sbagli);
		t.somma += mark;
		Carriere.dice(p, ChatFormatting.GREEN, mark >= 80 ? "compito.bene" : "compito.fatto");
		t.k++;
		if (t.k >= t.compiti.size()) {
			finisce(p, t, false);
		} else {
			comincia(p, t);
		}
	}

	private static void finisce(ServerPlayer p, Turno t, boolean early) {
		posa(t);
		TURNI.remove(p.getUUID());
		if (t.k == 0) {
			Carriere.dice(p, ChatFormatting.GRAY, "corsia.niente");
			return;
		}
		Carriere.smonta(p, t.mestiere, t.somma / t.compiti.size());
	}
}
