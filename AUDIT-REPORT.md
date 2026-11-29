# Minecraft X Spotify — static compatibility audit

## Target environment

- Minecraft Java 26.1.2
- Fabric Loader 0.20.1
- Fabric API 0.155.2+26.1.2
- Mod Menu 18.0.0
- Cloth Config 26.1.154
- Runtime Java 25

## Defects found and corrected in the prior JAR

1. `MCJukeboxClient` had an incorrect Fabric tick-event field descriptor in earlier builds. The current class links to `ClientTickEvents.END_CLIENT_TICK` as `net.fabricmc.fabric.api.event.Event` and registers the `ClientTickEvents.EndTick` callback.
2. Mixin annotation retention was incorrect in an earlier build. The current accessor classes store `@Mixin` in `RuntimeInvisibleAnnotations` and `@Accessor` in `RuntimeVisibleAnnotations`.
3. `Component.literal(String)` was emitted as a class `Methodref`; Minecraft 26.1.2 declares `Component` as an interface. The current screen uses `InterfaceMethodref`.
4. `Screen.addRenderableWidget` was emitted with `Button` as its descriptor. The current screen calls the erased generic method using `GuiEventListener` as the argument and return type.
5. `BuiltInRegistries.SOUND_EVENT` was emitted with a fabricated nested registry type. The current `TrackLibrary` uses the `net.minecraft.core.Registry` field descriptor and invokes `Registry.getValue` as an interface method.

## Additional static checks performed

- Audited the client entrypoint, Mod Menu config factory, playback controller, selected sound instance, track model/library, screen and Mixin accessors.
- Cross-checked the sound manager methods, channel handle pause/resume operations, channel map field, weighted sound list accessor, sound-entry type checks, screen render/input APIs, and button construction/method descriptors against the 26.1.2 API documentation.
- Checked that the packaged archive opens, all entries pass ZIP integrity validation, metadata declares version 1.1.6, and the two rebuilt classes carry Java 21 class-file format (which is loadable on the requested Java 25 runtime).

## Important validation limitation

This environment does not have JDK 25, Gradle, or the resolved Minecraft/Fabric/Mod Menu libraries, so a genuine Fabric Loom build and an in-game SKLauncher test could not be run here. The two corrected classes were compiled against signature stubs that model the checked 26.1.2 method/field descriptors, then inspected with `javap`. The archive is a statically audited experimental package, **not a runtime-certified release**. A final confirmation still requires launching this exact JAR in the target client.
