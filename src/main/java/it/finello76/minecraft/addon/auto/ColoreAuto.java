package it.finello76.minecraft.addon.auto;

import net.minecraft.world.level.material.MapColor;

/** I colori dei pezzi della carrozzeria (sportelli e portabagagli) e dei sedili. */
public enum ColoreAuto {
	ROSSO("rosso", MapColor.COLOR_RED),
	BLU("blu", MapColor.COLOR_BLUE),
	GIALLO("giallo", MapColor.COLOR_YELLOW),
	NERO("nero", MapColor.COLOR_BLACK),
	CREMA("crema", MapColor.SAND);

	/** Gli sportelli e i portabagagli. */
	public static final ColoreAuto[] CARROZZERIA = {ROSSO, BLU, GIALLO};
	/** I sedili. */
	public static final ColoreAuto[] SEDILI = {NERO, CREMA};

	private final String nome;
	private final MapColor mappa;

	ColoreAuto(final String nome, final MapColor mappa) {
		this.nome = nome;
		this.mappa = mappa;
	}

	public String nome() {
		return this.nome;
	}

	public MapColor mappa() {
		return this.mappa;
	}
}
