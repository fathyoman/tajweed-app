#!/usr/bin/env python3
"""بوابة المانيفست: كل Activity/Service/Application في الكود لازم تكون متسجلة في AndroidManifest.xml.

السبب: ExamActivity اتكتبت واتبنى البناء نجح، والتطبيق كان هيكراش أول ما يفتحها
لأنها ما كانتش متسجلة. الفحص ده بيفشل البناء قبل ما يوصل أي APK.

الاستخدام:  python3 ci/check_manifest.py
"""
import os
import re
import sys

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SRC = os.path.join(ROOT, "app", "src", "main", "java")
MANIFEST = os.path.join(ROOT, "app", "src", "main", "AndroidManifest.xml")

# أنواع لازم تتسجل في المانيفست
REGISTERED_KINDS = ("Activity", "Service", "Application", "BroadcastReceiver", "ContentProvider")

CLASS_RE = re.compile(
    r"^\s*(?:public\s+|final\s+|abstract\s+)*class\s+(\w+)\s+extends\s+([\w.]+)",
    re.MULTILINE,
)


def manifest_entries():
    with open(MANIFEST, encoding="utf-8") as f:
        text = f.read()
    names = set()
    for m in re.finditer(r'android:name\s*=\s*"([^"]+)"', text):
        v = m.group(1)
        names.add(v.lstrip("."))
        names.add(v)
    return names, text


def main():
    entries, text = manifest_entries()
    package = re.search(r'package\s*=\s*"([^"]+)"', text)
    pkg = package.group(1) if package else ""

    missing = []
    checked = 0
    for dirpath, _, files in os.walk(SRC):
        for fn in files:
            if not fn.endswith(".java"):
                continue
            path = os.path.join(dirpath, fn)
            with open(path, encoding="utf-8") as f:
                src = f.read()
            for m in CLASS_RE.finditer(src):
                name, parent = m.group(1), m.group(2)
                line_start = src.rfind("\n", 0, m.start()) + 1
                decl = src[line_start:src.find("{", m.start())]
                if "abstract" in decl:
                    continue  # القاعدة المجردة مش بتتسجل
                parent_simple = parent.split(".")[-1]
                kind = None
                for k in REGISTERED_KINDS:
                    if parent_simple == k or parent_simple.endswith(k):
                        kind = k
                        break
                if kind is None:
                    continue
                checked += 1
                if name not in entries and (pkg + "." + name) not in entries:
                    missing.append((kind, name, os.path.relpath(path, ROOT)))

    print("manifest check: %d component(s) in code" % checked)
    if missing:
        print("FAIL: these components are not registered in AndroidManifest.xml:")
        for kind, name, path in missing:
            print("  - %s %s  (%s)" % (kind, name, path))
        return 1
    print("manifest check: every component is registered")
    return 0


if __name__ == "__main__":
    sys.exit(main())
