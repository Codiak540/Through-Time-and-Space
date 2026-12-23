/* (C) TAMA Studios 2025 */
package com.code.tama.tts.server.data.tardis;

import com.code.tama.triggerapi.codec.Codecs;
import com.code.tama.tts.core.misc.containers.FlightTerminationProtocol;
import com.code.tama.tts.core.registries.tardis.FlightTerminationProtocolRegistry;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.lwjgl.system.MemoryUtil;

@NoArgsConstructor
@Getter
@Setter
public class ControlParameters {
	public static Codec<ControlParameters> CODEC = RecordCodecBuilder.create(instance -> instance
			.group(Codec.INT.fieldOf("helmic_regulator").forGetter(ControlParameters::getHelmicRegulator),
					Codec.BOOL.fieldOf("apc_state").forGetter(ControlParameters::isAPCState),
					Codec.BOOL.fieldOf("engine_brake").forGetter(ControlParameters::isEngineBrake),
					Codec.BOOL.fieldOf("brakes").forGetter(ControlParameters::isHandbrake),
					Codec.BOOL.fieldOf("anchor").forGetter(ControlParameters::isVortexAnchor),
					Codec.BOOL.fieldOf("stabilizers").forGetter(ControlParameters::isStabilizers),
					Codec.BOOL.fieldOf("simple_mode").forGetter(ControlParameters::isSimpleMode),
					Codec.BOOL.fieldOf("coordinate_lock").forGetter(ControlParameters::isCoordinateLock),
					Codec.INT.fieldOf("artron_packet_output").forGetter(ControlParameters::GetArtronPacketOutput),
					FlightTerminationProtocolRegistry.CODEC.fieldOf("flight_termination_protocol")
							.forGetter(ControlParameters::getFlightTerminationProtocol),
					Codecs.BOOLEAN_ARRAY_CODEC.fieldOf("dummies").forGetter(ControlParameters::getDummies))
			.apply(instance, ControlParameters::new));

	byte BYTES = (Integer.BYTES * 2) + 7 + 1;
	FlightTerminationProtocol flightTerminationProtocol = FlightTerminationProtocolRegistry.POLITE_TERMINUS;
	public boolean APCState, Handbrake, EngineBrake, SimpleMode, CoordinateLock, VortexAnchor, Stabilizers;
	public int ArtronPacketOutput, HelmicRegulator;
	public boolean Dummies[] = {false,false,false,false,false,false,false,false,false,false,false,false};

	private long BUFFER[] = {0, 0};

	public ControlParameters(Integer helmicRegulator, Boolean apcState, Boolean engineBrake, Boolean handbrake,
			Boolean anchor, Boolean stabilizers, Boolean simpleMode, Boolean coordinateLock, Integer artronPacketOutput,
			FlightTerminationProtocol flightTerminationProtocol, boolean dummies[]) {
		this.flightTerminationProtocol = flightTerminationProtocol;
		this.APCState = apcState;
		this.EngineBrake = engineBrake;
		this.Handbrake = handbrake;
		this.VortexAnchor = anchor;
		this.Stabilizers = stabilizers;
		this.SimpleMode = simpleMode;
		this.CoordinateLock = coordinateLock;
		this.ArtronPacketOutput = artronPacketOutput;
		this.HelmicRegulator = helmicRegulator;
		this.Dummies = dummies;
	}

	// TODO: Implement Automatic Power Cue
	/**
	 * Automatic power cue (APC). The APC function greatly improves the stability
	 * and safety of dematerialization and landing. Without the APC, the power drive
	 * will switch on and immediately operate at the required energy level for
	 * flight, and will shut down just prior to landing. This can result in violent
	 * jerks or shudders occurring during a materialization sequence. If the TARDIS
	 * is stuck in a tractor beam, a non-APC flight might be able to break the
	 * tractor beam. a non-APC landing may enable the TARDIS to be snared out of the
	 * vortex to an undesirable landing coordinate.
	 */
	public boolean GetAPC() {
		return this.APCState;
	}

	/**
	 * Higher packet output = Smaller Artron Packets = Slower Flight Speed + Slower
	 * power drain <br>
	 * Smaller packet output = Bigger Artron Packets = Faster Flight Speed + Faster
	 * power drain
	 */
	public int GetArtronPacketOutput() {
		return this.ArtronPacketOutput;
	}

	public void push() {
		long addr = MemoryUtil.nmemAlloc(this.BYTES);
		store(addr);

		this.BUFFER[0] = MemoryUtil.memGetLong(addr);
		this.BUFFER[1] = MemoryUtil.memGetLong(addr + 8);
	}

	public void pop() {
		if (this.BUFFER[0] == 0 && this.BUFFER[1] == 0)
			return;
		long addr = MemoryUtil.memGetLong(this.BYTES);

		MemoryUtil.memPutLong(addr, this.BUFFER[0]);
		MemoryUtil.memPutLong(addr + 8, this.BUFFER[1]);

		this.BUFFER[0] = 0;
		this.BUFFER[1] = 0;

		this.load(addr);
	}

	public void store(long addr) {
		MemoryUtil.memPutInt(addr, ArtronPacketOutput);
		MemoryUtil.memPutInt(addr + 4, HelmicRegulator);
		MemoryUtil.memPutByte(addr + 8, (byte) (this.APCState ? 1 : 0));
		MemoryUtil.memPutByte(addr + 9, (byte) (this.EngineBrake ? 1 : 0));
		MemoryUtil.memPutByte(addr + 10, (byte) (this.Handbrake ? 1 : 0));
		MemoryUtil.memPutByte(addr + 11, (byte) (this.VortexAnchor ? 1 : 0));
		MemoryUtil.memPutByte(addr + 12, (byte) (this.Stabilizers ? 1 : 0));
		MemoryUtil.memPutByte(addr + 13, (byte) (this.SimpleMode ? 1 : 0));
		MemoryUtil.memPutByte(addr + 14, (byte) (this.CoordinateLock ? 1 : 0));
		MemoryUtil.memPutByte(addr + 15, (byte) 0);
	}

	public void load(long addr) {
		ArtronPacketOutput = MemoryUtil.memGetInt(addr);
		HelmicRegulator = MemoryUtil.memGetInt(addr + 4);

		this.APCState = MemoryUtil.memGetByte(addr + 8) != 0;
		this.EngineBrake = MemoryUtil.memGetByte(addr + 9) != 0;
		this.Handbrake = MemoryUtil.memGetByte(addr + 10) != 0;
		this.VortexAnchor = MemoryUtil.memGetByte(addr + 11) != 0;
		this.Stabilizers = MemoryUtil.memGetByte(addr + 12) != 0;
		this.SimpleMode = MemoryUtil.memGetByte(addr + 13) != 0;
		this.CoordinateLock = MemoryUtil.memGetByte(addr + 14) != 0;
	}
}
