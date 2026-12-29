package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.rogue.ShadowClone.ShadowAlly;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.MirrorImage;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.damage.WeaponDamageTypes;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.DriedRose;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.DriedRose.GhostHero;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.HolyDecree;
import com.watabou.utils.Bundle;
import rpdtest.H;
import rpdtest.Scenario;

public class RoseWeaponProc implements Scenario {
    public String describe() { return "幽灵、镜像与暗影分身借用圣宣时追加一次蝴蝶伤害"; }

    public static class Target extends Rat {
        int hits;
        Char source;
        @Override
        public void damage(DamageInfo info) {
            if (info.getType() == WeaponDamageTypes.PSYCHIC || info.getType() == WeaponDamageTypes.CORROSION) {
                hits++;
                source = info.getAttacker();
            }
            super.damage(info);
        }
    }

    public void run(H h) {
        Arena.start(h);
        DriedRose rose = h.give(new DriedRose());
        h.world("读入一把装在玫瑰上的圣宣", () -> {
            Bundle saved = new Bundle();
            rose.storeInBundle(saved);
            saved.put("weapon", new HolyDecree());
            rose.restoreFromBundle(saved);
            h.require(rose.ghostWeapon() instanceof HolyDecree, "幽灵确已装备圣宣");
            Dungeon.hero.belongings.weapon = new HolyDecree();
        });
        Target target = h.spawn(new Target(), Arena.c(12, 10));
        GhostHero ghost = h.spawn(new GhostHero(rose), Arena.c(11, 10));
        MirrorImage mirror = h.spawn(new MirrorImage(), Arena.c(12, 9));
        ShadowAlly clone = h.spawn(new ShadowAlly(), Arena.c(12, 11));
        h.world("命中后按实际攻击者结算，不重复触发", () -> {
            target.HT = target.HP = 500;
            mirror.duplicate(Dungeon.hero);
            strike(h, target, ghost, 1, "幽灵");
            strike(h, target, mirror, 1, "镜像");
            strike(h, target, clone, 0, "没有影刃");
            Dungeon.hero.talents.get(3).put(Talent.SHADOW_BLADE, 4);
            strike(h, target, clone, 1, "满级影刃");
        });
    }

    private void strike(H h, Target target, Char attacker, int extra, String label) {
        target.hits = 0;
        target.source = null;
        h.require(attacker.attack(target, 1, 9, Char.INFINITE_ACCURACY), label + "正常命中");
        h.check(target.hits == extra && (extra == 0 || target.source == attacker),
                label + "应有 " + extra + " 次附伤，实得 " + target.hits);
    }
}
