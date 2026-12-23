/* (C) TAMA Studios 2025 */
package com.code.tama.tts.core.registries.tardis;

import com.code.tama.triggerapi.data.DatapackRegistry;
import com.code.tama.triggerapi.gui.AstralMapScreen;
import com.code.tama.tts.core.config.InteractionPreference;
import com.code.tama.tts.server.capabilities.interfaces.ITARDISLevel;
import com.code.tama.tts.server.data.json.loaders.InteriorHumDPLoader;
import com.code.tama.tts.server.data.tardis.EnergyMode;
import com.code.tama.tts.server.tardis.controls.*;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryBuilder;
import net.minecraftforge.registries.RegistryObject;

import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Predicate;

import static com.code.tama.tts.TTSMod.MODID;

@SuppressWarnings("unused")
public class ControlsRegistry {
    public static final ResourceKey<Registry<AbstractControl>> CONTROL_REGISTRY_KEY = ResourceKey
            .createRegistryKey(new ResourceLocation(MODID, "control"));

    public static final DeferredRegister<AbstractControl> CONTROLS = DeferredRegister.create(CONTROL_REGISTRY_KEY,
            MODID);

    public static final RegistryObject<EmptyControl> EMPTY = CONTROLS.register("empty", EmptyControl::new);
    public static final RegistryObject<EnvironmentScannerControl> ENVIRONMENT_SCANNER = CONTROLS
            .register("environment_scanner", EnvironmentScannerControl::new);
    public static final RegistryObject<FacingControl> FACING_CONTROL = CONTROLS.register("facing_control",
            FacingControl::new);

    public static final RegistryObject<IncrementControl> INCREMENT_CONTROL = CONTROLS.register("increment_control",
            IncrementControl::new);

    public static final RegistryObject<PowerControl> POWER_CONTROL = CONTROLS.register("power_control",
            PowerControl::new);

    public static final RegistryObject<SpatialFlightControl> SPATIAL_FLIGHT = CONTROLS.register("spatial_flight",
            SpatialFlightControl::new);

    public static final RegistryObject<ThrottleControl> THROTTLE = CONTROLS.register("throttle", ThrottleControl::new);

    public static final RegistryObject<VariantControl> VARIANT_CONTROL = CONTROLS.register("variant_control",
            VariantControl::new);

    public static final RegistryObject<XControl> X_CONTROL = CONTROLS.register("x_control", XControl::new);

    public static final RegistryObject<YControl> Y_CONTROL = CONTROLS.register("y_control", YControl::new);

    public static final RegistryObject<ZControl> Z_CONTROL = CONTROLS.register("z_control", ZControl::new);

    public static final RegistryObject<SimplestControl> VORTEX_ANCHOR_CONTROL = CONTROLS.register("vortex_anchor",
            () -> new SimplestControl("vortex_anchor",
                    (tardis, interactionPreference) -> {
				    if (interactionPreference == InteractionPreference.NTM.ordinal())
                        tardis.GetData().getControlData().setVortexAnchor(!tardis.GetData().getControlData().isVortexAnchor());
                    else
                        tardis.GetData().getControlData().setVortexAnchor(true);
                    },
                    (tardis, interactionPreference) -> {
                        if (interactionPreference == InteractionPreference.NTM.ordinal())
                            tardis.GetData().getControlData().setVortexAnchor(!tardis.GetData().getControlData().isVortexAnchor());
                        else
                            tardis.GetData().getControlData().setVortexAnchor(false);
            }));

    // Paste into your registry class, replacing the old registrations.
// Needs: InteractionPreference, java.util.function.BiConsumer, java.util.function.Predicate
// Lambda order in SimplestControl: right click first, then left click.

    /** NTM: either click toggles. Otherwise: right click = on, left click = off. */
    private static RegistryObject<SimplestControl> toggle(String name, Predicate<ITARDISLevel> isOn,
                                                          BiConsumer<ITARDISLevel, Boolean> set) {
        return CONTROLS.register(name, () -> new SimplestControl(name,
                (tardis, pref) -> set.accept(tardis,
                        pref != InteractionPreference.NTM.ordinal() || !isOn.test(tardis)),
                (tardis, pref) -> set.accept(tardis,
                        pref == InteractionPreference.NTM.ordinal() && !isOn.test(tardis))));
    }

    public static final RegistryObject<SimplestControl> ASTRAL_MAP = CONTROLS.register("astral_map",
            () -> new SimplestControl("astral_map", (tardis, pref) -> {
                if (tardis.GetLevel().isClientSide)
                    Minecraft.getInstance().setScreen(new AstralMapScreen(tardis.GetCurrentLevel(), null,
                            tardis.GetNavigationalData().GetDestinationSpacetimeCoord()));
            }));

    public static final RegistryObject<SimplestControl> HUM_CONTROL = CONTROLS.register("interior_hum",
            () -> new SimplestControl("interior_hum", (tardis, pref) -> {
                InteriorHumDPLoader loader = (InteriorHumDPLoader) DatapackRegistry.getLoader(InteriorHumDPLoader.ID);
                assert loader != null;
                List<InteriorHumDPLoader.InteriorHum> list = loader.list.getList();
                int hum = tardis.GetInteriorData().getHum();
                tardis.GetInteriorData().setHum(hum >= list.size() - 1 ? 0 : hum + 1);
            }, (tardis, pref) -> {
                InteriorHumDPLoader loader = (InteriorHumDPLoader) DatapackRegistry.getLoader(InteriorHumDPLoader.ID);
                assert loader != null;
                List<InteriorHumDPLoader.InteriorHum> list = loader.list.getList();
                int hum = tardis.GetInteriorData().getHum();
                tardis.GetInteriorData().setHum(hum > 0 ? hum - 1 : list.size() - 1);
            }));

    public static final RegistryObject<SimplestControl> ENGINE_BRAKE = toggle("engine_brake",
            t -> t.GetData().getControlData().isEngineBrake(),
            (t, on) -> t.GetData().getControlData().setEngineBrake(on));

    public static final RegistryObject<SimplestControl> TIMEY_WIMEY = CONTROLS.register("timey_wimey",
            () -> new SimplestControl("timey_wimey", (tardis, pref) -> {
                int timezone = tardis.GetNavigationalData().GetDestinationSpacetimeCoord().getTimeZone();
                tardis.GetNavigationalData().GetDestinationSpacetimeCoord()
                        .setTimeZone(timezone + 1 > 2 ? 0 : timezone + 1);
            }, (tardis, pref) -> {
                int timezone = tardis.GetNavigationalData().GetDestinationSpacetimeCoord().getTimeZone();
                tardis.GetNavigationalData().GetDestinationSpacetimeCoord()
                        .setTimeZone(timezone - 1 < 0 ? 2 : timezone - 1);
            }));

    public static final RegistryObject<SimplestControl> MAVITY = CONTROLS.register("mavity",
            () -> new SimplestControl("mavity",
                    (tardis, pref) -> tardis.GetInteriorData()
                            .setGravityLevel(tardis.GetInteriorData().getGravityLevel() + 0.01f),
                    (tardis, pref) -> tardis.GetInteriorData()
                            .setGravityLevel(tardis.GetInteriorData().getGravityLevel() - 0.01f)));

    public static final RegistryObject<SimplestControl> SIMPLE_MODE = toggle("simple_mode",
            t -> t.GetData().getControlData().isSimpleMode(),
            (t, on) -> t.GetData().getControlData().setSimpleMode(on));

    public static final RegistryObject<SimplestControl> ENERGY_MODE = CONTROLS.register("energy_mode",
            () -> new SimplestControl("energy_mode", (tardis, pref) -> {
                tardis.getEnergy().mode = switch (tardis.getEnergy().mode) {
                    case FORGE -> EnergyMode.ARTRON;
                    case ARTRON -> EnergyMode.POTENTIAL;
                    case POTENTIAL -> tardis.GetData().getSubSystemsData().DynamorphicController.isActivated()
                            ? EnergyMode.AUTO
                            : EnergyMode.FORGE;
                    case AUTO -> EnergyMode.FORGE;
                };
            }));

    public static final RegistryObject<SimplestControl> BRAKES = toggle("brakes",
            t -> t.GetData().getControlData().isHandbrake(),
            (t, on) -> t.GetData().getControlData().setHandbrake(on));

    public static final RegistryObject<SimplestControl> FORCEFIELD = toggle("forcefield",
            t -> t.GetData().getProtocolsData().isForceFieldEnabled(),
            (t, on) -> t.GetData().getProtocolsData().setForceFieldEnabled(on));

    public static final RegistryObject<SimplestControl> REFUEL = toggle("refuel",
            t -> t.GetData().isRefueling(),
            (t, on) -> {
                // Turning off is always allowed; turning on needs a working generator
                if (!on || (!t.GetData().getSubSystemsData().DynamorphicGeneratorStacks.isEmpty()
                        && t.GetData().getSubSystemsData().DynamorphicController.isActivated()))
                    t.GetData().setRefueling(on);
            });

    public static final RegistryObject<SimplestControl> STABILIZERS = toggle("stabilizers",
            t -> t.GetData().getControlData().isStabilizers(),
            (t, on) -> t.GetData().getControlData().setStabilizers(on));

    public static final RegistryObject<FastReturnControl> FAST_RETURN = CONTROLS.register("fast_return",
            FastReturnControl::new);

    public static final RegistryObject<DimensionControl> DIMENSION_CYCLE = CONTROLS.register("dimension_cycle",
            DimensionControl::new);

    public static final RegistryObject<HelmicRegulatorControl> HELMIC_REGULATOR = CONTROLS.register("helmic_regulator",
            HelmicRegulatorControl::new);

    public static final RegistryObject<CoordinateLockControl> COORDINATE_LOCK = CONTROLS.register("coordinate_lock",
            CoordinateLockControl::new);

    public static final RegistryObject<APCControl> APC_STATE = CONTROLS.register("apc_state",
            APCControl::new);

    public static final RegistryObject<ArtronPacketOutput> ARTRON_PACKET_OUTPUT = CONTROLS
            .register("artron_packet_output", ArtronPacketOutput::new);

    public static final RegistryObject<ToolSlotControl> TOOL_PORT = CONTROLS.register("tool_port",
            ToolSlotControl::new);

    public static final RegistryObject<TerminationProtocolControl> TERMINATION_PROTOCOL = CONTROLS
            .register("termination_protocol", TerminationProtocolControl::new);

    public static final RegistryObject<SimplestControl> WIBBLY_LEVER = toggle("wibbly_lever", t -> t.GetData().getControlData().Dummies[0], (t, on) -> t.GetData().getControlData().Dummies[0] = on);
    public static final RegistryObject<SimplestControl> WOBBLY_KNOB = toggle("wobbly_knob", t -> t.GetData().getControlData().Dummies[1], (t, on) -> t.GetData().getControlData().Dummies[1] = on);
    public static final RegistryObject<SimplestControl> ZIGZAG_PLOTTER = toggle("zigzag_plotter", t -> t.GetData().getControlData().Dummies[2], (t, on) -> t.GetData().getControlData().Dummies[2] = on);
    public static final RegistryObject<SimplestControl> FLIPPY_SWITCH = toggle("flippy_switch", t -> t.GetData().getControlData().Dummies[3], (t, on) -> t.GetData().getControlData().Dummies[3] = on);
    public static final RegistryObject<SimplestControl> JINGLY_TOGGLE = toggle("jingly_toggle", t -> t.GetData().getControlData().Dummies[4], (t, on) -> t.GetData().getControlData().Dummies[4] = on);
    public static final RegistryObject<SimplestControl> CLICK_LEVER = toggle("click_lever", t -> t.GetData().getControlData().Dummies[5], (t, on) -> t.GetData().getControlData().Dummies[5] = on);
    public static final RegistryObject<SimplestControl> FLIBBER_VALVE = toggle("flibber_valve", t -> t.GetData().getControlData().Dummies[6], (t, on) -> t.GetData().getControlData().Dummies[6] = on);
    public static final RegistryObject<SimplestControl> TEMPORAL_WOBBULATOR = toggle("temporal_wobbulator", t -> t.GetData().getControlData().Dummies[7], (t, on) -> t.GetData().getControlData().Dummies[7] = on);
    public static final RegistryObject<SimplestControl> OTHER_SWITCH = toggle("other_switch", t -> t.GetData().getControlData().Dummies[8], (t, on) -> t.GetData().getControlData().Dummies[8] = on);
    public static final RegistryObject<SimplestControl> LEFT_THINGY = toggle("left_thingy", t -> t.GetData().getControlData().Dummies[9], (t, on) -> t.GetData().getControlData().Dummies[9] = on);
    public static final RegistryObject<SimplestControl> RIGHT_THINGY = toggle("right_thingy", t -> t.GetData().getControlData().Dummies[10], (t, on) -> t.GetData().getControlData().Dummies[10] = on);
    public static final RegistryObject<SimplestControl> UNIMPORTANT_LEVER = toggle("unimportant_lever", t -> t.GetData().getControlData().Dummies[11], (t, on) -> t.GetData().getControlData().Dummies[11] = on);

    @SuppressWarnings("unchecked")
    public static AbstractControl Cycle(AbstractControl control) {
        // for (int i = 0; i < CONTROLS.getEntries().size(); i++) {
        // if (control.equals(((RegistryObject<AbstractControl>)
        // CONTROLS.getEntries().toArray()[i]).get())) {
        // if (i >= CONTROLS.getEntries().size() - 1)
        // return ((RegistryObject<AbstractControl>)
        // CONTROLS.getEntries().toArray()[0]).get();
        // else
        // return ((RegistryObject<AbstractControl>)
        // CONTROLS.getEntries().toArray()[++i]).get();
        // }
        // }

        int ordinal = (getOrdinal(control) + 1);
        if (ordinal >= CONTROLS.getEntries().size())
            return ((RegistryObject<AbstractControl>) CONTROLS.getEntries().toArray()[0]).get();
        else {
            return ((RegistryObject<AbstractControl>) CONTROLS.getEntries().toArray()[ordinal]).get();
        }
    }

    @SuppressWarnings("unchecked")
    public static AbstractControl CycleBackwards(AbstractControl control) {
        int ordinal = (getOrdinal(control) - 1);
        if (ordinal <= 0)
            return ((RegistryObject<AbstractControl>) CONTROLS.getEntries().toArray()[CONTROLS.getEntries().size() - 1])
                    .get();
        else {
            return ((RegistryObject<AbstractControl>) CONTROLS.getEntries().toArray()[ordinal]).get();
        }
    }

    @SuppressWarnings("unchecked")
    public static RegistryObject<AbstractControl> getFromOrdinal(int control) {
        return ((RegistryObject<AbstractControl>) CONTROLS.getEntries().toArray()[control]);
    }

    @SuppressWarnings("unchecked")
    public static int getOrdinal(AbstractControl control) {
        for (int i = 0; i < CONTROLS.getEntries().size(); i++) {
            if (control.equals(((RegistryObject<AbstractControl>) CONTROLS.getEntries().toArray()[i]).get()))
                return i;
        }

        return 0;
    }

    public static void register(IEventBus modEventBus) {
        CONTROLS.makeRegistry(() -> new RegistryBuilder<AbstractControl>().hasTags().disableSaving().disableSync());
        CONTROLS.register(modEventBus);
    }
}