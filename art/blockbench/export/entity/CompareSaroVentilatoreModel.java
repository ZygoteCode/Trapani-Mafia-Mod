// Made with Blockbench MCP headless 1.10.1
// Exported for Minecraft version 1.17 or later with Mojang mappings
// Paste this class into your mod and generate all required imports


public class CompareSaroVentilatoreModel<T extends Entity> extends EntityModel<T> {
	// This layer location should be baked with EntityRendererProvider.Context in the entity renderer and passed into this model's constructor
	public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(new ResourceLocation("modid", "comparesaroventilatoremodel"), "main");
	private final ModelPart body;
	private final ModelPart cravatta;
	private final ModelPart ventola;
	private final ModelPart elica;
	private final ModelPart head;
	private final ModelPart occhiali;
	private final ModelPart goccia;
	private final ModelPart right_arm;
	private final ModelPart ventaglio;
	private final ModelPart left_arm;
	private final ModelPart cartellina;
	private final ModelPart right_leg;
	private final ModelPart left_leg;

	public CompareSaroVentilatoreModel(ModelPart root) {
		this.body = root.getChild("body");
		this.cravatta = this.body.getChild("cravatta");
		this.ventola = this.body.getChild("ventola");
		this.elica = this.ventola.getChild("elica");
		this.head = this.body.getChild("head");
		this.occhiali = this.head.getChild("occhiali");
		this.goccia = this.head.getChild("goccia");
		this.right_arm = this.body.getChild("right_arm");
		this.ventaglio = this.right_arm.getChild("ventaglio");
		this.left_arm = this.body.getChild("left_arm");
		this.cartellina = this.left_arm.getChild("cartellina");
		this.right_leg = root.getChild("right_leg");
		this.left_leg = root.getChild("left_leg");
	}

	public static LayerDefinition createBodyLayer() {
		MeshDefinition meshdefinition = new MeshDefinition();
		PartDefinition partdefinition = meshdefinition.getRoot();

		PartDefinition body = partdefinition.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 24).addBox(-4.0F, -12.0F, -2.0F, 8.0F, 12.0F, 4.0F, new CubeDeformation(0.0F))
		.texOffs(0, 40).addBox(-4.0F, -1.0F, -2.0F, 8.0F, 4.0F, 4.0F, new CubeDeformation(0.4F))
		.texOffs(16, 17).addBox(-4.0F, -0.4F, -2.0F, 8.0F, 1.0F, 4.0F, new CubeDeformation(0.15F))
		.texOffs(40, 17).addBox(-1.5F, -13.5F, -1.5F, 3.0F, 2.0F, 3.0F, new CubeDeformation(0.0F))
		.texOffs(8, 14).addBox(-0.5F, -13.1F, -2.2F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.12F))
		.texOffs(52, 17).addBox(-2.5F, -12.0F, -2.0F, 5.0F, 1.0F, 4.0F, new CubeDeformation(0.15F)), PartPose.offset(0.0F, 11.0F, 0.0F));

		PartDefinition cravatta = body.addOrReplaceChild("cravatta", CubeListBuilder.create().texOffs(12, 14).addBox(-1.0F, 1.6F, -0.7F, 2.0F, 1.0F, 1.0F, new CubeDeformation(0.05F))
		.texOffs(0, 48).addBox(-1.0F, 2.4F, -0.6F, 2.0F, 8.0F, 1.0F, new CubeDeformation(-0.15F)), PartPose.offsetAndRotation(-0.3F, -11.0F, -2.2F, 0.0F, 0.0F, -0.192F));

		PartDefinition ventola = body.addOrReplaceChild("ventola", CubeListBuilder.create().texOffs(70, 17).addBox(-2.5F, 0.0F, -0.15F, 5.0F, 6.0F, 0.0F, new CubeDeformation(0.0F))
		.texOffs(80, 17).addBox(-2.5F, 5.0F, -1.2F, 5.0F, 5.0F, 1.0F, new CubeDeformation(-0.25F))
		.texOffs(8, 57).addBox(-0.5F, 9.1F, -1.2F, 1.0F, 3.0F, 1.0F, new CubeDeformation(-0.1F)), PartPose.offset(0.0F, -11.0F, -2.6F));

		PartDefinition elica = ventola.addOrReplaceChild("elica", CubeListBuilder.create().texOffs(0, 57).addBox(-2.0F, -2.0F, 0.4F, 4.0F, 4.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 7.5F, -1.4F));

		PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create().texOffs(24, 24).addBox(-3.5F, -9.0F, -3.5F, 7.0F, 9.0F, 7.0F, new CubeDeformation(0.0F))
		.texOffs(92, 17).addBox(-0.5F, -5.6F, -6.0F, 1.0F, 3.0F, 3.0F, new CubeDeformation(0.0F))
		.texOffs(18, 14).addBox(-1.0F, -3.4F, -4.6F, 2.0F, 1.0F, 2.0F, new CubeDeformation(-0.1F))
		.texOffs(100, 17).addBox(-4.3F, -6.0F, -0.8F, 1.0F, 3.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(100, 17).mirror().addBox(3.3F, -6.0F, -0.8F, 1.0F, 3.0F, 2.0F, new CubeDeformation(0.0F)).mirror(false)
		.texOffs(24, 40).addBox(-3.5F, -9.3F, -3.0F, 7.0F, 1.0F, 6.0F, new CubeDeformation(0.2F))
		.texOffs(26, 14).addBox(-0.4F, -9.5F, -4.0F, 3.0F, 2.0F, 1.0F, new CubeDeformation(-0.2F)), PartPose.offset(0.0F, -13.0F, 0.0F));

		PartDefinition occhiali = head.addOrReplaceChild("occhiali", CubeListBuilder.create().texOffs(12, 57).addBox(-3.5F, -2.8F, -0.9F, 7.0F, 3.0F, 1.0F, new CubeDeformation(-0.1F))
		.texOffs(106, 17).addBox(-4.0F, -2.6F, -0.6F, 1.0F, 1.0F, 5.0F, new CubeDeformation(-0.3F))
		.texOffs(106, 17).mirror().addBox(3.0F, -2.6F, -0.6F, 1.0F, 1.0F, 5.0F, new CubeDeformation(-0.3F)).mirror(false), PartPose.offsetAndRotation(0.0F, -6.0F, -3.6F, -0.4189F, 0.0F, 0.0F));

		PartDefinition goccia = head.addOrReplaceChild("goccia", CubeListBuilder.create().texOffs(34, 14).addBox(-0.3F, -0.4F, -0.6F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.2F)), PartPose.offset(-3.4F, -7.0F, -3.4F));

		PartDefinition right_arm = body.addOrReplaceChild("right_arm", CubeListBuilder.create().texOffs(12, 0).addBox(-1.6F, -1.0F, -1.5F, 3.0F, 11.0F, 3.0F, new CubeDeformation(0.12F))
		.texOffs(28, 57).addBox(-1.6F, 9.9F, -1.5F, 3.0F, 1.0F, 3.0F, new CubeDeformation(-0.05F))
		.texOffs(50, 40).addBox(-1.6F, 10.4F, -1.5F, 3.0F, 3.0F, 3.0F, new CubeDeformation(-0.35F)), PartPose.offset(-5.4F, -11.0F, 0.0F));

		PartDefinition ventaglio = right_arm.addOrReplaceChild("ventaglio", CubeListBuilder.create().texOffs(62, 40).addBox(-6.0F, 0.0F, -7.0F, 12.0F, 0.0F, 7.0F, new CubeDeformation(0.0F))
		.texOffs(38, 14).addBox(-0.5F, -0.5F, -1.0F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.1F)), PartPose.offset(-0.1F, 12.0F, -0.6F));

		PartDefinition left_arm = body.addOrReplaceChild("left_arm", CubeListBuilder.create().texOffs(12, 0).mirror().addBox(-1.4F, -1.0F, -1.5F, 3.0F, 11.0F, 3.0F, new CubeDeformation(0.12F)).mirror(false)
		.texOffs(28, 57).mirror().addBox(-1.4F, 9.9F, -1.5F, 3.0F, 1.0F, 3.0F, new CubeDeformation(-0.05F)).mirror(false)
		.texOffs(50, 40).mirror().addBox(-1.4F, 10.4F, -1.5F, 3.0F, 3.0F, 3.0F, new CubeDeformation(-0.35F)).mirror(false)
		.texOffs(40, 57).addBox(-1.4F, 10.4F, -1.5F, 3.0F, 1.0F, 3.0F, new CubeDeformation(-0.15F)), PartPose.offset(5.4F, -11.0F, 0.0F));

		PartDefinition cartellina = left_arm.addOrReplaceChild("cartellina", CubeListBuilder.create().texOffs(24, 0).addBox(-0.5F, -0.4F, -4.4F, 1.0F, 6.0F, 8.0F, new CubeDeformation(0.0F)), PartPose.offset(0.1F, 12.0F, 0.0F));

		PartDefinition right_leg = partdefinition.addOrReplaceChild("right_leg", CubeListBuilder.create().texOffs(0, 0).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 11.0F, 3.0F, new CubeDeformation(0.12F))
		.texOffs(0, 14).addBox(-1.0F, 11.0F, -1.0F, 2.0F, 1.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(0, 17).addBox(-1.5F, 11.0F, -3.2F, 3.0F, 2.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offset(-1.9F, 11.0F, 0.0F));

		PartDefinition left_leg = partdefinition.addOrReplaceChild("left_leg", CubeListBuilder.create().texOffs(0, 0).mirror().addBox(-1.5F, 0.0F, -1.5F, 3.0F, 11.0F, 3.0F, new CubeDeformation(0.12F)).mirror(false)
		.texOffs(0, 14).mirror().addBox(-1.0F, 11.0F, -1.0F, 2.0F, 1.0F, 2.0F, new CubeDeformation(0.0F)).mirror(false)
		.texOffs(0, 17).mirror().addBox(-1.5F, 11.0F, -3.2F, 3.0F, 2.0F, 5.0F, new CubeDeformation(0.0F)).mirror(false), PartPose.offset(1.9F, 11.0F, 0.0F));

		return LayerDefinition.create(meshdefinition, 128, 128);
	}

	@Override
	public void setupAnim(Entity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {

	}

	@Override
	public void renderToBuffer(PoseStack poseStack, VertexConsumer vertexConsumer, int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {
		body.render(poseStack, vertexConsumer, packedLight, packedOverlay, red, green, blue, alpha);
		right_leg.render(poseStack, vertexConsumer, packedLight, packedOverlay, red, green, blue, alpha);
		left_leg.render(poseStack, vertexConsumer, packedLight, packedOverlay, red, green, blue, alpha);
	}
}