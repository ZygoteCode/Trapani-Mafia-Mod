package it.trapanimafia.realestate;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.dialogue.Dialogue;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.economy.Money;
import it.trapanimafia.realestate.PropertyRegistry.Ownership;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.Programme;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Businesses with employees (phase 16 [NC-44]): the owner of a shop can take on somebody of the town who has no work; the employee is at the counter in
 * the shop hours, the takings grow by a quarter, and the wage goes out every day. Who cannot pay the wage loses the employee.
 */
final class Dipendenti implements DialogueOptions.Provider {
	static final long WAGE = 2_500;
	static volatile MinecraftServer server;

	private Dipendenti() {
	}

	static void register() {
		DialogueOptions.register(new Dipendenti());
		Programme.register(Dipendenti::duty);
		net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STARTED.register(s -> server = s);
		net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STOPPED.register(s -> server = null);
	}

	/** Business key -> the resident who works there. */
	static Map<String, String> all(MinecraftServer server) {
		Map<String, String> m = server.overworld().getAttached(RealEstateFeature.EMPLOYEES);
		return m == null ? Map.of() : m;
	}

	static void set(MinecraftServer server, String business, UUID resident) {
		Map<String, String> m = new HashMap<>(all(server));
		if (resident == null) {
			m.remove(business);
		} else {
			m.put(business, resident.toString());
		}
		server.overworld().setAttached(RealEstateFeature.EMPLOYEES, Map.copyOf(m));
	}

	/** Whether somebody may be taken on: of working age, without work and out of the organisations. */
	static boolean hireable(Resident r) {
		int age = r.identity().age();
		return r.alive && age >= 18 && age <= 60 && r.profession() == Profession.DISOCCUPATO && r.faction.isEmpty();
	}

	/** The shop hours of an employee: mornings and late afternoons, Monday to Saturday. */
	static boolean working(long day, double hour) {
		return CityCalendar.weekday(day) <= 5 && (hour >= 9 && hour < 13 || hour >= 16.5 && hour < 20);
	}

	private static Map.Entry<String, Ownership> business(MinecraftServer server, UUID owner) {
		for (Map.Entry<String, Ownership> e : RealEstateService.holdings(server, owner)) {
			if (RealEstateService.BUSINESS.equals(e.getValue().kind())) {
				return e;
			}
		}
		return null;
	}

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		if (!hireable(r) || all(p.level().getServer()).containsValue(r.id().toString())) {
			return;
		}
		Map.Entry<String, Ownership> b = business(p.level().getServer(), p.getUUID());
		if (b != null && !all(p.level().getServer()).containsKey(b.getKey())) {
			out.add(new DialogueOptions.Option("assumi", Component.translatable("trapani_mafia.dipendenti.offri", b.getValue().label(), Money.format(WAGE)), 45));
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		if (!"assumi".equals(id)) {
			return null;
		}
		Map.Entry<String, Ownership> b = business(p.level().getServer(), p.getUUID());
		if (b == null) {
			return null;
		}
		set(p.level().getServer(), b.getKey(), r.id());
		r.relation(p.getUUID()).changeAffinity(10);
		ResidentsFeature.markDirty();
		p.sendSystemMessage(Component.translatable("trapani_mafia.dipendenti.assunto", r.fullName(), b.getValue().label()).withStyle(ChatFormatting.GREEN));
		return DialogueOptions.Reply.of(Dialogue.say(npc, r, p, "dipendente_si", null).orElse(null));
	}

	/** The employee at the counter of the business in the shop hours. */
	private static Programme.Duty duty(Resident r, long day, double hour) {
		MinecraftServer s = server;
		if (s == null || !working(day, hour)) {
			return null;
		}
		for (Map.Entry<String, String> e : all(s).entrySet()) {
			if (e.getValue().equals(r.id().toString())) {
				Ownership o = RealEstateService.registry(s).owned().get(e.getKey());
				return o == null ? null : new Programme.Duty(Activity.WORK, o.x(), o.z());
			}
		}
		return null;
	}

	/** At the daily takings: a quarter more with an employee, the wage paid, or the employee gone. @return the extra takings */
	static long payday(ServerPlayer owner, String business, long income) {
		MinecraftServer s = owner.level().getServer();
		String employee = all(s).get(business);
		if (employee == null) {
			return 0;
		}
		Resident r = ResidentsFeature.resident(UUID.fromString(employee));
		if (r == null || !r.alive || !EconomyService.pay(owner, WAGE, "trapani_mafia.ledger.stipendio", r.fullName())) {
			set(s, business, null);
			owner.sendSystemMessage(Component.translatable("trapani_mafia.dipendenti.pers" + (r != null && r.identity().female() ? "a" : "o"), r == null ? "" : r.fullName()).withStyle(ChatFormatting.RED));
			return 0;
		}
		return income / 4;
	}
}
