package it.finello76.minecraft.addon.piston;

/**
 * Aggiunto (con un mixin) ai blocchi "in movimento" di Minecraft: segna quelli spostati dall'ascensore,
 * cosi' quando scendono si portano dietro chi ci sta sopra invece di lasciarlo cadere.
 */
public interface ElevatorMovingBlock {
	void superpistoni$setElevator(boolean elevator);

	boolean superpistoni$isElevator();

	/** Quanto si e' mosso il blocco nell'ultimo tick (0 = fermo). */
	float superpistoni$lastStep();

	/** Avanzamento attuale dell'animazione (0 = appena partito, 1 = arrivato). */
	float superpistoni$progress();
}
