package it.trapanimafia.economy.shop;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.provincia.Tempo;
import it.trapanimafia.economy.shop.Vestiti.Stile;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import it.trapanimafia.world.live.Lavagnette;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The clothes and the sales (phase 22). */
class VestitiTest {
	@Test
	void everyGarmentIsSoldAndHasItsPictures() {
		Path assets = Path.of("src/features/economy/main/resources/assets/trapani_mafia");
		for (var e : Vestiti.CAPI.entrySet()) {
			String name = e.getKey(), layer = e.getValue().dove() == net.minecraft.world.entity.EquipmentSlot.LEGS ? "humanoid_leggings" : "humanoid";
			for (String file : List.of("textures/entity/equipment/" + layer + "/" + name + ".png", "equipment/" + name + ".json", "textures/item/" + name + ".png", "items/" + name + ".json", "models/item/" + name + ".json")) {
				assertTrue(Files.exists(assets.resolve(file)), file);
			}
			PoiKind shop = e.getValue().dove() == net.minecraft.world.entity.EquipmentSlot.FEET ? PoiKind.SHOES : PoiKind.CLOTHES;
			assertTrue(ShopCatalog.offers(shop).stream().anyMatch(o -> o.itemId().equals("trapani_mafia:" + name) && o.priceCents() == e.getValue().cents()), name);
		}
	}

	@Test
	void theSales() {
		int days = 0;
		for (long d = 28; d < 56; d++) {
			int off = Lavagnette.sconto(77, d);
			assertEquals(Lavagnette.saldi(d), off > 0);
			assertTrue(off <= 50);
			days += off > 0 ? 1 : 0;
			if (Lavagnette.saldi(d) && Lavagnette.saldi(d + 1)) {
				assertTrue(Lavagnette.sconto(77, d + 1) >= off, "more as they go on");
			}
		}
		assertTrue(days >= 5 && days <= 12, days + " days of sales in a year of 28");
	}

	@Test
	void whatSuitsTheDay() {
		long sunday = 28;
		while (CityCalendar.weekday(sunday) != 6 || Tempo.mese(sunday) > 5) {
			sunday++;
		}
		double dry = 11;
		if (it.trapanimafia.core.provincia.Allerte.piove(sunday, dry) == 0) {
			assertEquals(1, Vestiti.giudizio(List.of(Stile.FESTA, Stile.FESTA, Stile.COMUNE), sunday, dry));
			assertEquals(-1, Vestiti.giudizio(List.of(Stile.MARE, Stile.MARE), sunday, dry), "not in church");
		}
		assertEquals(0, Vestiti.giudizio(List.of(), sunday, dry));
	}
}
