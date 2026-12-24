package it.trapanimafia.provincia.pompieri;

import com.mojang.serialization.Codec;
import it.trapanimafia.arredi.ArrediInterni;
import it.trapanimafia.core.DelMondo;
import it.trapanimafia.personaggi.PersonaggiFeature;
import it.trapanimafia.provincia.pompieri.Percorso.Fatto;
import it.trapanimafia.provincia.pompieri.Percorso.Tappa;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.usi.Usi;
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
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * The training ground of Milo (phase 26 [VF-38, VF-42]): the pieces of the course in the inner court, the watch that runs from the whistle to the bell at the top of the tower, the best times; the three fires of the yard, that who is at the
 * course puts out each with what it takes. Nothing burns but particles. Server thread.
 */
public final class CampoProve {
	private static final String K = PaginaCarriera.K + "percorso.";

	/** Somebody on the course. */
	private static final class Corsa {
		final Percorso p = new Percorso();
		/** When the whistle goes. */
		final long via;
		boolean partita;

		Corsa(long via) {
			this.via = via;
		}
	}

	/** Somebody at the fires: which are out, how many mistakes, until when one waits after a mistake. */
	private static final class Fuochi {
		final boolean[] spenti = new boolean[FUOCHI.length];
		int errori;
		long fermo;
	}

	/** The three fires: the piece, where, what burns. */
	private record Fuoco(String pezzo, int x, int z, Estinguente.Classe classe) {
	}

	private static final Fuoco[] FUOCHI = {new Fuoco("padella_prova", 5701, 869, Estinguente.Classe.OLIO), new Fuoco("quadro_prova", 5706, 869, Estinguente.Classe.ELETTRICO), new Fuoco("catasta_prova", 5711, 869, Estinguente.Classe.LEGNO)};
	/** How many mistakes are let go; how far one may go away. */
	private static final int ERRORI = 2;
	private static final double LONTANO = 70;
	/** The times of the others, in tenths of a second: names that are nobody's. */
	private static final Map<String, Integer> SQUADRA = Map.of("Baldo V.", 294, "Rosalba G.", 317, "Nicola P.", 368);

	private static final Map<UUID, Corsa> CORSE = new HashMap<>();
	private static final Map<UUID, Fuochi> PROVE = new HashMap<>();
	private static DelMondo<Map<String, Integer>> tempi;

	private CampoProve() {
	}

	static void clear() {
		CORSE.clear();
		PROVE.clear();
	}

	static void register() {
		tempi = new DelMondo<>("vvf_percorso", Codec.unboundedMap(Codec.STRING, Codec.INT), Map.of());
		SetUps.register((long day) -> cose());
		Usi.on((p, city, pos, state) -> prende(p, city, pos, Tappa.SACCHI), "sacchi_percorso");
		Usi.on((p, city, pos, state) -> prende(p, city, pos, Tappa.MANICHINO), "manichino_percorso");
		Usi.on((p, city, pos, state) -> {
			campana(p, city, pos);
			return true;
		}, "campana_percorso");
		Usi.on((p, city, pos, state) -> fuoco(p, pos), "padella_prova", "quadro_prova", "catasta_prova");
		Pagine.register("vvf_fuoco", new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				Fuochi f = PROVE.get(p.getUUID());
				int k = about.isEmpty() ? -1 : about.charAt(0) - '0';
				return f == null || k < 0 || k >= FUOCHI.length ? Pagina.VUOTA : PaginaCarriera.fuoco(k, f.spenti[k]);
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				Fuochi f = PROVE.get(p.getUUID());
				int k = about.isEmpty() ? -1 : about.charAt(0) - '0', what = action.length() == 1 ? action.charAt(0) - '0' : -1;
				if (f != null && k >= 0 && k < FUOCHI.length && what >= 0 && what < Estinguente.values().length && !f.spenti[k] && p.level() instanceof ServerLevel city && Math.hypot(p.getX() - FUOCHI[k].x, p.getZ() - FUOCHI[k].z) < 8) {
					prova(p, city, f, k, Estinguente.values()[what]);
				}
			}
		});
	}

	/** The pieces of the course, always there: the bags, two walls side by side, the beam, the dummy, the bell. */
	public static List<SetUps.SetUp> cose() {
		int y = Percorso.SUOLO;
		List<SetUps.SetUp> out = new ArrayList<>();
		out.add(cosa("sacchi", Percorso.SACCHI, () -> new Pieces().add("sacchi_percorso", Percorso.SACCHI[0], y, Percorso.SACCHI[1], 3)));
		out.add(cosa("muro", new int[] {Percorso.MURO_DA, Percorso.MURO}, () -> new Pieces().add("muro_percorso", Percorso.MURO_DA, y, Percorso.MURO, 0).add("muro_percorso", Percorso.MURO_DA + 2, y, Percorso.MURO, 0)));
		out.add(cosa("trave", new int[] {Percorso.TRAVE, Percorso.TRAVE_A}, () -> {
			Pieces p = new Pieces();
			for (int z = Percorso.TRAVE_A; z < Percorso.TRAVE_DA; z += 2) {
				p.add("trave_percorso", Percorso.TRAVE, y, z, 1);
			}
			return p;
		}));
		out.add(manichino());
		out.add(cosa("campana", Percorso.CAMPANA, () -> new Pieces().add("campana_percorso", Percorso.CAMPANA[0], Percorso.CIMA, Percorso.CAMPANA[1], 2)));
		return out;
	}

	private static SetUps.SetUp manichino() {
		return cosa("manichino", Percorso.MANICHINO, () -> new Pieces().add("manichino_percorso", Percorso.MANICHINO[0], Percorso.SUOLO, Percorso.MANICHINO[1], 0));
	}

	private static SetUps.SetUp cosa(String name, int[] at, java.util.function.Supplier<Pieces> what) {
		return new SetUps.SetUp("vvf/percorso/" + name, at[0], at[1], 0, 24, () -> what.get().blocks());
	}

	/** The best times, those of the crew among them, the best first. */
	static List<Map.Entry<String, Integer>> migliori(ServerLevel city) {
		Map<String, Integer> all = new HashMap<>(SQUADRA);
		all.putAll(tempi.di(city.getServer()));
		return all.entrySet().stream().sorted(Comparator.comparingInt(Map.Entry::getValue)).limit(6).toList();
	}

	static boolean corre(ServerPlayer p) {
		return CORSE.containsKey(p.getUUID());
	}

	// ------------------------------------------------------------------ the course

	/** Somebody asks for it: three seconds, then the whistle. */
	static void inizia(ServerPlayer p, ServerLevel city) {
		if (!CORSE.isEmpty() && !corre(p)) {
			p.sendSystemMessage(Component.translatable(K + "occupato").withStyle(ChatFormatting.GRAY));
			return;
		}
		pulisce();
		CORSE.put(p.getUUID(), new Corsa(city.getGameTime() + 100));
		p.sendSystemMessage(Component.translatable(K + "pronti").withStyle(ChatFormatting.YELLOW));
		TurnoVolontario.meta(p, Percorso.VIA[0], Percorso.VIA[1], K + "meta");
		// the door of the way to the tower is held open
		BlockPos door = new BlockPos(5692, Percorso.SUOLO, 841);
		BlockState leaf = city.getBlockState(door);
		if (leaf.getBlock() instanceof DoorBlock d && !leaf.getValue(DoorBlock.OPEN)) {
			d.setOpen(null, city, leaf, door, true);
		}
	}

	/** Everything where it was. */
	private static void pulisce() {
		SetUps.toglie("vvf/percorso/posa");
		SetUps.toglie("vvf/percorso/salvo");
		SetUps.add(manichino());
	}

	private static boolean prende(ServerPlayer p, ServerLevel city, BlockPos pos, Tappa what) {
		Corsa c = CORSE.get(p.getUUID());
		int[] at = what == Tappa.SACCHI ? Percorso.SACCHI : Percorso.MANICHINO;
		if (Math.abs(pos.getX() - at[0]) > 2 || Math.abs(pos.getZ() - at[1]) > 1) {
			return false; // one that stands in somebody's house
		}
		if (c == null || !c.partita) {
			p.sendOverlayMessage(Component.translatable(K + "istruttore"));
			return true;
		}
		if (!c.p.prende(what)) {
			p.sendOverlayMessage(Component.translatable(K + (c.p.carico() ? "carico" : "dopo")).withStyle(ChatFormatting.YELLOW));
			return true;
		}
		city.playSound(null, pos, SoundEvents.ARMOR_EQUIP_LEATHER.value(), SoundSource.PLAYERS, 1f, 0.7f);
		if (what == Tappa.MANICHINO) {
			SetUps.toglie("vvf/percorso/manichino");
		}
		meta(p, c.p);
		return true;
	}

	private static void campana(ServerPlayer p, ServerLevel city, BlockPos pos) {
		Corsa c = CORSE.get(p.getUUID());
		city.playSound(null, pos, SoundEvents.BELL_BLOCK, SoundSource.PLAYERS, 2f, 1.3f);
		if (c == null) {
			p.sendOverlayMessage(Component.translatable(K + "campana"));
			return;
		}
		if (!c.p.suona()) {
			p.sendOverlayMessage(Component.translatable(K + "campana_presto").withStyle(ChatFormatting.YELLOW));
			return;
		}
		CORSE.remove(p.getUUID());
		TurnoVolontario.meta(p, 0, 0, "");
		int tenths = c.p.decimi();
		p.sendSystemMessage(Component.translatable(K + "tempo", tenths / 10, tenths % 10).withStyle(ChatFormatting.GREEN));
		String name = p.getGameProfile().name();
		Map<String, Integer> all = new HashMap<>(tempi.di(city.getServer()));
		if (tenths < all.getOrDefault(name, Integer.MAX_VALUE)) {
			all.put(name, tenths);
			tempi.salva(city.getServer(), Map.copyOf(all));
			p.sendSystemMessage(Component.translatable(K + "record").withStyle(ChatFormatting.GOLD));
		}
		Carriere.corsa(p, tenths);
	}

	private static void meta(ServerPlayer p, Percorso run) {
		int[] to = run.meta();
		TurnoVolontario.meta(p, to[0], to[1], K + "meta." + run.tappa().name().toLowerCase(Locale.ROOT));
	}

	/** Every tick. */
	static void tick(ServerLevel city, long now) {
		for (Map.Entry<UUID, Corsa> e : Map.copyOf(CORSE).entrySet()) {
			ServerPlayer p = city.getServer().getPlayerList().getPlayer(e.getKey());
			Corsa c = e.getValue();
			if (p == null || p.level() != city || Math.hypot(p.getX() - 5692, p.getZ() - 850) > LONTANO || c.p.tardi() || p.getAbilities().flying) {
				CORSE.remove(e.getKey());
				pulisce();
				if (p != null) {
					TurnoVolontario.meta(p, 0, 0, "");
					p.sendSystemMessage(Component.translatable(K + (p.getAbilities().flying ? "volo" : "lasciato")).withStyle(ChatFormatting.GRAY));
				}
				continue;
			}
			if (!c.partita) {
				attesa(city, p, c, now);
				continue;
			}
			Fatto what = c.p.passo(p.getX(), p.getY(), p.getZ());
			if (c.p.carico()) {
				p.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 6, c.p.tappa() == Tappa.MANICHINO ? 1 : 0, true, false, false));
			}
			if (what != Fatto.NIENTE) {
				successo(city, p, c, what);
			}
			if (now % 5 == 0 && what == Fatto.NIENTE) {
				int tenths = c.p.decimi();
				p.sendOverlayMessage(Component.translatable(K + "adesso." + c.p.tappa().name().toLowerCase(Locale.ROOT) + (c.p.carico() ? ".carico" : "")).append(Component.literal("  " + tenths / 10 + "," + tenths % 10).withStyle(ChatFormatting.AQUA)));
			}
		}
		if (!PROVE.isEmpty()) {
			fiamme(city, now);
		}
	}

	/** Behind the line until the whistle. */
	private static void attesa(ServerLevel city, ServerPlayer p, Corsa c, long now) {
		if (p.getZ() < Percorso.VIA[1] - 1.5 || Math.abs(p.getX() - Percorso.VIA[0]) > 8) {
			// not at the line yet, or over it: the watch waits
			if (now % 20 == 0) {
				p.sendOverlayMessage(Component.translatable(K + "linea").withStyle(ChatFormatting.YELLOW));
			}
			CORSE.put(p.getUUID(), new Corsa(now + 60));
			return;
		}
		long left = c.via - now;
		if (left > 0) {
			if (left % 20 == 0 && left <= 60) {
				p.sendOverlayMessage(Component.literal(String.valueOf(left / 20)).withStyle(ChatFormatting.GOLD));
				city.playSound(null, p.blockPosition(), SoundEvents.NOTE_BLOCK_HAT.value(), SoundSource.PLAYERS, 0.8f, 1f);
			}
			return;
		}
		c.partita = true;
		city.playSound(null, p.blockPosition(), PersonaggiFeature.FISCHIETTO, SoundSource.PLAYERS, 1.4f, 1f);
		meta(p, c.p);
	}

	private static void successo(ServerLevel city, ServerPlayer p, Corsa c, Fatto what) {
		boolean bad = what == Fatto.GIRATO || what == Fatto.CADUTO;
		p.sendOverlayMessage(Component.translatable(K + "fatto." + what.name().toLowerCase(Locale.ROOT)).withStyle(bad ? ChatFormatting.RED : ChatFormatting.GREEN));
		city.playSound(null, p.blockPosition(), bad ? PersonaggiFeature.FISCHIETTO : SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, bad ? 0.7f : 0.5f, bad ? 0.8f : 1.2f);
		if (what == Fatto.POSATO || what == Fatto.SACCHI_FATTI) {
			city.sendParticles(ParticleTypes.POOF, Percorso.POSA[0] + 0.5, Percorso.SUOLO + 0.2, Percorso.POSA[1] + 0.5, 8, 0.3, 0.1, 0.3, 0.02);
			SetUps.add(cosa("posa", Percorso.POSA, () -> new Pieces().add("sacchi_percorso", Percorso.POSA[0], Percorso.SUOLO, Percorso.POSA[1], 1)));
		} else if (what == Fatto.IN_SALVO) {
			SetUps.add(cosa("salvo", Percorso.SALVO, () -> new Pieces().add("manichino_percorso", Percorso.SALVO[0] + 1, Percorso.SUOLO, Percorso.SALVO[1], 0)));
		}
		meta(p, c.p);
	}

	// ------------------------------------------------------------------ the fires

	private static String nome(int k) {
		return "vvf/prova/" + k;
	}

	/** The lesson begins: the three are lit. */
	static void accende(ServerPlayer p) {
		PROVE.put(p.getUUID(), new Fuochi());
		for (int k = 0; k < FUOCHI.length; k++) {
			Fuoco f = FUOCHI[k];
			SetUps.add(new SetUps.SetUp(nome(k), f.x, f.z, 0, 24, () -> new Pieces().add(f.pezzo, f.x, Percorso.SUOLO, f.z, 0).blocks()));
		}
		TurnoVolontario.meta(p, FUOCHI[1].x, FUOCHI[1].z, PaginaCarriera.K + "fuoco.meta");
		p.sendSystemMessage(Component.translatable(PaginaCarriera.K + "fuoco.via").withStyle(ChatFormatting.YELLOW));
	}

	private static boolean fuoco(ServerPlayer p, BlockPos pos) {
		for (int k = 0; k < FUOCHI.length; k++) {
			if (Math.abs(pos.getX() - FUOCHI[k].x) <= 1 && Math.abs(pos.getZ() - FUOCHI[k].z) <= 1) {
				if (PROVE.containsKey(p.getUUID())) {
					Pagine.mostra(p, "vvf_fuoco:" + k);
				}
				return true;
			}
		}
		return false;
	}

	private static void prova(ServerPlayer p, ServerLevel city, Fuochi f, int k, Estinguente with) {
		long now = city.getGameTime();
		if (now < f.fermo) {
			p.sendOverlayMessage(Component.translatable(PaginaCarriera.K + "fuoco.aspetta").withStyle(ChatFormatting.YELLOW));
			return;
		}
		Fuoco what = FUOCHI[k];
		if (with != Estinguente.giusto(what.classe)) {
			f.errori++;
			f.fermo = now + 80;
			city.sendParticles(ParticleTypes.FLAME, what.x + 0.5, Percorso.SUOLO + 1.6, what.z + 0.5, 60, 0.4, 0.7, 0.4, 0.08);
			city.playSound(null, what.x + 0.5, Percorso.SUOLO + 1, what.z + 0.5, SoundEvents.BLAZE_SHOOT, SoundSource.BLOCKS, 1f, 0.7f);
			p.sendSystemMessage(Component.translatable(PaginaCarriera.K + "fuoco.no." + what.classe.name().toLowerCase(Locale.ROOT)).withStyle(ChatFormatting.RED));
			return;
		}
		f.spenti[k] = true;
		city.sendParticles(ParticleTypes.CLOUD, what.x + 0.5, Percorso.SUOLO + 1.3, what.z + 0.5, 40, 0.4, 0.3, 0.4, 0.04);
		city.playSound(null, what.x + 0.5, Percorso.SUOLO + 1, what.z + 0.5, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 1f, 0.9f);
		p.sendSystemMessage(Component.translatable(PaginaCarriera.K + "fuoco.si." + what.classe.name().toLowerCase(Locale.ROOT)).withStyle(ChatFormatting.GREEN));
		if (f.spenti[0] && f.spenti[1] && f.spenti[2]) {
			PROVE.remove(p.getUUID());
			TurnoVolontario.meta(p, 0, 0, "");
			spegne();
			Carriere.fuochi(p, f.errori <= ERRORI);
		}
	}

	private static void spegne() {
		if (PROVE.isEmpty()) {
			for (int k = 0; k < FUOCHI.length; k++) {
				SetUps.toglie(nome(k));
			}
		}
	}

	private static void fiamme(ServerLevel city, long now) {
		PROVE.entrySet().removeIf(e -> {
			ServerPlayer p = city.getServer().getPlayerList().getPlayer(e.getKey());
			boolean gone = p == null || p.level() != city || Math.hypot(p.getX() - FUOCHI[1].x, p.getZ() - FUOCHI[1].z) > LONTANO;
			if (gone && p != null) {
				TurnoVolontario.meta(p, 0, 0, "");
			}
			return gone;
		});
		spegne();
		for (int k = 0; k < FUOCHI.length; k++) {
			int n = k;
			if (PROVE.values().stream().allMatch(f -> f.spenti[n])) {
				continue;
			}
			double x = FUOCHI[k].x + 0.5, z = FUOCHI[k].z + 0.5, y = Percorso.SUOLO + (k == 1 ? 1.2 : 0.85);
			if (now % 2 == 0) {
				city.sendParticles(ParticleTypes.FLAME, x, y, z - (k == 1 ? 0.3 : 0), k == 2 ? 6 : 3, 0.22, 0.12, 0.2, 0.02);
			}
			if (now % 6 == k) {
				city.sendParticles(ParticleTypes.LARGE_SMOKE, x, y + 0.7, z, 2, 0.2, 0.2, 0.2, 0.02);
			}
			if (now % 40 == k * 9) {
				city.playSound(null, x, y, z, SoundEvents.CAMPFIRE_CRACKLE, SoundSource.BLOCKS, 1f, 0.9f);
			}
		}
	}

	/** For the tests: whether every piece it puts up is there. */
	static boolean conosciuti() {
		for (Fuoco f : FUOCHI) {
			if (ArrediInterni.all().get(f.pezzo) == null) {
				return false;
			}
		}
		return true;
	}
}
