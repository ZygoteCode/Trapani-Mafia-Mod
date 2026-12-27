package it.trapanimafia.food;

import it.trapanimafia.core.TrapaniItems;
import net.fabricmc.api.ModInitializer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.Consumables;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.consume_effects.ApplyStatusEffectsConsumeEffect;

import java.util.List;

/**
 * Food of Trapani: street food, pastries and dishes sold by bars, bakeries and restaurants of the city.
 */
public final class FoodFeature implements ModInitializer {
	public static Item ARANCINA, PANE_CUNZATO, CANNOLO, CASSATELLA, GRANITA_MANDORLA, GRANITA_LIMONE, BUSIATE_PESTO,
			BRIOCHE, CORNETTO, SCURSUNERA, PUPO_ZUCCHERO, FRUTTA_MARTORANA, BUCCELLATO,
			CUSCUS_PESCE, RIANATA, CUOPPU_PANELLE, CALDO_FREDDO, CAFFE, CALIA_SIMENZA, OLIVE_CONDITE, PECORINO, TORRONE, FICODINDIA, AGLIO_NUBIA, SALE_TRAPANI, SEMOLA, BUSIATE, POMODORI, MANDORLE, RICOTTA, CAFFE_MACINATO, CUSCUSU_CRUDO, BASILICO, MUDDICA, PASTA_MUDDICA,
			OLIO_NUOVO, MELONE_GIALLO, CAPPERI, ARANCE, MOSTARDA, MORTAIO_MARMO;

	@Override
	public void onInitialize() {
		// what one eats walking (phase 16 [NC-51]): eaten in a moment, no stop
		ARANCINA = walking("arancina", 8, 0.7f, 64);
		PANE_CUNZATO = walking("pane_cunzato", 10, 0.8f, 16);
		CANNOLO = walking("cannolo", 5, 0.5f, 16);
		CASSATELLA = food("cassatella", 4, 0.4f, 16, null);
		RIANATA = food("rianata", 7, 0.6f, 16, null);
		BUSIATE_PESTO = food("busiate_pesto", 12, 0.9f, 1, Items.BOWL);
		// the dish of the table: who eats it near the others shares it (CuscusuItem)
		CUSCUS_PESCE = TrapaniItems.register("cuscus_pesce", CuscusuItem::new, new Item.Properties().stacksTo(1).usingConvertsTo(Items.BOWL)
				.food(new FoodProperties.Builder().nutrition(14).saturationModifier(1.0f).build())
				.component(DataComponents.LORE, new ItemLore(List.of(Component.translatable("item.trapani_mafia.cuscus_pesce.lore")))));
		// the cuoppo of panelle, six fritters eaten walking, filled again while one is in town; the caldo freddo of the ice-cream shops in summer
		CUOPPU_PANELLE = TrapaniItems.register("cuoppu_panelle", CuoppuItem::new, new Item.Properties().stacksTo(1).durability(CuoppuItem.PORTIONS)
				.component(DataComponents.LORE, new ItemLore(List.of(Component.translatable("item.trapani_mafia.cuoppu_panelle.lore")))));
		CALDO_FREDDO = food("caldo_freddo", 6, 0.6f, 16, null);
		GRANITA_MANDORLA = drink("granita_mandorla", 3, 0.3f, List.of(new MobEffectInstance(MobEffects.SPEED, 20 * 30, 0)));
		drink("granita_gelsi", 3, 0.3f, List.of(new MobEffectInstance(MobEffects.SPEED, 20 * 30, 0))); // the mulberries of May (phase 32 [AD-85])
		GRANITA_LIMONE = drink("granita_limone", 3, 0.3f, List.of(new MobEffectInstance(MobEffects.SPEED, 20 * 30, 0)));
		CAFFE = drink("caffe", 1, 0.1f, List.of(new MobEffectInstance(MobEffects.SPEED, 20 * 90, 0),
				new MobEffectInstance(MobEffects.HASTE, 20 * 60, 0)));
		// what one buys at the stalls of the market and of the feasts
		CALIA_SIMENZA = food("calia_simenza", 4, 0.4f, 64, null);
		OLIVE_CONDITE = food("olive_condite", 4, 0.5f, 16, null);
		PECORINO = food("pecorino", 7, 0.8f, 16, null);
		TORRONE = food("torrone", 5, 0.6f, 16, null);
		FICODINDIA = food("ficodindia", 3, 0.3f, 64, null);
		AGLIO_NUBIA = ware("aglio_nubia", 16);
		SALE_TRAPANI = ware("sale_trapani", 64);
		// what each town of the province is known for (phase 20 [PV-19, PV-24])
		OLIO_NUOVO = ware("olio_nuovo", 16);
		MELONE_GIALLO = food("melone_giallo", 6, 0.4f, 16, null);
		CAPPERI = ware("capperi", 16);
		ARANCE = food("arance", 3, 0.4f, 64, null);
		MOSTARDA = food("mostarda", 5, 0.5f, 16, null);
		MORTAIO_MARMO = ware("mortaio_marmo", 1);
		ware("marca_da_bollo", 16); // for the counters of the town halls (phase 20 [PV-31])
		// what goes on the stove of who cooks at home
		SEMOLA = ware("semola", 64);
		BUSIATE = ware("busiate", 64);
		MANDORLE = food("mandorle", 2, 0.4f, 64, null);
		POMODORI = food("pomodori", 2, 0.3f, 64, null);
		RICOTTA = food("ricotta", 4, 0.5f, 16, null);
		CAFFE_MACINATO = ware("caffe_macinato", 16);
		CUSCUSU_CRUDO = ware("cuscusu_crudo", 16);
		BASILICO = ware("basilico", 64);
		// what comes from the garden (phase 25)
		ware("melanzane", 64);
		ware("zucchine", 64);
		ware("carciofi", 64);
		food("fave", 2, 0.3f, 64, null);
		food("lattuga", 2, 0.2f, 64, null);
		ware("salsa_pomodoro", 16);
		ware("strattu", 16);
		food("pomodori_secchi", 3, 0.6f, 64, null);
		food("melanzane_sottolio", 5, 0.8f, 16, null);
		// the chain of the bread (phase 16): yesterday's bread, toasted, and the pasta it dresses
		MUDDICA = ware("muddica", 64);
		PASTA_MUDDICA = food("pasta_muddica", 11, 0.8f, 1, Items.BOWL);
		// the bar of the seasons and the sweets of the calendar (phase 11)
		BRIOCHE = food("brioche", 5, 0.5f, 16, null);
		CORNETTO = food("cornetto", 4, 0.4f, 16, null);
		SCURSUNERA = drink("scursunera", 3, 0.3f, List.of(new MobEffectInstance(MobEffects.SPEED, 20 * 45, 0), new MobEffectInstance(MobEffects.REGENERATION, 20 * 6, 0)));
		PUPO_ZUCCHERO = food("pupo_zucchero", 3, 0.3f, 16, null);
		FRUTTA_MARTORANA = food("frutta_martorana", 4, 0.4f, 16, null);
		BUCCELLATO = food("buccellato", 7, 0.7f, 8, null);
		// what everybody brings to the supper of the last night of the year (phase 31 [CB-15])
		food("lenticchie", 9, 0.8f, 1, Items.BOWL);
		food("sfincione", 8, 0.7f, 16, null);
		food("cassata", 8, 0.8f, 8, null);
		food("involtini", 8, 0.8f, 16, null);
		food("carbone_dolce", 2, 0.2f, 16, null); // for those the Befana has heard about [CB-39]
		TrapaniItems.setIcon(ARANCINA);
	}

	/** What goes into the kitchen and is not eaten as it is. */
	private static Item ware(String name, int stack) {
		return TrapaniItems.register(name, Item::new, new Item.Properties().stacksTo(stack)
				.component(DataComponents.LORE, new ItemLore(List.of(Component.translatable("item.trapani_mafia." + name + ".lore")))));
	}

	private static Item food(String name, int nutrition, float saturation, int stack, Item container) {
		Item.Properties props = new Item.Properties().stacksTo(stack)
				.food(new FoodProperties.Builder().nutrition(nutrition).saturationModifier(saturation).build())
				.component(DataComponents.LORE, new ItemLore(List.of(Component.translatable("item.trapani_mafia." + name + ".lore"))));
		if (container != null) {
			props.usingConvertsTo(container);
		}
		return TrapaniItems.register(name, Item::new, props);
	}

	/** Food eaten walking: it takes a moment, not the long stop of a meal. */
	private static Item walking(String name, int nutrition, float saturation, int stack) {
		Item.Properties props = new Item.Properties().stacksTo(stack)
				.food(new FoodProperties.Builder().nutrition(nutrition).saturationModifier(saturation).build(), Consumables.defaultFood().consumeSeconds(0.6f).build())
				.component(DataComponents.LORE, new ItemLore(List.of(Component.translatable("item.trapani_mafia." + name + ".lore"))));
		return TrapaniItems.register(name, Item::new, props);
	}

	private static Item drink(String name, int nutrition, float saturation, List<MobEffectInstance> effects) {
		Item.Properties props = new Item.Properties().stacksTo(16).usingConvertsTo(Items.GLASS_BOTTLE)
				.food(new FoodProperties.Builder().nutrition(nutrition).saturationModifier(saturation).alwaysEdible().build(),
						Consumables.defaultDrink().consumeSeconds(1.0f).onConsume(new ApplyStatusEffectsConsumeEffect(effects)).build())
				.component(DataComponents.LORE, new ItemLore(List.of(Component.translatable("item.trapani_mafia." + name + ".lore"))));
		return TrapaniItems.register(name, Item::new, props);
	}
}
