"""Manifest and permission checks for :wear. Usage: verify_manifest.py source|merged"""

import sys
import xml.etree.ElementTree as ET
from pathlib import Path

ANDROID = "{http://schemas.android.com/apk/res/android}"
TOOLS = "{http://schemas.android.com/tools}"
WEAR = Path(__file__).resolve().parents[2] / "wear"

REQUIRED = {
    "android.permission.BLUETOOTH_CONNECT",
    "android.permission.BLUETOOTH_ADVERTISE",
}
FORBIDDEN_MAIN = {
    "android.permission.FOREGROUND_SERVICE",
    "android.permission.FOREGROUND_SERVICE_CONNECTED_DEVICE",
    "android.permission.POST_NOTIFICATIONS",
}
INSTALL = "android.permission.REQUEST_INSTALL_PACKAGES"
DELETE = "android.permission.REQUEST_DELETE_PACKAGES"
INTERNET = "android.permission.INTERNET"

errors: list[str] = []


def check(ok: bool, message: str) -> None:
    if not ok:
        errors.append(message)


def permissions(root: ET.Element, removed: bool = False) -> set[str]:
    return {
        node.get(ANDROID + "name")
        for node in root.findall("uses-permission")
        if (node.get(TOOLS + "node") == "remove") == removed
    }


def check_app(root: ET.Element, label: str) -> None:
    missing = REQUIRED - permissions(root)
    check(not missing, f"{label}: missing permissions {sorted(missing)}")
    unexpected = permissions(root) & FORBIDDEN_MAIN
    check(not unexpected, f"{label}: unexpected background permissions {sorted(unexpected)}")
    features = {node.get(ANDROID + "name") for node in root.findall("uses-feature")}
    for feature in ("android.hardware.type.watch", "android.hardware.bluetooth"):
        check(feature in features, f"{label}: missing feature {feature}")
    meta = {m.get(ANDROID + "name"): m.get(ANDROID + "value") for m in root.iter("meta-data")}
    check(meta.get("com.google.android.wearable.standalone") == "true", f"{label}: not standalone")
    services = {s.get(ANDROID + "name", "").rsplit(".", 1)[-1] for s in root.iter("service")}
    check("RemoteService" not in services, f"{label}: RemoteService must not be declared")


def check_source() -> None:
    def load(flavor: str) -> ET.Element:
        return ET.parse(WEAR / "src" / flavor / "AndroidManifest.xml").getroot()

    main = load("main")
    check_app(main, "main")
    check(not permissions(main) & {INSTALL, INTERNET}, "main: INTERNET/INSTALL must be flavor-only")
    removed = permissions(load("Prod"), removed=True)
    check({INSTALL, DELETE} <= removed, "Prod: must remove install and delete permissions")
    check({INSTALL, INTERNET} <= permissions(load("Git")), "Git: updater permissions missing")


def check_merged() -> None:
    def load(variant: str) -> ET.Element | None:
        base = WEAR / "build" / "intermediates" / "merged_manifests" / variant
        found = sorted(base.glob("*/AndroidManifest.xml"))
        check(bool(found), f"{variant}: merged manifest not found under {base}")
        return ET.parse(found[0]).getroot() if found else None

    prod, git = load("ProdRelease"), load("GitRelease")
    if prod is not None:
        check_app(prod, "ProdRelease")
        banned = permissions(prod) & {INSTALL, DELETE, INTERNET}
        check(not banned, f"ProdRelease: forbidden permissions {sorted(banned)}")
    if git is not None:
        check_app(git, "GitRelease")
        check({INSTALL, INTERNET} <= permissions(git), "GitRelease: updater permissions missing")


mode = sys.argv[1] if len(sys.argv) > 1 else "source"
{"source": check_source, "merged": check_merged}[mode]()
if errors:
    print("\n".join(errors))
    sys.exit(1)
print(f"manifest check ({mode}) passed")
