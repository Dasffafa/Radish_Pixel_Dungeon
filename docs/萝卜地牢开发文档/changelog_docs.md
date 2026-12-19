# Changelog 撰写指南

> 状态：📖 指南。

## 概述

本项目的 changelog（改动日志）由 Java 代码驱动，运行时会渲染成主菜单的「Changes」界面。**萝卜地牢专属的改动不写进原版版本文件，而是放在独立的 `rapd/` 子目录中**。

## 文件位置

```
core/src/main/java/com/shatteredpixel/shatteredpixeldungeon/ui/changelist/
├── ChangeButton.java      // 单条改动按钮
├── ChangeInfo.java        // 版本分组信息
├── ChangesWindow.java
├── rapd/                  // ★ 萝卜地牢专属改动放这里
│   ├── RA_v0_3_X_Changes.java
│   ├── RA_v0_4_X_Changes.java
│   ├── ...
│   ├── RA_v0_8_X_Changes.java
│   └── RA_v0_9_X_Changes.java
├── v0_1_X_Changes.java    // 原版版本文件（萝卜地牢不直接改动）
└── ...
```

## 从 0.9.0 起新增一版公告

- 萝卜公告的实际入口是 `scenes/NewChangesScene.java`。新系列的 `addAllChanges` 注册在旧系列之前。版本标题取根目录 `build.gradle` 的三段版本号，保留构建配置中的底包后缀。
- 主菜单、升级欢迎页及更新弹窗的“改动”都应打开萝卜公告。破碎的历史公告从列表顶端的 SHPD 入口进入。跨系列换欢迎文案时，同步 `WelcomeScene` 的公告版本门槛，不要调整排行榜迁移版本。
- 每次发新测试版时递增版本号与 `appVersionCode`，单独列出本次改动。通过复核的同一版本转正式时沿用其版本号。
- 参照 `RA_v0_9_X_Changes`，为各版本的分组、标题和正文使用不同的消息前缀。中英文写入 `messages/scenes/scenes_zh.properties` 和 `scenes.properties`。正文从 `_1` 起逐页编号，页数与 `entry` 最后一个参数一致。
- 竖屏列表每行两个分组，每组可放四个 16 像素图标。多页内容会显示罗马数字页签，宽屏双栏模式下按段落显示。用 `RadishChanges` 核对两种语言和竖屏窗口，再从主菜单打开公告实测。

## 校对破碎地牢历史公告

- 从萝卜公告顶部进入破碎公告。七个版本页由 `ShatteredChanges.forPage` 组装，保留原版 `v*_X_Changes.java` 中的顺序和分页。中文详情只在打开破碎公告时加载，位置是 `core/src/main/assets/messages/scenes/shattered_zh.properties`。
- 以 `v2.0.g1.b2.title` 为例，版本号取主标题原文，保留早期版本的大写 `X`。主标题这一行是 `g0`，其后的小分组从 `g1` 开始。每组图标从左到右从 `b1` 开始。标题用 `.title`，第几页正文就用 `.1`、`.2` 等后缀。缺标题或缺任一页时，整条沿用原文。
- v0.8.0 的 `g2.b4` 在电脑上介绍键鼠操作，在手机上介绍更新提醒。手机专用键在图标编号后加 `.mobile`，例如 `v0.8.0.g2.b4.mobile.title`。更新旧版内容时对照两端，避免后面的图标错位。
- 用 `ShatteredHistory` 在竖屏核对条目数、正文、页签、长文滑动和关闭手势，用 `HistoryPanel` 核对宽屏分栏。手机上还要点开更新提醒，确认没有误用电脑文案。

## 萝卜地牢版本文件的组织方式

每个 `RA_v0_X_X_Changes.java` 代表一个 0.x 版本系列。文件内通过 `addAllChanges` 依次调用各子版本方法：

```java
package com.shatteredpixel.shatteredpixeldungeon.ui.changelist.rapd;

import com.shatteredpixel.shatteredpixeldungeon.scenes.ChangesScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.changelist.ChangeButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.changelist.ChangeInfo;
import com.shatteredpixel.shatteredpixeldungeon.ui.Icons;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.watabou.noosa.Image;
import java.util.ArrayList;

public class RA_v0_8_X_Changes {
    public static void addAllChanges(ArrayList<ChangeInfo> changeInfos) {
        add_v08_3_Changes(changeInfos);
        add_v08_2_Changes(changeInfos);
        add_v08_1_Changes(changeInfos);
        add_v08_0_Changes(changeInfos);
    }

    public static void add_v08_3_Changes(ArrayList<ChangeInfo> changeInfos) {
        // 主版本标题
        ChangeInfo changes = new ChangeInfo("v0.8.3", true, "");
        changes.hardlight(Window.TITLE_COLOR);
        changeInfos.add(changes);

        // 分组标题（如"新内容"）
        changes = new ChangeInfo(Messages.get(ChangesScene.class, "new"), false, null);
        changes.hardlight(Window.TITLE_COLOR);
        changeInfos.add(changes);

        // 单条改动
        changes.addButton(new ChangeButton(
            new TalentIcon(Talent.SCHOOL_FIRE),
            "骰子法师学派系统",
            "骰子法师的法术体系全面重做为学派系统！\n\n" +
            "_-_ 新增火焰、刀刃等十大学派\n" +
            "_-_ 每个学派投入点数逐级习得对应法术"
        ));
    }
}
```

## 添加新条目的步骤

1. **找到版本文件**：在 `rapd/` 下找到对应版本系列的 `RA_v0_X_X_Changes.java`（如 0.8.x → `RA_v0_8_X_Changes.java`）。
2. **确保 `addAllChanges` 调用了对应子版本方法**：若无对应子版本方法（如 `add_v08_3_Changes`），先新增一个，并在 `addAllChanges` 中加入调用。
3. **在子版本方法内添加内容**：
   - 用 `new ChangeInfo("vX.X.X", true, "")` 添加主版本标题（`true` = 主标题）。
   - 用 `new ChangeInfo(Messages.get(ChangesScene.class, "new"/"changes"/...), false, null)` 添加分组（`false` = 子标题）。
   - 用 `changes.addButton(new ChangeButton(icon, "标题", "内容"))` 添加单条改动。

## ChangeButton 参数

```java
// 使用物品的名称和图标，正文为单页
new ChangeButton(Item item, String message)

// 用自定义 Image 图标
new ChangeButton(Image icon, String title, String... messages)
```

### 常用图标

- 物品：`new ItemSprite(ItemSpriteSheet.你的物品)`
- 天赋：`new TalentIcon(Talent.你的天赋)`
- UI：`Icons.get(Icons.SHPX)`、`Icons.get(Icons.BUFFS)`、`Icons.get(Icons.PREFS)`、`Icons.get(Icons.TALENT)`
- 精灵：`new HeroSprite()`、`new GhostSprite()`、`new ShopkeeperSprite()`

## 文本格式（Markdown 子集）

| 语法 | 效果 | 示例 |
|-----|------|------|
| `_文字_` | 高亮 | `_斩舰刀_` |
| `\n` | 换行 | `"第一行\n第二行"` |
| `_-_ 列表` | 列表项 | `"_-_ 改动 1\n_-_ 改动 2"` |

### 颜色设置

```java
changes.hardlight(Window.TITLE_COLOR);  // 标题颜色
changes.hardlight(CharSprite.WARNING);  // 分组强调色
changes.hardlight(0xFF6644);            // 自定义颜色
```

## 分组标题（ChangesScene）

用 `Messages.get(ChangesScene.class, "key")` 引用预定义分组，常用 key：

- `new` — 新内容
- `changes` — 改动/平衡性调整
- `bugfixes` — Bug 修复（如存在）

> 具体有哪些 key 以 `ChangesScene` 的消息文件为准，可查看 `assets/messages/scenes/scenes_zh.properties` 和 `scenes.properties`。

## 注意事项

1. **版本号**：必须与 `appVersionName` 一致。
2. **文本**：保持简洁，支持 `\n` 与 `_-_` 列表。
3. **多语言**：UI 文案用 `Messages.get()`，避免硬编码。
4. **验证**：添加后运行游戏查看主菜单「Changes」界面是否正常显示。
