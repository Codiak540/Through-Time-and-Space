/* (C) TAMA Studios 2025 */
package com.code.tama.tts.server.capabilities.interfaces;

import com.code.tama.tts.client.gui.ARSGrid;
import com.code.tama.tts.client.gui.ARSPos;
import com.code.tama.tts.core.misc.containers.SpaceTimeCoordinate;
import com.code.tama.tts.core.tardis.brain.BrainData;
import com.code.tama.tts.core.tileentities.ExteriorTile;
import com.code.tama.tts.server.data.json.dataHolders.flightEvents.FlightEvent;
import com.code.tama.tts.server.data.tardis.PowerHandler;
import com.code.tama.tts.server.data.tardis.data.*;
import com.code.tama.tts.server.tardis.ExteriorState;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.common.util.INBTSerializable;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;

public interface ITARDISLevel extends INBTSerializable<CompoundTag> {
	BrainData GetBrain();

	/**
	 * @return The last player to interact with a TARDIS Control
	 */
	ServerPlayer getLastToInteract();

	/**
	 * @param pilot
	 *            The last player to interact with a TARDIS Control
	 */
	void setLastToInteract(ServerPlayer pilot);

	/** Whether the current TARDIS is marked as Operator */
	boolean isOperator();
	void setOperator(boolean b);

	/** Returns whether the TARDIS is capable of taking off in its current state */
	boolean CanTakeoff();

	/**
	 * Returns whether the TARDIS is capable of continuing a flight in its current
	 * state
	 **/
	boolean CanFly();

	/**
	 * Crash's the TARDIS, basically explosion at the exterior, particles, maybe
	 * some fire
	 */
	void Crash();

	/**
	 * Initiates the TARDIS takeoff sequence, the sequence goes as follows:
	 *
	 * <ol>
	 * <li>Starts takeoff animation and waits for it to finish
	 * <li>Calls ITARDISLevel#Fly() which then
	 * <ul>
	 * <li>Runs Calculations
	 * <ul>
	 * <li>Distance to Destination
	 * <li>Ticks before the Destination is reached
	 * </ul>
	 * <li>Finishes up flight
	 * <ul>
	 * <li>Force loads the exterior world
	 * <li>Utterly Destroys the exterior
	 * <li>Un-force loads the exterior world
	 * </ul>
	 * </ul>
	 * </ol>
	 */
	void Dematerialize();

	/**
	 * Finishes up the takeoff sequence by doing calculations and removing the
	 * exterior block
	 * <li>Runs Calculations
	 *
	 * <ul>
	 * <li>Distance to Destination
	 * <li>Ticks before the Destination is reached
	 * </ul>
	 *
	 * <li>Finishes up flight
	 *
	 * <ul>
	 * <li>Force loads the exterior world
	 * <li>Utterly Destroys the exterior
	 * <li>Un-force loads the exterior world
	 * </ul>
	 *
	 * </ul>
	 */
	@ApiStatus.Internal
	void Fly();

	void ForceLoadExteriorChunk(boolean ForceLoad);

	/**
	 * THIS ONLY EXISTS CLIENT SIDE DO NOT REFERENCE IT FROM SERVERS OTHERWISE YOU
	 * ARE GAY AND WILL CRASH EVERYTHING
	 */
	@OnlyIn(Dist.CLIENT)
	TARDISClientData GetClientData();

	Map<String, SpaceTimeCoordinate> GetWaypoints();

	ResourceKey<Level> GetCurrentLevel();

	TARDISData GetData();

	TARDISInteriorData GetInteriorData();

	ExteriorTile GetExteriorTile();

	TARDISFlightData GetFlightData();

	Level GetLevel();

	float GetLightLevel();

	TARDISNavigationalData GetNavigationalData();

	/** Finishes up the landing sequence * */
	@ApiStatus.Internal
	void Land();

	/** For when the TARDIS won't land. */
	void FuckingLandAlreadyDammit();

	/** Initiates the TARDIS Landing sequence * */
	void Rematerialize();

	void SetExteriorTile(ExteriorTile tile);

	/** Does what it says on the tin */
	void Tick();

	void ClientTick();

	void FlightTick();

	void SafeTakeoff();

	void UpdateClient(int toUpdate);

	long getTicks();

	void setData(TARDISData data);

	void setFlightData(TARDISFlightData data);

	void setNavigationalData(TARDISNavigationalData data);

	void setCurrentFlightEvent(FlightEvent event);
	FlightEvent getCurrentFlightEvent();

	void UpdateExteriorState(ExteriorState state);

	PowerHandler getEnergy();

	/**
	 * // TODO: THIS! INTERCOM MESSAGING!
	 */
	void receiveInterCommMessage(String message);

	/**
	 * Sends an Inter TARDIS Communications message to another TARDIS
	 *
	 * @param message
	 *            The message to be sent
	 * @param recipient
	 *            The recipients TARDISes dimension RL
	 */
	void sendInterCommMessage(String message, ResourceLocation recipient);

	/**
	 * NEW: exposes the log of received Inter TARDIS Communications messages so
	 * clients (e.g. the terminal GUI) can display them. TARDISLevelCapability
	 * already generates this via its {@code @Getter} on the InterCommsMessages
	 * field, so no implementation change is needed there - this just promotes it
	 * onto the interface.
	 */
	List<String> getInterCommsMessages();

	// ARS

	List<ARSGrid> getARSGrids();

	void addARSGrid(ARSGrid grid);

	void removeARSGrid(ARSPos pos);

	@Nullable ARSGrid getGridAt(ARSPos pos);

	long getRevTime();

	void setRevTime(long revTime);

	void setFlightSpeed(int speed);

	int getFlightSpeed();

	void setShouldRev(boolean shouldRev);

	/**
	 * Attunes an ItemStack to the TARDIS.
	 *
	 * @return Whether attunment was successful.
	 */
	boolean attuneItem(ItemStack toAttune);

	boolean IsAttuned(ItemStack stack);

	ItemStack toolSlot();

	void setToolSlot(ItemStack stack);
}