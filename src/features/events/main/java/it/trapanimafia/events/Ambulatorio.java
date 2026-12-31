package it.trapanimafia.events;

import it.trapanimafia.dialogue.Dialogue;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.economy.Money;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.core.Holder;

import java.util.ArrayList;
import java.util.List;

/**
 * The surgery that really works (phase 16 [NC-56]): a doctor or a nurse of the town visits whoever asks. Who is hurt or ill pays the ticket and is
 * treated: health back, the bad effects gone; who is well is sent home with a smile and pays nothing.
 */
public final class Ambulatorio implements DialogueOptions.Provider {
	static final long TICKET = 1_800;
	/** Who is not to be asked for a visit though they have the trade: whoever is on duty in a hospital (phase 27). */
	public static volatile java.util.function.Predicate<java.util.UUID> altrove = id -> false;

	static void register() {
		DialogueOptions.register(new Ambulatorio());
	}

	/** Whether somebody needs care: hurt, or with a harmful effect on them. */
	static boolean needsCare(float health, float max, boolean harmed) {
		return health < max - 0.5f || harmed;
	}

	private static boolean harmed(ServerPlayer p) {
		for (MobEffectInstance e : p.getActiveEffects()) {
			if (e.getEffect().value().getCategory() == MobEffectCategory.HARMFUL) {
				return true;
			}
		}
		return false;
	}

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		if ((r.profession() == Profession.MEDICO || r.profession() == Profession.INFERMIERE) && !altrove.test(r.id())) {
			out.add(new DialogueOptions.Option("visita", Component.translatable("trapani_mafia.ambulatorio.chiedi" + (r.profession() == Profession.INFERMIERE ? "_infermiere" : r.identity().female() ? "_dottoressa" : "")), 12));
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		if (!"visita".equals(id)) {
			return null;
		}
		if (!needsCare(p.getHealth(), p.getMaxHealth(), harmed(p))) {
			return DialogueOptions.Reply.of(Dialogue.say(npc, r, p, "visita_sano", null).orElse(null));
		}
		if (!EconomyService.pay(p, TICKET, "trapani_mafia.ledger.ticket", r.fullName())) {
			p.sendSystemMessage(Component.translatable("trapani_mafia.ambulatorio.esente").withStyle(ChatFormatting.GRAY));
		}
		p.setHealth(p.getMaxHealth());
		List<Holder<MobEffect>> bad = new ArrayList<>();
		for (MobEffectInstance e : p.getActiveEffects()) {
			if (e.getEffect().value().getCategory() == MobEffectCategory.HARMFUL) {
				bad.add(e.getEffect());
			}
		}
		bad.forEach(p::removeEffect);
		p.sendSystemMessage(Component.translatable("trapani_mafia.ambulatorio.curato", Money.format(TICKET)).withStyle(ChatFormatting.GREEN));
		return DialogueOptions.Reply.of(Dialogue.say(npc, r, p, "visita_cura", null).orElse(null));
	}
}
