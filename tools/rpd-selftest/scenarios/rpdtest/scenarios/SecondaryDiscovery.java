package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.items.EquipableItem;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.SecondaryArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.secondary.BlackBelt;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfUpgrade;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.ShardOfOblivion;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.CursingTrap;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndInfoItem;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndUpgrade;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Reflection;
import com.watabou.utils.Signal;
import rpdtest.H;
import rpdtest.Scenario;

public class SecondaryDiscovery implements Scenario {
    public String describe() { return "未鉴定次甲、受击辨识、存读档、黏附与祛邪"; }

    public void run(H h) {
        Arena.start(h);
        BlackBelt belt = h.give(new BlackBelt());
        h.world("逐种比较未知的原品与强化品", () -> {
            for (Class<?> type : Generator.secondaryArmorClasses()) {
                SecondaryArmor a = (SecondaryArmor) Reflection.newInstance(type);
                String text = a.info();
                int gold = a.value();
                a.level(3);
                a.cursed = true;
                h.check(a.visiblyUpgraded() == 0 && a.buffedVisiblyUpgraded() == 0
                        && a.info().equals(text) && a.value() == gold, a.name() + " 未泄露升级或诅咒");
                a.identify(false);
                h.check(a.visiblyUpgraded() == 3 && !a.info().equals(text)
                        && a.value() == 2 * gold, a.name() + " 鉴定后按实际等级与诅咒显示");
            }
            boolean foundCursed = false, foundClean = false;
            for (int n = 0; n < 100; n++) {
                SecondaryArmor drop = Generator.randomSecondaryArmor();
                foundCursed |= drop.cursed;
                foundClean |= !drop.cursed;
            }
            h.check(foundCursed && foundClean, "普通掉落包括有无诅咒两种次甲");
            belt.level(2);
            belt.levelKnown = belt.cursedKnown = false;
            Dungeon.hero.belongings.armor = null;
            Dungeon.hero.belongings.weapon = null;
            GameScene.show(new WndInfoItem(belt));
        });
        h.frames(30);
        h.screenshot("unknown");
        h.closeWindows();
        h.world("查看升级预览", () -> GameScene.show(new WndUpgrade(new ScrollOfUpgrade(), belt, false)));
        h.frames(30);
        h.screenshot("upgrade");
        h.closeWindows();
        h.useAndWait(belt, EquipableItem.AC_EQUIP);
        h.world("已知诅咒状态，等级仍待鉴定", () -> {
            Hero hero = Dungeon.hero;
            h.check(belt.cursedKnown && !belt.levelKnown && belt.visiblyUpgraded() == 0
                    && belt.DRMax() == 3, "实际生效，显示仍未知");
            CursingTrap.curse(hero);
            h.check(belt.cursed && belt.cursedKnown && !belt.doUnequip(hero, true, false), "陷阱可黏住次甲");
            hero.belongings.uncurseEquipped();
            h.check(!belt.cursed && !belt.levelKnown, "祛邪不揭示等级");
            for (int n = 0; n < 12; n++) hero.defenseProc(new Rat(), 1);
            h.check(!belt.levelKnown, "缺经验时仅积累前一半进度");
            belt.onHeroGainExp(0.45f, hero);
            for (int n = 0; n < 5; n++) hero.defenseProc(new Rat(), 1);
            h.check(!belt.levelKnown, "尚差半点进度");
        });
        h.saveAndReload();
        h.world("读档延续未满一点的进度", () -> {
            Hero hero = Dungeon.hero;
            SecondaryArmor worn = hero.belongings.secondaryArmor();
            hero.defenseProc(new Rat(), 1);
            h.check(!worn.levelKnown, "读档不取整也不补充可用进度");
            worn.onHeroGainExp(.05f, hero);
            hero.defenseProc(new Rat(), 1);
            h.check(worn.isIdentified() && worn.visiblyUpgraded() == 2, "获得足够经验再受击会鉴定");
            GameScene.show(new WndInfoItem(worn));
        });
        h.frames(30);
        h.screenshot("known");
        h.closeWindows();
        ShardOfOblivion shard = h.give(new ShardOfOblivion());
        h.world("遗忘碎片保留鉴定、计入掉落，主动鉴定尊重天赋和诅咒", () -> {
            Hero hero = Dungeon.hero;
            hero.belongings.ring = null;
            hero.belongings.misc = null;
            BlackBelt next = new BlackBelt();
            hero.belongings.secondaryArmor = next;
            h.check(ShardOfOblivion.lootChanceMultiplier(0) == 1.125f, "只有次甲未知也计一次");
            for (int rank = 1; rank <= 2; rank++) {
                hero.talents.get(0).put(Talent.MENTAL_TELEPATHY, rank);
                Talent.onItemEquipped(hero, next);
                h.check(!next.isIdentified(), "心灵感应 +" + rank + " 不绕过碎片");
            }
            shard.execute(hero, ShardOfOblivion.AC_IDENTIFY);
            next.cursed = true;
            ShardOfOblivion.identifySelector.onSelect(next);
            h.check(!next.isIdentified(), "心灵感应不鉴定诅咒次甲");
            next.cursed = false;
            ShardOfOblivion.identifySelector.onSelect(next);
            h.check(next.isIdentified() && ShardOfOblivion.lootChanceMultiplier(0) == 1f,
                    "心灵感应可手动鉴定，鉴定后不再增加掉落");
            hero.talents.get(0).put(Talent.MENTAL_TELEPATHY, 0);
        });
        h.closeWindows();
        h.world("兵师直觉跨过剩余的一点进度", () -> {
            Hero hero = Dungeon.hero;
            hero.talents.get(0).put(Talent.ARMSMASTERS_INTUITION, 1);
            BlackBelt fresh = new BlackBelt();
            hero.belongings.secondaryArmor = fresh;
            int[] notices = {0};
            Signal.Listener<String> log = line -> {
                if (line != null && line.contains(fresh.name())) notices[0]++;
                return false;
            };
            GLog.update.add(log);
            try {
                for (int n = 0; n < 3; n++) fresh.onHit(hero);
                fresh.onHeroGainExp(.25f, hero);
                for (int n = 0; n < 2; n++) fresh.onHit(hero);
                h.check(!fresh.readyToIdentify() && notices[0] == 0, "最后一点前未就绪");
                fresh.onHeroGainExp(.1f, hero);
                for (int n = 0; n < 3; n++) fresh.onHit(hero);
                h.check(fresh.readyToIdentify() && !fresh.isIdentified() && notices[0] == 1,
                        "扣两点跨过零，只提示就绪一次，实际 " + notices[0]);
            } finally {
                GLog.update.remove(log);
            }
        });
    }
}
