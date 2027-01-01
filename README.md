# Kintsugi

[![Kintsugi Engine](./media/banner.png)](https://kintsugi-engine.com)

**Website: [kintsugi-engine.com](https://kintsugi-engine.com)** (intro, docs, API reference, ...)

Source-available, free for non-commercial use under the [Kintsugi Engine Community License](./LICENSE).

> **Experimental** — expect breaking changes before 1.0.

[Kintsugi](https://kintsugi-engine.com) is a cross-platform 2D vector game engine powered by Conformal Geometric Algebra (CGA), built with Kotlin Multiplatform (KMP/CMP).
Scenes are authored in code or SVG, carried by a renderer-neutral scene graph, and either rendered through Compose Canvas on desktop (JVM), web (WASM) and mobile (Android, iOS), or serialized back to SVG.

```
┌─────────────┐                                     ┌────────────────┐
│ Kotlin code │───┐                             ┌──>│ Compose Canvas │
└─────────────┘   │     ┌─────────────────┐     │   └────────────────┘
                  ├────>│ Kintsugi Engine │─────┤
┌─────────────┐   │     └─────────────────┘     │   ┌────────────────┐
│  SVG files  │───┘                             └──>│   SVG files    │
└─────────────┘                                     └────────────────┘
```

## Modules

| Folder | Gradle ID | Description |
|--------|-----------|-------------|
| [`01-cga`](./01-cga) | `:cga` | 2D CGA engine — primitives, operators, transforms |
| [`02-scene-graph`](./02-scene-graph) | `:scene-graph` | Renderer-neutral scene graph |
| [`11-compose`](./11-compose) | `:compose` | Compose Canvas renderer |
| [`12-svg`](./12-svg) | `:svg` | SVG ↔ scene-graph codec |
| [`21-game-engine`](./21-game-engine) | `:game-engine` | Game engine — loop, input, assets |
| [`31-audio`](./31-audio) | `:audio` | Sound output — PCM clips on each platform's player |
| [`32-bfxr`](./32-bfxr) | `:bfxr` | bfxr2 `.bfxr` sound format — parser and synths |
| [`90-scratchpad`](./90-scratchpad) | `:scratchpad` | Scratch sketches for demos and experiments |
| [`91-brickit`](./91-brickit) | `:brickit` | Brick'It, a breakout-like game |

## Getting Started

The demo apps run from a clone of this repository and need JDK 25:

```bash
git clone https://github.com/FromCrackpot/Kintsugi.git
cd Kintsugi
```

Brick'It, the game:

```bash
./gradlew :brickit:desktop:run                      # Desktop (JVM)
./gradlew :brickit:web:wasmJsBrowserDevelopmentRun  # Web (WASM)
./gradlew :brickit:android:installDebug             # Android (needs Android SDK and a device)
open 91-brickit/ios/BrickIt.xcodeproj               # iOS (needs a Mac with Xcode 27.3)
```

Scratchpad, the demo sketches:

```bash
./gradlew :scratchpad:run                          # Desktop (JVM)
./gradlew :scratchpad:wasmJsBrowserDevelopmentRun  # Web (WASM)
```

To build your own game on the engine, see [Usage](#usage).

## Usage

The libraries are published to `https://repo.fromcrackpot.com`. The JVM artifacts need JDK 25 and Gradle 9.5.1.
The iOS artifacts cover arm64 devices and simulators. To link an iOS app, set `org.gradle.jvmargs=-Xmx4G` in `gradle.properties`: Gradle's default heap is too small.
The `content` filter makes Gradle ask this repository only for Kintsugi artifacts:

```kotlin
repositories {
    mavenCentral()
    maven("https://repo.fromcrackpot.com") {
        content { includeGroup("com.fromcrackpot") }
    }
}

dependencies {
    implementation("com.fromcrackpot:kintsugi-game-engine:0.5.0")
}
```

## Math Resources

Kintsugi's geometry follows [Eric Lengyel](https://x.com/EricLengyel)'s formulation of geometric algebra: his notation, operator names and sign conventions.

His book [**Projective Geometric Algebra Illuminated**](https://projectivegeometricalgebra.org/) (2024) is the best way into CGA, and assumes only basic linear algebra.

<a href="https://projectivegeometricalgebra.org/"><img src="https://projectivegeometricalgebra.org/pgai.jpg" alt="Projective Geometric Algebra Illuminated, front cover" height="260"></a>

[Eric Lengyel](https://x.com/EricLengyel)'s public GA work (wikis, a C++ library, Mathematica packages...) is gathered at [projectivegeometricalgebra.org](https://projectivegeometricalgebra.org/).

## Acknowledgments

Kintsugi uses or draws inspiration from the following projects. A warm thank you to:

- [**xmlutil**](https://github.com/pdvrieze/xmlutil) by Paul de Vrieze: the multiplatform XML parser behind `:svg`.
- [**bfxr2**](https://github.com/increpare/bfxr2) by Stephen Lavelle: the `.bfxr` sound format and its 23 synths, which `:bfxr` ports to Kotlin. Try them in the [bfxr2 editor](https://www.bfxr.net/).
- [**Pure Data**](https://puredata.info/) by Miller Puckette: bfxr2's Footsteppr synth runs Pure Data patches, and `:bfxr` ports the few objects they use.
- [**Fix Your Timestep!**](https://gafferongames.com/post/fix_your_timestep/) by Glenn Fiedler: the article behind the engine's semi-fixed timestep loop.

