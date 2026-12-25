package it.trapanimafia.personaggi;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.TrapaniCommands;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.core.TrapaniItems;
import it.trapanimafia.personaggi.capi.Capi;
import it.trapanimafia.personaggi.capi.Capo;
import it.trapanimafia.personaggi.capi.CapoEntity;
import it.trapanimafia.personaggi.capi.Riunione;
import it.trapanimafia.personaggi.fauna.Fauna;
import it.trapanimafia.personaggi.fauna.UccelloEntity;
import it.trapanimafia.personaggi.vita.PanaruEntity;
import it.trapanimafia.personaggi.vita.Vita;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.TrapaniWorld;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.Item;
import net.minecraft.world.phys.Vec3;

import java.util.EnumMap;
import java.util.Map;

/**
 * The characters of the mod made in Blockbench (docs/studi/BLOCCHI_ARREDI_PERSONAGGI.md, section 5): the invented bosses, caricatures ({@link Capo}), the fishmonger who
 * calls out his fish, the birds, and what all the citizens wear, hold and do with their hands. Operators can call them with {@code /trapani personaggio <who>}.
 */
public final class PersonaggiFeature implements ModInitializer {
	/** The bosses, each with the size of theirs; never saved: {@link Capi} brings them and takes them away. */
	private static final Map<Capo, EntityType<CapoEntity>> CAPI = new EnumMap<>(Capo.class);

	static {
		for (Capo who : Capo.values()) {
			CAPI.put(who, register(who.id(), EntityType.Builder.<CapoEntity>of((type, level) -> new CapoEntity(type, level, who), MobCategory.MISC)
					.noLootTable().noSave().sized(who.wide(), who.high()).eyeHeight(who.high() * 0.86f).clientTrackingRange(10)));
		}
	}

	public static EntityType<CapoEntity> capo(Capo who) {
		return CAPI.get(who);
	}

	/** The fishmonger who calls out his fish (P-12), by the counters of the fish market. */
	public static final EntityType<PescivendoloEntity> PESCIVENDOLO = register("pescivendolo",
			EntityType.Builder.<PescivendoloEntity>of(PescivendoloEntity::new, MobCategory.MISC)
					.noLootTable().sized(0.6f, 1.8f).eyeHeight(1.6f).clientTrackingRange(10));

	/** The flamingo of the salt pans and the gull of the port (E-70), looked after by {@link Fauna}: never saved. */
	public static final EntityType<UccelloEntity> FENICOTTERO = register("fenicottero",
			EntityType.Builder.<UccelloEntity>of(UccelloEntity::new, MobCategory.MISC)
					.noLootTable().noSave().sized(0.6f, 1.4f).clientTrackingRange(9).updateInterval(2));
	/** The egret, the spoonbill, the avocet, the stilt (phase 15), on the same terms. */
	private static final java.util.Map<it.trapanimafia.personaggi.fauna.Specie, EntityType<UccelloEntity>> TRAMPOLIERI = new java.util.EnumMap<>(it.trapanimafia.personaggi.fauna.Specie.class);

	static {
		for (it.trapanimafia.personaggi.fauna.Specie kind : it.trapanimafia.personaggi.fauna.Specie.values()) {
			TRAMPOLIERI.put(kind, kind == it.trapanimafia.personaggi.fauna.Specie.FENICOTTERO ? FENICOTTERO : register(kind.id, EntityType.Builder.<UccelloEntity>of(UccelloEntity::new, MobCategory.MISC)
					.noLootTable().noSave().sized(0.35f, 1.6f * kind.scala).clientTrackingRange(8).updateInterval(2)));
		}
	}

	/** The wader of a species. */
	public static EntityType<UccelloEntity> uccello(it.trapanimafia.personaggi.fauna.Specie kind) {
		return TRAMPOLIERI.get(kind);
	}

	public static final EntityType<UccelloEntity> GABBIANO = register("gabbiano",
			EntityType.Builder.<UccelloEntity>of(UccelloEntity::new, MobCategory.MISC)
					.noLootTable().noSave().sized(0.45f, 0.4f).clientTrackingRange(8).updateInterval(2));
	/** The ewes of the flocks and the dog that looks after them (phase 20 [PV-38]), looked after by {@link it.trapanimafia.personaggi.fauna.Greggi}: never saved. */
	public static final EntityType<it.trapanimafia.personaggi.fauna.AnimaleEntity> PECORA = register("pecora",
			EntityType.Builder.<it.trapanimafia.personaggi.fauna.AnimaleEntity>of(it.trapanimafia.personaggi.fauna.AnimaleEntity::new, MobCategory.MISC)
					.noLootTable().noSave().sized(0.8f, 1.0f).clientTrackingRange(9).updateInterval(2));
	/** The cat of the streets (phase 26 [VF-18]). */
	public static final EntityType<it.trapanimafia.personaggi.fauna.AnimaleEntity> GATTO = register("gatto",
			EntityType.Builder.<it.trapanimafia.personaggi.fauna.AnimaleEntity>of(it.trapanimafia.personaggi.fauna.AnimaleEntity::new, MobCategory.MISC)
					.noLootTable().noSave().sized(0.4f, 0.5f).clientTrackingRange(6).updateInterval(2));
	public static final EntityType<it.trapanimafia.personaggi.fauna.AnimaleEntity> CANE_MANNARA = register("cane_mannara",
			EntityType.Builder.<it.trapanimafia.personaggi.fauna.AnimaleEntity>of(it.trapanimafia.personaggi.fauna.AnimaleEntity::new, MobCategory.MISC)
					.noLootTable().noSave().sized(0.7f, 1.1f).clientTrackingRange(9).updateInterval(2));
	/** Those the fire brigade is called for (phase 26 [VF-18, VF-28]): the horse, the dog of the street and the one of the searches, the hedgehog, the grass snake, the gull that cannot fly; the drone of the searches [VF-48], that moves as they do. */
	public static final EntityType<it.trapanimafia.personaggi.fauna.AnimaleEntity> CAVALLO = animale("cavallo", 1.3f, 1.7f), CANE = animale("cane", 0.6f, 0.8f), RICCIO = animale("riccio", 0.35f, 0.3f),
			BISCIA = animale("biscia", 0.6f, 0.15f), GABBIANO_FERITO = animale("gabbiano_ferito", 0.4f, 0.5f), DRONE = animale("drone_vvf", 0.7f, 0.35f),
			/** What the sea takes away with somebody on it [VF-29]. */
			FENICOTTERO_GONFIABILE = animale("fenicottero_gonfiabile", 1.6f, 0.42f), MATERASSINO = animale("materassino", 1.3f, 0.28f), CANOA = animale("canoa", 1.4f, 0.4f);

	private static EntityType<it.trapanimafia.personaggi.fauna.AnimaleEntity> animale(String id, float wide, float high) {
		return register(id, EntityType.Builder.<it.trapanimafia.personaggi.fauna.AnimaleEntity>of(it.trapanimafia.personaggi.fauna.AnimaleEntity::new, MobCategory.MISC).noLootTable().noSave().sized(wide, high).clientTrackingRange(7).updateInterval(2));
	}

	/** The bell of a ewe, the bark of the dog. */
	public static final net.minecraft.sounds.SoundEvent CAMPANACCIO = it.trapanimafia.core.TrapaniSounds.register("campanaccio"), ABBAIO = it.trapanimafia.core.TrapaniSounds.register("abbaio");
	/** The basket that comes down from a balcony (A-28). */
	public static final EntityType<PanaruEntity> PANARU = register("panaru",
			EntityType.Builder.<PanaruEntity>of(PanaruEntity::new, MobCategory.MISC)
					.noLootTable().noSave().sized(0.6f, 0.6f).clientTrackingRange(6).updateInterval(2));
	/** The cry of the gull: a recording of the US National Park Service, in the public domain (NOTICE). */
	public static final SoundEvent VERSO_GABBIANO = Registry.register(BuiltInRegistries.SOUND_EVENT, TrapaniIds.id("gabbiano"),
			SoundEvent.createVariableRangeEvent(TrapaniIds.id("gabbiano")));

	/** The things of the citizens ({@link Accessorio}): Minecraft draws a head item and a held one with their models, so players can have them too. */
	private static final Map<Accessorio, Item> ITEMS = new EnumMap<>(Accessorio.class);
	/** The pea whistle of the officers at the crossings, and of who takes their place (phase 19 [UL-44]). */
	public static final net.minecraft.sounds.SoundEvent FISCHIETTO = it.trapanimafia.core.TrapaniSounds.register("fischietto");

	public static Item item(Accessorio thing) {
		return ITEMS.get(thing);
	}

	private static <T extends net.minecraft.world.entity.Entity> EntityType<T> register(String name, EntityType.Builder<T> builder) {
		ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, TrapaniIds.id(name));
		return Registry.register(BuiltInRegistries.ENTITY_TYPE, key, builder.build(key));
	}

	/** Takes an operator to the embankment before the nearest flock of the day. */
	public static boolean toFlamingos(ServerPlayer p) {
		var city = TrapaniWorld.level(p.level().getServer());
		CityRepository.Loaded data = CityRepository.get();
		double[] at = city == null || data == null ? null : Fauna.lookout(data, CityCalendar.day(city.getOverworldClockTime()), p.getX(), p.getZ());
		return at != null && TrapaniWorld.enter(p, (int) Math.floor(at[0]), (int) Math.floor(at[1]), (float) at[2]);
	}

	@Override
	public void onInitialize() {
		CAPI.values().forEach(type -> FabricDefaultAttributeRegistry.register(type, CapoEntity.attributes()));
		FabricDefaultAttributeRegistry.register(PESCIVENDOLO, PescivendoloEntity.attributes());
		ServerTickEvents.END_SERVER_TICK.register(PescivendoloKeeper::tick);
		ServerTickEvents.END_SERVER_TICK.register(Fauna::tick);
		it.trapanimafia.personaggi.fauna.Greggi.register();
		ServerTickEvents.END_LEVEL_TICK.register(it.trapanimafia.personaggi.fauna.Greggi::tick);
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			Fauna.clear();
			it.trapanimafia.personaggi.fauna.Greggi.clear();
			Capi.clear();
			Vita.clear();
		});
		ServerTickEvents.END_SERVER_TICK.register(Capi::tick);
		Riunione.register();
		it.trapanimafia.personaggi.giornale.Gazzetta.register();
		Vita.register();
		ServerTickEvents.END_SERVER_TICK.register(Vita::tick);
		for (Accessorio thing : Accessorio.values()) {
			Item.Properties one = new Item.Properties().stacksTo(thing == Accessorio.SGOMBRO || thing == Accessorio.GIORNALE ? 16 : thing == Accessorio.SECCHIO_CALCINACCI ? 3 : 1);
			ITEMS.put(thing, TrapaniItems.register(thing.id(), Item::new, thing.worn() ? one.equippable(EquipmentSlot.HEAD) : one));
		}
		ServerTickEvents.END_SERVER_TICK.register(CitizenAccessories::tick);
		TrapaniCommands.contribute((root, context) -> root.then(characters(Commands.literal("personaggio").requires(TrapaniCommands.ADMIN))
				.then(Commands.literal("riunione").executes(c -> {
					ServerPlayer p = c.getSource().getPlayerOrException();
					Vec3 at = p.position().add(p.getLookAngle().multiply(6, 0, 6));
					return inSchool(c.getSource()) || !Capi.meet(p.level(), (int) Math.floor(at.x), (int) Math.floor(at.z), 20 * 60 * 2) ? 0 : 1;
				}))
				.then(Commands.literal("fenicotteri").executes(c -> {
					ServerPlayer p = c.getSource().getPlayerOrException();
					return toFlamingos(p) ? 1 : 0;
				}))
				.then(Commands.literal("pescivendolo").executes(c -> {
					ServerPlayer p = c.getSource().getPlayerOrException();
					return summonPescivendolo(p.level(), p.position().add(p.getLookAngle().multiply(3, 0, 3)), p.getYRot() + 180f) != null ? 1 : 0;
				}))));
	}

	/** A command for each of the bosses: they come three steps before whoever calls them. */
	private static LiteralArgumentBuilder<CommandSourceStack> characters(LiteralArgumentBuilder<CommandSourceStack> root) {
		for (Capo who : Capo.values()) {
			root.then(Commands.literal(who.id()).executes(c -> {
				ServerPlayer p = c.getSource().getPlayerOrException();
				return inSchool(c.getSource()) || Capi.appear(p.level(), who, p.getX() + p.getLookAngle().x * 3, p.getZ() + p.getLookAngle().z * 3, p.getX(), p.getZ(), 20 * 60 * 5) == null ? 0 : 1;
			}));
		}
		return root;
	}

	/** In school mode the bosses do not appear, not even to who calls them. */
	private static boolean inSchool(CommandSourceStack source) {
		if (!Capi.allowed()) {
			source.sendFailure(Component.translatable("trapani_mafia.capo.school"));
		}
		return !Capi.allowed();
	}

	/** The fishmonger at {@code at}, looking towards {@code yaw}; null if he could not be added. */
	public static PescivendoloEntity summonPescivendolo(ServerLevel level, Vec3 at, float yaw) {
		PescivendoloEntity man = PESCIVENDOLO.create(level, EntitySpawnReason.COMMAND);
		if (man == null) {
			return null;
		}
		man.snapTo(at.x, at.y, at.z, yaw, 0f);
		man.setYHeadRot(yaw);
		man.setYBodyRot(yaw);
		return level.addFreshEntity(man) ? man : null;
	}
}
