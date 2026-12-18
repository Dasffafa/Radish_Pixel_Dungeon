# -*- coding: utf-8 -*-
"""核对中英文次要护甲效果说明的格式参数与 effectArgs() 的元素个数。"""
import re
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1] / "core/src/main"
PKG = ROOT / "java/com/shatteredpixel/shatteredpixeldungeon/items/armor/secondary"
PROPS = ROOT / "assets/messages/items"


def placeholders(text):
    # 先消耗 %% 本身，否则 %d%% 和 20%% 后面的正文可能被误计。
    tokens = re.findall(r"%(?:%|(?:\d+\$)?\d*(?:\.\d+)?[dfs])", text)
    implicit = highest = 0
    for token in tokens:
        if token == "%%":
            continue
        if "$" in token:
            highest = max(highest, int(token[1:token.index("$")]))
        else:
            implicit += 1
    return max(implicit, highest)


def arg_count(src):
    method = re.search(r"\beffectArgs\s*\(\s*\)\s*\{", src)
    if not method:
        return 0  # 继承 SecondaryArmor 的空数组
    body = src[method.end():]
    if re.match(r"\s*return\s+new\s+Object\s*\[\s*0\s*\]\s*;", body):
        return 0
    array = re.match(r"\s*return\s+new\s+Object\s*\[\s*\]\s*\{(.*?)\}\s*;", body, re.S)
    if not array:
        raise ValueError("无法解析 effectArgs() 的返回值")
    args = array.group(1).strip().rstrip(",").strip()
    if not args:
        return 0
    # 函数调用内部的逗号不分隔数组元素。
    depth = 0
    count = 1
    for char in args:
        if char == "(":
            depth += 1
        elif char == ")":
            depth -= 1
        elif char == "," and depth == 0:
            count += 1
    return count


def main():
    args = {}
    for path in sorted(PKG.glob("*.java")):
        try:
            args[path.stem.lower()] = arg_count(path.read_text(encoding="utf-8"))
        except ValueError as error:
            raise SystemExit(f"{path.name} {error}") from error

    errors = 0
    for path in (PROPS / "items.properties", PROPS / "items_zh.properties"):
        descriptions = dict(re.findall(r"^items\.armor\.secondary\.(\w+)\.effect_desc=(.*)$",
                                       path.read_text(encoding="utf-8"), re.M))
        for name, actual in args.items():
            expected = placeholders(descriptions[name]) if name in descriptions else None
            if actual != expected:
                errors += 1
                print(f"{path.name}  {name}  args={actual}  desc={expected}  MISMATCH")
        print(f"{path.name}  checked={len(args)}")
    print(f"MISMATCH={errors}")
    return int(errors != 0)


if __name__ == "__main__":
    raise SystemExit(main())
