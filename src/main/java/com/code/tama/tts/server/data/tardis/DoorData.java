/* (C) TAMA Studios 2025 */
package com.code.tama.tts.server.data.tardis;

import com.code.tama.tts.core.misc.containers.SpaceTimeCoordinate;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

@Setter
@Getter
@AllArgsConstructor
public class DoorData {
	public static Codec<DoorData> CODEC = RecordCodecBuilder
			.create(instance -> instance
					.group(Codec.FLOAT.fieldOf("yrot").forGetter(DoorData::getYRot),
							Codec.BOOL.fieldOf("locked").forGetter(DoorData::isLocked),
							SpaceTimeCoordinate.CODEC.fieldOf("location").forGetter(DoorData::getLocation),
							Codec.INT.fieldOf("openDoors").forGetter(DoorData::getDoorsOpen))
					.apply(instance, DoorData::new));

	int DoorsOpen = 0;
	boolean locked = false;
	float YRot;
	SpaceTimeCoordinate location;

	public DoorData(Float rot, boolean locked, SpaceTimeCoordinate spaceTimeCoordinate, Integer doorsOpen) {
		this.locked = locked;
		this.DoorsOpen = doorsOpen;
		this.location = spaceTimeCoordinate;
		this.YRot = rot;
	}

	public DoorData(int doorsOpen, boolean locked, SpaceTimeCoordinate spaceTimeCoordinate, float rot) {
		this.locked = locked;
		this.DoorsOpen = doorsOpen;
		this.location = spaceTimeCoordinate;
		this.YRot = rot;
	}

	public int CycleDoor() {
		if (this.locked)
			return this.DoorsOpen = 0;
		return this.DoorsOpen = switch (this.DoorsOpen) {
			case 0 -> 1;
			case 1 -> 2;
			default -> 0;
		};
	}
}
