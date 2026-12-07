
import json
import zipfile
from pathlib import Path


ROOT = Path(__file__).resolve().parents[2]

ARTIFACTS = ROOT / "build" / "moddev" / "artifacts"

WORLDGEN = (
    ROOT / "src" / "main" / "resources"
    / "data" / "wahacraft" / "worldgen"
)

OUTPUT = WORLDGEN / "noise_settings" / "mars.json"

VANILLA_SETTINGS = (
    "data/minecraft/worldgen/noise_settings/overworld.json"
)


# ============================================================
# GEOLOGY CONFIGURATION
# ============================================================

CONFIG = {
    "min_y": -64,
    "height": 384,

    "deepstone_start": 8,
    "deepstone_end": -8,

    "regolith_depth": 5,

    "sand_threshold": 0.35,
    "basalt_threshold": 0.48,
    "lava_rock_threshold": 0.65,
    "ironstone_threshold": 0.55,

    "sand_max_height": 100
}


# ============================================================
# LOAD VANILLA SETTINGS
# ============================================================

def load_vanilla_settings():

    jars = sorted(ARTIFACTS.glob("*.jar"))

    for jar_path in jars:

        try:
            with zipfile.ZipFile(jar_path) as jar:

                if VANILLA_SETTINGS in jar.namelist():

                    print(f"Using Minecraft JAR: {jar_path.name}")

                    return json.loads(
                        jar.read(VANILLA_SETTINGS)
                    )

        except zipfile.BadZipFile:
            continue

    raise RuntimeError(
        "Vanilla noise settings not found. "
        "Run gradlew.bat build first."
    )


# ============================================================
# SURFACE RULE BUILDERS
# ============================================================

def block(name):

    return {
        "type": "minecraft:block",
        "result_state": {
            "Name": name
        }
    }


def martian(name):

    return block(f"wahacraft:{name}")


def sequence(*rules):

    return {
        "type": "minecraft:sequence",
        "sequence": list(rules)
    }


def condition(test, rule):

    return {
        "type": "minecraft:condition",
        "if_true": test,
        "then_run": rule
    }


def negate(test):

    return {
        "type": "minecraft:not",
        "invert": test
    }


def vertical_gradient(name, lower, upper):

    return {
        "type": "minecraft:vertical_gradient",
        "random_name": f"wahacraft:{name}",
        "true_at_and_below": {
            "absolute": lower
        },
        "false_at_and_above": {
            "absolute": upper
        }
    }


def y_above(y):

    return {
        "type": "minecraft:y_above",
        "anchor": {
            "absolute": y
        },
        "surface_depth_multiplier": 0,
        "add_stone_depth": False
    }


def stone_depth(offset=0):

    return {
        "type": "minecraft:stone_depth",
        "surface_type": "floor",
        "offset": offset,
        "add_surface_depth": False,
        "secondary_depth_range": 0
    }


def noise_threshold(name, minimum, maximum=100.0):

    return {
        "type": "minecraft:noise_threshold",
        "noise": name,
        "min_threshold": minimum,
        "max_threshold": maximum
    }


def above_surface():

    return {
        "type": "minecraft:above_preliminary_surface"
    }


def steep():

    return {
        "type": "minecraft:steep"
    }


# ============================================================
# CUSTOM GEOLOGICAL NOISES
# ============================================================

def generate_noise(name, first_octave, amplitudes):

    output = WORLDGEN / "noise" / f"{name}.json"

    output.parent.mkdir(
        parents=True,
        exist_ok=True
    )

    data = {
        "firstOctave": first_octave,
        "amplitudes": amplitudes
    }

    output.write_text(
        json.dumps(data, indent=4),
        encoding="utf-8"
    )

    print(f"Generated noise: {name}")


def generate_geological_noises():

    # Large sandy regions
    generate_noise(
        "mars_sand",
        -8,
        [1.0, 0.5, 0.25]
    )

    # Large volcanic formations
    generate_noise(
        "mars_volcanic",
        -7,
        [1.0, 0.5, 0.25]
    )

    # Smaller iron-rich geological regions
    generate_noise(
        "mars_ironstone",
        -5,
        [1.0, 0.6, 0.3]
    )

    # Surface variation
    generate_noise(
        "mars_surface",
        -4,
        [1.0, 0.5]
    )


# ============================================================
# BEDROCK
# ============================================================

def bedrock_rule():

    return condition(
        vertical_gradient(
            "mars_bedrock",
            CONFIG["min_y"],
            CONFIG["min_y"] + 5
        ),
        block("minecraft:bedrock")
    )


# ============================================================
# VOLCANIC GEOLOGY
# ============================================================

def volcanic_rule():

    return condition(

        noise_threshold(
            "wahacraft:mars_volcanic",
            CONFIG["basalt_threshold"]
        ),

        sequence(

            condition(
                stone_depth(0),

                condition(
                    noise_threshold(
                        "wahacraft:mars_volcanic",
                        CONFIG["lava_rock_threshold"]
                    ),
                    martian("solidified_lava")
                )
            ),

            martian("martian_basalt")
        )
    )


# ============================================================
# SANDY SURFACE
# ============================================================

def sand_rule():

    return condition(

        negate(
            y_above(CONFIG["sand_max_height"])
        ),

        condition(

            noise_threshold(
                "wahacraft:mars_sand",
                CONFIG["sand_threshold"]
            ),

            condition(
                stone_depth(5),
                martian("martian_sand")
            )
        )
    )


# ============================================================
# DUST AND REGOLITH
# ============================================================

def surface_rule():

    return condition(

        above_surface(),

        sequence(

            # Exposed rocky cliffs
            condition(
                steep(),
                condition(
                    stone_depth(1),
                    martian("martian_stone")
                )
            ),

            # Volcanic regions
            volcanic_rule(),

            # Sandy lowlands
            sand_rule(),

            # Topmost surface block
            condition(
                stone_depth(0),

                sequence(

                    condition(
                        noise_threshold(
                            "wahacraft:mars_surface",
                            0.20
                        ),
                        martian("martian_regolith")
                    ),

                    martian("martian_dust")
                )
            ),

            # Upper geological layer
            condition(
                stone_depth(CONFIG["regolith_depth"]),
                martian("martian_regolith")
            )
        )
    )


# ============================================================
# IRON-RICH ROCK
# ============================================================

def ironstone_rule():

    return condition(

        y_above(-48),

        condition(

            negate(y_above(48)),

            condition(

                noise_threshold(
                    "wahacraft:mars_ironstone",
                    CONFIG["ironstone_threshold"]
                ),

                martian("oxidized_ironstone")
            )
        )
    )


# ============================================================
# DEEPSTONE
# ============================================================

def deepstone_rule():

    return condition(

        vertical_gradient(
            "mars_deepstone",
            CONFIG["deepstone_end"],
            CONFIG["deepstone_start"]
        ),

        martian("martian_deepstone")
    )


# ============================================================
# COMPLETE SURFACE RULE
# ============================================================

def build_surface_rules():

    return sequence(

        # Highest priority
        bedrock_rule(),

        # Surface geology
        surface_rule(),

        # Underground mineral-rich formations
        ironstone_rule(),

        # Transition into the deep geological layer
        deepstone_rule(),

        # Default rock
        martian("martian_stone")
    )


# ============================================================
# MARS GENERATION SETTINGS
# ============================================================

def generate_mars():

    settings = load_vanilla_settings()

    settings["default_block"] = {
        "Name": "wahacraft:martian_stone"
    }

    settings["default_fluid"] = {
        "Name": "minecraft:air"
    }

    settings["sea_level"] = CONFIG["min_y"]

    settings["aquifers_enabled"] = False
    settings["ore_veins_enabled"] = False
    settings["disable_mob_generation"] = True

    settings["surface_rule"] = build_surface_rules()

    settings["noise"]["min_y"] = CONFIG["min_y"]
    settings["noise"]["height"] = CONFIG["height"]

    generate_geological_noises()

    OUTPUT.parent.mkdir(
        parents=True,
        exist_ok=True
    )

    OUTPUT.write_text(
        json.dumps(settings, indent=4),
        encoding="utf-8"
    )

    print()
    print(f"Generated: {OUTPUT}")
    print("Mars geology generation complete.")


if __name__ == "__main__":
    generate_mars()
