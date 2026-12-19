/* (C) TAMA Studios 2025 */
package com.code.tama.tts.core.config;

import lombok.Getter;

@Getter
public enum InteractionPreference {
	TR("intuitive", "Right click enables and Left click disables"),
	NTM("classic", "Right click and Left click toggle");

	InteractionPreference(String name, String altText) {
		this.name = name;
		this.altText = altText;
	}

	public final String name;
	public final String altText;
}
