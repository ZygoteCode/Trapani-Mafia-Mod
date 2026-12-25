package it.trapanimafia.provincia.gozzo;

import com.google.gson.Gson;
import com.mojang.serialization.Codec;
import it.trapanimafia.arredi.ArrediFeature;
import it.trapanimafia.arredi.GozzoEntity;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.DelMondo;
import it.trapanimafia.dialogue.Dialogue;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.economy.Money;
import it.trapanimafia.personaggi.vita.Scalo;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.provincia.Tabella;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.Programme;
import it.trapanimafia.usi.Usi;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.live.SetUps;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * A boat of one's own, made by the shipwright of the quay (phase 25 [IT-46]): one orders it at his bench, gives a hand in the morning, and on the sixteenth day it goes down to the water with the people of the
 * quarter looking on. Server thread.
 */
public final class Gozzi implements DialogueOptions.Provider {
	private static final String K = PaginaGozzo.K;
	private static final DelMondo<Map<String, String>> DATI = new DelMondo<>("gozzi_su_misura", Codec.unboundedMap(Codec.STRING, Codec.STRING), Map.of());
	private static final Gson GSON = new Gson();
	private static final Map<Integer, Commissione> TUTTI = new java.util.TreeMap<>();
	/** Names that boats have always had, for who has nobody to name one after. */
	private static final List<String> NOMI = List.of("SCIROCCO", "MAESTRALE", "STELLA MARINA", "BEDDA MIA", "SIRENA", "LIBECCIO", "NICA", "SORTI BONA", "LUNA CHINA", "MUDDICA");
	/** What somebody is choosing: the paint, the sign, which name. */
	private static final Map<UUID, int[]> BOZZE = new HashMap<>();
	/** Who is giving a hand this morning: how many things are done. */
	private static final Map<UUID, int[]> AL_LAVORO = new HashMap<>();
	/** From where one works, from where the pitch is given, how far the people of the quarter live, in blocks; how many come to look. */
	private static final double QUI = 30, VICINO = 48, QUARTIERE = 420;
	private static final int GENTE = 16;

	/** A boat that is going down to the water. */
	private static final class InCorso {
		final GozzoEntity boat;
		final Varo how;
		final UUID who;
		int tick;

		InCorso(GozzoEntity boat, Varo how, UUID who) {
			this.boat = boat;
			this.how = how;
			this.who = who;
		}
	}

	private static final List<InCorso> VARI = new ArrayList<>();

	private Gozzi() {
	}

	private static net.minecraft.network.chat.MutableComponent t(String key, Object... args) {
		return Component.translatable(K + key, args);
	}

	public static void register() {
		GozzoEntity.vero = b -> {
			String[] w = b.serie().split("/");
			Commissione c = w.length == 2 && w[0].matches("[0-9]{1,6}") ? TUTTI.get(Integer.parseInt(w[0])) : null;
			return c == null || String.valueOf(c.copia).equals(w[1]);
		};
		Scalo.ordinato = day -> TUTTI.values().stream().filter(c -> c.sulloScalo(day)).findFirst().map(Commissione::scafo).orElse(null);
		DialogueOptions.register(new Gozzi());
		Programme.register(Gozzi::guarda);
		Usi.on(Gozzi::lavora, "catasta_tavole", "banco_ascia", "pentola_pece", "scafo_*");
		Pagine.register("gozzo", new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				long day = giorno(p.level().getServer());
				List<Commissione> mine = miei(p);
				Commissione now = mine.stream().filter(c -> c.varata < 0).findFirst().orElse(null);
				if (now != null) {
					return PaginaGozzo.cresce(now, day, mine);
				}
				int[] b = BOZZE.computeIfAbsent(p.getUUID(), k -> new int[3]);
				List<String> names = nomi(p);
				return PaginaGozzo.ordina(b[0], b[1], names.get(Math.floorMod(b[2], names.size())), Commissione.libero(TUTTI.values(), day), day, mine);
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				Gozzi.tasto(p, action);
			}
		});
		ServerLifecycleEvents.SERVER_STARTED.register(server -> {
			TUTTI.clear();
			DATI.di(server).forEach((k, one) -> TUTTI.put(Integer.parseInt(k), GSON.fromJson(one, Commissione.class)));
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			TUTTI.clear();
			BOZZE.clear();
			AL_LAVORO.clear();
			VARI.clear();
		});
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (!VARI.isEmpty()) {
				scivola(server);
			}
			if (server.getTickCount() % 200 == 133 && !TUTTI.isEmpty()) {
				avvisa(server);
			}
		});
	}

	private static long giorno(MinecraftServer server) {
		return CityCalendar.day(server.overworld().getOverworldClockTime());
	}

	private static double ora(MinecraftServer server) {
		return CityCalendar.hour(server.overworld().getOverworldClockTime());
	}

	private static void salva(MinecraftServer server) {
		Map<String, String> all = new HashMap<>();
		TUTTI.forEach((k, c) -> all.put(String.valueOf(k), GSON.toJson(c)));
		DATI.salva(server, Map.copyOf(all));
	}

	private static List<Commissione> miei(ServerPlayer p) {
		String who = p.getUUID().toString();
		return TUTTI.values().stream().filter(c -> c.chi.equals(who)).toList();
	}

	/** A boat takes the name of somebody dear, here; or one of those boats have always had. */
	private static List<String> nomi(ServerPlayer p) {
		List<String> out = new ArrayList<>();
		var census = ResidentsFeature.census();
		if (census != null) {
			census.residents().stream().filter(r -> r.alive && r.relationOrNull(p.getUUID()) != null && r.relationOrNull(p.getUUID()).affinity >= 40)
					.sorted(Comparator.comparingInt((Resident r) -> -r.relationOrNull(p.getUUID()).affinity)).limit(4)
					.map(r -> r.identity().firstName().toUpperCase(java.util.Locale.ITALIAN)).distinct().forEach(out::add);
		}
		out.addAll(NOMI);
		return out;
	}

	// ------------------------------------------------------------------ at the bench of the shipwright

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		if (npc.distanceTo(p) <= 8 && r.activity == Activity.WORK && r.id().equals(Scalo.mastro())) {
			out.add(new DialogueOptions.Option("gozzo_mio", t(miei(p).isEmpty() ? "opzione.vorrei" : "opzione.mio"), 22));
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		if (!id.equals("gozzo_mio") || !r.id().equals(Scalo.mastro())) {
			return null;
		}
		Pagine.mostra(p, "gozzo:");
		return Dialogue.say(npc, r, p, miei(p).isEmpty() ? "gozzo.vorrei" : "gozzo.mio", null).map(DialogueOptions.Reply::of).orElse(null);
	}

	private static void tasto(ServerPlayer p, String action) {
		MinecraftServer server = p.level().getServer();
		long day = giorno(server);
		Scalo.Posto yard = Scalo.posto();
		String[] w = action.split(":");
		Commissione now = miei(p).stream().filter(c -> c.varata < 0).findFirst().orElse(null);
		if (now == null) {
			int[] b = BOZZE.computeIfAbsent(p.getUUID(), k -> new int[3]);
			switch (w[0]) {
				case "colore" -> b[0] = (b[0] + 1) % GozzoEntity.COLOURS.length;
				case "segno" -> b[1] = (b[1] + 1) % it.trapanimafia.arredi.Gozzo.SEGNI;
				case "nome" -> b[2]++;
				case "ordina" -> {
					long first = Tabella.cents("gozzo.acconto");
					if (yard == null || !EconomyService.pay(p, first, "trapani_mafia.ledger.gozzo", "")) {
						p.sendOverlayMessage(Component.translatable("trapani_mafia.justice.no_money"));
						return;
					}
					List<String> names = nomi(p);
					Commissione c = new Commissione();
					c.numero = TUTTI.keySet().stream().mapToInt(Integer::intValue).max().orElse(0) + 1;
					c.chi = p.getUUID().toString();
					c.colore = b[0];
					c.segno = b[1];
					c.nome = names.get(Math.floorMod(b[2], names.size()));
					c.turno = Commissione.libero(TUTTI.values(), day);
					c.ordinata = day;
					c.pagato = first;
					TUTTI.put(c.numero, c);
					p.sendSystemMessage(t("msg.ordinato", c.nome).withStyle(ChatFormatting.GREEN));
				}
				default -> {
				}
			}
		} else if (w[0].equals("vara")) {
			vara(p, now, day);
		} else if (w[0].equals("lavora") && now.aiuta(day)) {
			if (yard == null || Math.hypot(p.getX() - yard.x(), p.getZ() - yard.z()) > QUI) {
				p.sendSystemMessage(t("msg.lontano").withStyle(ChatFormatting.GRAY));
				return;
			}
			if (!Scalo.hours(day, ora(server))) {
				p.sendSystemMessage(t("msg.chiuso").withStyle(ChatFormatting.GRAY));
				return;
			}
			AL_LAVORO.put(p.getUUID(), new int[] {0, (int) day});
			dice(p, day, 0);
		}
		Commissione mine = w.length > 1 && w[1].matches("[0-9]{1,6}") ? TUTTI.get(Integer.parseInt(w[1])) : null;
		if (mine != null && mine.chi.equals(p.getUUID().toString()) && mine.varata >= 0) {
			if (w[0].equals("pece")) {
				pece(p, mine, day);
			} else if (w[0].equals("perso")) {
				ritrova(p, mine, day);
			}
		}
		salva(server);
	}

	// ------------------------------------------------------------------ a morning of work

	/** What to do next, over the hands. */
	private static void dice(ServerPlayer p, long day, int done) {
		List<String> all = Commissione.passi(Scalo.fase(day));
		String piece = all.get(done);
		p.sendOverlayMessage(t("passo." + Scalo.fase(day).name().toLowerCase(java.util.Locale.ROOT) + "." + (piece.endsWith("_") ? piece.substring(0, piece.length() - 1) : piece), done + 1, all.size()).withStyle(ChatFormatting.AQUA));
	}

	public static boolean lavora(ServerPlayer p, ServerLevel city, BlockPos pos, BlockState state) {
		long day = giorno(city.getServer());
		int[] at = AL_LAVORO.get(p.getUUID());
		Commissione c = miei(p).stream().filter(x -> x.sulloScalo(day)).findFirst().orElse(null);
		if (at == null || at[1] != day || c == null || !c.aiuta(day)) {
			if (c != null && c.aiuta(day)) {
				Pagine.mostra(p, "gozzo:");
				return true;
			}
			return false;
		}
		if (!Scalo.hours(day, ora(city.getServer()))) {
			p.sendOverlayMessage(t("msg.chiuso"));
			return true;
		}
		List<String> all = Commissione.passi(Scalo.fase(day));
		String piece = BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath(), next = all.get(at[0]);
		if (!piece.startsWith(next)) {
			dice(p, day, at[0]);
			return true;
		}
		SoundEvent sound = switch (next) {
			case "catasta_tavole" -> SoundEvents.ITEM_PICKUP;
			case "banco_ascia" -> Scalo.fase(day) == Scalo.Fase.DIPINTO ? SoundEvents.BOTTLE_FILL : SoundEvents.AXE_STRIP.value();
			case "pentola_pece" -> SoundEvents.HONEY_DRINK.value();
			default -> Scalo.fase(day) == Scalo.Fase.ORDINATE ? SoundEvents.ZOMBIE_ATTACK_WOODEN_DOOR : SoundEvents.ITEM_FRAME_PLACE;
		};
		city.playSound(null, pos, sound, SoundSource.BLOCKS, next.equals("scafo_") ? 0.35f : 0.8f, 1.1f);
		city.sendParticles(next.equals("pentola_pece") ? ParticleTypes.SMOKE : ParticleTypes.WAX_OFF, pos.getX() + 0.5, pos.getY() + 1.1, pos.getZ() + 0.5, 6, 0.3, 0.2, 0.3, 0.01);
		p.swing(net.minecraft.world.InteractionHand.MAIN_HAND, net.minecraft.world.item.component.SwingAnimation.DEFAULT, true);
		if (++at[0] < all.size()) {
			dice(p, day, at[0]);
			return true;
		}
		AL_LAVORO.remove(p.getUUID());
		c.fatto(day);
		salva(city.getServer());
		p.sendSystemMessage(t("msg.mattina", Money.format(Tabella.cents("gozzo.mano")), c.mani).withStyle(ChatFormatting.GREEN));
		Resident master = ResidentsFeature.resident(Scalo.mastro());
		if (master != null) {
			master.relation(p.getUUID()).changeAffinity(2);
		}
		return true;
	}

	// ------------------------------------------------------------------ into the water

	/** The first water before the stocks: how many blocks towards it, and its level; null when it cannot be seen now. */
	private static double[] acqua(ServerLevel city, Scalo.Posto yard) {
		for (int ahead = 4; ahead <= 16; ahead++) {
			int[] at = yard.cella(0, ahead), on = yard.cella(0, ahead + 3);
			for (int y = yard.y(); y > yard.y() - 8; y--) {
				BlockPos here = new BlockPos(at[0], y, at[1]);
				if (!city.getFluidState(here).isEmpty() && !city.getFluidState(new BlockPos(on[0], y, on[1])).isEmpty()) {
					return new double[] {ahead, y + 0.55};
				}
			}
		}
		return null;
	}

	private static GozzoEntity nuovo(ServerLevel city, Commissione c) {
		GozzoEntity boat = ArrediFeature.GOZZI.get(Math.floorMod(c.colore, ArrediFeature.GOZZI.size())).create(city, EntitySpawnReason.EVENT);
		if (boat != null) {
			boat.setCustomName(Component.literal(c.nome));
			boat.suMisura(c.serie(), c.segno, c.mani, c.pece);
		}
		return boat;
	}

	/** The balance is paid, and down it goes; when the stocks have already another keel, it waits in the water. */
	private static void vara(ServerPlayer p, Commissione c, long day) {
		ServerLevel city = p.level();
		Scalo.Posto yard = Scalo.posto();
		double hour = ora(city.getServer());
		if (yard == null || !c.pronta(day)) {
			return;
		}
		if (Math.hypot(p.getX() - yard.x(), p.getZ() - yard.z()) > QUI) {
			p.sendSystemMessage(t("msg.lontano").withStyle(ChatFormatting.GRAY));
			return;
		}
		double[] sea = acqua(city, yard);
		if (hour < 8 || hour > 19 || sea == null) {
			p.sendSystemMessage(t("msg.chiuso").withStyle(ChatFormatting.GRAY));
			return;
		}
		long owed = c.saldo();
		if (owed > 0 && !EconomyService.pay(p, owed, "trapani_mafia.ledger.gozzo", "")) {
			p.sendOverlayMessage(Component.translatable("trapani_mafia.justice.no_money"));
			return;
		}
		c.pagato += owed;
		boolean here = c.sulloScalo(day);
		c.vara(day);
		GozzoEntity boat = nuovo(city, c);
		if (boat == null) {
			return;
		}
		int[] from = yard.cella(0, 2), to = yard.cella(0, 3);
		Varo how = new Varo(from[0] + 0.5 + (yard.way() % 2 == 0 ? yard.way() == 0 ? 0.5 : -0.5 : 0), yard.y() + 0.5, from[1] + 0.5 + (yard.way() % 2 == 1 ? yard.way() == 1 ? 0.5 : -0.5 : 0), to[0] - from[0], to[1] - from[1], sea[0] - 2, sea[1]);
		SetUps.again(); // the stocks are empty
		boat.setYRot(how.yaw());
		if (here) {
			double[] at = how.a(0);
			boat.setPos(at[0], at[1], at[2]);
			boat.setNoGravity(true);
			VARI.add(new InCorso(boat, how, p.getUUID()));
		} else {
			double[] at = how.a(Varo.TUTTO);
			boat.setPos(at[0], at[1], at[2]);
			p.sendSystemMessage(t("msg.in_acqua", c.nome).withStyle(ChatFormatting.GREEN));
		}
		city.addFreshEntity(boat);
	}

	private static void scivola(MinecraftServer server) {
		for (InCorso v : List.copyOf(VARI)) {
			ServerLevel city = (ServerLevel) v.boat.level();
			ServerPlayer p = server.getPlayerList().getPlayer(v.who);
			v.tick++;
			double[] at = v.how.a(v.tick);
			v.boat.setDeltaMovement(Vec3.ZERO);
			v.boat.setPos(at[0], at[1], at[2]);
			v.boat.setYRot(v.how.yaw());
			if (v.tick < Varo.SCIVOLA && v.tick % 14 == 1) {
				city.playSound(null, v.boat.blockPosition(), SoundEvents.AXE_STRIP, SoundSource.NEUTRAL, 0.7f, 0.5f);
				city.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, at[0], at[1], at[2], 2, 0.8, 0.1, 0.8, 0.01);
			}
			if (Varo.tuffo(v.tick)) {
				city.playSound(null, v.boat.blockPosition(), SoundEvents.PLAYER_SPLASH_HIGH_SPEED, SoundSource.NEUTRAL, 1.4f, 0.7f);
				city.sendParticles(ParticleTypes.SPLASH, at[0], at[1] + 0.6, at[2], 120, 1.6, 0.3, 1.6, 0.3);
				city.sendParticles(ParticleTypes.CLOUD, at[0], at[1] + 0.4, at[2], 24, 1.4, 0.2, 1.4, 0.05);
				for (CittadinoEntity one : city.getEntitiesOfClass(CittadinoEntity.class, new AABB(v.boat.blockPosition()).inflate(26))) {
					one.gesture(one.getId() % 3 == 0 ? Gesto.SALUTA : Gesto.APPLAUDE);
				}
				if (p != null) {
					p.sendSystemMessage(t("msg.varato", v.boat.getCustomName()).withStyle(ChatFormatting.GOLD));
				}
			}
			if (v.tick >= Varo.TUTTO || v.boat.isRemoved()) {
				v.boat.setNoGravity(false);
				VARI.remove(v);
			}
		}
	}

	/** On the day a boat goes down, the people of the quarter come and look. */
	private static Programme.Duty guarda(Resident r, long day, double hour) {
		if (Scalo.fase(day) != Scalo.Fase.VUOTO || hour < 9.8 || hour >= 12 || !Scalo.hours(day, 10)) {
			return null;
		}
		Scalo.Posto yard = Scalo.posto();
		if (yard == null || r.identity().age() < 7 || Math.hypot(r.home().doorX() - yard.x(), r.home().doorZ() - yard.z()) > QUARTIERE || r.activity == Activity.WORK) {
			return null;
		}
		int k = (int) Math.floorMod(CityHash.mix(r.id().getLeastSignificantBits() ^ day * 31), 90L);
		if (k >= GENTE) {
			return null;
		}
		int[] at = yard.cella(k % 2 == 0 ? -4 - k / 8 : 5 + k / 8, k / 2 % 4 * 2 - 1);
		return new Programme.Duty(Activity.PASSEGGIATA, at[0], at[1]);
	}

	// ------------------------------------------------------------------ afterwards

	private static void pece(ServerPlayer p, Commissione c, long day) {
		ServerLevel city = p.level();
		Scalo.Posto yard = Scalo.posto();
		GozzoEntity boat = yard == null ? null : city.getEntitiesOfClass(GozzoEntity.class, new AABB(new BlockPos(yard.x(), yard.y(), yard.z())).inflate(VICINO), b -> b.serie().equals(c.serie())).stream().findFirst().orElse(null);
		if (boat == null) {
			p.sendSystemMessage(t("msg.portalo", c.nome).withStyle(ChatFormatting.GRAY));
		} else if (EconomyService.pay(p, Tabella.cents("gozzo.pece"), "trapani_mafia.ledger.gozzo", "")) {
			c.pece = day;
			boat.impeciato(day);
			city.playSound(null, boat.blockPosition(), SoundEvents.HONEY_DRINK.value(), SoundSource.NEUTRAL, 1, 0.8f);
			p.sendSystemMessage(t("msg.impeciato", c.nome).withStyle(ChatFormatting.GREEN));
		}
	}

	/** It is nowhere to be found: he makes it again, and the lost one is no longer. */
	private static void ritrova(ServerPlayer p, Commissione c, long day) {
		ServerLevel city = p.level();
		Scalo.Posto yard = Scalo.posto();
		double[] sea = yard == null || Math.hypot(p.getX() - yard.x(), p.getZ() - yard.z()) > QUI ? null : acqua(city, yard);
		if (sea == null) {
			p.sendSystemMessage(t("msg.lontano").withStyle(ChatFormatting.GRAY));
			return;
		}
		if (!EconomyService.pay(p, Tabella.cents("gozzo.copia"), "trapani_mafia.ledger.gozzo", "")) {
			p.sendOverlayMessage(Component.translatable("trapani_mafia.justice.no_money"));
			return;
		}
		c.copia++;
		c.pece = day;
		GozzoEntity boat = nuovo(city, c);
		if (boat != null) {
			int[] at = yard.cella(0, (int) sea[0] + 4);
			boat.setPos(at[0] + 0.5, sea[1], at[1] + 0.5);
			city.addFreshEntity(boat);
			p.sendSystemMessage(t("msg.in_acqua", c.nome).withStyle(ChatFormatting.GREEN));
		}
	}

	private static void avvisa(MinecraftServer server) {
		if (ora(server) < 8) {
			return;
		}
		long day = giorno(server);
		boolean changed = false;
		for (Commissione c : TUTTI.values()) {
			ServerPlayer p = c.chi.isEmpty() ? null : server.getPlayerList().getPlayer(UUID.fromString(c.chi));
			int news = p == null ? 0 : c.novita(day);
			if (news > 0) {
				PhoneService.notify(p, t("mittente"), "casa", t("sms." + news, c.nome));
				changed = true;
			}
		}
		if (changed) {
			salva(server);
		}
	}
}
