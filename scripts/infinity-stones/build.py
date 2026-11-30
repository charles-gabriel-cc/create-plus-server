import argparse
import os
import struct
import subprocess
import tempfile
import zlib
from pathlib import Path
from zipfile import ZIP_DEFLATED, ZipFile


SOURCE = Path(__file__).resolve().parent
PROFILE = SOURCE.parents[1]
LIBRARIES = (
    "net/minecraft/client/1.21.1-20240808.144430/client-1.21.1-20240808.144430-srg.jar",
    "net/neoforged/neoforge/21.1.266/neoforge-21.1.266-universal.jar",
    "net/neoforged/fancymodloader/loader/4.0.45/loader-4.0.45.jar",
    "net/neoforged/bus/8.0.5/bus-8.0.5.jar",
    "net/neoforged/mergetool/2.0.3/mergetool-2.0.3-api.jar",
    "org/joml/joml/1.10.8/joml-1.10.8.jar",
    "org/slf4j/slf4j-api/2.0.17/slf4j-api-2.0.17.jar",
    "it/unimi/dsi/fastutil/8.5.18/fastutil-8.5.18.jar",
    "com/mojang/brigadier/1.3.10/brigadier-1.3.10.jar",
    "com/mojang/authlib/6.0.54/authlib-6.0.54.jar",
    "com/mojang/datafixerupper/8.0.16/datafixerupper-8.0.16.jar",
    "com/google/guava/guava/33.3.1-jre/guava-33.3.1-jre.jar",
    "com/google/code/gson/gson/2.11.0/gson-2.11.0.jar",
    "io/netty/netty-buffer/4.1.97.Final/netty-buffer-4.1.97.Final.jar",
    "io/netty/netty-common/4.1.97.Final/netty-common-4.1.97.Final.jar",
    "org/lwjgl/lwjgl-glfw/3.3.3/lwjgl-glfw-3.3.3.jar",
    "org/lwjgl/lwjgl/3.3.3/lwjgl-3.3.3.jar",
)

MOD_GLOBS = (
    "geckolib-neoforge-1.21.1-*.jar",
    "tacz-neoforge-1.21.1-1.2.0-hotfix.jar",
)


def encode_png(width: int, height: int, pixels: list[tuple[int, int, int, int]]) -> bytes:
    def chunk(tag: bytes, data: bytes) -> bytes:
        return struct.pack(">I", len(data)) + tag + data + struct.pack(">I", zlib.crc32(tag + data) & 0xFFFFFFFF)

    raw = bytearray()
    for y in range(height):
        raw.append(0)
        for x in range(width):
            r, g, b, a = pixels[y * width + x]
            raw.extend((r, g, b, a))

    ihdr = struct.pack(">IIBBBBB", width, height, 8, 6, 0, 0, 0)
    return b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", ihdr) + chunk(b"IDAT", zlib.compress(bytes(raw), 9)) + chunk(b"IEND", b"")


def fill_rect(pixels, w, x0, y0, rw, rh, fn):
    for y in range(y0, min(y0 + rh, w)):
        for x in range(x0, min(x0 + rw, w)):
            pixels[y * w + x] = fn(x - x0, y - y0, rw, rh)


def generate_gauntlet_textures(tex_dir: Path) -> None:
    w = 64
    base = [(214, 162, 46, 255)] * (w * w)
    glow = [(0, 0, 0, 0)] * (w * w)

    # Smooth brushed Uru-gold metallic shading (no tiled checkerboard)
    for y in range(w):
        for x in range(48):
            # Subtle brushed vertical metallic gradient + warm bronze shadows
            band = abs(((x * 7 + y * 3) % 32) - 16) / 16.0
            r = int(172 + band * 68)
            g = int(124 + band * 62)
            b = int(32 + band * 34)
            # Dark bronze trim bands for armor plates (y=18..25) and bezels (x=24..34, y=24..30)
            if 18 <= y <= 25:
                r = int(r * 0.78)
                g = int(g * 0.75)
                b = int(b * 0.68)
            if 24 <= x <= 34 and 24 <= y <= 31:
                r, g, b = 108, 72, 20
            base[y * w + x] = (min(255, r), min(255, g), min(255, b), 255)

    # Forged bronze for the frame, polished gold for the rims and dark socket floors.
    fill_rect(base, w, 12, 44, 20, 14, lambda x, y, rw, rh: (82 + x * 3, 51 + x * 2, 22 + x, 255))
    fill_rect(base, w, 21, 47, 10, 9, lambda x, y, rw, rh: (47 + x * 2, 36 + x, 22 + y, 255))
    fill_rect(base, w, 34, 43, 12, 10, lambda x, y, rw, rh: (221 + x * 3, 165 + x * 5, 64 + x * 4, 255))
    for x in range(26, 40):
        glow[14 * w + x] = (255, 190, 62, 85)

    # 6 Stone UV regions at x=48..63
    stone_boxes = [
        (48, 0, 16, 8, (45, 150, 255), (165, 230, 255)),   # Space (Blue)
        (48, 8, 16, 8, (185, 55, 255), (242, 175, 255)),   # Power (Purple)
        (48, 16, 16, 8, (35, 225, 105), (170, 255, 200)),  # Time (Green)
        (48, 24, 16, 8, (245, 42, 62), (255, 165, 175)),   # Reality (Red)
        (48, 32, 16, 8, (255, 145, 32), (255, 225, 140)),  # Soul (Orange)
        (48, 48, 16, 16, (255, 225, 45), (255, 255, 195)), # Mind (Yellow, large center gem)
    ]
    for x0, y0, rw, rh, mid, bright in stone_boxes:
        def gem_px(dx, dy, bw, bh, m=mid, br=bright):
            cx = abs(dx - bw / 2.0) / (bw / 2.0)
            cy = abs(dy - bh / 2.0) / (bh / 2.0)
            if cx + cy < 0.75:
                return (*br, 255)
            return (*m, 255)
        fill_rect(base, w, x0, y0, rw, rh, gem_px)
        fill_rect(glow, w, x0, y0, rw, rh, gem_px)

    (tex_dir / "infinity_gauntlet.png").write_bytes(encode_png(w, w, base))
    (tex_dir / "infinity_gauntlet_glowmask.png").write_bytes(encode_png(w, w, glow))


def generate_stone_3d_textures(tex_dir: Path) -> None:
    w = 32
    stones = {
        "space_stone": ((25, 85, 195), (60, 165, 255), (185, 238, 255)),
        "power_stone": ((110, 22, 185), (190, 62, 255), (245, 185, 255)),
        "time_stone": ((18, 130, 60), (48, 230, 115), (185, 255, 210)),
        "reality_stone": ((150, 18, 34), (245, 48, 68), (255, 178, 188)),
        "soul_stone": ((168, 70, 14), (255, 148, 34), (255, 230, 150)),
        "mind_stone": ((175, 135, 14), (255, 225, 48), (255, 255, 200)),
    }
    for name, (dark, mid, bright) in stones.items():
        base = [(0, 0, 0, 255)] * (w * w)
        glow = [(0, 0, 0, 0)] * (w * w)
        for y in range(w):
            for x in range(w):
                diag = (x + y) % 6
                if diag == 0 or diag == 1:
                    col = (*bright, 255)
                    gcol = (*bright, 255)
                elif diag == 2 or diag == 3:
                    col = (*mid, 255)
                    gcol = (*mid, 220)
                else:
                    col = (*dark, 255)
                    gcol = (*mid, 140)
                base[y * w + x] = col
                glow[y * w + x] = gcol
        (tex_dir / f"{name}.png").write_bytes(encode_png(w, w, base))
        (tex_dir / f"{name}_glowmask.png").write_bytes(encode_png(w, w, glow))


def main():
    parser = argparse.ArgumentParser(description="Build Create+ Infinity Stones with JDK 21.")
    parser.add_argument("--output", type=Path, default=PROFILE / "mods/createplus-infinity-1.0.0.jar")
    parser.add_argument("--check", action="store_true", help="Exercise the packaged models and clips with TACZ.")
    args = parser.parse_args()
    libraries = PROFILE.parents[1] / "meta/libraries"
    mods_dir = PROFILE / "mods"

    mod_deps = []
    for pattern in MOD_GLOBS:
        matches = sorted(mods_dir.glob(pattern))
        if not matches:
            raise SystemExit(f"Missing mod dependency in mods/ (expected {pattern})")
        mod_deps.append(matches[-1])

    deps = [libraries / path for path in LIBRARIES] + mod_deps
    missing = [str(path) for path in deps if not path.is_file()]
    if missing:
        raise SystemExit("Missing build dependencies:\n" + "\n".join(missing))

    resources = SOURCE / "src/main/resources"
    tex_dir = resources / "assets/createplus_infinity/textures/item"
    tex_dir.mkdir(parents=True, exist_ok=True)
    generate_gauntlet_textures(tex_dir)
    generate_stone_3d_textures(tex_dir)

    sources = sorted((SOURCE / "src/main/java").rglob("*.java"))
    args.output.parent.mkdir(parents=True, exist_ok=True)
    with tempfile.TemporaryDirectory(prefix="infinity-stones-", dir=args.output.parent) as temporary:
        build = Path(temporary)
        classes = build / "classes"
        classes.mkdir()
        subprocess.run([
            "javac", "-encoding", "UTF-8", "--release", "21", "-proc:none",
            "-cp", os.pathsep.join(map(str, deps)), "-d", classes, *sources,
        ], check=True)
        artifact = build / args.output.name
        with ZipFile(artifact, "w", ZIP_DEFLATED) as jar:
            for folder in (classes, resources):
                for path in sorted(folder.rglob("*")):
                    if path.is_file():
                        jar.write(path, path.relative_to(folder).as_posix())
        if args.check:
            with ZipFile(mod_deps[-1]) as tacz:
                embedded = next(name for name in tacz.namelist()
                    if name.startswith("META-INF/jarjar/simplebedrockmodel-") and name.endswith(".jar"))
                bedrock_library = build / Path(embedded).name
                bedrock_library.write_bytes(tacz.read(embedded))
            checks = deps + [artifact,
                bedrock_library,
                libraries / "com/mojang/logging/1.2.7/logging-1.2.7.jar",
                libraries / "org/apache/logging/log4j/log4j-api/2.22.1/log4j-api-2.22.1.jar",
                libraries / "org/apache/logging/log4j/log4j-core/2.22.1/log4j-core-2.22.1.jar",
                libraries / "org/apache/logging/log4j/log4j-slf4j2-impl/2.22.1/log4j-slf4j2-impl-2.22.1.jar",
                libraries / "org/apache/commons/commons-lang3/3.14.0/commons-lang3-3.14.0.jar",
                libraries / "io/netty/netty-codec/4.1.97.Final/netty-codec-4.1.97.Final.jar",
            ]
            log_config = build / "test-log4j.xml"
            log_config.write_text('<Configuration status="OFF"><Loggers><Root level="off"/></Loggers></Configuration>')
            subprocess.run([
                "java", f"-Dlog4j.configurationFile={log_config}", "-cp", os.pathsep.join(map(str, checks)),
                str(SOURCE / "src/test/java/TaczRelicAssetsCheck.java"), str(artifact),
            ], check=True)
        artifact.replace(args.output)
    print(f"Built {args.output}")


if __name__ == "__main__":
    main()
