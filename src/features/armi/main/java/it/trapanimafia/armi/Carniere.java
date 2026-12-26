package it.trapanimafia.armi;

import com.mojang.serialization.Codec;
import it.trapanimafia.armi.ChiPuoPortare.Perche;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.core.TrapaniItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.component.TooltipDisplay;

import java.util.List;
import java.util.function.Consumer;

/**
 * What one brings home (phase 29 [AR-25, AR-26]): one picks up what lies in the grass, it is written on the card there and then, and it goes into brown paper with its name on it. What one should not have taken has no name to write: a grey bundle,
 * that nobody will cook. It is eaten or given, never sold. Server thread; the table is pure.
 */
final class Carniere {
	/** From how far everything that has ears leaves when one lets go. */
	private static final double SENTONO = 110;

	/** How it stands with what one has taken. */
	enum Esito {
		REGOLARE, TROPPI, SQUADRA, SPECIE, LUOGO;

		boolean bene() {
			return this == REGOLARE;
		}
	}

	/** Brown paper with a tag: what is in it is written on it. */
	private static final class Incarto extends Item {
		Incarto(Properties p) {
			super(p);
		}

		@Override
		public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> lines, TooltipFlag flag) {
			String species = stack.getOrDefault(SPECIE, "");
			if (!species.isEmpty()) {
				lines.accept(Component.translatable("trapani_mafia.armi.carniere.dentro", Component.translatable("trapani_mafia.armi.fauna." + species)).withStyle(ChatFormatting.GRAY));
			}
		}
	}

	static DataComponentType<String> SPECIE;
	static final String SENZA_NOME = "fagotto_senza_nome";
	/** The parcels one may cook or give. */
	static final List<String> INCARTI = List.of("coniglio_incartato", "penna_incartata", "cinghiale_incartato");

	private Carniere() {
	}

	/** Pure: what is wrong first, when something is. {@code team} a species that only a team goes after, {@code inTeam} whether one is at one's post in one. */
	static Esito esito(Perche carry, Calendario.Perche calendar, boolean team, boolean inTeam, boolean over) {
		return carry != Perche.SI ? Esito.LUOGO : calendar != Calendario.Perche.SI ? Esito.SPECIE : team && !inTeam ? Esito.SQUADRA : over ? Esito.TROPPI : Esito.REGOLARE;
	}

	/** Which parcel a species becomes; nothing for those that nobody eats: whoever has to comes for them. */
	static String incarto(String species) {
		return switch (species) {
			case "coniglio" -> "coniglio_incartato";
			case "cinghiale" -> "cinghiale_incartato";
			case "volpe", "gazza" -> "";
			default -> "penna_incartata";
		};
	}

	static void register() {
		SPECIE = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, TrapaniIds.id("armi_specie"), DataComponentType.<String>builder().persistent(Codec.STRING).networkSynchronized(ByteBufCodecs.STRING_UTF8).build());
		for (String name : INCARTI) {
			TrapaniItems.register(name, Incarto::new, new Item.Properties().stacksTo(16).component(DataComponents.LORE, new ItemLore(List.of(Component.translatable("item.trapani_mafia." + name + ".lore")))));
		}
		TrapaniItems.register(SENZA_NOME, Item::new, new Item.Properties().stacksTo(16).component(DataComponents.LORE, new ItemLore(List.of(Component.translatable("item.trapani_mafia." + SENZA_NOME + ".lore")))));
		Bersaglio.conosce(e -> e instanceof CaneEntity ? Bersaglio.DI_CASA : e instanceof SelvaticoEntity s ? s.specie().stato().siCaccia() ? Bersaglio.SELVAGGINA : Bersaglio.PROTETTO : null);
		Sparo.ascolta((city, what) -> {
			Selvatici.rumore(city, what.chi().getX(), what.chi().getZ(), SENTONO);
			if (what.chiE() instanceof SelvaticoEntity e && !(e instanceof CaneEntity) && what.arma().danno() > 0 && Selvatici.colpito(city, e)) {
				e.preso(what.chi().getUUID(), giudica(what.chi(), e.id(), what.perche()));
			}
		});
	}

	static ItemStack pacco(String name, String species, int many) {
		ItemStack s = new ItemStack(BuiltInRegistries.ITEM.getValue(TrapaniIds.id(name)), many);
		if (!species.isEmpty()) {
			s.set(SPECIE, species);
		}
		return s;
	}

	/** How it stands with one of a species, taken there and then by somebody who could, or could not, carry a gun there. */
	static Esito giudica(ServerPlayer p, String species, Perche carry) {
		long day = Carte.giorno(p);
		Calendario.Ambito where = Caccia.dove(p).ambito();
		Calendario.Apertura a = where == null ? Calendario.di(species) : Calendario.di(species, where.id());
		boolean over = a != null && !p.isCreative() && Carte.tesserino(p).per(day).troppi(day, species, a);
		return esito(carry, p.isCreative() && a != null ? Calendario.Perche.SI : Calendario.consentito(species, where, day, Carte.ora(p), Caccia.sospesa.test(day)), Fauna.di(species).stato() == Fauna.Stato.SQUADRA, p.isCreative() || Squadra.allaPosta(p), over);
	}

	/** Somebody bends down to pick one up. @return whether anything has come of it */
	static boolean raccoglie(ServerPlayer p, SelvaticoEntity e) {
		if (!Selvatici.giace(e)) {
			return false;
		}
		String species = e.id(), T = "trapani_mafia.armi.carniere.";
		Component name = Component.translatable("trapani_mafia.armi.fauna." + species);
		if (Squadra.inCorso(p) && Fauna.di(species).stato() == Fauna.Stato.SQUADRA) {
			p.sendOverlayMessage(Component.translatable(T + "squadra_dopo").withStyle(ChatFormatting.YELLOW)); // it is everybody's: at the end
			return true;
		}
		if (e.chi() == null || !e.chi().equals(p.getUUID())) {
			p.sendOverlayMessage(Component.translatable(T + "altrui").withStyle(ChatFormatting.YELLOW));
			return true;
		}
		long day = Carte.giorno(p);
		Esito how = e.esito();
		if (how == Esito.REGOLARE && !p.isCreative()) { // two may be lying there: it is the one written down that counts
			Calendario.Ambito where = Caccia.dove(p).ambito();
			Calendario.Apertura a = where == null ? Calendario.di(species) : Calendario.di(species, where.id());
			if (a == null || Carte.tesserino(p).per(day).troppi(day, species, a)) {
				how = Esito.TROPPI;
			}
		}
		e.discard();
		p.level().playSound(null, p.blockPosition(), ArmiSuoni.FOGLIO, SoundSource.PLAYERS, 0.6f, how.bene() ? 1 : 0.8f);
		if (!how.bene()) {
			InMano.rende(p, pacco(SENZA_NOME, "", 1));
			p.sendSystemMessage(Component.translatable(T + "male." + how.name().toLowerCase(java.util.Locale.ROOT), name).withStyle(ChatFormatting.RED));
			return true;
		}
		Tesserino card = Carte.tesserino(p).per(day);
		if (card.di(day) != null) {
			card = card.prende(day, species);
			Carte.salva(p, card);
			Calendario.Apertura a = Calendario.di(species);
			p.sendOverlayMessage(Component.translatable(T + "segnato", name, card.di(day).capi().get(species), a == null ? 0 : a.giorno()).withStyle(ChatFormatting.GREEN));
		}
		String parcel = incarto(species);
		if (parcel.isEmpty()) {
			p.sendSystemMessage(Component.translatable(T + "non_si_mangia", name).withStyle(ChatFormatting.GRAY));
		} else {
			InMano.rende(p, pacco(parcel, species, 1));
		}
		return true;
	}

	/** How many of those nobody should have are in somebody's pockets. */
	static int senzaNome(ServerPlayer p) {
		int n = 0;
		for (int k = 0; k < p.getInventory().getContainerSize(); k++) {
			ItemStack s = p.getInventory().getItem(k);
			n += BuiltInRegistries.ITEM.getKey(s.getItem()).getPath().equals(SENZA_NOME) ? s.getCount() : 0;
		}
		return n;
	}
}
