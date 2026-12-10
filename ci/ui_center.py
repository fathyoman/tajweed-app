#!/usr/bin/env python3
"""يطبع مركز أول عنصر في شجرة uiautomator نصه فيه النص المطلوب.

الاستخدام: python3 ci/ui_center.py /tmp/ui.xml "غامق"   ->  "540 1200"
"""
import re
import sys
import xml.etree.ElementTree as ET


def main():
    if len(sys.argv) < 3:
        return 0
    path, want = sys.argv[1], sys.argv[2]
    try:
        with open(path, encoding="utf-8", errors="replace") as f:
            tree = ET.fromstring(f.read())
    except Exception as e:
        sys.stderr.write("ui_center: cannot read dump: %s\n" % e)
        return 0
    for node in tree.iter("node"):
        text = node.get("text") or ""
        desc = node.get("content-desc") or ""
        if want not in text and want not in desc:
            continue
        m = re.match(r"\[(\d+),(\d+)\]\[(\d+),(\d+)\]", node.get("bounds") or "")
        if not m:
            continue
        x1, y1, x2, y2 = map(int, m.groups())
        print((x1 + x2) // 2, (y1 + y2) // 2)
        return 0
    return 0


if __name__ == "__main__":
    sys.exit(main())
