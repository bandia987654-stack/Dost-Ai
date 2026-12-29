DOST AI FULL EDITION - Android source starter

Target phone: Oppo A83, Android 7.1, 3 GB RAM.
Minimum Android: 7.0 (API 24).

Included:
- Character Studio with default characters: Girlfriend, Best Friend, Bhai,
  Teacher, Sister, Advisor.
- Create custom characters with a custom personality description.
- Rename/edit/delete character.
- Each character's chat history is saved separately in local app storage.
- Basic offline responses, voice input integration, text-to-speech integration.
- No account or internet needed for the basic offline chat.

Important limitations:
1. This is a starter implementation, not a full generative AI model.
   The offline response engine is small and rule-based.
2. Online AI is NOT connected yet. It needs a chosen AI provider/backend and
   a securely managed API key. Do not put a private API key in a public APK.
3. Image generation is NOT implemented yet. It requires an online image service
   or a compatible external local model. The Oppo A83 is not suitable for
   modern high-quality on-device image generation.
4. SpeechRecognizer and Urdu TTS depend on Android speech/voice services.
   Offline speech recognition may not be available unless the Urdu language
   pack is installed. Some services need internet.
5. This project source has not been compiled or tested on the user's handset.

Build notes:
- Open this project in Android Studio with JDK 11 and Android Gradle Plugin 7.4.2.
- Compile SDK 33 is required for this project configuration.
- The generated APK should be tested on Android 7.1 before distribution.
- Runtime microphone permission is handled for Android 6+.
