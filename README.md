# Wahacraft

A Warhammer 40,000-inspired Minecraft mod for NeoForge.

## Requirements

| Component | Version |
| --- | --- |
| Minecraft | 1.21.1 |
| NeoForge | 21.1.268 (development version) |
| Java | 21 (JDK for development) |
| GeckoLib | 4.9.6 (supported range: 4.9.6 to below 5.0) |
| Create: Copycats+ | 3.0.11 or later, compatible with Minecraft 1.21.1 and NeoForge |
| Create | A compatible 1.21.1 NeoForge version required by Copycats+ |
| Chipped | 4.0.2 (NeoForge) |
| Athena | 4.0.2 (NeoForge, required by Chipped) |
| Resourceful Lib | 3.0.12 (NeoForge, required by Chipped) |
| Create: The Factory Must Grow | 1.2.0 (NeoForge) |
| Create Deco | 2.1.3 (NeoForge) |

Use the pinned versions in [`tools/windows/mods.lock.json`](tools/windows/mods.lock.json) for Create, Copycats+, Chipped, TFMG, Create Deco and their dependencies. Additional development or optimization mods are optional.

## Windows installer and launcher

For collaborators and builders, download **Wahacraft-Installer-Windows.zip** from [GitHub Releases](https://github.com/Garik-Mk/wahacraft/releases), or download the repository ZIP, extract it, and run `Install-Wahacraft.cmd`. Setup installs missing tools, checks GitHub push permissions, clones the project, downloads pinned runtime mods, and creates a desktop shortcut. Launch with the shortcut or `Launch-Wahacraft.cmd`; it offers safe Git updates before starting the development client.

See [Windows setup and testing instructions (Russian)](docs/windows-launcher.md).

## Linux installer and launcher

Download **Wahacraft-Installer-Linux.tar.gz** from [GitHub Releases](https://github.com/Garik-Mk/wahacraft/releases), or use the source ZIP. From a terminal, run:

```sh
bash Install-Wahacraft.sh
```

The setup prepares Git and JDK 21, optionally authenticates with GitHub, downloads the same pinned runtime mods as Windows, and creates a Wahacraft application-menu entry. Run `bash Launch-Wahacraft.sh` in the installed project to check for safe Git updates and launch Minecraft.

Requires Python 3.8+ and a graphical Linux desktop. See [Linux setup and testing instructions (Russian)](docs/linux-launcher.md).

### Installer releases and updates

Both installer archives and SHA-256 checksums are published together when launcher files change on `main` and both platform smoke tests pass. The release workflow can also be run manually on `main`. Existing installations check their Git upstream on launch; ordinary game updates do not require new installer downloads. The legacy preview branches are fast-forwarded to `main` on each push when possible, without force-pushing or replacing divergent histories.

## Install and run from source

### 1. Prepare the environment

Install [JDK 21](https://adoptium.net/temurin/releases/?version=21) and [Git](https://git-scm.com/). Make sure Java 21 is selected in your terminal:

```sh
java -version
git --version
```

Gradle is provided by the repository's wrapper; a separate Gradle installation is not required.

### 2. Clone the repository

```sh
git clone https://github.com/Garik-Mk/wahacraft.git
cd wahacraft
```

You can open the project in IntelliJ IDEA, VS Code or another Java IDE with Gradle support.

### 3. Install runtime mods

Create a `run/mods/` directory in the repository root if it does not exist. Download the **Minecraft 1.21.1 NeoForge** versions of the following mods and place their JAR files in that directory:

- [Create](https://www.curseforge.com/minecraft/mc-mods/create)
- [Create: Copycats+](https://modrinth.com/mod/copycats)
- [Chipped 4.0.2](https://modrinth.com/mod/chipped/version/eqVowbGc)
- [Athena 4.0.2](https://modrinth.com/mod/athena-ctm/version/SVhR1m5N)
- [Resourceful Lib 3.0.12](https://modrinth.com/mod/resourceful-lib/version/x99nCLTm)
- [Create: The Factory Must Grow 1.2.0](https://modrinth.com/mod/create-tfmg/version/uDi14nbt)
- [Create Deco 2.1.3](https://modrinth.com/mod/create-deco/version/qrcMVoBD)

Install any additional dependencies required by the selected versions. GeckoLib is already declared in Gradle and downloaded automatically for development runs; do not install a duplicate GeckoLib JAR in `run/mods/`.

The `run/` directory is local and is not tracked by Git.

### 4. Compile and launch

**Windows (Command Prompt):**

```bat
gradlew.bat compileJava
gradlew.bat runClient
```

**Linux / macOS:**

```sh
chmod +x gradlew
./gradlew compileJava
./gradlew runClient
```

The first run downloads Minecraft, NeoForge and Gradle dependencies and may take longer than subsequent runs.

### 5. Update an existing checkout

Stop the game before updating.

```sh
git switch main
git pull --ff-only
```

Run the client again using the appropriate command above. Back up important saves before testing changes to world generation; existing chunks do not regenerate automatically.

## Build and install the mod JAR

Build the mod locally:

| Windows (CMD) | Linux / macOS |
| --- | --- |
| `gradlew.bat build` | `./gradlew build` |

The compiled mod JAR is written to `build/libs/` (currently `wahacraft-0.1.0.jar`).

To play outside the development environment:

1. Install a Minecraft 1.21.1 [NeoForge](https://neoforged.net/) profile (21.1.268 recommended).
2. Copy the compiled Wahacraft JAR into that profile's `mods/` directory.
3. Install [GeckoLib](https://modrinth.com/mod/geckolib), Create, Copycats+, Chipped, Athena, Resourceful Lib, TFMG, Create Deco and their required dependencies in the same directory. Use the compatible versions listed above.
4. Launch the NeoForge profile.

## Development commands

Run these commands from the repository root.

| Task | Windows (CMD) | Linux / macOS |
| --- | --- | --- |
| Compile Java | `gradlew.bat compileJava` | `./gradlew compileJava` |
| Launch client | `gradlew.bat runClient` | `./gradlew runClient` |
| Launch development server | `gradlew.bat runServer` | `./gradlew runServer` |
| Generate resources | `gradlew.bat runData` | `./gradlew runData` |
| Build JAR | `gradlew.bat build` | `./gradlew build` |
| Clean build outputs | `gradlew.bat clean` | `./gradlew clean` |

A development server also needs the required runtime mods and must have the Minecraft EULA accepted before starting.

Data generation uses a separate working directory, `run-data/`, and writes generated resources to `src/generated/resources/`. It is not necessary for every normal client launch.

## Troubleshooting

- If Gradle uses the wrong Java version, check `java -version`, `JAVA_HOME` and your IDE's Gradle JVM settings.
- If dependencies fail to resolve, use `gradlew.bat --refresh-dependencies` on Windows or `./gradlew --refresh-dependencies` on Linux / macOS.
- If the game reports missing or incompatible mods, check the Minecraft version, mod loader and dependency versions of all JARs in `run/mods/`.
- Development logs are available in `run/logs/latest.log`.
- To enter Mars from a test world with commands enabled, use `/execute in wahacraft:mars run tp @s 0 250 0` in spectator or creative mode to avoid fall damage.

## License and mappings

The mod is currently marked **All Rights Reserved** in its metadata. Development uses Mojang's official mappings with Parchment parameter names. See the [Mojang mapping license](https://github.com/NeoForged/NeoForm/blob/main/Mojang.md).

[NeoForge documentation](https://docs.neoforged.net/)
