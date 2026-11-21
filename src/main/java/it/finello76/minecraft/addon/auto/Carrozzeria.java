package it.finello76.minecraft.addon.auto;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import java.util.List;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * I blocchi di una macchina in viaggio, nel "sistema della macchina": la macchina guarda verso sud (+Z),
 * il volante ha chi guida a nord, la sinistra di chi guida e' a est (+X).
 * x e z sono il centro del blocco rispetto al perno (il centro della macchina), y e' l'altezza sopra le ruote.
 */
public record Carrozzeria(List<Pezzo> pezzi) {
	public static final Carrozzeria VUOTA = new Carrozzeria(List.of());

	public record Pezzo(float x, int y, float z, BlockState stato) {
		public static final Codec<Pezzo> CODEC = RecordCodecBuilder.create(i -> i.group(
			Codec.FLOAT.fieldOf("x").forGetter(Pezzo::x),
			Codec.INT.fieldOf("y").forGetter(Pezzo::y),
			Codec.FLOAT.fieldOf("z").forGetter(Pezzo::z),
			BlockState.CODEC.fieldOf("stato").forGetter(Pezzo::stato)
		).apply(i, Pezzo::new));

		public static final StreamCodec<ByteBuf, Pezzo> STREAM_CODEC = StreamCodec.composite(
			ByteBufCodecs.FLOAT, Pezzo::x,
			ByteBufCodecs.VAR_INT, Pezzo::y,
			ByteBufCodecs.FLOAT, Pezzo::z,
			ByteBufCodecs.idMapper(Block.BLOCK_STATE_REGISTRY), Pezzo::stato,
			Pezzo::new
		);
	}

	public static final Codec<Carrozzeria> CODEC = Pezzo.CODEC.listOf().xmap(Carrozzeria::new, Carrozzeria::pezzi);
	public static final StreamCodec<ByteBuf, Carrozzeria> STREAM_CODEC = Pezzo.STREAM_CODEC
		.apply(ByteBufCodecs.list())
		.map(Carrozzeria::new, Carrozzeria::pezzi);

	public boolean isEmpty() {
		return this.pezzi.isEmpty();
	}
}
