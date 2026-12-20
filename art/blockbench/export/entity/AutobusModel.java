// Made with Blockbench MCP headless 1.10.1
// Exported for Minecraft version 1.17 or later with Mojang mappings
// Paste this class into your mod and generate all required imports


public class AutobusModel<T extends Entity> extends EntityModel<T> {
	// This layer location should be baked with EntityRendererProvider.Context in the entity renderer and passed into this model's constructor
	public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(new ResourceLocation("modid", "autobusmodel"), "main");
	private final ModelPart body;
	private final ModelPart hull;
	private final ModelPart volante;
	private final ModelPart vetri;
	private final ModelPart wheel_fl;
	private final ModelPart wheel_fr;
	private final ModelPart wheel_rl;
	private final ModelPart wheel_rr;
	private final ModelPart driver;
	private final ModelPart driver_braccio_destro;
	private final ModelPart driver_braccio_sinistro;

	public AutobusModel(ModelPart root) {
		this.body = root.getChild("body");
		this.hull = this.body.getChild("hull");
		this.volante = this.hull.getChild("volante");
		this.vetri = this.body.getChild("vetri");
		this.wheel_fl = this.body.getChild("wheel_fl");
		this.wheel_fr = this.body.getChild("wheel_fr");
		this.wheel_rl = this.body.getChild("wheel_rl");
		this.wheel_rr = this.body.getChild("wheel_rr");
		this.driver = this.body.getChild("driver");
		this.driver_braccio_destro = this.driver.getChild("driver_braccio_destro");
		this.driver_braccio_sinistro = this.driver.getChild("driver_braccio_sinistro");
	}

	public static LayerDefinition createBodyLayer() {
		MeshDefinition meshdefinition = new MeshDefinition();
		PartDefinition partdefinition = meshdefinition.getRoot();

		PartDefinition body = partdefinition.addOrReplaceChild("body", CubeListBuilder.create(), PartPose.offset(0.0F, 24.0F, 0.0F));

		PartDefinition hull = body.addOrReplaceChild("hull", CubeListBuilder.create().texOffs(0, 42).addBox(-20.0F, -38.0F, -72.0F, 1.0F, 38.0F, 48.0F, new CubeDeformation(0.0F))
		.texOffs(194, 42).addBox(19.0F, -38.0F, -72.0F, 1.0F, 38.0F, 48.0F, new CubeDeformation(0.0F))
		.texOffs(0, 128).addBox(-19.0F, -40.0F, -72.0F, 38.0F, 2.0F, 48.0F, new CubeDeformation(0.0F))
		.texOffs(172, 128).addBox(-19.0F, -3.0F, -72.0F, 38.0F, 1.0F, 48.0F, new CubeDeformation(0.0F))
		.texOffs(388, 42).addBox(-20.0F, -38.0F, -24.0F, 1.0F, 38.0F, 48.0F, new CubeDeformation(0.0F))
		.texOffs(96, 178).addBox(19.0F, -38.0F, -24.0F, 1.0F, 38.0F, 48.0F, new CubeDeformation(0.0F))
		.texOffs(0, 128).addBox(-19.0F, -40.0F, -24.0F, 38.0F, 2.0F, 48.0F, new CubeDeformation(0.0F))
		.texOffs(172, 128).addBox(-19.0F, -3.0F, -24.0F, 38.0F, 1.0F, 48.0F, new CubeDeformation(0.0F))
		.texOffs(290, 178).addBox(-20.0F, -38.0F, 24.0F, 1.0F, 38.0F, 48.0F, new CubeDeformation(0.0F))
		.texOffs(0, 264).addBox(19.0F, -38.0F, 24.0F, 1.0F, 38.0F, 48.0F, new CubeDeformation(0.0F))
		.texOffs(0, 128).addBox(-19.0F, -40.0F, 24.0F, 38.0F, 2.0F, 48.0F, new CubeDeformation(0.0F))
		.texOffs(172, 128).addBox(-19.0F, -3.0F, 24.0F, 38.0F, 1.0F, 48.0F, new CubeDeformation(0.0F))
		.texOffs(344, 128).addBox(-11.0F, -43.0F, -14.0F, 22.0F, 3.0F, 34.0F, new CubeDeformation(0.0F))
		.texOffs(0, 350).addBox(-20.0F, -38.0F, -73.0F, 40.0F, 38.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(0, 408).addBox(1.0F, -15.0F, -73.3F, 14.0F, 1.0F, 0.0F, new CubeDeformation(0.0F))
		.texOffs(28, 408).addBox(-16.0F, -15.0F, -73.3F, 14.0F, 1.0F, 0.0F, new CubeDeformation(0.0F))
		.texOffs(0, 409).addBox(-20.0F, -3.0F, -74.0F, 40.0F, 3.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(82, 409).addBox(-5.0F, -3.0F, -74.2F, 10.0F, 2.0F, 0.0F, new CubeDeformation(0.0F))
		.texOffs(82, 350).addBox(-20.0F, -38.0F, 72.0F, 40.0F, 38.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(102, 409).addBox(-5.0F, -4.0F, 73.2F, 10.0F, 2.0F, 0.0F, new CubeDeformation(0.0F))
		.texOffs(0, 413).addBox(-23.5F, -30.0F, -74.5F, 3.0F, 8.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(122, 409).addBox(-21.5F, -31.0F, -74.5F, 2.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(8, 413).addBox(20.5F, -30.0F, -74.5F, 3.0F, 8.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(128, 409).addBox(19.5F, -31.0F, -74.5F, 2.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(112, 24).addBox(-18.0F, -8.0F, -42.4F, 14.0F, 5.0F, 8.0F, new CubeDeformation(0.0F))
		.texOffs(156, 24).addBox(-18.0F, -19.0F, -35.4F, 14.0F, 11.0F, 1.0F, new CubeDeformation(0.3F))
		.texOffs(134, 409).addBox(-16.0F, -20.0F, -35.4F, 10.0F, 1.0F, 1.0F, new CubeDeformation(-0.2F))
		.texOffs(112, 24).addBox(4.0F, -8.0F, -42.4F, 14.0F, 5.0F, 8.0F, new CubeDeformation(0.0F))
		.texOffs(156, 24).addBox(4.0F, -19.0F, -35.4F, 14.0F, 11.0F, 1.0F, new CubeDeformation(0.3F))
		.texOffs(134, 409).addBox(6.0F, -20.0F, -35.4F, 10.0F, 1.0F, 1.0F, new CubeDeformation(-0.2F))
		.texOffs(112, 24).addBox(-18.0F, -8.0F, -13.6F, 14.0F, 5.0F, 8.0F, new CubeDeformation(0.0F))
		.texOffs(156, 24).addBox(-18.0F, -19.0F, -6.6F, 14.0F, 11.0F, 1.0F, new CubeDeformation(0.3F))
		.texOffs(134, 409).addBox(-16.0F, -20.0F, -6.6F, 10.0F, 1.0F, 1.0F, new CubeDeformation(-0.2F))
		.texOffs(112, 24).addBox(4.0F, -8.0F, -13.6F, 14.0F, 5.0F, 8.0F, new CubeDeformation(0.0F))
		.texOffs(156, 24).addBox(4.0F, -19.0F, -6.6F, 14.0F, 11.0F, 1.0F, new CubeDeformation(0.3F))
		.texOffs(134, 409).addBox(6.0F, -20.0F, -6.6F, 10.0F, 1.0F, 1.0F, new CubeDeformation(-0.2F))
		.texOffs(112, 24).addBox(-18.0F, -8.0F, 15.2F, 14.0F, 5.0F, 8.0F, new CubeDeformation(0.0F))
		.texOffs(156, 24).addBox(-18.0F, -19.0F, 22.2F, 14.0F, 11.0F, 1.0F, new CubeDeformation(0.3F))
		.texOffs(134, 409).addBox(-16.0F, -20.0F, 22.2F, 10.0F, 1.0F, 1.0F, new CubeDeformation(-0.2F))
		.texOffs(112, 24).addBox(4.0F, -8.0F, 15.2F, 14.0F, 5.0F, 8.0F, new CubeDeformation(0.0F))
		.texOffs(156, 24).addBox(4.0F, -19.0F, 22.2F, 14.0F, 11.0F, 1.0F, new CubeDeformation(0.3F))
		.texOffs(134, 409).addBox(6.0F, -20.0F, 22.2F, 10.0F, 1.0F, 1.0F, new CubeDeformation(-0.2F))
		.texOffs(112, 24).addBox(-18.0F, -8.0F, 44.0F, 14.0F, 5.0F, 8.0F, new CubeDeformation(0.0F))
		.texOffs(156, 24).addBox(-18.0F, -19.0F, 51.0F, 14.0F, 11.0F, 1.0F, new CubeDeformation(0.3F))
		.texOffs(134, 409).addBox(-16.0F, -20.0F, 51.0F, 10.0F, 1.0F, 1.0F, new CubeDeformation(-0.2F))
		.texOffs(112, 24).addBox(4.0F, -8.0F, 44.0F, 14.0F, 5.0F, 8.0F, new CubeDeformation(0.0F))
		.texOffs(156, 24).addBox(4.0F, -19.0F, 51.0F, 14.0F, 11.0F, 1.0F, new CubeDeformation(0.3F))
		.texOffs(134, 409).addBox(6.0F, -20.0F, 51.0F, 10.0F, 1.0F, 1.0F, new CubeDeformation(-0.2F))
		.texOffs(456, 128).addBox(-4.5F, -38.0F, -46.0F, 1.0F, 35.0F, 1.0F, new CubeDeformation(-0.1F))
		.texOffs(456, 128).addBox(3.5F, -38.0F, -46.0F, 1.0F, 35.0F, 1.0F, new CubeDeformation(-0.1F))
		.texOffs(456, 128).addBox(-4.5F, -38.0F, -14.0F, 1.0F, 35.0F, 1.0F, new CubeDeformation(-0.1F))
		.texOffs(456, 128).addBox(-4.5F, -38.0F, 14.0F, 1.0F, 35.0F, 1.0F, new CubeDeformation(-0.1F))
		.texOffs(456, 128).addBox(3.5F, -38.0F, 34.0F, 1.0F, 35.0F, 1.0F, new CubeDeformation(-0.1F))
		.texOffs(456, 128).addBox(-4.5F, -38.0F, 34.0F, 1.0F, 35.0F, 1.0F, new CubeDeformation(-0.1F))
		.texOffs(0, 422).addBox(-4.5F, -36.5F, -50.0F, 1.0F, 1.0F, 24.0F, new CubeDeformation(-0.15F))
		.texOffs(0, 422).addBox(-4.5F, -36.5F, -26.0F, 1.0F, 1.0F, 24.0F, new CubeDeformation(-0.15F))
		.texOffs(0, 422).addBox(-4.5F, -36.5F, -2.0F, 1.0F, 1.0F, 24.0F, new CubeDeformation(-0.15F))
		.texOffs(0, 422).addBox(-4.5F, -36.5F, 22.0F, 1.0F, 1.0F, 24.0F, new CubeDeformation(-0.15F))
		.texOffs(156, 409).addBox(-4.5F, -35.5F, -40.0F, 1.0F, 3.0F, 1.0F, new CubeDeformation(-0.2F))
		.texOffs(156, 409).addBox(-4.5F, -35.5F, -26.0F, 1.0F, 3.0F, 1.0F, new CubeDeformation(-0.2F))
		.texOffs(156, 409).addBox(-4.5F, -35.5F, -12.0F, 1.0F, 3.0F, 1.0F, new CubeDeformation(-0.2F))
		.texOffs(156, 409).addBox(-4.5F, -35.5F, 2.0F, 1.0F, 3.0F, 1.0F, new CubeDeformation(-0.2F))
		.texOffs(156, 409).addBox(-4.5F, -35.5F, 16.0F, 1.0F, 3.0F, 1.0F, new CubeDeformation(-0.2F))
		.texOffs(156, 409).addBox(-4.5F, -35.5F, 30.0F, 1.0F, 3.0F, 1.0F, new CubeDeformation(-0.2F))
		.texOffs(156, 409).addBox(-4.5F, -35.5F, 44.0F, 1.0F, 3.0F, 1.0F, new CubeDeformation(-0.2F))
		.texOffs(0, 422).addBox(3.5F, -36.5F, -50.0F, 1.0F, 1.0F, 24.0F, new CubeDeformation(-0.15F))
		.texOffs(0, 422).addBox(3.5F, -36.5F, -26.0F, 1.0F, 1.0F, 24.0F, new CubeDeformation(-0.15F))
		.texOffs(0, 422).addBox(3.5F, -36.5F, -2.0F, 1.0F, 1.0F, 24.0F, new CubeDeformation(-0.15F))
		.texOffs(0, 422).addBox(3.5F, -36.5F, 22.0F, 1.0F, 1.0F, 24.0F, new CubeDeformation(-0.15F))
		.texOffs(156, 409).addBox(3.5F, -35.5F, -40.0F, 1.0F, 3.0F, 1.0F, new CubeDeformation(-0.2F))
		.texOffs(156, 409).addBox(3.5F, -35.5F, -26.0F, 1.0F, 3.0F, 1.0F, new CubeDeformation(-0.2F))
		.texOffs(156, 409).addBox(3.5F, -35.5F, -12.0F, 1.0F, 3.0F, 1.0F, new CubeDeformation(-0.2F))
		.texOffs(156, 409).addBox(3.5F, -35.5F, 2.0F, 1.0F, 3.0F, 1.0F, new CubeDeformation(-0.2F))
		.texOffs(156, 409).addBox(3.5F, -35.5F, 16.0F, 1.0F, 3.0F, 1.0F, new CubeDeformation(-0.2F))
		.texOffs(156, 409).addBox(3.5F, -35.5F, 30.0F, 1.0F, 3.0F, 1.0F, new CubeDeformation(-0.2F))
		.texOffs(156, 409).addBox(3.5F, -35.5F, 44.0F, 1.0F, 3.0F, 1.0F, new CubeDeformation(-0.2F))
		.texOffs(164, 350).addBox(-4.0F, -3.02F, -54.0F, 8.0F, 0.0F, 26.0F, new CubeDeformation(0.0F))
		.texOffs(164, 350).addBox(-4.0F, -3.02F, -28.0F, 8.0F, 0.0F, 26.0F, new CubeDeformation(0.0F))
		.texOffs(164, 350).addBox(-4.0F, -3.02F, -2.0F, 8.0F, 0.0F, 26.0F, new CubeDeformation(0.0F))
		.texOffs(164, 350).addBox(-4.0F, -3.02F, 24.0F, 8.0F, 0.0F, 26.0F, new CubeDeformation(0.0F))
		.texOffs(50, 422).addBox(4.0F, -23.0F, -54.0F, 14.0F, 20.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(0, 447).addBox(-18.0F, -13.0F, -72.0F, 36.0F, 5.0F, 5.0F, new CubeDeformation(0.0F))
		.texOffs(186, 24).addBox(7.0F, -9.0F, -62.0F, 8.0F, 6.0F, 7.0F, new CubeDeformation(0.0F))
		.texOffs(216, 24).addBox(7.0F, -20.0F, -56.0F, 8.0F, 11.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, -4.0F, 0.0F));

		PartDefinition volante = hull.addOrReplaceChild("volante", CubeListBuilder.create().texOffs(82, 447).addBox(-5.0F, -6.0F, 0.0F, 10.0F, 10.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(11.0F, -13.0F, -66.0F, 0.9076F, 0.0F, 0.0F));

		PartDefinition vetri = body.addOrReplaceChild("vetri", CubeListBuilder.create().texOffs(98, 42).addBox(-19.5F, -38.0F, -72.0F, 0.0F, 38.0F, 48.0F, new CubeDeformation(0.0F))
		.texOffs(292, 42).addBox(19.5F, -38.0F, -72.0F, 0.0F, 38.0F, 48.0F, new CubeDeformation(0.0F))
		.texOffs(0, 178).addBox(-19.5F, -38.0F, -24.0F, 0.0F, 38.0F, 48.0F, new CubeDeformation(0.0F))
		.texOffs(194, 178).addBox(19.5F, -38.0F, -24.0F, 0.0F, 38.0F, 48.0F, new CubeDeformation(0.0F))
		.texOffs(388, 178).addBox(-19.5F, -38.0F, 24.0F, 0.0F, 38.0F, 48.0F, new CubeDeformation(0.0F))
		.texOffs(98, 264).addBox(19.5F, -38.0F, 24.0F, 0.0F, 38.0F, 48.0F, new CubeDeformation(0.0F))
		.texOffs(0, 389).addBox(-18.0F, -32.0F, -72.5F, 36.0F, 19.0F, 0.0F, new CubeDeformation(0.0F))
		.texOffs(56, 24).addBox(-14.0F, -32.0F, 72.5F, 28.0F, 12.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, -4.0F, 0.0F));

		PartDefinition wheel_fl = body.addOrReplaceChild("wheel_fl", CubeListBuilder.create().texOffs(0, 0).addBox(-2.5F, -6.0F, -6.0F, 5.0F, 12.0F, 12.0F, new CubeDeformation(0.0F))
		.texOffs(34, 0).addBox(-2.5F, -2.0F, -6.0F, 5.0F, 4.0F, 12.0F, new CubeDeformation(-0.03F))
		.texOffs(68, 0).addBox(-2.5F, -4.0F, -5.0F, 5.0F, 8.0F, 10.0F, new CubeDeformation(-0.03F))
		.texOffs(98, 0).addBox(-2.5F, -5.0F, -4.0F, 5.0F, 10.0F, 8.0F, new CubeDeformation(-0.03F))
		.texOffs(124, 0).addBox(-2.5F, -6.0F, -2.0F, 5.0F, 12.0F, 4.0F, new CubeDeformation(-0.03F)), PartPose.offset(17.9F, -6.0F, -50.0F));

		PartDefinition wheel_fr = body.addOrReplaceChild("wheel_fr", CubeListBuilder.create().texOffs(142, 0).addBox(-2.5F, -6.0F, -6.0F, 5.0F, 12.0F, 12.0F, new CubeDeformation(0.0F))
		.texOffs(176, 0).addBox(-2.5F, -2.0F, -6.0F, 5.0F, 4.0F, 12.0F, new CubeDeformation(-0.03F))
		.texOffs(210, 0).addBox(-2.5F, -4.0F, -5.0F, 5.0F, 8.0F, 10.0F, new CubeDeformation(-0.03F))
		.texOffs(240, 0).addBox(-2.5F, -5.0F, -4.0F, 5.0F, 10.0F, 8.0F, new CubeDeformation(-0.03F))
		.texOffs(266, 0).addBox(-2.5F, -6.0F, -2.0F, 5.0F, 12.0F, 4.0F, new CubeDeformation(-0.03F)), PartPose.offset(-17.9F, -6.0F, -50.0F));

		PartDefinition wheel_rl = body.addOrReplaceChild("wheel_rl", CubeListBuilder.create().texOffs(284, 0).addBox(-2.5F, -6.0F, -6.0F, 5.0F, 12.0F, 12.0F, new CubeDeformation(0.0F))
		.texOffs(318, 0).addBox(-2.5F, -2.0F, -6.0F, 5.0F, 4.0F, 12.0F, new CubeDeformation(-0.03F))
		.texOffs(352, 0).addBox(-2.5F, -4.0F, -5.0F, 5.0F, 8.0F, 10.0F, new CubeDeformation(-0.03F))
		.texOffs(382, 0).addBox(-2.5F, -5.0F, -4.0F, 5.0F, 10.0F, 8.0F, new CubeDeformation(-0.03F))
		.texOffs(408, 0).addBox(-2.5F, -6.0F, -2.0F, 5.0F, 12.0F, 4.0F, new CubeDeformation(-0.03F)), PartPose.offset(17.9F, -6.0F, 50.0F));

		PartDefinition wheel_rr = body.addOrReplaceChild("wheel_rr", CubeListBuilder.create().texOffs(426, 0).addBox(-2.5F, -6.0F, -6.0F, 5.0F, 12.0F, 12.0F, new CubeDeformation(0.0F))
		.texOffs(460, 0).addBox(-2.5F, -2.0F, -6.0F, 5.0F, 4.0F, 12.0F, new CubeDeformation(-0.03F))
		.texOffs(0, 24).addBox(-2.5F, -4.0F, -5.0F, 5.0F, 8.0F, 10.0F, new CubeDeformation(-0.03F))
		.texOffs(30, 24).addBox(-2.5F, -5.0F, -4.0F, 5.0F, 10.0F, 8.0F, new CubeDeformation(-0.03F))
		.texOffs(494, 0).addBox(-2.5F, -6.0F, -2.0F, 5.0F, 12.0F, 4.0F, new CubeDeformation(-0.03F)), PartPose.offset(-17.9F, -6.0F, 50.0F));

		PartDefinition driver = body.addOrReplaceChild("driver", CubeListBuilder.create().texOffs(236, 24).addBox(-4.0F, -9.0F, -2.0F, 8.0F, 9.0F, 4.0F, new CubeDeformation(0.0F))
		.texOffs(260, 24).addBox(-4.0F, -17.0F, -4.0F, 8.0F, 8.0F, 8.0F, new CubeDeformation(0.0F)), PartPose.offset(11.0F, -13.0F, -58.5F));

		PartDefinition driver_braccio_destro = driver.addOrReplaceChild("driver_braccio_destro", CubeListBuilder.create().texOffs(292, 24).addBox(-1.5F, -0.5F, -1.5F, 3.0F, 9.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-5.0F, -8.0F, 0.0F, -0.9774F, 0.0F, 0.1222F));

		PartDefinition driver_braccio_sinistro = driver.addOrReplaceChild("driver_braccio_sinistro", CubeListBuilder.create().texOffs(304, 24).addBox(-1.5F, -0.5F, -1.5F, 3.0F, 9.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(5.0F, -8.0F, 0.0F, -0.9774F, 0.0F, -0.1222F));

		return LayerDefinition.create(meshdefinition, 512, 512);
	}

	@Override
	public void setupAnim(Entity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {

	}

	@Override
	public void renderToBuffer(PoseStack poseStack, VertexConsumer vertexConsumer, int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {
		body.render(poseStack, vertexConsumer, packedLight, packedOverlay, red, green, blue, alpha);
	}
}