package it.trapanimafia.usi;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.dialogue.Dialogue;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.food.FoodFeature;
import it.trapanimafia.personaggi.Accessorio;
import it.trapanimafia.personaggi.PersonaggiFeature;
import it.trapanimafia.personaggi.vita.Raccolta;
import it.trapanimafia.phone.NewsDesk;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.live.Pieces;
import it.trapanimafia.world.live.SaltYear;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * A day among the salt makers: in July and August, in the cool hours, whoever asks them for work gets a shovel and a piece of a white basin. One blow breaks the
 * crust; then one waits for it to come loose, and with the second lifts it. Too much of a hurry, or a third blow, and one goes through the "mamma caura", the hard
 * bottom that has taken years to make: the salt comes up dirty, and the old men look at you. Paid by the basket, in the evening. The rest of the year one can ask
 * them how the salt is doing.
 */
public final class Salina implements DialogueOptions.Provider {
	private static final String WORK = "salina_lavoro", PAY = "salina_paga", ASK = "salina_tempo", CRUST = "crosta_salina", BROKEN = "crosta_rotta", BOTTOM = "mamma_caura", HOLED = "mamma_rotta";
	/** How long the crust takes to come loose after the first blow, in ticks. */
	static final int LOOSE = 12;
	/** What a basket is worth, what a hole costs, what a clean basin is worth besides, in cents. */
	private static final int BASKET = 150, HOLE = 90, CLEAN = 500;
	private static final double NEAR = 70;

	/** What somebody has done today. */
	static final class Turno {
		final long day;
		int baskets, holes;
		boolean paid;

		Turno(long day) {
			this.day = day;
		}

		/** What is due for it, in cents. */
		long due(int crust) {
			return Math.max(0, (long) baskets * BASKET - (long) holes * HOLE) + (holes == 0 && baskets >= crust * 0.8 ? CLEAN : 0);
		}
	}

	private static final Map<UUID, Turno> SHIFTS = new HashMap<>();
	/** Who has had their day's pay: written with the world, so that going out and coming in again is not another day. */
	private static final it.trapanimafia.core.Oggi PAGATI = new it.trapanimafia.core.Oggi("salina");
	/** When each plate was broken. */
	private static final Map<BlockPos, Long> BLOWS = new HashMap<>();
	/** The day for which the crust has been laid again, or none. */
	private static long laid = Long.MIN_VALUE;

	static void register() {
		Usi.on(Salina::strike, CRUST, BROKEN, BOTTOM, HOLED);
		DialogueOptions.register(new Salina());
		NewsDesk.addSpecial(Salina::news);
	}

	private static String news(long day) {
		SaltYear.Tempo now = SaltYear.of(day), before = SaltYear.of(day - 1);
		if (now == before) {
			return null;
		}
		int harvest = now == SaltYear.Tempo.TEGOLE ? SaltYear.harvest(day) : 0;
		return now == SaltYear.Tempo.RACCOLTA ? "trapani_mafia.news.special.sale_raccolta"
				: now == SaltYear.Tempo.TEGOLE ? "trapani_mafia.news.special.sale_annata_" + (harvest > 0 ? "buona" : harvest < 0 ? "magra" : "normale") : null;
	}

	static void clear() {
		SHIFTS.clear();
		BLOWS.clear();
		laid = Long.MIN_VALUE;
	}

	// ------------------------------------------------------------------ the crust

	private static boolean ours(BlockState s) {
		return s.is(Pieces.block(CRUST)) || s.is(Pieces.block(BROKEN)) || s.is(Pieces.block(BOTTOM)) || s.is(Pieces.block(HOLED));
	}

	/** Every two seconds, near the basin: in the season the crust is there at dawn, whole again; out of it there is only the basin. */
	static void tick(MinecraftServer server) {
		if (server.getTickCount() % 40 != 27) {
			return;
		}
		ServerLevel level = TrapaniWorld.level(server);
		CityRepository.Loaded city = level == null || level.players().isEmpty() ? null : CityRepository.get();
		SaltYear.Casella c = city == null ? null : SaltYear.casella(city);
		if (c == null || level.players().stream().noneMatch(p -> Math.hypot(p.getX() - c.x(), p.getZ() - c.z()) < NEAR)) {
			return;
		}
		long day = CityCalendar.day(level.getOverworldClockTime());
		boolean season = SaltYear.of(day) == SaltYear.Tempo.RACCOLTA;
		long want = season ? day : Long.MIN_VALUE + 1;
		if (laid == want) {
			return;
		}
		for (Map.Entry<BlockPos, BlockState> plate : SaltYear.crust(c).entrySet()) {
			BlockPos at = plate.getKey();
			if (!it.trapanimafia.world.Arrivo.ce(level, at)) {
				return;
			}
			BlockState is = level.getBlockState(at);
			if (season && (is.isAir() || ours(is))) {
				level.setBlock(at, plate.getValue(), Block.UPDATE_ALL);
			} else if (!season && ours(is)) {
				level.setBlock(at, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
			}
		}
		laid = want;
		BLOWS.clear();
	}

	/** A blow of the shovel on a plate of the basin. */
	private static boolean strike(ServerPlayer p, ServerLevel level, BlockPos pos, BlockState state) {
		CityRepository.Loaded city = CityRepository.get();
		SaltYear.Casella c = city == null ? null : SaltYear.casella(city);
		if (c == null || !c.has(pos.getX(), pos.getZ())) {
			return false;
		}
		Turno t = SHIFTS.get(p.getUUID());
		if (t == null || t.day != CityCalendar.day(level.getOverworldClockTime())) {
			p.sendOverlayMessage(Component.translatable("trapani_mafia.salina.ask"));
			return true;
		}
		if (!p.getMainHandItem().is(PersonaggiFeature.item(Accessorio.PALA_SALINARO))) {
			p.sendOverlayMessage(Component.translatable("trapani_mafia.salina.shovel"));
			return true;
		}
		long now = level.getGameTime();
		String next;
		if (state.is(Pieces.block(CRUST))) {
			next = BROKEN;
			BLOWS.put(pos.immutable(), now);
			level.playSound(null, pos, UsiFeature.CROSTA, SoundSource.BLOCKS, 1f, 0.94f + level.getRandom().nextFloat() * 0.12f);
		} else if (state.is(Pieces.block(BROKEN)) && now - BLOWS.getOrDefault(pos, 0L) >= LOOSE) {
			next = BOTTOM;
			t.baskets++;
			level.playSound(null, pos, UsiFeature.PALATA, SoundSource.BLOCKS, 1f, 0.94f + level.getRandom().nextFloat() * 0.12f);
		} else if (state.is(Pieces.block(HOLED))) {
			p.sendOverlayMessage(Component.translatable("trapani_mafia.salina.holed"));
			return true;
		} else {
			next = HOLED;
			t.holes++;
			level.playSound(null, pos, UsiFeature.FANGO, SoundSource.BLOCKS, 1.2f, 1f);
		}
		level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state), pos.getX() + 0.5, pos.getY() + 0.25, pos.getZ() + 0.5, 14, 0.3, 0.1, 0.3, 0.02);
		level.setBlock(pos, Pieces.block(next).defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, state.getValue(HorizontalDirectionalBlock.FACING)), Block.UPDATE_ALL);
		p.sendOverlayMessage(Component.translatable("trapani_mafia.salina.count", t.baskets, c.wide() * c.deep(), t.holes));
		return true;
	}

	// ------------------------------------------------------------------ who gives the work

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		if (r.profession() != Profession.SALINARO) {
			return;
		}
		long clock = npc.level().getOverworldClockTime(), day = CityCalendar.day(clock);
		Turno t = SHIFTS.get(p.getUUID());
		if (t != null && t.day == day) {
			if (!t.paid) {
				out.add(new DialogueOptions.Option(PAY, Component.translatable("trapani_mafia.salina.option.pay"), 1));
			}
		} else if (PAGATI.getOrDefault(p.getUUID(), -1) != day && Raccolta.hours(day, CityCalendar.hour(clock)) && CityRepository.get() != null && SaltYear.casella(CityRepository.get()) != null) {
			out.add(new DialogueOptions.Option(WORK, Component.translatable("trapani_mafia.salina.option.work"), 1));
		}
		out.add(new DialogueOptions.Option(ASK, Component.translatable("trapani_mafia.salina.option.ask"), 4));
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		if (!Set.of(WORK, PAY, ASK).contains(id)) {
			return null;
		}
		long day = CityCalendar.day(npc.level().getOverworldClockTime());
		SaltYear.Casella c = CityRepository.get() == null ? null : SaltYear.casella(CityRepository.get());
		Turno t = SHIFTS.get(p.getUUID());
		String topic = "salina_" + SaltYear.of(day).name().toLowerCase(Locale.ROOT);
		if (id.equals(WORK) && c != null && PAGATI.getOrDefault(p.getUUID(), -1) != day) {
			SHIFTS.put(p.getUUID(), new Turno(day));
			give(p, new ItemStack(PersonaggiFeature.item(Accessorio.PALA_SALINARO)));
			p.sendSystemMessage(Component.translatable("trapani_mafia.salina.where", c.x() + c.wide() / 2, c.z() + c.deep() / 2, Math.round(Math.hypot(p.getX() - c.x(), p.getZ() - c.z()))));
			topic = "salina_spiega";
		} else if (id.equals(PAY) && t != null && t.day == day && !t.paid) {
			topic = t.baskets == 0 ? "salina_nenti" : settle(p, r, t, c == null ? 24 : c.wide() * c.deep());
		}
		return DialogueOptions.Reply.of(Dialogue.sayWith(npc, r, p, topic, Map.of()).orElse(null));
	}

	/** Pays the day, takes the shovel back; and one does not go home from the salt pans without salt. */
	private static String settle(ServerPlayer p, Resident r, Turno t, int crust) {
		t.paid = true;
		PAGATI.put(p.getUUID(), t.day);
		EconomyService.earn(p, t.due(crust), false, "trapani_mafia.ledger.salina", r.displayName());
		for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
			if (p.getInventory().getItem(i).is(PersonaggiFeature.item(Accessorio.PALA_SALINARO))) {
				p.getInventory().getItem(i).shrink(1);
				break;
			}
		}
		give(p, new ItemStack(FoodFeature.SALE_TRAPANI, t.holes == 0 ? 2 : 1));
		Resident.Relation rel = r.relation(p.getUUID());
		rel.changeAffinity(t.holes == 0 ? 8 : t.holes < 5 ? 4 : 1);
		rel.changeTrust(t.holes < 5 ? 3 : 0);
		ResidentsFeature.markDirty();
		return t.holes == 0 ? "salina_paga_bona" : t.holes < 5 ? "salina_paga" : "salina_paga_mala";
	}

	private static void give(ServerPlayer p, ItemStack what) {
		if (!p.getInventory().add(what)) {
			Containers.dropItemStack(p.level(), p.getX(), p.getY(), p.getZ(), what);
		}
	}

	/** How many baskets somebody has filled today and how many holes they have made, or null (for the autotest). */
	public static int[] shift(UUID who) {
		Turno t = SHIFTS.get(who);
		return t == null ? null : new int[] {t.baskets, t.holes};
	}
}
