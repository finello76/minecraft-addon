package it.finello76.minecraft.addon.coniglio;

import java.util.Arrays;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.Objects;
import java.util.UUID;
import it.finello76.minecraft.addon.amico.Maglietta;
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
import net.minecraft.world.entity.ai.goal.FollowOwnerGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.SitWhenOrderedToGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Il Coniglio Magichino: coniglio bianco con il papillon e la bacchetta magica, che cammina in piedi come Gattodoro.
 * Segue il suo amico, parla nel fumetto e, quando qualcuno mette per terra il cappello magico, corre li' e ne fa uscire una sorpresa.
 *
 * <ul>
 *   <li>clic destro: si siede / ti segue</li>
 *   <li>clic destro con una carota: la mangia (recupera vita)</li>
 *   <li>clic destro con una tintura: cambia colore</li>
 *   <li>clic destro con una maglietta (del mod Arredamento): la indossa; accovacciato a mani vuote se la toglie</li>
 *   <li>accovacciato + clic destro a mani vuote: torna nell'uovo (con nome e colore)</li>
 * </ul>
 */
public class ConiglioMagichino extends TamableAnimal {
	public static final int GESTO_PARLA = 0;
	public static final int GESTO_SALUTA = 1;

	/** Durata di un fumetto, in tick (20 tick = 1 secondo). */
	public static final int DURATA_FRASE = 110;
	private static final int TICK_PER_TORNARE_NELL_UOVO = 30;
	/** Quanto agita la bacchetta prima che dal cappello esca la sorpresa. */
	public static final int TICK_BACCHETTA = 40;
	private static final int TICK_FINE_MAGIA = 80;
	/** Se in 10 secondi non riesce ad arrivare vicino al cappello, fa la magia da dove si trova. */
	private static final int TICK_MAX_VIAGGIO = 200;

	private static final EntityDataAccessor<Component> DATA_FRASE = SynchedEntityData.defineId(ConiglioMagichino.class, EntityDataSerializers.COMPONENT);
	private static final EntityDataAccessor<Integer> DATA_NUMERO_FRASE = SynchedEntityData.defineId(ConiglioMagichino.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Integer> DATA_GESTO = SynchedEntityData.defineId(ConiglioMagichino.class, EntityDataSerializers.INT);
	/** -1 = bianco originale, altrimenti l'id della tintura. */
	private static final EntityDataAccessor<Integer> DATA_COLORE = SynchedEntityData.defineId(ConiglioMagichino.class, EntityDataSerializers.INT);
	/** La maglietta che indossa (vuoto = nessuna). */
	private static final EntityDataAccessor<ItemStack> DATA_MAGLIETTA = SynchedEntityData.defineId(ConiglioMagichino.class, EntityDataSerializers.ITEM_STACK);
	/** Sta agitando la bacchetta magica. */
	private static final EntityDataAccessor<Boolean> DATA_BACCHETTA = SynchedEntityData.defineId(ConiglioMagichino.class, EntityDataSerializers.BOOLEAN);

	// ---- solo lato server
	private int ticksFrase;
	private int ticksAllUovo = -1;
	private @Nullable UUID chiHaChiestoLUovo;
	private final long[] ultimaVolta = new long[FraseConiglio.values().length];
	private String ultimaChiave = "";
	private int prossimaChiacchiera = 20;
	private int assenza;
	private boolean statoNoto;
	private boolean eraBuio;
	private boolean pioveva;
	/** Il cappello dove deve fare la magia (null = nessuna magia in corso). */
	private @Nullable BlockPos cappello;
	/** -1 = sta ancora andando al cappello, poi conta i tick della magia. */
	private int ticksMagia = -1;
	private int ticksViaggio;
	private int magieFatte;
	private Magia.@Nullable Sorpresa prossimaSorpresa;

	// ---- solo lato client
	private int inizioFraseClient = -100_000;

	public ConiglioMagichino(final EntityType<? extends ConiglioMagichino> type, final Level level) {
		super(type, level);
		Arrays.fill(this.ultimaVolta, Long.MIN_VALUE / 2);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Animal.createAnimalAttributes()
			.add(Attributes.MAX_HEALTH, 20.0)
			.add(Attributes.MOVEMENT_SPEED, 0.3)
			.add(Attributes.FOLLOW_RANGE, 32.0);
	}

	@Override
	protected void registerGoals() {
		this.goalSelector.addGoal(1, new FloatGoal(this));
		this.goalSelector.addGoal(1, new FaiMagia());
		this.goalSelector.addGoal(2, new SitWhenOrderedToGoal(this));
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
		entityData.define(DATA_BACCHETTA, false);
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

	/** Chiamato dall'uovo appena prima di entrare nel mondo: se non hai ancora il cappello magico, te lo regala. */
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
			if (!haCappello(player)) {
				ItemStack regalo = new ItemStack(ModConiglio.CAPPELLO_MAGICO_ITEM);
				if (!player.getInventory().add(regalo) && this.level() instanceof ServerLevel level) {
					this.spawnAtLocation(level, regalo);
				}
				this.diciSalutando(FraseConiglio.REGALO, player.getName());
			} else {
				this.diciSalutando(FraseConiglio.SALUTO, player.getName(), this.getName());
			}
		}
	}

	private static boolean haCappello(final Player player) {
		return player.getInventory().contains(stack -> stack.is(ModConiglio.CAPPELLO_MAGICO_ITEM));
	}

	// ------------------------------------------------------------------ fumetto

	public void dici(final FraseConiglio frase, final Object... args) {
		this.parla(frase, GESTO_PARLA, args);
	}

	public void diciSalutando(final FraseConiglio frase, final Object... args) {
		this.parla(frase, GESTO_SALUTA, args);
	}

	private void parla(final FraseConiglio frase, final int gesto, final Object[] args) {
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

	// ------------------------------------------------------------------ magia

	public boolean agitaBacchetta() {
		return this.entityData.get(DATA_BACCHETTA);
	}

	/** Libero per una nuova magia (non ne sta gia' facendo una e non sta tornando nell'uovo). */
	public boolean puoFareMagia() {
		return this.cappello == null && this.ticksAllUovo < 0 && !this.isPassenger();
	}

	public boolean staFacendoMagia() {
		return this.cappello != null;
	}

	/** Quante magie ha fatto da quando e' nato (o da quando il mondo e' stato caricato). */
	public int magieFatte() {
		return this.magieFatte;
	}

	/** Per i test: la prossima magia fara' uscire proprio questa sorpresa. */
	public void prossimaSorpresa(final Magia.@Nullable Sorpresa sorpresa) {
		this.prossimaSorpresa = sorpresa;
	}

	/** Qualcuno ha messo per terra il cappello magico: ci va e fa la magia. */
	public void vaiAlCappello(final BlockPos pos) {
		this.cappello = pos.immutable();
		this.ticksMagia = -1;
		this.ticksViaggio = 0;
		this.dici(FraseConiglio.ARRIVO);
	}

	private boolean cappelloAncoraLi(final BlockPos pos) {
		return this.level().getBlockState(pos).is(ModConiglio.CAPPELLO_MAGICO);
	}

	/**
	 * Va al cappello, agita la bacchetta dicendo le parole magiche e... puff! Ne esce una sorpresa.
	 * Ha la precedenza su tutto (anche sullo stare seduto): finita la magia, se era seduto si risiede.
	 */
	private final class FaiMagia extends Goal {
		private boolean eraSeduto;

		FaiMagia() {
			this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
		}

		@Override
		public boolean canUse() {
			return ConiglioMagichino.this.cappello != null;
		}

		@Override
		public boolean requiresUpdateEveryTick() {
			return true;
		}

		@Override
		public void start() {
			ConiglioMagichino coniglio = ConiglioMagichino.this;
			this.eraSeduto = coniglio.isOrderedToSit();
			coniglio.setOrderedToSit(false);
			coniglio.setInSittingPose(false);
		}

		@Override
		public void stop() {
			ConiglioMagichino coniglio = ConiglioMagichino.this;
			coniglio.cappello = null;
			coniglio.ticksMagia = -1;
			coniglio.entityData.set(DATA_BACCHETTA, false);
			coniglio.navigation.stop();
			if (this.eraSeduto && coniglio.ticksAllUovo < 0) {
				coniglio.setOrderedToSit(true);
			}
		}

		@Override
		public void tick() {
			ConiglioMagichino coniglio = ConiglioMagichino.this;
			BlockPos pos = coniglio.cappello;
			if (pos == null || !(coniglio.level() instanceof ServerLevel level)) {
				return;
			}

			boolean sorpresaUscita = coniglio.ticksMagia > TICK_BACCHETTA;
			if (!sorpresaUscita && !coniglio.cappelloAncoraLi(pos)) {
				coniglio.dici(FraseConiglio.SPARITO);
				coniglio.cappello = null;
				return;
			}

			Vec3 centro = Vec3.atBottomCenterOf(pos);
			double dx = centro.x - coniglio.getX();
			double dz = centro.z - coniglio.getZ();
			double distanza = Math.sqrt(dx * dx + dz * dz);

			if (coniglio.ticksMagia < 0) {
				// sta ancora andando al cappello
				coniglio.ticksViaggio++;
				if (distanza > CappelloMagicoBlock.DISTANZA_CHIAMATA + 8.0) {
					coniglio.cappello = null;
					return;
				}
				if (distanza > 1.8 && coniglio.ticksViaggio < TICK_MAX_VIAGGIO) {
					if (coniglio.ticksViaggio % 10 == 1 || coniglio.navigation.isDone()) {
						coniglio.navigation.moveTo(centro.x, centro.y, centro.z, 1.25);
					}
					coniglio.getLookControl().setLookAt(centro.x, centro.y + 0.3, centro.z);
					return;
				}
				coniglio.ticksMagia = 0;
			}

			// la magia: fermo, girato verso il cappello
			coniglio.navigation.stop();
			coniglio.getLookControl().setLookAt(centro.x, centro.y + 0.4, centro.z, 30.0F, 30.0F);
			float verso = (float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90.0F;
			float rot = Mth.rotLerp(0.3F, coniglio.getYRot(), verso);
			coniglio.setYRot(rot);
			coniglio.yBodyRot = rot;

			int t = coniglio.ticksMagia++;
			if (t == 0) {
				coniglio.entityData.set(DATA_BACCHETTA, true);
				coniglio.dici(FraseConiglio.MAGIA);
				coniglio.playSound(SoundEvents.ILLUSIONER_CAST_SPELL, 0.8F, 1.4F);
			}
			if (t < TICK_BACCHETTA && t % 2 == 0) {
				// scintille che girano sopra il cappello
				double a = t * 0.45;
				level.sendParticles(ParticleTypes.WITCH, centro.x + Math.cos(a) * 0.45, centro.y + 0.75 + t * 0.012, centro.z + Math.sin(a) * 0.45, 1, 0.0, 0.0, 0.0, 0.0);
				level.sendParticles(ParticleTypes.ENCHANT, centro.x, centro.y + 0.9, centro.z, 3, 0.3, 0.3, 0.3, 0.4);
			}
			if (t == TICK_BACCHETTA) {
				Magia.Sorpresa sorpresa = coniglio.prossimaSorpresa != null ? coniglio.prossimaSorpresa : Magia.sceglie(level, pos, coniglio.random);
				coniglio.prossimaSorpresa = null;
				Magia.Risultato risultato = Magia.esegui(level, pos, sorpresa);
				coniglio.magieFatte++;
				if (risultato.sorpresa() == Magia.Sorpresa.OPS) {
					coniglio.dici(risultato.frase(), risultato.args());
				} else {
					coniglio.diciSalutando(risultato.frase(), risultato.args());
				}
			}
			if (t == TICK_BACCHETTA + 20) {
				coniglio.entityData.set(DATA_BACCHETTA, false);
			}
			if (t >= TICK_FINE_MAGIA) {
				coniglio.cappello = null;
			}
		}
	}

	// ------------------------------------------------------------------ comportamento

	@Override
	public void tick() {
		super.tick();
		if (this.level() instanceof ServerLevel level) {
			if (this.ticksFrase > 0) {
				if (this.ticksFrase == DURATA_FRASE) {
					this.playSound(SoundEvents.RABBIT_AMBIENT, 0.8F, 1.3F + this.random.nextFloat() * 0.3F);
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

			if (this.tickCount % 80 == 0 && this.getHealth() < this.getMaxHealth()) {
				this.heal(1.0F);
			}
		}
	}

	/** Una volta al secondo decide se c'e' qualcosa da dire. */
	private void pensa(final ServerLevel level) {
		boolean buio = level.isDarkOutside();
		boolean piove = level.isRainingAt(this.blockPosition().above());
		boolean diventaNotte = this.statoNoto && buio && !this.eraBuio;
		boolean iniziaPioggia = this.statoNoto && piove && !this.pioveva;
		this.eraBuio = buio;
		this.pioveva = piove;
		this.statoNoto = true;

		Player amico = this.getOwner() instanceof Player player && !player.isSpectator() ? player : null;
		boolean vicino = amico != null && this.distanceToSqr(amico) < 16 * 16;
		if (!vicino) {
			this.assenza++;
			return;
		}

		boolean eraLontano = this.assenza >= 120;
		this.assenza = 0;
		if (this.staParlando() || this.ticksAllUovo >= 0 || this.staFacendoMagia()) {
			return;
		}

		long now = level.getGameTime();
		Mob mostro = this.mostroVicino(level, amico);
		if (eraLontano) {
			this.diciSalutando(FraseConiglio.RITORNO, amico.getName());
		} else if (mostro != null && this.puo(FraseConiglio.PERICOLO, now, 500)) {
			this.dici(FraseConiglio.PERICOLO, mostro.getName());
		} else if (iniziaPioggia && this.puo(FraseConiglio.PIOGGIA, now, 2400)) {
			this.dici(FraseConiglio.PIOGGIA, amico.getName());
		} else if (diventaNotte && this.puo(FraseConiglio.NOTTE, now, 6000)) {
			this.dici(FraseConiglio.NOTTE, amico.getName());
		} else if (--this.prossimaChiacchiera <= 0) {
			this.dici(FraseConiglio.CHIACCHIERA, amico.getName());
			this.prossimaChiacchiera = 35 + this.random.nextInt(50);
		}
	}

	private boolean puo(final FraseConiglio frase, final long now, final int pausa) {
		return now - this.ultimaVolta[frase.ordinal()] >= pausa;
	}

	private @Nullable Mob mostroVicino(final ServerLevel level, final Player amico) {
		return level.getEntitiesOfClass(Mob.class, amico.getBoundingBox().inflate(10.0, 5.0, 10.0), m -> m instanceof Enemy && m.isAlive() && !m.isInvisible() && this.hasLineOfSight(m))
			.stream()
			.min(Comparator.comparingDouble(amico::distanceToSqr))
			.orElse(null);
	}

	@Override
	public InteractionResult mobInteract(final Player player, final InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		boolean server = !this.level().isClientSide();

		if (!this.isTame()) {
			// un coniglio senza amico (per esempio evocato con /summon) diventa amico di chi lo tocca
			if (server) {
				this.tame(player);
				this.diciSalutando(FraseConiglio.SALUTO, player.getName(), this.getName());
			}
			return InteractionResult.SUCCESS;
		}

		if (!this.isOwnedBy(player)) {
			if (server && !this.staParlando()) {
				LivingEntity amico = this.getOwner();
				this.diciSalutando(FraseConiglio.ESTRANEO, amico != null ? amico.getName() : Component.literal("?"));
			}
			return InteractionResult.SUCCESS;
		}

		if (this.ticksAllUovo >= 0 || this.staFacendoMagia()) {
			return InteractionResult.PASS;
		}

		if (stack.is(Items.CARROT) || stack.is(Items.GOLDEN_CARROT)) {
			if (server) {
				if (this.getHealth() < this.getMaxHealth()) {
					this.heal(stack.is(Items.GOLDEN_CARROT) ? 20.0F : 6.0F);
					stack.consume(1, player);
					this.dici(FraseConiglio.PAPPA);
					this.playSound(SoundEvents.GENERIC_EAT.value(), 0.8F, 1.3F);
					((ServerLevel) this.level()).sendParticles(ParticleTypes.HAPPY_VILLAGER, this.getX(), this.getY() + 0.8, this.getZ(), 8, 0.3, 0.3, 0.3, 0.0);
				} else {
					this.dici(FraseConiglio.SAZIO);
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
					this.diciSalutando(FraseConiglio.MAGLIETTA);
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
				this.diciSalutando(FraseConiglio.COLORE);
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
				this.diciSalutando(FraseConiglio.UOVO);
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
			this.dici(siede ? FraseConiglio.ASPETTA : FraseConiglio.ANDIAMO);
		}
		return InteractionResult.SUCCESS;
	}

	/** L'uovo che lo rimette in piedi, con il suo nome e il suo colore. */
	public ItemStack creaUovo() {
		ItemStack egg = new ItemStack(ModConiglio.UOVO_CONIGLIO);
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
			this.diciSalutando(FraseConiglio.NOME, name);
		}
	}

	@Override
	public boolean hurtServer(final ServerLevel level, final DamageSource source, final float damage) {
		Entity attacker = source.getEntity();
		if (attacker instanceof LivingEntity living && this.isOwnedBy(living)) {
			// il suo amico non puo' fargli male (succede spesso per sbaglio!)
			if (!this.staParlando()) {
				this.dici(FraseConiglio.COLPITO);
			}
			return false;
		}

		boolean hurt = super.hurtServer(level, source, damage);
		if (hurt && this.isAlive() && !this.staParlando() && this.puo(FraseConiglio.AHIA, level.getGameTime(), 60)) {
			this.dici(FraseConiglio.AHIA);
		}
		return hurt;
	}

	@Override
	public boolean causeFallDamage(final double fallDistance, final float damageModifier, final DamageSource damageSource) {
		return false;
	}

	/** Se si fa male sul serio lascia il suo uovo, cosi' si puo' rimettere in piedi. */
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
		return SoundEvents.RABBIT_HURT;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return SoundEvents.RABBIT_DEATH;
	}

	@Override
	protected void playStepSound(final BlockPos pos, final BlockState blockState) {
		this.playSound(blockState.getSoundType().getStepSound(), 0.1F, 1.3F);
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
