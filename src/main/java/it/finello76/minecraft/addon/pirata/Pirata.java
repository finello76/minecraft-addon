package it.finello76.minecraft.addon.pirata;

import it.finello76.minecraft.addon.nave.ModNave;
import it.finello76.minecraft.addon.nave.Nave;
import it.finello76.minecraft.addon.persona.Aspetto;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.goal.OpenDoorGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Un pirata. Casa sua e' il posto dove nasce: gira li' intorno, scaccia i mostri con la sciabola, di notte dorme nei letti
 * dell'isola o si siede intorno al falo'. Ogni tanto, di giorno, la ciurma sale su una nave con la bandiera dei pirati e
 * va a fare un giro in mare, poi torna all'isola (vedi {@link Ciurma}). Col giocatore e' amico.
 */
public class Pirata extends PathfinderMob {
	/** Quanto si allontana da casa quando gira per l'isola. */
	public static final int RAGGIO_CASA = 24;
	private static final int NESSUNO = -1;
	/** Come un giocatore. */
	private static final double VITA = 20.0;
	private static final int FRASI = 5;
	private static final int FRASI_IN_MARE = 4;

	private static final EntityDataAccessor<Integer> DATA_ASPETTO = SynchedEntityData.defineId(Pirata.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Boolean> DATA_SEDUTO = SynchedEntityData.defineId(Pirata.class, EntityDataSerializers.BOOLEAN);

	/** Tra quanti tick gli viene voglia di andare per mare. */
	private int vogliaDiMare;
	/** Il timone della nave dove lo hanno chiamato (null: nessuno). */
	private @Nullable BlockPos chiamata;
	/** E' lui che ha chiamato gli altri. */
	private boolean capo;
	private boolean chiestoDaUnGiocatore;
	/** E' arrivato piu' vicino che poteva alla nave. */
	private boolean pronto;
	/** Dove stava a terra prima di salire a bordo: ci torna quando la nave ormeggia. */
	private @Nullable Vec3 aTerra;
	private int primaDiScendere;
	/** Tick da quando e' finito in acqua: i saltelli contro uno scoglio o una fiancata non contano come esserne uscito. */
	private int inAcqua;
	/** Aspettando gli altri e' saltato sul ponte: se non si salpa piu', torna a terra. */
	private boolean sulPonte;
	private int ultimoColpo = -1000;
	/** Tick che restano per prendere il tesoro di un isolotto, e dov'e'. */
	private int missione;
	private @Nullable BlockPos bottinoDaPrendere;
	/** Il baule accanto a cui abita: con le sue monete costruisce la casa. */
	private @Nullable BlockPos tesoro;
	/** La casa dove ha lavorato: serve per scendere dai piani alti anche se il baule non c'e' piu'. */
	private CasaPirati.@Nullable Pianta casaMia;
	/** Il baule che ha visto luccicare e verso cui sta andando. */
	private @Nullable BlockPos caccia;
	/** I bauli dove a piedi non ci si arriva, e fino a quando lasciarli perdere. */
	private final java.util.Map<BlockPos, Long> rinunce = new java.util.HashMap<>();
	/** Il timone della nave con cui e' andato per mare l'ultima volta. */
	private @Nullable BlockPos laMiaNave;

	public Pirata(final EntityType<? extends Pirata> type, final Level level) {
		super(type, level);
		this.getNavigation().setCanOpenDoors(true);
		this.riposaDalMare(1200, 3600);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Mob.createMobAttributes()
			.add(Attributes.MAX_HEALTH, VITA)
			.add(Attributes.MOVEMENT_SPEED, 0.28)
			.add(Attributes.ATTACK_DAMAGE, 4.0)
			.add(Attributes.FOLLOW_RANGE, 32.0);
	}

	@Override
	protected void registerGoals() {
		this.goalSelector.addGoal(0, new FloatGoal(this));
		this.goalSelector.addGoal(0, new OpenDoorGoal(this, true));
		this.goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.1, false));
		this.goalSelector.addGoal(2, new AllaNave());
		this.goalSelector.addGoal(2, new ScendeDalTetto());
		this.goalSelector.addGoal(3, new Nanna());
		this.goalSelector.addGoal(3, new Costruisce());
		this.goalSelector.addGoal(4, new CacciaAlTesoro());
		this.goalSelector.addGoal(5, new IntornoAlFuoco());
		this.goalSelector.addGoal(6, new MoveTowardsRestrictionGoal(this, 0.9));
		this.goalSelector.addGoal(7, new WaterAvoidingRandomStrollGoal(this, 0.7));
		this.goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 8.0F));
		this.goalSelector.addGoal(9, new RandomLookAroundGoal(this));
		this.targetSelector.addGoal(1, new HurtByTargetGoal(this, Player.class, Pirata.class));
		this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Mob.class, true,
			(chi, level) -> chi instanceof Enemy && !(chi instanceof Creeper) && this.isWithinHome(chi.blockPosition())));
	}

	// ================================================================ aspetto

	@Override
	protected void defineSynchedData(final SynchedEntityData.Builder entityData) {
		super.defineSynchedData(entityData);
		entityData.define(DATA_ASPETTO, NESSUNO);
		entityData.define(DATA_SEDUTO, false);
	}

	/** Com'e' fatto (vedi {@link Aspetto}, che lo dipinge vestito da pirata). */
	public int getCodiceAspetto() {
		int c = this.entityData.get(DATA_ASPETTO);
		return c == NESSUNO ? this.getId() : c;
	}

	public void setCodiceAspetto(final int codice) {
		this.entityData.set(DATA_ASPETTO, codice);
	}

	/** Seduto per terra intorno al falo'. */
	public boolean isSeduto() {
		return this.entityData.get(DATA_SEDUTO);
	}

	@Override
	public @Nullable SpawnGroupData finalizeSpawn(
		final ServerLevelAccessor level, final DifficultyInstance difficulty, final EntitySpawnReason spawnReason, final @Nullable SpawnGroupData groupData
	) {
		SpawnGroupData r = super.finalizeSpawn(level, difficulty, spawnReason, groupData);
		// uno su tre col cappello (gli altri hanno la bandana), quasi tutti con la sciabola
		if (this.random.nextInt(3) == 0) {
			this.setItemSlot(EquipmentSlot.HEAD, new ItemStack(ModNave.CAPPELLO_PIRATA));
		}
		if (this.random.nextInt(4) != 0) {
			this.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SWORD));
		}
		return r;
	}

	// ================================================================ vita sull'isola

	@Override
	public void tick() {
		super.tick();
		if (!(this.level() instanceof ServerLevel level) || !this.isAlive()) {
			return;
		}
		if (this.entityData.get(DATA_ASPETTO) == NESSUNO) {
			this.setCodiceAspetto(Aspetto.aCaso(new Random(this.random.nextLong()), false) & 0x7FFFFFFF);
		}
		if (!this.hasHome() && !this.isLeashed() && !this.isPassenger() && this.onGround() && !this.isInWater()) {
			// casa e' dove nasce; portato al guinzaglio su un'altra isola, casa e' dove lo lasci
			this.setHomeTo(this.blockPosition(), RAGGIO_CASA);
		}
		this.volo.avanti();
		if (this.missione > 0) {
			this.missione--;
			this.getNavigation().stop();
			if (this.bottinoDaPrendere != null) {
				this.getLookControl().setLookAt(Vec3.atCenterOf(this.bottinoDaPrendere));
			}
			return;
		}
		if (this.isSleeping() && this.letto == null) {
			this.stopSleeping(); // il mondo si e' appena riaperto: si alza e, se e' ancora notte, torna a letto
		}
		if (this.tickCount % 60 == 0 && this.tickCount - this.ultimoColpo > 200 && this.getHealth() < this.getMaxHealth()) {
			this.heal(1.0F); // si riprende, ma solo quando nessuno lo colpisce piu'
		}
		if (!this.isPassenger() && !this.isNoAi()) {
			this.tornaATerra(level);
		}
	}

	/** Quanto prova a uscire dall'acqua a nuoto prima di farlo con un salto (di piu' di quanto nuota per un tesoro). */
	private static final int A_BAGNO = 160;
	/** Quanto lontano arriva con quel salto. */
	private static final int SALTO = 10;

	/** Sceso dalla nave (o caduto in mare) si ritrova all'asciutto, sull'isola. */
	private void tornaATerra(final ServerLevel level) {
		if (this.volo.attivo() || !this.isInWater() && (this.onGround() || this.onClimbable())) {
			this.inAcqua = 0;
		} else if (this.isInWater() || this.inAcqua > 0) {
			this.inAcqua++; // (a mezz'aria tra un saltello e l'altro e' ancora a bagno)
		}
		if (this.aTerra != null && ++this.primaDiScendere > 60) {
			if (!level.isPositionEntityTicking(BlockPos.containing(this.aTerra))) {
				return; // laggiu' il mondo e' fermo: aspetta che si avvicini un giocatore
			}
			Vec3 dove = this.aTerra;
			this.aTerra = null;
			this.primaDiScendere = 0;
			this.vaiAllAsciutto(dove);
		} else if (this.chiamata != null ? this.pronto && this.inAcqua > 20 : this.inAcqua > A_BAGNO) {
			this.inAcqua = 0;
			Vec3 riva = this.riva(level, this.position());
			if (riva != null) {
				this.sulPonte = this.chiamata != null;
				this.volo.salta(riva);
			} else if (this.chiamata == null && this.hasHome() && level.isPositionEntityTicking(this.getHomePosition())) {
				Vec3 casa = this.riva(level, Vec3.atBottomCenterOf(this.getHomePosition()));
				if (casa != null) {
					this.vaiAllAsciutto(casa);
				}
			}
		}
	}

	private void vaiAllAsciutto(final Vec3 dove) {
		this.inAcqua = 0;
		this.teleportTo(dove.x, dove.y, dove.z);
		this.getNavigation().stop();
	}

	/**
	 * Il posto all'asciutto piu' comodo intorno a {@code centro} (null: solo acqua): la riva, un molo e, per chi sta
	 * aspettando di salpare, il ponte della nave. Non una stanza chiusa dietro un muro.
	 */
	private @Nullable Vec3 riva(final ServerLevel level, final Vec3 centro) {
		BlockPos qui = BlockPos.containing(centro);
		Vec3 occhi = centro.add(0.0, 1.6, 0.0);
		BlockPos migliore = null;
		double punti = Double.MAX_VALUE;
		for (BlockPos pos : BlockPos.betweenClosed(qui.offset(-SALTO, -1, -SALTO), qui.offset(SALTO, 5, SALTO))) {
			double p = Math.sqrt(pos.distToCenterSqr(centro)) + Math.max(0, pos.getY() - qui.getY()) + this.random.nextDouble() * 1.5;
			if (this.chiamata != null) {
				p += Math.sqrt(pos.distSqr(this.chiamata)) * 0.5;
			}
			if (p >= punti || !inPiedi(level, pos)) {
				continue;
			}
			if (this.chiamata == null && ModNave.SCAFO.contains(level.getBlockState(pos.below()).getBlock())) {
				p += 8.0; // su una nave solo se di terra non ce n'e'
			}
			if (p < punti && (level.canSeeSky(pos) || level.clip(new net.minecraft.world.level.ClipContext(occhi, Vec3.atCenterOf(pos.above()),
				net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, this)).getType() == net.minecraft.world.phys.HitResult.Type.MISS)) {
				punti = p;
				migliore = pos.immutable();
			}
		}
		return migliore == null ? null : piedi(level, migliore);
	}

	@Override
	protected void customServerAiStep(final ServerLevel level) {
		super.customServerAiStep(level);
		if (this.missione > 0) {
			return;
		}
		if ((this.tickCount + this.getId()) % 40 == 0 && !this.isPassenger() && this.hasHome() && !this.isLeashed() && this.chiamata == null && !this.isSleeping() && this.cantiere(level) == null) {
			this.caccia = level.isBrightOutside() ? Tesoro.cercaAPiedi(level, this) : null;
		}
		if (this.isPassenger() || this.chiamata != null || !this.hasHome() || this.isLeashed() || --this.vogliaDiMare > 0) {
			return;
		}
		this.riposaDalMare(1200, 2400); // se adesso non si puo', ci ripensa piu' tardi
		if (level.isBrightOutside() && this.getTarget() == null && this.cantiere(level) == null) {
			Ciurma.chiama(level, this, null);
		}
	}

	private void riposaDalMare(final int minimo, final int massimo) {
		this.vogliaDiMare = Mth.nextInt(this.random, minimo, massimo);
	}

	/** In creativa, accovacciato, un colpo solo lo manda via. */
	@Override
	public boolean hurtServer(final ServerLevel level, final DamageSource source, final float damage) {
		this.ultimoColpo = this.tickCount;
		if (source.getDirectEntity() instanceof Player player && player.hasInfiniteMaterials() && player.isShiftKeyDown()) {
			level.sendParticles(ParticleTypes.POOF, this.getX(), this.getY() + 1.0, this.getZ(), 20, 0.3, 0.6, 0.3, 0.02);
			this.discard();
			return true;
		}
		return super.hurtServer(level, source, damage);
	}

	/** Sono abituati ai salti: dagli alberi della nave e dai tetti non si fanno male. */
	@Override
	public boolean causeFallDamage(final double fallDistance, final float damageModifier, final DamageSource damageSource) {
		return false;
	}

	/** Mentre salta da un piano all'altro non soffoca se sfiora un muro. */
	@Override
	public boolean isInWall() {
		return !this.volo.attivo() && super.isInWall();
	}

	@Override
	public boolean removeWhenFarAway(final double distSqr) {
		return false;
	}

	@Override
	public boolean requiresCustomPersistence() {
		return true;
	}

	@Override
	protected void addAdditionalSaveData(final ValueOutput output) {
		super.addAdditionalSaveData(output);
		output.putInt("Aspetto", this.entityData.get(DATA_ASPETTO));
		output.storeNullable("a_terra", Vec3.CODEC, this.aTerra);
		output.storeNullable("tesoro", BlockPos.CODEC, this.tesoro);
		output.storeNullable("casa_mia", CasaPirati.Pianta.CODEC, this.casaMia);
		output.storeNullable("nave", BlockPos.CODEC, this.laMiaNave);
	}

	@Override
	protected void readAdditionalSaveData(final ValueInput input) {
		super.readAdditionalSaveData(input);
		// i pirati nati con la prima versione avevano il doppio della vita
		this.getAttribute(Attributes.MAX_HEALTH).setBaseValue(VITA);
		this.setHealth(Math.min(this.getHealth(), (float) VITA));
		this.setCodiceAspetto(input.getIntOr("Aspetto", NESSUNO));
		this.aTerra = input.read("a_terra", Vec3.CODEC).orElse(null);
		this.tesoro = input.read("tesoro", BlockPos.CODEC).orElse(null);
		this.casaMia = input.read("casa_mia", CasaPirati.Pianta.CODEC).orElse(null);
		this.laMiaNave = input.read("nave", BlockPos.CODEC).orElse(null);
	}

	@Override
	protected SoundEvent getHurtSound(final DamageSource source) {
		return SoundEvents.PLAYER_HURT;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return SoundEvents.PLAYER_DEATH;
	}

	// ================================================================ parlare

	/** Clic destro: "Si salpa!" (o ti spiega che cosa manca). In mare fa due chiacchiere. */
	@Override
	protected InteractionResult mobInteract(final Player player, final InteractionHand hand) {
		if (hand != InteractionHand.MAIN_HAND || player.getItemInHand(hand).is(Items.LEAD)) {
			return InteractionResult.PASS;
		}
		if (this.level() instanceof ServerLevel level) {
			if (this.getVehicle() instanceof Nave) {
				this.dice(player, "pirata.in_mare." + (1 + this.random.nextInt(FRASI_IN_MARE)));
			} else if (this.isLeashed() || !this.hasHome()) {
				this.dice(player, "pirata.ciao." + (1 + this.random.nextInt(FRASI)));
			} else if (this.cantiere(level) instanceof BauleDelTesoroBlockEntity baule) {
				player.sendOverlayMessage(Component.translatable(baule.cubi() > 0 ? "pirata.tesoro.lavori" : "pirata.tesoro.finite_monete", baule.casa().mancano()));
			} else if (this.caccia != null) {
				this.dice(player, "pirata.tesoro.caccia");
			} else {
				Ciurma.Esito esito = Ciurma.chiama(level, this, player);
				// senza nave intorno a volte saluta soltanto
				this.dice(player, esito == Ciurma.Esito.NIENTE_NAVE && this.random.nextBoolean()
					? "pirata.ciao." + (1 + this.random.nextInt(FRASI)) : "pirata.salpa." + esito.name().toLowerCase(Locale.ROOT));
			}
		}
		return InteractionResult.SUCCESS;
	}

	private void dice(final Player player, final String chiave) {
		player.sendOverlayMessage(Component.translatable(chiave));
		if (!this.isSleeping()) {
			this.getLookControl().setLookAt(player);
		}
	}

	// ================================================================ il tesoro

	public @Nullable BlockPos laMiaNave() {
		return this.laMiaNave;
	}

	void laMiaNave(final BlockPos timone) {
		this.laMiaNave = timone.immutable();
	}

	/** Il baule con i lavori in corso per cui lavora (null: non sta costruendo niente). */
	public @Nullable BauleDelTesoroBlockEntity cantiere(final ServerLevel level) {
		if (this.tesoro == null || !level.isLoaded(this.tesoro)) {
			return null;
		}
		if (!(level.getBlockEntity(this.tesoro) instanceof BauleDelTesoroBlockEntity baule)) {
			this.tesoro = null; // il baule non c'e' piu'
			return null;
		}
		return baule.casa() == null ? null : baule;
	}

	public @Nullable BlockPos tesoro() {
		return this.tesoro;
	}

	/** Sta prendendo il tesoro di un isolotto, con la nave che aspetta. */
	boolean inMissione() {
		return this.missione > 0;
	}

	@Nullable BlockPos bottinoDaPrendere() {
		return this.bottinoDaPrendere;
	}

	/** Salta giu' dalla nave accanto al baule; per tanti tick non pensa ad altro. */
	void sbarcaPerIlTesoro(final ServerLevel level, final BlockPos baule, final int tick) {
		Vec3 qui = this.position();
		this.missione = tick;
		this.bottinoDaPrendere = baule;
		this.stopRiding();
		this.setPos(qui);
		this.volo.salta(Tesoro.accanto(level, baule, this.random));
	}

	void saltaABordo(final Vec3 ponte) {
		this.volo.salta(ponte);
	}

	void fineMissione() {
		this.missione = 0;
		this.bottinoDaPrendere = null;
		this.primaDiScendere = 0;
	}

	/** La grotta della ciurma (null: non ce l'hanno). */
	@Nullable Grotta grotta(final ServerLevel level) {
		return this.tesoro != null && level.isLoaded(this.tesoro) && level.getBlockEntity(this.tesoro) instanceof BauleDelTesoroBlockEntity baule ? baule.grotta() : null;
	}

	/** Da adesso casa sua e' accanto al tesoro. */
	public void abitaAlTesoro(final BlockPos baule) {
		this.tesoro = baule.immutable();
		this.setHomeTo(baule, RAGGIO_CASA);
	}

	/** Dalla nave ha visto il tesoro: ci va subito, oppure (il timoniere) quando ha riportato la nave all'ormeggio. */
	void traslocaAlTesoro(final ServerLevel level, final BlockPos baule, final boolean subito) {
		this.abitaAlTesoro(baule);
		this.aTerra = Tesoro.accanto(level, baule, this.random);
		this.primaDiScendere = 0;
		if (subito) {
			this.stopRiding();
			this.teleportTo(this.aTerra.x, this.aTerra.y, this.aTerra.z);
			this.aTerra = null;
			this.getNavigation().stop();
		}
	}

	/** Sa costruire adesso: e' giorno, ci sono le monete e non ha altro da fare. */
	private boolean puoCostruire() {
		return this.level() instanceof ServerLevel level && level.isBrightOutside() && this.missione == 0 && this.chiamata == null && !this.isPassenger() && !this.isLeashed()
			&& this.getTarget() == null && this.cantiere(level) instanceof BauleDelTesoroBlockEntity baule && baule.cubi() > 0;
	}

	/**
	 * I passi che a piedi non si possono fare: salire e scendere la scala a pioli e saltare su un muro o sul tetto. Una
	 * volta cominciati si finiscono sempre, qualunque cosa succeda, cosi' nessuno resta a mezz'aria.
	 */
	private final class Volo {
		private record Tappa(Vec3 meta, double arco, int durata) {
		}

		private final java.util.ArrayDeque<Tappa> tappe = new java.util.ArrayDeque<>();
		private Vec3 da = Vec3.ZERO;
		private int tempo;

		boolean attivo() {
			return !this.tappe.isEmpty();
		}

		/** Un salto ad arco. */
		void salta(final Vec3 meta) {
			double lungo = Pirata.this.position().distanceTo(meta);
			this.aggiungi(new Tappa(meta, 0.8 + Math.max(0.0, Pirata.this.getY() - meta.y) * 0.1, 8 + (int) (lungo * 1.6)));
		}

		/** Un passo dritto (sulla scala a pioli). */
		void passo(final Vec3 da, final Vec3 meta) {
			this.aggiungi(new Tappa(meta, 0.0, Math.max(3, (int) (da.distanceTo(meta) / 0.13))));
		}

		private void aggiungi(final Tappa tappa) {
			if (this.tappe.isEmpty()) {
				this.da = Pirata.this.position();
				this.tempo = 0;
			}
			this.tappe.add(tappa);
			Pirata.this.getNavigation().stop();
		}

		void avanti() {
			Tappa tappa = this.tappe.peek();
			if (tappa == null) {
				return;
			}
			if (Pirata.this.isPassenger() || Pirata.this.isSleeping()) {
				this.tappe.clear();
				return;
			}
			double t = Math.min(1.0, (double) ++this.tempo / tappa.durata());
			Vec3 qui = this.da.lerp(tappa.meta(), t).add(0.0, Math.sin(t * Math.PI) * tappa.arco(), 0.0);
			Pirata.this.setPos(qui);
			Pirata.this.setDeltaMovement(Vec3.ZERO);
			Pirata.this.resetFallDistance();
			if (t >= 1.0) {
				this.tappe.poll();
				this.da = tappa.meta();
				this.tempo = 0;
			}
		}
	}

	private final Volo volo = new Volo();
	/** Dove sta lavorando (la casella dei piedi) e quale cubo vuole mettere: gli altri si mettono un po' piu' in la'. */
	private @Nullable BlockPos postoDiLavoro;
	private @Nullable BlockPos bersaglio;
	/** La casella a terra dove sta scendendo. */
	private @Nullable BlockPos versoTerra;

	/** Dove sta lavorando (null: da nessuna parte). */
	public @Nullable BlockPos postoDiLavoro() {
		return this.postoDiLavoro;
	}

	/** Ci si puo' stare in piedi. */
	private static boolean inPiedi(final ServerLevel level, final BlockPos pos) {
		var qui = level.getBlockState(pos).getCollisionShape(level, pos); // (un tappeto non da' fastidio)
		return (qui.isEmpty() || qui.max(net.minecraft.core.Direction.Axis.Y) < 0.2) && level.getFluidState(pos).isEmpty()
			&& level.getBlockState(pos.above()).getCollisionShape(level, pos.above()).isEmpty()
			&& !level.getBlockState(pos.below()).getCollisionShape(level, pos.below()).isEmpty();
	}

	private static Vec3 piedi(final ServerLevel level, final BlockPos pos) {
		double sotto = level.getBlockState(pos.below()).getCollisionShape(level, pos.below()).max(net.minecraft.core.Direction.Axis.Y);
		return Vec3.atBottomCenterOf(pos).add(0.0, Math.min(0.0, sotto - 1.0), 0.0);
	}

	/** E' proprio dove va messo un cubo: si sposta di un passo. */
	void scansati(final ServerLevel level, final CasaPirati casa) {
		if (this.volo.attivo()) {
			return;
		}
		List<BlockPos> cubi = casa.daMettere();
		BlockPos qui = this.blockPosition();
		BlockPos migliore = null;
		for (BlockPos pos : BlockPos.betweenClosed(qui.offset(-4, -1, -4), qui.offset(4, 2, 4))) {
			if (inPiedi(level, pos) && !cubi.contains(pos) && !cubi.contains(pos.above()) && (migliore == null || pos.distSqr(qui) < migliore.distSqr(qui))) {
				migliore = pos.immutable();
			}
		}
		this.postoDiLavoro = null;
		this.volo.salta(piedi(level, migliore != null ? migliore : casa.pianta().porta()));
	}

	/** Una casella libera davanti alla casa dove scendere: ognuno la sua, non uno sull'altro. */
	private BlockPos postoATerra(final ServerLevel level, final CasaPirati.Pianta pianta) {
		BlockPos porta = pianta.porta();
		List<Pirata> altri = level.getEntitiesOfClass(Pirata.class, new net.minecraft.world.phys.AABB(porta).inflate(12.0), p -> p != this);
		BlockPos migliore = porta;
		double punti = Double.MAX_VALUE;
		for (BlockPos pos : BlockPos.betweenClosed(porta.offset(-5, -1, -5), porta.offset(5, 1, 5))) {
			if (pianta.scatola().isInside(pos) || !inPiedi(level, pos) || piano(pianta, pos) != 0) {
				continue;
			}
			double p = pos.distSqr(porta) + this.random.nextDouble() * 6.0;
			for (Pirata altro : altri) {
				p += altro.distanceToSqr(Vec3.atBottomCenterOf(pos)) < 4.0 || altro.versoTerra != null && altro.versoTerra.closerThan(pos, 2.0) ? 100.0 : 0.0;
			}
			if (p < punti) {
				punti = p;
				migliore = pos.immutable();
			}
		}
		return migliore;
	}

	/** Il tetto e tutto quello che non e' un piano della casa. */
	private static final int SUL_TETTO = 99;

	/** A che piano e' chi ha i piedi in {@code pos}: 0 per terra, 1 e 2 i piani di sopra. */
	private static int piano(final CasaPirati.Pianta pianta, final BlockPos pos) {
		if (pos.getY() <= pianta.piedi(0) + 1 || !pianta.dentro(pos)) {
			return 0;
		}
		int sopra = pos.getY() - pianta.piedi(0);
		return sopra % 4 == 0 && sopra / 4 < pianta.piani() ? sopra / 4 : SUL_TETTO;
	}

	/** Un passo verso {@code meta}: a piedi se e' allo stesso piano, se no per la scala a pioli o saltando. */
	private void vaiVerso(final ServerLevel level, final CasaPirati.Pianta pianta, final BlockPos meta, final int tempo) {
		BlockPos qui = this.blockPosition();
		int mio = piano(pianta, qui);
		int suo = piano(pianta, meta);
		// per il tetto si passa dall'ultimo piano, se c'e' la scala
		int passaggio = suo == SUL_TETTO ? pianta.piani() - 1 : suo;
		if (mio != SUL_TETTO && mio != passaggio && pianta.scalaFino(level, Math.max(mio, passaggio))) {
			BlockPos scala = pianta.scala().atY(pianta.piedi(mio));
			BlockPos davanti = scala.relative(pianta.davanti());
			if (qui.equals(davanti) || qui.equals(scala) || tempo > 60) {
				Vec3 giu = Vec3.atBottomCenterOf(scala);
				Vec3 su = Vec3.atBottomCenterOf(scala.atY(pianta.piedi(passaggio)));
				Vec3 fuori = Vec3.atBottomCenterOf(davanti.atY(pianta.piedi(passaggio)));
				if (tempo > 60 && !qui.closerThan(scala, 3.0)) {
					this.volo.salta(Vec3.atBottomCenterOf(davanti));
				}
				this.volo.passo(this.position(), giu);
				this.volo.passo(giu, su);
				this.volo.passo(su, fuori);
				float verso = pianta.davanti().getOpposite().toYRot();
				this.setYRot(verso);
				this.setYBodyRot(verso);
				this.setYHeadRot(verso);
			} else if (tempo % 10 == 0) {
				this.getNavigation().moveTo(davanti.getX() + 0.5, davanti.getY(), davanti.getZ() + 0.5, 1.0);
			}
			return;
		}
		double dx = meta.getX() + 0.5 - this.getX();
		double dz = meta.getZ() + 0.5 - this.getZ();
		if (dx * dx + dz * dz > 144.0) {
			// e' ancora lontano: ci va a piedi, e se proprio non trova la strada si ritrova davanti alla porta
			// (se e' gia' alla porta e il posto e' in mezzo al mare, su uno scoglio o su una nave, ci va con un gran salto)
			if (tempo > 100) {
				if (this.blockPosition().closerThan(pianta.porta(), 4.0)) {
					this.volo.salta(piedi(level, meta));
				} else {
					Vec3 porta = Vec3.atBottomCenterOf(pianta.porta());
					this.teleportTo(porta.x, porta.y, porta.z);
				}
			} else if (tempo % 10 == 0) {
				this.getNavigation().moveTo(meta.getX() + 0.5, meta.getY(), meta.getZ() + 0.5, 1.1);
			}
			return;
		}
		if (Math.abs(meta.getY() - this.getY()) > 1.3 || tempo > 50) {
			this.volo.salta(piedi(level, meta));
		} else if (tempo % 10 == 0) {
			this.getNavigation().moveTo(meta.getX() + 0.5, meta.getY(), meta.getZ() + 0.5, 1.0);
		}
	}

	/**
	 * Costruisce la casa: ognuno si sceglie il suo pezzo, un po' lontano dagli altri, ci va (anche su per la scala e sul
	 * tetto) e mette i cubi a portata di mano, uno ogni mezzo secondo.
	 */
	private final class Costruisce extends Goal {
		private static final int OGNI = 10;
		/** Fin dove arriva con le mani: di lato, in su e in giu'. */
		private static final double BRACCIO = 4.0;
		private static final int IN_SU = 4;
		private static final int IN_GIU = 2;
		private int tempo;
		/** Tick dall'ultimo posto scelto. */
		private int cammino;
		private int riposo;

		Costruisce() {
			this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.JUMP, Goal.Flag.LOOK));
		}

		@Override
		public boolean canUse() {
			return Pirata.this.puoCostruire();
		}

		@Override
		public boolean requiresUpdateEveryTick() {
			return true;
		}

		@Override
		public void start() {
			this.tempo = Pirata.this.random.nextInt(OGNI);
			this.cammino = 0;
			Pirata.this.postoDiLavoro = null;
		}

		@Override
		public void tick() {
			ServerLevel level = (ServerLevel) Pirata.this.level();
			BauleDelTesoroBlockEntity baule = Pirata.this.cantiere(level);
			CasaPirati casa = baule == null ? null : baule.casa();
			if (casa == null) {
				return;
			}
			Pirata.this.casaMia = casa.pianta();
			if (Pirata.this.volo.attivo()) {
				return;
			}
			this.tempo++;
			BlockPos posto = Pirata.this.postoDiLavoro;
			if (posto == null) {
				if (this.riposo > 0) {
					this.riposo--;
				} else if (this.tempo % 5 == 0) {
					this.scegliPosto(level, casa);
				}
				return;
			}
			if (Pirata.this.position().distanceToSqr(Vec3.atBottomCenterOf(posto)) > 0.7) {
				if (this.cammino > 200 || !inPiedi(level, posto)) {
					Pirata.this.postoDiLavoro = null; // non ci si arriva: un altro posto
				} else {
					Pirata.this.vaiVerso(level, casa.pianta(), posto, this.cammino++);
				}
				return;
			}
			Pirata.this.getNavigation().stop();
			if (this.tempo % OGNI != 0) {
				return;
			}
			BlockPos pos = this.aPortata(level, casa);
			if (pos == null) {
				Pirata.this.postoDiLavoro = null; // qui ha finito: va da un'altra parte
				return;
			}
			Pirata.this.bersaglio = pos;
			BlockState cubo = casa.cubo(pos);
			this.mostra(cubo.is(Bozza.MAPPA) ? Items.FILLED_MAP : cubo.isAir() ? Items.IRON_PICKAXE : cubo.getBlock().asItem());
			Pirata.this.getLookControl().setLookAt(Vec3.atCenterOf(pos));
			BauleDelTesoroBlockEntity.Colpo colpo = baule.costruisci(level, pos);
			// a scavare si fa presto: una picconata ne porta via parecchi
			for (int n = 0; n < 7 && CasaPirati.gratis(cubo) && colpo == BauleDelTesoroBlockEntity.Colpo.MESSO; n++) {
				BlockPos altro = this.aPortata(level, casa);
				if (altro == null || !CasaPirati.gratis(casa.cubo(altro))) {
					break;
				}
				colpo = baule.costruisci(level, altro);
			}
			if (colpo == BauleDelTesoroBlockEntity.Colpo.MESSO || colpo == BauleDelTesoroBlockEntity.Colpo.FINITA) {
				Pirata.this.swing(InteractionHand.OFF_HAND, net.minecraft.world.item.component.SwingAnimation.DEFAULT, true);
			}
			if (colpo == BauleDelTesoroBlockEntity.Colpo.FINITA) {
				Tesoro.finita(level, baule.getBlockPos(), casa);
			}
		}

		private boolean arriva(final BlockPos piedi, final BlockPos cubo) {
			double dx = cubo.getX() - piedi.getX();
			double dz = cubo.getZ() - piedi.getZ();
			int dy = cubo.getY() - piedi.getY();
			return dx * dx + dz * dz <= BRACCIO * BRACCIO && dy <= IN_SU && dy >= -IN_GIU;
		}

		/** Il cubo da mettere piu' vicino, tra quelli che arriva a mettere da qui (non dove c'e' lui o un altro). */
		private @Nullable BlockPos aPortata(final ServerLevel level, final CasaPirati casa) {
			BlockPos qui = Pirata.this.postoDiLavoro;
			BlockPos migliore = null;
			for (BlockPos pos : casa.daMettere()) {
				if (this.arriva(qui, pos) && !pos.equals(qui) && !pos.equals(qui.above()) && (migliore == null || pos.distSqr(qui) < migliore.distSqr(qui))) {
					migliore = pos;
				}
			}
			return migliore;
		}

		private List<Pirata> altri(final ServerLevel level) {
			return level.getEntitiesOfClass(Pirata.class, Pirata.this.getBoundingBox().inflate(40.0),
				p -> p != Pirata.this && p.postoDiLavoro != null && java.util.Objects.equals(p.tesoro, Pirata.this.tesoro));
		}

		/** Sceglie il prossimo cubo (vicino a lui e lontano da dove lavorano gli altri) e dove mettersi per metterlo. */
		private void scegliPosto(final ServerLevel level, final CasaPirati casa) {
			List<Pirata> altri = this.altri(level);
			List<BlockPos> cubi = casa.daMettere();
			BlockPos cubo = null;
			double punti = Double.MAX_VALUE;
			for (BlockPos pos : cubi) {
				double p = Math.sqrt(pos.distToCenterSqr(Pirata.this.position()));
				for (Pirata altro : altri) {
					double lontano = Math.sqrt(pos.distSqr(altro.postoDiLavoro));
					p += lontano < 6.0 ? (6.0 - lontano) * 4.0 : 0.0;
				}
				if (p < punti) {
					punti = p;
					cubo = pos;
				}
			}
			if (cubo == null) {
				return;
			}
			BlockPos posto = this.dovePerMettere(level, casa.pianta(), cubo, cubi, altri);
			this.cammino = 0;
			Pirata.this.bersaglio = cubo;
			if (posto != null) {
				Pirata.this.postoDiLavoro = posto;
			} else if (!altri.isEmpty() && this.dovePerMettere(level, casa.pianta(), cubo, cubi, List.of()) != null) {
				this.riposo = 20; // c'e' gia' gente: aspetta un attimo il suo turno invece di ammucchiarsi
			} else if (Pirata.this.distanceToSqr(Vec3.atCenterOf(cubo)) > 256.0 && !Pirata.this.blockPosition().closerThan(casa.pianta().porta(), 5.0)) {
				Pirata.this.postoDiLavoro = casa.pianta().porta(); // e' lontano: intanto si avvicina
			} else {
				// li' vicino non c'e' dove stare: lo si mette allungandosi da dove si e'
				if (Pirata.this.cantiere(level) instanceof BauleDelTesoroBlockEntity baule && this.tempo % OGNI == 0
					&& baule.costruisci(level, cubo) == BauleDelTesoroBlockEntity.Colpo.FINITA) {
					Tesoro.finita(level, baule.getBlockPos(), casa);
				}
			}
		}

		private @Nullable BlockPos dovePerMettere(final ServerLevel level, final CasaPirati.Pianta pianta, final BlockPos cubo, final List<BlockPos> cubi, final List<Pirata> altri) {
			boolean tetto = cubo.getY() >= pianta.cima();
			int giusta = Math.max(cubo.getY() - 1, pianta.piedi(0));
			java.util.Set<BlockPos> occupati = new java.util.HashSet<>(cubi);
			BlockPos migliore = null;
			double punti = Double.MAX_VALUE;
			for (BlockPos pos : BlockPos.betweenClosed(cubo.offset(-4, -IN_SU, -4), cubo.offset(4, IN_GIU, 4))) {
				if (!this.arriva(pos, cubo) || occupati.contains(pos) || occupati.contains(pos.above()) || !inPiedi(level, pos)) {
					continue;
				}
				// muri e pavimenti si fanno stando ai piani, il tetto anche dal tetto
				if (!tetto && piano(pianta, pos) == SUL_TETTO) {
					continue;
				}
				double p = Math.abs(pos.getY() - giusta) * 3.0 + Math.abs(Math.sqrt(pos.distSqr(cubo)) - 2.0) + Math.sqrt(pos.distToCenterSqr(Pirata.this.position())) * 0.3;
				boolean affollato = false;
				for (Pirata altro : altri) {
					double lontano = Math.sqrt(pos.distSqr(altro.postoDiLavoro));
					affollato |= lontano < 2.0;
					p += lontano < 3.0 ? 20.0 : lontano < 5.0 ? 4.0 : 0.0;
				}
				if (!affollato && p < punti) {
					punti = p;
					migliore = pos.immutable();
				}
			}
			return migliore;
		}

		/** Tiene in mano il cubo che sta per mettere. */
		private void mostra(final net.minecraft.world.item.Item cubo) {
			if (!Pirata.this.getOffhandItem().is(cubo)) {
				Pirata.this.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(cubo));
				Pirata.this.setDropChance(EquipmentSlot.OFFHAND, 0.0F);
			}
		}

		@Override
		public void stop() {
			Pirata.this.setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
			Pirata.this.getNavigation().stop();
			Pirata.this.postoDiLavoro = null;
			Pirata.this.bersaglio = null;
		}
	}

	/** A questo baule a piedi non ci e' arrivato: per un po' lo lascia perdere. */
	boolean haRinunciato(final BlockPos baule) {
		return this.rinunce.getOrDefault(baule, 0L) > this.level().getGameTime();
	}

	/** Ha visto un baule del tesoro: ci va a piedi. Se non ci arriva (e' su un'altra isola) rinuncia, e lo cercheranno con la nave. */
	private final class CacciaAlTesoro extends Goal {
		/** Tick senza avvicinarsi (magari sta girando intorno a una baia) prima di rinunciare. */
		private static final int PAZIENZA = 400;
		/** Un ruscello si passa a nuoto; se il mare e' largo ci si va con la nave. */
		private static final int A_NUOTO = 100;
		private double migliore;
		private int fermo;

		CacciaAlTesoro() {
			this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
		}

		@Override
		public boolean canUse() {
			return Pirata.this.caccia != null && Pirata.this.chiamata == null && !Pirata.this.isPassenger() && !Pirata.this.isLeashed() && Pirata.this.getTarget() == null
				&& !Pirata.this.volo.attivo() && Pirata.this.level().isBrightOutside();
		}

		@Override
		public boolean requiresUpdateEveryTick() {
			return true;
		}

		@Override
		public void start() {
			this.migliore = Double.MAX_VALUE;
			this.fermo = 0;
		}

		@Override
		public void tick() {
			BlockPos baule = Pirata.this.caccia;
			if (baule == null || !(Pirata.this.level() instanceof ServerLevel level)) {
				return;
			}
			Pirata.this.getLookControl().setLookAt(Vec3.atCenterOf(baule));
			double dx = baule.getX() + 0.5 - Pirata.this.getX();
			double dz = baule.getZ() + 0.5 - Pirata.this.getZ();
			double distanza = Math.sqrt(dx * dx + dz * dz);
			if (distanza <= Tesoro.VICINO) {
				Pirata.this.caccia = null;
				Tesoro.arriva(level, Pirata.this, baule);
				return;
			}
			if (Pirata.this.inAcqua > A_NUOTO) {
				this.fermo = PAZIENZA;
			} else if (distanza < this.migliore - 0.5) {
				this.migliore = distanza;
				this.fermo = 0;
			}
			if (++this.fermo > PAZIENZA) {
				Pirata.this.caccia = null;
				Pirata.this.rinunce.put(baule, level.getGameTime() + 6000L);
				return;
			}
			if (this.fermo % 20 == 0 && (this.fermo > 0 || Pirata.this.getNavigation().isDone())) {
				Pirata.this.getNavigation().moveTo(baule.getX() + 0.5, baule.getY(), baule.getZ() + 0.5, 1.1);
			}
		}

		@Override
		public void stop() {
			Pirata.this.getNavigation().stop();
		}
	}

	/** Finito di lavorare (o venuta la notte) chi e' in alto torna giu': dai piani per la scala, dal tetto con un salto. */
	private final class ScendeDalTetto extends Goal {
		private int cammino;
		private CasaPirati.@Nullable Pianta pianta;
		private @Nullable BlockPos arrivo;
		/** Tick passati a camminare una volta a terra. */
		private int aTerra;

		ScendeDalTetto() {
			this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.JUMP));
		}

		@Override
		public boolean canUse() {
			this.pianta = Pirata.this.casaMia;
			return this.pianta != null && !Pirata.this.isPassenger() && !Pirata.this.isSleeping() && !Pirata.this.isLeashed() && !Pirata.this.volo.attivo()
				&& !Pirata.this.puoCostruire() && piano(this.pianta, Pirata.this.blockPosition()) != 0;
		}

		@Override
		public boolean requiresUpdateEveryTick() {
			return true;
		}

		@Override
		public void start() {
			this.cammino = 0;
			this.arrivo = null;
			this.aTerra = 0;
		}

		@Override
		public boolean canContinueToUse() {
			return Pirata.this.volo.attivo() || this.canUse() || !Pirata.this.puoCostruire() && !this.arrivato();
		}

		/** Sceso dalla scala si toglie di li', se no chi scende dopo gli finisce addosso. */
		private boolean arrivato() {
			return this.arrivo == null || this.aTerra > 120 || this.arrivo.closerToCenterThan(Pirata.this.position(), 1.5);
		}

		@Override
		public void stop() {
			Pirata.this.versoTerra = null;
			Pirata.this.getNavigation().stop();
		}

		@Override
		public void tick() {
			// (gia' a terra non deve fare altri salti: restava li' a saltellare davanti alla porta e non tornava piu' al lavoro)
			if (!Pirata.this.volo.attivo() && piano(this.pianta, Pirata.this.blockPosition()) != 0) {
				ServerLevel level = (ServerLevel) Pirata.this.level();
				if (this.arrivo == null) {
					this.arrivo = Pirata.this.postoATerra(level, this.pianta);
					Pirata.this.versoTerra = this.arrivo;
				}
				Pirata.this.vaiVerso(level, this.pianta, this.arrivo, this.cammino++);
			} else if (!Pirata.this.volo.attivo() && !this.arrivato() && this.aTerra++ % 10 == 0) {
				Pirata.this.getNavigation().moveTo(this.arrivo.getX() + 0.5, this.arrivo.getY(), this.arrivo.getZ() + 0.5, 1.0);
			}
		}
	}

	// ================================================================ alla nave!

	public @Nullable BlockPos chiamata() {
		return this.chiamata;
	}

	void chiama(final BlockPos timone, final boolean capo, final boolean chiestoDaUnGiocatore) {
		this.chiamata = timone.immutable();
		this.capo = capo;
		this.chiestoDaUnGiocatore = chiestoDaUnGiocatore;
		this.pronto = false;
		this.sulPonte = false;
		if (this.isSleeping()) {
			this.stopSleeping();
		}
		Vec3 qui = this.position();
		this.aTerra = this.onGround() && !this.isInWater() && this.isWithinHome() ? qui : Tesoro.accanto((ServerLevel) this.level(), this.getHomePosition(), this.random);
		this.primaDiScendere = Integer.MIN_VALUE / 2; // finche' va alla nave non deve tornare indietro
	}

	private void lasciaPerdere() {
		this.chiamata = null;
		this.capo = false;
		if (!this.sulPonte && !this.isInWater()) {
			this.aTerra = null; // (chi e' sul ponte o a mollo intorno alla nave invece torna a terra)
		}
		this.primaDiScendere = 0;
	}

	/** Un salto e sta sul ponte (le fiancate delle navi sono alte, a piedi non ci si arriva). */
	void saliSulPonte(final Vec3 dove, final float yaw) {
		this.chiamata = null;
		this.capo = false;
		this.primaDiScendere = 0;
		this.getNavigation().stop();
		this.setTarget(null);
		this.setDeltaMovement(Vec3.ZERO);
		this.snapTo(dove.x, dove.y, dove.z, yaw, 0.0F);
		this.setYHeadRot(yaw);
		this.setYBodyRot(yaw);
	}

	@Override
	public void removeVehicle() {
		boolean daNave = this.getVehicle() instanceof Nave;
		super.removeVehicle();
		if (daNave && !this.level().isClientSide()) {
			this.setDeltaMovement(Vec3.ZERO);
			this.riposaDalMare(4800, 9600);
			// anche chi e' rimasto a guardia dell'isola aspetta: la nave deve riposare un po'
			for (Pirata p : this.level().getEntitiesOfClass(Pirata.class, this.getBoundingBox().inflate(64.0))) {
				p.vogliaDiMare = Math.max(p.vogliaDiMare, 4800);
			}
		}
	}

	/** Cammina verso la nave; il capo aspetta che siano arrivati tutti e poi si salpa. */
	private final class AllaNave extends Goal {
		private static final int PAZIENZA = 400;
		private int tempo;
		private Vec3 prima = Vec3.ZERO;

		AllaNave() {
			this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.JUMP, Goal.Flag.LOOK));
		}

		@Override
		public boolean canUse() {
			return Pirata.this.chiamata != null;
		}

		@Override
		public boolean requiresUpdateEveryTick() {
			return true;
		}

		@Override
		public void start() {
			this.tempo = 0;
			this.prima = Vec3.ZERO;
		}

		@Override
		public void tick() {
			BlockPos nave = Pirata.this.chiamata;
			if (nave == null || !(Pirata.this.level() instanceof ServerLevel level)) {
				return;
			}
			Pirata.this.getLookControl().setLookAt(Vec3.atCenterOf(nave));
			if (this.tempo % 40 == 0 && !Pirata.this.pronto) {
				if (this.tempo > 0 && Pirata.this.position().subtract(this.prima).horizontalDistanceSqr() < 1.0) {
					Pirata.this.pronto = true; // piu' vicino di cosi' a piedi non si arriva
					Pirata.this.getNavigation().stop();
				} else {
					this.prima = Pirata.this.position();
					Pirata.this.getNavigation().moveTo(nave.getX() + 0.5, nave.getY(), nave.getZ() + 0.5, 1.1);
				}
			}
			this.tempo++;
			if (Pirata.this.capo) {
				this.raduna(level, nave);
			} else if (this.tempo > PAZIENZA + 100) {
				Pirata.this.lasciaPerdere(); // il capo non c'e' piu'
			}
		}

		private void raduna(final ServerLevel level, final BlockPos nave) {
			if (this.tempo < (Pirata.this.chiestoDaUnGiocatore ? 160 : 60) || this.tempo % 10 != 0) {
				return; // a chi ha chiesto di salpare si lascia il tempo di salire sul ponte
			}
			List<Pirata> altri = level.getEntitiesOfClass(Pirata.class, Pirata.this.getBoundingBox().inflate(96.0),
				p -> p != Pirata.this && p.isAlive() && nave.equals(p.chiamata));
			if (this.tempo < PAZIENZA && (!Pirata.this.pronto || altri.stream().anyMatch(p -> !p.pronto))) {
				return;
			}
			if (!Ciurma.salpa(level, Pirata.this, altri, Pirata.this.chiestoDaUnGiocatore)) {
				Pirata.this.lasciaPerdere();
			}
			altri.stream().filter(p -> p.chiamata != null).forEach(Pirata::lasciaPerdere);
		}
	}

	// ================================================================ la notte

	private abstract class DiNotte extends Goal {
		private int prossimaRicerca;

		DiNotte() {
			this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.JUMP));
		}

		boolean notte() {
			return Pirata.this.level().isDarkOutside() && Pirata.this.chiamata == null && !Pirata.this.isPassenger() && !Pirata.this.isLeashed()
				&& Pirata.this.hasHome() && Pirata.this.getTarget() == null;
		}

		@Override
		public boolean canUse() {
			if (!this.notte() || Pirata.this.tickCount < this.prossimaRicerca) {
				return false;
			}
			this.prossimaRicerca = Pirata.this.tickCount + 200 + Pirata.this.random.nextInt(100);
			return Pirata.this.level() instanceof ServerLevel level && this.cerca(level);
		}

		/** Trova dove andare (il letto, il falo'). */
		abstract boolean cerca(ServerLevel level);

		@Override
		public boolean requiresUpdateEveryTick() {
			return true;
		}
	}

	/** Dorme in un letto libero dell'isola. */
	private final class Nanna extends DiNotte {
		private @Nullable BlockPos letto;
		private int cammino;

		@Override
		boolean cerca(final ServerLevel level) {
			this.letto = null;
			for (BlockPos pos : Ciurma.cerca(level, Pirata.this.getHomePosition(), RAGGIO_CASA, 12, Nanna::libero)) {
				if (level.getEntitiesOfClass(Pirata.class, Pirata.this.getBoundingBox().inflate(64.0), p -> p != Pirata.this && p.vaALetto(pos)).isEmpty()) {
					this.letto = pos;
					return true;
				}
			}
			return false;
		}

		private static boolean libero(final BlockState stato) {
			return stato.is(BlockTags.BEDS) && stato.hasProperty(BedBlock.PART) && stato.getValue(BedBlock.PART) == BedPart.HEAD && !stato.getValue(BedBlock.OCCUPIED);
		}

		@Override
		public void start() {
			this.cammino = 0;
			Pirata.this.letto = this.letto;
		}

		@Override
		public boolean canContinueToUse() {
			return this.letto != null && this.notte() && (Pirata.this.isSleeping() || this.cammino < 600);
		}

		@Override
		public void tick() {
			if (Pirata.this.isSleeping() || this.letto == null) {
				return;
			}
			if (this.cammino++ % 40 == 0) {
				Pirata.this.getNavigation().moveTo(this.letto.getX() + 0.5, this.letto.getY(), this.letto.getZ() + 0.5, 0.8);
			}
			if (Pirata.this.position().distanceToSqr(Vec3.atBottomCenterOf(this.letto)) < 6.0) {
				Pirata.this.getNavigation().stop();
				if (!libero(Pirata.this.level().getBlockState(this.letto)) || !Pirata.this.startSleeping(this.letto)) {
					this.letto = null;
				}
			}
		}

		@Override
		public void stop() {
			Pirata.this.letto = null;
			this.letto = null;
			if (Pirata.this.isSleeping()) {
				Pirata.this.stopSleeping();
			}
		}
	}

	/** Il letto verso cui sta andando. */
	private @Nullable BlockPos letto;

	private boolean vaALetto(final BlockPos pos) {
		return pos.equals(this.letto);
	}

	/** Si siede intorno al falo' dell'isola. */
	private final class IntornoAlFuoco extends DiNotte {
		private BlockPos fuoco = BlockPos.ZERO;
		private Vec3 posto = Vec3.ZERO;
		private int cammino;

		@Override
		boolean cerca(final ServerLevel level) {
			List<BlockPos> fuochi = Ciurma.cerca(level, Pirata.this.getHomePosition(), RAGGIO_CASA, 8, CampfireBlock::isLitCampfire);
			if (fuochi.isEmpty()) {
				return false;
			}
			this.fuoco = fuochi.getFirst();
			// un posto libero sul cerchio intorno al fuoco
			int da = Pirata.this.random.nextInt(8);
			for (int n = 0; n < 8; n++) {
				double angolo = (da + n) * Math.PI / 4.0;
				Vec3 dove = Vec3.atBottomCenterOf(this.fuoco).add(Math.cos(angolo) * 2.4, 0.0, Math.sin(angolo) * 2.4);
				BlockPos qui = BlockPos.containing(dove);
				if (level.getBlockState(qui).getCollisionShape(level, qui).isEmpty() && level.getFluidState(qui).isEmpty()
					&& !level.getBlockState(qui.below()).getCollisionShape(level, qui.below()).isEmpty()
					&& level.getEntitiesOfClass(Pirata.class, new net.minecraft.world.phys.AABB(qui).inflate(16.0), p -> p != Pirata.this && dove.equals(p.postoAlFuoco)).isEmpty()) {
					this.posto = dove;
					return true;
				}
			}
			return false;
		}

		@Override
		public void start() {
			this.cammino = 0;
			Pirata.this.postoAlFuoco = this.posto;
		}

		@Override
		public boolean canContinueToUse() {
			return this.notte() && this.cammino < 400 && CampfireBlock.isLitCampfire(Pirata.this.level().getBlockState(this.fuoco));
		}

		@Override
		public void tick() {
			if (Pirata.this.position().distanceToSqr(this.posto) < 0.6) {
				if (!Pirata.this.isSeduto()) {
					Pirata.this.getNavigation().stop();
					Pirata.this.entityData.set(DATA_SEDUTO, true);
				}
				this.cammino = 0;
				float verso = (float) (Mth.atan2(this.fuoco.getZ() + 0.5 - Pirata.this.getZ(), this.fuoco.getX() + 0.5 - Pirata.this.getX()) * Mth.RAD_TO_DEG) - 90.0F;
				Pirata.this.setYRot(verso);
				Pirata.this.setYBodyRot(verso);
				if (Pirata.this.random.nextInt(160) == 0) {
					// canticchia
					((ServerLevel) Pirata.this.level()).sendParticles(ParticleTypes.NOTE, Pirata.this.getX(), Pirata.this.getY() + 1.7, Pirata.this.getZ(), 1, 0.2, 0.1, 0.2, 0.5);
				}
				return;
			}
			this.siAlza();
			if (this.cammino++ % 40 == 0) {
				Pirata.this.getNavigation().moveTo(this.posto.x, this.posto.y, this.posto.z, 0.8);
			}
			if (Pirata.this.getNavigation().isDone() && Pirata.this.position().distanceToSqr(this.posto) < 4.0) {
				Pirata.this.getMoveControl().setWantedPosition(this.posto.x, this.posto.y, this.posto.z, 0.6);
			}
		}

		private void siAlza() {
			if (Pirata.this.isSeduto()) {
				Pirata.this.entityData.set(DATA_SEDUTO, false);
			}
		}

		@Override
		public void stop() {
			this.siAlza();
			Pirata.this.postoAlFuoco = null;
			Pirata.this.getNavigation().stop();
		}
	}

	/** Il posto intorno al falo' che si e' scelto. */
	private @Nullable Vec3 postoAlFuoco;
}
