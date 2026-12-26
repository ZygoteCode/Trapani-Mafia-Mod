package it.trapanimafia.provincia;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.ModLang;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.core.provincia.Folla;
import it.trapanimafia.core.provincia.Marine;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.economy.Money;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.Paesani;
import it.trapanimafia.residents.sim.Villeggianti;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.live.Lidi;
import it.trapanimafia.world.live.Pieces;
import it.trapanimafia.world.live.SetUps;
import it.trapanimafia.world.signals.Parcheggi;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * A day by the sea in the towns (phase 20 [PV-18]): the board of the car parks that are full, the blackboard of a beach with no places left, the granita from the cart, the umbrella one
 * rents for the day; and what people say of the crowd, who lives there and who has come for the sea.
 */
public final class AlMare implements DialogueOptions.Provider {
	private static final String KEY = "trapani_mafia.al_mare.";
	private static final long GRANITA = 300;
	/** Who has an umbrella today: the day, and the beach by where it is. */
	private static final Map<UUID, long[]> AFFITTI = new HashMap<>();
	/** Who has been told the price, and until when a second touch means yes. */
	private static final Map<UUID, Long> DETTO = new HashMap<>();

	static void register() {
		DialogueOptions.register(new AlMare());
		SetUps.register((SetUps.Around) (day, x0, z0, side) -> cartelli(ProvinciaServer.seen, day, x0, z0, side));
		UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
			if (hand != InteractionHand.MAIN_HAND || !(player instanceof ServerPlayer p) || !(level instanceof ServerLevel city) || city.dimension() != TrapaniWorld.LEVEL) {
				return InteractionResult.PASS;
			}
			BlockPos at = hit.getBlockPos();
			String id = BuiltInRegistries.BLOCK.getKey(city.getBlockState(at).getBlock()).getPath();
			return id.equals("carretto_granite") ? granita(city, p, at) : id.startsWith("lettino_") && !id.equals("lettino_medico") ? ombrellone(city, p, at) : InteractionResult.PASS;
		});
	}

	static void clear() {
		AFFITTI.clear();
		DETTO.clear();
	}

	// ------------------------------------------------------------------ the boards

	/** The boards of a square of the world: at the car parks that fill up, on the beaches with no places left. */
	public static List<SetUps.SetUp> cartelli(StatoProvincia s, long day, int x0, int z0, int side) {
		int mx = x0 + side / 2, mz = z0 + side / 2;
		CityRepository.Loaded data = CityRepository.ready(mx, mz);
		if (s == null || data == null) {
			return null;
		}
		Comuni.Profilo c = Comuni.at(mx, mz);
		if (c == null || !Folla.meta(c) || c.id().equals("trapani") || !Folla.parcheggiPieni(c, day, 12) || !Marine.vicino(c.id(), mx, mz)) {
			return List.of();
		}
		List<SetUps.SetUp> out = new ArrayList<>();
		for (Parcheggi.Lot l : Parcheggi.in(data.data(), data.index(), x0, z0, x0 + side, z0 + side)) {
			int x = (l.x0() + l.x1()) / 2, z = (l.z0() + l.z1()) / 2;
			if (l.stalls().size() >= 8 && x >= x0 && x < x0 + side && z >= z0 && z < z0 + side) {
				out.add(completo(l, 10 + CityHash.at(l.area(), 3, 0x7C0) % 60 / 60.0));
			}
		}
		List<Lidi.Stretch> sand = Turismo.finiti(s, c, day, 12) ? Lidi.note(mx, mz) : List.of();
		if (sand == null) {
			return null;
		}
		for (Lidi.Stretch b : sand) {
			if (b.lido && b.x >= x0 && b.x < x0 + side && b.z >= z0 && b.z < z0 + side) {
				List<Supplier<Map<BlockPos, BlockState>>> places = new ArrayList<>();
				for (int[] d : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}, {2, 0}, {-2, 0}, {0, 2}, {0, -2}, {2, 2}, {-2, -2}, {3, 0}, {0, 3}}) {
					int x = b.x + d[0], z = b.z + d[1];
					places.add(() -> new Pieces().add("lavagna_spiaggia", x, CityTerrain.groundY(x, z) + 1, z, (b.way + 2) % 4).blocks());
				}
				out.add(new SetUps.SetUp(SetUps.FAR + "posti_finiti/" + b.x + "/" + b.z, b.x, b.z, 10, 17, places.getFirst(), places.subList(1, places.size())));
			}
		}
		return out;
	}

	/** The board of a full car park: at one of its corners, on the side of the street. */
	private static SetUps.SetUp completo(Parcheggi.Lot l, double from) {
		List<Supplier<Map<BlockPos, BlockState>>> places = new ArrayList<>();
		int[][] corners = {{l.x0() - 1, l.z0() - 1}, {l.x1() + 1, l.z1() + 1}, {l.x0() - 1, l.z1() + 1}, {l.x1() + 1, l.z0() - 1}, {(l.x0() + l.x1()) / 2, l.z0() - 1}, {(l.x0() + l.x1()) / 2, l.z1() + 1}, {l.x0() - 1, (l.z0() + l.z1()) / 2},
				{l.x1() + 1, (l.z0() + l.z1()) / 2}};
		int first = CityHash.at(l.area(), 9, 0x7C1) % corners.length;
		for (int k = 0; k < corners.length; k++) {
			int[] at = corners[(first + k) % corners.length];
			int way = Math.abs(at[0] - (l.x0() + l.x1()) / 2) > Math.abs(at[1] - (l.z0() + l.z1()) / 2) ? at[0] > l.x0() ? 1 : 3 : at[1] > l.z0() ? 2 : 0;
			places.add(() -> new Pieces().add("cartello_completo", at[0], CityTerrain.streetY(at[0], at[1]) + 1, at[1], way).blocks());
		}
		return new SetUps.SetUp(SetUps.FAR + "completo/" + (l.x0() + l.x1()) / 2 + "/" + (l.z0() + l.z1()) / 2, (l.x0() + l.x1()) / 2, (l.z0() + l.z1()) / 2, from, 18, places.getFirst(), places.subList(1, places.size()));
	}

	// ------------------------------------------------------------------ the cart and the umbrella

	/** Whether the cart at a place is shut for the day by who inspects it (phase 27 [OS-29]). */
	@FunctionalInterface
	public interface Fermo {
		boolean chiuso(int x, int z, long day);
	}

	public static volatile Fermo fermo = (x, z, day) -> false;

	private static InteractionResult granita(ServerLevel city, ServerPlayer p, BlockPos at) {
		double hour = CityCalendar.hour(city.getOverworldClockTime());
		if (fermo.chiuso(at.getX(), at.getZ(), CityCalendar.day(city.getOverworldClockTime()))) {
			p.sendOverlayMessage(Component.translatable(KEY + "carretto_controllo").withStyle(ChatFormatting.YELLOW));
			return InteractionResult.SUCCESS;
		}
		if (hour < 9 || hour >= 20) {
			p.sendOverlayMessage(Component.translatable(KEY + "carretto_chiuso").withStyle(ChatFormatting.GRAY));
			return InteractionResult.SUCCESS;
		}
		if (!EconomyService.pay(p, GRANITA, "trapani_mafia.ledger.granita", "")) {
			p.sendOverlayMessage(Component.translatable(KEY + "granita_soldi", Money.format(GRANITA)).withStyle(ChatFormatting.RED));
			return InteractionResult.SUCCESS;
		}
		String what = p.isShiftKeyDown() ? "granita_mandorla" : "granita_limone";
		ItemStack cup = new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse("trapani_mafia:" + what)));
		p.getInventory().placeItemBackInInventory(cup, net.minecraft.util.Prediction.SERVER_ONLY);
		city.playSound(null, at, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.8f, 0.8f);
		p.sendOverlayMessage(Component.translatable(KEY + what, Money.format(GRANITA)).withStyle(ChatFormatting.GREEN));
		return InteractionResult.SUCCESS;
	}

	/** What an umbrella with two sunbeds costs for a day: more where everybody wants one. In cents, to the half euro. */
	static long prezzo(Comuni.Profilo c, long day) {
		return Math.round((900 + (c == null ? 400 : Folla.di(c, day) * 12.0 * Math.pow(Listino.prezzo(c.id()), 0.35))) / 50.0) * 50;
	}

	private static InteractionResult ombrellone(ServerLevel city, ServerPlayer p, BlockPos at) {
		Lidi.Stretch lido = Lidi.lettino(at.getX(), at.getZ());
		long clock = city.getOverworldClockTime(), day = CityCalendar.day(clock);
		double hour = CityCalendar.hour(clock);
		if (lido == null || hour < Lidi.OPENS || hour >= Lidi.CLOSES) {
			return InteractionResult.PASS; // one's own, or nobody asks anything any more
		}
		long[] has = AFFITTI.get(p.getUUID());
		if (has != null && has[0] == day && Math.hypot(has[1] - lido.x, has[2] - lido.z) < 60) {
			return InteractionResult.PASS;
		}
		Comuni.Profilo c = Comuni.at(at.getX(), at.getZ());
		StatoProvincia s = ProvinciaServer.today(city.getServer());
		if (c != null && Turismo.finiti(s, c, day, hour)) {
			p.sendSystemMessage(Component.translatable(KEY + "posti_finiti", c.nome()).withStyle(ChatFormatting.GOLD));
			return InteractionResult.SUCCESS;
		}
		long price = prezzo(c == null || c.id().equals("trapani") ? null : c, day), now = city.getGameTime();
		if (DETTO.getOrDefault(p.getUUID(), Long.MIN_VALUE) < now) {
			DETTO.put(p.getUUID(), now + 200);
			p.sendOverlayMessage(Component.translatable(KEY + "ombrellone_prezzo", Money.format(price)).withStyle(ChatFormatting.YELLOW));
			return InteractionResult.SUCCESS;
		}
		DETTO.remove(p.getUUID());
		if (!EconomyService.pay(p, price, "trapani_mafia.ledger.ombrellone", "")) {
			p.sendOverlayMessage(Component.translatable(KEY + "ombrellone_soldi", Money.format(price)).withStyle(ChatFormatting.RED));
			return InteractionResult.SUCCESS;
		}
		AFFITTI.put(p.getUUID(), new long[] {day, lido.x, lido.z});
		city.playSound(null, at, SoundEvents.ARMOR_EQUIP_LEATHER.value(), SoundSource.BLOCKS, 0.8f, 1f);
		p.sendSystemMessage(Component.translatable(KEY + "ombrellone_tuo").withStyle(ChatFormatting.GREEN));
		return InteractionResult.SUCCESS;
	}

	// ------------------------------------------------------------------ what they say

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		if (npc.distanceTo(p) > 8 || r.identity().age() < 12) {
			return;
		}
		if (Villeggianti.town(r.id()) != null) {
			out.add(new DialogueOptions.Option("turista", Component.translatable(KEY + "opzione.turista"), 20));
			return;
		}
		String town = Paesani.town(r.id());
		if (town != null && Folla.meta(Comuni.of(town))) {
			out.add(new DialogueOptions.Option("folla", Component.translatable(KEY + "opzione.folla"), 33));
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		long day = CityCalendar.day(npc.level().getOverworldClockTime());
		int k = Math.floorMod(r.identity().index() + (int) (day % 3), 3);
		String key, town;
		if (id.equals("turista")) {
			town = Villeggianti.town(r.id());
			if (town == null) {
				return null;
			}
			key = "turista." + (Villeggianti.giornata(r.id()) ? "giornata" : Folla.meta(Comuni.of(town)) && Lidi.bathing(day) ? "mare" : "paese");
		} else if (id.equals("folla")) {
			town = Paesani.town(r.id());
			if (town == null) {
				return null;
			}
			int much = Folla.di(Comuni.of(town), day);
			key = "folla." + (much >= Folla.PIENO ? "piena" : much >= 45 ? "giusta" : "vuota");
		} else {
			return null;
		}
		String name = Comuni.of(town).nome(), text = KEY + key + "." + k;
		return DialogueOptions.Reply.of(Spoken.of(ModLang.text(ModLang.SICILIAN, text, name), ModLang.text(ModLang.ITALIAN, text, name), ModLang.text(ModLang.ENGLISH, text, name), "comune"));
	}
}
