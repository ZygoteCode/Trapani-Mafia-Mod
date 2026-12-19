// Made with Blockbench MCP headless 1.10.1
// Exported for Minecraft version 1.17 or later with Mojang mappings
// Paste this class into your mod and generate all required imports


public class MotocarroModel<T extends Entity> extends EntityModel<T> {
	// This layer location should be baked with EntityRendererProvider.Context in the entity renderer and passed into this model's constructor
	public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(new ResourceLocation("modid", "motocarromodel"), "main");
	private final ModelPart body;
	private final ModelPart front_wheel;
	private final ModelPart wheel_rl;
	private final ModelPart wheel_rr;
	private final ModelPart cabin;
	private final ModelPart parabrezza;
	private final ModelPart vetri;
	private final ModelPart vetro_davanti;
	private final ModelPart driver;
	private final ModelPart driver_braccio_destro;
	private final ModelPart driver_braccio_sinistro;
	private final ModelPart venditore;
	private final ModelPart venditore_braccio_destro;
	private final ModelPart venditore_braccio_sinistro;
	private final ModelPart load;
	private final ModelPart fila_destra;
	private final ModelPart fila_sinistra;
	private final ModelPart ombrellone;

	public MotocarroModel(ModelPart root) {
		this.body = root.getChild("body");
		this.front_wheel = this.body.getChild("front_wheel");
		this.wheel_rl = this.body.getChild("wheel_rl");
		this.wheel_rr = this.body.getChild("wheel_rr");
		this.cabin = this.body.getChild("cabin");
		this.parabrezza = this.cabin.getChild("parabrezza");
		this.vetri = this.body.getChild("vetri");
		this.vetro_davanti = this.vetri.getChild("vetro_davanti");
		this.driver = this.body.getChild("driver");
		this.driver_braccio_destro = this.driver.getChild("driver_braccio_destro");
		this.driver_braccio_sinistro = this.driver.getChild("driver_braccio_sinistro");
		this.venditore = this.body.getChild("venditore");
		this.venditore_braccio_destro = this.venditore.getChild("venditore_braccio_destro");
		this.venditore_braccio_sinistro = this.venditore.getChild("venditore_braccio_sinistro");
		this.load = this.body.getChild("load");
		this.fila_destra = this.load.getChild("fila_destra");
		this.fila_sinistra = this.load.getChild("fila_sinistra");
		this.ombrellone = this.body.getChild("ombrellone");
	}

	public static LayerDefinition createBodyLayer() {
		MeshDefinition meshdefinition = new MeshDefinition();
		PartDefinition partdefinition = meshdefinition.getRoot();

		PartDefinition body = partdefinition.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0).addBox(-4.0F, -6.0F, -8.0F, 8.0F, 2.0F, 27.0F, new CubeDeformation(0.0F))
		.texOffs(0, 29).addBox(-9.0F, -7.0F, -3.0F, 4.0F, 4.0F, 6.0F, new CubeDeformation(0.0F))
		.texOffs(20, 29).addBox(6.0F, -4.5F, 13.0F, 2.0F, 2.0F, 8.0F, new CubeDeformation(0.0F))
		.texOffs(70, 0).addBox(-11.0F, -9.0F, -5.0F, 22.0F, 1.0F, 25.0F, new CubeDeformation(0.0F))
		.texOffs(0, 39).addBox(-11.0F, -15.0F, -5.0F, 1.0F, 6.0F, 25.0F, new CubeDeformation(0.0F))
		.texOffs(0, 39).mirror().addBox(10.0F, -15.0F, -5.0F, 1.0F, 6.0F, 25.0F, new CubeDeformation(0.0F)).mirror(false)
		.texOffs(40, 29).addBox(-10.0F, -17.0F, -5.0F, 20.0F, 8.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(82, 29).addBox(-10.0F, -15.0F, 19.0F, 20.0F, 6.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(0, 70).addBox(-11.5F, -8.0F, 6.0F, 3.0F, 2.0F, 12.0F, new CubeDeformation(0.0F))
		.texOffs(0, 70).mirror().addBox(8.5F, -8.0F, 6.0F, 3.0F, 2.0F, 12.0F, new CubeDeformation(0.0F)).mirror(false)
		.texOffs(0, 84).addBox(-10.0F, -7.5F, 19.4F, 3.0F, 2.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(0, 84).mirror().addBox(7.0F, -7.5F, 19.4F, 3.0F, 2.0F, 1.0F, new CubeDeformation(0.0F)).mirror(false)
		.texOffs(8, 84).addBox(-3.0F, -8.0F, 19.6F, 6.0F, 3.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 24.0F, 0.0F));

		PartDefinition front_wheel = body.addOrReplaceChild("front_wheel", CubeListBuilder.create().texOffs(0, 87).addBox(-1.5F, -4.0F, -4.0F, 3.0F, 8.0F, 8.0F, new CubeDeformation(0.0F))
		.texOffs(30, 70).addBox(-1.5F, -2.0F, -4.0F, 3.0F, 4.0F, 8.0F, new CubeDeformation(-0.03F))
		.texOffs(52, 70).addBox(-1.5F, -3.0F, -3.0F, 3.0F, 6.0F, 6.0F, new CubeDeformation(-0.03F))
		.texOffs(70, 70).addBox(-1.5F, -4.0F, -2.0F, 3.0F, 8.0F, 4.0F, new CubeDeformation(-0.03F)), PartPose.offset(0.0F, -4.0F, -17.0F));

		PartDefinition wheel_rl = body.addOrReplaceChild("wheel_rl", CubeListBuilder.create().texOffs(22, 87).addBox(-1.5F, -4.0F, -4.0F, 3.0F, 8.0F, 8.0F, new CubeDeformation(0.0F))
		.texOffs(84, 70).addBox(-1.5F, -2.0F, -4.0F, 3.0F, 4.0F, 8.0F, new CubeDeformation(-0.03F))
		.texOffs(106, 70).addBox(-1.5F, -3.0F, -3.0F, 3.0F, 6.0F, 6.0F, new CubeDeformation(-0.03F))
		.texOffs(124, 70).addBox(-1.5F, -4.0F, -2.0F, 3.0F, 8.0F, 4.0F, new CubeDeformation(-0.03F)), PartPose.offset(9.5F, -4.0F, 12.0F));

		PartDefinition wheel_rr = body.addOrReplaceChild("wheel_rr", CubeListBuilder.create().texOffs(44, 87).addBox(-1.5F, -4.0F, -4.0F, 3.0F, 8.0F, 8.0F, new CubeDeformation(0.0F))
		.texOffs(138, 70).addBox(-1.5F, -2.0F, -4.0F, 3.0F, 4.0F, 8.0F, new CubeDeformation(-0.03F))
		.texOffs(160, 70).addBox(-1.5F, -3.0F, -3.0F, 3.0F, 6.0F, 6.0F, new CubeDeformation(-0.03F))
		.texOffs(178, 70).addBox(-1.5F, -4.0F, -2.0F, 3.0F, 8.0F, 4.0F, new CubeDeformation(-0.03F)), PartPose.offset(-9.5F, -4.0F, 12.0F));

		PartDefinition cabin = body.addOrReplaceChild("cabin", CubeListBuilder.create().texOffs(164, 0).addBox(-10.0F, -10.0F, -6.0F, 20.0F, 10.0F, 14.0F, new CubeDeformation(0.0F))
		.texOffs(192, 70).addBox(-8.0F, -9.5F, -9.0F, 16.0F, 9.0F, 3.0F, new CubeDeformation(0.0F))
		.texOffs(124, 29).addBox(-5.0F, -8.0F, -10.0F, 10.0F, 7.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(0, 103).addBox(-8.0F, -8.0F, -10.0F, 3.0F, 3.0F, 1.0F, new CubeDeformation(0.12F))
		.texOffs(20, 84).addBox(-9.0F, -3.5F, -9.6F, 2.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(0, 107).addBox(-13.0F, -16.0F, -6.5F, 2.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(26, 84).addBox(-11.0F, -14.0F, -6.5F, 1.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(8, 103).addBox(5.0F, -8.0F, -10.0F, 3.0F, 3.0F, 1.0F, new CubeDeformation(0.12F))
		.texOffs(30, 84).addBox(7.0F, -3.5F, -9.6F, 2.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(6, 107).addBox(11.0F, -16.0F, -6.5F, 2.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(36, 84).addBox(10.0F, -14.0F, -6.5F, 1.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(66, 87).addBox(-3.0F, -4.0F, -9.5F, 6.0F, 4.0F, 10.0F, new CubeDeformation(0.0F))
		.texOffs(52, 39).addBox(-10.0F, -21.0F, -6.0F, 1.0F, 11.0F, 14.0F, new CubeDeformation(0.0F))
		.texOffs(52, 39).mirror().addBox(9.0F, -21.0F, -6.0F, 1.0F, 11.0F, 14.0F, new CubeDeformation(0.0F)).mirror(false)
		.texOffs(140, 87).addBox(-9.0F, -21.0F, 7.0F, 18.0F, 11.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(178, 87).addBox(-10.0F, -22.0F, -5.5F, 20.0F, 1.0F, 14.0F, new CubeDeformation(0.0F))
		.texOffs(0, 118).addBox(-9.0F, -23.0F, -4.5F, 18.0F, 1.0F, 12.0F, new CubeDeformation(0.0F))
		.texOffs(16, 103).addBox(-9.0F, -11.0F, -6.0F, 18.0F, 2.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(20, 112).addBox(-0.5F, -13.0F, -3.6F, 1.0F, 5.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(58, 84).addBox(-6.0F, -13.6F, -3.4F, 12.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(178, 29).addBox(-8.0F, -15.2F, 4.8F, 16.0F, 6.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, -4.0F, -14.0F));

		PartDefinition parabrezza = cabin.addOrReplaceChild("parabrezza", CubeListBuilder.create().texOffs(98, 87).addBox(-10.0F, -11.0F, -0.5F, 20.0F, 11.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(40, 84).addBox(-3.0F, -2.0F, -0.9F, 9.0F, 1.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -10.0F, -6.0F, -0.1222F, 0.0F, 0.0F));

		PartDefinition vetri = body.addOrReplaceChild("vetri", CubeListBuilder.create().texOffs(82, 39).addBox(-9.5F, -21.0F, -6.0F, 0.0F, 11.0F, 14.0F, new CubeDeformation(0.0F))
		.texOffs(82, 39).mirror().addBox(9.5F, -21.0F, -6.0F, 0.0F, 11.0F, 14.0F, new CubeDeformation(0.0F)).mirror(false)
		.texOffs(0, 112).addBox(-5.0F, -19.0F, 7.5F, 10.0F, 6.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, -4.0F, -14.0F));

		PartDefinition vetro_davanti = vetri.addOrReplaceChild("vetro_davanti", CubeListBuilder.create().texOffs(146, 29).addBox(-8.0F, -10.0F, 0.0F, 16.0F, 9.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -10.0F, -6.0F, -0.1222F, 0.0F, 0.0F));

		PartDefinition driver = body.addOrReplaceChild("driver", CubeListBuilder.create().texOffs(230, 70).addBox(-4.0F, -9.0F, -2.0F, 8.0F, 9.0F, 4.0F, new CubeDeformation(0.0F))
		.texOffs(0, 131).addBox(-4.0F, -17.0F, -4.0F, 8.0F, 8.0F, 8.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, -7.0F, -11.0F));

		PartDefinition driver_braccio_destro = driver.addOrReplaceChild("driver_braccio_destro", CubeListBuilder.create().texOffs(60, 118).addBox(-1.5F, -0.5F, -1.5F, 3.0F, 9.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-5.0F, -8.0F, 0.0F, -1.0821F, 0.0F, 0.1222F));

		PartDefinition driver_braccio_sinistro = driver.addOrReplaceChild("driver_braccio_sinistro", CubeListBuilder.create().texOffs(72, 118).addBox(-1.5F, -0.5F, -1.5F, 3.0F, 9.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(5.0F, -8.0F, 0.0F, -1.0821F, 0.0F, -0.1222F));

		PartDefinition venditore = body.addOrReplaceChild("venditore", CubeListBuilder.create().texOffs(84, 118).addBox(-4.0F, -9.0F, -2.0F, 8.0F, 9.0F, 4.0F, new CubeDeformation(0.0F))
		.texOffs(32, 131).addBox(-4.0F, -17.0F, -4.0F, 8.0F, 8.0F, 8.0F, new CubeDeformation(0.0F))
		.texOffs(108, 118).addBox(-4.0F, -18.0F, -4.0F, 8.0F, 4.0F, 8.0F, new CubeDeformation(0.45F))
		.texOffs(56, 103).addBox(-4.0F, -15.0F, -7.0F, 8.0F, 1.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, -7.0F, -11.0F));

		PartDefinition venditore_braccio_destro = venditore.addOrReplaceChild("venditore_braccio_destro", CubeListBuilder.create().texOffs(140, 118).addBox(-1.5F, -0.5F, -1.5F, 3.0F, 9.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-5.0F, -8.0F, 0.0F, -1.0821F, 0.0F, 0.1222F));

		PartDefinition venditore_braccio_sinistro = venditore.addOrReplaceChild("venditore_braccio_sinistro", CubeListBuilder.create().texOffs(152, 118).addBox(-1.5F, -0.5F, -1.5F, 3.0F, 9.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(5.0F, -8.0F, 0.0F, -1.0821F, 0.0F, -0.1222F));

		PartDefinition load = body.addOrReplaceChild("load", CubeListBuilder.create().texOffs(110, 39).addBox(-9.0F, -6.0F, -3.0F, 18.0F, 6.0F, 21.0F, new CubeDeformation(0.0F))
		.texOffs(0, 157).addBox(-11.8F, -6.5F, -5.0F, 1.0F, 7.0F, 25.0F, new CubeDeformation(0.0F))
		.texOffs(52, 157).addBox(10.8F, -6.5F, -5.0F, 1.0F, 7.0F, 25.0F, new CubeDeformation(0.0F))
		.texOffs(160, 147).addBox(-3.0F, -9.0F, 14.5F, 6.0F, 3.0F, 4.0F, new CubeDeformation(0.0F))
		.texOffs(194, 112).addBox(-4.0F, -10.4F, 13.8F, 8.0F, 1.0F, 5.0F, new CubeDeformation(0.0F))
		.texOffs(144, 103).addBox(-1.0F, -20.0F, -14.0F, 2.0F, 2.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(180, 147).addBox(-1.5F, -22.0F, -14.0F, 3.0F, 3.0F, 4.0F, new CubeDeformation(0.0F))
		.texOffs(194, 147).addBox(-2.5F, -23.0F, -16.0F, 5.0F, 5.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(208, 147).addBox(-3.5F, -24.0F, -18.0F, 7.0F, 7.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, -9.0F, 0.0F));

		PartDefinition fila_destra = load.addOrReplaceChild("fila_destra", CubeListBuilder.create().texOffs(212, 29).addBox(-9.0F, -3.0F, -3.5F, 9.0F, 3.0F, 7.0F, new CubeDeformation(0.0F))
		.texOffs(24, 112).addBox(-8.0F, -2.4F, -2.5F, 7.0F, 1.0F, 5.0F, new CubeDeformation(0.0F))
		.texOffs(78, 103).addBox(-3.4F, -4.2F, -2.0F, 2.0F, 2.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(86, 103).addBox(-6.2F, -4.2F, -0.1F, 2.0F, 2.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(94, 103).addBox(-8.2F, -4.2F, -2.3F, 2.0F, 2.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(164, 118).addBox(-4.1F, -8.6F, -3.6F, 0.0F, 6.0F, 7.0F, new CubeDeformation(0.0F))
		.texOffs(178, 118).addBox(-9.0F, -3.0F, 3.5F, 9.0F, 3.0F, 7.0F, new CubeDeformation(0.0F))
		.texOffs(48, 112).addBox(-8.0F, -2.4F, 4.5F, 7.0F, 1.0F, 5.0F, new CubeDeformation(0.0F))
		.texOffs(102, 103).addBox(-5.0F, -4.2F, 5.5F, 3.0F, 2.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(112, 103).addBox(-7.0F, -4.2F, 7.1F, 2.0F, 2.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(210, 118).addBox(-4.1F, -8.6F, 3.4F, 0.0F, 6.0F, 7.0F, new CubeDeformation(0.0F))
		.texOffs(224, 118).addBox(-9.0F, -3.0F, 10.5F, 9.0F, 3.0F, 7.0F, new CubeDeformation(0.0F))
		.texOffs(72, 112).addBox(-8.0F, -2.4F, 11.5F, 7.0F, 1.0F, 5.0F, new CubeDeformation(0.0F))
		.texOffs(120, 103).addBox(-3.4F, -4.2F, 13.9F, 2.0F, 2.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(128, 103).addBox(-5.8F, -4.2F, 11.9F, 2.0F, 2.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(136, 103).addBox(-8.0F, -4.2F, 13.5F, 2.0F, 2.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(64, 131).addBox(-4.1F, -8.6F, 10.4F, 0.0F, 6.0F, 7.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-0.5F, -6.0F, 0.0F, 0.0F, 0.0F, -0.2269F));

		PartDefinition fila_sinistra = load.addOrReplaceChild("fila_sinistra", CubeListBuilder.create().texOffs(0, 147).addBox(0.0F, -3.0F, -3.5F, 9.0F, 3.0F, 7.0F, new CubeDeformation(0.0F))
		.texOffs(96, 112).addBox(1.0F, -2.4F, -2.5F, 7.0F, 1.0F, 5.0F, new CubeDeformation(0.0F))
		.texOffs(32, 147).addBox(4.6F, -4.2F, -2.1F, 3.0F, 2.0F, 5.0F, new CubeDeformation(0.0F))
		.texOffs(120, 112).addBox(2.0F, -4.2F, -2.5F, 2.0F, 2.0F, 4.0F, new CubeDeformation(0.0F))
		.texOffs(78, 131).addBox(4.1F, -8.6F, -3.6F, 0.0F, 6.0F, 7.0F, new CubeDeformation(0.0F))
		.texOffs(48, 147).addBox(0.0F, -3.0F, 3.5F, 9.0F, 3.0F, 7.0F, new CubeDeformation(0.0F))
		.texOffs(132, 112).addBox(1.0F, -2.4F, 4.5F, 7.0F, 1.0F, 5.0F, new CubeDeformation(0.0F))
		.texOffs(80, 147).addBox(4.0F, -5.2F, 4.5F, 4.0F, 3.0F, 5.0F, new CubeDeformation(0.0F))
		.texOffs(98, 147).addBox(1.0F, -5.2F, 4.9F, 3.0F, 3.0F, 5.0F, new CubeDeformation(0.0F))
		.texOffs(92, 131).addBox(4.1F, -8.6F, 3.4F, 0.0F, 6.0F, 7.0F, new CubeDeformation(0.0F))
		.texOffs(114, 147).addBox(0.0F, -3.0F, 10.5F, 9.0F, 3.0F, 7.0F, new CubeDeformation(0.0F))
		.texOffs(156, 112).addBox(1.0F, -2.4F, 11.5F, 7.0F, 1.0F, 5.0F, new CubeDeformation(0.0F))
		.texOffs(180, 112).addBox(5.8F, -3.2F, 11.9F, 2.0F, 1.0F, 5.0F, new CubeDeformation(0.0F))
		.texOffs(146, 147).addBox(2.6F, -4.2F, 11.5F, 2.0F, 2.0F, 5.0F, new CubeDeformation(0.0F))
		.texOffs(106, 131).addBox(4.1F, -8.6F, 10.4F, 0.0F, 6.0F, 7.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.5F, -6.0F, 0.0F, 0.0F, 0.0F, 0.2269F));

		PartDefinition ombrellone = body.addOrReplaceChild("ombrellone", CubeListBuilder.create().texOffs(232, 0).addBox(-0.5F, -28.0F, 0.0F, 1.0F, 28.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(104, 157).addBox(-12.0F, -28.0F, -11.5F, 24.0F, 2.0F, 24.0F, new CubeDeformation(0.0F))
		.texOffs(0, 189).addBox(-8.0F, -30.0F, -7.5F, 16.0F, 2.0F, 16.0F, new CubeDeformation(0.0F))
		.texOffs(0, 207).addBox(-4.0F, -31.0F, -3.5F, 8.0F, 1.0F, 8.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, -9.0F, 17.0F));

		return LayerDefinition.create(meshdefinition, 256, 256);
	}

	@Override
	public void setupAnim(Entity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {

	}

	@Override
	public void renderToBuffer(PoseStack poseStack, VertexConsumer vertexConsumer, int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {
		body.render(poseStack, vertexConsumer, packedLight, packedOverlay, red, green, blue, alpha);
	}
}