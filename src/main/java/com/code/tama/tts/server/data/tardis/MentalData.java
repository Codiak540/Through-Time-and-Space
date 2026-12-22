/* (C) TAMA Studios 2025 */
package com.code.tama.tts.server.data.tardis;

import com.code.tama.tts.server.data.json.loaders.MoodDPLoader;
import com.code.tama.tts.server.data.json.loaders.PersonalityDPLoader;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@NoArgsConstructor
@Getter
@Setter
public class MentalData {
	public static Codec<MentalData> CODEC = RecordCodecBuilder.create(instance -> instance
			.group(Codec.STRING.fieldOf("mood").forGetter(m -> m.Mood.id()),
					Codec.STRING.fieldOf("personality").forGetter(m -> m.Personality.id()))
			.apply(instance, MentalData::new));

	MoodDPLoader.TARDISMood Mood;
	PersonalityDPLoader.TARDISPersonality Personality;

	public MentalData(String mood, String personality) {
		this.Mood = MoodDPLoader.getMood(mood);
		this.Personality = PersonalityDPLoader.getPersonality(personality);
	}
}
