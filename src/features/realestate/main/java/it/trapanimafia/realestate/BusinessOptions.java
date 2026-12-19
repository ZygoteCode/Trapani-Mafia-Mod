package it.trapanimafia.realestate;

import it.trapanimafia.dialogue.Dialogue;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.economy.Money;
import it.trapanimafia.economy.shop.ShopCatalog;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.city.CityFeatures.Poi;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;
import java.util.Map;

/** A shopkeeper at work offers to sell the business: the player becomes the owner and earns a daily income. */
final class BusinessOptions implements DialogueOptions.Provider {
	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		Poi shop = shopOf(r);
		if (shop == null || r.activity != Activity.WORK || npc.distanceTo(p) > 8) {
			return;
		}
		if (RealEstateService.registry(p.level().getServer()).get(RealEstateService.shopKey(shop)) == null) {
			out.add(new DialogueOptions.Option("attivita_rileva", Component.translatable("trapani_mafia.business.option.buy",
					Money.format(RealEstateService.businessPrice(shop.kind()))), 40));
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		if (!"attivita_rileva".equals(id)) {
			return null;
		}
		Poi shop = shopOf(r);
		if (shop == null) {
			return null;
		}
		String name = r.work().placeName().isEmpty() ? Component.translatable(r.profession().key()).getString() : r.work().placeName();
		boolean done = RealEstateService.buyBusiness(p, shop, name);
		if (done) {
			r.relation(p.getUUID()).remember("datore_di_lavoro");
			r.relation(p.getUUID()).changeAffinity(10);
		}
		return DialogueOptions.Reply.of(Dialogue.sayWith(npc, r, p, done ? "business_sold" : "business_no", Map.of()).orElse(null));
	}

	/** The shop where this resident works, if it sells something. */
	static Poi shopOf(Resident r) {
		CityRepository.Loaded city = CityRepository.get();
		if (city == null || !r.work().hasPlace() || r.work().poiRef() == 0) {
			return null;
		}
		int[] near = city.index().pois(r.work().x() - 2, r.work().z() - 2, r.work().x() + 2, r.work().z() + 2);
		for (int i : near) {
			Poi poi = city.data().pois().get(i);
			if (poi.osmRef() == r.work().poiRef() && ShopCatalog.sells(poi.kind())) {
				return poi;
			}
		}
		return null;
	}
}
