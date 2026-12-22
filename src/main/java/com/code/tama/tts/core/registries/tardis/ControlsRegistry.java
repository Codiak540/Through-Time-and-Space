/* (C) TAMA Studios 2025 */
package com.code.tama.tts.core.registries.tardis;

import com.code.tama.triggerapi.data.DatapackRegistry;
import com.code.tama.triggerapi.gui.AstralMapScreen;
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
					tardis -> tardis.GetData().getControlData().setVortexAnchor(true),
					tardis -> tardis.GetData().getControlData().setVortexAnchor(false)));

	public static final RegistryObject<SimplestControl> ASTRAL_MAP = CONTROLS.register("astral_map",
			() -> new SimplestControl("astral_map", tardis -> {
				if (tardis.GetLevel().isClientSide)
					Minecraft.getInstance().setScreen(new AstralMapScreen(tardis.GetCurrentLevel(), null,
							tardis.GetNavigationalData().GetDestinationSpacetimeCoord()));
			}, tardis -> {
				if (tardis.GetLevel().isClientSide)
					Minecraft.getInstance().setScreen(new AstralMapScreen(tardis.GetCurrentLevel(), null,
							tardis.GetNavigationalData().GetDestinationSpacetimeCoord()));
			}));

	public static final RegistryObject<SimplestControl> HUM_CONTROL = CONTROLS.register("interior_hum",
			() -> new SimplestControl("interior_hum", (tardis) -> {
				InteriorHumDPLoader loader = (InteriorHumDPLoader) DatapackRegistry.getLoader(InteriorHumDPLoader.ID);
				assert loader != null;
				List<InteriorHumDPLoader.InteriorHum> list = loader.list.getList();
				int hum = tardis.GetInteriorData().getHum();
				tardis.GetInteriorData().setHum(hum >= list.size() - 1 ? 0 : hum + 1);
			}, (tardis) -> {
				InteriorHumDPLoader loader = (InteriorHumDPLoader) DatapackRegistry.getLoader(InteriorHumDPLoader.ID);
				assert loader != null;
				List<InteriorHumDPLoader.InteriorHum> list = loader.list.getList();
				int hum = tardis.GetInteriorData().getHum();
				tardis.GetInteriorData().setHum(hum > 0 ? hum - 1 : list.size());
			}));

	public static final RegistryObject<SimplestControl> ENGINE_BRAKE = CONTROLS.register("engine_brake",
			() -> new SimplestControl("engine_break", tardis -> tardis.GetData().getControlData().setEngineBrake(true),
					tardis -> tardis.GetData().getControlData().setEngineBrake(false)));

	public static final RegistryObject<SimplestControl> TIMEY_WIMEY = CONTROLS.register("timey_wimey",
			() -> new SimplestControl("timey_wimey", tardis -> {
				int timezone = tardis.GetNavigationalData().GetDestinationSpacetimeCoord().getTimeZone();
				tardis.GetNavigationalData().GetDestinationSpacetimeCoord()
						.setTimeZone(timezone + 1 > 2 ? 0 : timezone + 1);
			}, tardis -> {
				int timezone = tardis.GetNavigationalData().GetDestinationSpacetimeCoord().getTimeZone();
				tardis.GetNavigationalData().GetDestinationSpacetimeCoord()
						.setTimeZone(timezone - 1 < 0 ? 2 : timezone - 1);
			}));

	public static final RegistryObject<SimplestControl> MAVITY = CONTROLS.register("mavity", () -> new SimplestControl(
			"mavity",
			tardis -> tardis.GetInteriorData().setGravityLevel(tardis.GetInteriorData().getGravityLevel() + 0.01f),
			tardis -> tardis.GetInteriorData().setGravityLevel(tardis.GetInteriorData().getGravityLevel() - 0.01f)));

	public static final RegistryObject<SimplestControl> SIMPLE_MODE = CONTROLS.register("simple_mode",
			() -> new SimplestControl("simple_mode", tardis -> tardis.GetData().getControlData().setSimpleMode(true),
					tardis -> tardis.GetData().getControlData().setSimpleMode(false)));

	public static final RegistryObject<SimplestControl> ENERGY_MODE = CONTROLS.register("energy_mode",
			() -> new SimplestControl("energy_mode", tardis -> {
				tardis.getEnergy().mode = switch (tardis.getEnergy().mode) {
					case FORGE -> EnergyMode.ARTRON;
					case ARTRON -> EnergyMode.POTENTIAL;
					case POTENTIAL -> tardis.GetData().getSubSystemsData().DynamorphicController.isActivated()
							? EnergyMode.AUTO
							: EnergyMode.FORGE;
					case AUTO -> EnergyMode.FORGE;
				};
			}));

	public static final RegistryObject<SimplestControl> BRAKES = CONTROLS.register("brakes",
			() -> new SimplestControl("brakes", tardis -> tardis.GetData().getControlData().setHandbrake(true),
					tardis -> tardis.GetData().getControlData().setHandbrake(false)));

	public static final RegistryObject<SimplestControl> FORCEFIELD = CONTROLS.register("brakes",
			() -> new SimplestControl("forcefield",
					tardis -> tardis.GetData().getProtocolsData().setForceFieldEnabled(true),
					tardis -> tardis.GetData().getProtocolsData().setForceFieldEnabled(false)));

	public static final RegistryObject<SimplestControl> REFUEL = CONTROLS.register("refuel",
			() -> new SimplestControl("refuel", tardis -> {
				if (!tardis.GetData().getSubSystemsData().DynamorphicGeneratorStacks.isEmpty()
						&& tardis.GetData().getSubSystemsData().DynamorphicController.isActivated())
					tardis.GetData().setRefueling(true);
			}, tardis -> tardis.GetData().setRefueling(false)));

	public static final RegistryObject<SimplestControl> STABILIZERS = CONTROLS.register("stabilizers",
			() -> new SimplestControl("stabilizers", tardis -> tardis.GetData().getControlData().setStabilizers(true),
					tardis -> tardis.GetData().getControlData().setStabilizers(true)));

	public static final RegistryObject<FastReturnControl> FAST_RETURN = CONTROLS.register("fast_return",
			FastReturnControl::new);

	public static final RegistryObject<DimensionControl> DIMENSION_CYCLE = CONTROLS.register("dimension_cycle",
			DimensionControl::new);

	public static final RegistryObject<HelmicRegulatorControl> HELMIC_REGULATOR = CONTROLS.register("helmic_regulator",
			HelmicRegulatorControl::new);

	public static final RegistryObject<CoordinateLockControl> COORDINATE_LOCK = CONTROLS.register("coordinate_lock",
			CoordinateLockControl::new);

	public static final RegistryObject<CoordinateLockControl> APC_STATE = CONTROLS.register("apc_state",
			CoordinateLockControl::new);

	public static final RegistryObject<ArtronPacketOutput> ARTRON_PACKET_OUTPUT = CONTROLS
			.register("artron_packet_output", ArtronPacketOutput::new);

	public static final RegistryObject<ToolSlotControl> TOOL_PORT = CONTROLS.register("tool_port",
			ToolSlotControl::new);

	public static final RegistryObject<TerminationProtocolControl> TERMINATION_PROTOCOL = CONTROLS
			.register("termination_protocol", TerminationProtocolControl::new);

	public static final RegistryObject<SimplestControl> WIBBLY_LEVER = CONTROLS.register("termination_protocol",
			() -> new SimplestControl("wibbly_lever", (t) -> {
			}, (t) -> {
			}));

	public static final RegistryObject<SimplestControl> WOBBLY_KNOB = CONTROLS.register("wobbly_knob",
			() -> new SimplestControl("wobbly_knob", (t) -> {
			}, (t) -> {
			}));

	public static final RegistryObject<SimplestControl> ZIGZAG_PLOTTER = CONTROLS.register("zigzag_plotter",
			() -> new SimplestControl("zigzag_plotter", (t) -> {
			}, (t) -> {
			}));

	public static final RegistryObject<SimplestControl> FLIPPY_SWITCH = CONTROLS.register("flippy_switch",
			() -> new SimplestControl("flippy_switch", (t) -> {
			}, (t) -> {
			}));

	public static final RegistryObject<SimplestControl> JINGLY_TOGGLE = CONTROLS.register("jingly_toggle",
			() -> new SimplestControl("jingly_toggle", (t) -> {
			}, (t) -> {
			}));

	public static final RegistryObject<SimplestControl> CLICK_LEVER = CONTROLS.register("click_lever",
			() -> new SimplestControl("click_lever", (t) -> {
			}, (t) -> {
			}));

	public static final RegistryObject<SimplestControl> FLIBBER_VALVE = CONTROLS.register("flibber_valve",
			() -> new SimplestControl("flibber_valve", (t) -> {
			}, (t) -> {
			}));

	public static final RegistryObject<SimplestControl> TEMPORAL_WOBBULATOR = CONTROLS.register("temporal_wobbulator",
			() -> new SimplestControl("temporal_wobbulator", (t) -> {
			}, (t) -> {
			}));

	public static final RegistryObject<SimplestControl> OTHER_SWITCH = CONTROLS.register("other_switch",
			() -> new SimplestControl("other_switch", (t) -> {
			}, (t) -> {
			}));

	public static final RegistryObject<SimplestControl> LEFT_THINGY = CONTROLS.register("left_thingy",
			() -> new SimplestControl("left_thingy", (t) -> {
			}, (t) -> {
			}));

	public static final RegistryObject<SimplestControl> RIGHT_THINGY = CONTROLS.register("right_thingy",
			() -> new SimplestControl("right_thingy", (t) -> {
			}, (t) -> {
			}));

	public static final RegistryObject<SimplestControl> UNIMPORTANT_LEVER = CONTROLS.register("unimportant_lever",
			() -> new SimplestControl("unimportant_lever", (t) -> {
			}, (t) -> {
			}));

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