package com.cubodeltempo;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Messaggio dal server ai giocatori: "adesso la neve ovunque e' accesa/spenta". */
public record NevePayload(boolean attiva) implements CustomPacketPayload {
	public static final CustomPacketPayload.Type<NevePayload> TYPE = new CustomPacketPayload.Type<>(CuboDelTempo.id("neve_ovunque"));
	public static final StreamCodec<ByteBuf, NevePayload> CODEC = ByteBufCodecs.BOOL.map(NevePayload::new, NevePayload::attiva);

	@Override
	public CustomPacketPayload.Type<NevePayload> type() {
		return TYPE;
	}
}
