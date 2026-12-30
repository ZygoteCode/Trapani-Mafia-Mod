package it.trapanimafia.civic;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.Prefettura;
import it.trapanimafia.dialogue.Dialogue;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.economy.Money;
import it.trapanimafia.factions.FactionsFeature;
import it.trapanimafia.factions.Profile;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Census;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.world.gen.CityHash;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Follow the money (phase 10 [18]; docs/studi/MAFIA_E_ANTIMAFIA.md, 6.18): for who serves in the police. A colleague names a member of an organisation of the town;
 * the officer asks a clerk for what they declare, another for what is in their name and in the name of their family, and the relative whose name is on the shop
 * for the truth. When what they own is beyond what they could ever have earned, a magistrate asks for the seizure, and the house begins its way to the town
 * ({@link CivicFeature#seize}). Only the logic of an investigation: no chase, no weapon.
 */
final class Patrimonio implements DialogueOptions.Provider {
	/** How many years of declared income the assets are measured against, and from how much beyond them the disproportion is proven. */
	static final int YEARS = 10;
	static final double DISPROPORTION = 1.5;
	static final long REWARD_CENTS = 30_000;

	/** The file: whom, what they declare (cents a year, -1 not yet), what is in the family's name (-1 not yet), the relative of the shop, whether they told. */
	record Data(String target, long income, long assets, String nominee, boolean confessed) {
		static final Data NONE = new Data("", -1, -1, "", false);
		static final Codec<Data> CODEC = RecordCodecBuilder.create(i -> i.group(
				Codec.STRING.optionalFieldOf("target", "").forGetter(Data::target),
				Codec.LONG.optionalFieldOf("income", -1L).forGetter(Data::income),
				Codec.LONG.optionalFieldOf("assets", -1L).forGetter(Data::assets),
				Codec.STRING.optionalFieldOf("nominee", "").forGetter(Data::nominee),
				Codec.BOOL.optionalFieldOf("confessed", false).forGetter(Data::confessed)
		).apply(i, Data::new));

		boolean open() {
			return !target.isEmpty();
		}

		/** Proven: income and assets known, the nominee has told, and the assets are beyond ten years of income. */
		boolean proven() {
			return income >= 0 && assets >= 0 && confessed && disproportionate(income, assets);
		}
	}

	/** Whether assets are beyond what ten years of that income could buy, with half again to spare. */
	static boolean disproportionate(long incomePerYear, long assets) {
		return assets > incomePerYear * YEARS * DISPROPORTION;
	}

	/** What is in the name of the member and of their family: the house, the car, the shop in the name of a relative. All in cents, the same every time. */
	static long assets(Resident member) {
		long h = CityHash.mix(member.id().getLeastSignificantBits() ^ 0xA55E7L);
		long house = 18_000_000L + Math.floorMod(h, 22L) * 1_000_000L;
		long car = 3_500_000L + Math.floorMod(h >>> 8, 6L) * 1_000_000L;
		long shop = 15_000_000L + Math.floorMod(h >>> 16, 20L) * 1_000_000L;
		return house + car + shop;
	}

	/** On the profile of who has brought it to the end: that member's goods are taken, and nobody gives them the same file again. */
	private static final String SEQUESTRATO = "patrimonio:";

	static Data data(ServerPlayer p) {
		Data d = p.getAttached(CivicFeature.PATRIMONIO);
		return d == null ? Data.NONE : d;
	}

	private static void save(ServerPlayer p, Data d) {
		p.setAttached(CivicFeature.PATRIMONIO, d);
	}

	private static boolean police(ServerPlayer p) {
		return "forze_ordine".equals(FactionsFeature.profile(p).role());
	}

	private static Resident resident(String id) {
		try {
			return id.isEmpty() ? null : ResidentsFeature.resident(UUID.fromString(id));
		} catch (IllegalArgumentException e) {
			return null;
		}
	}

	/** A member of an organisation with a family: the shop is in the name of one of them. */
	private static Resident pickTarget(ServerPlayer p) {
		Census census = ResidentsFeature.census();
		if (census == null) {
			return null;
		}
		List<Resident> members = new ArrayList<>();
		for (Resident r : census.residents()) {
			if (r.alive && !r.faction.isEmpty() && !FactionsFeature.profile(p).has(SEQUESTRATO + r.id()) && nominee(r) != null) {
				members.add(r);
			}
		}
		if (members.isEmpty()) {
			return null;
		}
		long day = CityCalendar.day(p.level().getOverworldClockTime());
		return members.get((int) Math.floorMod(p.getUUID().getLeastSignificantBits() ^ day, (long) members.size()));
	}

	/** The relative whose name is on the shop: the spouse, else a parent, else a grown child; one with no organisation. */
	static Resident nominee(Resident member) {
		List<UUID> family = new ArrayList<>();
		if (member.family().spouse() != null) {
			family.add(member.family().spouse());
		}
		family.addAll(member.family().parents());
		family.addAll(member.family().children());
		for (UUID u : family) {
			Resident r = ResidentsFeature.resident(u);
			if (r != null && r.alive && r.faction.isEmpty() && r.identity().age() >= 18) {
				return r;
			}
		}
		return null;
	}

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		if (!police(p) || npc.distanceTo(p) > 8) {
			return;
		}
		Data d = data(p);
		Resident target = resident(d.target());
		boolean colleague = r.profession() == Profession.CARABINIERE || r.profession() == Profession.POLIZIOTTO || r.profession() == Profession.FINANZIERE;
		if (colleague && !d.open()) {
			out.add(new DialogueOptions.Option("denaro_inizia", Component.translatable("trapani_mafia.patrimonio.opzione_inizia"), 40));
		}
		if (target == null) {
			return;
		}
		if (r.profession() == Profession.IMPIEGATO) {
			if (d.income() < 0) {
				out.add(new DialogueOptions.Option("denaro_redditi", Component.translatable("trapani_mafia.patrimonio.opzione_redditi", target.fullName()), 50));
			} else if (d.assets() < 0) {
				out.add(new DialogueOptions.Option("denaro_beni", Component.translatable("trapani_mafia.patrimonio.opzione_beni", target.fullName()), 50));
			}
		}
		if (r.id().toString().equals(d.nominee()) && !d.confessed()) {
			out.add(new DialogueOptions.Option("denaro_prestanome", Component.translatable("trapani_mafia.patrimonio.opzione_prestanome"), 55));
		}
		if (r.profession() == Profession.MAGISTRATO && d.proven()) {
			out.add(new DialogueOptions.Option("denaro_sequestro", Component.translatable("trapani_mafia.patrimonio.opzione_sequestro", target.fullName()), 60));
		} else if (r.profession() == Profession.MAGISTRATO && d.income() >= 0 && d.assets() >= 0 && d.confessed()) {
			out.add(new DialogueOptions.Option("denaro_archivia", Component.translatable("trapani_mafia.patrimonio.opzione_archivia", target.fullName()), 60));
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		Data d = data(p);
		Resident target = resident(d.target());
		switch (id) {
			case "denaro_inizia" -> {
				Resident t = pickTarget(p);
				if (t == null) {
					return DialogueOptions.Reply.of(Dialogue.say(npc, r, p, "denaro_niente", null).orElse(null));
				}
				Resident nominee = nominee(t);
				save(p, new Data(t.id().toString(), -1, -1, nominee.id().toString(), false));
				p.sendSystemMessage(Component.translatable("trapani_mafia.patrimonio.inizio", t.fullName(), Component.translatable(t.profession().key()))
						.withStyle(ChatFormatting.GOLD));
				return DialogueOptions.Reply.of(Dialogue.say(npc, r, p, "denaro_collega", null).orElse(null));
			}
			case "denaro_redditi" -> {
				if (target == null) {
					return null;
				}
				long income = target.profession().monthlyIncomeCents() * 12;
				save(p, new Data(d.target(), income, d.assets(), d.nominee(), d.confessed()));
				p.sendSystemMessage(Component.translatable("trapani_mafia.patrimonio.redditi", target.fullName(), Money.format(income)).withStyle(ChatFormatting.AQUA));
				return DialogueOptions.Reply.of(Dialogue.say(npc, r, p, "denaro_ufficio", null).orElse(null));
			}
			case "denaro_beni" -> {
				Resident nominee = resident(d.nominee());
				if (target == null || nominee == null) {
					return null;
				}
				long assets = assets(target);
				save(p, new Data(d.target(), d.income(), assets, d.nominee(), d.confessed()));
				p.sendSystemMessage(Component.translatable("trapani_mafia.patrimonio.beni", Money.format(assets), nominee.fullName()).withStyle(ChatFormatting.AQUA));
				return DialogueOptions.Reply.of(Dialogue.say(npc, r, p, "denaro_ufficio", null).orElse(null));
			}
			case "denaro_prestanome" -> {
				Resident.Relation rel = r.relation(p.getUUID());
				if (rel.affinity < 15 && rel.trust < 5) {
					rel.changeAffinity(1);
					ResidentsFeature.markDirty();
					return DialogueOptions.Reply.of(Dialogue.say(npc, r, p, "denaro_prestanome_no", null).orElse(null));
				}
				save(p, new Data(d.target(), d.income(), d.assets(), d.nominee(), true));
				rel.remember("prestanome");
				ResidentsFeature.markDirty();
				p.sendSystemMessage(Component.translatable("trapani_mafia.patrimonio.confessa").withStyle(ChatFormatting.AQUA));
				return DialogueOptions.Reply.of(Dialogue.say(npc, r, p, "denaro_prestanome_si", null).orElse(null));
			}
			case "denaro_archivia" -> {
				save(p, Data.NONE);
				p.sendSystemMessage(Component.translatable("trapani_mafia.patrimonio.archiviato", target == null ? "" : target.fullName()).withStyle(ChatFormatting.GRAY));
				return DialogueOptions.Reply.of(Dialogue.say(npc, r, p, "denaro_magistrato", null).orElse(null));
			}
			case "denaro_sequestro" -> {
				if (target == null || !d.proven()) {
					return null;
				}
				String faction = target.faction;
				CivicData.Confiscation c = CivicFeature.seize(p, faction, target.home().doorX(), target.home().doorZ(), false);
				save(p, Data.NONE);
				long day = CityCalendar.day(p.level().getOverworldClockTime());
				Prefettura.report(faction, day);
				FactionsFeature.setProfile(p, FactionsFeature.profile(p).withReputation(Profile.JUSTICE, 10).withFlag(SEQUESTRATO + target.id()));
				EconomyService.earn(p, REWARD_CENTS, false, "trapani_mafia.ledger.case_reward", target.fullName());
				p.sendSystemMessage(Component.translatable(c == null ? "trapani_mafia.patrimonio.sequestro_senza_casa" : "trapani_mafia.patrimonio.sequestro",
						target.fullName()).withStyle(ChatFormatting.GREEN));
				return DialogueOptions.Reply.of(Dialogue.say(npc, r, p, "denaro_magistrato", null).orElse(null));
			}
			default -> {
				return null;
			}
		}
	}
}
