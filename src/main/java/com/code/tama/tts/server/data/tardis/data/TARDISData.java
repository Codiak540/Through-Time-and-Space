/* (C) TAMA Studios 2025 */
package com.code.tama.tts.server.data.tardis.data;

import com.code.tama.triggerapi.codec.Codecs;
import com.code.tama.triggerapi.universal.UniversalCommon;
import com.code.tama.tts.core.misc.containers.ExteriorModelContainer;
import com.code.tama.tts.core.misc.containers.PlayerPosition;
import com.code.tama.tts.core.misc.containers.SpaceTimeCoordinate;
import com.code.tama.tts.core.networking.Networking;
import com.code.tama.tts.core.networking.packets.C2S.dimensions.TriggerSyncCapVariantPacketC2S;
import com.code.tama.tts.core.registries.tardis.ExteriorsRegistry;
import com.code.tama.tts.server.capabilities.caps.TARDISLevelCapability;
import com.code.tama.tts.server.capabilities.interfaces.ITARDISLevel;
import com.code.tama.tts.server.data.tardis.*;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Getter
@Setter
@AllArgsConstructor
public class TARDISData {

	public static final Codec<TARDISData> CODEC = RecordCodecBuilder.create(instance -> instance
			.group(Codec.unboundedMap(Codecs.UUID_CODEC, PlayerPosition.CODEC).fieldOf("viewingPlayerPositions")
					.forGetter(TARDISData::getViewingPlayerMap),
					Codecs.UUID_CODEC.optionalFieldOf("ownerUUID").xmap(opt -> opt.orElse(null), Optional::ofNullable)
							.forGetter(TARDISData::getOwnerUUID),
					ExteriorModelContainer.CODEC.optionalFieldOf("exteriorModelContainer", ExteriorsRegistry.Get(0))
							.forGetter(TARDISData::getExteriorModel),
					Codec.BOOL.fieldOf("isPowered").forGetter(TARDISData::isPowered),
					Codec.BOOL.fieldOf("isDiscoMode").forGetter(TARDISData::isIsDiscoMode),
					Codec.BOOL.fieldOf("isMalfunctioning").forGetter(TARDISData::isMalfunctioning),
					Codec.BOOL.fieldOf("alarms").forGetter(TARDISData::isAlarmsState),
					Codec.BOOL.fieldOf("refueling").forGetter(TARDISData::isRefueling),
					DoorData.CODEC.fieldOf("interiorDoorData").forGetter(TARDISData::getInteriorDoorData),
					SubsystemsData.CODEC.fieldOf("subsystemsData").forGetter(TARDISData::getSubSystemsData),
					ControlParameters.CODEC.fieldOf("controlData").forGetter(TARDISData::getControlData),
					MentalData.CODEC.fieldOf("mentalData").forGetter(TARDISData::getTARDISMentalData),
					ProtocolData.CODEC.fieldOf("protocolData").forGetter(TARDISData::getProtocolsData),
					Codec.LONG.fieldOf("ticks").forGetter(TARDISData::getTicks),
					SpaceTimeCoordinate.CODEC.fieldOf("doorBlock").forGetter(TARDISData::getDoorBlock),
					ResourceLocation.CODEC.fieldOf("vortex").forGetter(TARDISData::getVortex))
			.apply(instance, TARDISData::new));

	private long ticks = 0;
	ControlParameters ControlData = new ControlParameters();
	ExteriorModelContainer ExteriorModel = ExteriorsRegistry.EXTERIORS.get(0);
	DoorData InteriorDoorData = new DoorData(0, false, new SpaceTimeCoordinate(), 0);
	UUID OwnerUUID;
	boolean Powered, IsDiscoMode, Malfunctioning, AlarmsState, Refueling;
	ProtocolData ProtocolsData = new ProtocolData();
	MentalData TARDISMentalData = new MentalData();
	SubsystemsData SubSystemsData = new SubsystemsData();
	Map<UUID, PlayerPosition> ViewingPlayerMap = new HashMap<>();
	ResourceLocation Vortex = UniversalCommon.modRL("textures/rift/infiniteabyssofnothingness");
	SpaceTimeCoordinate doorBlock = new SpaceTimeCoordinate();
	ITARDISLevel TARDIS;

	public void setDoorBlock(SpaceTimeCoordinate coordinate, float yRot) {
		this.getInteriorDoorData().setLocation(coordinate);
		this.getInteriorDoorData().setYRot(yRot);
		this.doorBlock = coordinate.copy();
		this.TARDIS.GetExteriorTile().setTargetLevel(this.TARDIS.GetLevel().dimension(), coordinate.GetBlockPos(), yRot,
				true);
	}

	public TARDISData(TARDISLevelCapability TARDIS) {
		this.TARDIS = TARDIS;
	}

	public TARDISData(Map<UUID, PlayerPosition> viewingPlayerMap, UUID ownerUUID,
	                  ExteriorModelContainer exteriorModelID, boolean powered, boolean isDiscoMode, boolean isSparking,
	                  boolean alarms, boolean refueling, DoorData interiorDoorData, SubsystemsData subSystemsData,
	                  ControlParameters controlData, MentalData tardisMentalData, ProtocolData protocolsData, long ticks, SpaceTimeCoordinate doorBlock,
	                  ResourceLocation vortex) {
		ViewingPlayerMap = new HashMap<>(viewingPlayerMap);
		OwnerUUID = ownerUUID;
		ExteriorModel = exteriorModelID;
		Powered = powered;
		AlarmsState = alarms;
		Refueling = refueling;
		Malfunctioning = isSparking;
		this.doorBlock = doorBlock;
		IsDiscoMode = isDiscoMode;
		InteriorDoorData = interiorDoorData;
		SubSystemsData = subSystemsData;
		ControlData = controlData;
		TARDISMentalData = tardisMentalData;
		ProtocolsData = protocolsData;
		this.ticks = ticks;
		if (vortex.equals(new ResourceLocation("", "")))
			this.Vortex = UniversalCommon.modRL("textures/rift/infiniteabyssofnothingness.png");
		else
			this.Vortex = vortex;
	}

	@Nullable public Player GetOwner() {
		if (this.TARDIS.GetLevel().isClientSide)
			return null;
		// return this.level.getServer().overworld().getPlayerByUUID(this.GetOwnerID());
		if (this.TARDIS.GetLevel().getServer() != null)
			if (this.TARDIS.GetLevel().getServer().getPlayerList().getPlayer(this.getOwnerUUID()) != null)
				return this.TARDIS.GetLevel().getServer().getPlayerList().getPlayer(this.getOwnerUUID());

		return null;
	}

	public void CycleVariant() {
		this.SetExteriorVariant(ExteriorsRegistry.CycleInGroup(this.ExteriorModel));
	}

	public void CycleVariantDown() {
		this.SetExteriorVariant(ExteriorsRegistry.CycleDownInGroup(this.ExteriorModel));
	}

	public boolean IsViewingTARDIS(UUID player) {
		return this.ViewingPlayerMap.containsKey(player);
	}

	public void SetExteriorVariant(ExteriorModelContainer model) {
		this.ExteriorModel = model;
		if (this.TARDIS.GetExteriorTile() != null) {
			this.TARDIS.GetExteriorTile().Model = model;
			this.TARDIS.GetExteriorTile().UpdateAll();
			this.TARDIS.GetExteriorTile().setChanged();
		}
	}

	public void SetPowered(boolean IsPoweredOn) {
		this.Powered = IsPoweredOn;
		if (this.TARDIS.GetFlightData().isInFlight() && !IsPoweredOn) {
			this.TARDIS.Crash();
		}
	}

	public void SetViewing(UUID player, PlayerPosition position) {
		this.ViewingPlayerMap.put(player, position);
	}

	public DoorData getInteriorDoorData() {
		if (this.InteriorDoorData == null) {
			this.InteriorDoorData = new DoorData(0, false, new SpaceTimeCoordinate(), 0);
		}
		return this.InteriorDoorData;
	}

	public ExteriorModelContainer getExteriorModel() {
		if (this.ExteriorModel == null) {
			Networking.sendToServer(new TriggerSyncCapVariantPacketC2S(this.TARDIS.GetLevel().dimension()));
			return ExteriorsRegistry.EXTERIORS.get(0);
		}
		return this.ExteriorModel;
	}

	public void setExteriorModel(@NotNull ExteriorModelContainer container) {
		this.ExteriorModel = container;
		if (this.TARDIS.GetExteriorTile() == null)
			return;
		this.TARDIS.GetExteriorTile().Model = container;
		this.TARDIS.GetExteriorTile().UpdateAll();
	}

}
