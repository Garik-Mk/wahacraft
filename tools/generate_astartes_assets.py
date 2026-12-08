
import json
from pathlib import Path
from PIL import Image

ROOT = Path(__file__).resolve().parents[1]

ASSETS = (
    ROOT / "src/main/resources/assets/wahacraft"
)

PARTS = {
    "astartes_legs": (
        "Mark VII Leg Assembly",
        "Ноги Mark VII",
        "iron_leggings"
    ),

    "astartes_chestplate": (
        "Mark VII Chestplate",
        "Нагрудник Mark VII",
        "iron_chestplate"
    ),

    "astartes_pauldron": (
        "Mark VII Pauldron",
        "Наплечник Mark VII",
        "iron_ingot"
    ),

    "astartes_gauntlet": (
        "Mark VII Gauntlet",
        "Перчатка Mark VII",
        "iron_boots"
    ),

    "astartes_helmet": (
        "Mark VII Helmet",
        "Шлем Mark VII",
        "iron_helmet"
    ),

    "astartes_power_pack": (
        "Mark VII Power Pack",
        "Силовой ранец Mark VII",
        "redstone_block"
    )
}


def write_json(path, data):

    path.parent.mkdir(
        parents=True,
        exist_ok=True
    )

    path.write_text(
        json.dumps(
            data,
            ensure_ascii=False,
            indent=4
        ) + "\n",
        encoding="utf-8"
    )


def update_lang(locale, entries):

    path = ASSETS / "lang" / f"{locale}.json"

    data = {}

    if path.exists():
        data = json.loads(
            path.read_text(encoding="utf-8")
        )

    data.update(entries)

    write_json(path, data)


def main():

    en = {
        "itemGroup.wahacraft.astartes": "Astartes",
        "entity.wahacraft.astartes_mark_vii":
            "Astartes Mark VII"
    }

    ru = {
        "itemGroup.wahacraft.astartes": "Астартес",
        "entity.wahacraft.astartes_mark_vii":
            "Силовая броня Mark VII"
    }

    for name, (english, russian, texture) in PARTS.items():

        model = {
            "parent": "minecraft:item/generated",
            "textures": {
                "layer0": f"minecraft:item/{texture}"
            }
        }

        if name == "astartes_power_pack":
            model = {
                "parent": "minecraft:block/redstone_block"
            }

        write_json(
            ASSETS / "models/item" / f"{name}.json",
            model
        )

        en[f"item.wahacraft.{name}"] = english
        ru[f"item.wahacraft.{name}"] = russian

    update_lang("en_us", en)
    update_lang("ru_ru", ru)

    texture_path = (
        ASSETS / "textures/entity/astartes_mark_vii.png"
    )

    texture_path.parent.mkdir(
        parents=True,
        exist_ok=True
    )

    # Preserve a custom texture if it already exists.
    if not texture_path.exists():

        texture = Image.new(
            "RGB",
            (256, 256),
            (76, 87, 70)
        )

        texture.save(texture_path)

    print("Astartes assets generated successfully.")


if __name__ == "__main__":
    main()
