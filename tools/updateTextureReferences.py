
import json
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]

ASSETS = (
    ROOT / "src/main/resources/assets/wahacraft"
)

MODELS = (
    ROOT / "src/generated/resources/assets/wahacraft/models/block"
)

BLOCKS = [
    "martian_regolith",
    "martian_dust",
    "martian_stone",
    "martian_deepstone",
    "martian_basalt",
    "oxidized_ironstone",
    "martian_sand",
    "solidified_lava",
]

MODELS.mkdir(parents=True, exist_ok=True)

ready = 0

for name in BLOCKS:

    model_path = MODELS / f"{name}.json"

    texture_path = (
        ASSETS / "textures/block" / f"{name}.png"
    )

    model = {
        "parent": "minecraft:block/cube_all",
        "textures": {
            "all": f"wahacraft:block/{name}"
        }
    }

    model_path.write_text(
        json.dumps(model, indent=2) + "\n",
        encoding="utf-8"
    )

    if texture_path.exists():
        print(f"[READY]   {name}")
        ready += 1
    else:
        print(f"[PENDING] {name}")

print()
print(f"Models updated: {len(BLOCKS)}")
print(f"Textures ready: {ready}/{len(BLOCKS)}")
print(f"Textures pending: {len(BLOCKS) - ready}")
