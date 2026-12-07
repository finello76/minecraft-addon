package it.finello76.minecraft.addon.nave;

import it.finello76.minecraft.addon.auto.Automobile;
import it.finello76.minecraft.addon.auto.Carrozzeria;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Una nave che naviga: e' una {@link Automobile} che sta a galla invece di andare per terra.
 * <ul>
 *   <li>La posizione e' il centro della nave alla linea di galleggiamento: non sale e non scende.</li>
 *   <li>Va solo dove sotto lo scafo c'e' acqua (non si arena sulla spiaggia) e si ferma contro i blocchi.</li>
 *   <li>Piu' vele ha, piu' va veloce. Senza vele va piano, come a remi.</li>
 *   <li>Spazio: sparano tutti i cannoni (se non ce ne sono, suona la campana).</li>
 * </ul>
 */
public class Nave extends Automobile {
	/** Velocita' senza vele (blocchi per tick) e quanto aggiunge ogni vela, fino al massimo. */
	public static final float VELOCITA_A_REMI = 0.12F;
	public static final float PER_VELA = 0.01F;
	public static final float MAX_NAVE = 0.5F;
	/** Al massimo tanti cannoni sparano insieme. */
	private static final int MAX_CANNONI = 24;

	private Carrozzeria calcolata;
	private int vele;
	/** I pezzi sul fondo della nave {x, z}: sotto questi ci deve essere l'acqua. */
	private List<float[]> fondo = List.of();
	private int ultimoSparo = -100;
	/** Dove si mettono le scimmiette mentre si naviga: in cima agli alberi e sui pennoni, i piu' alti per primi. */
	private List<Posto> trespoli = List.of();
	/** Le caselle dove il mare non si deve vedere mentre si naviga: la stiva e i pezzi non pieni accanto. {x, y, z} */
	private List<float[]> maschera = List.of();
	/** Sul server: il numero del trespolo di ogni scimmietta salita (serve ancora quando scende per ormeggiare). */
	private final java.util.Map<net.minecraft.world.entity.Entity, Integer> trespoloDi = new java.util.IdentityHashMap<>();

	public Nave(final EntityType<? extends Nave> type, final Level level) {
		super(type, level);
	}

	@Override
	protected boolean eVolante(final BlockState stato) {
		return stato.getBlock() instanceof TimoneBlock;
	}

	@Override
	protected String messaggio(final String nome) {
		return "nave." + nome;
	}

	@Override
	protected float curva() {
		return 2.5F;
	}

	@Override
	protected float maxAvanti() {
		this.aggiorna();
		return Math.min(MAX_NAVE, VELOCITA_A_REMI + this.vele * PER_VELA);
	}

	public int vele() {
		this.aggiorna();
		return this.vele;
	}

	/** Conta vele e pezzi del fondo quando cambia la nave. */
	private void aggiorna() {
		Carrozzeria carrozzeria = this.getCarrozzeria();
		if (carrozzeria == this.calcolata) {
			return;
		}
		int n = 0;
		List<float[]> sotto = new ArrayList<>();
		for (Carrozzeria.Pezzo pezzo : carrozzeria.pezzi()) {
			if (ModNave.VELE.contains(pezzo.stato().getBlock())) {
				n++;
			}
			if (pezzo.y() == 0) {
				sotto.add(new float[] {pezzo.x(), pezzo.z()});
			}
		}
		this.vele = n;
		this.fondo = sotto;
		this.trespoli = trespoli(carrozzeria);
		this.maschera = maschera(carrozzeria);
		this.calcolata = carrozzeria;
	}

	/**
	 * Mentre la nave naviga, nelle caselle della stiva c'e' il mare del mondo e si vedrebbe l'acqua dentro lo scafo: il
	 * disegno ci mette sopra una "maschera" invisibile, come le barche di Minecraft. Sono le caselle d'aria della stiva e
	 * quelle dei pezzi non pieni (lastre, scalini...) fino all'altezza della stiva.
	 */
	private static List<float[]> maschera(final Carrozzeria carrozzeria) {
		int alto = 0;
		for (Carrozzeria.Pezzo p : carrozzeria.pezzi()) {
			if (p.stato().isAir()) {
				alto = Math.max(alto, p.y());
			}
		}
		List<float[]> caselle = new ArrayList<>();
		for (Carrozzeria.Pezzo p : carrozzeria.pezzi()) {
			if (p.y() <= alto && (p.stato().isAir()
				|| !net.minecraft.world.level.block.Block.isShapeFullBlock(p.stato().getCollisionShape(net.minecraft.world.level.EmptyBlockGetter.INSTANCE, BlockPos.ZERO)))) {
				caselle.add(new float[] {p.x(), p.y(), p.z()});
			}
		}
		return List.copyOf(caselle);
	}

	/** Per il disegno: le caselle da coprire con la maschera dell'acqua. */
	public List<float[]> maschera() {
		this.aggiorna();
		return this.maschera;
	}

	/**
	 * I posti in cima: i pezzi con niente sopra, prima gli alberi e i pennoni, poi i piu' alti; i pezzi vicini a uno gia'
	 * scelto si saltano, cosi' due scimmiette non stanno una sopra l'altra.
	 */
	private static List<Posto> trespoli(final Carrozzeria carrozzeria) {
		java.util.Set<String> occupati = new java.util.HashSet<>();
		for (Carrozzeria.Pezzo p : carrozzeria.pezzi()) {
			if (!p.stato().getCollisionShape(net.minecraft.world.level.EmptyBlockGetter.INSTANCE, BlockPos.ZERO).isEmpty()) {
				occupati.add(p.x() + "/" + p.y() + "/" + p.z());
			}
		}
		List<Carrozzeria.Pezzo> candidati = new ArrayList<>();
		for (Carrozzeria.Pezzo p : carrozzeria.pezzi()) {
			if (occupati.contains(p.x() + "/" + p.y() + "/" + p.z()) && !occupati.contains(p.x() + "/" + (p.y() + 1) + "/" + p.z())
				&& !occupati.contains(p.x() + "/" + (p.y() + 2) + "/" + p.z())) {
				candidati.add(p);
			}
		}
		candidati.sort(java.util.Comparator.comparingInt((Carrozzeria.Pezzo p) -> p.stato().is(ModNave.ALBERO) ? 0 : 1)
			.thenComparingInt(p -> -p.y()).thenComparingDouble(p -> Math.abs(p.x())).thenComparingDouble(p -> -p.z()));
		List<Posto> scelti = new ArrayList<>();
		for (Carrozzeria.Pezzo p : candidati) {
			boolean vicino = false;
			for (Posto s : scelti) {
				vicino |= Math.abs(s.x() - p.x()) + Math.abs(s.z() - p.z()) < 2.0;
			}
			if (!vicino) {
				double sopra = p.y() + p.stato().getCollisionShape(net.minecraft.world.level.EmptyBlockGetter.INSTANCE, BlockPos.ZERO).max(Direction.Axis.Y);
				scelti.add(new Posto(p.x(), sopra, p.z(), sopra));
				if (scelti.size() >= 8) {
					break;
				}
			}
		}
		if (scelti.isEmpty()) {
			scelti.add(new Posto(0.0, 1.0, 0.0, 1.0));
		}
		return List.copyOf(scelti);
	}

	// ================================================================ scimmiette a bordo

	/** Le scimmiette non occupano un sedile: stanno in cima agli alberi. */
	@Override
	protected boolean haPosto(final net.minecraft.world.entity.Entity passenger) {
		return !(passenger instanceof Scimmia);
	}

	@Override
	protected boolean canAddPassenger(final net.minecraft.world.entity.Entity passenger) {
		if (passenger instanceof Scimmia) {
			return this.getPassengers().stream().filter(p -> p instanceof Scimmia).count() < 8;
		}
		return super.canAddPassenger(passenger);
	}

	/** Il trespolo della scimmietta: il primo per la prima scimmietta a bordo, il secondo per la seconda... */
	public Posto trespolo(final net.minecraft.world.entity.Entity scimmia) {
		this.aggiorna();
		Integer salvato = this.trespoloDi.get(scimmia);
		if (salvato != null) {
			return this.trespoli.get(salvato % this.trespoli.size());
		}
		int i = 0;
		for (net.minecraft.world.entity.Entity p : this.getPassengers()) {
			if (p == scimmia) {
				break;
			}
			if (p instanceof Scimmia) {
				i++;
			}
		}
		return this.trespoli.get(i % this.trespoli.size());
	}

	@Override
	protected void addPassenger(final net.minecraft.world.entity.Entity passenger) {
		if (passenger instanceof Scimmia && !this.level().isClientSide()) {
			this.trespoloDi.put(passenger, (int) this.getPassengers().stream().filter(p -> p instanceof Scimmia).count());
		}
		super.addPassenger(passenger);
	}

	@Override
	protected Vec3 getPassengerAttachmentPoint(final net.minecraft.world.entity.Entity passenger, final net.minecraft.world.entity.EntityDimensions dimensions, final float scale) {
		if (passenger instanceof Scimmia) {
			Posto t = this.trespolo(passenger);
			return this.ruota(t.x(), t.y(), t.z(), this.getYRot());
		}
		return super.getPassengerAttachmentPoint(passenger, dimensions, scale);
	}

	/** Quando si ormeggia, la scimmietta resta sul suo trespolo (e poi scende da sola, arrampicandosi). */
	@Override
	protected Posto postoDiArrivo(final net.minecraft.world.entity.Entity entity, final int posto) {
		return entity instanceof Scimmia ? this.trespolo(entity) : super.postoDiArrivo(entity, posto);
	}

	// ================================================================ movimento

	/** Sempre alla stessa altezza; avanti finche' non tocca un blocco o la riva. */
	@Override
	protected void avanza() {
		Vec3 avanti = this.ruota(0.0, 0.0, 1.0, this.getYRot());
		double dx = avanti.x * this.velocita();
		double dz = avanti.z * this.velocita();
		this.setDeltaMovement(dx, 0.0, dz);
		if (Math.abs(dx) + Math.abs(dz) < 1.0E-6) {
			return;
		}
		Vec3 qui = this.position();
		Vec3[] prove = {qui.add(dx, 0.0, dz), qui.add(dx, 0.0, 0.0), qui.add(0.0, 0.0, dz)};
		for (int i = 0; i < prove.length; i++) {
			if (this.ciSta(prove[i], this.getYRot())) {
				this.setPos(prove[i]);
				if (i > 0) {
					this.fermati(); // strisciando contro la riva rallenta
				}
				return;
			}
		}
		this.fermati();
	}

	/** Non tocca blocchi e sotto ha l'acqua almeno come adesso (cosi' una nave arenata puo' tornare al largo). */
	@Override
	protected boolean ciSta(final Vec3 posizione, final float yaw) {
		if (!super.ciSta(posizione, yaw)) {
			return false;
		}
		return this.asciutti(posizione, yaw) <= this.asciutti(this.position(), this.getYRot());
	}

	/** La nave potrebbe spostarsi di {@code delta} (senza girarsi)? */
	public boolean puoAndare(final Vec3 delta) {
		return this.ciSta(this.position().add(delta), this.getYRot());
	}

	/** Quanti pezzi del fondo non hanno l'acqua (sono sulla terra o nell'aria). */
	public int asciutti(final Vec3 posizione, final float yaw) {
		this.aggiorna();
		Level level = this.level();
		int n = 0;
		for (float[] p : this.fondo) {
			Vec3 dove = posizione.add(this.ruota(p[0], 0.5, p[1], yaw));
			if (!level.getFluidState(BlockPos.containing(dove)).is(FluidTags.WATER)) {
				n++;
			}
		}
		return n;
	}

	// ================================================================ cannoni

	/** Spazio: BUM! sparano tutti i cannoni della nave, ognuno dalla sua parte. Senza cannoni suona la campana. */
	@Override
	protected void clacson(final ServerLevel level) {
		if (this.tickCount - this.ultimoSparo < 12) {
			return;
		}
		this.ultimoSparo = this.tickCount;
		int sparati = 0;
		for (Carrozzeria.Pezzo pezzo : this.getCarrozzeria().pezzi()) {
			if (!(pezzo.stato().getBlock() instanceof CannoneBlock) || sparati >= MAX_CANNONI) {
				continue;
			}
			Direction verso = pezzo.stato().getValue(PezzoNaveBlock.FACING);
			Vec3 direzione = this.ruota(verso.getStepX(), 0.0, verso.getStepZ(), this.getYRot());
			Vec3 bocca = this.position().add(this.ruota(pezzo.x() + verso.getStepX() * 0.6, pezzo.y() + CannoneBlock.ALTEZZA_BOCCA,
				pezzo.z() + verso.getStepZ() * 0.6, this.getYRot()));
			CannoneBlock.spara(level, bocca, direzione, this.getControllingPassenger());
			sparati++;
		}
		if (sparati == 0) {
			Vec3 timone = this.position().add(this.ruota(this.posti().getFirst().x(), this.posti().getFirst().y() + 1.0, this.posti().getFirst().z() + 1.0, this.getYRot()));
			level.playSound(null, timone.x, timone.y, timone.z, SoundEvents.BELL_BLOCK, SoundSource.NEUTRAL, 1.2F, 1.0F);
			level.sendParticles(ParticleTypes.NOTE, timone.x, timone.y + 0.6, timone.z, 1, 0.0, 0.0, 0.0, 0.0);
		}
	}

	@Override
	public void tick() {
		super.tick();
		// spruzzi d'acqua lungo i fianchi quando la nave va
		this.aggiorna();
		if (this.level().isClientSide() && !this.fondo.isEmpty() && this.getDeltaMovement().horizontalDistanceSqr() > 0.005) {
			for (int i = 0; i < 3; i++) {
				float[] p = this.fondo.get(this.random.nextInt(this.fondo.size()));
				float fuori = p[0] >= 0 ? 0.6F : -0.6F;
				Vec3 dove = this.position().add(this.ruota(p[0] + fuori, 0.9, p[1], this.getYRot()));
				this.level().addParticle(ParticleTypes.SPLASH, dove.x, dove.y, dove.z, 0.0, 0.1, 0.0);
			}
		}
	}

	/** Per il disegno: un leggero dondolio sulle onde (gradi di rollio e altezza). */
	public float rollio(final float partialTicks) {
		float t = this.tickCount + partialTicks;
		return Mth.sin(t * 0.07F) * 1.5F;
	}

	public float beccheggio(final float partialTicks) {
		float t = this.tickCount + partialTicks;
		return Mth.sin(t * 0.05F + 1.0F) * 0.7F;
	}

	public float onda(final float partialTicks) {
		float t = this.tickCount + partialTicks;
		return Mth.sin(t * 0.09F) * 0.04F;
	}
}
