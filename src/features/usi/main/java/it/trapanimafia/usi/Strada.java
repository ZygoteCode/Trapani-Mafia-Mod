package it.trapanimafia.usi;

import it.trapanimafia.arredi.ParatoiaBlock;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.dialogue.Dialogue;
import it.trapanimafia.food.FoodFeature;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.gen.SaltPans;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.Leashable;
import net.minecraft.world.entity.decoration.LeashFenceKnotEntity;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** The things of the street and of the harbour: the bins (E-15…E-17), the pot of basil (E-09), the letter box (E-31), the bollard (E-50), the nets (E-54), the sluice of the salt pans (E-68). */
final class Strada {
	/** How long a pot of basil takes to have leaves again, in ticks. */
	private static final int REGROWS = 20 * 60 * 8;
	private static final Map<BlockPos, Long> PICKED = new HashMap<>();

	private Strada() {
	}

	static void register() {
		Usi.on(Strada::bin, "cestino_rifiuti", "cassonetto_*", "mastello_*");
		Usi.on(Strada::basil, "vaso_basilico");
		Usi.on((p, level, pos, state) -> {
			Usi.tell(p, "mail.box");
			return true;
		}, "cassetta_lettere");
		Usi.on(Strada::letters, "cassette_postali");
		Usi.on(Strada::moor, "bitta");
		Usi.on(Strada::net, "rete_pesca");
		Usi.on(Strada::sluice, "paratoia");
	}

	static void clear() {
		PICKED.clear();
	}

	private static String name(BlockState state) {
		return BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath();
	}

	// ------------------------------------------------------------------ the bins

	/** What one would be sorry for is not thrown away by a click: tools, what has a name or an enchantment, the telephone, the keys. */
	private static boolean dear(ItemStack stack) {
		String id = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
		return stack.isDamageableItem() || stack.isEnchanted() || stack.has(DataComponents.CUSTOM_NAME) || id.equals("telefono") || id.startsWith("chiavi_") || id.contains("diamond") || id.contains("emerald") || id.contains("netherite");
	}

	private static boolean bin(ServerPlayer p, ServerLevel level, BlockPos pos, BlockState state) {
		ItemStack stack = p.getMainHandItem();
		String colour = Rifiuti.colour(name(state));
		if (stack.isEmpty()) {
			Usi.tell(p, colour == null ? "bin.empty_hands" : "bin.colour." + colour);
			return true;
		}
		if (dear(stack)) {
			Usi.tell(p, "bin.dear", stack.getHoverName());
			return true;
		}
		String right = Rifiuti.bin(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString(), stack.has(DataComponents.FOOD));
		Usi.tell(p, colour == null || colour.equals(right) ? "bin.thrown" : "bin.wrong." + right, stack.getHoverName());
		if (!p.isCreative()) {
			stack.shrink(1);
		}
		level.playSound(null, pos, SoundEvents.BARREL_CLOSE, SoundSource.BLOCKS, 0.5f, 1.3f);
		if (colour != null) {
			judged(p, level, pos, colour.equals(right));
		}
		return true;
	}

	/** Somebody has always seen which bin it went into. */
	private static void judged(ServerPlayer p, ServerLevel level, BlockPos pos, boolean good) {
		CittadinoEntity who = Usi.near(level, pos, 10, e -> e.resident() != null && e.occasion() == null && !e.speaking() && e.resident().identity().age() >= 35);
		if (who == null) {
			return;
		}
		who.face(p, 60);
		Dialogue.say(who, who.resident(), p, good ? "rifiuti_bravo" : "rifiuti_sbaglio", null);
		who.gesture(good ? Gesto.SALUTA : Gesto.MANO_A_CARCIOFO);
		Resident.Relation rel = who.resident().relation(p.getUUID());
		String today = "rifiuti:" + CityCalendar.day(level.getOverworldClockTime());
		if (!rel.memories.contains(today)) {
			rel.remember(today);
			rel.changeAffinity(good ? 2 : -1);
			ResidentsFeature.markDirty();
		}
	}

	// ------------------------------------------------------------------ the basil, the post

	private static boolean basil(ServerPlayer p, ServerLevel level, BlockPos pos, BlockState state) {
		long now = level.getGameTime();
		if (PICKED.getOrDefault(pos, -1L) > now) {
			Usi.tell(p, "basil.bare");
			return true;
		}
		PICKED.put(pos.immutable(), now + REGROWS);
		ItemStack leaves = new ItemStack(FoodFeature.BASILICO, 2);
		if (!p.getInventory().add(leaves)) {
			Containers.dropItemStack(level, p.getX(), p.getY(), p.getZ(), leaves);
		}
		level.playSound(null, pos, SoundEvents.SWEET_BERRY_BUSH_PICK_BERRIES, SoundSource.BLOCKS, 0.7f, 1.2f);
		level.sendParticles(ParticleTypes.HAPPY_VILLAGER, pos.getX() + 0.5, pos.getY() + 0.6, pos.getZ() + 0.5, 3, 0.15, 0.1, 0.15, 0);
		Usi.tell(p, "basil.picked");
		CittadinoEntity lady = Permesso.of(p, pos) == Permesso.Casa.MIA ? null : Usi.near(level, pos, 12, e -> e.resident() != null && e.occasion() == null && e.resident().identity().female() && e.resident().identity().age() >= 45);
		if (lady != null) {
			lady.face(p, 60);
			lady.gesture(Gesto.MANO_A_CARCIOFO);
			Dialogue.say(lady, lady.resident(), p, "basilico", null);
		}
		return true;
	}

	private static boolean letters(ServerPlayer p, ServerLevel level, BlockPos pos, BlockState state) {
		Usi.tell(p, Permesso.of(p, pos) == Permesso.Casa.MIA ? "mail.mine." + (1 + Math.floorMod(CityCalendar.day(level.getOverworldClockTime()) + pos.hashCode(), 5)) : "mail.others");
		level.playSound(null, pos, SoundEvents.IRON_TRAPDOOR_CLOSE, SoundSource.BLOCKS, 0.4f, 1.6f);
		return true;
	}

	// ------------------------------------------------------------------ the harbour

	/** Ties the nearest boat to the bollard; with none about that is loose, lets go the ones that are tied to it. */
	private static boolean moor(ServerPlayer p, ServerLevel level, BlockPos pos, BlockState state) {
		// those that one leads by a rope of the game, first
		List<Leashable> led = Leashable.leashableLeashedTo(p);
		if (!led.isEmpty()) {
			LeashFenceKnotEntity knot = LeashFenceKnotEntity.getOrCreateKnot(level, pos);
			led.forEach(b -> b.setLeashedTo(knot, true));
			knot.playPlacementSound();
			Usi.tell(p, "mooring.tied");
			return true;
		}
		AbstractBoat loose = null;
		for (AbstractBoat b : level.getEntitiesOfClass(AbstractBoat.class, new AABB(pos).inflate(6.5, 4, 6.5), b -> !b.isLeashed() && (b.getPassengers().isEmpty() || b.hasPassenger(p)))) {
			if (loose == null || b.distanceToSqr(Vec3.atCenterOf(pos)) < loose.distanceToSqr(Vec3.atCenterOf(pos))) {
				loose = b;
			}
		}
		if (loose != null) {
			LeashFenceKnotEntity knot = LeashFenceKnotEntity.getOrCreateKnot(level, pos);
			loose.setLeashedTo(knot, true);
			knot.playPlacementSound();
			Usi.tell(p, "mooring.tied");
			return true;
		}
		List<Leashable> tied = LeashFenceKnotEntity.getKnot(level, pos).map(Leashable::leashableLeashedTo).orElse(List.of());
		tied.forEach(Leashable::removeLeash);
		if (!tied.isEmpty()) {
			level.playSound(null, pos, SoundEvents.LEAD_UNTIED, SoundSource.BLOCKS, 0.8f, 0.8f);
		}
		Usi.tell(p, tied.isEmpty() ? "mooring.nobody" : "mooring.loose");
		return true;
	}

	/** Whoever is at the nets shows how it is done. */
	private static boolean net(ServerPlayer p, ServerLevel level, BlockPos pos, BlockState state) {
		CittadinoEntity who = Usi.near(level, pos, 9, e -> e.resident() != null && e.occasion() == null && (e.resident().profession() == Profession.PESCATORE || e.resident().profession() == Profession.PENSIONATO && !e.resident().identity().female()));
		level.playSound(null, pos, SoundEvents.LEAD_TIED, SoundSource.BLOCKS, 0.8f, 0.8f);
		if (who == null || Dialogue.say(who, who.resident(), p, "rete", null).isEmpty()) {
			Usi.tell(p, "net");
		} else {
			who.face(p, 60);
			who.gesture(Gesto.QUANTO_ERA_GRANDE);
		}
		return true;
	}

	/** The gate goes up or down, and the water with it. */
	private static boolean sluice(ServerPlayer p, ServerLevel level, BlockPos pos, BlockState state) {
		boolean open = !state.getValue(ParatoiaBlock.OPEN);
		level.setBlock(pos, state.setValue(ParatoiaBlock.OPEN, open), Block.UPDATE_ALL);
		level.playSound(null, pos, open ? SoundEvents.FENCE_GATE_OPEN : SoundEvents.FENCE_GATE_CLOSE, SoundSource.BLOCKS, 0.8f, 0.7f);
		if (open) {
			level.playSound(null, pos, SoundEvents.WATER_AMBIENT, SoundSource.BLOCKS, 0.9f, 1.1f);
			level.sendParticles(ParticleTypes.SPLASH, pos.getX() + 0.5, pos.getY() + 0.9, pos.getZ() + 0.5, 24, 0.35, 0.05, 0.35, 0.05);
		}
		Component between = tra(pos, state);
		if (between == null) {
			Usi.tell(p, open ? "sluice.open" : "sluice.shut");
		} else {
			p.sendOverlayMessage(Component.translatable("trapani_mafia.usi.sluice." + (open ? "open" : "shut")).append(" ").append(between));
		}
		return true;
	}

	/** Which basins a sluice is between, by the names the salt makers give them, the water going from the first to the second; null where it is between none. */
	private static Component tra(BlockPos pos, BlockState state) {
		CityRepository.Loaded city = CityRepository.at(pos.getX(), pos.getZ());
		if (city == null) {
			return null;
		}
		SaltPans pans = SaltPans.of(city.data());
		Direction way = state.getValue(HorizontalDirectionalBlock.FACING);
		SaltPans.Pan a = pans.accanto(pos.getX(), pos.getZ(), way.getStepX(), way.getStepZ()), b = pans.accanto(pos.getX(), pos.getZ(), -way.getStepX(), -way.getStepZ());
		if (a == null && b == null) {
			return null;
		}
		SaltPans.Nome from = SaltPans.Nome.di(a == null ? b : a), to = SaltPans.Nome.di(b == null ? a : b);
		if (from.ordinal() > to.ordinal()) {
			SaltPans.Nome other = from;
			from = to;
			to = other;
		}
		Component one = Component.translatable("trapani_mafia.vasca." + from.name().toLowerCase(Locale.ROOT)), two = Component.translatable("trapani_mafia.vasca." + to.name().toLowerCase(Locale.ROOT));
		return from == to ? Component.translatable("trapani_mafia.vasca.sola", one, from.da, from.a) : Component.translatable("trapani_mafia.vasca.tra", one, two, to.da, to.a);
	}
}
