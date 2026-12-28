package it.finello76.minecraft.addon.mago;

import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * Il ricordo di un cubo sollevato: che blocco era e quale mago lo tiene su. Decide da solo quando tornare a posto, quindi
 * se il gioco si chiude mentre i cubi sono in aria, alla riapertura tornano tutti giu'.
 */
public class CuboFluttuanteBlockEntity extends BlockEntity {
	/** Quanti tick ci mette un cubo a scendere (e a salire). */
	public static final int DURATA = 7;

	private BlockState blocco = Blocks.AIR.defaultBlockState();
	private @Nullable UUID mago;
	/** Vero mentre deve stare in aria, falso mentre torna a posto. */
	private boolean su;
	/** Era un ostacolo (muro, albero...) e non il terreno: in volo si disegna piu' piccolo, perche' sono tanti. */
	private boolean ostacolo;
	/** Erba, fiori, neve, tappeti: a quanti blocchi sta il cubo su cui sono appoggiati (0 = e' un cubo). Volano insieme. */
	private int carico;

	private int discesa;

	/** Solo nel client: quanto e' alzato (0 = al suo posto, DURATA = nella cupola) e dove stava il mago l'ultima volta. */
	private int alzata;
	private int alzataPrima;
	public @Nullable Vec3 ultimoMago;

	public CuboFluttuanteBlockEntity(final BlockPos pos, final BlockState state) {
		super(ModMago.CUBO_FLUTTUANTE_ENTITY, pos, state);
	}

	public BlockState blocco() {
		return this.blocco;
	}

	public @Nullable UUID mago() {
		return this.mago;
	}

	public boolean su() {
		return this.su;
	}

	public boolean ostacolo() {
		return this.ostacolo;
	}

	public int carico() {
		return this.carico;
	}

	/** Da 0 (al suo posto) a 1 (nella cupola), morbido alla partenza e all'arrivo. */
	public float alzata(final float partialTicks) {
		float t = Mth.lerp(partialTicks, this.alzataPrima, this.alzata) / DURATA;
		return t * t * (3.0F - 2.0F * t);
	}

	void solleva(final BlockState blocco, final UUID mago, final boolean ostacolo, final int carico) {
		this.blocco = blocco;
		this.ostacolo = ostacolo;
		this.carico = carico;
		this.riprendi(mago);
	}

	/** Stava tornando giu' ma il mago e' di nuovo vicino. */
	void riprendi(final UUID mago) {
		this.mago = mago;
		this.cambia(true);
	}

	private void cambia(final boolean su) {
		this.su = su;
		this.discesa = 0;
		this.setChanged();
		if (this.level != null) {
			this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), Block.UPDATE_CLIENTS);
		}
	}

	static void tickServer(final Level level, final BlockPos pos, final BlockState state, final CuboFluttuanteBlockEntity cubo) {
		if (cubo.su) {
			ServerPlayer mago = cubo.mago == null ? null : ((ServerLevel) level).getServer().getPlayerList().getPlayer(cubo.mago);
			if (mago == null || mago.level() != level || !Cupola.attiva(mago) || !Cupola.resta(mago, pos)) {
				cubo.cambia(false);
			}
		} else if (++cubo.discesa >= DURATA && !cubo.occupato()) {
			level.setBlock(pos, cubo.blocco, Cupola.SENZA_EFFETTI);
		}
	}

	/** Qualcuno e' dentro al posto del cubo: si aspetta che esca, per non murarlo. */
	private boolean occupato() {
		VoxelShape forma = this.blocco.getCollisionShape(this.level, this.worldPosition);
		if (forma.isEmpty()) {
			return false;
		}
		VoxelShape qui = forma.move(this.worldPosition.getX(), this.worldPosition.getY(), this.worldPosition.getZ());
		for (LivingEntity chi : this.level.getEntitiesOfClass(LivingEntity.class, qui.bounds(), e -> !e.isSpectator())) {
			if (Shapes.joinIsNotEmpty(qui, Shapes.create(chi.getBoundingBox().deflate(1.0E-4)), net.minecraft.world.phys.shapes.BooleanOp.AND)) {
				return true;
			}
		}
		return false;
	}

	static void tickClient(final Level level, final BlockPos pos, final BlockState state, final CuboFluttuanteBlockEntity cubo) {
		cubo.alzataPrima = cubo.alzata;
		cubo.alzata = Mth.clamp(cubo.alzata + (cubo.su ? 1 : -1), 0, DURATA);
	}

	@Override
	protected void saveAdditional(final ValueOutput output) {
		super.saveAdditional(output);
		output.store("Blocco", BlockState.CODEC, this.blocco);
		output.storeNullable("Mago", UUIDUtil.CODEC, this.mago);
		output.putBoolean("Su", this.su);
		output.putBoolean("Ostacolo", this.ostacolo);
		output.putInt("Carico", this.carico);
	}

	@Override
	protected void loadAdditional(final ValueInput input) {
		super.loadAdditional(input);
		this.blocco = input.read("Blocco", BlockState.CODEC).orElse(Blocks.AIR.defaultBlockState());
		this.mago = input.read("Mago", UUIDUtil.CODEC).orElse(null);
		this.su = input.getBooleanOr("Su", false);
		this.ostacolo = input.getBooleanOr("Ostacolo", false);
		this.carico = input.getIntOr("Carico", 0);
	}

	@Override
	public CompoundTag getUpdateTag(final HolderLookup.Provider registries) {
		return this.saveCustomOnly(registries);
	}

	@Override
	public ClientboundBlockEntityDataPacket getUpdatePacket() {
		return ClientboundBlockEntityDataPacket.create(this);
	}
}
