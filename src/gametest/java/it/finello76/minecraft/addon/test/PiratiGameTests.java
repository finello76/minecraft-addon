package it.finello76.minecraft.addon.test;

import it.finello76.minecraft.addon.nave.ModNave;
import it.finello76.minecraft.addon.nave.Nave;
import it.finello76.minecraft.addon.nave.PezzoNaveBlock;
import it.finello76.minecraft.addon.nave.Rotta;
import it.finello76.minecraft.addon.pirata.BauleDelTesoroBlockEntity;
import it.finello76.minecraft.addon.pirata.CasaPirati;
import it.finello76.minecraft.addon.pirata.Ciurma;
import it.finello76.minecraft.addon.pirata.ModPirati;
import it.finello76.minecraft.addon.pirata.Pirata;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Test dei pirati. Il viaggio ha bisogno di un mare vero: si costruisce lontano dalle altre prove (ognuna nel suo posto),
 * con un'isoletta in mezzo e una barca con la bandiera dei pirati ormeggiata accanto.
 */
public class PiratiGameTests {
	private static final String AMBIENTE = "superpistoni-test:pirati";
	private static final String NOTTE = "superpistoni-test:pirati_notte";
	private static final int FLAGS = Block.UPDATE_CLIENTS;
	/** Mezzo lato del mare. */
	private static final int MARE = 44;
	/** Il mondo delle prove resta da una volta all'altra: ogni volta un posto nuovo, senza i pirati rimasti da una prova fallita. */
	private static final int QUESTA_VOLTA = new java.util.Random().nextInt(1000) * 200;

	/** Un mare quadrato con il pelo dell'acqua a o.y e un'isoletta 11x11 in mezzo (o e' sotto il centro dell'isola). */
	private static BlockPos isola(final GameTestHelper h, final int dove) {
		ServerLevel level = h.getLevel();
		BlockPos o = new BlockPos(3000 + dove * 500, h.absolutePos(BlockPos.ZERO).getY() + 20, 3000 + QUESTA_VOLTA);
		for (int cx = o.getX() - MARE >> 4; cx <= o.getX() + MARE >> 4; cx++) {
			for (int cz = o.getZ() - MARE >> 4; cz <= o.getZ() + MARE >> 4; cz++) {
				level.setChunkForced(cx, cz, true);
			}
		}
		for (int x = -MARE; x <= MARE; x++) {
			for (int z = -MARE; z <= MARE; z++) {
				boolean terra = Math.max(Math.abs(x), Math.abs(z)) == MARE || Math.max(Math.abs(x), Math.abs(z)) <= 5;
				level.setBlock(o.offset(x, -3, z), Blocks.STONE.defaultBlockState(), FLAGS);
				for (int y = -2; y <= 0; y++) {
					level.setBlock(o.offset(x, y, z), (terra ? Blocks.GRASS_BLOCK : Blocks.WATER).defaultBlockState(), FLAGS);
				}
				for (int y = 1; y <= 8; y++) {
					level.setBlock(o.offset(x, y, z), Blocks.AIR.defaultBlockState(), FLAGS); // il mondo delle prove resta da una volta all'altra
				}
			}
		}
		return o;
	}

	/** Barchetta 3x5 che guarda a sud, subito a est dell'isola, un blocco staccata; timone a z=-1. Il centro e' {@code o + (8, 0, 0)}. */
	private static BlockPos barca(final ServerLevel level, final BlockPos o, final boolean bandiera) {
		BlockPos b = o.offset(8, 0, 0);
		for (int x = -1; x <= 1; x++) {
			for (int z = -2; z <= 2; z++) {
				level.setBlock(b.offset(x, 0, z), ModNave.CUBO_GALLEGGIANTE.defaultBlockState(), FLAGS);
			}
		}
		BlockPos timone = b.offset(0, 1, -1);
		level.setBlock(timone, ModNave.TIMONE.defaultBlockState().setValue(PezzoNaveBlock.FACING, Direction.NORTH), FLAGS);
		for (int y = 1; y <= 3; y++) {
			level.setBlock(b.offset(0, y, 1), ModNave.ALBERO.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Y), FLAGS);
		}
		level.setBlock(b.offset(0, 3, 0), ModNave.VELE.getLast().defaultBlockState().setValue(PezzoNaveBlock.FACING, Direction.SOUTH), FLAGS);
		level.setBlock(b.offset(1, 1, 2), ModNave.CANNONE.defaultBlockState().setValue(PezzoNaveBlock.FACING, Direction.EAST), FLAGS);
		if (bandiera) {
			level.setBlock(b.offset(0, 4, 1), ModNave.BANDIERA_PIRATA.defaultBlockState().setValue(PezzoNaveBlock.FACING, Direction.SOUTH), FLAGS);
		}
		return timone;
	}

	private static Pirata pirata(final ServerLevel level, final BlockPos dove) {
		return ModPirati.PIRATA.spawn(level, dove, EntitySpawnReason.SPAWN_ITEM_USE);
	}

	private static Map<BlockPos, BlockState> foto(final ServerLevel level, final BlockPos o) {
		Map<BlockPos, BlockState> foto = new HashMap<>();
		for (BlockPos pos : BlockPos.betweenClosed(o.offset(-MARE, -3, -MARE), o.offset(MARE, 26, MARE))) {
			BlockState stato = level.getBlockState(pos);
			if (!stato.isAir()) {
				foto.put(pos.immutable(), stato.is(Blocks.DIRT) ? Blocks.GRASS_BLOCK.defaultBlockState() : stato);
			}
		}
		return foto;
	}

	private static void pulisci(final ServerLevel level, final BlockPos o) {
		level.getEntitiesOfClass(net.minecraft.world.entity.Entity.class, new AABB(o).inflate(MARE + 4), e -> !(e instanceof net.minecraft.world.entity.player.Player))
			.forEach(net.minecraft.world.entity.Entity::discard);
		for (int cx = o.getX() - MARE >> 4; cx <= o.getX() + MARE >> 4; cx++) {
			for (int cz = o.getZ() - MARE >> 4; cz <= o.getZ() + MARE >> 4; cz++) {
				level.setChunkForced(cx, cz, false);
			}
		}
	}

	/** Casa e' dove nascono; scacciano gli zombi e non se la prendono col giocatore. */
	@GameTest(maxTicks = 400)
	public void nasceEScacciaIMostri(final GameTestHelper h) {
		for (int x = 0; x < 8; x++) {
			for (int z = 0; z < 8; z++) {
				h.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
			}
		}
		Pirata p = pirata(h.getLevel(), h.absolutePos(new BlockPos(2, 1, 2)));
		Zombie z = h.spawn(EntityTypes.ZOMBIE, new BlockPos(5, 1, 5));
		z.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_HELMET));
		p.hurtServer(h.getLevel(), h.getLevel().damageSources().playerAttack(h.makeMockPlayer(GameType.SURVIVAL)), 1.0F);
		h.assertTrue(p.getTarget() == null, "col giocatore il pirata deve restare amico");
		h.succeedWhen(() -> {
			h.assertTrue(p.isAlive() && p.hasHome(), "il pirata non ha casa o e' morto (vita " + p.getHealth() + ")");
			h.assertTrue(p.getHomePosition().closerThan(h.absolutePos(new BlockPos(2, 1, 2)), 6.0), "casa in " + p.getHomePosition());
			h.assertTrue(!z.isAlive(), "lo zombi doveva essere scacciato");
		});
	}

	/** Portato al guinzaglio da un'altra parte e staccato, il pirata abita li'. */
	@GameTest(maxTicks = 100)
	public void traslocaAlGuinzaglio(final GameTestHelper h) {
		for (int x = 0; x < 8; x++) {
			for (int z = 0; z < 8; z++) {
				h.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
			}
		}
		Pirata p = pirata(h.getLevel(), h.absolutePos(new BlockPos(1, 1, 1)));
		h.runAfterDelay(5, () -> {
			h.assertTrue(p.getHomePosition().equals(h.absolutePos(new BlockPos(1, 1, 1))), "prima casa: " + p.getHomePosition());
			net.minecraft.world.entity.player.Player amico = h.makeMockPlayer(GameType.SURVIVAL);
			amico.snapTo(h.absoluteVec(new Vec3(6.5, 1.0, 6.5)), 0.0F, 0.0F);
			p.setLeashedTo(amico, true);
			p.snapTo(h.absoluteVec(new Vec3(6.5, 1.0, 5.5)), 0.0F, 0.0F);
		});
		h.runAfterDelay(10, p::removeLeash);
		h.runAfterDelay(20, () -> {
			h.assertTrue(p.hasHome() && p.getHomeRadius() == Pirata.RAGGIO_CASA, "doveva avere una casa nuova");
			h.assertTrue(p.getHomePosition().closerThan(h.absolutePos(new BlockPos(6, 1, 5)), 3.0), "seconda casa: " + p.getHomePosition().subtract(h.absolutePos(BlockPos.ZERO)));
			h.succeed();
		});
	}

	/** In un mare grande vanno lontano, e scegliere la rotta non blocca il gioco. */
	@GameTest(maxTicks = 200, environment = AMBIENTE)
	public void mareGrande(final GameTestHelper h) {
		ServerLevel level = h.getLevel();
		int mezzo = 170;
		BlockPos o = new BlockPos(12000, h.absolutePos(BlockPos.ZERO).getY() + 20, 3000 + QUESTA_VOLTA);
		BlockPos.betweenClosed(o.getX() - mezzo >> 4, 0, o.getZ() - mezzo >> 4, o.getX() + mezzo >> 4, 0, o.getZ() + mezzo >> 4).forEach(c -> level.setChunkForced(c.getX(), c.getZ(), true));
		for (int x = -mezzo; x <= mezzo; x++) {
			for (int z = -mezzo; z <= mezzo; z++) {
				level.setBlock(o.offset(x, -1, z), Blocks.STONE.defaultBlockState(), FLAGS);
				level.setBlock(o.offset(x, 0, z), Blocks.WATER.defaultBlockState(), FLAGS);
			}
		}
		BlockPos timone = barca(level, o, true);
		h.runAfterDelay(100, () -> {
			var nave = it.finello76.minecraft.addon.nave.Varo.guarda(level, timone);
			double lontano = 0.0;
			long lento = 0L;
			for (int n = 0; n < 6; n++) {
				long inizio = System.nanoTime();
				Rotta rotta = Rotta.progetta(level, nave, net.minecraft.util.RandomSource.create(n));
				lento = n == 0 ? 0L : Math.max(lento, (System.nanoTime() - inizio) / 1000000L);
				h.assertTrue(rotta != null, "niente rotta");
				lontano = Math.max(lontano, rotta.punti().stream().mapToDouble(q -> q.distanceTo(rotta.ormeggio())).max().orElse(0.0));
			}
			it.finello76.minecraft.addon.SuperPistoni.LOGGER.info("[TEST PIRATI] mare grande: fino a {} blocchi, rotta scelta in {} ms al massimo", (int) lontano, lento);
			BlockPos.betweenClosed(o.getX() - mezzo >> 4, 0, o.getZ() - mezzo >> 4, o.getX() + mezzo >> 4, 0, o.getZ() + mezzo >> 4).forEach(c -> level.setChunkForced(c.getX(), c.getZ(), false));
			h.assertTrue(lontano > 130.0, "arrivano solo a " + lontano + " blocchi");
			h.assertTrue(lento < 400L, "scegliere la rotta blocca il gioco per " + lento + " ms");
			h.succeed();
		});
	}

	/** Senza bandiera, con la nave attaccata a terra o chiusa in una pozza i pirati non toccano niente. */
	@GameTest(maxTicks = 100, environment = AMBIENTE)
	public void leNaviDegliAltriNonSiToccano(final GameTestHelper h) {
		ServerLevel level = h.getLevel();
		BlockPos o = isola(h, 0);
		BlockPos timone = barca(level, o, false);
		Pirata p = pirata(level, o.above());
		h.runAfterDelay(20, () -> {
			h.assertTrue(p.hasHome(), "il pirata non ha casa");
			h.assertTrue(Ciurma.chiama(level, p, null) == Ciurma.Esito.NIENTE_NAVE, "senza bandiera la nave non e' dei pirati");
			level.setBlock(o.offset(8, 4, 1), ModNave.BANDIERA_PIRATA.defaultBlockState(), FLAGS);
			// una passerella di legno dalla nave all'isola
			level.setBlock(o.offset(6, 1, 0), Blocks.OAK_PLANKS.defaultBlockState(), FLAGS);
			level.setBlock(o.offset(7, 1, 0), Blocks.OAK_PLANKS.defaultBlockState(), FLAGS);
			level.setBlock(o.offset(5, 1, 0), Blocks.OAK_PLANKS.defaultBlockState(), FLAGS);
			Ciurma.Esito attaccata = Ciurma.chiama(level, p, null);
			h.assertTrue(attaccata == Ciurma.Esito.ATTACCATA, "la nave attaccata all'isola non deve salpare: " + attaccata);
			for (int x = 5; x <= 7; x++) {
				level.setBlock(o.offset(x, 1, 0), Blocks.AIR.defaultBlockState(), FLAGS);
			}
			// un recinto di pietra intorno alla barca
			for (int x = 6; x <= 11; x++) {
				for (int z = -4; z <= 4; z++) {
					if (x == 6 || x == 11 || Math.abs(z) == 4) {
						level.setBlock(o.offset(x, 0, z), Blocks.STONE.defaultBlockState(), FLAGS);
					}
				}
			}
			Ciurma.Esito chiusa = Ciurma.chiama(level, p, null);
			h.assertTrue(chiusa == Ciurma.Esito.POCO_MARE, "chiusa nel recinto la nave non puo' salpare: " + chiusa);
			h.assertTrue(level.getBlockState(timone).is(ModNave.TIMONE), "la nave non andava toccata");
			pulisci(level, o);
			h.succeed();
		});
	}

	/**
	 * Tre pirati salpano: la nave esce, gira in mare senza mai toccare terra e torna. Alla fine ogni blocco del mondo e'
	 * esattamente dov'era prima e i pirati sono di nuovo sull'isola.
	 */
	@GameTest(maxTicks = 4000, environment = AMBIENTE)
	public void viaggioEritorno(final GameTestHelper h) {
		ServerLevel level = h.getLevel();
		BlockPos o = isola(h, 1);
		barca(level, o, true);
		List<Pirata> pirati = List.of(pirata(level, o.offset(2, 1, 0)), pirata(level, o.offset(0, 1, 2)), pirata(level, o.offset(-2, 1, -2)));
		Map<BlockPos, BlockState> prima = foto(level, o);
		Vec3 ormeggio = new Vec3(o.getX() + 8.5, o.getY(), o.getZ() + 0.5);
		Nave[] nave = new Nave[1];
		double[] lontano = new double[1];
		int[] fasi = new int[1];
		boolean[] ricaricata = new boolean[1];
		h.runAfterDelay(20, () -> {
			Ciurma.Esito esito = Ciurma.chiama(level, pirati.getFirst(), null);
			h.assertTrue(esito == Ciurma.Esito.SI, "la ciurma doveva salpare: " + esito);
			h.assertTrue(pirati.stream().allMatch(p -> p.chiamata() != null), "dovevano essere chiamati tutti e tre");
		});
		h.onEachTick(() -> {
			if (nave[0] == null) {
				nave[0] = level.getEntities(ModNave.NAVE, n -> n.position().closerThan(ormeggio, 6.0)).stream().findFirst().orElse(null);
				if (nave[0] != null) {
					h.assertTrue(nave[0].inRotta(), "la nave doveva avere una rotta");
					h.assertTrue(nave[0].getPassengers().size() == 3, "a bordo: " + nave[0].getPassengers().size());
				}
				return;
			}
			Nave n = nave[0];
			if (n.isRemoved()) {
				return;
			}
			h.assertTrue(n.asciutti(n.position(), n.getYRot()) == 0, "la nave e' finita a terra in " + n.position());
			h.assertTrue(n.position().y == ormeggio.y, "la nave non sta a galla: " + n.position());
			lontano[0] = Math.max(lontano[0], n.position().distanceTo(ormeggio));
			Rotta r = n.getRotta();
			if (r != null) {
				fasi[0] |= 1 << r.fase();
				if (r.fase() == Rotta.NAVIGA && !ricaricata[0] && lontano[0] > 12.0) {
					// la rotta sopravvive al salvataggio del mondo
					ricaricata[0] = true;
					var nbt = net.minecraft.world.level.storage.TagValueOutput.createWithContext(net.minecraft.util.ProblemReporter.DISCARDING, level.registryAccess());
					n.saveWithoutId(nbt);
					Nave copia = ModNave.NAVE.create(level, EntitySpawnReason.LOAD);
					copia.load(net.minecraft.world.level.storage.TagValueInput.create(net.minecraft.util.ProblemReporter.DISCARDING, level.registryAccess(), nbt.buildResult()));
					h.assertTrue(copia.inRotta() && copia.getRotta().punti().equals(r.punti()) && copia.getRotta().fase() == r.fase(), "la rotta si e' persa salvando");
				}
			}
		});
		h.succeedWhen(() -> {
			h.assertTrue(nave[0] != null && nave[0].isRemoved(), "la nave non e' ancora tornata");
			h.assertTrue(fasi[0] == 15, "fasi del viaggio: " + fasi[0]);
			h.assertTrue(lontano[0] > 15.0, "la nave si e' allontanata solo di " + lontano[0]);
			for (Pirata p : pirati) {
				h.assertTrue(p.isAlive() && !p.isPassenger() && Math.abs(p.getX() - o.getX() - 0.5) < 6.0 && Math.abs(p.getZ() - o.getZ() - 0.5) < 6.0,
					"un pirata non e' tornato sull'isola: " + p.position().subtract(Vec3.atLowerCornerOf(o)));
			}
			Map<BlockPos, BlockState> dopo = foto(level, o);
			for (BlockPos pos : prima.keySet()) {
				h.assertTrue(prima.get(pos).equals(dopo.get(pos)), "in " + pos.subtract(o) + " c'era " + prima.get(pos) + " e adesso " + dopo.get(pos));
			}
			h.assertTrue(prima.size() == dopo.size(), "blocchi in piu': " + (dopo.size() - prima.size()));
			pulisci(level, o);
		});
	}

	/** Mette il baule con dentro le monete. */
	private static BauleDelTesoroBlockEntity tesoro(final ServerLevel level, final BlockPos pos, final int monete) {
		level.setBlock(pos, ModPirati.BAULE_DEL_TESORO.defaultBlockState(), FLAGS);
		BauleDelTesoroBlockEntity baule = (BauleDelTesoroBlockEntity) level.getBlockEntity(pos);
		for (int n = monete, i = 0; n > 0; n -= 64, i++) {
			baule.setItem(i, new net.minecraft.world.item.ItemStack(ModPirati.MONETA_D_ORO, Math.min(64, n)));
		}
		return baule;
	}

	/** Riempie di terra tutto il quadrato della prova: un prato grande. */
	private static BlockPos prato(final GameTestHelper h, final int dove) {
		BlockPos o = isola(h, dove);
		for (int x = -MARE; x <= MARE; x++) {
			for (int z = -MARE; z <= MARE; z++) {
				h.getLevel().setBlock(o.offset(x, 0, z), Blocks.GRASS_BLOCK.defaultBlockState(), FLAGS);
				for (int y = 9; y <= 30; y++) {
					h.getLevel().setBlock(o.offset(x, y, z), Blocks.AIR.defaultBlockState(), FLAGS);
				}
			}
		}
		return o;
	}

	/** Le monete si spendono quasi tutte, mai piu' di 10 cubi a moneta; con tante monete ci sono tutti i tipi di casa. */
	@GameTest(maxTicks = 200, environment = AMBIENTE)
	public void piuMonetePiuCasa(final GameTestHelper h) {
		ServerLevel level = h.getLevel();
		BlockPos o = prato(h, 3);
		h.assertTrue(CasaPirati.costoCasetta() <= 100, "la casetta costa " + CasaPirati.costoCasetta());
		java.util.Set<String> tipi = new java.util.HashSet<>();
		for (int monete : new int[] {1, 2, 3, 5, 8, 10, 15, 20, 30, 50, 80, 120, 180, 250}) {
			long inizio = System.nanoTime();
			CasaPirati casa = CasaPirati.progetta(level, o.above(), monete * 10, net.minecraft.util.RandomSource.create(monete));
			h.assertTrue(casa != null, "niente casa con " + monete + " monete");
			it.finello76.minecraft.addon.SuperPistoni.LOGGER.info("[TEST TESORO] {} monete: {} di {} cubi ({} ms)", monete, casa.tipo(), casa.totale(), (System.nanoTime() - inizio) / 1000000);
			h.assertTrue(casa.totale() <= monete * 10, monete + " monete, ma la casa costa " + casa.totale());
			h.assertTrue(monete > 180 || casa.totale() >= monete * 7, monete + " monete e usa solo " + casa.totale() + " cubi");
			tipi.add(casa.tipo());
		}
		for (String tipo : new String[] {"TAVERNA", "TORRE", "NAVE"}) {
			for (int monete : new int[] {25, 40, 60, 90}) {
				CasaPirati casa = CasaPirati.progetta(level, o.above(), monete * 10, net.minecraft.util.RandomSource.create(7), tipo);
				it.finello76.minecraft.addon.SuperPistoni.LOGGER.info("[TEST TESORO] {} monete, {}: {} di {} cubi", monete, tipo, casa.tipo(), casa.totale());
				tipi.add(casa.tipo());
			}
		}
		h.assertTrue(tipi.size() == 5, "tipi di casa: " + tipi);
		pulisci(level, o);
		h.succeed();
	}

	/**
	 * Il tesoro su un'altra isola: i pirati lo vedono dalla nave, ci vanno, e costruiscono la casa pagando una moneta ogni 10
	 * cubi. Il muretto del giocatore non si tocca e la nave torna al suo ormeggio.
	 */
	@GameTest(maxTicks = 6000, environment = AMBIENTE)
	public void trovanoIlTesoroECostruiscono(final GameTestHelper h) {
		ServerLevel level = h.getLevel();
		BlockPos o = isola(h, 4);
		BlockPos timone = barca(level, o, true);
		BlockPos t = o.offset(-26, 0, 24);
		for (int x = -9; x <= 9; x++) {
			for (int z = -9; z <= 9; z++) {
				for (int y = -2; y <= 0; y++) {
					level.setBlock(t.offset(x, y, z), Blocks.SAND.defaultBlockState(), FLAGS);
				}
			}
		}
		for (int x = -2; x <= 2; x++) {
			level.setBlock(t.offset(x, 1, 8), Blocks.STONE_BRICKS.defaultBlockState(), FLAGS);
		}
		int monete = 30;
		ora(level, "day"); // di notte dormono
		BlockPos dove = t.offset(0, 1, -6);
		BauleDelTesoroBlockEntity baule = tesoro(level, dove, monete);
		List<Pirata> pirati = List.of(pirata(level, o.offset(2, 1, 0)), pirata(level, o.offset(0, 1, 2)), pirata(level, o.offset(-2, 1, -2)));
		Map<BlockPos, BlockState> prima = foto(level, o);
		CasaPirati[] casa = new CasaPirati[1];
		h.runAfterDelay(20, () -> {
			Ciurma.Esito esito = Ciurma.chiama(level, pirati.getFirst(), null);
			h.assertTrue(esito == Ciurma.Esito.SI, "la ciurma doveva salpare: " + esito);
		});
		h.onEachTick(() -> {
			if (casa[0] == null) {
				casa[0] = baule.casa();
			}
		});
		h.succeedWhen(() -> {
			h.assertTrue(casa[0] != null, "non hanno ancora trovato il tesoro");
			h.assertTrue(baule.casa() == null, "mancano ancora " + casa[0].mancano() + " cubi, monete " + baule.monete());
			for (Pirata p : pirati) {
				h.assertTrue(p.isAlive() && !p.isPassenger() && p.getHomePosition().equals(dove) && p.position().closerThan(Vec3.atCenterOf(dove), 30.0),
					"i pirati dovevano abitare tutti accanto al tesoro: " + p.position().subtract(Vec3.atLowerCornerOf(o)) + " vivo " + p.isAlive() + " a bordo " + p.isPassenger() + " casa " + p.getHomePosition().subtract(o)
						+ " navi " + level.getEntities(ModNave.NAVE, n -> n.position().closerThan(Vec3.atCenterOf(o), 90.0)).stream().map(n -> n.position().subtract(Vec3.atLowerCornerOf(o)) + " " + (n.getRotta() == null ? "-" : n.getRotta().fase())).toList());
			}
			h.assertTrue(level.getBlockState(timone).is(ModNave.TIMONE), "la nave doveva tornare all'ormeggio");
			int nuovi = 0;
			Map<BlockPos, BlockState> dopo = foto(level, o);
			for (Map.Entry<BlockPos, BlockState> e : prima.entrySet()) {
				BlockState adesso = dopo.get(e.getKey());
				if (!e.getValue().is(Blocks.SAND) && !e.getValue().is(ModPirati.BAULE_DEL_TESORO)) {
					h.assertTrue(e.getValue().equals(adesso), "in " + e.getKey().subtract(o) + " c'era " + e.getValue() + " e adesso " + adesso);
				} else if (e.getValue().is(Blocks.SAND) && !e.getValue().equals(adesso)) {
					nuovi++;
				}
			}
			int letti = 0;
			for (Map.Entry<BlockPos, BlockState> e : dopo.entrySet()) {
				nuovi += prima.containsKey(e.getKey()) ? 0 : 1;
				boolean meta = e.getValue().is(net.minecraft.tags.BlockTags.BEDS) && e.getValue().getValue(BedBlock.PART) == BedPart.HEAD
					|| e.getValue().getBlock() instanceof net.minecraft.world.level.block.DoorBlock
						&& e.getValue().getValue(net.minecraft.world.level.block.DoorBlock.HALF) == net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER;
				nuovi -= meta ? 1 : 0;
				letti += e.getValue().is(net.minecraft.tags.BlockTags.BEDS) ? 1 : 0;
			}
			nuovi += level.getEntitiesOfClass(net.minecraft.world.entity.decoration.ItemFrame.class, new AABB(dove).inflate(40.0)).size(); // le mappe appese
			int spese = monete - baule.monete();
			it.finello76.minecraft.addon.SuperPistoni.LOGGER.info("[TEST TESORO] casa di {} cubi, nel mondo {}, monete spese {}", casa[0].totale(), nuovi, spese);
			h.assertTrue(spese == (nuovi + 9) / 10, nuovi + " cubi ma " + spese + " monete");
			h.assertTrue(nuovi >= 200, "con 30 monete la casa ha solo " + nuovi + " cubi");
			h.assertTrue(letti >= 2, "nella casa manca il letto");
			pulisci(level, o);
		});
	}

	/**
	 * Una torre: i pirati salgono per la scala a pioli e lavorano ai piani di sopra, un po' distanti tra loro; finita la
	 * torre sono tutti giu', nessuno resta incastrato in alto.
	 */
	@GameTest(maxTicks = 5000, environment = AMBIENTE)
	public void salgonoEScendono(final GameTestHelper h) {
		ServerLevel level = h.getLevel();
		BlockPos o = prato(h, 6);
		ora(level, "day");
		BlockPos dove = o.above();
		BauleDelTesoroBlockEntity baule = tesoro(level, dove, 40);
		h.assertTrue(baule.progetta(level, "TORRE"), "niente posto per la torre");
		CasaPirati casa = baule.casa();
		h.assertTrue(casa.tipo().equals("TORRE") && casa.pianta().piani() >= 3, "doveva essere una torre alta: " + casa.tipo() + " " + casa.pianta().piani());
		List<Pirata> pirati = List.of(pirata(level, o.offset(2, 1, -3)), pirata(level, o.offset(-2, 1, -3)), pirata(level, o.offset(3, 1, 2)), pirata(level, o.offset(-3, 1, 2)));
		int[] conti = new int[4];
		long inizio = level.getGameTime();
		h.onEachTick(() -> {
			if (baule.casa() == null) {
				return;
			}
			conti[3] = (int) (level.getGameTime() - inizio);
			for (Pirata p : pirati) {
				if (p.getY() >= casa.pianta().piedi(1) - 0.1) {
					conti[0]++; // tick passati ai piani di sopra
				}
				if (p.postoDiLavoro() != null) {
					double vicino = pirati.stream().filter(a -> a != p).mapToDouble(a -> a.distanceTo(p)).min().orElse(9.0);
					conti[1]++;
					conti[2] += vicino < 1.0 ? 1 : 0;
				}
			}
		});
		h.succeedWhen(() -> {
			h.assertTrue(baule.casa() == null, "mancano ancora " + casa.mancano() + " cubi su " + casa.totale() + " " + pirati.stream().map(p -> p.position().subtract(Vec3.atLowerCornerOf(o)) + "->" + p.postoDiLavoro()).toList());
			for (Pirata p : pirati) {
				h.assertTrue(p.onGround() && p.getY() < casa.pianta().piedi(0) + 1.5, "un pirata e' rimasto in alto: " + p.position().subtract(Vec3.atLowerCornerOf(o)));
			}
			it.finello76.minecraft.addon.SuperPistoni.LOGGER.info("[TEST TESORO] torre di {} cubi in {} tick; tick in alto {}, attaccati {} su {}", casa.totale(), conti[3], conti[0], conti[2], conti[1]);
			h.assertTrue(conti[0] > 400, "i pirati dovevano salire: in alto solo per " + conti[0] + " tick");
			h.assertTrue(conti[2] < conti[1] / 5, "lavorano troppo attaccati: " + conti[2] + " tick su " + conti[1]);
			for (int y = casa.pianta().piedi(0); y < casa.pianta().piedi(casa.pianta().piani() - 1); y++) {
				h.assertTrue(level.getBlockState(casa.pianta().scala().atY(y)).is(Blocks.LADDER), "manca un piolo della scala a y=" + y);
			}
			pulisci(level, o);
		});
	}

	/** Il baule rotto a meta' lavori: niente crash (era successo), e chi e' in alto torna giu'. */
	@GameTest(maxTicks = 3000, environment = AMBIENTE)
	public void bauleRottoDuranteILavori(final GameTestHelper h) {
		ServerLevel level = h.getLevel();
		BlockPos o = prato(h, 7);
		ora(level, "day");
		BlockPos dove = o.above();
		BauleDelTesoroBlockEntity baule = tesoro(level, dove, 40);
		h.assertTrue(baule.progetta(level, "TORRE"), "niente posto per la torre");
		int sopra = baule.casa().pianta().piedi(1);
		List<Pirata> pirati = List.of(pirata(level, o.offset(2, 1, -3)), pirata(level, o.offset(-2, 1, -3)));
		int[] rotto = new int[1];
		h.succeedWhen(() -> {
			if (rotto[0] == 0) {
				h.assertTrue(pirati.stream().anyMatch(p -> p.getY() >= sopra - 0.1), "nessuno e' ancora salito");
				level.setBlockAndUpdate(dove, Blocks.AIR.defaultBlockState());
				rotto[0] = (int) h.getTick();
			}
			h.assertTrue(h.getTick() > rotto[0] + 200, "aspetto un po'");
			h.assertTrue(pirati.stream().allMatch(p -> p.isAlive() && p.getY() < o.getY() + 2.5), "dovevano essere tutti giu'");
			pulisci(level, o);
		});
	}

	/**
	 * A piedi: il baule e' a piu' di 80 blocchi, in cima a un muro alto 7, con dentro un blocco da 20 monete. Lo trovano, costruiscono,
	 * e quando si aggiungono 3 monete fanno qualcos'altro anche con quelle.
	 */
	@GameTest(maxTicks = 7000, environment = AMBIENTE)
	public void aPiediEMoneteAggiunte(final GameTestHelper h) {
		ServerLevel level = h.getLevel();
		BlockPos o = prato(h, 8);
		ora(level, "day");
		BlockPos dove = o.offset(-28, 8, 10);
		for (int y = 1; y <= 7; y++) {
			level.setBlock(dove.atY(o.getY() + y), Blocks.STONE_BRICKS.defaultBlockState(), FLAGS);
		}
		BauleDelTesoroBlockEntity baule = tesoro(level, dove, 0);
		baule.setItem(3, new net.minecraft.world.item.ItemStack(ModPirati.BLOCCHI_DI_MONETE.get(1)));
		h.assertTrue(baule.monete() == 20, "un blocco da 20 vale " + baule.monete());
		List<Pirata> pirati = List.of(pirata(level, o.offset(38, 1, -38)), pirata(level, o.offset(38, 1, -35)), pirata(level, o.offset(36, 1, -38)));
		CasaPirati[] case_ = new CasaPirati[2];
		h.onEachTick(() -> {
			CasaPirati casa = baule.casa();
			if (casa == null) {
				if (case_[0] != null && baule.monete() == 0 && case_[1] == null && case_[0].finita()) {
					baule.setItem(0, new net.minecraft.world.item.ItemStack(ModPirati.MONETA_D_ORO, 3));
				}
			} else if (case_[0] == null) {
				case_[0] = casa;
			} else if (casa != case_[0]) {
				case_[1] = casa;
			}
			if (case_[1] == null && casa != null) {
				h.assertTrue(baule.cubi() + casa.totale() - casa.mancano() <= 205, // (qualche cubo saltato perche' li' c'era gia' qualcosa non si paga)
					 "i conti non tornano: " + baule.cubi() + " cubi ancora, " + (casa.totale() - casa.mancano()) + " messi");
			}
		});
		h.succeedWhen(() -> {
			h.assertTrue(case_[0] != null, "non hanno trovato il baule a piedi: " + pirati.stream().map(p -> p.position().subtract(Vec3.atLowerCornerOf(o))).toList());
			h.assertTrue(case_[0].totale() >= 140, "con 20 monete solo " + case_[0].totale() + " cubi");
			h.assertTrue(case_[1] != null && case_[1].finita(), "le monete aggiunte non sono state usate: ce ne sono " + baule.monete());
			h.assertTrue(baule.monete() == 0, "avanzano " + baule.monete() + " monete");
			h.assertTrue(pirati.stream().allMatch(p -> p.getHomePosition().equals(dove)), "dovevano traslocare tutti");
			pulisci(level, o);
		});
	}

	/**
	 * Tolte le monete a meta' lavori e poi rimesse, i pirati ricominciano e finiscono; e mentre aspettano non stanno
	 * ammucchiati uno sull'altro. Si prova in tre case diverse e in momenti diversi dei lavori.
	 */
	@GameTest(maxTicks = 9000, environment = AMBIENTE)
	public void moneteTolteERimesseTorre(final GameTestHelper h) {
		togliERimetti(h, 9, "TORRE", 40, 0.35);
	}

	@GameTest(maxTicks = 9000, environment = AMBIENTE)
	public void moneteTolteERimesseTaverna(final GameTestHelper h) {
		togliERimetti(h, 10, "TAVERNA", 60, 0.75);
	}

	@GameTest(maxTicks = 9000, environment = AMBIENTE)
	public void moneteTolteERimesseNave(final GameTestHelper h) {
		togliERimetti(h, 11, "NAVE", 60, 0.6);
	}

	private static void togliERimetti(final GameTestHelper h, final int posto, final String tipo, final int monete, final double quando) {
		ServerLevel level = h.getLevel();
		BlockPos o = prato(h, posto);
		ora(level, "day");
		BauleDelTesoroBlockEntity baule = tesoro(level, o.above(), monete);
		h.assertTrue(baule.progetta(level, tipo), "niente posto: " + tipo);
		CasaPirati casa = baule.casa();
		List<Pirata> pirati = List.of(pirata(level, o.offset(2, 1, -3)), pirata(level, o.offset(-2, 1, -3)), pirata(level, o.offset(3, 1, 2)), pirata(level, o.offset(-3, 1, 2)));
		List<net.minecraft.world.item.ItemStack> tolte = new java.util.ArrayList<>();
		long[] tempi = new long[2];
		int[] mancavano = new int[1];
		h.onEachTick(() -> {
			if (h.getTick() % 1500 == 0) {
				ora(level, "day");
			}
			if (tempi[0] == 0 && casa.mancano() < casa.totale() * (1.0 - quando)) {
				for (int i = 0; i < baule.getContainerSize(); i++) {
					tolte.add(baule.removeItemNoUpdate(i));
				}
				baule.setChanged();
				tempi[0] = h.getTick();
			} else if (tempi[0] > 0 && tempi[1] == 0 && h.getTick() == tempi[0] + 400) {
				mancavano[0] = casa.mancano();
				String dove = pirati.stream().map(p -> p.position().subtract(Vec3.atLowerCornerOf(o)).toString()).toList().toString();
				it.finello76.minecraft.addon.SuperPistoni.LOGGER.info("[TEST TESORO] {} senza monete: {}", tipo, dove);
				for (Pirata p : pirati) {
					for (Pirata q : pirati) {
						h.assertTrue(p == q || p.distanceTo(q) > 0.55, "senza monete stanno uno sull'altro: " + dove);
					}
				}
				for (int i = 0; i < tolte.size(); i++) {
					baule.setItem(i, tolte.get(i));
				}
				tempi[1] = h.getTick();
			} else if (tempi[1] > 0 && h.getTick() == tempi[1] + 400) {
				it.finello76.minecraft.addon.SuperPistoni.LOGGER.info("[TEST TESORO] {} rimesse: mancavano {}, adesso {}; {}", tipo, mancavano[0], casa.mancano(),
					pirati.stream().map(p -> p.position().subtract(Vec3.atLowerCornerOf(o)) + "->" + (p.postoDiLavoro() == null ? null : p.postoDiLavoro().subtract(o))).toList());
				h.assertTrue(casa.mancano() < mancavano[0] - 20, "non hanno ricominciato: mancavano " + mancavano[0] + ", adesso " + casa.mancano());
			}
		});
		h.succeedWhen(() -> {
			h.assertTrue(tempi[1] > 0 && casa.finita(), "mancano " + casa.mancano() + " cubi, monete " + baule.monete());
			pulisci(level, o);
		});
	}

	/** Mezzo mare lato della prova delle grotte. */
	private static final int CALA = 72;

	/** Una costa: a nord il mare (profondo 3), a sud (da z = 6) la terra; sotto tutto pietra. */
	private static BlockPos cala(final GameTestHelper h, final int dove) {
		ServerLevel level = h.getLevel();
		BlockPos o = new BlockPos(20000 + dove * 500, h.absolutePos(BlockPos.ZERO).getY() + 30, 3000 + QUESTA_VOLTA);
		BlockPos.betweenClosed(o.getX() - CALA >> 4, 0, o.getZ() - CALA >> 4, o.getX() + CALA >> 4, 0, o.getZ() + CALA >> 4).forEach(c -> level.setChunkForced(c.getX(), c.getZ(), true));
		for (int x = -CALA; x <= CALA; x++) {
			for (int z = -CALA; z <= CALA; z++) {
				for (int y = -11; y <= -3; y++) {
					level.setBlock(o.offset(x, y, z), Blocks.STONE.defaultBlockState(), FLAGS);
				}
				for (int y = -2; y <= 0; y++) {
					level.setBlock(o.offset(x, y, z), (z >= 6 ? Blocks.GRASS_BLOCK : Blocks.WATER).defaultBlockState(), FLAGS);
				}
			}
		}
		return o;
	}

	private static void puliscila(final ServerLevel level, final BlockPos o) {
		level.getEntitiesOfClass(net.minecraft.world.entity.Entity.class, new AABB(o).inflate(CALA + 4), e -> !(e instanceof net.minecraft.world.entity.player.Player))
			.forEach(net.minecraft.world.entity.Entity::discard);
		BlockPos.betweenClosed(o.getX() - CALA >> 4, 0, o.getZ() - CALA >> 4, o.getX() + CALA >> 4, 0, o.getZ() + CALA >> 4).forEach(c -> level.setChunkForced(c.getX(), c.getZ(), false));
	}

	private static void monete(final BauleDelTesoroBlockEntity baule, final int oro, final int bronzo, final int rame) {
		int posto = 0;
		int[] quante = {oro, bronzo, rame};
		for (it.finello76.minecraft.addon.pirata.Valuta v : it.finello76.minecraft.addon.pirata.Valuta.values()) {
			for (int n = quante[v.ordinal()]; n > 0; n -= 64) {
				baule.setItem(posto++, new net.minecraft.world.item.ItemStack(v.moneta(), Math.min(64, n)));
			}
		}
	}

	/** Fa tutti i lavori possibili con le monete del baule, senza aspettare i pirati; torna i tipi, nell'ordine. */
	private static List<String> tuttiILavori(final ServerLevel level, final BauleDelTesoroBlockEntity baule) {
		List<String> fatti = new java.util.ArrayList<>();
		for (int n = 0; n < 12 && baule.progetta(level); n++) {
			CasaPirati casa = baule.casa();
			for (int k = 0; k < 20000 && baule.casa() != null; k++) {
				baule.costruisci(level, casa.daMettere().getFirst());
			}
			fatti.add(casa.tipo() + ":" + casa.totale());
			if (baule.casa() != null) {
				throw new IllegalStateException(casa.tipo() + " non finita: mancano " + casa.mancano());
			}
		}
		return fatti;
	}

	/** Tutto insieme: casa, grotta sul mare col nascondiglio, passaggio segreto che le unisce, e la nave nella grotta. */
	@GameTest(maxTicks = 3000, environment = AMBIENTE)
	public void casaGrottaPassaggioENave(final GameTestHelper h) {
		ServerLevel level = h.getLevel();
		BlockPos o = cala(h, 0);
		ora(level, "day");
		BlockPos dove = o.offset(0, 1, 18);
		BauleDelTesoroBlockEntity baule = tesoro(level, dove, 0);
		monete(baule, 40, 100, 30);
		boolean[] uscita = new boolean[1];
		h.onEachTick(() -> uscita[0] |= level.getEntities(ModNave.NAVE, n -> n.position().closerThan(Vec3.atCenterOf(o), 120.0)).stream().anyMatch(n -> n.getRotta() != null && n.getRotta().fase() == Rotta.NAVIGA));
		h.runAfterDelay(60, () -> {
			List<String> fatti = tuttiILavori(level, baule);
			it.finello76.minecraft.addon.SuperPistoni.LOGGER.info("[TEST GROTTA] lavori {}, avanzano oro {} bronzo {} rame {}, grotta {}", fatti, baule.monete(it.finello76.minecraft.addon.pirata.Valuta.ORO),
				baule.monete(it.finello76.minecraft.addon.pirata.Valuta.BRONZO), baule.monete(it.finello76.minecraft.addon.pirata.Valuta.RAME), baule.grotta());
			var grotta = baule.grotta();
			h.assertTrue(grotta != null && grotta.mare(), "ci voleva una grotta sul mare: " + fatti);
			h.assertTrue(baule.passaggio(), "manca il passaggio segreto: " + fatti);
			h.assertTrue(fatti.stream().anyMatch(f -> f.startsWith("VELIERO")), "manca la nave: " + fatti);
			// il nascondiglio: due bauli dietro le pietre segrete
			int bauli = 0;
			int segrete = 0;
			List<BlockPos> timoni = new java.util.ArrayList<>();
			for (BlockPos pos : BlockPos.betweenClosed(o.offset(-CALA, -11, -CALA), o.offset(CALA, 30, CALA))) {
				BlockState stato = level.getBlockState(pos);
				bauli += stato.is(Blocks.CHEST) ? 1 : 0;
				segrete += stato.is(ModPirati.PIETRA_SEGRETA) ? 1 : 0;
				if (stato.is(ModNave.TIMONE)) {
					timoni.add(pos.immutable());
				}
			}
			h.assertTrue(bauli >= 2 && segrete >= 2, "nascondiglio: bauli " + bauli + ", pietre segrete " + segrete);
			// dalla porta di casa si arriva al molo e al nascondiglio passando solo dal passaggio segreto
			h.assertTrue(collegati(level, baule, o), "dalla casa non si arriva alla grotta");
			// la prima nave e' nella grotta
			BlockPos inGrotta = timoni.stream().filter(t -> net.minecraft.core.BlockPos.containing(t.getX(), 0, t.getZ()).closerThan(grotta.botola().atY(0), grotta.lunga() + 4.0)).findFirst().orElse(null);
			h.assertTrue(inGrotta != null, "la nave non e' nella grotta: timoni " + timoni.stream().map(t -> t.subtract(o)).toList());

			// e adesso salpano davvero: la nave esce dalla grotta e ci torna
			List<Pirata> pirati = List.of(pirata(level, o.offset(3, 1, 10)), pirata(level, o.offset(5, 1, 12)));
			pirati.forEach(p -> p.abitaAlTesoro(dove));
			h.runAfterDelay(20, () -> {
				Ciurma.Esito esito = Ciurma.chiama(level, pirati.getFirst(), null);
				h.assertTrue(esito == Ciurma.Esito.SI, "dalla grotta la nave deve poter salpare: " + esito);
				h.succeedWhen(() -> {
					h.assertTrue(uscita[0], "la nave non e' ancora uscita");
					h.assertTrue(level.getEntities(ModNave.NAVE, n -> n.position().closerThan(Vec3.atCenterOf(o), 120.0)).isEmpty(), "la nave e' ancora in mare");
					h.assertTrue(level.getBlockState(inGrotta).is(ModNave.TIMONE), "la nave non e' tornata nella grotta");
					puliscila(level, o);
				});
			});
		});
	}

	/** Cammina (come un giocatore, che passa nei blocchi segreti e sale le scale a pioli) dalla casa fino al molo e al nascondiglio. */
	private static boolean collegati(final ServerLevel level, final BauleDelTesoroBlockEntity baule, final BlockPos o) {
		BlockPos asse = null;
		for (BlockPos pos : BlockPos.betweenClosed(o.offset(-CALA, -11, -CALA), o.offset(CALA, 30, CALA))) {
			BlockState stato = level.getBlockState(pos);
			if ((stato.is(ModPirati.ASSE_SEGRETA_QUERCIA) || stato.is(ModPirati.ASSE_SEGRETA_ABETE)) && !pos.equals(baule.grotta().botola())) {
				asse = pos.immutable();
			}
		}
		if (asse == null) {
			return false;
		}
		java.util.Set<BlockPos> visti = new java.util.HashSet<>();
		java.util.ArrayDeque<BlockPos> coda = new java.util.ArrayDeque<>();
		visti.add(asse);
		coda.add(asse);
		BlockPos molo = baule.grotta().botola().above();
		while (!coda.isEmpty() && visti.size() < 40000) {
			BlockPos pos = coda.poll();
			if (level.getBlockState(pos).is(Blocks.WATER) && pos.getY() < o.getY() - 3) {
				it.finello76.minecraft.addon.SuperPistoni.LOGGER.info("[TEST GROTTA] acqua nel cunicolo in {}", pos.subtract(o));
				return false;
			}
			if (pos.equals(molo)) {
				return true;
			}
			for (Direction d : Direction.values()) {
				BlockPos v = pos.relative(d);
				BlockState stato = level.getBlockState(v);
				boolean aperto = stato.getBlock() instanceof it.finello76.minecraft.addon.amico.gadget.MattoneSegretoBlock || stato.is(Blocks.LADDER) || stato.getCollisionShape(level, v).isEmpty();
				// solo sotto terra e nella grotta: non dal prato
				if (aperto && (v.getY() < o.getY() - 1 || v.equals(baule.grotta().botola()) || v.equals(molo) || stato.is(Blocks.LADDER)) && visti.add(v)) {
					coda.add(v);
				}
			}
		}
		return false;
	}

	/** Quanto costa la grotta col suo monte in piano; e se sulla costa c'e' gia' una collina, ci si scava dentro spendendo poco. */
	@GameTest(maxTicks = 400, environment = AMBIENTE)
	public void monteECollina(final GameTestHelper h) {
		ServerLevel level = h.getLevel();
		BlockPos o = cala(h, 3);
		BlockPos dove = o.offset(0, 1, 18);
		BauleDelTesoroBlockEntity baule = tesoro(level, dove, 0);
		var bronzo = it.finello76.minecraft.addon.pirata.Valuta.BRONZO;
		h.runAfterDelay(60, () -> {
			for (int monete : new int[] {6, 10, 15, 20, 30, 40, 50, 60, 80, 100, 150, 200, 300, 400}) {
				var progetto = it.finello76.minecraft.addon.pirata.PiratiPerTest.grotta(level, dove, monete * 10, 5L);
				it.finello76.minecraft.addon.SuperPistoni.LOGGER.info("[TEST GROTTA] in piano {} monete: {}", monete, progetto);
			}
			// una collina di pietra e terra alta 24, a picco sul mare
			for (int x = -60; x <= -20; x++) {
				for (int z = 6; z <= 50; z++) {
					int alta = (int) Math.min(24, 34 - Math.sqrt((x + 40) * (x + 40) + (z - 22) * (z - 22)) * 1.3 + Math.sin(x * 0.7) * 1.5);
					for (int y = 1; y <= alta; y++) {
						level.setBlock(o.offset(x, y, z), (y == alta ? Blocks.GRASS_BLOCK : y > alta - 4 ? Blocks.DIRT : Blocks.STONE).defaultBlockState(), FLAGS);
					}
				}
			}
			baule.setItem(0, new net.minecraft.world.item.ItemStack(ModPirati.BLOCCHI_DI_MONETE.get(4), 2)); // due blocchi da 20 di bronzo
			h.assertTrue(baule.monete(bronzo) == 40 && baule.monete() == 0, "due blocchi da 20 di bronzo valgono " + baule.monete(bronzo));
			List<String> fatti = tuttiILavori(level, baule);
			var grotta = baule.grotta();
			it.finello76.minecraft.addon.SuperPistoni.LOGGER.info("[TEST GROTTA] nella collina: {} {}, avanzano {}", fatti, grotta, baule.monete(bronzo));
			h.assertTrue(grotta != null && grotta.mare(), "con una collina sul mare ci voleva una grotta li' dentro: " + fatti);
			BlockPos centro = grotta.nelMondo(new BlockPos(grotta.canale() / 2 + 1, 0, grotta.lunga() * 2 / 3)).subtract(o);
			h.assertTrue(centro.getX() < -20, "la grotta non e' nella collina: " + centro);
			puliscila(level, o);
			h.succeed();
		});
	}

	/** La barca che era ormeggiata fuori, al ritorno si mette nella grotta. */
	@GameTest(maxTicks = 5000, environment = AMBIENTE)
	public void laBarcaVaNellaGrotta(final GameTestHelper h) {
		ServerLevel level = h.getLevel();
		BlockPos o = cala(h, 1);
		ora(level, "day");
		BlockPos dove = o.offset(0, 1, 18);
		BauleDelTesoroBlockEntity baule = tesoro(level, dove, 0);
		monete(baule, 0, 95, 0);
		h.runAfterDelay(60, () -> {
			List<String> fatti = tuttiILavori(level, baule);
			var grotta = baule.grotta();
			h.assertTrue(grotta != null && grotta.mare(), "ci voleva una grotta sul mare: " + fatti);
			BlockPos timone = barca(level, o.offset(-40, 0, -12), true);
			Pirata p = pirata(level, o.offset(3, 1, 10));
			p.abitaAlTesoro(dove);
			h.runAfterDelay(20, () -> {
				Ciurma.Esito esito = Ciurma.chiama(level, p, null);
				h.assertTrue(esito == Ciurma.Esito.SI, "la barca doveva salpare: " + esito);
				h.succeedWhen(() -> {
					h.assertTrue(!level.getBlockState(timone).is(ModNave.TIMONE), "la barca non e' ancora partita");
					h.assertTrue(level.getEntities(ModNave.NAVE, n -> n.position().closerThan(Vec3.atCenterOf(o), 120.0)).isEmpty(), "la barca e' ancora in mare");
					List<BlockPos> timoni = Ciurma.cerca(level, o, CALA, 12, s -> s.is(ModNave.TIMONE));
					h.assertTrue(timoni.size() == 1 && timoni.getFirst().atY(0).closerThan(grotta.botola().atY(0), grotta.lunga() + 4.0), "la barca non e' nella grotta: " + timoni.stream().map(t -> t.subtract(o)).toList() + " grotta " + grotta);
					h.assertTrue(Ciurma.cerca(level, o, CALA, 12, s -> s.is(ModNave.CUBO_GALLEGGIANTE)).size() == 15, "la barca ha perso dei pezzi");
					puliscila(level, o);
				});
			});
		});
	}

	/** I pirati veri, con poche monete: una caverna piccola e una barchetta. */
	@GameTest(maxTicks = 6000, environment = AMBIENTE)
	public void poveriMaContenti(final GameTestHelper h) {
		ServerLevel level = h.getLevel();
		BlockPos o = cala(h, 2);
		ora(level, "day");
		BlockPos dove = o.offset(0, 1, 14);
		BauleDelTesoroBlockEntity baule = tesoro(level, dove, 0);
		monete(baule, 0, 14, 4);
		List<Pirata> pirati = List.of(pirata(level, o.offset(3, 1, 10)), pirata(level, o.offset(-3, 1, 12)), pirata(level, o.offset(5, 1, 16)));
		java.util.LinkedHashSet<String> tipi = new java.util.LinkedHashSet<>();
		h.onEachTick(() -> {
			if (h.getTick() % 1500 == 0) {
				ora(level, "day");
			}
			if (baule.casa() != null) {
				tipi.add(baule.casa().tipo());
			}
		});
		h.succeedWhen(() -> {
			h.assertTrue(tipi.contains("GROTTA") && tipi.contains("VELIERO") && baule.casa() == null, "lavori " + tipi + (baule.casa() == null ? "" : ", mancano " + baule.casa().mancano()) + ", pirati "
				+ pirati.stream().map(p -> p.position().subtract(Vec3.atLowerCornerOf(o)) + "->" + (p.postoDiLavoro() == null ? null : p.postoDiLavoro().subtract(o))).toList());
			h.assertTrue(pirati.stream().allMatch(Pirata::isAlive), "un pirata e' morto");
			puliscila(level, o);
		});
	}

	/** Il tesoro su un isolotto dove non ci sta niente: la nave si ferma, scendono, prendono le monete e le portano a casa. */
	@GameTest(maxTicks = 6000, environment = AMBIENTE)
	public void isolottoColBauleDiCasa(final GameTestHelper h) {
		isolotto(h, 12, true);
	}

	/** Lo stesso, ma a casa il baule non ce l'hanno ancora: ne mettono uno. */
	@GameTest(maxTicks = 6000, environment = AMBIENTE)
	public void isolottoSenzaBauleDiCasa(final GameTestHelper h) {
		isolotto(h, 13, false);
	}

	private static void isolotto(final GameTestHelper h, final int posto, final boolean conBaule) {
		ServerLevel level = h.getLevel();
		BlockPos o = isola(h, posto);
		ora(level, "day");
		BlockPos timone = barca(level, o, true);
		BlockPos t = o.offset(-28, 0, 26);
		for (int x = -1; x <= 1; x++) {
			for (int z = -1; z <= 1; z++) {
				for (int y = -2; y <= 0; y++) {
					level.setBlock(t.offset(x, y, z), Blocks.GRASS_BLOCK.defaultBlockState(), FLAGS);
				}
			}
		}
		BauleDelTesoroBlockEntity lontano = tesoro(level, t.above(), 25);
		lontano.setItem(20, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND, 3)); // questo non e' denaro: resta li'
		BlockPos casa = o.offset(-4, 1, 4);
		if (conBaule) {
			tesoro(level, casa, 0);
		}
		List<Pirata> pirati = List.of(pirata(level, o.offset(2, 1, 0)), pirata(level, o.offset(0, 1, 2)));
		boolean[] scesi = new boolean[1];
		h.onEachTick(() -> scesi[0] |= pirati.stream().anyMatch(p -> !p.isPassenger() && p.position().closerThan(Vec3.atCenterOf(t.above()), 4.0)));
		h.runAfterDelay(20, () -> {
			if (conBaule) {
				pirati.forEach(p -> p.abitaAlTesoro(casa));
			}
			Ciurma.Esito esito = Ciurma.chiama(level, pirati.getFirst(), null);
			h.assertTrue(esito == Ciurma.Esito.SI, "la ciurma doveva salpare: " + esito);
		});
		h.succeedWhen(() -> {
			h.assertTrue(scesi[0], "non sono scesi sull'isolotto");
			h.assertTrue(lontano.moneteInTutto() == 0, "le monete sono ancora li'");
			h.assertTrue(level.getEntities(ModNave.NAVE, n -> n.position().closerThan(Vec3.atCenterOf(o), 90.0)).isEmpty() && level.getBlockState(timone).is(ModNave.TIMONE), "la nave non e' ancora tornata");
			h.assertTrue(lontano.getItem(20).getCount() == 3, "i diamanti dovevano restare nel baule");
			BlockPos dove = pirati.getFirst().tesoro();
			h.assertTrue(dove != null && (!conBaule || dove.equals(casa)) && level.getBlockEntity(dove) instanceof BauleDelTesoroBlockEntity, "non c'e' il baule di casa: " + dove);
			BauleDelTesoroBlockEntity baule = (BauleDelTesoroBlockEntity) level.getBlockEntity(dove);
			int messi = baule.casa() == null ? 0 : baule.casa().totale() - baule.casa().mancano();
			h.assertTrue(baule.cubi() + messi >= 240 && baule.cubi() + messi <= 255, "nel baule di casa ci sono " + baule.monete() + " monete, e " + messi + " cubi gia' messi");
			h.assertTrue(pirati.stream().allMatch(p -> p.isAlive() && !p.isPassenger() && p.position().closerThan(Vec3.atCenterOf(o), 30.0)), "i pirati non sono tornati");
			pulisci(level, o);
		});
	}

	/** Finite (o tolte) le monete i lavori si fermano; rimettendole ripartono. Un baule sepolto non si trova. */
	@GameTest(maxTicks = 4500, environment = AMBIENTE)
	public void senzaMoneteNienteCasa(final GameTestHelper h) {
		ServerLevel level = h.getLevel();
		BlockPos o = prato(h, 5);
		BlockPos dove = o.offset(4, 1, 0);
		ora(level, "day");
		BauleDelTesoroBlockEntity baule = tesoro(level, dove, 12);
		level.setBlock(dove.above(), Blocks.STONE.defaultBlockState(), FLAGS);
		Pirata p = pirata(level, o.above());
		h.runAfterDelay(120, () -> {
			h.assertTrue(baule.casa() == null && baule.monete() == 12, "un baule coperto non si doveva trovare");
			level.setBlock(dove.above(), Blocks.AIR.defaultBlockState(), FLAGS);
		});
		h.runAfterDelay(500, () -> {
			h.assertTrue(baule.casa() != null && baule.monete() < 12, "a piedi il tesoro si doveva trovare");
			baule.clearContent();
		});
		int[] fermi = new int[1];
		h.runAfterDelay(700, () -> fermi[0] = baule.casa().mancano());
		h.runAfterDelay(900, () -> {
			h.assertTrue(baule.casa().mancano() == fermi[0], "senza monete i lavori dovevano fermarsi");
			h.assertTrue(level.getBlockState(dove).getValue(it.finello76.minecraft.addon.pirata.BauleDelTesoroBlock.PARTE) == it.finello76.minecraft.addon.pirata.BauleDelTesoroBlock.Parte.APERTO,
				"durante i lavori il baule sta aperto");
			baule.setItem(0, new net.minecraft.world.item.ItemStack(ModPirati.MONETA_D_ORO, 12));
		});
		h.runAfterDelay(950, () -> h.succeedWhen(() -> {
			h.assertTrue(baule.casa() == null, baule.casa() == null ? "" : "la casa non e' ancora finita: pirata " + p.position().subtract(Vec3.atLowerCornerOf(o)) + " -> " + (p.postoDiLavoro() == null ? null : p.postoDiLavoro().subtract(o)) + ", monete " + baule.monete() + ", mancano " + baule.casa().mancano()
				+ " " + baule.casa().daMettere().stream().limit(6).map(q -> q.subtract(o).toShortString() + " " + baule.casa().cubo(q)).toList());
			h.assertTrue(level.getBlockState(dove).getValue(it.finello76.minecraft.addon.pirata.BauleDelTesoroBlock.PARTE) == it.finello76.minecraft.addon.pirata.BauleDelTesoroBlock.Parte.CHIUSO,
				"finita la casa il baule si doveva chiudere");
			pulisci(level, o);
		}));
	}

	/** Di notte uno dorme nell'unico letto e l'altro si siede intorno al falo'; di giorno si alzano. */
	@GameTest(maxTicks = 1500, environment = NOTTE)
	public void notteSullIsola(final GameTestHelper h) {
		ServerLevel level = h.getLevel();
		BlockPos o = isola(h, 2);
		level.setBlock(o.offset(-3, 1, -3), Blocks.CAMPFIRE.defaultBlockState(), FLAGS);
		BlockState letto = level.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.BLOCK)
			.getOrThrow(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.BLOCK, net.minecraft.resources.Identifier.withDefaultNamespace("red_bed")))
			.value().defaultBlockState().setValue(BedBlock.FACING, Direction.NORTH);
		level.setBlock(o.offset(3, 1, 3), letto.setValue(BedBlock.PART, BedPart.HEAD), FLAGS);
		level.setBlock(o.offset(3, 1, 4), letto.setValue(BedBlock.PART, BedPart.FOOT), FLAGS);
		List<Pirata> pirati = List.of(pirata(level, o.offset(2, 1, 0)), pirata(level, o.offset(0, 1, 2)));
		ora(level, "midnight");
		boolean[] notte = new boolean[1];
		h.succeedWhen(() -> {
			if (!notte[0]) {
				h.assertTrue(pirati.stream().filter(Pirata::isSleeping).count() == 1, "uno doveva dormire");
				h.assertTrue(pirati.stream().filter(Pirata::isSeduto).count() == 1, "uno doveva sedersi al falo'");
				notte[0] = true;
				ora(level, "noon");
			}
			h.assertTrue(pirati.stream().noneMatch(p -> p.isSleeping() || p.isSeduto()), "di giorno dovevano alzarsi");
			pulisci(level, o);
		});
	}

	/** Caduto tra le fiancate di due navi (pareti alte, non ci si arrampica) non resta li' a fare su e giu': torna all'asciutto. */
	@GameTest(maxTicks = 700, environment = AMBIENTE)
	public void bloccatoInAcqua(final GameTestHelper h) {
		ServerLevel level = h.getLevel();
		BlockPos o = isola(h, 40);
		Pirata p = pirata(level, o.above());
		BlockPos pozzo = o.offset(9, 0, 0);
		int[] nuota = new int[1];
		int[] rimbalzi = new int[1];
		h.runAfterDelay(20, () -> {
			h.assertTrue(p.hasHome(), "il pirata non ha casa");
			for (BlockPos pos : BlockPos.betweenClosed(pozzo.offset(-1, -2, -1), pozzo.offset(1, 2, 1))) {
				if (pos.getX() != pozzo.getX() || pos.getZ() != pozzo.getZ()) {
					level.setBlock(pos, ModNave.CUBO_GALLEGGIANTE.defaultBlockState(), FLAGS);
				}
			}
			p.teleportTo(pozzo.getX() + 0.5, pozzo.getY(), pozzo.getZ() + 0.5);
		});
		h.onEachTick(() -> {
			boolean dentro = p.getBlockX() == pozzo.getX() && p.getBlockZ() == pozzo.getZ() && p.getY() < pozzo.getY() + 2;
			if (dentro) {
				p.push(-0.05, 0.0, 0.0); // spinto contro la fiancata, come quando ci nuota contro
			}
			nuota[0] += dentro ? 1 : 0;
			rimbalzi[0] += dentro && !p.isInWater() ? 1 : 0;
		});
		h.succeedWhen(() -> {
			h.assertTrue(nuota[0] > 20, "non e' mai stato in acqua");
			h.assertTrue(p.onGround() && !p.isInWater(), "e' ancora in acqua dopo " + nuota[0] + " tick (fuori dall'acqua a mezz'aria per " + rimbalzi[0] + ")");
			it.finello76.minecraft.addon.SuperPistoni.LOGGER.info("[TEST PIRATI] fuori dall'acqua dopo {} tick, a mezz'aria {}", nuota[0], rimbalzi[0]);
			h.assertTrue(nuota[0] < 260, "ci ha messo troppo: " + nuota[0] + " tick");
			pulisci(level, o);
		});
	}

	private static void ora(final ServerLevel level, final String quando) {
		level.getServer().getCommands().performPrefixedCommand(level.getServer().createCommandSourceStack().withSuppressedOutput(), "time set " + quando);
	}
}
