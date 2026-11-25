#!/usr/bin/env python3
"""Fast build: only the mod jars, through a warm Gradle daemon, then copied to build/fast/.

    fastbuild                       the active Stonecutter version (stonecutter.gradle.kts)
    fastbuild 1.20.1-fabric,1.21.*  targets: names or globs, comma separated
    fastbuild all                   every variant
    --online                        let Gradle download (default --offline: everything comes from the cache)
    --stop                          stop the fast build daemons

Faster than "python dev/mt.py build" because it
- runs :<variant>:fastJar (the mod jar only: no sources jar, no checks) instead of build;
- keeps the Gradle daemons alive between builds (mt.py uses --no-daemon), one per loader: Fletching Table's classes
  clash when Fabric, Forge and NeoForge projects share one Gradle build, so each loader gets its own call and daemon;
- works offline and with the build cache, next to the configuration cache and parallel projects of gradle.properties.
"""
import os
import shutil
import subprocess
import sys
import time
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
sys.path.insert(0, str(ROOT / "dev"))

from modtest.common import find_jdk  # noqa: E402
from modtest.project import Project  # noqa: E402

LOADERS = ("fabric", "forge", "neoforge")


def gradle(args: list[str], loader: str | None = None) -> int:
    java = find_jdk(25)
    env = dict(os.environ, JAVA_HOME=str(java.parent.parent))
    cmd = [str(ROOT / ("gradlew.bat" if os.name == "nt" else "gradlew")), "--console=plain"]
    if loader:  # a JVM argument of its own makes Gradle keep one daemon per loader
        cmd.append(f"-Dorg.gradle.jvmargs=-Xmx6G -Dfile.encoding=UTF-8 -Dfastbuild.loader={loader}")
    return subprocess.run(cmd + args, cwd=ROOT, env=env).returncode


def main() -> None:
    args = [a for a in sys.argv[1:] if not a.startswith("--")]
    flags = {a for a in sys.argv[1:] if a.startswith("--")}
    if "--stop" in flags:
        sys.exit(gradle(["--stop"]))
    proj = Project(ROOT)
    spec = args[0] if args else None
    if spec == "all":
        targets = [t for t in proj.targets if not t.branch]
    elif spec:
        targets = proj.select(spec)
    else:
        active = next(l.split('"')[1] for l in (ROOT / "stonecutter.gradle.kts").read_text(encoding="utf-8").splitlines()
                      if l.strip().startswith("stonecutter active"))
        targets = proj.select(active)
    out = ROOT / "build" / "fast"
    shutil.rmtree(out, ignore_errors=True)
    out.mkdir(parents=True)
    start, failed = time.time(), []
    for loader in LOADERS:
        group = [t for t in targets if t.loader == loader]
        if not group:
            continue
        tasks = [f"{t.gradle_path}:fastJar" for t in group]
        print(f"== {loader}: {', '.join(t.name for t in group)}", flush=True)
        extra = [] if "--online" in flags else ["--offline"]
        if gradle([*tasks, *extra, "--build-cache"], loader) != 0:
            failed.append(loader)
            continue
        for t in group:
            jar = proj.jar(t)
            shutil.copy2(jar, out / jar.name)
    print(f"\n{len(list(out.glob('*.jar')))} jars in {out} ({time.time() - start:.0f} s)")
    if failed:
        sys.exit(f"build failed: {', '.join(failed)}")


if __name__ == "__main__":
    main()
