package it.trapanimafia.quotidiano.animali;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.Scelte;
import it.trapanimafia.personaggi.PersonaggiFeature;
import it.trapanimafia.personaggi.fauna.AnimaleEntity;
import it.trapanimafia.personaggi.fauna.AnimaleEntity.Atto;
import it.trapanimafia.provincia.giornate.Giornate;
import it.trapanimafia.provincia.giornate.Momento;
import it.trapanimafia.quotidiano.Corpo;
import it.trapanimafia.quotidiano.QuotidianoSuoni;
import it.trapanimafia.quotidiano.Vita;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.usi.Usi;
import it.trapanimafia.world.gen.CityHash;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * The cats of nobody, that are everybody's (phase 32 [AD-56]): in four places of the town there are always some, on a wall, under a bench, curled up at the hour when the sun is high; at their bowls morning and evening somebody comes who knows
 * them by name. A player may fill the bowls, count them with her, take one to the vet's and back; and sit still, until one comes near by itself. Server thread.
 */
final class Gatti {
	/** How the ids of their places begin among the moments of the province. */
	static final String LUOGO = "gatti_";
	private static final double VEDE = 58, VIA = 74;
	private static final int PASTO = 20 * 45, SPAVENTO = 20 * 9;

	/** One of them. */
	private static final class Gatto {
		final int n;
		final Passo passo;
		long spavento, cambia;
		double tx, tz;
		Atto fa = Atto.RIPOSO;

		Gatto(int n, Passo passo) {
			this.n = n;
			this.passo = passo;
			tx = passo.x;
			tz = passo.z;
		}
	}

	private static final class Colonia {
		final Momento m;
		final List<Gatto> gatti = new ArrayList<>();
		long pasto = Long.MIN_VALUE;

		Colonia(Momento m) {
			this.m = m;
		}
	}

	private static final Map<String, Colonia> COLONIE = new HashMap<>();
	/** What each has done today: «place/what/day». */
	private static final Set<String> FATTO = new HashSet<>();

	private Gatti() {
	}

	static void clear() {
		COLONIE.clear();
		FATTO.clear();
	}

	/** How many there are in a place: from four to seven, always the same ones. Pure. */
	static int quanti(String place) {
		return 4 + (int) Math.floorMod(CityHash.mix(place.hashCode() * 31L + 7), 4L);
	}

	static void register() {
		Giornate.gioco("colonia", Gatti::gioca);
		Usi.on((p, level, pos, state) -> {
			Colonia c = presso(p);
			if (c == null) {
				return false;
			}
			riempie(p, c);
			return true;
		}, "ciotole_gatti");
		UseEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
			if (hand == InteractionHand.MAIN_HAND && player instanceof ServerPlayer p && entity instanceof AnimaleEntity a) {
				for (Colonia c : COLONIE.values()) {
					for (Gatto g : c.gatti) {
						if (g.passo.corpo == a) {
							accarezza(p, c, g);
							return InteractionResult.SUCCESS;
						}
					}
				}
			}
			return InteractionResult.PASS;
		});
	}

	private static Colonia presso(ServerPlayer p) {
		for (Colonia c : COLONIE.values()) {
			if (c.m.posto() != null && Math.hypot(c.m.posto().x() - p.getX(), c.m.posto().z() - p.getZ()) < 12) {
				return c;
			}
		}
		return null;
	}

	private static boolean gia(ServerPlayer p, Colonia c, String what) {
		return !FATTO.add(p.getUUID() + "/" + c.m.id() + "/" + what + "/" + Vita.giorno(p));
	}

	private static void riempie(ServerPlayer p, Colonia c) {
		ItemStack food = p.getMainHandItem();
		if (!food.is(ItemTags.FISHES) && !food.is(ItemTags.CAT_FOOD) && !food.is(ItemTags.MEAT)) {
			Vita.sotto(p, ChatFormatting.GRAY, "gatti.serve_cibo");
			return;
		}
		food.shrink(1);
		c.pasto = p.level().getGameTime();
		Corpo.fa(p, Gesto.GINOCCHIA);
		p.level().playSound(null, p.blockPosition(), QuotidianoSuoni.MIAGOLIO, SoundSource.NEUTRAL, 0.8f, 1.1f);
		Vita.scrive(p, ChatFormatting.GREEN, "gatti.riempite");
		if (!gia(p, c, "cibo")) {
			for (CittadinoEntity e : Giornate.chi((ServerLevel) p.level(), c.m)) {
				e.face(p, 80);
				Vita.dice(e, "gatti.grazie." + p.getRandom().nextInt(3));
				Vita.affetto(p, e.resident(), 2);
			}
		}
	}

	private static void accarezza(ServerPlayer p, Colonia c, Gatto g) {
		long now = p.level().getGameTime();
		if (!p.isShiftKeyDown() && g.n % 3 == 0 || g.spavento > now) { // one in three wants to be asked
			g.spavento = now + SPAVENTO;
			fuga(g, p.getX(), p.getZ(), p.getRandom());
			Vita.sotto(p, ChatFormatting.GRAY, "gatti.timido");
			return;
		}
		Corpo.fa(p, Gesto.ACCAREZZA);
		g.cambia = now + 200;
		g.fa = Atto.BRUCA;
		p.level().playSound(null, g.passo.x, g.passo.y, g.passo.z, QuotidianoSuoni.FUSA, SoundSource.NEUTRAL, 0.9f, 1);
		((ServerLevel) p.level()).sendParticles(ParticleTypes.HEART, g.passo.x, g.passo.y + 0.55, g.passo.z, 2, 0.15, 0.1, 0.15, 0);
		Vita.sotto(p, ChatFormatting.LIGHT_PURPLE, "gatti.fusa." + g.n % 4);
	}

	private static void fuga(Gatto g, double x, double z, RandomSource r) {
		double dx = g.passo.x - x, dz = g.passo.z - z, far = Math.max(0.2, Math.hypot(dx, dz)), a = (r.nextDouble() - 0.5) * 1.2;
		g.tx = g.passo.x + (dx * Math.cos(a) - dz * Math.sin(a)) / far * 5;
		g.tz = g.passo.z + (dx * Math.sin(a) + dz * Math.cos(a)) / far * 5;
	}

	// ------------------------------------------------------------------ with her

	private static void gioca(ServerPlayer p, Momento m) {
		Colonia c = COLONIE.get(m.id());
		if (c == null) {
			return;
		}
		List<Scelte.Opzione> out = new ArrayList<>();
		out.add(new Scelte.Opzione(Component.translatable("trapani_mafia.gatti.scelta.conta"), who -> conta(who, c)));
		if (Veterinario.luogo() != null && !Veterinario.inViaggio(p)) {
			out.add(new Scelte.Opzione(Component.translatable("trapani_mafia.gatti.scelta.veterinario"), who -> Veterinario.parte(who, m)));
		}
		out.add(new Scelte.Opzione(Component.translatable("trapani_mafia.gatti.scelta.chi_sono"), who -> {
			List<CittadinoEntity> here = Giornate.chi((ServerLevel) who.level(), m);
			if (!here.isEmpty()) {
				here.getFirst().face(who, 100);
				Vita.dice(here.getFirst(), "gatti.chi_sono." + Math.floorMod(m.id().hashCode(), 4));
			}
		}));
		Scelte.chiedi(p, Component.translatable(m.chiave("nome")), Component.translatable("trapani_mafia.gatti.chiede"), out);
	}

	/** How many are there today: one has to have looked. */
	private static void conta(ServerPlayer p, Colonia c) {
		int right = c.gatti.size(), from = Math.max(1, right - p.getRandom().nextInt(3));
		List<Scelte.Opzione> out = new ArrayList<>();
		for (int k = from; k < from + 3; k++) {
			int said = k;
			out.add(new Scelte.Opzione(Component.literal(String.valueOf(k)), who -> {
				boolean good = said == right;
				Vita.scrive(who, good ? ChatFormatting.GREEN : ChatFormatting.GOLD, good ? "gatti.contati" : "gatti.ricontati", right);
				if (good) {
					Giornate.compiuta(who, c.m.id(), Vita.giorno(who));
				}
			}));
		}
		Scelte.chiedi(p, Component.translatable(c.m.chiave("nome")), Component.translatable("trapani_mafia.gatti.quanti"), out);
	}

	// ------------------------------------------------------------------ how they spend the day

	static void secondo(ServerLevel city, long day) {
		for (Momento m : Momento.tutti().values()) {
			if (!m.id().startsWith(LUOGO)) {
				continue;
			}
			Momento.Posto at = m.posto();
			boolean near = at != null && city.players().stream().anyMatch(p -> Math.hypot(p.getX() - at.x(), p.getZ() - at.z()) < (COLONIE.containsKey(m.id()) ? VIA : VEDE)) && city.getChunkSource().getChunkNow(at.x() >> 4, at.z() >> 4) != null;
			if (!near) {
				Colonia gone = COLONIE.remove(m.id());
				if (gone != null) {
					gone.gatti.forEach(g -> g.passo.corpo.discard());
				}
			} else if (!COLONIE.containsKey(m.id()) && it.trapanimafia.world.Arrivo.ce(city, (int) at.x() - 12, (int) at.z() - 12, (int) at.x() + 12, (int) at.z() + 12)) {
				COLONIE.put(m.id(), nasce(city, m)); // once the ground they lie about on is there
			}
		}
	}

	private static Colonia nasce(ServerLevel city, Momento m) {
		Colonia c = new Colonia(m);
		for (int k = 0; k < quanti(m.id()); k++) {
			double[] at = posto(m, k, 0);
			double y = Passo.suolo(city, at[0], Passo.terra(at[0], at[1]), at[1]);
			AnimaleEntity body = Double.isNaN(y) ? null : PersonaggiFeature.GATTO.create(city, EntitySpawnReason.EVENT);
			if (body == null) {
				continue;
			}
			body.look((int) Math.floorMod(CityHash.mix(m.id().hashCode() * 17L + k), 4L));
			body.snapTo(at[0], y, at[1], city.getRandom().nextFloat() * 360, 0);
			body.setCustomName(Component.translatable("trapani_mafia.gatti.nome." + Math.floorMod(m.id().hashCode() + k * 5, NOMI)));
			city.addFreshEntity(body);
			c.gatti.add(new Gatto(k, new Passo(body, at[0], y, at[1])));
		}
		return c;
	}

	static final int NOMI = 24;

	/** One of the places a cat likes: {x, z}. Pure but for where the colony is. */
	private static double[] posto(Momento m, int n, long turn) {
		long h = CityHash.mix(m.id().hashCode() * 101L + n * 977L + turn * 31L);
		double a = Math.floorMod(h, 360L) * Math.PI / 180, r = 1.6 + Math.floorMod(h >> 12, 50L) / 10.0;
		return m.posto().punto(Math.cos(a) * r * 1.2, 2 + Math.sin(a) * r);
	}

	static void tick(ServerLevel city) {
		long now = city.getGameTime();
		double hour = CityCalendar.hour(city.getOverworldClockTime());
		for (Colonia c : COLONIE.values()) {
			boolean fed = now - c.pasto < PASTO;
			for (Gatto g : c.gatti) {
				if (g.passo.corpo.isRemoved()) {
					continue;
				}
				vive(city, c, g, now, hour, fed);
			}
		}
	}

	private static void vive(ServerLevel city, Colonia c, Gatto g, long now, double hour, boolean fed) {
		Passo w = g.passo;
		if (now % 5 == g.n % 5) {
			for (ServerPlayer p : city.players()) {
				double far = Math.hypot(p.getX() - w.x, p.getZ() - w.z), pace = p.getDeltaMovement().horizontalDistance();
				if (far < 2.6 && !p.isShiftKeyDown() && (pace > 0.16 || p.isSprinting()) && g.spavento < now) {
					g.spavento = now + SPAVENTO;
					fuga(g, p.getX(), p.getZ(), city.getRandom());
				}
			}
		}
		if (g.spavento > now) {
			if (w.va(city, g.tx, g.tz, 0.21)) {
				w.sta(Atto.BELA);
			}
			return;
		}
		if (fed) { // round the bowls, each at its own
			double[] b = c.m.posto().punto(Math.cos(g.n * 1.05) * 0.95, Math.sin(g.n * 1.05) * 0.95);
			if (w.va(city, b[0], b[1], 0.12)) {
				w.guarda(c.m.posto().x() + 0.5, c.m.posto().z() + 0.5);
				w.sta(Atto.BRUCA);
			}
			return;
		}
		if (now >= g.cambia) {
			long turn = now / 700 + g.n * 13L;
			g.cambia = now + 500 + city.getRandom().nextInt(900);
			double[] to = posto(c.m, g.n, turn);
			g.tx = to[0];
			g.tz = to[1];
			boolean sleepy = hour < 6 || hour > 22.5 || hour > 12.5 && hour < 16.5;
			int roll = city.getRandom().nextInt(10);
			g.fa = roll < (sleepy ? 7 : 2) ? Atto.SDRAIATA : roll < 8 ? Atto.RIPOSO : Atto.BRUCA;
			// who sits still nearby is an interesting place to go to
			for (ServerPlayer p : city.players()) {
				double far = Math.hypot(p.getX() - w.x, p.getZ() - w.z);
				if (far < 9 && p.isShiftKeyDown() && g.n % 3 != 0) {
					g.tx = p.getX() + (g.n % 2 == 0 ? 1 : -1) * 0.8;
					g.tz = p.getZ() + 0.7;
					g.fa = Atto.RIPOSO;
				}
			}
		}
		if (w.va(city, g.tx, g.tz, 0.062)) {
			w.sta(g.fa);
			if (g.fa == Atto.SDRAIATA && city.getRandom().nextInt(2_400) == 0) {
				city.playSound(null, w.x, w.y, w.z, QuotidianoSuoni.FUSA, SoundSource.NEUTRAL, 0.35f, 1);
			} else if (city.getRandom().nextInt(3_200) == 0) {
				city.playSound(null, w.x, w.y, w.z, QuotidianoSuoni.MIAGOLIO, SoundSource.NEUTRAL, 0.5f, 0.95f + city.getRandom().nextFloat() * 0.2f);
			}
		}
	}

}
