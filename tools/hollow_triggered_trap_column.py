# -*- coding: utf-8 -*-
"""重做 terrain_features.png 陷阱区第 9 列（已触发 / BLACK 列）。

背景：terrain_features.png 是 256x128、每格 16x16；左边 9 列 x 7 行是陷阱区。
  - 列 = 颜色（0..8），行 = 形状（0..6）
  - 陷阱激活时取 color 列；已触发时固定取第 9 列（Trap.BLACK = 8）
  见 TerrainFeaturesTilemap.getTileVisual()

历史问题：第 9 列一度被别的行裁切覆盖，形状和陷阱对不上；后来那版又是
「深灰棋盘格底 + 黑图案」的实心方块，触发后地上留一整块带背景的灰印。

本脚本做两件事，只动第 9 列：
  1) 用形状源（默认 b53b07c37 之前那版 = 与彩色列一一对应的原版第 9 列）
     覆盖目标图第 9 列，保证形状与陷阱一致；
  2) 把底色（棋盘格灰）整片挖空，图案像素压成统一的焦黑留痕。

留痕颜色必须是接近纯黑（而不是中灰）：16px 一格在手机上只有指甲盖大，
中灰半透明的轮廓和地面明度太接近，看着就像「没变」。焦黑印子才读得出
「这个陷阱已经用掉了」。

用法：
  python tools/hollow_triggered_trap_column.py <形状源图> [目标图]
  目标图缺省为当前资产。
"""
import os
import shutil
import sys
import tempfile

from PIL import Image

DST = r'core/src/main/assets/environment/terrain_features.png'
TILE = 16
COL = 8            # 第 9 列（已触发）
ROWS = range(7)
BG_THRESHOLD = 60              # 亮度 >= 60 视为背景棋盘格，< 60 视为图案
INK = (22, 18, 14, 232)        # 图案统一压成焦黑（略透一点，留下地面纹理）


def hollow_triggered_tile(tile):
    out = tile.copy()
    px = out.load()
    for y in range(TILE):
        for x in range(TILE):
            r, g, b, a = px[x, y]
            if a == 0:
                continue
            if max(r, g, b) >= BG_THRESHOLD:
                px[x, y] = (0, 0, 0, 0)          # 底色挖空
            else:
                px[x, y] = INK                   # 图案留痕
    return out


def main():
    if len(sys.argv) < 2:
        print('usage: hollow_triggered_trap_column.py <shape-source.png> [dest.png]')
        sys.exit(2)
    shape_src = sys.argv[1]
    dst = sys.argv[2] if len(sys.argv) > 2 else DST

    src = Image.open(shape_src).convert('RGBA')
    im = Image.open(dst).convert('RGBA')
    assert src.size[:2] == im.size[:2] == (256, 128), (src.size, im.size)

    bak = os.path.join(tempfile.gettempdir(), 'terrain_features_before.png')
    shutil.copy2(dst, bak)

    changed = 0
    for r in ROWS:
        box = (COL * TILE, r * TILE, (COL + 1) * TILE, (r + 1) * TILE)
        shape_tile = src.crop(box)
        if shape_tile.getchannel('A').getextrema()[1] == 0:
            continue
        im.paste(hollow_triggered_tile(shape_tile), (COL * TILE, r * TILE))
        changed += 1

    im.save(dst)
    print('rewritten triggered tiles:', changed)
    print('backup:', bak)


if __name__ == '__main__':
    main()
