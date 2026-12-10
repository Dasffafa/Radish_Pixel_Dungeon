# -*- coding: utf-8 -*-
"""给 terrain_features.png 追加「已触发」的专属贴图（同一陷阱自己黑掉的样子）。

背景：图集 256x128、每格 16x16；左上 9 列 x 7 行是陷阱区（列=颜色 0..8，行=形状 0..6）。
  - 陷阱可点时取 (color + shape*16)
  - 已触发时原版固定取第 9 列（Trap.BLACK=8），也就是所有陷阱共用一个灰印，
    打过的警报陷阱和燃烧陷阱踩完长得一模一样 —— 这不是我们想要的。

本脚本把图集加高到 256x256，在第 8 行起（y=128）追加一整块 9 列 x 7 行的
「已触发」贴图：每一格都是原格自己的图案压黑，形状/细节不变，只是颜色烧黑。
代码侧用 USED_BASE(=8*16=128) 定位，见 TerrainFeaturesTilemap。

第 7 行（y=112）是植物，第 0~5 行右侧是草地，都不能动；第 15 行留空。

用法：
  python tools/triggered_trap_tiles.py [目标图]
  目标图缺省为当前资产；脚本可重复执行（每次从当前图源格重新生成）。
"""
import sys

from PIL import Image

DST = r'core/src/main/assets/environment/terrain_features.png'
TILE = 16
COLS = 9          # 颜色 0..8
ROWS = 7          # 形状 0..6
SRC_H = 128       # 原有内容高度（陷阱区 + 植物行）
USED_Y = SRC_H    # 已触发区块起始 y（= 第 8 行）
OUT_H = 256       # 加高到 16x16 格，仍为 2 的幂

# 压黑参数：亮度先压到 lum*0.20，再整体抬到焦炭色，保留一点原有明暗层次
CHARCOAL = (18, 16, 14)
LUM_SCALE = 0.20


def scorch(tile):
    out = Image.new('RGBA', tile.size, (0, 0, 0, 0))
    src = tile.load()
    dst = out.load()
    for y in range(TILE):
        for x in range(TILE):
            r, g, b, a = src[x, y]
            if a == 0:
                continue
            lum = 0.299 * r + 0.587 * g + 0.114 * b
            k = lum * LUM_SCALE
            dst[x, y] = (
                min(255, int(CHARCOAL[0] + k)),
                min(255, int(CHARCOAL[1] + k)),
                min(255, int(CHARCOAL[2] + k)),
                a,
            )
    return out


def main():
    dst = sys.argv[1] if len(sys.argv) > 1 else DST
    im = Image.open(dst).convert('RGBA')
    if im.height < SRC_H:
        raise SystemExit('unexpected texture: %s' % (im.size,))

    # 原有内容整幅照搬（陷阱区 + 植物行 + 右侧草地列），不能只裁前 9 列
    base = im.crop((0, 0, im.width, SRC_H))
    out = Image.new('RGBA', (im.width, OUT_H), (0, 0, 0, 0))
    out.paste(base, (0, 0))

    written = 0
    for shape in range(ROWS):
        for color in range(COLS):
            box = (color * TILE, shape * TILE,
                   color * TILE + TILE, shape * TILE + TILE)
            src_tile = im.crop(box)
            # 颜色 8（BLACK）本身就是「已触发/装饰」列，保持原样，不再二次压黑
            tile = src_tile if color == 8 else scorch(src_tile)
            out.paste(tile, (color * TILE, USED_Y + shape * TILE))
            written += 1

    out.save(dst)
    print('used tiles written:', written)
    print('texture size:', out.size)
    print('used base index:', USED_Y // TILE * 16)


if __name__ == '__main__':
    main()
