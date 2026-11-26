package it.finello76.minecraft.addon.amico;

import java.util.Comparator;
import java.util.EnumSet;
import java.util.Objects;
import java.util.UUID;
import it.finello76.minecraft.addon.amico.gadget.ModGadget;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.FollowOwnerGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.SitWhenOrderedToGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Rotellino, il robottino amico. Segue il suo amico (chi ha usato l'uovo), ogni tanto dice qualcosa nel fumetto,
 * avvisa dei pericoli e si puo' colorare con le tinture.
 *
 * <ul>
 *   <li>clic destro: si siede / ti segue</li>
 *   <li>clic destro con la redstone: si ricarica (recupera vita)</li>
 *   <li>clic destro con una tintura: cambia colore</li>
 *   <li>clic destro con una maglietta (del mod Arredamento): la indossa; accovacciato a mani vuote se la toglie</li>
 *   <li>accovacciato + clic destro a mani vuote: torna nell'uovo (con nome e colore)</li>
 *   <li>accovacciato + clic destro con il cartellino: ti chiama con il nome scritto sul cartellino (vuoto = nome di Minecraft)</li>
 * </ul>
 */
public class Rotellino extends TamableAnimal {
	public static final int GESTO_PARLA = 0;
	public static final int GESTO_SALUTA = 1;

	/** Durata di un fumetto, in tick (20 tick = 1 secondo). */
	public static final int DURATA_FRASE = 110;
	private static final int TICK_PER_TORNARE_NELL_UOVO = 30;

	private static final EntityDataAccessor<Component> DATA_FRASE = SynchedEntityData.defineId(Rotellino.class, EntityDataSerializers.COMPONENT);
	/** Cresce a ogni nuova frase: cosi' il client sa quando far ripartire il fumetto, anche se la frase e' uguale. */
	private static final EntityDataAccessor<Integer> DATA_NUMERO_FRASE = SynchedEntityData.defineId(Rotellino.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Integer> DATA_GESTO = SynchedEntityData.defineId(Rotellino.class, EntityDataSerializers.INT);
	/** -1 = arancione originale, altrimenti l'id della tintura. */
	private static final EntityDataAccessor<Integer> DATA_COLORE = SynchedEntityData.defineId(Rotellino.class, EntityDataSerializers.INT);
	/** La maglietta che indossa (vuoto = nessuna). */
	private static final EntityDataAccessor<ItemStack> DATA_MAGLIETTA = SynchedEntityData.defineId(Rotellino.class, EntityDataSerializers.ITEM_STACK);
	private static final EntityDataAccessor<Boolean> DATA_CAPPELLO = SynchedEntityData.defineId(Rotellino.class, EntityDataSerializers.BOOLEAN);
	private static final EntityDataAccessor<Boolean> DATA_VOLA = SynchedEntityData.defineId(Rotellino.class, EntityDataSerializers.BOOLEAN);

	// ---- solo lato server
	private int ticksFrase;
	private int ticksAllUovo = -1;
	private @Nullable UUID chiHaChiestoLUovo;
	private final long[] ultimaVolta = new long[Frase.values().length];
	private String ultimaChiave = "";
	/** Secondi alla prossima chiacchiera spontanea. */
	private int prossimaChiacchiera = 20;
	/** Secondi che il suo amico e' stato lontano. */
	private int assenza;
	/** Da quanti tick il suo amico non tocca terra. */
	private int ticksAmicoInAria;
	private boolean statoNoto;
	private boolean eraBuio;
	private boolean pioveva;
	private boolean tuonava;

	// ---- solo lato client
	private int inizioFraseClient = -100_000;

	public Rotellino(final EntityType<? extends Rotellino> type, final Level level) {
		super(type, level);
		java.util.Arrays.fill(this.ultimaVolta, Long.MIN_VALUE / 2);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Animal.createAnimalAttributes()
			.add(Attributes.MAX_HEALTH, 20.0)
			.add(Attributes.MOVEMENT_SPEED, 0.3)
			.add(Attributes.FOLLOW_RANGE, 24.0);
	}

	@Override
	protected void registerGoals() {
		this.goalSelector.addGoal(1, new FloatGoal(this));
		this.goalSelector.addGoal(2, new SitWhenOrderedToGoal(this));
		this.goalSelector.addGoal(2, new VolaConAmico());
		this.goalSelector.addGoal(3, new TamableAnimal.TamableAnimalPanicGoal(1.4));
		this.goalSelector.addGoal(4, new FollowOwnerGoal(this, 1.15, 5.0F, 2.0F));
		this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.8));
		this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0F));
		this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));
	}

	@Override
	protected void defineSynchedData(final SynchedEntityData.Builder entityData) {
		super.defineSynchedData(entityData);
		entityData.define(DATA_FRASE, Component.empty());
		entityData.define(DATA_NUMERO_FRASE, 0);
		entityData.define(DATA_GESTO, GESTO_PARLA);
		entityData.define(DATA_COLORE, -1);
		entityData.define(DATA_MAGLIETTA, ItemStack.EMPTY);
		entityData.define(DATA_CAPPELLO, false);
		entityData.define(DATA_VOLA, false);
	}

	@Override
	protected void addAdditionalSaveData(final ValueOutput output) {
		super.addAdditionalSaveData(output);
		output.storeNullable("Colore", DyeColor.CODEC, this.getColore());
		if (!this.getMaglietta().isEmpty()) {
			output.store("Maglietta", ItemStack.CODEC, this.getMaglietta());
		}
	}

	@Override
	protected void readAdditionalSaveData(final ValueInput input) {
		super.readAdditionalSaveData(input);
		this.setColore(input.read("Colore", DyeColor.CODEC).orElse(null));
		this.setMaglietta(input.read("Maglietta", ItemStack.CODEC).orElse(ItemStack.EMPTY));
	}

	// ------------------------------------------------------------------ nascita

	/** Chiamato dall'uovo appena prima di entrare nel mondo. */
	void nasce(final @Nullable Player player, final ItemStack egg) {
		DyeColor color = egg.get(DataComponents.BASE_COLOR);
		if (color != null) {
			this.setColore(color);
		}

		if (player != null) {
			this.tame(player);
			float yaw = (float) (Mth.atan2(player.getZ() - this.getZ(), player.getX() - this.getX()) * Mth.RAD_TO_DEG) - 90.0F;
			this.setYRot(yaw);
			this.yHeadRot = yaw;
			this.yBodyRot = yaw;
			this.diciSalutando(Frase.SALUTO, nomeDi(player), this.getName());
		}
	}

	// ------------------------------------------------------------------ fumetto

	/** Dice una frase nel fumetto, gesticolando un po'. */
	public void dici(final Frase frase, final Object... args) {
		this.parla(frase, GESTO_PARLA, args);
	}

	/** Dice una frase nel fumetto salutando con la mano. */
	public void diciSalutando(final Frase frase, final Object... args) {
		this.parla(frase, GESTO_SALUTA, args);
	}

	private void parla(final Frase frase, final int gesto, final Object[] args) {
		if (!(this.level() instanceof ServerLevel level)) {
			return;
		}

		String key = frase.chiaveCasuale(this.random);
		if (key.equals(this.ultimaChiave) && frase.quante() > 1) {
			key = frase.chiaveCasuale(this.random);
		}

		this.ultimaChiave = key;
		this.ultimaVolta[frase.ordinal()] = level.getGameTime();
		this.ticksFrase = DURATA_FRASE;
		this.prossimaChiacchiera = Math.max(this.prossimaChiacchiera, 25 + this.random.nextInt(30));
		this.entityData.set(DATA_GESTO, gesto);
		this.entityData.set(DATA_FRASE, Component.translatable(key, args));
		this.entityData.set(DATA_NUMERO_FRASE, this.entityData.get(DATA_NUMERO_FRASE) + 1);
	}

	public boolean staParlando() {
		return this.ticksFrase > 0;
	}

	public Component getFrase() {
		return this.entityData.get(DATA_FRASE);
	}

	public int getGesto() {
		return this.entityData.get(DATA_GESTO);
	}

	/** Lato client: da quanti tick e' comparso il fumetto attuale. */
	public float etaFrase(final float partialTicks) {
		return this.tickCount - this.inizioFraseClient + partialTicks;
	}

	@Override
	public void onSyncedDataUpdated(final EntityDataAccessor<?> accessor) {
		super.onSyncedDataUpdated(accessor);
		if (DATA_NUMERO_FRASE.equals(accessor) && this.level().isClientSide()) {
			this.inizioFraseClient = this.tickCount;
		}
	}

	// ------------------------------------------------------------------ colore

	public @Nullable DyeColor getColore() {
		int id = this.entityData.get(DATA_COLORE);
		return id < 0 ? null : DyeColor.byId(id);
	}

	public void setColore(final @Nullable DyeColor color) {
		this.entityData.set(DATA_COLORE, color == null ? -1 : color.getId());
	}

	public ItemStack getMaglietta() {
		return this.entityData.get(DATA_MAGLIETTA);
	}

	/** Gli mette addosso una maglietta (vuoto = la toglie). */
	public void setMaglietta(final ItemStack maglietta) {
		this.entityData.set(DATA_MAGLIETTA, maglietta.copyWithCount(maglietta.isEmpty() ? 0 : 1));
	}

	// ------------------------------------------------------------------ comportamento

	@Override
	public void tick() {
		super.tick();
		if (this.level() instanceof ServerLevel level) {
			this.aggiornaCappello(level);
			if (this.ticksFrase > 0) {
				if (this.ticksFrase == DURATA_FRASE) {
					// un miagolio quando comincia a parlare
					this.playSound(SoundEvents.CAT_AMBIENT_BABY.value(), 0.6F, 0.9F + this.random.nextFloat() * 0.3F);
				}

				if (--this.ticksFrase == 0) {
					this.entityData.set(DATA_FRASE, Component.empty());
				}
			}

			if (this.ticksAllUovo >= 0 && --this.ticksAllUovo < 0) {
				this.tornaNellUovo(level);
				return;
			}

			if (this.tickCount % 20 == 0) {
				this.pensa(level);
			}

			// piccola auto-riparazione: mezzo cuore ogni 4 secondi
			if (this.tickCount % 80 == 0 && this.getHealth() < this.getMaxHealth()) {
				this.heal(1.0F);
			}
		}
	}

	public boolean haCappello() {
		return this.entityData.get(DATA_CAPPELLO);
	}

	public boolean staVolando() {
		return this.entityData.get(DATA_VOLA);
	}

	private @Nullable Player amicoVicino(final ServerLevel level, final double distanza) {
		return this.getOwner() instanceof Player player && !player.isSpectator() && player.level() == level && this.distanceToSqr(player) < distanza * distanza
			? player
			: null;
	}

	/** Se il suo amico ha il cappello a elica lo mette anche lui, e se l'amico e' in aria vola con lui. */
	private void aggiornaCappello(final ServerLevel level) {
		Player amico = this.amicoVicino(level, 64.0);
		boolean cappello = amico != null && ModGadget.indossaCappello(amico) && !this.isOrderedToSit() && this.ticksAllUovo < 0;
		if (cappello != this.haCappello()) {
			this.entityData.set(DATA_CAPPELLO, cappello);
			if (cappello && this.puo(Frase.CAPPELLO, level.getGameTime(), 1200)) {
				this.diciSalutando(Frase.CAPPELLO, nomeDi(amico));
			}
		}

		// conta da quanto il suo amico e' in aria: un salto non basta per mettersi a volare
		this.ticksAmicoInAria = amico != null && !amico.onGround() ? this.ticksAmicoInAria + 1 : 0;
		boolean vola;
		if (!cappello || this.isInWater() || this.isPassenger()) {
			vola = false;
		} else if (this.staVolando()) {
			// resta in volo finche' il suo amico e' in aria o finche' lui non ha toccato terra
			vola = this.ticksAmicoInAria > 0 || !this.onGround();
		} else {
			vola = this.ticksAmicoInAria > 12;
		}
		if (vola != this.staVolando()) {
			this.entityData.set(DATA_VOLA, vola);
			this.setNoGravity(vola);
			this.navigation.stop();
		}
		if (vola) {
			this.resetFallDistance();
		}
	}

	/**
	 * Mentre il suo amico vola, Gattodoro gli vola vicino: resta a circa 2 blocchi dalla parte in cui si trova gia'
	 * (cosi' non sbanda quando il suo amico si guarda intorno), con movimenti morbidi e girato verso di lui.
	 */
	private final class VolaConAmico extends Goal {
		VolaConAmico() {
			this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.JUMP, Goal.Flag.LOOK));
		}

		@Override
		public boolean canUse() {
			return Rotellino.this.staVolando();
		}

		@Override
		public boolean requiresUpdateEveryTick() {
			return true;
		}

		@Override
		public void start() {
			Rotellino.this.navigation.stop();
		}

		@Override
		public void tick() {
			Rotellino robot = Rotellino.this;
			if (!(robot.getOwner() instanceof Player amico) || amico.level() != robot.level()) {
				return;
			}

			double dx = robot.getX() - amico.getX();
			double dz = robot.getZ() - amico.getZ();
			double lontano = Math.sqrt(dx * dx + dz * dz);
			double latoX = lontano > 0.01 ? dx / lontano : 1.0;
			double latoZ = lontano > 0.01 ? dz / lontano : 0.0;
			Vec3 meta = new Vec3(amico.getX() + latoX * 2.0, amico.getY() + (amico.onGround() ? 0.0 : 0.3), amico.getZ() + latoZ * 2.0);
			Vec3 verso = meta.subtract(robot.position());
			double distanza = verso.length();
			if (distanza > 40.0) {
				robot.teleportTo(meta.x, meta.y, meta.z);
				robot.setDeltaMovement(Vec3.ZERO);
				return;
			}

			// vicino al posto giusto resta fermo a mezz'aria, altrimenti ci va con calma
			Vec3 voluta = distanza < 0.4 ? Vec3.ZERO : verso.scale(Math.min(0.8, distanza * 0.15) / distanza);
			robot.setDeltaMovement(robot.getDeltaMovement().lerp(voluta, 0.2));
			robot.navigation.stop();
			robot.getLookControl().setLookAt(amico, 20.0F, 20.0F);

			// il corpo si gira piano verso il suo amico (niente giravolte)
			float versoAmico = (float) (Mth.atan2(amico.getZ() - robot.getZ(), amico.getX() - robot.getX()) * Mth.RAD_TO_DEG) - 90.0F;
			float rot = Mth.rotLerp(0.2F, robot.getYRot(), versoAmico);
			robot.setYRot(rot);
			robot.yBodyRot = rot;
		}
	}

	/** Una volta al secondo decide se c'e' qualcosa da dire. */
	private void pensa(final ServerLevel level) {
		boolean buio = level.isDarkOutside();
		boolean piove = level.isRainingAt(this.blockPosition().above());
		boolean tuona = piove && level.isThundering();
		boolean diventaNotte = this.statoNoto && buio && !this.eraBuio;
		boolean diventaGiorno = this.statoNoto && !buio && this.eraBuio;
		boolean iniziaPioggia = this.statoNoto && piove && !this.pioveva;
		boolean iniziaTemporale = this.statoNoto && tuona && !this.tuonava;
		this.eraBuio = buio;
		this.pioveva = piove;
		this.tuonava = tuona;
		this.statoNoto = true;

		Player amico = this.getOwner() instanceof Player player && !player.isSpectator() ? player : null;
		boolean vicino = amico != null && this.distanceToSqr(amico) < 16 * 16;
		if (!vicino) {
			this.assenza++;
			return;
		}

		boolean eraLontano = this.assenza >= 120;
		this.assenza = 0;
		if (this.staParlando() || this.ticksAllUovo >= 0) {
			return;
		}

		long now = level.getGameTime();
		Mob mostro = this.mostroVicino(level, amico);
		if (eraLontano) {
			this.diciSalutando(Frase.RITORNO, nomeDi(amico));
		} else if (amico.getHealth() <= 6.0F && this.puo(Frase.FERITO, now, 600)) {
			this.dici(Frase.FERITO, nomeDi(amico));
		} else if (mostro != null && this.puo(Frase.PERICOLO, now, 500)) {
			this.dici(Frase.PERICOLO, mostro.getName());
		} else if (iniziaTemporale && this.puo(Frase.TEMPORALE, now, 2400)) {
			this.dici(Frase.TEMPORALE, nomeDi(amico));
		} else if (iniziaPioggia && this.puo(Frase.PIOGGIA, now, 2400)) {
			this.dici(Frase.PIOGGIA, nomeDi(amico));
		} else if (diventaNotte && this.puo(Frase.NOTTE, now, 6000)) {
			this.dici(Frase.NOTTE, nomeDi(amico));
		} else if (diventaGiorno && this.puo(Frase.GIORNO, now, 6000)) {
			this.diciSalutando(Frase.GIORNO, nomeDi(amico));
		} else if (amico.getFoodData().getFoodLevel() <= 6 && this.puo(Frase.FAME, now, 1800)) {
			this.dici(Frase.FAME, nomeDi(amico));
		} else if (amico.isSwimming() && this.puo(Frase.ACQUA, now, 2400)) {
			this.dici(Frase.ACQUA, nomeDi(amico));
		} else if (this.inGrotta(level, amico) && this.puo(Frase.GROTTA, now, 4800)) {
			this.dici(Frase.GROTTA, nomeDi(amico));
		} else if (ModGadget.indossaCappello(amico) && !amico.onGround() && !amico.isInWater() && this.puo(Frase.VOLO, now, 2400)) {
			this.diciSalutando(Frase.VOLO, nomeDi(amico));
		} else if (--this.prossimaChiacchiera <= 0) {
			this.dici(Frase.CHIACCHIERA, nomeDi(amico));
			this.prossimaChiacchiera = 35 + this.random.nextInt(50);
		}
	}

	/** Ben sotto il livello del mare e senza luce del cielo (nei mondi piatti non scatta mai). */
	private boolean inGrotta(final ServerLevel level, final Player amico) {
		BlockPos head = BlockPos.containing(amico.getEyePosition());
		return head.getY() < level.getSeaLevel() - 8 && level.getBrightness(LightLayer.SKY, head) < 8;
	}

	private boolean puo(final Frase frase, final long now, final int pausa) {
		return now - this.ultimaVolta[frase.ordinal()] >= pausa;
	}

	private @Nullable Mob mostroVicino(final ServerLevel level, final Player amico) {
		return level.getEntitiesOfClass(Mob.class, amico.getBoundingBox().inflate(10.0, 5.0, 10.0), m -> m instanceof Enemy && m.isAlive() && !m.isInvisible() && this.hasLineOfSight(m))
			.stream()
			.min(Comparator.comparingDouble(amico::distanceToSqr))
			.orElse(null);
	}

	/** Come Gattodoro chiama qualcuno: il nome insegnato con il cartellino, altrimenti il suo nome di Minecraft. */
	public static Component nomeDi(final LivingEntity entity) {
		String nome = entity instanceof Player player ? player.getAttached(ModAmico.NOME_AMICO) : null;
		return nome != null && !nome.isBlank() ? Component.literal(nome) : entity.getName();
	}

	/**
	 * Clic a mani vuote sullo zainetto (da dietro): tira fuori un gadget.
	 * Accovacciato + clic con il cartellino: impara come ti deve chiamare (senza consumare il cartellino).
	 */
	@Override
	public InteractionResult interact(final Player player, final InteractionHand hand, final Vec3 location) {
		ItemStack inMano = player.getItemInHand(hand);
		if (this.isTame() && this.isOwnedBy(player) && this.ticksAllUovo < 0 && player.isSecondaryUseActive() && inMano.is(Items.NAME_TAG)) {
			if (!this.level().isClientSide()) {
				this.imparaNome(player, inMano.get(DataComponents.CUSTOM_NAME));
			}
			return InteractionResult.SUCCESS;
		}

		if (this.isTame()
			&& this.isOwnedBy(player)
			&& this.ticksAllUovo < 0
			&& (player.getItemInHand(hand).isEmpty() || ModGadget.GADGET.contains(player.getItemInHand(hand).getItem()))
			&& !player.isSecondaryUseActive()
			&& this.cliccatoSulloZaino(location)) {
			if (!this.level().isClientSide()) {
				this.daiGadget(player);
			}
			return InteractionResult.SUCCESS;
		}
		return super.interact(player, hand, location);
	}

	/** Cartellino scritto: da adesso ti chiama cosi'. Cartellino vuoto: torna al tuo nome di Minecraft. */
	private void imparaNome(final Player player, final @Nullable Component cartellino) {
		String nome = cartellino == null ? "" : cartellino.getString().strip();
		if (nome.isEmpty()) {
			player.removeAttached(ModAmico.NOME_AMICO);
			this.diciSalutando(Frase.DIMENTICA, player.getName());
			return;
		}

		player.setAttached(ModAmico.NOME_AMICO, nome);
		this.diciSalutando(Frase.CHIAMAMI, Component.literal(nome));
		((ServerLevel) this.level()).sendParticles(ParticleTypes.HEART, this.getX(), this.getY() + 1.1, this.getZ(), 3, 0.3, 0.2, 0.3, 0.0);
	}

	/** {@code location} e' relativo ai piedi del robot: dietro = dalla parte opposta a dove guarda il corpo. */
	private boolean cliccatoSulloZaino(final Vec3 location) {
		float yaw = this.yBodyRot * Mth.DEG_TO_RAD;
		double avanti = location.x * -Mth.sin(yaw) + location.z * Mth.cos(yaw);
		return avanti < -0.1;
	}

	private void daiGadget(final Player player) {
		for (Item gadget : ModGadget.GADGET) {
			if (!player.getInventory().contains(stack -> stack.is(gadget))) {
				ItemStack stack = it.finello76.minecraft.addon.amico.gadget.ModMattoneSegreto.dalloZainetto(gadget);
				Component nome = stack.getHoverName();
				if (!player.getInventory().add(stack)) {
					this.spawnAtLocation((ServerLevel) this.level(), stack);
				}
				this.playSound(SoundEvents.BUNDLE_REMOVE_ONE, 1.0F, 1.0F);
				this.diciSalutando(Frase.ZAINO, nome);
				return;
			}
		}
		this.dici(Frase.TUTTI);
	}

	@Override
	public InteractionResult mobInteract(final Player player, final InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		boolean server = !this.level().isClientSide();

		if (!this.isTame()) {
			// un Rotellino senza amico (per esempio evocato con /summon) diventa amico di chi lo tocca
			if (server) {
				this.tame(player);
				this.diciSalutando(Frase.SALUTO, nomeDi(player), this.getName());
			}
			return InteractionResult.SUCCESS;
		}

		if (!this.isOwnedBy(player)) {
			if (server && !this.staParlando()) {
				LivingEntity amico = this.getOwner();
				this.diciSalutando(Frase.ESTRANEO, amico != null ? nomeDi(amico) : Component.literal("?"));
			}
			return InteractionResult.SUCCESS;
		}

		if (this.ticksAllUovo >= 0) {
			return InteractionResult.PASS;
		}

		if (stack.is(Items.REDSTONE)) {
			if (server) {
				if (this.getHealth() < this.getMaxHealth()) {
					this.heal(6.0F);
					stack.consume(1, player);
					this.dici(Frase.PAPPA);
					((ServerLevel) this.level()).sendParticles(ParticleTypes.HAPPY_VILLAGER, this.getX(), this.getY() + 0.8, this.getZ(), 8, 0.3, 0.3, 0.3, 0.0);
				} else {
					this.dici(Frase.CARICO);
				}
			}
			return InteractionResult.SUCCESS;
		}

		if (Maglietta.eMaglietta(stack)) {
			if (server) {
				ItemStack vecchia = this.getMaglietta();
				// la stessa maglietta che ha gia' addosso: se la toglie
				boolean toglie = ItemStack.isSameItem(vecchia, stack);
				if (toglie) {
					this.setMaglietta(ItemStack.EMPTY);
				} else {
					this.setMaglietta(stack);
					stack.consume(1, player);
					this.diciSalutando(Frase.MAGLIETTA);
					((ServerLevel) this.level()).sendParticles(ParticleTypes.HEART, this.getX(), this.getY() + 1.1, this.getZ(), 3, 0.3, 0.2, 0.3, 0.0);
				}
				this.playSound(SoundEvents.ARMOR_EQUIP_LEATHER.value(), 1.0F, 1.2F);
				// quella di prima torna al suo amico (in creativa resta gia' in mano)
				if (!vecchia.isEmpty() && !(toglie && player.hasInfiniteMaterials()) && !player.getInventory().add(vecchia)) {
					this.spawnAtLocation((ServerLevel) this.level(), vecchia);
				}
			}
			return InteractionResult.SUCCESS;
		}

		DyeColor dye = stack.get(DataComponents.DYE);
		if (dye != null) {
			if (dye == this.getColore()) {
				return InteractionResult.PASS;
			}

			if (server) {
				this.setColore(dye);
				stack.consume(1, player);
				this.diciSalutando(Frase.COLORE);
				((ServerLevel) this.level()).sendParticles(ParticleTypes.HEART, this.getX(), this.getY() + 1.1, this.getZ(), 3, 0.3, 0.2, 0.3, 0.0);
			}
			return InteractionResult.SUCCESS;
		}

		if (player.isSecondaryUseActive() && stack.isEmpty()) {
			if (!this.getMaglietta().isEmpty()) {
				if (server) {
					ItemStack maglietta = this.getMaglietta();
					this.setMaglietta(ItemStack.EMPTY);
					this.playSound(SoundEvents.ARMOR_EQUIP_LEATHER.value(), 1.0F, 1.2F);
					if (!player.getInventory().add(maglietta)) {
						this.spawnAtLocation((ServerLevel) this.level(), maglietta);
					}
				}
				return InteractionResult.SUCCESS;
			}
			if (server) {
				this.diciSalutando(Frase.UOVO);
				this.ticksAllUovo = TICK_PER_TORNARE_NELL_UOVO;
				this.chiHaChiestoLUovo = player.getUUID();
				this.setOrderedToSit(true);
				this.navigation.stop();
			}
			return InteractionResult.SUCCESS;
		}

		if (server) {
			boolean siede = !this.isOrderedToSit();
			this.setOrderedToSit(siede);
			this.jumping = false;
			this.navigation.stop();
			this.setTarget(null);
			this.dici(siede ? Frase.ASPETTA : Frase.ANDIAMO);
		}
		return InteractionResult.SUCCESS;
	}

	/** L'uovo che lo rimette in piedi, con il suo nome e il suo colore. */
	public ItemStack creaUovo() {
		ItemStack egg = new ItemStack(ModAmico.UOVO_ROTELLINO);
		if (this.hasCustomName()) {
			egg.set(DataComponents.CUSTOM_NAME, this.getCustomName());
		}

		DyeColor color = this.getColore();
		if (color != null) {
			egg.set(DataComponents.BASE_COLOR, color);
		}
		return egg;
	}

	private void tornaNellUovo(final ServerLevel level) {
		ItemStack egg = this.creaUovo();
		Player player = this.chiHaChiestoLUovo != null ? level.getPlayerByUUID(this.chiHaChiestoLUovo) : null;
		ItemStack maglietta = this.getMaglietta();
		if (!maglietta.isEmpty() && (player == null || !player.getInventory().add(maglietta))) {
			this.spawnAtLocation(level, maglietta);
		}
		level.sendParticles(ParticleTypes.POOF, this.getX(), this.getY() + 0.5, this.getZ(), 14, 0.25, 0.4, 0.25, 0.02);
		this.playSound(SoundEvents.CHICKEN_EGG, 1.0F, 1.3F);
		if (player == null || !player.getInventory().add(egg)) {
			this.spawnAtLocation(level, egg);
		}
		this.discard();
	}

	@Override
	public void setCustomName(final @Nullable Component name) {
		boolean nuovo = name != null && !Objects.equals(name, this.getCustomName());
		super.setCustomName(name);
		if (nuovo && this.isTame() && this.tickCount > 0) {
			this.diciSalutando(Frase.NOME, name);
		}
	}

	@Override
	public boolean hurtServer(final ServerLevel level, final DamageSource source, final float damage) {
		Entity attacker = source.getEntity();
		if (attacker instanceof LivingEntity living && this.isOwnedBy(living)) {
			// il suo amico non puo' fargli male (succede spesso per sbaglio!)
			if (!this.staParlando()) {
				this.dici(Frase.COLPITO);
			}
			return false;
		}

		boolean hurt = super.hurtServer(level, source, damage);
		if (hurt && this.isAlive() && !this.staParlando() && this.puo(Frase.AHIA, level.getGameTime(), 60)) {
			this.dici(Frase.AHIA);
		}
		return hurt;
	}

	@Override
	public boolean causeFallDamage(final double fallDistance, final float damageModifier, final DamageSource damageSource) {
		return false;
	}

	/** Se si rompe lascia il suo uovo, cosi' si puo' rimettere in piedi. */
	@Override
	protected void dropCustomDeathLoot(final ServerLevel level, final DamageSource source, final boolean killedByPlayer) {
		super.dropCustomDeathLoot(level, source, killedByPlayer);
		this.spawnAtLocation(level, this.creaUovo());
		if (!this.getMaglietta().isEmpty()) {
			this.spawnAtLocation(level, this.getMaglietta());
		}
	}

	@Override
	protected @Nullable SoundEvent getAmbientSound() {
		return null;
	}

	@Override
	protected SoundEvent getHurtSound(final DamageSource source) {
		return SoundEvents.CAT_HURT_BABY.value();
	}

	@Override
	protected SoundEvent getDeathSound() {
		return SoundEvents.CAT_DEATH_BABY.value();
	}

	/** Zampette di gatto: passi felpati, quasi senza rumore. */
	@Override
	protected void playStepSound(final BlockPos pos, final BlockState blockState) {
		this.playSound(blockState.getSoundType().getStepSound(), 0.1F, 1.2F);
	}

	@Override
	public boolean isFood(final ItemStack itemStack) {
		return false;
	}

	@Override
	public @Nullable AgeableMob getBreedOffspring(final ServerLevel level, final AgeableMob partner) {
		return null;
	}
}
