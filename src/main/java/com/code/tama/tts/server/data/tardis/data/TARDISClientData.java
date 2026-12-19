/* (C) TAMA Studios 2025 */
package com.code.tama.tts.server.data.tardis.data;

import com.code.tama.triggerapi.JavaInJSON.JavaJSONRenderer;
import com.code.tama.triggerapi.rendering.VortexRenderer;
import com.code.tama.triggerapi.universal.UniversalCommon;
import com.code.tama.tts.client.renderers.exteriors.AbstractJSONRenderer;
import com.code.tama.tts.core.misc.containers.ExteriorModelContainer;
import com.code.tama.tts.server.capabilities.caps.TARDISLevelCapability;
import com.code.tama.tts.server.data.tardis.DataUpdateValues;
import lombok.Getter;
import lombok.Setter;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

@Getter
@Setter
@OnlyIn(Dist.CLIENT)
public class TARDISClientData {
	private ExteriorModelContainer exterior;
	public final TARDISLevelCapability TARDIS;
	public AbstractJSONRenderer exteriorRenderer;
	public VortexRenderer vortex;

	public TARDISClientData(TARDISLevelCapability cap) {
		this.TARDIS = cap;
		cap.UpdateClient(DataUpdateValues.RENDERING);
	}

	public JavaJSONRenderer getExteriorBOTI() {
		return getExteriorRenderer().getJavaJSON().getPart("BOTI");
	}

	public JavaJSONRenderer getExteriorPartialBOTI() {
		return getExteriorRenderer().getJavaJSON().getPart("PartialBOTI");
	}

	public AbstractJSONRenderer getExteriorRenderer() {
		if (this.exteriorRenderer == null || !this.exterior.equals(TARDIS.GetData().getExteriorModel())) {
			TARDIS.UpdateClient(DataUpdateValues.RENDERING);
			this.exterior = TARDIS.GetData().getExteriorModel();
			return this.exteriorRenderer = new AbstractJSONRenderer(TARDIS.GetData().getExteriorModel().getModel());
		}
		return this.exteriorRenderer;
	}

	public JavaJSONRenderer getInteriorBOTI() {
		return getExteriorRenderer().getJavaJSON().getPart("InteriorBOTI");
	}

	public JavaJSONRenderer getBaseRoot() {
		return getExteriorRenderer().getJavaJSON().getPart("baseRoot");
	}

	public JavaJSONRenderer getInteriorDoors() {
		return getExteriorRenderer().getJavaJSON().getPart("InteriorDoors");
	}

	public JavaJSONRenderer getLeftDoor() {
		return getExteriorRenderer().getJavaJSON().getPart("LeftDoor");
	}

	public JavaJSONRenderer getRightDoor() {
		return getExteriorRenderer().getJavaJSON().getPart("RightDoor");
	}

	public JavaJSONRenderer getDoors() {
		return getExteriorRenderer().getJavaJSON().getPart("Doors");
	}

	public JavaJSONRenderer getInteriorDoorFrame() {
		return getExteriorRenderer().getJavaJSON().getPart("InteriorDoorFrame");
	}

	public VortexRenderer getVortex() {
		if (vortex == null
				|| vortex.textureLayers.get(VortexRenderer.LayerType.BASE).equals(new ResourceLocation("minecraft", ""))
				|| vortex.textureLayers.get(VortexRenderer.LayerType.BASE) != TARDIS.GetData().getVortex()) {
			TARDIS.UpdateClient(DataUpdateValues.RENDERING);
			return this.vortex = new VortexRenderer(
					UniversalCommon.modRL("textures/rift/infiniteabyssofnothingness.png"));
		}
		return vortex;
	}

	public void setupInteriorDoorPose() {
		this.getExteriorRenderer().getJavaJSON()
				.getPart("IntRightDoor").yRot = (float) (TARDIS.GetData().getInteriorDoorData().getDoorsOpen() == 2
						? Math.toRadians(90)
						: Math.toRadians(0));
		this.getExteriorRenderer().getJavaJSON()
				.getPart("IntLeftDoor").yRot = (float) (TARDIS.GetData().getInteriorDoorData().getDoorsOpen() >= 1
						? -Math.toRadians(90)
						: Math.toRadians(0));
	}
}
