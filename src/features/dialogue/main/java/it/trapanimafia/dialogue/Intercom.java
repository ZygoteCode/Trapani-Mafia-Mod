package it.trapanimafia.dialogue;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.Households;
import it.trapanimafia.world.CityLocator;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.city.CityFeatures.Building;
import it.trapanimafia.world.city.CityFeatures.Lot;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * "Cu è?" (E-28): whoever rings the bells of a block of flats is answered by somebody of the families who live there and are at home
 * now, if they are awake; a friend is told to come up. The families the census does not know answer too, sometimes; nobody loves who
 * rings during the controra.
 */
final class Intercom {
	private Intercom() {
	}

	/** Answers through the plate at {@code pos}; false when nobody does. */
	static boolean answer(ServerPlayer player, BlockPos pos) {
		CityRepository.Loaded city = CityRepository.at(pos.getX(), pos.getZ());
		var state = player.level().getBlockState(pos);
		if (city == null || !state.hasProperty(HorizontalDirectionalBlock.FACING)) {
			return false;
		}
		Direction wall = state.getValue(HorizontalDirectionalBlock.FACING).getOpposite();
		int x = pos.getX() + wall.getStepX(), z = pos.getZ() + wall.getStepZ(), b = CityLocator.buildingAt(city, x, z);
		if (b < 0) {
			return false;
		}
		Building building = city.data().buildings().get(b);
		int li = building.lotAt(x, z);
		List<Resident> home = new ArrayList<>();
		if (li >= 0 && li < building.lots().size()) {
			Lot lot = building.lots().get(li);
			for (int storey = 0; storey <= building.lotLevels(li); storey++) {
				for (int nth = 0; nth < 6; nth++) {
					List<Resident> family = Households.at(lot.doorX(), lot.doorZ(), storey, nth);
					if (family != null) {
						family.stream().filter(r -> r.alive && (r.activity == Activity.HOME || r.activity == Activity.LUNCH)).forEach(home::add);
					}
				}
			}
		}
		double hour = CityCalendar.hour(player.level().getOverworldClockTime());
		RandomSource random = player.getRandom();
		Resident who = home.isEmpty() ? null : home.get(random.nextInt(home.size()));
		if (who == null && random.nextFloat() > chance(hour)) {
			return false;
		}
		Resident.Relation known = who == null ? null : who.relationOrNull(player.getUUID());
		String topic = topic(hour, who, known != null && known.knowsName && known.affinity >= 15, random);
		List<DialogueLine> lines = DialogueLibrary.get().topics().getOrDefault(topic, List.of());
		if (lines.isEmpty()) {
			return false;
		}
		Map<String, String> words = who == null ? Map.of("player", player.getGameProfile().name()) : Spoken.vars(who, player.getGameProfile().name(), null);
		Spoken s = Spoken.of(lines.get(random.nextInt(lines.size())), words);
		String language = player.clientInformation().language(), plain = language.startsWith("it") || language.startsWith("scn") ? s.it() : s.en();
		MutableComponent said = Component.translatable("trapani_mafia.citofono.voice", s.main()).withStyle(ChatFormatting.GOLD);
		player.sendSystemMessage(plain.equals(s.main()) ? said : said.append(Component.literal("  " + plain).withStyle(ChatFormatting.GRAY)));
		return true;
	}

	/** How likely somebody is at home among the families one does not know. */
	private static double chance(double hour) {
		return hour >= 23 || hour < 7 ? 0.35 : hour >= 19 ? 0.85 : hour >= 13 && hour < 16.5 ? 0.6 : 0.45;
	}

	private static String topic(double hour, Resident who, boolean friend, RandomSource random) {
		if (hour >= 23 || hour < 6.5) {
			return "citofono_notti";
		}
		if (friend) {
			return "citofono_amicu";
		}
		if (hour >= 14 && hour < 16.3 && random.nextInt(3) > 0) {
			return "citofono_cuntrora";
		}
		if (who != null && who.identity().age() < 13) {
			return "citofono_picciriddu";
		}
		return switch (random.nextInt(4)) {
			case 0 -> "citofono_vinnituri";
			case 1 -> "citofono_sbagghiu";
			default -> "citofono_cu_e";
		};
	}
}
