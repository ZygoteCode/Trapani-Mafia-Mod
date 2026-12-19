package it.trapanimafia.investigation;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Resident;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * The camera (phase 16 [NC-58]): a shot prints a photo with the street, the day and the hour, and the people one sees in it. For whoever investigates, a
 * photo taken where a clue of their case lies shows it: the scene, looked at again, says what the eye missed.
 */
public final class FotocameraItem extends Item {
	static final double SCENE = 10, PEOPLE = 16;
	static final int COOLDOWN = 40;

	public FotocameraItem(Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		if (!(player instanceof ServerPlayer p)) {
			return InteractionResult.SUCCESS;
		}
		if (p.getCooldowns().isOnCooldown(player.getItemInHand(hand))) {
			return InteractionResult.FAIL;
		}
		p.getCooldowns().addCooldown(player.getItemInHand(hand), COOLDOWN);
		level.playSound(null, p.blockPosition(), SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.PLAYERS, 0.7f, 1.8f);
		long clock = level.getOverworldClockTime();
		double hour = CityCalendar.hour(clock);
		String time = String.format(Locale.ROOT, "%02d:%02d", (int) hour, (int) ((hour - (int) hour) * 60));
		String street = it.trapanimafia.dialogue.Voci.street(p.getX(), p.getZ());
		List<String> seen = new ArrayList<>();
		for (CittadinoEntity e : level.getEntitiesOfClass(CittadinoEntity.class, p.getBoundingBox().inflate(PEOPLE), x -> p.hasLineOfSight(x))) {
			Resident r = e.residentId() == null ? null : ResidentsFeature.resident(e.residentId());
			if (r != null && seen.size() < 3) {
				seen.add(r.displayName());
			}
		}
		ItemStack photo = new ItemStack(InvestigationFeature.FOTO);
		List<Component> lore = new ArrayList<>();
		lore.add(Component.translatable("trapani_mafia.foto.dove", street.isEmpty() ? Component.translatable("trapani_mafia.foto.campagna") : Component.literal(street),
				CityCalendar.day(clock), time).withStyle(ChatFormatting.GRAY));
		lore.add((seen.isEmpty() ? Component.translatable("trapani_mafia.foto.nessuno") : Component.translatable("trapani_mafia.foto.persone", String.join(", ", seen)))
				.withStyle(ChatFormatting.DARK_GRAY));
		photo.set(DataComponents.LORE, new ItemLore(lore));
		if (!p.getInventory().add(photo)) {
			p.drop(photo, false, net.minecraft.util.Prediction.SERVER_ONLY);
		}
		// the scene of a case, photographed: the clue that was there
		InvestigationCase c = InvestigationService.data(p).current().orElse(null);
		if (c != null && InvestigationCase.OPEN.equals(c.status()) && InvestigationService.investigator(p)) {
			for (InvestigationCase.Lead lead : c.leads()) {
				if (!lead.found() && InvestigationCase.Lead.CLUE.equals(lead.type()) && Math.hypot(lead.x() - p.getX(), lead.z() - p.getZ()) <= SCENE) {
					p.sendSystemMessage(Component.translatable("trapani_mafia.foto.indizio").withStyle(ChatFormatting.AQUA));
					InvestigationService.discover(p, c, lead);
					break;
				}
			}
		}
		return InteractionResult.SUCCESS;
	}
}
