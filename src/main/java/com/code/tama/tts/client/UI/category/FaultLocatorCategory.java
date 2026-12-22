/* (C) TAMA Studios 2025 */
package com.code.tama.tts.client.UI.category;

import com.code.tama.triggerapi.universal.UniversalCommon;
import com.code.tama.tts.core.config.FlightType;
import com.code.tama.tts.core.config.TTSConfig;
import com.code.tama.tts.core.tileentities.monitors.AbstractMonitorTile;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.List;

import static com.code.tama.tts.server.capabilities.caps.TARDISLevelCapability.GetTARDISCapSupplier;

public class FaultLocatorCategory extends UICategory {
	public static final ResourceLocation CHECKMARK = UniversalCommon.modRL("textures/gui/checkbox.png");
	public FaultLocatorCategory() {
		super();
		this.overlay = UniversalCommon.modRL("textures/gui/overlay_large_title.png");
	}

	@Override
	public void Render(AbstractMonitorTile monitor, PoseStack poseStack, MultiBufferSource bufferSource,
			int combinedLight) {
		assert monitor.getLevel() != null;
		GetTARDISCapSupplier(monitor.getLevel()).ifPresent(cap -> {
			Font fontRenderer = Minecraft.getInstance().font;

			int white = 0xFFFFFF;

			RenderSystem.disableDepthTest();

			fontRenderer.drawInBatch(OS_VER.copy().setStyle(style(monitor)), -40, 5, white, false,
					poseStack.last().pose(), bufferSource, Font.DisplayMode.NORMAL, 0, combinedLight);

			poseStack.pushPose();
			poseStack.scale(0.65f, 0.65f, 0f);
			fontRenderer.drawInBatch(Component.literal("Fault Locator").withStyle(style(monitor)), -47.5f, 25, white,
					false, poseStack.last().pose(), bufferSource, Font.DisplayMode.NORMAL, 0, combinedLight);
			poseStack.popPose();

			poseStack.pushPose();
			poseStack.scale(0.7f, 0.7f, 0.7f);
			poseStack.translate(0, 14, 0);

			List<String> faults = new ArrayList<>();

			if (!cap.GetData().getSubSystemsData().DematerializationCircuit.isActivated())
				faults.add(getFault(Fault.DEMAT));
			if (!cap.GetData().getSubSystemsData().DynamorphicController.isActivated())
				faults.add(getFault(Fault.DYNAMO_CONTROLLER));
			if (!cap.GetData().getSubSystemsData().DynamorphicGeneratorStacks.isEmpty())
				faults.add(getFault(Fault.DYNAMO_CONTROLLER));
			if (!cap.GetData().getSubSystemsData().NetherReactorCoreSubsystem.isActivated())
				faults.add(getFault(Fault.NETHER_REACTOR_CORE));

			if (cap.getEnergy().getPower() <= 0)
				faults.add(getFault(Fault.POWER));

			int x = -50;
			int y = 25;
			for (String fault : faults) {
				if (x > 25) {
					x = -40;
					y += 15;
				}
				if (y > 55)
					y = 25;

				RenderText(monitor, fault, poseStack, bufferSource, x, y);
				x += 25;
			}

			poseStack.popPose();

		});
	}

	public static String getFault(IFault fault) {
		if (TTSConfig.ClientConfig.FLIGHT_TYPE.get() == FlightType.NIGHTMARE
				|| TTSConfig.ClientConfig.FLIGHT_TYPE.get() == FlightType.ADVANCED)
			return fault.AdvancedName();
		return fault.NormalName();
	}

	public enum Fault implements IFault {
		DEMAT("S.DM", "0x40", "Dematerialization Circuit"), DYNAMO_CONTROLLER("S.DC", "0x41",
				"Dynamorphic Controller"), DYNAMO_STACK("S.DG", "0x42",
						"Dynamorphic Generator Stack"), NETHER_REACTOR_CORE("S.NR", "0x43",
								"Nether Reactor Core"), POWER("E.PW", "0x32", "Power");
		Fault(String normName, String advName, String simpleName) {
			this.normName = normName;
			this.advName = advName;
			this.simpleName = simpleName;
		}
		private final String normName, advName, simpleName;

		@Override
		public String AdvancedName() {
			return advName;
		}

		@Override
		public String NormalName() {
			return normName;
		}

		@Override
		public String SimpleName() {
			return simpleName;
		}
	}

	public interface IFault { // Use an interface so other mods can implement their own faults
		String AdvancedName();
		String NormalName();
		String SimpleName();
	}
}
