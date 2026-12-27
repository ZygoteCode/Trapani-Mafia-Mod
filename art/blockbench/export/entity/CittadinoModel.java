// Made with Blockbench MCP headless 1.10.1
// Exported for Minecraft version 1.17 or later with Mojang mappings
// Paste this class into your mod and generate all required imports


public class CittadinoModel<T extends Entity> extends EntityModel<T> {
	// This layer location should be baked with EntityRendererProvider.Context in the entity renderer and passed into this model's constructor
	public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(new ResourceLocation("modid", "cittadinomodel"), "main");
	private final ModelPart head;
	private final ModelPart hat;
	private final ModelPart orecchie;
	private final ModelPart naso;
	private final ModelPart naso_grande;
	private final ModelPart naso_lungo;
	private final ModelPart chioma;
	private final ModelPart cotonatura;
	private final ModelPart crocchia;
	private final ModelPart coda;
	private final ModelPart trecce;
	private final ModelPart body;
	private final ModelPart jacket;
	private final ModelPart pancia;
	private final ModelPart pancia_giacca;
	private final ModelPart sciarpa;
	private final ModelPart cappuccio;
	private final ModelPart zaino;
	private final ModelPart borsa;
	private final ModelPart fondina;
	private final ModelPart right_arm;
	private final ModelPart right_sleeve;
	private final ModelPart left_arm;
	private final ModelPart left_sleeve;
	private final ModelPart right_leg;
	private final ModelPart right_pants;
	private final ModelPart left_leg;
	private final ModelPart left_pants;
	private final ModelPart gonna_davanti;
	private final ModelPart gonna_dietro;

	public CittadinoModel(ModelPart root) {
		this.head = root.getChild("head");
		this.hat = this.head.getChild("hat");
		this.orecchie = this.head.getChild("orecchie");
		this.naso = this.head.getChild("naso");
		this.naso_grande = this.head.getChild("naso_grande");
		this.naso_lungo = this.head.getChild("naso_lungo");
		this.chioma = this.head.getChild("chioma");
		this.cotonatura = this.head.getChild("cotonatura");
		this.crocchia = this.head.getChild("crocchia");
		this.coda = this.head.getChild("coda");
		this.trecce = this.head.getChild("trecce");
		this.body = root.getChild("body");
		this.jacket = this.body.getChild("jacket");
		this.pancia = this.body.getChild("pancia");
		this.pancia_giacca = this.body.getChild("pancia_giacca");
		this.sciarpa = this.body.getChild("sciarpa");
		this.cappuccio = this.body.getChild("cappuccio");
		this.zaino = this.body.getChild("zaino");
		this.borsa = this.body.getChild("borsa");
		this.fondina = this.body.getChild("fondina");
		this.right_arm = root.getChild("right_arm");
		this.right_sleeve = this.right_arm.getChild("right_sleeve");
		this.left_arm = root.getChild("left_arm");
		this.left_sleeve = this.left_arm.getChild("left_sleeve");
		this.right_leg = root.getChild("right_leg");
		this.right_pants = this.right_leg.getChild("right_pants");
		this.left_leg = root.getChild("left_leg");
		this.left_pants = this.left_leg.getChild("left_pants");
		this.gonna_davanti = root.getChild("gonna_davanti");
		this.gonna_dietro = root.getChild("gonna_dietro");
	}

	public static LayerDefinition createBodyLayer() {
		MeshDefinition meshdefinition = new MeshDefinition();
		PartDefinition partdefinition = meshdefinition.getRoot();

		PartDefinition head = partdefinition.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 0).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 0.0F, 0.0F));

		PartDefinition hat = head.addOrReplaceChild("hat", CubeListBuilder.create().texOffs(32, 0).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F, new CubeDeformation(0.5F)), PartPose.offset(0.0F, 0.0F, 0.0F));

		PartDefinition orecchie = head.addOrReplaceChild("orecchie", CubeListBuilder.create().texOffs(116, 31).addBox(-4.9F, -6.0F, -0.6F, 1.0F, 3.0F, 2.0F, new CubeDeformation(-0.2F))
		.texOffs(116, 31).mirror().addBox(3.9F, -6.0F, -0.6F, 1.0F, 3.0F, 2.0F, new CubeDeformation(-0.2F)).mirror(false), PartPose.offset(0.0F, 0.0F, 0.0F));

		PartDefinition naso = head.addOrReplaceChild("naso", CubeListBuilder.create().texOffs(110, 31).addBox(-1.0F, -4.0F, -4.75F, 2.0F, 2.0F, 1.0F, new CubeDeformation(-0.12F)), PartPose.offset(0.0F, 0.0F, 0.0F));

		PartDefinition naso_grande = head.addOrReplaceChild("naso_grande", CubeListBuilder.create().texOffs(96, 31).addBox(-1.0F, -4.9F, -5.8F, 2.0F, 3.0F, 2.0F, new CubeDeformation(-0.1F)), PartPose.offset(0.0F, 0.0F, 0.0F));

		PartDefinition naso_lungo = head.addOrReplaceChild("naso_lungo", CubeListBuilder.create().texOffs(104, 31).addBox(-0.5F, -4.8F, -5.7F, 1.0F, 3.0F, 2.0F, new CubeDeformation(0.08F)), PartPose.offset(0.0F, 0.0F, 0.0F));

		PartDefinition chioma = head.addOrReplaceChild("chioma", CubeListBuilder.create().texOffs(102, 0).addBox(-4.0F, -0.6F, 3.2F, 8.0F, 6.0F, 1.0F, new CubeDeformation(0.2F)), PartPose.offset(0.0F, 0.0F, 0.0F));

		PartDefinition cotonatura = head.addOrReplaceChild("cotonatura", CubeListBuilder.create().texOffs(64, 13).addBox(-4.5F, -9.6F, -4.5F, 9.0F, 3.0F, 9.0F, new CubeDeformation(0.1F)), PartPose.offset(0.0F, 0.0F, 0.0F));

		PartDefinition crocchia = head.addOrReplaceChild("crocchia", CubeListBuilder.create().texOffs(86, 31).addBox(-1.5F, -7.6F, 4.1F, 3.0F, 3.0F, 2.0F, new CubeDeformation(0.1F)), PartPose.offset(0.0F, 0.0F, 0.0F));

		PartDefinition coda = head.addOrReplaceChild("coda", CubeListBuilder.create().texOffs(78, 31).addBox(-1.0F, -0.3F, -0.4F, 2.0F, 7.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -6.5F, 4.5F, 0.2094F, 0.0F, 0.0F));

		PartDefinition trecce = head.addOrReplaceChild("trecce", CubeListBuilder.create().texOffs(100, 13).addBox(-4.9F, -1.4F, 1.6F, 2.0F, 7.0F, 2.0F, new CubeDeformation(-0.15F))
		.texOffs(100, 13).mirror().addBox(2.9F, -1.4F, 1.6F, 2.0F, 7.0F, 2.0F, new CubeDeformation(-0.15F)).mirror(false), PartPose.offset(0.0F, 0.0F, 0.0F));

		PartDefinition body = partdefinition.addOrReplaceChild("body", CubeListBuilder.create().texOffs(16, 16).addBox(-4.0F, 0.0F, -2.0F, 8.0F, 12.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 0.0F, 0.0F));

		PartDefinition jacket = body.addOrReplaceChild("jacket", CubeListBuilder.create().texOffs(16, 32).addBox(-4.0F, 0.0F, -2.0F, 8.0F, 12.0F, 4.0F, new CubeDeformation(0.25F)), PartPose.offset(0.0F, 0.0F, 0.0F));

		PartDefinition pancia = body.addOrReplaceChild("pancia", CubeListBuilder.create().texOffs(18, 23).addBox(-4.0F, 5.0F, -3.3F, 8.0F, 6.0F, 2.0F, new CubeDeformation(-0.02F)), PartPose.offset(0.0F, 0.0F, 0.0F));

		PartDefinition pancia_giacca = body.addOrReplaceChild("pancia_giacca", CubeListBuilder.create().texOffs(18, 39).addBox(-4.0F, 5.0F, -3.3F, 8.0F, 6.0F, 2.0F, new CubeDeformation(0.22F)), PartPose.offset(0.0F, 0.0F, 0.0F));

		PartDefinition sciarpa = body.addOrReplaceChild("sciarpa", CubeListBuilder.create().texOffs(64, 25).addBox(-4.0F, -0.3F, -2.0F, 8.0F, 2.0F, 4.0F, new CubeDeformation(0.7F)), PartPose.offset(0.0F, 0.0F, 0.0F));

		PartDefinition cappuccio = body.addOrReplaceChild("cappuccio", CubeListBuilder.create().texOffs(88, 25).addBox(-3.5F, 0.0F, 2.0F, 7.0F, 3.0F, 2.0F, new CubeDeformation(0.2F)), PartPose.offset(0.0F, 0.0F, 0.0F));

		PartDefinition zaino = body.addOrReplaceChild("zaino", CubeListBuilder.create().texOffs(84, 0).addBox(-3.0F, 2.4F, 2.3F, 6.0F, 8.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 0.0F, 0.0F));

		PartDefinition borsa = body.addOrReplaceChild("borsa", CubeListBuilder.create().texOffs(64, 31).addBox(4.2F, 11.4F, -2.5F, 2.0F, 4.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 0.0F, 0.0F));

		PartDefinition fondina = body.addOrReplaceChild("fondina", CubeListBuilder.create().texOffs(64, 40).addBox(-6.05F, 10.6F, -1.7F, 2.0F, 6.0F, 3.0F, new CubeDeformation(-0.12F)), PartPose.offset(0.0F, 0.0F, 0.0F));

		PartDefinition right_arm = partdefinition.addOrReplaceChild("right_arm", CubeListBuilder.create().texOffs(40, 16).addBox(-3.0F, -2.0F, -2.0F, 4.0F, 12.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offset(-5.0F, 2.0F, 0.0F));

		PartDefinition right_sleeve = right_arm.addOrReplaceChild("right_sleeve", CubeListBuilder.create().texOffs(40, 32).addBox(-3.0F, -2.0F, -2.0F, 4.0F, 12.0F, 4.0F, new CubeDeformation(0.25F)), PartPose.offset(0.0F, 0.0F, 0.0F));

		PartDefinition left_arm = partdefinition.addOrReplaceChild("left_arm", CubeListBuilder.create().texOffs(32, 48).addBox(-1.0F, -2.0F, -2.0F, 4.0F, 12.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offset(5.0F, 2.0F, 0.0F));

		PartDefinition left_sleeve = left_arm.addOrReplaceChild("left_sleeve", CubeListBuilder.create().texOffs(48, 48).addBox(-1.0F, -2.0F, -2.0F, 4.0F, 12.0F, 4.0F, new CubeDeformation(0.25F)), PartPose.offset(0.0F, 0.0F, 0.0F));

		PartDefinition right_leg = partdefinition.addOrReplaceChild("right_leg", CubeListBuilder.create().texOffs(0, 16).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offset(-1.9F, 12.0F, 0.0F));

		PartDefinition right_pants = right_leg.addOrReplaceChild("right_pants", CubeListBuilder.create().texOffs(0, 32).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F, new CubeDeformation(0.25F)), PartPose.offset(0.0F, 0.0F, 0.0F));

		PartDefinition left_leg = partdefinition.addOrReplaceChild("left_leg", CubeListBuilder.create().texOffs(16, 48).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offset(1.9F, 12.0F, 0.0F));

		PartDefinition left_pants = left_leg.addOrReplaceChild("left_pants", CubeListBuilder.create().texOffs(0, 48).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F, new CubeDeformation(0.25F)), PartPose.offset(0.0F, 0.0F, 0.0F));

		PartDefinition gonna_davanti = partdefinition.addOrReplaceChild("gonna_davanti", CubeListBuilder.create().texOffs(64, 0).addBox(-4.0F, 0.0F, -2.0F, 8.0F, 11.0F, 2.0F, new CubeDeformation(0.4F)), PartPose.offset(0.0F, 12.0F, 0.0F));

		PartDefinition gonna_dietro = partdefinition.addOrReplaceChild("gonna_dietro", CubeListBuilder.create().texOffs(64, 0).addBox(-4.0F, 0.0F, 0.0F, 8.0F, 11.0F, 2.0F, new CubeDeformation(0.4F)), PartPose.offset(0.0F, 12.0F, 0.0F));

		return LayerDefinition.create(meshdefinition, 128, 64);
	}

	@Override
	public void setupAnim(Entity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {

	}

	@Override
	public void renderToBuffer(PoseStack poseStack, VertexConsumer vertexConsumer, int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {
		head.render(poseStack, vertexConsumer, packedLight, packedOverlay, red, green, blue, alpha);
		body.render(poseStack, vertexConsumer, packedLight, packedOverlay, red, green, blue, alpha);
		right_arm.render(poseStack, vertexConsumer, packedLight, packedOverlay, red, green, blue, alpha);
		left_arm.render(poseStack, vertexConsumer, packedLight, packedOverlay, red, green, blue, alpha);
		right_leg.render(poseStack, vertexConsumer, packedLight, packedOverlay, red, green, blue, alpha);
		left_leg.render(poseStack, vertexConsumer, packedLight, packedOverlay, red, green, blue, alpha);
		gonna_davanti.render(poseStack, vertexConsumer, packedLight, packedOverlay, red, green, blue, alpha);
		gonna_dietro.render(poseStack, vertexConsumer, packedLight, packedOverlay, red, green, blue, alpha);
	}
}