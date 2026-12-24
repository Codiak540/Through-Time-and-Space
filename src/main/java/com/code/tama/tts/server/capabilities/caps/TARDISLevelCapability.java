/* (C) TAMA Studios 2025 */
package com.code.tama.tts.server.capabilities.caps;

import com.code.tama.triggerapi.data.DatapackRegistry;
import com.code.tama.triggerapi.helpers.MathUtils;
import com.code.tama.triggerapi.universal.UniversalServerOnly;
import com.code.tama.tts.TTSMod;
import com.code.tama.tts.TardisTickCoroutine;
import com.code.tama.tts.client.gui.ARSGrid;
import com.code.tama.tts.client.gui.ARSPos;
import com.code.tama.tts.core.blocks.tardis.ExteriorBlock;
import com.code.tama.tts.core.config.TTSConfig;
import com.code.tama.tts.core.events.TardisEvent;
import com.code.tama.tts.core.misc.BlockHelper;
import com.code.tama.tts.core.misc.LoopingSound;
import com.code.tama.tts.core.misc.containers.SpaceCoordinate;
import com.code.tama.tts.core.misc.containers.SpaceTimeCoordinate;
import com.code.tama.tts.core.networking.Networking;
import com.code.tama.tts.core.networking.packets.C2S.dimensions.TriggerSyncCapLightPacketC2S;
import com.code.tama.tts.core.networking.packets.C2S.dimensions.TriggerSyncCapPacketC2S;
import com.code.tama.tts.core.networking.packets.S2C.FlightLoopSoundPacketS2C;
import com.code.tama.tts.core.networking.packets.S2C.dimensions.SyncTARDISCapPacketS2C;
import com.code.tama.tts.core.networking.packets.S2C.dimensions.SyncTARDISFlightEventPacketS2C;
import com.code.tama.tts.core.networking.packets.S2C.exterior.ExteriorStatePacket;
import com.code.tama.tts.core.registries.forge.TTSBlocks;
import com.code.tama.tts.core.registries.tardis.FlightTerminationProtocolRegistry;
import com.code.tama.tts.core.registries.tardis.LandingTypeRegistry;
import com.code.tama.tts.core.tardis.brain.BrainData;
import com.code.tama.tts.core.tileentities.ExteriorTile;
import com.code.tama.tts.server.ServerThreads;
import com.code.tama.tts.server.capabilities.Capabilities;
import com.code.tama.tts.server.capabilities.interfaces.ITARDISLevel;
import com.code.tama.tts.server.data.json.dataHolders.flightEvents.DecoyFlightEvent;
import com.code.tama.tts.server.data.json.dataHolders.flightEvents.FlightEvent;
import com.code.tama.tts.server.data.json.lists.DataFlightEventList;
import com.code.tama.tts.server.data.json.loaders.InteriorHumDPLoader;
import com.code.tama.tts.server.data.json.loaders.MoodDPLoader;
import com.code.tama.tts.server.data.json.loaders.PersonalityDPLoader;
import com.code.tama.tts.server.data.tardis.DataUpdateValues;
import com.code.tama.tts.server.data.tardis.EnergyMode;
import com.code.tama.tts.server.data.tardis.PowerHandler;
import com.code.tama.tts.server.data.tardis.data.*;
import com.code.tama.tts.server.tardis.ExteriorState;
import lombok.Getter;
import lombok.Setter;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.server.ServerLifecycleHooks;
import org.jetbrains.annotations.Nullable;

import java.util.*;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;

import static com.code.tama.tts.core.blocks.tardis.ExteriorBlock.FACING;

public class TARDISLevelCapability implements ITARDISLevel {
    private long revTime, ticks, lastFlightEvent;
    private int Speed;
    private boolean isOperator = false, ShouldRev = false;

    Level level;
    ExteriorTile exteriorTile;
    ServerPlayer lastInteractor = null;
    // private Thread TickThread;
    private TardisTickCoroutine TardisTickCoroutine;

    private TARDISData data = new TARDISData(this);
    private TARDISNavigationalData navigationalData = new TARDISNavigationalData(this);
    private TARDISInteriorData environmentalData = new TARDISInteriorData(this);
    private TARDISFlightData flightData = new TARDISFlightData(this);
    @OnlyIn(Dist.CLIENT)
    private final TARDISClientData clientData = new TARDISClientData(this);
    private BrainData TardisBrain;

    private ItemStack ToolSlot = ItemStack.EMPTY;

    private final Map<String, SpaceTimeCoordinate> Waypoints = new HashMap<>();
    private final PowerHandler powerHandler = new PowerHandler(this);
    private LoopingSound interiorHum;
    @Getter
    @Setter
    private Map<ARSPos, ARSGrid> ARS_GRIDS = new HashMap<>();
    @Getter
    private final List<String> InterCommsMessages = new ArrayList<>();

    public TARDISLevelCapability(Level level) {
        this.level = level;
    }

    @SuppressWarnings("unchecked")
    public void onCreate() {
        this.GetData().getTARDISMentalData().setMood(MoodDPLoader.getMood("tts:calm"));
        List<PersonalityDPLoader.TARDISPersonality> l = (List<PersonalityDPLoader.TARDISPersonality>) DatapackRegistry
                .getLoader(PersonalityDPLoader.ID).list;
        this.GetData().getTARDISMentalData().setPersonality(l.get(ThreadLocalRandom.current().nextInt(l.size())));
    }

    @Override
    public CompoundTag serializeNBT() {
        CompoundTag tag = new CompoundTag();
        this.powerHandler.saveNBT(tag);

        if (data != null)
            tag.put("data", TARDISData.CODEC.encodeStart(NbtOps.INSTANCE, data).get().orThrow());
        if (flightData != null)
            tag.put("flight_data", TARDISFlightData.CODEC.encodeStart(NbtOps.INSTANCE, flightData).get().orThrow());
        if (navigationalData != null)
            tag.put("navigational_data",
                    TARDISNavigationalData.CODEC.encodeStart(NbtOps.INSTANCE, navigationalData).get().orThrow());
        if (environmentalData != null)
            tag.put("environmental_data",
                    TARDISInteriorData.CODEC.encodeStart(NbtOps.INSTANCE, environmentalData).get().orThrow());

        for (int i = 0; i < InterCommsMessages.size(); i++) {
            tag.putString("mes_" + i, InterCommsMessages.get(i));
        }

        List<ARSGrid> grids = new ArrayList<>();
        List<ARSPos> gridPoss = new ArrayList<>();
        this.ARS_GRIDS.forEach((g, x) -> {
            grids.add(x);
            gridPoss.add(g);
        });
        for (int i = 0; i < ARS_GRIDS.size(); i++) {
            tag.put("ars_" + i, grids.get(i).serialize());
            tag.put("ars_pos_" + i, gridPoss.get(i).serializeNBT());
        }

        List<String> waypointNames = new ArrayList<>();
        List<SpaceTimeCoordinate> waypointCoordinates = new ArrayList<>();

        this.Waypoints.forEach((n, c) -> {
            waypointNames.add(n);
            waypointCoordinates.add(c);
        });
        for (int i = 0; i < Waypoints.size(); i++) {
            tag.putString("waypoint_id_" + i, waypointNames.get(i));
            tag.put("waypoint_pos_" + i, waypointCoordinates.get(i).serializeNBT());
        }

        tag.putInt("messages", InterCommsMessages.size());
        tag.putInt("rooms", ARS_GRIDS.size());
        tag.putInt("waypoints", Waypoints.size());

        tag.put("toolSlot", this.ToolSlot.getOrCreateTag());

        return tag;
    }

    @Override
    public void deserializeNBT(CompoundTag nbt) {
        this.powerHandler.loadNBT(nbt);
        this.data = TARDISData.CODEC.parse(NbtOps.INSTANCE, nbt.get("data")).get().orThrow();
        this.navigationalData = TARDISNavigationalData.CODEC.parse(NbtOps.INSTANCE, nbt.get("navigational_data")).get()
                .orThrow();
        this.flightData = TARDISFlightData.CODEC.parse(NbtOps.INSTANCE, nbt.get("flight_data")).get().orThrow();
        this.environmentalData = TARDISInteriorData.CODEC.parse(NbtOps.INSTANCE, nbt.get("environmental_data")).get()
                .orThrow();

        this.data.setTARDIS(this);
        this.navigationalData.setTARDIS(this);
        this.flightData.setTARDIS(this);
        this.environmentalData.setTARDIS(this);

        for (int i = 0; i < nbt.getInt("messages"); i++) {
            InterCommsMessages.add(nbt.getString("mes_" + i));
        }

        for (int i = 0; i < nbt.getInt("rooms"); i++) {
            ARS_GRIDS.put(ARSPos.deserialize(nbt.getCompound("ars_pos_" + i)),
                    ARSGrid.deserialize(nbt.getCompound("ars_" + i)));
        }

        for (int i = 0; i < nbt.getInt("waypoints"); i++) {
            SpaceTimeCoordinate c = new SpaceTimeCoordinate();
            c.deserializeNBT(nbt.getCompound("waypoint_pos" + i));
            Waypoints.put(nbt.getString("waypoint_id_" + i), c);
        }

        CompoundTag t = nbt.getCompound("toolSlot");
        this.ToolSlot = ItemStack.of(t);
        this.ToolSlot.deserializeNBT(t);
    }

    public BrainData GetBrain() {
        return TardisBrain;
    }

    public TARDISData GetData() {
        return data;
    }

    @Override
    public TARDISInteriorData GetInteriorData() {
        return this.environmentalData;
    }

    @Override
    public void setData(TARDISData data) {
        this.data = data;
        this.data.setTARDIS(this);
    }

    @Override
    public void setNavigationalData(TARDISNavigationalData data) {
        this.navigationalData = data;
        this.navigationalData.setTARDIS(this);
    }

    @Override
    public void setCurrentFlightEvent(@Nullable FlightEvent event) {
        if (event == null)
            event = new DecoyFlightEvent();
        this.GetFlightData().setFlightEvent(event.copy());
    }

    @Override
    public FlightEvent getCurrentFlightEvent() {
        return this.GetFlightData().getFlightEvent();
    }

    @Override
    public void UpdateExteriorState(ExteriorState state) {
        if (this.GetExteriorTile() == null || this.level.isClientSide)
            return;
        ForceLoadExteriorChunk(true);
        if (state.equals(ExteriorState.SHOULDNTEXIST))
            GetExteriorTile().UtterlyDestroy();

        else {
            long tick = this.GetLevel().getGameTime();

            this.exteriorTile.state = state;

            Networking.sendPacketToDimension(
                    new ExteriorStatePacket(this.GetNavigationalData().GetDestinationSpacetimeCoord().GetBlockPos(),
                            state, tick),
                    this.getExteriorLevel());
        }
        ForceLoadExteriorChunk(false);
    }

    @Override
    public PowerHandler getEnergy() {
        return this.powerHandler;
    }

    @Override
    public void setFlightData(TARDISFlightData data) {
        this.flightData = data;
        this.flightData.setTARDIS(this);
    }

    public TARDISNavigationalData GetNavigationalData() {
        return navigationalData;
    }

    @Override
    public TARDISClientData GetClientData() {
        return this.clientData;
    }

    @Override
    public Map<String, SpaceTimeCoordinate> GetWaypoints() {
        return this.Waypoints;
    }

    public TARDISFlightData GetFlightData() {
        return flightData;
    }

    @Override
    public Level GetLevel() {
        return this.level;
    }

    @Override
    public ServerPlayer getLastToInteract() {
        return this.lastInteractor;
    }

    @Override
    public void setLastToInteract(ServerPlayer pilot) {
        this.lastInteractor = pilot;
    }

    @Override
    public boolean isOperator() {
        return this.isOperator;
    }

    @Override
    public void setOperator(boolean b) {
        this.isOperator = b;
    }

    @Override
    public boolean CanTakeoff() {
        return this.isOperator
                || this.data.getSubSystemsData().getDematerializationCircuit().isActivated() && this.data.isPowered()
                && this.data.getControlData().isCoordinateLock() && !this.data.getControlData().isVortexAnchor()
                && this.powerHandler.getPower() > 0 && !this.data.getControlData().isEngineBrake();
    }

    @Override
    public boolean CanFly() {
        return this.isOperator
                || this.data.getSubSystemsData().getDematerializationCircuit().isActivated() && this.data.isPowered()
                && this.powerHandler.getPower() > 0 && !this.data.getControlData().isEngineBrake();
    }

    @Override
    public ResourceKey<Level> GetCurrentLevel() {
        if (this.navigationalData.getLocation().getLevelKey() != null)
            return this.navigationalData.getLocation().getLevelKey();
        if (this.level.isClientSide && this.navigationalData.getLocDimensionKey() == null)
            this.UpdateClient(DataUpdateValues.DATA);
        if (this.navigationalData.getLocDimensionKey() == null) {
            if (this.GetExteriorTile() != null) {
                this.navigationalData.setLocDimensionKey(
                        Objects.requireNonNull(Objects.requireNonNull(this.GetExteriorTile()).getLevel()).dimension());
            } else if (!this.level.isClientSide)
                this.GetNavigationalData()
                        .SetCurrentLevel(Objects.requireNonNull(this.level.getServer()).overworld().dimension());
        }

        return this.navigationalData.getLocDimensionKey() == null
                ? Level.OVERWORLD
                : this.navigationalData.getLocDimensionKey();
    }

    /**
     * If you call this while the TARDIS is in flight you're gay, and it'll return
     * null. <b>DO NOT CALL THIS WHILE THE TARDIS IS IN FLIGHT</b><br />
     *
     * @return The ExteriorTile belonging to this TARDIS
     */
    @Override
    @Nullable
    public ExteriorTile GetExteriorTile() {
        if (this.exteriorTile != null)
            return this.exteriorTile;

        if (this.level.isClientSide || this.level.getServer() == null)
            return null;

        // Use GetCurrentLevel() here (not
        // this.navigationalData.getExteriorDimensionKey()
        // directly) - the two used to disagree: this guard checked
        // exteriorDimensionKey,
        // which is often still null at this point, while the actual lookup below
        // already
        // used GetCurrentLevel() (which has a real fallback via
        // navigationalData.getLocation()).
        // That mismatch meant this method returned null far more often than it should
        // have,
        // even when a real exterior tile existed and GetCurrentLevel() could find it
        // fine.
        ServerLevel tardisLevel = this.level.getServer().getLevel(GetCurrentLevel());
        if (tardisLevel == null)
            return null;

        this.ForceLoadExteriorChunk(true);

        BlockEntity fromChunk = tardisLevel
                .getBlockEntity(GetNavigationalData().GetExteriorSpaceTimeCoord().GetBlockPos());

        this.ForceLoadExteriorChunk(false);

        if (fromChunk instanceof ExteriorTile tile)
            return this.exteriorTile = tile;

        return null;
    }

    @Override
    public void SetExteriorTile(ExteriorTile exteriorTile) {
        this.exteriorTile = exteriorTile;
        // this.exteriorTile.SetInteriorAndSyncWithBlock(this.level.dimension());
        assert exteriorTile.getLevel() != null;
        this.navigationalData
                .setLocation(new SpaceTimeCoordinate(exteriorTile.getBlockPos(), exteriorTile.getLevel().dimension()));
        this.exteriorTile.updateModel();
        assert exteriorTile.getLevel() != null;
        this.navigationalData.setLocDimensionKey(exteriorTile.getLevel().dimension());
    }

    @Override
    public void Fly() {
        // Null exterior checks!
        this.NullExteriorChecksAndFixes();

        if (!this.CanTakeoff() || this.GetLevel().isClientSide())
            return;

        SpaceCoordinate.memSet(this.GetNavigationalData().getPrevLocAddr(), this.GetNavigationalData().getLocation());
        this.GetNavigationalData().setPrevLocDimensionKey(this.GetNavigationalData().getLocDimensionKey());
        this.GetNavigationalData().setPrevLocTimezone(this.GetNavigationalData().getLocTimeZone());

        if (this.GetExteriorTile() != null) {
            ExteriorTile ext = this.GetExteriorTile();

            assert ext != null;
            Level exteriorLevel = ext.getLevel();
            assert exteriorLevel != null;
            this.ForceLoadExteriorChunk(true);

            ext.UtterlyDestroy();

            this.ForceLoadExteriorChunk(false);
        }

        this.GetFlightData().setInFlight(true);
        this.setFlightSpeed((int) (this.getRevTime() / 40)); // For every 2 seconds you rev, you get +1 speed
        MinecraftForge.EVENT_BUS.post(new TardisEvent.TakeOff(this, TardisEvent.State.END));

        this.UpdateClient(DataUpdateValues.ALL);
    }

    public void FlightTick() {
        this.GetFlightData().setTicksInFlight(this.GetFlightData().getTicksInFlight() + 1);

        if (!this.CanFly())
            this.Crash();

        if (this.GetData().getControlData().isVortexAnchor())
            return;

        SpaceTimeCoordinate current = this.GetNavigationalData().getLocation();
        SpaceTimeCoordinate delta = flightData.distanceToLoc();

        double speed = TTSConfig.ServerConfig.BLOCKS_PER_TICK.get() + this.data.getControlData().GetArtronPacketOutput()
                + (this.data.getControlData().isAPCState() ? 10 : 0) + this.getFlightSpeed(); // speed in blocks per
        // tick, calculated
        // using
        // default config value, + Artron packet output
        // + APC on ? 10 : 0 + getFlightSpeed()

        double dx = Math.signum(delta.x()) * speed;
        double dy = Math.signum(delta.y()) * speed;
        double dz = Math.signum(delta.z()) * speed;

        current.AddX(dx).AddY(dy).AddZ(dz);

        this.GetNavigationalData().setLocation(current);

        this.powerHandler.extractPower(((int) speed + (this.data.getControlData().Stabilizers ? 5 : 0)
                + ((this.GetFlightData().getTicksInFlight() / 1000))), false); // The longer you're in flight for,
        // the faster fuel drains, for every
        // 50 seconds you're in flight,
        // it'll drain 1 fuel unit faster

        if (!level.isClientSide)
            HandleFlightEvents();
    }

    public void HandleFlightEvents() {
        if (this.data.getControlData().Stabilizers) {
            if (!(this.getCurrentFlightEvent() instanceof DecoyFlightEvent))
                this.setCurrentFlightEvent(null);
            return;
        }

        // Sometimes just add a little helmic drift
        if (ticks % (80 + ThreadLocalRandom.current().nextInt(120)) == 1) {
            this.data.getControlData().setHelmicRegulator(
                    this.data.getControlData().getHelmicRegulator() + ThreadLocalRandom.current().nextInt(2) - 1 // Set
                    // it
                    // to
                    // a
                    // value
                    // of
                    // -1
                    // to
                    // 1
            );
            this.UpdateClient(DataUpdateValues.DATA);
        }
        // and temporal drift
        if (ticks % (40 + ThreadLocalRandom.current().nextInt(60)) == 1) {
            this.flightData.setDrift(this.flightData.getDrift() + ThreadLocalRandom.current().nextInt(10) - 5 // set it
                    // to a
                    // value
                    // from
                    // -5 to
                    // 5
            );
            this.UpdateClient(DataUpdateValues.FLIGHT);
        }

        if (!(this.getCurrentFlightEvent() instanceof DecoyFlightEvent)) { // If there's an actual flight event
            if (this.getCurrentFlightEvent().RequiredControls.isEmpty()) { // And it's completed
                this.setCurrentFlightEvent(null); // Clear the flight event

                // Post the forge event
                TardisEvent.FlightEventSucceed event = new TardisEvent.FlightEventSucceed(this);
                MinecraftForge.EVENT_BUS.post(event);

                this.powerHandler.receivePower(EnergyMode.POTENTIAL, ticks - lastFlightEvent, false); // Add potential
                // energy

                this.lastFlightEvent = ticks;
                this.UpdateClient(DataUpdateValues.FLIGHT_EVENTS);
            }
            if ((this.ticks - (this.lastFlightEvent
                    + this.getCurrentFlightEvent().Time) > TTSConfig.ServerConfig.FLIGHT_EVENT_DURATION.get())) {

                // Post the forge event
                TardisEvent.FlightEventFail event = new TardisEvent.FlightEventFail(this);
                MinecraftForge.EVENT_BUS.post(event);
                // If someone cancelled it, just stop.
                if (event.isCanceled())
                    return;

                // Perform the failure action of this specific flight event
                this.getCurrentFlightEvent().action.Action.accept(this);

                // Clear the flight event
                this.setCurrentFlightEvent(null);
                this.lastFlightEvent = ticks;
                this.UpdateClient(DataUpdateValues.FLIGHT_EVENTS);
            }
        }

        // Timing stuff to make sure you don't get a new flight event every tick
        if (!(this.ticks % TTSConfig.ServerConfig.TICKS_BETWEEN_FLIGHT_EVENT.get() == 1
                && this.ticks - this.lastFlightEvent > TTSConfig.ServerConfig.TICKS_BETWEEN_FLIGHT_EVENT.get())
                || this.GetFlightData().getTicksInFlight() < 80)
            return;

        int eventIndex = Math.max(ThreadLocalRandom.current().nextInt(0, DataFlightEventList.getList().size()), 0);

        this.setCurrentFlightEvent(DataFlightEventList.getList().get(eventIndex));

        TardisEvent.FlightEventStart event = new TardisEvent.FlightEventStart(this);
        MinecraftForge.EVENT_BUS.post(event);
        if (event.isCanceled()) {
            this.setCurrentFlightEvent(null);
            return;
        }

        this.level.players().forEach(
                p -> p.sendSystemMessage(Component.literal("Flight event: " + this.getCurrentFlightEvent().name)));

        this.lastFlightEvent = this.ticks;
        this.UpdateClient(DataUpdateValues.FLIGHT_EVENTS);
    }

    @Override
    public void Dematerialize() {
        // Only the server ever drives a real stage transition. Bailing here, before
        // touching any state or posting any event, stops the client-side prediction
        // call (from AbstractControlEntity#interact) from double-firing this logic.
        if (this.level.isClientSide())
            return;

        if (this.GetData().getControlData().isSimpleMode()) {
            this.GetData().getControlData().setCoordinateLock(true);
            this.GetData().getControlData().setAPCState(true);
            this.GetData().getInteriorDoorData().setDoorsOpen(0);
            this.GetData().getControlData().setVortexAnchor(false);
            this.GetData().getControlData().setArtronPacketOutput(1);
            this.GetData().getControlData()
                    .setFlightTerminationProtocol(FlightTerminationProtocolRegistry.POLITE_TERMINUS);
            this.GetData().getControlData().setHandbrake(false);
        }
        if (!this.CanTakeoff())
            return;

        if (this.GetFlightData().isInFlight() || this.GetFlightData().IsTakingOff())
            return;

        TardisEvent.TakeOff event = new TardisEvent.TakeOff(this, TardisEvent.State.START);
        MinecraftForge.EVENT_BUS.post(event);

        if (event.isCanceled())
            return;

        this.data.setMalfunctioning(false);
        GetFlightData().setPlayRotorAnimation(true);

        // Use the real getter (which lazily resolves/loads the tile) rather than the
        // raw cached field, which is legitimately null until something populates it -
        // checking the raw field here was skipping the whole Taking Off stage.
        if (this.GetExteriorTile() == null) {
            // No exterior exists at all (e.g. a glitched TARDIS who lost its exterior) -
            // nothing to
            // animate or destroy, so just go straight to flight.
            Fly();
            return;
        }

        // Hand off to the Takeoff thread / PhysicalStateManager, which owns the
        // Taking Off stage (sound, animation, then Fly()).
        ServerThreads.TakeoffThread(this).start();
    }

    @Override
    public void Rematerialize() {
        if (this.level.isClientSide())
            return;

        if (!this.flightData.isInFlight())
            return;

        this.GetData().getControlData().pop();

        TardisEvent.Land event = new TardisEvent.Land(this, TardisEvent.State.START);
        MinecraftForge.EVENT_BUS.post(event);

        if (event.isCanceled())
            return;

        ServerThreads.LandingThread(this).start();
    }

    @Override
    public void Land() {
        this.flightData.setInFlight(false);
        this.flightData.setTicksInFlight(0);
        if (!this.GetLevel().isClientSide) {

            ServerLevel CurrentLevel = Objects.requireNonNull(this.GetLevel().getServer())
                    .getLevel(this.GetNavigationalData().GetDestinationSpacetimeCoord().getLevelKey());
            assert CurrentLevel != null;

            this.ForceLoadExteriorChunk(true);

            BlockPos pos = BlockHelper.snapToGround(this.GetLevel(),
                    this.GetNavigationalData().GetDestinationSpacetimeCoord().GetBlockPos());

            // Perform landing protocol calculations and stuffs
            this.GetData().getControlData().getFlightTerminationProtocol().OnLand(this, pos, CurrentLevel);
            pos = this.GetData().getControlData().getFlightTerminationProtocol().GetLandPos();
            if (pos == null)
                pos = BlockHelper.snapToGround(this.GetLevel(),
                        this.GetNavigationalData().GetDestinationSpacetimeCoord().GetBlockPos());
            pos = LandingTypeRegistry.UP.GetLandingPos(pos, CurrentLevel);

            if (CurrentLevel.isOutsideBuildHeight(pos))
                pos = pos.atY(64);

            SpaceTimeCoordinate coords = new SpaceTimeCoordinate(pos, CurrentLevel.dimension());

            this.GetNavigationalData().SetExteriorLocation(coords);
            this.GetNavigationalData().forceSetDestination(coords);
            this.GetNavigationalData().setFacing(this.GetNavigationalData().getDestinationFacing());

            BlockState exteriorBlockState = TTSBlocks.EXTERIOR_BLOCK.get().defaultBlockState();

            CurrentLevel.setBlock(this.GetNavigationalData().GetDestinationSpacetimeCoord().GetBlockPos(),
                    exteriorBlockState.setValue(FACING, this.GetNavigationalData().getFacing()), 3);

            this.GetLevel().setBlockAndUpdate(coords.GetBlockPos(), exteriorBlockState);
            if (CurrentLevel.getBlockEntity(pos) != null) {
                this.SetExteriorTile(((ExteriorTile) CurrentLevel.getBlockEntity(pos)));
            } else {
                ExteriorTile tile = ((ExteriorTile) ((ExteriorBlock) exteriorBlockState.getBlock())
                        .newBlockEntity(coords.GetBlockPos(), exteriorBlockState));
                assert tile != null;
                CurrentLevel.setBlockEntity(tile);
                tile.setLevel(CurrentLevel);
                this.SetExteriorTile(tile);
            }
            this.ForceLoadExteriorChunk(false);
        }

        MinecraftForge.EVENT_BUS.post(new TardisEvent.Land(this, TardisEvent.State.END));
        this.GetNavigationalData().SetExteriorLocation(this.GetNavigationalData().GetDestinationSpacetimeCoord());
        this.NullExteriorChecksAndFixes();
    }

    @Override
    public void FuckingLandAlreadyDammit() {
        this.flightData.setInFlight(false);
        this.flightData.setTicksInFlight(0);
        if (!this.GetLevel().isClientSide) {

            ServerLevel CurrentLevel = Objects.requireNonNull(this.GetLevel().getServer())
                    .getLevel(this.GetNavigationalData().GetDestinationSpacetimeCoord().getLevelKey());
            assert CurrentLevel != null;

            this.ForceLoadExteriorChunk(true);

            BlockPos pos = this.GetNavigationalData().GetDestinationSpacetimeCoord().GetBlockPos();

            if (CurrentLevel.isOutsideBuildHeight(pos))
                pos = pos.atY(80);

            SpaceTimeCoordinate coords = new SpaceTimeCoordinate(pos, CurrentLevel.dimension());

            this.GetNavigationalData().SetExteriorLocation(coords);
            this.GetNavigationalData().setDestination(coords);
            this.GetNavigationalData().setFacing(this.GetNavigationalData().getDestinationFacing());

            BlockState exteriorBlockState = TTSBlocks.EXTERIOR_BLOCK.get().defaultBlockState();

            CurrentLevel.setBlock(this.GetNavigationalData().GetDestinationSpacetimeCoord().GetBlockPos(),
                    exteriorBlockState.setValue(FACING, this.GetNavigationalData().getFacing()), 3);

            this.GetLevel().setBlockAndUpdate(coords.GetBlockPos(), exteriorBlockState);
            if (CurrentLevel.getBlockEntity(pos) != null) {
                this.SetExteriorTile(((ExteriorTile) CurrentLevel.getBlockEntity(pos)));
            } else {
                ExteriorTile tile = ((ExteriorTile) ((ExteriorBlock) exteriorBlockState.getBlock())
                        .newBlockEntity(coords.GetBlockPos(), exteriorBlockState));
                assert tile != null;
                CurrentLevel.setBlockEntity(tile);
                tile.setLevel(CurrentLevel);
                this.SetExteriorTile(tile);
            }
            this.ForceLoadExteriorChunk(false);
            this.GetFlightData().setPlayRotorAnimation(false);
            this.UpdateClient(DataUpdateValues.ALL);
        }

        MinecraftForge.EVENT_BUS.post(new TardisEvent.Land(this, TardisEvent.State.END));
        this.GetNavigationalData().SetExteriorLocation(this.GetNavigationalData().GetDestinationSpacetimeCoord());
        this.NullExteriorChecksAndFixes();
    }

    @Override
    public void Crash() {
        if (this.level.isClientSide || !this.flightData.isInFlight())
            return;

        TardisEvent.Crash event = new TardisEvent.Crash(this, TardisEvent.State.START);
        MinecraftForge.EVENT_BUS.post(event);

        if (event.isCanceled())
            return;

        // this.flightData.setInFlight(false);
        this.data.setMalfunctioning(true);
        this.environmentalData
                .SetLightLevel((float) MathUtils.clamp((double) this.level.random.nextInt(10) / 10, 0.3, 0.7));

        this.Rematerialize();
        // new CrashThread(this).start();
        // this.NullExteriorChecksAndFixes();
    }

    public static Rotation DirectionToRotation(Direction direction) {
        return switch (direction) {
            case DOWN, WEST -> Rotation.COUNTERCLOCKWISE_90;
            case UP, EAST -> Rotation.CLOCKWISE_90;
            case SOUTH -> Rotation.CLOCKWISE_180;
            default -> Rotation.NONE;
        };
    }

    /**
     * TODO: ADD MORE HERE!
     */
    public void NullExteriorChecksAndFixes() {
        if (!this.level.isClientSide)
            if (Objects.requireNonNull(this.level.getServer()).getLevel(this.GetCurrentLevel()) == null)
                this.GetNavigationalData().SetCurrentLevel(this.level.getServer().overworld().dimension());
    }

    public void SafeTakeoff() {
        this.GetData().getControlData().push();

        this.GetData().getControlData().setHelmicRegulator(5);
        this.GetData().getControlData().setSimpleMode(true);
        this.GetNavigationalData().forceSetDestination(
                new SpaceTimeCoordinate(UniversalServerOnly.getServer().overworld().getSharedSpawnPos()));
        this.GetData().getControlData().setCoordinateLock(true);
        this.Dematerialize();
    }

    public void UpdateClient(int toUpdate) {
        // ThreadUtils.RunThread((cap, toSync) -> {
        TARDISLevelCapability cap = this;
        if (cap.level == null)
            return;
        if (this.level.isClientSide)
            Networking.sendPacketToDimension(cap.level.dimension(),
                    new TriggerSyncCapPacketC2S(cap.level.dimension(), toUpdate));
        else {
            if (toUpdate == DataUpdateValues.FLIGHT_EVENTS) {
                Networking.sendPacketToDimension(cap.level.dimension(),
                        new SyncTARDISFlightEventPacketS2C(cap.GetFlightData().getFlightEvent()));
            } else {

                Networking.sendPacketToDimension(cap.level.dimension(), new SyncTARDISCapPacketS2C(cap, toUpdate));

                if (this.GetExteriorTile() != null) {
                    Objects.requireNonNull(cap.GetExteriorTile()).Model = cap.data.getExteriorModel();
                    Objects.requireNonNull(cap.GetExteriorTile()).UpdateAll();
                    cap.GetExteriorTile().getLevel().sendBlockUpdated(cap.GetExteriorTile().getBlockPos(),
                            cap.GetExteriorTile().getBlockState(), cap.GetExteriorTile().getBlockState(), 3);
                }
            }
        }
        // }, this, toUpdate, "tardis_update_thread");
    }

    @SuppressWarnings("unchecked")
    List<InteriorHumDPLoader.InteriorHum> getHumList() {
        return (List<InteriorHumDPLoader.InteriorHum>) Objects
                .requireNonNull(DatapackRegistry.getLoader(InteriorHumDPLoader.ID)).list.getList();
    }

    SoundEvent GetHum() {
        if (this.environmentalData.getHum() > getHumList().size() - 1 || this.environmentalData.getHum() < 0)
            this.environmentalData.setHum(getHumList().size() - 1);

        return SoundEvent.createFixedRangeEvent((getHumList().get(this.environmentalData.getHum())).hum(), 1f);
    }

    private void TickThread() {
        // if (TickThread == null || !TickThread.isAlive()) {
        // TickThread = CommonThreads.TARDISTickThread(this);
        // TickThread.start();
        // }
        if (TardisTickCoroutine == null) {
            this.TardisTickCoroutine = new TardisTickCoroutine(this);
            TardisTickCoroutine.start();
        }

    }

    @Override
    public void Tick() {
        this.ticks++;

        if (this.ShouldRev) {
            if (this.revTime == 0) {
                Networking.sendPacketToDimension(new FlightLoopSoundPacketS2C(true), this.level);
            }
            if (this.data.getControlData().isHandbrake())
                this.revTime++;
            else {
                this.ShouldRev = false;
                this.revTime = 0;
                Networking.sendPacketToDimension(new FlightLoopSoundPacketS2C(false), this.level);
                // FlightSoundThread.stop(this.level, AMBIENT_SOUND_POS);
                this.Dematerialize();
            }
        }

        TickThread();

        if (this.ticks % 600 == 1) { // Update client every 30 seconds
            this.UpdateClient(DataUpdateValues.DATA);
        }
    }

    @Override
    public void ClientTick() {
        this.ticks++;

        TickThread();

        SoundEvent hum = this.GetHum();
        if (hum == null)
            return;

        if (this.interiorHum == null || (this.interiorHum.getSound() != null
                && !this.interiorHum.getSound().getLocation().equals(hum.getLocation()))) {

            if (this.interiorHum != null) {
                this.interiorHum.Stop();
            }

            this.interiorHum = new LoopingSound(hum);
            this.interiorHum.setVolume(0.2f);

            Minecraft mc = Minecraft.getInstance();
            mc.tell(() -> {
                mc.getMusicManager().stopPlaying();
                mc.getSoundManager().play(this.interiorHum);
            });
        }
    }

    @Override
    public float GetLightLevel() {
        if (this.environmentalData.getLightLevel() == 0.0f) {
            Networking.sendToServer(new TriggerSyncCapLightPacketC2S(this.level.dimension()));
            return 0.1f;
        }
        return this.environmentalData.getLightLevel();
    }

    @Override
    public long getTicks() {
        return this.ticks;
    }

    @Override
    public void ForceLoadExteriorChunk(boolean forceLoad) {
        MinecraftServer server = this.level.getServer();

        if (server != null) {
            server.execute(() -> {
                ServerLevel exteriorLevel = getExteriorLevel();

                ChunkPos pos = new ChunkPos(GetNavigationalData().GetExteriorSpaceTimeCoord().GetBlockPos());

                exteriorLevel.setChunkForced(pos.x, pos.z, forceLoad);
            });
        }
    }

    public static ITARDISLevel GetTARDISCap(Level level) {
        if (level.getCapability(Capabilities.TARDIS_LEVEL_CAPABILITY).isPresent())
            return level.getCapability(Capabilities.TARDIS_LEVEL_CAPABILITY).orElse(null);
        else
            return null;
    }

    public static LazyOptional<ITARDISLevel> GetTARDISCapSupplier(Level level) {
        return level.getCapability(Capabilities.TARDIS_LEVEL_CAPABILITY);
    }

    public static LazyOptional<ITARDISLevel> GetTARDISCapSupplier(ResourceKey<Level> level) {
        return ServerLifecycleHooks.getCurrentServer().getLevel(level)
                .getCapability(Capabilities.TARDIS_LEVEL_CAPABILITY);
    }

    public static LazyOptional<ITARDISLevel> GetClientTARDISCapSupplier() {
        return Minecraft.getInstance().level.getCapability(Capabilities.TARDIS_LEVEL_CAPABILITY);
    }

    public ServerLevel getExteriorLevel() {
        return this.GetNavigationalData().GetDestinationSpacetimeCoord().getLevel().getServer()
                .getLevel(this.navigationalData.getLocation().getLevelKey());
    }

    public void sendInterCommMessage(String message, ResourceLocation recipient) {
        if (level.isClientSide)
            return;
        GetTARDISCapSupplier(Objects.requireNonNull(Objects.requireNonNull(level.getServer())
                .getLevel(ResourceKey.create(Registries.DIMENSION, recipient)))).ifPresent(cap -> {
            cap.receiveInterCommMessage(message);
        });
    }

    @Override
    public List<ARSGrid> getARSGrids() {
        List<ARSGrid> grids = new ArrayList<>();
        this.ARS_GRIDS.forEach((g, x) -> grids.add(x));
        return grids;
    }

    @Override
    public void addARSGrid(ARSGrid grid) {
        this.ARS_GRIDS.put(grid.getPos(), grid);
    }

    @Override
    public void removeARSGrid(ARSPos pos) {
        this.ARS_GRIDS.remove(pos);
    }

    @Override
    public @Nullable ARSGrid getGridAt(ARSPos pos) {
        return this.ARS_GRIDS.get(pos);
    }

    /**
     * Recieves an Inter TARDIS Communications Message
     *
     * @param message The message to be received
     */
    public void receiveInterCommMessage(String message) {
        this.InterCommsMessages.add(message);
    }

    public static List<String> getTARDISes(MinecraftServer server) {
        return server.levelKeys().stream().map(ResourceKey::location).map(ResourceLocation::toString)
                .filter(dim -> dim.startsWith(TTSMod.MODID + "-tardis:")).collect(Collectors.toList());
    }

    public long getRevTime() {
        return revTime;
    }

    public void setRevTime(long revTime) {
        this.revTime = revTime;
    }

    public void setFlightSpeed(int speed) {
        this.Speed = speed;
    }

    public int getFlightSpeed() {
        return Math.max(this.Speed, 1);
    }

    public void setShouldRev(boolean shouldRev) {
        this.ShouldRev = shouldRev;
    }

    @Override
    public boolean attuneItem(ItemStack toAttune) {
        toAttune.getOrCreateTag().putString("tardis", level.dimension().location().toString());
        return IsAttuned(toAttune);
    }

    @Override
    public boolean IsAttuned(ItemStack stack) {
        return stack.getOrCreateTag().getString("tardis").equals(level.dimension().location().toString());
    }

    @Override
    public ItemStack toolSlot() {
        return this.ToolSlot;
    }

    @Override
    public void setToolSlot(ItemStack stack) {
        this.ToolSlot = stack;
    }
}