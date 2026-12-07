package it.finello76.minecraft.addon.natale;

import it.finello76.minecraft.addon.persona.Persona;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Babbo Natale. Di giorno passeggia vicino alla sua slitta. Di notte, se la slitta ha le renne attaccate e regali nel
 * cassone, ci sale e fa il giro: vola sopra la casa di ogni bambino che dorme, scende "dal camino" (sparisce in uno sbuffo
 * e ricompare accanto al letto), lascia un regalo e risale. Se il bambino e' sveglio niente regalo! Quando ha finito
 * (o finiscono i regali, o viene giorno) torna dove aveva preso la slitta e scende.
 */
public class BabboNatale extends PersonaggioNatale {
	/** Quanto lontano (in blocchi, dalla slitta) cerca i bambini. */
	public static final double RAGGIO = 96.0;

	private @Nullable BlockPos casa;
	private float versoCasa;
	private final Set<UUID> serviti = new HashSet<>();
	private long notteServita = -1;
	private int pausaControllo;
	private int pausaAvvisi;

	public BabboNatale(final EntityType<? extends PathfinderMob> type, final Level level) {
		super(type, level);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return PathfinderMob.createMobAttributes()
			.add(Attributes.MAX_HEALTH, 60.0)
			.add(Attributes.MOVEMENT_SPEED, 0.27)
			.add(Attributes.FOLLOW_RANGE, 32.0);
	}

	@Override
	protected void registerGoals() {
		this.goalSelector.addGoal(0, new FloatGoal(this));
		this.goalSelector.addGoal(1, new GiroDeiRegali());
		this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.6));
		this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0F));
		this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));
	}

	// ================================================================ notte e bambini

	/** E' notte fonda: i bambini sono a letto (vanno a dormire alle 12000). */
	public static boolean notte(final Level level) {
		long t = Math.floorMod(level.getOverworldClockTime(), 24000L);
		return t >= 12500L && t < 23000L;
	}

	/** Il numero di questa notte: cambia a mezzogiorno, cosi' ogni notte ogni bambino ha il suo regalo. */
	private static long numeroNotte(final Level level) {
		return Math.floorDiv(level.getOverworldClockTime() + 12000L, 24000L);
	}

	private void controllaNotte() {
		long n = numeroNotte(this.level());
		if (n != this.notteServita) {
			this.notteServita = n;
			this.serviti.clear();
		}
	}

	public boolean giaServito(final Persona bimbo) {
		this.controllaNotte();
		return this.serviti.contains(bimbo.getUUID());
	}

	/** I bambini che dormono e non hanno ancora avuto il regalo stanotte, dal piu' vicino a {@code centro}. */
	public List<Persona> bambiniCheDormono(final Vec3 centro) {
		this.controllaNotte();
		List<Persona> bimbi = new ArrayList<>(this.level().getEntitiesOfClass(Persona.class, new AABB(centro, centro).inflate(RAGGIO, 48.0, RAGGIO),
			p -> p.isAlive() && p.isBaby() && p.isSleeping() && p.getSleepingPos().isPresent() && !this.serviti.contains(p.getUUID())));
		bimbi.sort(Comparator.comparingDouble(p -> p.distanceToSqr(centro)));
		return bimbi;
	}

	private @Nullable Slitta slittaVicina() {
		List<Slitta> slitte = this.level().getEntitiesOfClass(Slitta.class, this.getBoundingBox().inflate(24.0),
			s -> s.isAlive() && !(s.getControllingPassenger() instanceof BabboNatale) && s.getPassengers().size() < 2);
		slitte.sort(Comparator.comparingDouble(this::distanceToSqr));
		return slitte.isEmpty() ? null : slitte.getFirst();
	}

	// ================================================================ parlare

	@Override
	protected InteractionResult mobInteract(final Player player, final InteractionHand hand) {
		ItemStack inMano = player.getItemInHand(hand);
		if (!this.level().isClientSide()) {
			if (inMano.is(Items.COOKIE) || inMano.is(Items.MILK_BUCKET)) {
				// biscotti e latte per Babbo Natale!
				if (!player.getAbilities().instabuild) {
					inMano.consume(1, player);
					if (inMano.isEmpty() && hand == InteractionHand.MAIN_HAND) {
						player.setItemInHand(hand, ItemStack.EMPTY);
					}
				}
				this.dici("natale.babbo.biscotto", 2);
				this.level().broadcastEntityEvent(this, (byte) 7);
				((ServerLevel) this.level()).sendParticles(ParticleTypes.HEART, this.getX(), this.getY() + 2.1, this.getZ(), 5, 0.4, 0.2, 0.4, 0.0);
			} else {
				this.dici("natale.babbo.ciao", 5);
			}
			this.ohOhOh();
		}
		return InteractionResult.SUCCESS;
	}

	private void ohOhOh() {
		this.level().playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.NEUTRAL, 0.6F, 0.8F);
	}

	@Override
	protected net.minecraft.sounds.@Nullable SoundEvent getAmbientSound() {
		return null;
	}

	@Override
	protected net.minecraft.sounds.SoundEvent getHurtSound(final net.minecraft.world.damagesource.DamageSource source) {
		return SoundEvents.PLAYER_HURT;
	}

	@Override
	protected net.minecraft.sounds.SoundEvent getDeathSound() {
		return SoundEvents.PLAYER_DEATH;
	}

	// ================================================================ salvare

	@Override
	protected void addAdditionalSaveData(final ValueOutput output) {
		super.addAdditionalSaveData(output);
		output.storeNullable("Casa", BlockPos.CODEC, this.casa);
		output.putFloat("VersoCasa", this.versoCasa);
		output.putLong("Notte", this.notteServita);
		output.store("Serviti", UUIDUtil.CODEC.listOf(), List.copyOf(this.serviti));
	}

	@Override
	protected void readAdditionalSaveData(final ValueInput input) {
		super.readAdditionalSaveData(input);
		this.casa = input.read("Casa", BlockPos.CODEC).orElse(null);
		this.versoCasa = input.getFloatOr("VersoCasa", 0.0F);
		this.notteServita = input.getLongOr("Notte", -1L);
		this.serviti.clear();
		this.serviti.addAll(input.read("Serviti", UUIDUtil.CODEC.listOf()).orElse(List.of()));
	}

	// ================================================================ il giro dei regali

	private enum Fase {
		IMBARCO, SCEGLI, VOLO, CAMINO, CONSEGNA, RITORNO, FINITO
	}

	/** Il giro della notte, passo per passo. */
	private final class GiroDeiRegali extends Goal {
		private Fase fase = Fase.FINITO;
		private @Nullable Slitta slitta;
		private @Nullable Persona bimbo;
		private List<BlockPos> posti = List.of();
		private Vec3 meta = Vec3.ZERO;
		private double crociera;
		private int timer;

		GiroDeiRegali() {
			this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK, Goal.Flag.JUMP));
		}

		private BabboNatale babbo() {
			return BabboNatale.this;
		}

		@Override
		public boolean canUse() {
			BabboNatale b = babbo();
			// se e' gia' sulla slitta (ad esempio dopo aver ricaricato il mondo) continua il giro
			if (b.getVehicle() instanceof Slitta s) {
				this.slitta = s;
				return true;
			}
			if (b.pausaControllo-- > 0) {
				return false;
			}
			b.pausaControllo = 40;
			if (!notte(b.level())) {
				return false;
			}
			Slitta s = b.slittaVicina();
			if (s == null) {
				return false;
			}
			if (b.bambiniCheDormono(s.position()).isEmpty()) {
				return false;
			}
			if (!s.haRenne() || !s.haRegali()) {
				if (b.pausaAvvisi-- <= 0) {
					b.pausaAvvisi = 8; // ogni 8 controlli = ogni 16 secondi circa
					b.dici(s.haRenne() ? "natale.babbo.slitta_vuota" : "natale.babbo.senza_renne", 1);
				}
				return false;
			}
			this.slitta = s;
			return true;
		}

		@Override
		public void start() {
			BabboNatale b = babbo();
			this.timer = 0;
			if (b.getVehicle() instanceof Slitta) {
				this.fase = Fase.SCEGLI;
				if (b.casa == null) {
					Slitta s = this.slitta;
					b.casa = BlockPos.containing(s.getX(), b.level().getHeight(Heightmap.Types.MOTION_BLOCKING, s.getBlockX(), s.getBlockZ()), s.getZ());
				}
			} else {
				this.fase = Fase.IMBARCO;
				b.dici("natale.babbo.si_parte", 3);
				b.ohOhOh();
			}
		}

		@Override
		public boolean canContinueToUse() {
			return this.fase != Fase.FINITO && this.slitta != null && this.slitta.isAlive();
		}

		@Override
		public boolean requiresUpdateEveryTick() {
			return true;
		}

		@Override
		public void stop() {
			BabboNatale b = babbo();
			if (this.slitta != null) {
				this.slitta.setInAttesa(false);
				this.slitta.vola(Vec3.ZERO);
			}
			if (this.fase != Fase.FINITO && b.getVehicle() instanceof Slitta) {
				b.stopRiding();
			}
			this.fase = Fase.FINITO;
			this.slitta = null;
			this.bimbo = null;
		}

		@Override
		public void tick() {
			BabboNatale b = babbo();
			Slitta s = this.slitta;
			if (s == null || !(b.level() instanceof ServerLevel level)) {
				this.fase = Fase.FINITO;
				return;
			}
			this.timer++;
			switch (this.fase) {
				case IMBARCO -> {
					if (this.timer % 10 == 1) {
						b.getNavigation().moveTo(s, 1.0);
					}
					b.getLookControl().setLookAt(s);
					if (b.distanceTo(s) < 2.5F || this.timer > 160) {
						if (!s.isAlive() || !s.canAddPassengerPublic(b)) {
							this.fase = Fase.FINITO;
							return;
						}
						b.casa = s.blockPosition();
						b.versoCasa = s.getYRot();
						b.getNavigation().stop();
						b.startRiding(s, true, true);
						this.vai(Fase.SCEGLI);
					}
				}
				case SCEGLI -> this.scegli(level, s);
				case VOLO -> {
					if (!b.isPassenger()) {
						this.fase = Fase.FINITO;
						return;
					}
					if (this.volaVerso(s, this.meta)) {
						s.vola(Vec3.ZERO);
						this.vai(Fase.CAMINO);
					} else if (this.timer > 1200) {
						// non ci arriva: si passa al prossimo bambino
						b.serviti.add(this.bimbo.getUUID());
						this.vai(Fase.SCEGLI);
					}
				}
				case CAMINO -> {
					s.vola(Vec3.ZERO);
					if (this.timer == 1) {
						level.playSound(null, s.getX(), s.getY(), s.getZ(), SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.NEUTRAL, 1.0F, 1.2F);
					}
					if (this.timer == 20) {
						// giu' dal camino!
						BlockPos dove = this.posti.getFirst();
						sbuffo(level, b.position());
						s.setInAttesa(true);
						b.stopRiding();
						b.teleportTo(dove.getX() + 0.5, dove.getY(), dove.getZ() + 0.5);
						b.getLookControl().setLookAt(this.bimbo);
						sbuffo(level, b.position());
						this.vai(Fase.CONSEGNA);
					}
				}
				case CONSEGNA -> this.consegna(level, s);
				case RITORNO -> {
					if (!b.isPassenger()) {
						this.fase = Fase.FINITO;
						return;
					}
					if (this.volaVerso(s, this.meta)) {
						s.vola(Vec3.ZERO);
						s.setYRot(b.versoCasa);
						b.stopRiding();
						b.dici("natale.babbo.a_casa", 2);
						this.fase = Fase.FINITO;
					}
				}
				case FINITO -> {
				}
			}
		}

		private void vai(final Fase nuova) {
			this.fase = nuova;
			this.timer = 0;
		}

		/** Sceglie il prossimo bambino (il piu' vicino alla slitta), o torna a casa. */
		private void scegli(final ServerLevel level, final Slitta s) {
			BabboNatale b = babbo();
			String fine = null;
			Persona prossimo = null;
			if (!notte(level)) {
				fine = "natale.babbo.giorno";
			} else if (!s.haRegali()) {
				fine = "natale.babbo.finiti";
			} else {
				for (Persona p : b.bambiniCheDormono(s.position())) {
					List<BlockPos> liberi = Regali.postiAccantoAlLetto(level, p.getSleepingPos().get());
					if (liberi.isEmpty()) {
						b.serviti.add(p.getUUID()); // nessun posto per scendere accanto al letto
						continue;
					}
					prossimo = p;
					this.posti = liberi;
					break;
				}
				if (prossimo == null) {
					fine = "natale.babbo.tutti";
				}
			}
			if (prossimo == null) {
				b.dici(fine, 1);
				BlockPos c = b.casa != null ? b.casa : s.blockPosition();
				this.meta = Vec3.atBottomCenterOf(c);
				this.crociera = crociera(level, s.position(), this.meta);
				this.vai(Fase.RITORNO);
				return;
			}
			this.bimbo = prossimo;
			BlockPos letto = prossimo.getSleepingPos().get();
			double tetto = level.getHeight(Heightmap.Types.MOTION_BLOCKING, letto.getX(), letto.getZ());
			this.meta = new Vec3(letto.getX() + 0.5, Math.max(tetto, letto.getY() + 1) + 2.0, letto.getZ() + 0.5);
			this.crociera = crociera(level, s.position(), this.meta);
			this.vai(Fase.VOLO);
		}

		private void consegna(final ServerLevel level, final Slitta s) {
			BabboNatale b = babbo();
			Persona p = this.bimbo;
			if (p != null) {
				b.getLookControl().setLookAt(p);
			}
			if (this.timer == 15) {
				if (p != null && p.isAlive() && p.isSleeping()) {
					ItemStack regalo = s.prendiRegalo();
					BlockPos dove = this.posti.size() > 1 ? this.posti.get(1) : this.posti.getFirst();
					Regali.metti(level, dove, regalo);
					level.sendParticles(ParticleTypes.HAPPY_VILLAGER, dove.getX() + 0.5, dove.getY() + 0.5, dove.getZ() + 0.5, 12, 0.4, 0.4, 0.4, 0.0);
					level.playSound(null, dove, SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.NEUTRAL, 0.8F, 1.5F);
					b.swingForAttack(InteractionHand.MAIN_HAND);
					b.dici("natale.babbo.sssh", 3);
				} else {
					b.dici("natale.babbo.sveglio", 2);
				}
				if (p != null) {
					b.serviti.add(p.getUUID());
				}
			}
			if (this.timer == 50) {
				// su per il camino, di nuovo sulla slitta
				sbuffo(level, b.position());
				b.teleportTo(s.getX(), s.getY() + 0.5, s.getZ());
				s.setInAttesa(false);
				b.startRiding(s, true, true);
				sbuffo(level, s.position());
				this.vai(Fase.SCEGLI);
			}
		}

		/** Muove la slitta verso {@code meta}: prima sale alla quota di crociera, poi va dritta, poi scende. */
		private boolean volaVerso(final Slitta s, final Vec3 meta) {
			Vec3 pos = s.position();
			Vec3 diff = meta.subtract(pos);
			double oriz = diff.horizontalDistance();
			Vec3 vel;
			if (oriz > 1.0) {
				Vec3 dir = new Vec3(diff.x / oriz, 0.0, diff.z / oriz);
				if (pos.y < this.crociera - 1.0) {
					vel = dir.scale(0.12).add(0.0, 0.45, 0.0); // su, quasi dritta
				} else {
					double v = Math.min(0.8, 0.12 + oriz * 0.06);
					vel = dir.scale(v).add(0.0, Mth.clamp(this.crociera - pos.y, -0.3, 0.3), 0.0);
				}
			} else {
				vel = new Vec3(diff.x * 0.4, Mth.clamp(diff.y, -0.4, 0.4), diff.z * 0.4);
			}
			s.vola(vel);
			return pos.distanceTo(meta) < 0.5;
		}
	}

	/** La quota per volare da {@code da} ad {@code a} senza toccare tetti e alberi. */
	private static double crociera(final ServerLevel level, final Vec3 da, final Vec3 a) {
		double max = Math.max(da.y, a.y);
		int passi = Math.max(1, (int) (da.distanceTo(a) / 3.0));
		for (int i = 0; i <= passi; i++) {
			Vec3 p = da.lerp(a, (double) i / passi);
			max = Math.max(max, level.getHeight(Heightmap.Types.MOTION_BLOCKING, Mth.floor(p.x), Mth.floor(p.z)) + 4.0);
		}
		return Math.min(max, level.getMaxY() - 2);
	}

	/** Lo sbuffo di neve quando Babbo Natale scende o sale dal camino. */
	private static void sbuffo(final ServerLevel level, final Vec3 dove) {
		level.sendParticles(ParticleTypes.SNOWFLAKE, dove.x, dove.y + 1.0, dove.z, 30, 0.4, 0.8, 0.4, 0.05);
		level.sendParticles(ParticleTypes.CLOUD, dove.x, dove.y + 1.0, dove.z, 10, 0.3, 0.6, 0.3, 0.02);
		level.playSound(null, dove.x, dove.y, dove.z, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.NEUTRAL, 1.0F, 1.0F);
	}

	public Optional<BlockPos> getCasa() {
		return Optional.ofNullable(this.casa);
	}
}
