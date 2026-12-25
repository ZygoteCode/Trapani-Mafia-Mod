package it.trapanimafia.provincia.pompieri;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.CityWeather;
import it.trapanimafia.core.provincia.Tempo;
import it.trapanimafia.personaggi.Accessorio;
import it.trapanimafia.personaggi.CitizenAccessories;
import it.trapanimafia.personaggi.PersonaggiFeature;
import it.trapanimafia.personaggi.fauna.AnimaleEntity;
import it.trapanimafia.personaggi.fauna.AnimaleEntity.Atto;
import it.trapanimafia.provincia.fuoco.PilotaDrone;
import it.trapanimafia.provincia.pompieri.Pompieri.Chiamata;
import it.trapanimafia.provincia.pompieri.Pompieri.Stato;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.Paesani;
import it.trapanimafia.usi.Usi;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.live.Pieces;
import it.trapanimafia.world.live.SetUps;
import it.trapanimafia.world.signals.Premises;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.state.BlockState;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Somebody who has not come home from the country (phase 26 [VF-28, VF-48]). The table with the map: what people know, and the side to begin from. Then the dog, that has smelt the scarf: it goes ahead, waits for who follows, sits down by what
 * has been left on the way, and at the end there is somebody who waves. One walks back together, a blanket on the shoulders. Who does not go loses nothing: the crew goes by itself, and always finds them. Server thread.
 */
final class Dispersi {
	private enum Fase {
		/** At the table; the dog goes; it has found a thing; it has found them; they walk back; they are at the trucks. */
		PIANO, TRACCIA, INDIZIO, TROVATO, RITORNO, SALVO
	}

	private static final String K = Pompieri.K + "ricerca.";
	/** How near who follows is for the dog to run, how far for it to wait; how far a joined player may be; for how many seconds. */
	private static final double PRESSO = 5.5, ATTENDE = 13, PERSO = 72;
	private static final int SOLI = 45, PAZIENZA = 35;
	/** For how many ticks the drone is up; how high. */
	private static final int VOLO = 440;
	private static final double QUOTA = 17;
	/** How far from the table the middle of each side is, for who looks at it from above. */
	private static final int ZONA = 88;

	private final Ricerca.Chi chi;
	private Ricerca via;
	private boolean cercata, preso;
	private Fase fase = Fase.PIANO;
	private long da, volo = Long.MIN_VALUE;
	private int tratto, annusa, soli;
	/** How far along its stretch the dog is, where it stops next to smell; on the way back, how far it still has to go. */
	private double s, prossima = 9, resta;
	private UUID persona, porta;
	private String nome = "";
	private int anni;
	private final Set<UUID> conNoi = new HashSet<>();
	private final Map<UUID, Long> sbaglio = new HashMap<>();
	/** Whether the drone has told what it has seen. */
	private boolean guardato;
	/** The flight of who pilots it, while it lasts; the sides that have been looked at. */
	private PilotaDrone.Missione guidato;
	private final Set<Ricerca.Lato> guardati = java.util.EnumSet.noneOf(Ricerca.Lato.class);
	private AnimaleEntity cane, drone;

	private Dispersi(long day) {
		chi = Ricerca.Chi.di(Tempo.mese(day));
	}

	static Dispersi di(Posto p, long clock) {
		return p.caso() == Caso.DISPERSO ? new Dispersi(CityCalendar.day(clock)) : null;
	}

	// ------------------------------------------------------------------ the mod

	static void register() {
		Pagine.register("vvf_ricerca", new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				Chiamata c = chiamata(about);
				return c == null || c.lavoro.passo() != 0 ? Pagina.VUOTA : PaginaRicerca.di(c.ricerca.chi, c.ricerca.nome, c.ricerca.anni, c.ricerca.via, c.ricerca.guardato, vento((ServerLevel) p.level()));
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				Chiamata c = chiamata(about);
				for (Ricerca.Lato l : Ricerca.Lato.values()) {
					if (c != null && l.id().equals(action) && c.lavoro.passo() == 0 && c.far(p) < 14) {
						c.ricerca.sceglie(p, c, l);
					}
				}
			}
		});
		Usi.on((p, city, pos, state) -> {
			Chiamata c = Pompieri.ATTIVE.stream().filter(o -> o.ricerca != null && o.far(p) < 200 && o.ricerca.indizio(city, o, pos, p)).findFirst().orElse(null);
			return c != null;
		}, java.util.Arrays.stream(Ricerca.Chi.values()).flatMap(w -> w.indizi.stream()).distinct().toArray(String[]::new));
		Usi.on((p, city, pos, state) -> {
			Chiamata c = Pompieri.ATTIVE.stream().filter(o -> o.ricerca != null && o.far(p) < 16).findFirst().orElse(null);
			if (c != null && Pompieri.volontario(p) && PilotaDrone.puo(p) && c.ricerca.pronto(c) && !vento(city)) {
				Pagine.mostra(p, "vvf_drone:" + c.id); // who has done the course may fly it
			} else if (c != null) {
				c.ricerca.decolla(p, city, c);
			}
			return c != null;
		}, "drone_vvf");
		Pagine.register("vvf_drone", new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				Chiamata c = chiamata(about);
				return c == null || !c.ricerca.pronto(c) ? Pagina.VUOTA : PaginaRicerca.drone();
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				Chiamata c = chiamata(about);
				if (c == null || !c.ricerca.pronto(c) || c.far(p) > 20 || !Pompieri.volontario(p)) {
					return;
				}
				if (action.equals("solo")) {
					c.ricerca.decolla(p, (ServerLevel) p.level(), c);
				} else if (action.equals("pilota") && PilotaDrone.puo(p) && !vento((ServerLevel) p.level())) {
					Pagine.chiudi(p);
					c.ricerca.pilota(p, c);
				}
			}
		});
		UseEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
			if (hand != InteractionHand.MAIN_HAND || !(player instanceof ServerPlayer p) || !(entity instanceof CittadinoEntity e)) {
				return InteractionResult.PASS;
			}
			for (Chiamata c : Pompieri.ATTIVE) {
				if (c.ricerca != null && e.residentId().equals(c.ricerca.persona) && c.ricerca.trova(p, e, c)) {
					return InteractionResult.SUCCESS;
				}
			}
			return InteractionResult.PASS;
		});
	}

	private static Chiamata chiamata(String id) {
		return Pompieri.ATTIVE.stream().filter(c -> c.ricerca != null && c.ricerca.via != null && String.valueOf(c.id).equals(id) && c.stato == Stato.AL_LAVORO).findFirst().orElse(null);
	}

	/** The ground as it is: something to stand on, room for the legs and for the head, no water. */
	private static Ricerca.Suolo suolo(ServerLevel city) {
		BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
		Ricerca.Suolo real = (x, z) -> {
			if (city.getChunkSource().getChunkNow(x >> 4, z >> 4) == null) {
				return Ricerca.NO;
			}
			int y = CityTerrain.standY(x, z);
			BlockState under = city.getBlockState(at.set(x, y - 1, z));
			if (!under.getFluidState().isEmpty() || under.getCollisionShape(city, at).isEmpty()) {
				return Ricerca.NO;
			}
			BlockState feet = city.getBlockState(at.set(x, y, z));
			if (!feet.getFluidState().isEmpty() || !feet.getCollisionShape(city, at).isEmpty() && feet.getCollisionShape(city, at).max(Direction.Axis.Y) > 0.6) {
				return Ricerca.NO;
			}
			return city.getBlockState(at.set(x, y + 1, z)).getCollisionShape(city, at).isEmpty() ? y : Ricerca.NO;
		};
		return new Ricerca.Suolo() {
			@Override
			public int y(int x, int z) {
				return real.y(x, z);
			}

			@Override
			public boolean fuorimano(int x, int z) {
				CityRepository.Loaded data = CityRepository.ready(x, z);
				return data == null || Posto.fuorimano(data, x, z);
			}
		};
	}

	// ------------------------------------------------------------------ the table, the drone, the dog

	/** Whether the clock of the crew stands still: somebody reads the map; somebody goes with the dog. */
	boolean piano(ServerLevel city, Chiamata c, long now) {
		int step = c.lavoro.passo();
		if (step == 0) {
			return via != null && now / 20 % 3 != 0 && city.players().stream().anyMatch(p -> c.far(p) < 9);
		}
		return step == 1 && !conNoi.isEmpty() && fase != Fase.SALVO;
	}

	/** A click on the map: the sheet, as long as nobody has chosen. @return whether there is one */
	boolean mappa(ServerPlayer p, Chiamata c) {
		if (via == null || c.lavoro.passo() != 0) {
			return false;
		}
		Pagine.mostra(p, "vvf_ricerca:" + c.id);
		return true;
	}

	private void sceglie(ServerPlayer p, Chiamata c, Ricerca.Lato side) {
		long now = p.level().getGameTime();
		if (now < sbaglio.getOrDefault(p.getUUID(), Long.MIN_VALUE)) {
			p.sendOverlayMessage(Component.translatable(K + "aspetta").withStyle(ChatFormatting.YELLOW));
			return;
		}
		if (side != via.giusto()) {
			sbaglio.put(p.getUUID(), now + 160);
			p.sendSystemMessage(Component.translatable(K + "sbagliato", Component.translatable(K + "a." + side.id())).withStyle(ChatFormatting.YELLOW));
			return;
		}
		c.lavoro.mani.merge(p.getUUID(), 2, Integer::sum);
		c.lavoro.avanza(999);
		p.sendSystemMessage(Component.translatable(K + "giusto").withStyle(ChatFormatting.GREEN));
	}

	/** Somebody comes along: the dog has smelt the scarf, and goes. @return whether there is a trail */
	boolean parte(ServerPlayer p, Chiamata c) {
		if (via == null || c.lavoro.passo() != 1 || fase == Fase.SALVO) {
			return false;
		}
		if (conNoi.isEmpty() && fase == Fase.PIANO) {
			fase = Fase.TRACCIA;
			tratto = 0;
			s = 0;
		}
		if (conNoi.add(p.getUUID())) {
			soli = 0;
			c.lavoro.mani.merge(p.getUUID(), 2, Integer::sum);
			p.level().playSound(null, p.blockPosition(), PersonaggiFeature.ABBAIO, SoundSource.NEUTRAL, 1f, 1.1f);
			p.sendSystemMessage(Component.translatable(K + "parte").withStyle(ChatFormatting.GREEN));
		} else {
			p.sendOverlayMessage(Component.translatable(K + "dietro").withStyle(ChatFormatting.YELLOW));
		}
		return true;
	}

	private static boolean vento(ServerLevel city) {
		return CityWeather.of(CityCalendar.day(city.getOverworldClockTime())) == CityWeather.Wind.MAESTRALE;
	}

	/** Whether the drone is on its pad, and there is still something for it to see. */
	private boolean pronto(Chiamata c) {
		return via != null && guidato == null && volo == Long.MIN_VALUE && c.stato == Stato.AL_LAVORO && c.lavoro.passo() == 0;
	}

	/** Somebody flies it: the four sides of the map, to be looked at from above. Over three of them there are only rabbits; over the right one the trees are too thick to tell. */
	private void pilota(ServerPlayer p, Chiamata c) {
		Scena.Cosa pad = pedana(c);
		guidato = new PilotaDrone.Missione() {
			@Override
			public int[] pedana() {
				return new int[] {pad.x(), pad.z()};
			}

			@Override
			public List<PilotaDrone.Bersaglio> bersagli(long now) {
				List<PilotaDrone.Bersaglio> all = new java.util.ArrayList<>();
				for (Ricerca.Lato l : Ricerca.Lato.values()) {
					int x = c.posto.x() + l.dx * ZONA, z = c.posto.z() + l.dz * ZONA;
					boolean here = l == via.giusto();
					all.add(new PilotaDrone.Bersaglio(PilotaDrone.ZONA, (byte) (l.ordinal() + 1), x + 0.5f, CityTerrain.standY(x, z), z + 0.5f, !guardati.contains(l) ? PilotaDrone.IGNOTA : here ? PilotaDrone.GENTE : PilotaDrone.VUOTA, (byte) (here ? 0 : 1), (short) -1));
				}
				for (var v : c.mezzi.presenti()) {
					all.add(new PilotaDrone.Bersaglio(PilotaDrone.MEZZO, (byte) 0, (float) v.getX(), (float) v.getY(), (float) v.getZ(), (byte) 0, (byte) 0, (short) -1));
				}
				return all;
			}

			@Override
			public void visto(ServerPlayer who, byte che, int numero, double x, double z, long now) {
				if (che != PilotaDrone.ZONA || numero < 1 || numero > Ricerca.Lato.values().length || !guardati.add(Ricerca.Lato.values()[numero - 1])) {
					return;
				}
				if (Ricerca.Lato.values()[numero - 1] == via.fatti().getLast().lato()) {
					vede((ServerLevel) who.level(), c);
				}
			}

			@Override
			public void tornato(long now) {
				guidato = null; // whoever wants may send it up again
			}
		};
		c.lavoro.mani.merge(p.getUUID(), 1, Integer::sum);
		PilotaDrone.parte(p, guidato);
	}

	/** What the drone had to see, it has seen: the side nobody could speak for. */
	private void vede(ServerLevel city, Chiamata c) {
		guardato = true;
		for (ServerPlayer p : city.players()) {
			if (c.far(p) < 20) {
				p.sendSystemMessage(Component.translatable(K + "drone.visto", Component.translatable(K + "a." + via.fatti().getLast().lato().id())).withStyle(ChatFormatting.AQUA));
			}
		}
	}

	/** The drone goes up, unless the wind is too strong: it sees the side nobody can speak for. */
	private void decolla(ServerPlayer p, ServerLevel city, Chiamata c) {
		boolean wind = vento(city);
		if (wind || !pronto(c)) {
			p.sendOverlayMessage(Component.translatable(K + (wind ? "drone.vento" : "drone.no")).withStyle(ChatFormatting.YELLOW));
			return;
		}
		volo = city.getGameTime();
		c.lavoro.mani.merge(p.getUUID(), 1, Integer::sum);
		p.sendOverlayMessage(Component.translatable(K + "drone.parte").withStyle(ChatFormatting.GREEN));
	}

	/** A click on something that was left on the way. @return whether it was of this search */
	private boolean indizio(ServerLevel city, Chiamata c, BlockPos pos, ServerPlayer p) {
		if (via == null) {
			return false;
		}
		for (int k = 0; k < Ricerca.TRATTI - 1; k++) {
			int[] at = via.tratti().get(k).getLast();
			if (Math.abs(at[0] - pos.getX()) <= 1 && Math.abs(at[2] - pos.getZ()) <= 1) {
				if (fase == Fase.INDIZIO && tratto == k) {
					raccoglie(city, c, p);
				} else {
					p.sendOverlayMessage(Component.translatable(K + "lascia").withStyle(ChatFormatting.YELLOW)); // the dog has to come first
				}
				return true;
			}
		}
		return false;
	}

	private void raccoglie(ServerLevel city, Chiamata c, ServerPlayer p) {
		Component said = Component.translatable(K + "trovato." + chi.name().toLowerCase(java.util.Locale.ROOT) + "." + tratto).withStyle(ChatFormatting.AQUA);
		dice(city, said, p == null ? Component.translatable(K + "conduttore") : null);
		if (p != null) {
			c.lavoro.mani.merge(p.getUUID(), 2, Integer::sum);
		}
		int[] at = via.tratti().get(tratto).getLast();
		city.playSound(null, new BlockPos(at[0], at[1], at[2]), SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.7f, 0.8f);
		SetUps.toglie(nome(c, tratto));
		tratto++;
		s = 0;
		prossima = 9;
		fase = Fase.TRACCIA;
		da = city.getGameTime();
	}

	private static String nome(Chiamata c, int k) {
		return c.key() + "/indizio/" + k;
	}

	private void dice(ServerLevel city, Component what, Component who) {
		for (UUID id : conNoi) {
			ServerPlayer p = city.getServer().getPlayerList().getPlayer(id);
			if (p != null) {
				if (who != null) {
					p.sendSystemMessage(who.copy().withStyle(ChatFormatting.GRAY));
				}
				p.sendSystemMessage(what);
			}
		}
	}

	/** Who is lost, found: they get up and come along. */
	private boolean trova(ServerPlayer p, CittadinoEntity e, Chiamata c) {
		if (fase != Fase.TROVATO && !(fase == Fase.TRACCIA && tratto == Ricerca.TRATTI - 1 && p.distanceTo(e) < 6)) {
			return false; // at the trucks they talk as anybody else does
		}
		fase = Fase.RITORNO;
		tratto = Ricerca.TRATTI - 1;
		s = via.lungo(tratto);
		resta = via.tutto();
		porta = p.getUUID();
		conNoi.add(p.getUUID());
		da = p.level().getGameTime();
		c.lavoro.mani.merge(p.getUUID(), 3, Integer::sum);
		e.follow(p, 1.05, 200);
		CitizenAccessories.part(e, null, Accessorio.COPERTA_SPALLE, null, null, null);
		p.level().playSound(null, e.blockPosition(), SoundEvents.ARMOR_EQUIP_LEATHER.value(), SoundSource.PLAYERS, 0.8f, 0.8f);
		p.sendSystemMessage(Component.translatable(K + "dice." + chi.name().toLowerCase(java.util.Locale.ROOT), nome).withStyle(ChatFormatting.GREEN));
		p.sendSystemMessage(Component.translatable(K + "indietro").withStyle(ChatFormatting.GRAY));
		return true;
	}

	// ------------------------------------------------------------------ second by second

	void secondo(ServerLevel city, Chiamata c, long now) {
		boolean at = c.stato == Stato.AL_LAVORO, over = c.stato == Stato.VIA;
		int step = at ? c.lavoro.passo() : over ? 9 : 0;
		if (!cercata && (at || c.stato == Stato.IN_ARRIVO)) {
			prepara(city, c);
		}
		if (via == null) {
			return;
		}
		for (int k = 0; k < Ricerca.TRATTI - 1; k++) { // what is on the way, until somebody takes it
			int[] p = via.tratti().get(k).getLast();
			int n = k;
			if (at && step <= 1 && (fase == Fase.PIANO || tratto <= k && fase != Fase.RITORNO && fase != Fase.SALVO)) {
				SetUps.add(new SetUps.SetUp(nome(c, k), p[0], p[2], 0, 24, () -> new Pieces().add(chi.indizi.get(n), p[0], p[1], p[2], (p[0] + p[2]) & 3).blocks()));
			} else {
				SetUps.toglie(nome(c, k));
			}
		}
		Scena.Cosa pad = pedana(c);
		if (vola(now)) {
			SetUps.add(new SetUps.SetUp(c.key() + "/pedana", pad.x(), pad.z(), 0, 24, () -> new Pieces().add("pedana_drone", pad.x(), pad.y(), pad.z(), pad.way()).blocks()));
		} else {
			SetUps.toglie(c.key() + "/pedana");
		}
		if (at && step == 1 && !conNoi.isEmpty()) {
			insieme(city, c, now);
		}
		persona(city, c, now, step, over);
	}

	/** The trail, and who it is: once, as soon as the ground can be looked at. */
	private void prepara(ServerLevel city, Chiamata c) {
		cercata = true;
		Posto p = c.posto;
		via = Ricerca.di(suolo(city), p.x() + p.wx() * 2, p.z() + p.wz() * 2, p.wx(), p.wz(), Posto.seme(p.x(), p.z()));
		int from = chi == Ricerca.Chi.SENTIERO ? 24 : 58;
		for (Resident r : Paesani.neighbours(p.x(), p.z(), 1_500, r -> r.faction.isEmpty() && !r.profession().lawEnforcement() && r.identity().age() >= from && r.identity().age() <= from + 28 && (chi == Ricerca.Chi.SENTIERO || r.identity().female() == (chi == Ricerca.Chi.ORIGANO)) && ResidentsFeature.director().entityOf(r.id()) == null, 8)) {
			persona = r.id();
			nome = r.fullName();
			anni = r.identity().age();
			break;
		}
		via = persona == null ? null : via;
	}

	/** With somebody along: they are not left alone with the dog, and the dog is not left alone. */
	private void insieme(ServerLevel city, Chiamata c, long now) {
		boolean near = cane != null && conNoi.stream().map(id -> city.getServer().getPlayerList().getPlayer(id)).anyMatch(p -> p != null && p.level() == city && p.distanceTo(cane) < PERSO);
		soli = near ? 0 : soli + 1;
		if (soli > SOLI) { // gone: the crew goes on by itself
			dice(city, Component.translatable(K + "lasciato").withStyle(ChatFormatting.YELLOW), null);
			conNoi.clear();
			porta = null;
			fase = Fase.PIANO;
			soli = 0;
			return;
		}
		switch (fase) {
			case INDIZIO -> {
				if (now - da > PAZIENZA * 20L) {
					raccoglie(city, c, null);
				} else if (now / 20 % 4 == 0) {
					avvisa(city, "segna");
				}
			}
			case TRACCIA -> {
				if (now / 20 % 5 == 0) {
					for (UUID id : conNoi) {
						ServerPlayer p = city.getServer().getPlayerList().getPlayer(id);
						if (p != null && cane != null && p.distanceTo(cane) > ATTENDE) {
							p.sendOverlayMessage(Component.translatable(K + "aspetta_cane", (int) p.distanceTo(cane), Component.translatable(Pompieri.K + "verso." + Idranti.verso(cane.getX() - p.getX(), cane.getZ() - p.getZ()))).withStyle(ChatFormatting.YELLOW));
						}
					}
				}
			}
			case TROVATO -> {
				if (now / 20 % 4 == 0) {
					avvisa(city, "eccolo");
				}
			}
			default -> {
			}
		}
	}

	private void avvisa(ServerLevel city, String key) {
		for (UUID id : conNoi) {
			ServerPlayer p = city.getServer().getPlayerList().getPlayer(id);
			if (p != null && cane != null && p.distanceTo(cane) < 40) {
				p.sendOverlayMessage(Component.translatable(K + key).withStyle(ChatFormatting.GOLD));
			}
		}
	}

	/** Who is lost: where they are, then on the way back, then by the trucks with a blanket. */
	private void persona(ServerLevel city, Chiamata c, long now, int step, boolean over) {
		Posto p = c.posto;
		int hx = p.x() + 4 * p.wx() + p.px(), hz = p.z() + 4 * p.wz() + p.pz();
		boolean back = step >= 2 || fase == Fase.SALVO, alone = conNoi.isEmpty() && step == 1 && c.lavoro.delPasso() > 0.84;
		CittadinoEntity e = persona == null ? null : ResidentsFeature.director().entityOf(persona);
		if (e == null) {
			int[] at = back || alone ? null : via.tratti().getLast().getLast();
			if (at == null) { // the crew has them: they come out of the field together
				double[] w = via.dove(back ? 5 : 20), q = via.punto((int) w[0], w[1]);
				at = new int[] {Mth.floor(q[0]), Mth.floor(q[1] + 0.3), Mth.floor(q[2])};
			} else if (conNoi.isEmpty() || tratto < Ricerca.TRATTI - 1 || s < via.lungo(tratto) - 30) {
				return; // not in sight yet
			}
			Resident r = Paesani.get(persona) != null ? Paesani.get(persona) : ResidentsFeature.census() == null ? null : ResidentsFeature.census().get(persona);
			if (r == null || city.getChunkSource().getChunkNow(at[0] >> 4, at[2] >> 4) == null) {
				return;
			}
			e = ResidentsFeature.director().placeAt(city, r, new Premises.Spot(at[0], at[1], at[2], 2, false), 600);
			if (e == null) {
				return;
			}
			preso = true;
		}
		e.pinnedUntil = Math.max(e.pinnedUntil, now + 300);
		if (back || alone) {
			porta = null;
			e.stopFollowing();
			boolean here = Math.hypot(e.getX() - hx - 0.5, e.getZ() - hz - 0.5) < 2.5;
			if (!here) {
				e.setTarget(hx, hz, e.activity(), 0);
			}
			CitizenAccessories.part(e, null, Accessorio.COPERTA_SPALLE, null, null, here ? over ? Gesto.CHIACCHIERA : Gesto.BRACCIA_CONSERTE : null);
			return;
		}
		if (fase == Fase.RITORNO) {
			ServerPlayer who = porta == null ? null : city.getServer().getPlayerList().getPlayer(porta);
			if (c.far(e) < 9) {
				salvo(c, who);
			} else if (who != null && who.level() == city && who.distanceTo(e) < 40) {
				e.follow(who, 1.05, 200);
			} else { // with who leads the dog, along the way they have come
				porta = null;
				e.stopFollowing();
				double[] go = via.punto(tratto, Math.max(0, s - 2));
				e.setTarget(Mth.floor(go[0]), Mth.floor(go[2]), e.activity(), 0);
			}
			return;
		}
		// one hears them, and sees an arm
		if (now / 20 % 5 == 0 && city.getNearestPlayer(e, 26) != null) {
			e.gesture(Gesto.SALUTA);
			for (ServerPlayer near : city.players()) {
				if (near.distanceTo(e) < 26) {
					near.sendOverlayMessage(Component.translatable(K + "voce").withStyle(ChatFormatting.GOLD));
				}
			}
		}
		if (cane != null) {
			e.getLookControl().setLookAt(cane);
		}
	}

	private void salvo(Chiamata c, ServerPlayer who) {
		fase = Fase.SALVO;
		c.lavoro.avanza(999);
		for (UUID id : conNoi) {
			c.lavoro.mani.merge(id, 2, Integer::sum);
		}
		if (who != null) {
			who.sendSystemMessage(Component.translatable(K + "salvo", nome).withStyle(ChatFormatting.GREEN));
		}
		conNoi.clear();
	}

	/** Where who leads the dog should be, or null: with the dog, a step behind. */
	int[] conduttore() {
		if (via == null || conNoi.isEmpty() || fase == Fase.PIANO || fase == Fase.SALVO) {
			return null;
		}
		double[] at = via.punto(tratto, fase == Fase.RITORNO ? Math.min(via.lungo(tratto), s + 2) : Math.max(0, s - 2.2));
		return new int[] {Mth.floor(at[0]), Mth.floor(at[2])};
	}

	// ------------------------------------------------------------------ tick by tick

	void tick(ServerLevel city, Chiamata c, long now) {
		boolean at = c.stato == Stato.AL_LAVORO, over = c.stato == Stato.VIA;
		if (!at && !over || over && now - c.da > 400) {
			return;
		}
		cane(city, c, now, at ? c.lavoro.passo() : 9);
		drone(city, c, now);
	}

	private AnimaleEntity viva(ServerLevel city, AnimaleEntity e, EntityType<AnimaleEntity> kind, int look, double x, double y, double z) {
		if (city.getChunkSource().getChunkNow(Mth.floor(x) >> 4, Mth.floor(z) >> 4) == null) {
			if (e != null) {
				e.discard();
			}
			return null;
		}
		if (e == null || e.isRemoved()) {
			e = kind.create(city, EntitySpawnReason.EVENT);
			if (e != null) {
				e.look(look);
				e.snapTo(x, y, z, 0, 0);
				city.addFreshEntity(e);
			}
		}
		return e;
	}

	private void cane(ServerLevel city, Chiamata c, long now, int step) {
		Posto p = c.posto;
		double x = p.x() + 0.5 + 3.4 * p.wx() - 2.6 * p.px(), z = p.z() + 0.5 + 3.4 * p.wz() - 2.6 * p.pz(), y = CityTerrain.standY(Mth.floor(x), Mth.floor(z));
		float way = (float) Math.toDegrees(Math.atan2(-p.wx(), p.wz()));
		Atto act = step == 0 ? now / 90 % 3 == 1 ? Atto.BRUCA : Atto.SDRAIATA : now / 60 % 3 == 0 ? Atto.BELA : Atto.RIPOSO;
		if (step == 1 && via != null && fase != Fase.SALVO) {
			boolean home = fase == Fase.RITORNO;
			if (conNoi.isEmpty()) { // the crew goes, and comes back
				double k = c.lavoro.delPasso(), total = via.tutto(), along = total * (k < 0.5 ? k * 2 : 2 - 2 * k);
				double[] w = via.dove(along);
				tratto = (int) w[0];
				s = w[1];
				home = k >= 0.5;
				act = Atto.RIPOSO;
			} else {
				act = corre(city, now, home);
			}
			double[] q = via.punto(tratto, s), next = via.punto(tratto, home ? s - 0.8 : s + 0.8);
			x = q[0];
			y = q[1];
			z = q[2];
			double dx = next[0] - x, dz = next[2] - z;
			way = Math.hypot(dx, dz) < 0.05 && cane != null ? cane.getYRot() : (float) Math.toDegrees(Math.atan2(-dx, dz));
		}
		cane = viva(city, cane, PersonaggiFeature.CANE, 2, x, y, z);
		if (cane != null) {
			cane.keep(x, y, z, way, 14);
			cane.act(act);
		}
	}

	/** A tick of the dog on the trail, with who is along: it runs, it smells, it waits. */
	private Atto corre(ServerLevel city, long now, boolean home) {
		double near = Double.MAX_VALUE;
		for (UUID id : conNoi) {
			ServerPlayer p = city.getServer().getPlayerList().getPlayer(id);
			if (p != null && p.level() == city && cane != null) {
				near = Math.min(near, p.distanceTo(cane));
			}
		}
		if (home && porta == null) {
			near = Math.min(near, 4); // who leads it is there
		}
		if (fase == Fase.INDIZIO || fase == Fase.TROVATO) {
			if (now % 50 == 0) {
				city.playSound(null, cane == null ? BlockPos.ZERO : cane.blockPosition(), PersonaggiFeature.ABBAIO, SoundSource.NEUTRAL, 1.6f, 1f);
			}
			return now / 25 % 3 == 0 ? Atto.BELA : Atto.SDRAIATA;
		}
		if (annusa > 0) {
			annusa--;
			return Atto.BRUCA;
		}
		if (near > ATTENDE) {
			if (now % 70 == 0 && cane != null) {
				city.playSound(null, cane.blockPosition(), PersonaggiFeature.ABBAIO, SoundSource.NEUTRAL, 1.8f, 1.05f);
			}
			return now / 35 % 3 == 0 ? Atto.BELA : Atto.SDRAIATA;
		}
		double by = near < PRESSO ? 0.25 : 0.16;
		if (home) {
			resta = Math.max(0, resta - by * 0.8);
			double[] w = via.dove(resta);
			tratto = (int) w[0];
			s = w[1];
			return Atto.RIPOSO;
		}
		s += by;
		if (s > prossima) {
			annusa = 26;
			prossima = s + 8 + city.getRandom().nextInt(6);
		}
		if (s >= via.lungo(tratto) - 1.1) { // it sits down a step before
			fase = tratto < Ricerca.TRATTI - 1 ? Fase.INDIZIO : Fase.TROVATO;
			da = now;
		}
		return Atto.RIPOSO;
	}

	private static Scena.Cosa pedana(Chiamata c) {
		return Scena.tutte(c.posto).stream().filter(o -> o.pezzo().equals("drone_vvf")).findFirst().orElseThrow();
	}

	/** From 0 to 1, slowly at both ends. */
	private static double dolce(double k) {
		double t = Math.clamp(k, 0, 1);
		return t * t * (3 - 2 * t);
	}

	/** Up to look, then back on its pad. */
	private void drone(ServerLevel city, Chiamata c, long now) {
		if (volo == Long.MIN_VALUE || drone == null && now - volo > VOLO) {
			return;
		}
		int t = (int) (now - volo);
		Scena.Cosa pad = pedana(c);
		if (t > VOLO) {
			if (drone != null) {
				drone.discard();
				drone = null;
			}
			return;
		}
		Ricerca.Lato side = via.fatti().getLast().lato();
		double up = QUOTA * dolce(Math.min(t / 60.0, (VOLO - t) / 60.0)), out = 26 * dolce(Math.min((t - 60) / 90.0, (VOLO - 60 - t) / 90.0));
		double x = pad.x() + 0.5 + side.dx * out + (t > 150 && t < 290 ? 5 * Math.sin((t - 150) / 22.0) * side.dz : 0), z = pad.z() + 0.5 + side.dz * out + (t > 150 && t < 290 ? 5 * Math.sin((t - 150) / 22.0) * side.dx : 0);
		drone = viva(city, drone, PersonaggiFeature.DRONE, 0, x, pad.y(), z);
		if (drone != null) {
			drone.keep(x, pad.y() + 0.1 + up, z, (float) Math.toDegrees(Math.atan2(-side.dx, side.dz)), 9);
			drone.act(t > 150 && t < 290 ? Atto.BRUCA : t > 290 && t < 330 ? Atto.BELA : Atto.RIPOSO);
			if (t % 8 == 0) {
				city.playSound(null, drone.blockPosition(), SoundEvents.BEE_LOOP, SoundSource.NEUTRAL, 0.35f, 1.7f);
			}
		}
		if (t == 290) {
			vede(city, c);
		}
	}

	/** Whether the drone is up: then only its pad is on the ground. */
	boolean vola(long now) {
		return guidato != null || volo != Long.MIN_VALUE && now - volo <= VOLO;
	}

	void chiude(ServerLevel city, Chiamata c) {
		if (guidato != null) {
			PilotaDrone.finisce(city.getServer(), guidato);
			guidato = null;
		}
		for (AnimaleEntity e : new AnimaleEntity[] {cane, drone}) {
			if (e != null) {
				e.discard();
			}
		}
		for (int k = 0; k < Ricerca.TRATTI - 1; k++) {
			SetUps.toglie(nome(c, k));
		}
		SetUps.toglie(c.key() + "/pedana");
		CittadinoEntity e = persona == null || !preso ? null : ResidentsFeature.director().entityOf(persona);
		if (e != null) {
			e.stopFollowing();
			e.pinnedUntil = Long.MIN_VALUE;
			CitizenAccessories.release(e);
		}
	}
}
