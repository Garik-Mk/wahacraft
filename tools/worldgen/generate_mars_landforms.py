"""Wahacraft / Minecraft 1.21.1. Run from tools/worldgen/ in the project.
Requires the previous generate_mars_geology.py. No external packages.
"""
import copy
import json
from pathlib import Path
import generate_mars_geology as geo

ROOT = Path(__file__).resolve().parents[2]
DATA = ROOT / 'src/main/resources/data/wahacraft'
WG = DATA / 'worldgen'
NS = 'wahacraft:'

# Two independent climate axes: (temperature, humidity).
# Grid centres are shared by biome selection and relief blending.
REGIONS = [
    ('mars_crater_fields', (-0.65, -0.50), 'Impact Wastelands', 'Ударные пустоши'),
    ('mars_canyons', (0.0, -0.50), 'Martian Riftlands', 'Марсианские разломы'),
    ('mars_plains', (0.65, -0.50), 'Martian Plains', 'Марсианские равнины'),
    ('mars_dunes', (-0.65, 0.50), 'Crimson Dunes', 'Багровые дюны'),
    ('mars_iron_badlands', (0.0, 0.50), 'Ferric Badlands', 'Железные пустоши'),
    ('mars_volcanic_highlands', (0.65, 0.50), 'Volcanic Highlands', 'Вулканические нагорья'),
]
BASE_HEIGHT = 80.0
DUNE_HEIGHT = 15.0
CAVE_THRESHOLD = 0.27
TUNNEL_WIDTH = 0.19
CAVE_ROOF = 18.0


def read(path):
    return json.loads(path.read_text(encoding='utf-8-sig'))


def write(path, data):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, indent=2, ensure_ascii=False) + '\n', encoding='utf-8')


def ref(name):
    return NS + name


def binary(kind, a, b):
    return {'type': 'minecraft:' + kind, 'argument1': a, 'argument2': b}


def add(*args):
    result = args[0]
    for a in args[1:]:
        result = binary('add', result, a)
    return result


def mul(a, b):
    return binary('mul', a, b)


def neg(a):
    return mul(-1.0, a)


def absolute(a):
    return {'type': 'minecraft:abs', 'argument': a}


def clamp(a, lo=0.0, hi=1.0):
    # Clamp's inline codec needs an object rather than a bare registry ID.
    if isinstance(a, str):
        a = add(0.0, a)
    return {'type': 'minecraft:clamp', 'input': a, 'min': lo, 'max': hi}


def square(a):
    return {'type': 'minecraft:square', 'argument': a}


def smooth(a):
    t = clamp(a)
    return mul(square(t), add(3.0, mul(-2.0, t)))


def gradient(y0, y1, v0, v1):
    return {'type': 'minecraft:y_clamped_gradient', 'from_y': y0,
            'to_y': y1, 'from_value': v0, 'to_value': v1}


def choose(a, lo, hi, yes, no):
    return {'type': 'minecraft:range_choice', 'input': a,
            'min_inclusive': lo, 'max_exclusive': hi,
            'when_in_range': yes, 'when_out_of_range': no}


def noise(name, xz=1.0, y=0.0):
    return {'type': 'minecraft:noise', 'noise': ref(name),
            'xz_scale': xz, 'y_scale': y}


def density(name, value, cache=False):
    if cache:
        value = {'type': 'minecraft:cache_2d', 'argument': value}
    write(WG / 'density_function' / (name + '.json'), value)
    return ref(name)


def create_noises():
    definitions = {
        'region_selector': (-10, [1.0, 0.35]),
        'region_humidity': (-10, [1.0, 0.35]),
        'region_edge_x': (-7, [1.0, 0.3]),
        'region_edge_z': (-7, [1.0, 0.3]),
        'surface_transition': (-5, [1.0, 0.25]),
        'terrain_broad': (-8, [1.0, 0.5, 0.25]),
        'terrain_detail': (-4, [1.0, 0.5]),
        'crater_shape': (-7, [1.0, 0.30]),
        'canyon_shape': (-9, [1.0, 0.5, 0.25]),
        'volcano_shape': (-9, [1.0, 0.25]),
        'dune_shape': (-6, [1.0]),
        'badlands_shape': (-6, [1.0, 0.5]),
        'cave_shape': (-7, [1.0, 0.20]),
        'cave_tunnel_a': (-6, [1.0, 0.25]),
        'cave_tunnel_b': (-6, [1.0, 0.25]),
    }
    for name, (octave, amplitudes) in definitions.items():
        geo.generate_noise(name, octave, amplitudes)


def terrain():
    region = density('region', clamp(add(mul(1.65, noise('region_selector')), mul(0.19, noise('region_edge_x'))), -0.65, 0.65), True)
    humidity = density('region_humidity_axis', clamp(add(mul(1.55, noise('region_humidity')), mul(0.19, noise('region_edge_z'))), -0.50, 0.50), True)
    broad = density('broad', noise('terrain_broad'), True)
    detail = density('detail', noise('terrain_detail'), True)
    # Positive noise peaks: depress centre and raise the contour around it.
    c = density('crater_signal', noise('crater_shape'), True)
    bowl = smooth(mul(3.5, add(c, -0.22)))
    rim = smooth(add(1.0, mul(-9.0, absolute(add(c, -0.22)))))
    crater = add(mul(-52.0, bowl), mul(14.0, rim), mul(5.0, detail))
    # Thin valleys follow the zero contour of the canyon noise.
    canyon = add(mul(-78.0, square(clamp(add(1.0, mul(-5.5, absolute(noise('canyon_shape'))))))), mul(12.0, broad))
    # Broad hills with a central depression at the highest noise peaks.
    v = density('volcano_signal', noise('volcano_shape'), True)
    cone = square(clamp(mul(1.7, add(v, 0.18))))
    caldera = smooth(mul(5.0, add(v, -0.55)))
    volcano = add(18.0, mul(148.0, cone), mul(-28.0, caldera), mul(9.0, detail))
    # A smooth trough-to-crest profile, with no absolute-value cusp at the crest.
    dune_phase = density('dune_phase', clamp(add(0.5, mul(0.75, noise('dune_shape')))), True)
    dune = add(mul(DUNE_HEIGHT, smooth(dune_phase)), -5.0, mul(3.0, broad))
    badlands = add(mul(34.0, absolute(noise('badlands_shape'))), mul(10.0, detail))
    plains = add(mul(8.0, broad), mul(3.0, detail))
    profiles = [crater, canyon, plains, dune, badlands, volcano]
    # Smooth partition of unity over the 3 x 2 climate grid.
    # At a grid boundary the two adjacent profiles have equal weights.
    left = density('region_left', add(1.0, neg(smooth(mul(1.0 / 0.65, add(region, 0.65))))), True)
    right = density('region_right', smooth(mul(1.0 / 0.65, region)), True)
    middle = density('region_middle', add(1.0, neg(left), neg(right)), True)
    upper = density('region_upper', smooth(add(humidity, 0.50)), True)
    lower = density('region_lower', add(1.0, neg(upper)), True)
    weights_x = [left, middle, right]
    weights_z = [lower, upper]
    terms = []
    for i, ((name, _, _, _), profile) in enumerate(zip(REGIONS, profiles)):
        weight = density(name + '_weight', mul(weights_x[i % 3], weights_z[i // 3]), True)
        shape = density(name + '_relief', profile, True)
        terms.append(mul(weight, shape))
    h = density('terrain_height', clamp(add(BASE_HEIGHT, mul(10.0, broad), *terms), -45.0, 290.0), True)
    # D = (surface height - Y)/8. Positive density means rock.
    d = density('terrain_density', mul(0.125, add(h, gradient(-64, 320, 64.0, -320.0))))
    # Broad 3D chambers plus intersecting noise contours for connecting tunnels.
    chamber = mul(5.0, add(CAVE_THRESHOLD, neg(noise('cave_shape', 1.0, 1.65))))
    tunnel_a = absolute(noise('cave_tunnel_a', 1.0, 1.1))
    tunnel_b = absolute(noise('cave_tunnel_b', 1.0, 1.1))
    tunnels = mul(6.0, add(binary('max', tunnel_a, tunnel_b), -TUNNEL_WIDTH))
    voids = density('cave_voids', binary('min', chamber, tunnels))
    # Positive masks prevent carving near the surface and bedrock.
    roof = mul(3.0, add(CAVE_ROOF / 8.0, neg(d)))
    floor = gradient(-58, -43, 8.0, -8.0)
    protected = binary('max', voids, binary('max', roof, floor))
    # Interpolate the complete density on the native 4 x 8 x 4 grid.
    final = density('final_terrain', {
        'type': 'minecraft:interpolated',
        'argument': binary('min', d, protected)
    })
    return region, humidity, d, final


def biome_condition(name):
    return {'type': 'minecraft:biome', 'biome_is': [ref(name)]}


def surface_rules():
    C, S, M, SD = geo.condition, geo.sequence, geo.martian, geo.stone_depth
    def layer(name, rules):
        return C(biome_condition(name), S(*rules))
    def top(block):
        return C(SD(0), M(block))
    def upper(block, depth):
        return C(SD(depth), M(block))
    patch = lambda lo, hi=100.0: geo.noise_threshold('wahacraft:surface_transition', lo, hi)
    rules = S(
        # Shared regolith patches soften visual changes in the surface materials.
        C(patch(0.32), upper('martian_regolith', 2)),
        layer('mars_dunes', [C(patch(-100.0, -0.38), top('martian_dust')), upper('martian_sand', 7)]),
        layer('mars_volcanic_highlands', [
            C(geo.noise_threshold('wahacraft:mars_volcanic', geo.CONFIG['lava_rock_threshold']), top('solidified_lava')),
            upper('martian_basalt', 20)]),
        layer('mars_canyons', [C(geo.steep(), upper('martian_stone', 8)), top('martian_regolith')]),
        layer('mars_crater_fields', [C(geo.steep(), upper('martian_stone', 5)), top('martian_dust')]),
        layer('mars_iron_badlands', [upper('oxidized_ironstone', 8)]),
        C(geo.steep(), upper('martian_stone', 1)),
        top('martian_dust'),
        upper('martian_regolith', geo.CONFIG['regolith_depth']),
    )
    return S(geo.bedrock_rule(), C(geo.above_surface(), rules), geo.ironstone_rule(), geo.deepstone_rule(), M('martian_stone'))


def main():
    # Read base before writing anything; preserve original climate colours etc.
    base_biome = read(WG / 'biome/mars_plains.json')
    settings = geo.load_vanilla_settings()
    geo.generate_geological_noises()
    create_noises()
    region, humidity, preliminary, final = terrain()
    settings.update(default_block={'Name': ref('martian_stone')},
                    default_fluid={'Name': 'minecraft:air'}, sea_level=-64,
                    aquifers_enabled=False, ore_veins_enabled=False,
                    disable_mob_generation=True, legacy_random_source=False,
                    surface_rule=surface_rules())
    settings['noise'].update(min_y=-64, height=384, size_horizontal=1, size_vertical=2)
    router = settings['noise_router']
    for key in router:
        router[key] = 0.0
    router.update(temperature=region, vegetation=humidity, initial_density_without_jaggedness=preliminary, final_density=final)
    common = dict(continentalness=0.0, erosion=0.0, depth=0.0, weirdness=0.0, offset=0.0)
    settings['spawn_target'] = [dict(common, temperature=0.65, humidity=-0.50)]
    write(WG / 'noise_settings/mars.json', settings)
    biomes = []
    for name, centre, en, ru in REGIONS:
        biome = copy.deepcopy(base_biome)
        biome.update(has_precipitation=False, spawners={}, spawn_costs={}, carvers={}, features=[])
        write(WG / 'biome' / (name + '.json'), biome)
        biomes.append({'biome': ref(name), 'parameters': dict(common, temperature=centre[0], humidity=centre[1])})
    write(DATA / 'dimension/mars.json', {
        'type': ref('mars'), 'generator': {'type': 'minecraft:noise', 'settings': ref('mars'),
            'biome_source': {'type': 'minecraft:multi_noise', 'biomes': biomes}}})
    for locale, index in [('en_us', 2), ('ru_ru', 3)]:
        path = ROOT / 'src/main/resources/assets/wahacraft/lang' / (locale + '.json')
        lang = read(path) if path.exists() else {}
        for row in REGIONS:
            lang['biome.wahacraft.' + row[0]] = row[index]
        write(path, lang)
    print('Mars landforms v3 (interpolated density) and six biomes generated. Create a NEW test world.')


if __name__ == '__main__':
    main()
