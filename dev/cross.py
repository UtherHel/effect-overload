"""Self-test of a built jar on Minecraft versions that have no Stonecutter variant of their own but that the jar claims
(mod.mc_compat / mod.mc_releases in stonecutter.properties.toml): the 1.14.4 Fabric jar on 1.14.3, the 1.20.6 NeoForge
jar on 1.20.5. Build those variants first.

    python dev/cross.py test|mp [1.14.3-fabric,1.20.5-neoforge]
"""
import sys, argparse
from pathlib import Path
ROOT = Path(__file__).resolve().parent.parent
sys.path.insert(0, str(ROOT / "dev"))
from modtest.project import Project, Target
from modtest import cli
from modtest.common import log

CROSS = [  # (mc, loader, built variant, loader version)
    ("1.14.3", "fabric", "1.14.4", None),
    ("1.20.5", "neoforge", "1.20.6", "20.5.21-beta"),
]

def main():
    stage = sys.argv[1]
    only = sys.argv[2].split(",") if len(sys.argv) > 2 else None
    proj = Project(ROOT)
    a = argparse.Namespace(keep=False, scene=None, case="both", timeout=None, visible=False, j=1)
    results = []
    for mc, loader, base, lv in CROSS:
        if only and f"{mc}-{loader}" not in only:
            continue
        props = proj._props(base, loader)
        props["mc"] = mc
        if lv:
            props["deps.neo_loader"] = lv
        t = Target(mc, loader, "", f"{base}-{loader}", props)
        if stage == "test":
            r = cli.server_run(proj, t, "test", "full", a, cli.free_port())
        else:
            r = cli.mp_run(proj, t, "both", a, cli.free_port())
        cli.print_result(r)
        results.append(r)
    log("CROSS " + " ".join(f"{r.target}={'PASS' if r.ok else 'FAIL'}" for r in results))
    sys.exit(0 if all(r.ok for r in results) else 1)

main()