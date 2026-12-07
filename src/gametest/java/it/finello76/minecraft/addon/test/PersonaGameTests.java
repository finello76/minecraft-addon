package it.finello76.minecraft.addon.test;

import it.finello76.minecraft.addon.persona.Aspetto;
import it.finello76.minecraft.addon.persona.ModPersona;
import it.finello76.minecraft.addon.persona.Persona;
import java.util.HashSet;
import java.util.Random;
import java.util.Set;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Le persone e i bambini: nascono dalle uova, sono tutte diverse, i bambini restano bambini. */
public class PersonaGameTests {
	/** Il pittore disegna qualunque aspetto senza errori, e le persone a caso vengono davvero varie. */
	@GameTest
	public void aspettiVari(GameTestHelper h) {
		Random r = new Random(1);
		Set<Integer> capelli = new HashSet<>();
		int femmine = 0, occhiali = 0;
		for (int i = 0; i < 400; i++) {
			Aspetto a = new Aspetto(Aspetto.aCaso(r, i % 3 == 0));
			int[] px = a.dipingi();
			h.assertTrue(px.length == 64 * 64 && (px[8 * 64 + 8 + 4 * 64] >>> 24) == 255, "Faccia senza colore");
			capelli.add(a.capelli);
			femmine += a.femmina ? 1 : 0;
			occhiali += a.occhiali > 0 ? 1 : 0;
		}
		h.assertTrue(capelli.size() == Aspetto.FORME_CAPELLI.length, "Forme di capelli usate: " + capelli.size());
		h.assertTrue(femmine > 120 && femmine < 280, "Femmine su 400: " + femmine);
		h.assertTrue(occhiali > 40 && occhiali < 200, "Con gli occhiali su 400: " + occhiali);
		h.succeed();
	}

	/** Le uova: la persona nasce adulta, il bambino nasce bambino e non cresce; ognuna ha un aspetto suo. */
	@GameTest(maxTicks = 100)
	public void uova(GameTestHelper h) {
		ServerPlayer p = h.makeMockServerPlayerInLevel();
		Persona adulta = nasce(h, p, new ItemStack(ModPersona.UOVO_PERSONA), new BlockPos(1, 0, 1));
		Persona bimbo = nasce(h, p, new ItemStack(ModPersona.UOVO_BAMBINO), new BlockPos(3, 0, 1));
		h.assertFalse(adulta.isBaby(), "La persona e' nata bambina");
		h.assertTrue(bimbo.isBaby(), "Il bambino e' nato grande");
		h.assertTrue(adulta.getCodiceAspetto() != -1 && bimbo.getCodiceAspetto() != -1, "Aspetto non scelto");
		h.assertTrue(bimbo.getAspetto().coloreCapelli != Aspetto.CAPELLI.length - 1, "Bambino coi capelli grigi");
		h.assertTrue(adulta instanceof Villager, "Non si comporta come un villico");
		int primo = bimbo.getCodiceAspetto();
		bimbo.setAge(-1);
		h.runAfterDelay(20, () -> {
			h.assertTrue(bimbo.isBaby(), "Il bambino e' cresciuto");
			h.assertTrue(bimbo.getCodiceAspetto() == primo, "Il bambino ha cambiato faccia");
			h.succeed();
		});
	}

	/** Salvata e ricaricata, la persona ha la stessa faccia. */
	@GameTest
	public void siRicordaLAspetto(GameTestHelper h) {
		Persona a = ModPersona.PERSONA.create(h.getLevel(), EntitySpawnReason.COMMAND);
		a.scegliAspetto();
		net.minecraft.world.level.storage.TagValueOutput out = net.minecraft.world.level.storage.TagValueOutput.createWithoutContext(
			net.minecraft.util.ProblemReporter.DISCARDING);
		a.saveWithoutId(out);
		Persona b = ModPersona.PERSONA.create(h.getLevel(), EntitySpawnReason.COMMAND);
		b.load(net.minecraft.world.level.storage.TagValueInput.create(net.minecraft.util.ProblemReporter.DISCARDING, h.getLevel().registryAccess(), out.buildResult()));
		h.assertTrue(a.getCodiceAspetto() == b.getCodiceAspetto(), "Aspetto perso nel salvataggio");
		h.succeed();
	}

	private static Persona nasce(GameTestHelper h, ServerPlayer p, ItemStack uovo, BlockPos pavimento) {
		BlockPos abs = h.absolutePos(pavimento);
		p.setItemInHand(InteractionHand.MAIN_HAND, uovo);
		uovo.getItem().useOn(new UseOnContext(p, InteractionHand.MAIN_HAND,
			new BlockHitResult(Vec3.atCenterOf(abs).add(0, 0.5, 0), Direction.UP, abs, false)));
		return h.getLevel().getEntitiesOfClass(Persona.class, new net.minecraft.world.phys.AABB(abs.above()).inflate(0.6)).stream()
			.findFirst().orElseThrow(() -> new AssertionError("Non e' nato nessuno sopra " + pavimento));
	}
}
