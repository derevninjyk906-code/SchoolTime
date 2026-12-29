# SchoolTime Offline AI — MVP integration plan

## Scope
The first offline AI milestone is an optional module. The timetable remains fully usable without it.

## Android ABI targets
- `arm64-v8a`: primary target for current Android phones.
- `x86_64`: target for desktop Android emulators.
- 32-bit ARM and x86 are not included in the first MVP.

## Model
Use a small Qwen Instruct GGUF model (start with a 0.5B-class quantized build). The model is a separately imported file, not bundled in the base APK. This avoids making the timetable APK enormous and lets users choose a model that fits their storage and device memory.

## Runtime
Use llama.cpp through the Android NDK/JNI bridge. Build the native runtime separately for each ABI and package the matching shared library in the APK. Do not silently download model files or send timetable text to a server.

## User flow
1. Open AI Assistant.
2. Select a local GGUF model using Android's Storage Access Framework.
3. Enter timetable text.
4. Run local inference.
5. Parse the response as JSON.
6. Validate it with the existing schedule validator.
7. Show a preview and require confirmation before importing.

## Safety and reliability requirements
- No network request is made by the inference path.
- Keep model selection and inference optional.
- Never overwrite a working timetable without confirmation.
- Reject malformed JSON and invalid times.
- Show an explicit error if the selected model is missing, incompatible, or too large for available memory.
- Do not describe a model picker or demo screen as functioning AI. Real inference is only complete once JNI inference is connected and tested on both target ABIs.

## Build checklist
- [ ] Add llama.cpp as a pinned submodule or reproducible source dependency.
- [ ] Configure CMake/NDK and build `libllama.so` for `arm64-v8a` and `x86_64`.
- [ ] Add JNI wrapper for model load, prompt evaluation, cancellation, and release.
- [ ] Add local GGUF picker and persist URI permission.
- [ ] Add background inference with progress and cancellation.
- [ ] Add strict JSON extraction and schema validation.
- [ ] Verify offline operation with network disabled.
- [ ] Test on a physical ARM64 phone and x86_64 emulator.

## Compatibility note
The app's current minSdk is 24. Keep that unchanged unless a concrete dependency requires otherwise. Build and test the native runtime against the project's supported Android API range rather than raising minSdk just to match a sample app.
