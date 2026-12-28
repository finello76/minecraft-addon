package it.finello76.minecraft.addon.pirata;

import it.finello76.minecraft.addon.pirata.BauleDelTesoroBlock.Parte;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.ContainerUser;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.ChestLidController;
import net.minecraft.world.level.block.entity.ContainerOpenersCounter;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/**
 * Il tesoro: 27 caselle come un baule. Quando i pirati lo trovano ci tengono dentro anche i conti della casa: che cosa
 * manca da costruire e quanti cubi restano da mettere con l'ultima moneta presa. Le monete spariscono una alla volta, una
 * ogni {@link #CUBI_PER_MONETA} cubi messi davvero: se le togli, i lavori si fermano.
 */
public class BauleDelTesoroBlockEntity extends RandomizableContainerBlockEntity {
	public static final int CUBI_PER_MONETA = 10;

	private NonNullList<ItemStack> items = NonNullList.withSize(27, ItemStack.EMPTY);
	private final ChestLidController coperchio = new ChestLidController();
	/** La casa che stanno costruendo (null: nessuna). */
	private @Nullable CasaPirati casa;
	/** Com'e' fatta l'ultima casa: serve ai pirati per scendere dai piani alti. */
	private CasaPirati.@Nullable Pianta pianta;
	private boolean trovato;
	/** Cubi ancora da mettere con l'ultima moneta presa, per ogni tipo di moneta. */
	private final int[] resto = new int[Valuta.values().length];
	/** Non ci riprovano prima di questo momento: in generale, e per ogni tipo di moneta (se non c'era posto). */
	private long riprova;
	private final long[] riprovaPer = new long[Valuta.values().length];
	/** L'ultima casa coi pavimenti, da collegare alla grotta, e l'ultima grotta. */
	private CasaPirati.@Nullable Pianta casaFatta;
	private @Nullable Grotta grotta;
	/** La casa e la grotta sono gia' collegate dal passaggio segreto. */
	private boolean passaggio;
	private long riprovaPassaggio;
	/** Perche' l'ultima volta non hanno trovato niente da fare (la chiave del messaggio). */
	private String problema = "";

	private final ContainerOpenersCounter aperture = new ContainerOpenersCounter() {
		@Override
		protected void onOpen(final Level level, final BlockPos pos, final BlockState state) {
		}

		@Override
		protected void onClose(final Level level, final BlockPos pos, final BlockState state) {
		}

		@Override
		protected void openerCountChanged(final Level level, final BlockPos pos, final BlockState state, final int previous, final int current) {
			BauleDelTesoroBlockEntity.this.aggiornaCoperchio(false);
		}

		@Override
		public boolean isOwnContainer(final Player player) {
			return player.containerMenu instanceof ChestMenu menu && menu.getContainer() == BauleDelTesoroBlockEntity.this;
		}
	};

	public BauleDelTesoroBlockEntity(final BlockPos pos, final BlockState state) {
		super(ModPirati.BAULE_BE, pos, state);
	}

	// ================================================================ monete

	/** Le monete d'oro (contando anche i blocchi di monete). */
	public int monete() {
		return this.monete(Valuta.ORO);
	}

	public int monete(final Valuta valuta) {
		int n = 0;
		for (ItemStack stack : this.items) {
			n += Valuta.di(stack) == valuta ? ModPirati.valore(stack) * stack.getCount() : 0;
		}
		return n;
	}

	/** Tutte le monete, di ogni tipo. */
	public int moneteInTutto() {
		return this.monete(Valuta.ORO) + this.monete(Valuta.BRONZO) + this.monete(Valuta.RAME);
	}

	private int cubi(final Valuta valuta) {
		return this.monete(valuta) * CUBI_PER_MONETA + this.resto[valuta.ordinal()];
	}

	/** Quanti cubi si possono ancora comprare per il lavoro in corso (o per una casa, se non ce ne sono). */
	public int cubi() {
		return (this.casa == null ? List.of(Valuta.ORO) : Valuta.per(this.casa.tipo())).stream().mapToInt(this::cubi).sum();
	}

	/** Paga un cubo del lavoro in corso (false: sono finite le monete giuste). */
	private boolean paga() {
		for (Valuta valuta : Valuta.per(this.casa.tipo())) {
			if (this.paga(valuta)) {
				return true;
			}
		}
		return false;
	}

	private boolean paga(final Valuta valuta) {
		int v = valuta.ordinal();
		if (this.resto[v] == 0) {
			// prima gli spiccioli, poi i blocchi di monete (che si cambiano: il resto torna nel baule)
			ItemStack soldo = ItemStack.EMPTY;
			for (ItemStack stack : this.items) {
				if (Valuta.di(stack) == valuta && (soldo.isEmpty() || ModPirati.valore(stack) <= ModPirati.valore(soldo))) {
					soldo = stack;
				}
			}
			if (soldo.isEmpty()) {
				return false;
			}
			int valore = ModPirati.valore(soldo);
			soldo.shrink(1);
			this.resto[v] = (1 + this.nonCiStanno(valuta, valore - 1)) * CUBI_PER_MONETA;
		}
		this.resto[v]--;
		this.setChanged();
		return true;
	}

	/** Toglie dal baule tutte le monete e i blocchi di monete (il resto lo lascia) e le da' a chi le prende. */
	List<ItemStack> svuota() {
		List<ItemStack> prese = new java.util.ArrayList<>();
		for (int i = 0; i < this.items.size(); i++) {
			if (Valuta.di(this.items.get(i)) != null) {
				prese.add(this.items.get(i));
				this.items.set(i, ItemStack.EMPTY);
			}
		}
		this.setChanged();
		return prese;
	}

	/** Mette nel baule questa pila; torna quello che non ci sta. */
	ItemStack aggiungi(final ItemStack pila) {
		ItemStack resto = pila.copy();
		for (int giro = 0; giro < 2; giro++) {
			for (int i = 0; i < this.items.size() && !resto.isEmpty(); i++) {
				ItemStack qui = this.items.get(i);
				if (giro == 0 && !qui.isEmpty() && ItemStack.isSameItemSameComponents(qui, resto)) {
					int quante = Math.min(resto.getCount(), qui.getMaxStackSize() - qui.getCount());
					qui.grow(quante);
					resto.shrink(quante);
				} else if (giro == 1 && qui.isEmpty()) {
					this.items.set(i, resto.copy());
					resto = ItemStack.EMPTY;
				}
			}
		}
		this.riprova = 0L;
		java.util.Arrays.fill(this.riprovaPer, 0L);
		this.riprovaPassaggio = 0L;
		this.setChanged();
		return resto;
	}

	/** Mette nel baule queste monete sciolte; torna quante non ci stanno. */
	private int nonCiStanno(final Valuta valuta, int monete) {
		for (int giro = 0; giro < 2; giro++) {
			for (int i = 0; i < this.items.size() && monete > 0; i++) {
				ItemStack stack = this.items.get(i);
				if (giro == 0 ? stack.is(valuta.moneta()) : stack.isEmpty()) {
					int quante = Math.min(monete, 64 - stack.getCount());
					this.items.set(i, new ItemStack(valuta.moneta(), stack.getCount() + quante));
					monete -= quante;
				}
			}
		}
		return monete;
	}

	// ================================================================ la casa

	public @Nullable CasaPirati casa() {
		return this.casa;
	}

	/** I pirati l'hanno gia' trovato. */
	public boolean trovato() {
		return this.trovato;
	}

	/** C'e' da scegliere un lavoro nuovo: ci sono monete, niente in corso e nessuno che ci sta ancora mettendo le mani. */
	public boolean pronto(final ServerLevel level) {
		long adesso = level.getGameTime();
		return this.casa == null && adesso >= this.riprova && this.aperture.getOpenerCount() == 0
			&& (this.siPuo(Valuta.ORO, 1, adesso) || this.siPuo(Valuta.BRONZO, Grotta.MONETE_MINIME, adesso) || this.siPuo(Valuta.RAME, Veliero.MONETE_MINIME, adesso) || this.daCollegare(adesso));
	}

	private boolean siPuo(final Valuta valuta, final int minimo, final long adesso) {
		return this.monete(valuta) >= minimo && adesso >= this.riprovaPer[valuta.ordinal()];
	}

	/** Ci sono sia la casa sia la grotta, ma non il passaggio segreto. */
	private boolean daCollegare(final long adesso) {
		return this.casaFatta != null && this.grotta != null && !this.passaggio && this.monete(Valuta.ORO) + this.monete(Valuta.BRONZO) > 0 && adesso >= this.riprovaPassaggio;
	}

	/**
	 * I pirati aprono il baule e decidono il prossimo lavoro: con l'oro una casa, col bronzo una grotta, poi (se ci sono tutte
	 * e due) il passaggio segreto che le unisce, e infine col rame una nave, che va nella grotta se c'e'.
	 */
	public boolean progetta(final ServerLevel level) {
		return this.progetta(level, null);
	}

	/** Come sopra, scegliendo il tipo di casa (per i test). */
	public boolean progetta(final ServerLevel level, final @Nullable String tipo) {
		long adesso = level.getGameTime();
		CasaPirati nuova = null;
		if (this.casaFatta == null && this.pianta != null && this.pianta.piani() > 0) {
			this.casaFatta = this.pianta; // le case fatte prima che esistessero le grotte
		}
		this.problema = "pirata.tesoro.niente_posto";
		// prima di tutto il passaggio segreto, se ci sono gia' la casa e la grotta: se no le monete finirebbero in un'altra grotta
		if (this.daCollegare(adesso)) {
			CasaPirati lavoro = Passaggio.progetta(level, this.casaFatta, this.grotta);
			if (lavoro != null && lavoro.costo() <= this.cubi(Valuta.BRONZO) + this.cubi(Valuta.ORO)) {
				nuova = lavoro;
			} else {
				this.riprovaPassaggio = adesso + 2400;
				if (lavoro != null) {
					// le monete non bastano: il bronzo si mette da parte
					this.problema = "pirata.tesoro.poco_bronzo";
					this.riprovaPer[Valuta.BRONZO.ordinal()] = adesso + 2400;
				}
			}
		}
		if (nuova == null && this.siPuo(Valuta.ORO, 1, adesso)) {
			nuova = CasaPirati.progetta(level, this.getBlockPos(), this.cubi(Valuta.ORO), level.getRandom(), tipo);
			if (nuova == null) {
				this.riprovaPer[Valuta.ORO.ordinal()] = adesso + 600;
			} else if (nuova.pianta().piani() > 0 && !this.passaggio) {
				this.casaFatta = nuova.pianta();
			}
		}
		if (nuova == null && this.siPuo(Valuta.BRONZO, Grotta.MONETE_MINIME, adesso)) {
			int cubi = this.cubi(Valuta.BRONZO);
			// con una casa da collegare si tiene da parte il bronzo per il passaggio segreto
			boolean risparmia = this.casaFatta != null && !this.passaggio && this.grotta == null && cubi >= Passaggio.CUBI * 2;
			Grotta.Progetto progetto = Grotta.progetta(level, this.getBlockPos(), risparmia ? cubi - Passaggio.CUBI : cubi, level.getRandom());
			if (progetto == null) {
				this.riprovaPer[Valuta.BRONZO.ordinal()] = adesso + 2400;
			} else {
				nuova = progetto.lavoro();
				// quella buona e' quella dove entrano le navi
				if (this.grotta == null || progetto.grotta().mare() && !this.passaggio) {
					this.grotta = progetto.grotta();
				}
			}
		}
		if (nuova == null && this.siPuo(Valuta.RAME, Veliero.MONETE_MINIME, adesso)) {
			nuova = Veliero.progetta(level, this.getBlockPos(), this.cubi(Valuta.RAME), level.getRandom(), this.grotta);
			if (nuova == null) {
				this.riprovaPer[Valuta.RAME.ordinal()] = adesso + 2400;
			}
		}
		if (nuova == null) {
			this.riprova = adesso + 600;
			return false;
		}
		this.casa = nuova;
		this.pianta = nuova.pianta();
		this.trovato = true;
		this.setChanged();
		this.aggiornaCoperchio(false);
		return true;
	}

	String problema() {
		return this.problema;
	}

	/** La grotta fatta con le monete di questo baule. */
	public @Nullable Grotta grotta() {
		return this.grotta;
	}

	/** La casa e la grotta sono collegate. */
	public boolean passaggio() {
		return this.passaggio;
	}

	/** Com'e' andato un colpo di martello. */
	public enum Colpo {
		MESSO, ASPETTA, SENZA_MONETE, FINITA
	}

	public CasaPirati.@Nullable Pianta pianta() {
		return this.pianta;
	}

	/** Mette il cubo che va in {@code pos}, uno di quelli da mettere adesso. */
	public Colpo costruisci(final ServerLevel level, final BlockPos pos) {
		if (this.casa == null) {
			return Colpo.FINITA;
		}
		if (this.casa.cubo(pos) == null) {
			return Colpo.ASPETTA; // l'ha appena messo un altro
		}
		CasaPirati.Stato stato = this.casa.guarda(level, pos);
		if (stato == CasaPirati.Stato.QUALCUNO) {
			return Colpo.ASPETTA;
		}
		if (stato == CasaPirati.Stato.OCCUPATO) {
			this.casa.salta(); // li' c'e' gia' qualcosa: non si tocca e non si paga
		} else {
			if (!CasaPirati.gratis(this.casa.cubo(pos)) && !this.paga()) {
				return Colpo.SENZA_MONETE;
			}
			this.casa.metti(level, pos, this.getBlockPos());
		}
		this.setChanged();
		if (this.casa.finita()) {
			this.passaggio |= this.casa.tipo().equals(Passaggio.TIPO);
			this.casa = null;
			this.setChanged();
			this.aggiornaCoperchio(false);
			return Colpo.FINITA;
		}
		return Colpo.MESSO;
	}

	// ================================================================ coperchio

	/** Il baule sta aperto finche' qualcuno ci guarda dentro o finche' i pirati lavorano. */
	void aggiornaCoperchio(final boolean chiuso) {
		if (!(this.level instanceof ServerLevel level) || this.isRemoved()) {
			return;
		}
		BlockPos pos = this.getBlockPos();
		BlockState stato = level.getBlockState(pos);
		if (!(stato.getBlock() instanceof BauleDelTesoroBlock)) {
			return;
		}
		Parte adesso = stato.getValue(BauleDelTesoroBlock.PARTE);
		boolean apri = this.casa != null || this.aperture.getOpenerCount() > 0;
		Parte voluta = apri ? Parte.APERTO : adesso == Parte.APERTO ? Parte.CHIUDE : chiuso ? Parte.CHIUSO : adesso;
		if (voluta == adesso) {
			return;
		}
		level.setBlock(pos, stato.setValue(BauleDelTesoroBlock.PARTE, voluta), Block.UPDATE_CLIENTS);
		if (voluta == Parte.CHIUDE) {
			level.scheduleTick(pos, stato.getBlock(), 12);
		}
		if (voluta != Parte.CHIUSO) {
			level.playSound(null, pos, voluta == Parte.APERTO ? SoundEvents.CHEST_OPEN : SoundEvents.CHEST_CLOSE, SoundSource.BLOCKS, 0.6F, 0.8F);
		}
	}

	/** Sul client, ogni tick. */
	void muoviCoperchio(final BlockState stato) {
		this.coperchio.shouldBeOpen(stato.getValue(BauleDelTesoroBlock.PARTE) == Parte.APERTO);
		this.coperchio.tickLid();
	}

	/** Per il disegno: da 0 (chiuso) a 1 (tutto aperto). */
	public float aperto(final float partialTicks) {
		return this.coperchio.getOpenness(partialTicks);
	}

	@Override
	public void startOpen(final ContainerUser user) {
		if (!this.remove && !user.getLivingEntity().isSpectator()) {
			this.aperture.incrementOpeners(user.getLivingEntity(), this.getLevel(), this.getBlockPos(), this.getBlockState(), user.getContainerInteractionRange());
		}
	}

	@Override
	public void stopOpen(final ContainerUser user) {
		if (!this.remove && !user.getLivingEntity().isSpectator()) {
			this.aperture.decrementOpeners(user.getLivingEntity(), this.getLevel(), this.getBlockPos(), this.getBlockState());
			// chi ha appena chiuso il baule magari ha messo altre monete: se prima non c'era posto, ci si riprova
			this.riprova = this.getLevel().getGameTime() + 40;
			java.util.Arrays.fill(this.riprovaPer, 0L);
			this.riprovaPassaggio = 0L;
		}
	}

	@Override
	public List<ContainerUser> getEntitiesWithContainerOpen() {
		return this.aperture.getEntitiesWithContainerOpen(this.getLevel(), this.getBlockPos());
	}

	/** Da aperto si vede se c'e' l'oro. */
	@Override
	public void setChanged() {
		super.setChanged();
		if (this.level instanceof ServerLevel level && !this.isRemoved()) {
			BlockState stato = level.getBlockState(this.getBlockPos());
			boolean pieno = this.moneteInTutto() > 0;
			if (stato.getBlock() instanceof BauleDelTesoroBlock && stato.getValue(BauleDelTesoroBlock.PIENO) != pieno) {
				level.setBlock(this.getBlockPos(), stato.setValue(BauleDelTesoroBlock.PIENO, pieno), Block.UPDATE_CLIENTS);
			}
		}
	}

	// ================================================================ contenitore

	@Override
	protected void saveAdditional(final ValueOutput output) {
		super.saveAdditional(output);
		if (!this.trySaveLootTable(output)) {
			ContainerHelper.saveAllItems(output, this.items);
		}
		output.storeNullable("casa", CasaPirati.CODEC, this.casa);
		output.storeNullable("pianta", CasaPirati.Pianta.CODEC, this.pianta);
		output.putBoolean("trovato", this.trovato);
		output.putInt("resto", this.resto[0]);
		output.putInt("resto_bronzo", this.resto[1]);
		output.putInt("resto_rame", this.resto[2]);
		output.storeNullable("casa_fatta", CasaPirati.Pianta.CODEC, this.casaFatta);
		output.storeNullable("grotta", Grotta.CODEC, this.grotta);
		output.putBoolean("passaggio", this.passaggio);
	}

	@Override
	protected void loadAdditional(final ValueInput input) {
		super.loadAdditional(input);
		this.items = NonNullList.withSize(this.getContainerSize(), ItemStack.EMPTY);
		if (!this.tryLoadLootTable(input)) {
			ContainerHelper.loadAllItems(input, this.items);
		}
		this.casa = input.read("casa", CasaPirati.CODEC).orElse(null);
		this.pianta = input.read("pianta", CasaPirati.Pianta.CODEC).orElse(null);
		this.trovato = input.getBooleanOr("trovato", false);
		this.resto[0] = input.getIntOr("resto", 0);
		this.resto[1] = input.getIntOr("resto_bronzo", 0);
		this.resto[2] = input.getIntOr("resto_rame", 0);
		this.casaFatta = input.read("casa_fatta", CasaPirati.Pianta.CODEC).orElse(null);
		this.grotta = input.read("grotta", Grotta.CODEC).orElse(null);
		this.passaggio = input.getBooleanOr("passaggio", false);
	}

	@Override
	public int getContainerSize() {
		return 27;
	}

	@Override
	protected NonNullList<ItemStack> getItems() {
		return this.items;
	}

	@Override
	protected void setItems(final NonNullList<ItemStack> items) {
		this.items = items;
	}

	@Override
	protected Component getDefaultName() {
		return Component.translatable("block.superpistoni.baule_del_tesoro");
	}

	@Override
	protected AbstractContainerMenu createMenu(final int containerId, final Inventory inventory) {
		return ChestMenu.threeRows(containerId, inventory, this);
	}
}
