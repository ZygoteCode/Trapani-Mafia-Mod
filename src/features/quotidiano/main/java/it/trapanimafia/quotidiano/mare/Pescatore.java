package it.trapanimafia.quotidiano.mare;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.core.provincia.Tempo;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.economy.Regali;
import it.trapanimafia.phone.NewsDesk;
import it.trapanimafia.provincia.PescaEgadi;
import it.trapanimafia.quotidiano.Corpo;
import it.trapanimafia.quotidiano.QuotidianoFeature;
import it.trapanimafia.quotidiano.Vita;
import it.trapanimafia.quotidiano.mare.Pesca.Luogo;
import it.trapanimafia.quotidiano.mare.Pesca.Preso;
import it.trapanimafia.quotidiano.tempo.Previsione;
import it.trapanimafia.quotidiano.tempo.Previsione.Mare;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.city.CityEnums.AreaKind;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.FishingRodItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.SplittableRandom;
import java.util.UUID;

/**
 * Fishing from the quay with a rod (phase 32 [NC3-118, NC3-119]): the rod is that of the game, what bites is of this sea ({@link Pesca}). What is too small goes back, and one is told without a sermon; five kilos a day; nobody buys it: it is
 * cooked, given away, let go. The best of each kind is written in a notebook, and grows every time one tells of it, until nobody believes it any more. Server thread.
 */
public final class Pescatore implements DialogueOptions.Provider {
	/** The best of a species: how long, how heavy, when, where. */
	public record Primato(int cm, int grammi, long giorno, String dove) {
		static final Codec<Primato> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.INT.fieldOf("cm").forGetter(Primato::cm), Codec.INT.fieldOf("g").forGetter(Primato::grammi), Codec.LONG.fieldOf("giorno").forGetter(Primato::giorno),
				Codec.STRING.optionalFieldOf("dove", "").forGetter(Primato::dove)).apply(i, Primato::new));
	}

	/** The notebook: the best ones, how many have been caught and let go, what one has taken today, how many times the best has been told. */
	public record Quaderno(Map<String, Primato> migliori, int presi, int liberati, long giorno, int grammi, int racconti) {
		static final Codec<Quaderno> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.unboundedMap(Codec.STRING, Primato.CODEC).optionalFieldOf("migliori", Map.of()).forGetter(Quaderno::migliori),
				Codec.INT.optionalFieldOf("presi", 0).forGetter(Quaderno::presi), Codec.INT.optionalFieldOf("liberati", 0).forGetter(Quaderno::liberati), Codec.LONG.optionalFieldOf("giorno", -1L).forGetter(Quaderno::giorno),
				Codec.INT.optionalFieldOf("grammi", 0).forGetter(Quaderno::grammi), Codec.INT.optionalFieldOf("racconti", 0).forGetter(Quaderno::racconti)).apply(i, Quaderno::new));
		static final Quaderno VUOTO = new Quaderno(Map.of(), 0, 0, -1, 0, 0);

		int oggi(long day) {
			return giorno == day ? grammi : 0;
		}

		/** The one one tells of: the longest for its kind. */
		public Map.Entry<String, Primato> vanto() {
			return migliori.entrySet().stream().max(java.util.Comparator.comparingDouble(e -> e.getValue().grammi / (double) Pesca.di(e.getKey()).a())).orElse(null);
		}
	}

	private static final AttachmentType<Quaderno> DATO = AttachmentRegistry.create(TrapaniIds.id("quaderno_pesca"), b -> b.persistent(Quaderno.CODEC).copyOnDeath());
	/** The last one each has brought up, in grams, for the scales of the islands. */
	private static final Map<UUID, Integer> BILANCIA = new HashMap<>();
	private static volatile String notizia;
	private static volatile long delGiorno = -1;

	private Pescatore() {
	}

	static void register() {
		DATO.identifier();
		DialogueOptions.register(new Pescatore());
		it.trapanimafia.realestate.Pagine.register(QuadernoPesca.FOGLIO, new it.trapanimafia.realestate.Pagine.Libro() {
			@Override
			public it.trapanimafia.realestate.compra.Pagina pagina(ServerPlayer p, String about) {
				return QuadernoPesca.pagina(quaderno(p), Vita.giorno(p), it.trapanimafia.core.provincia.Tempo.mese(Vita.giorno(p)));
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				// one reads it
			}
		});
		Regali.anche("trapani_mafia:pescato", 7);
		Regali.anche("trapani_mafia:pesce_arrosto", 9);
		PescaEgadi.bilancia = p -> BILANCIA.getOrDefault(p.getUUID(), 0);
		NewsDesk.addSpecial(day -> notizia != null && (day == delGiorno || day == delGiorno + 1) ? notizia : null);
		UseBlockCallback.EVENT.register((player, level, hand, hit) -> { // the rod laid on the ground, crouching: the notebook; towards the water one casts all the same
			if (!player.isSecondaryUseActive() || hit.getDirection() != net.minecraft.core.Direction.UP || !(player.getItemInHand(hand).getItem() instanceof FishingRodItem) || player.fishing != null) {
				return InteractionResult.PASS;
			}
			if (player instanceof ServerPlayer p) {
				it.trapanimafia.realestate.Pagine.mostra(p, QuadernoPesca.FOGLIO + ":");
			}
			return InteractionResult.SUCCESS;
		});
		UseItemCallback.EVENT.register((player, level, hand) -> player instanceof ServerPlayer p && level instanceof ServerLevel city && city.dimension() == TrapaniWorld.LEVEL && p.getItemInHand(hand).getItem() instanceof FishingRodItem
				&& p.fishing == null && !lancia(city, p) ? InteractionResult.FAIL : InteractionResult.PASS);
		LootTableEvents.MODIFY_DROPS.register((table, context, drops) -> {
			if (table.is(BuiltInLootTables.FISHING) && context.getLevel().dimension() == TrapaniWorld.LEVEL && context.getOptional(LootContextParams.THIS_ENTITY) instanceof FishingHook hook && hook.getPlayerOwner() instanceof ServerPlayer p) {
				drops.clear();
				ItemStack fish = abbocca(context.getLevel(), p, hook);
				if (fish != null) {
					drops.add(fish);
				}
			}
		});
	}

	/** Who has already been thanked for a piece of plastic taken out of the sea. */
	private static final it.trapanimafia.core.Oggi PLASTICA = new it.trapanimafia.core.Oggi("plastica_pescata");

	static void clear() {
		BILANCIA.clear();
		notizia = null;
		delGiorno = -1;
	}

	public static Quaderno quaderno(ServerPlayer p) {
		return p.getAttachedOrElse(DATO, Quaderno.VUOTO);
	}

	// ------------------------------------------------------------------ where, and in which sea

	/** What there is under a float, or null when it is not in the sea: a fountain has only coins in it. */
	static Luogo dove(double x, double z, double px, double pz) {
		CityRepository.Loaded city = CityRepository.at((int) Math.floor(x), (int) Math.floor(z));
		if (city == null) {
			return null;
		}
		int bx = (int) Math.floor(x), bz = (int) Math.floor(z);
		for (int a : city.index().areas(bx - 9, bz - 9, bx + 9, bz + 9)) {
			if (city.data().areas().get(a).kind() == AreaKind.SALT_POND) {
				return Luogo.CANALE;
			}
		}
		if (city.data().landMask().isLand(bx, bz)) {
			return null;
		}
		int fx = (int) Math.floor(px), fz = (int) Math.floor(pz);
		for (int a : city.index().areas(bx - 16, bz - 16, bx + 16, bz + 16)) {
			if (city.data().areas().get(a).kind() == AreaKind.BEACH) {
				return Luogo.SABBIA;
			}
		}
		return city.index().roads(fx - 7, fz - 7, fx + 7, fz + 7).length > 0 ? Luogo.BANCHINA : Luogo.SCOGLIO;
	}

	/** Whether the sea comes there from the north-west with nothing before it: under the walls, not behind the pier. */
	static boolean aperto(double x, double z) {
		CityRepository.Loaded city = CityRepository.at((int) Math.floor(x), (int) Math.floor(z));
		if (city == null) {
			return false;
		}
		for (int k = 20; k <= 240; k += 10) {
			if (city.data().landMask().isLand((int) (x - 0.707 * k), (int) (z - 0.707 * k))) {
				return false;
			}
		}
		return true;
	}

	private static boolean lancia(ServerLevel city, ServerPlayer p) {
		long clock = city.getOverworldClockTime();
		Mare sea = Previsione.mare(CityCalendar.day(clock), CityCalendar.hour(clock));
		double yaw = Math.toRadians(p.getYRot()), x = p.getX() - Math.sin(yaw) * 9, z = p.getZ() + Math.cos(yaw) * 9;
		Luogo where = dove(x, z, p.getX(), p.getZ());
		if (where != null && !Pesca.si_puo(where, aperto(x, z), sea)) {
			Vita.sotto(p, ChatFormatting.GOLD, "pesca.mare_grosso");
			return false;
		}
		Corpo.tiene(p, Gesto.PESCA);
		return true;
	}

	/** Every second: who has taken the line in has their hands free. */
	static void secondo(ServerLevel city) {
		for (ServerPlayer p : city.players()) {
			if (p.fishing == null && (Corpo.numero(p) & 0xFF) == Gesto.PESCA.ordinal() + 1) {
				Corpo.tiene(p, null);
			}
		}
	}

	// ------------------------------------------------------------------ what comes up

	private static ItemStack abbocca(ServerLevel city, ServerPlayer p, FishingHook hook) {
		long clock = city.getOverworldClockTime(), day = CityCalendar.day(clock);
		double hour = CityCalendar.hour(clock);
		Luogo where = dove(hook.getX(), hook.getZ(), p.getX(), p.getZ());
		BILANCIA.put(p.getUUID(), 0);
		if (where == null) {
			Vita.sotto(p, ChatFormatting.GRAY, "pesca.niente_mare");
			return null;
		}
		SplittableRandom luck = new SplittableRandom(p.getRandom().nextLong());
		if (luck.nextInt(100) < 5) { // what should not be there: one takes it away
			Vita.sotto(p, ChatFormatting.GRAY, "pesca.plastica");
			if (PLASTICA.getOrDefault(p.getUUID(), -1L) != day) { // the town says thank you once a day
				PLASTICA.put(p.getUUID(), day);
				it.trapanimafia.factions.FactionsFeature.setProfile(p, it.trapanimafia.factions.FactionsFeature.profile(p).withReputation(it.trapanimafia.factions.Profile.CITY, 1));
			}
			return null;
		}
		Preso f = Pesca.prende(where, hour, Tempo.mese(day), Previsione.mare(day, hour), luck);
		if (f == null) {
			return null;
		}
		Corpo.fa(p, Gesto.TIRA_CORDA);
		Component name = Component.translatable("trapani_mafia.pesca.specie." + f.specie().id());
		Quaderno q = quaderno(p);
		if (f.sotto()) {
			Vita.sotto(p, ChatFormatting.AQUA, "pesca.piccolo", name, f.cm(), f.specie().misura());
			p.setAttached(DATO, new Quaderno(q.migliori, q.presi, q.liberati + 1, q.giorno, q.grammi, q.racconti));
			city.playSound(null, hook.blockPosition(), SoundEvents.FISH_SWIM, net.minecraft.sounds.SoundSource.NEUTRAL, 0.8f, 1.2f);
			commenta(city, p, "piccolo", 4);
			return null;
		}
		if (!Pesca.ancora(q.oggi(day), f.grammi())) {
			Vita.sotto(p, ChatFormatting.GOLD, "pesca.basta", name);
			p.setAttached(DATO, new Quaderno(q.migliori, q.presi, q.liberati + 1, q.giorno, q.grammi, q.racconti));
			return null;
		}
		BILANCIA.put(p.getUUID(), f.grammi());
		Map<String, Primato> best = new HashMap<>(q.migliori);
		Primato had = best.get(f.specie().id());
		boolean record = had == null || f.grammi() > had.grammi;
		if (record) {
			best.put(f.specie().id(), new Primato(f.cm(), f.grammi(), day, where.id()));
		}
		p.setAttached(DATO, new Quaderno(Map.copyOf(best), q.presi + 1, q.liberati, day, q.oggi(day) + f.grammi(), record && had != null ? 0 : q.racconti));
		if (q.presi == 0) {
			Vita.scrive(p, ChatFormatting.GRAY, "pesca.quaderno.come");
		}
		Vita.scrive(p, record && had != null ? ChatFormatting.GOLD : ChatFormatting.AQUA, record && had != null ? "pesca.primato" : "pesca.preso", name, chili(f.grammi()), f.cm());
		if (f.grammi() > 1_800 && f.grammi() > f.specie().a() * 0.55) {
			it.trapanimafia.phone.Fatti.chi(p, who -> {
				notizia = "trapani_mafia.news.special.pesce|" + who + "|trapani_mafia.pesca.specie." + f.specie().id() + "|=" + chili(f.grammi());
				delGiorno = day;
			});
			commenta(city, p, "grosso", 3);
		} else {
			commenta(city, p, "bello", 3);
		}
		ItemStack out = new ItemStack(QuotidianoFeature.PESCATO);
		PesceItem.scrive(out, new PesceItem.Pesce(f.specie().id(), f.grammi(), f.cm(), p.getGameProfile().name(), day));
		return out;
	}

	public static String chili(int grams) {
		return String.format(java.util.Locale.ITALY, grams < 1_000 ? "%.0f g" : "%.1f kg", grams < 1_000 ? grams : grams / 1000.0);
	}

	/** Whoever is about has something to say. */
	private static void commenta(ServerLevel city, ServerPlayer p, String what, int many) {
		List<CittadinoEntity> near = city.getEntitiesOfClass(CittadinoEntity.class, p.getBoundingBox().inflate(11, 4, 11), e -> e.resident() != null && e.resident().identity().age() >= 12 && !e.speaking());
		if (!near.isEmpty() && p.getRandom().nextInt(3) > 0) {
			Vita.dice(near.get(p.getRandom().nextInt(near.size())), "pesca.detto." + what + "." + p.getRandom().nextInt(many));
		}
	}

	// ------------------------------------------------------------------ how large it was

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		Quaderno q = quaderno(p);
		if (!q.migliori.isEmpty() && (r.activity == Activity.BAR || r.activity == Activity.FRESCO) && !r.relation(p.getUUID()).memories.contains(memoria(p, q))) {
			out.add(new DialogueOptions.Option("pesce_grande", Component.translatable("trapani_mafia.pesca.racconta"), 42));
		}
		if (r.profession() == it.trapanimafia.residents.model.Profession.PESCATORE && quaderno(p).presi + quaderno(p).liberati > 0) {
			out.add(new DialogueOptions.Option("quaderno_pesca", Component.translatable("trapani_mafia.pesca.quaderno.apri"), 43));
		}
	}

	private static String memoria(ServerPlayer p, Quaderno q) {
		return "pesce:" + q.vanto().getKey() + ":" + q.vanto().getValue().cm();
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		Quaderno q = quaderno(p);
		if (id.equals("quaderno_pesca")) {
			it.trapanimafia.realestate.Pagine.mostra(p, QuadernoPesca.FOGLIO + ":");
			return new DialogueOptions.Reply(null, true);
		}
		if (!id.equals("pesce_grande") || q.migliori.isEmpty()) {
			return null;
		}
		Map.Entry<String, Primato> best = q.vanto();
		r.relation(p.getUUID()).remember(memoria(p, q));
		int told = Pesca.racconto(best.getValue().cm, q.racconti);
		Corpo.fa(p, Gesto.QUANTO_ERA_GRANDE);
		p.setAttached(DATO, new Quaderno(q.migliori, q.presi, q.liberati, q.giorno, q.grammi, q.racconti + 1));
		Vita.scrive(p, ChatFormatting.GRAY, "pesca.dici", Component.translatable("trapani_mafia.pesca.specie." + best.getKey()), told, best.getValue().cm);
		// the first times they listen, then they laugh, then they know the story
		int how = q.racconti < 2 ? 0 : q.racconti < 5 ? 1 : 2;
		r.relation(p.getUUID()).changeAffinity(how == 0 ? 2 : how == 1 ? 1 : 0);
		ResidentsFeature.markDirty();
		npc.gesture(how == 2 ? Gesto.NZU : Gesto.RIDE);
		return new DialogueOptions.Reply(Spoken.key("trapani_mafia.pesca.ascolta." + how + "." + Math.floorMod(r.identity().index(), 2), told), true);
	}
}
