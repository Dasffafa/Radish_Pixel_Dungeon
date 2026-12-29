package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicImmune;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.TacticalThrowTalen4Battlemage;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.Artifact;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfDisintegration;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MagesStaff;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.ThrowingStone;
import rpdtest.H;
import rpdtest.Scenario;

public class TacticalThrow implements Scenario {
    public String describe() { return "战术投掷只借用手持魔杖，充能按等级，蓄能打击留给近战"; }

    private static class Meter extends Artifact {
        float charged;
        @Override
        public void charge(Hero target, float amount) { charged += amount; }
    }

    public void run(H h) {
        Arena.start(h);
        MagesStaff staff = h.give(new MagesStaff(new WandOfDisintegration()));
        Rat rat = Arena.dummy(h, Arena.c(11, 10));
        h.world("穿透、神器充能和真正的主手", () -> {
            Hero hero = Dungeon.hero;
            hero.subClass = HeroSubClasses.BATTLEMAGE;
            hero.talents.get(2).put(Talent.MYSTICAL_CHARGE, 3);
            hero.talents.get(2).put(Talent.EMPOWERED_STRIKE, 3);
            hero.talents.get(2).put(Talent.WAR_THROW, 3);
            ThrowingStone ammo = new ThrowingStone();
            Meter meter = new Meter();
            meter.new ArtifactBuff().attachTo(hero);
            int beyond = Arena.c(13, 10);
            h.check(ammo.throwPos(hero, beyond) == rat.pos, "背包里的解离杖不能穿透目标");
            ammo.proc(hero, rat, 3);
            h.check(meter.charged == 0, "背包里的杖不能充能");
            staff.detach(hero.belongings.backpack);
            hero.belongings.setWeapon(staff);
            hero.belongings.thrownWeapon = ammo;
            h.check(ammo.throwPos(hero, beyond) == beyond, "实际手持解离杖时投掷仍可穿透");
            Buff.prolong(hero, Talent.EmpoweredStrikeTracker.class, 10f);
            for (int n = 1; n <= 3; n++) {
                hero.talents.get(2).put(Talent.WAR_THROW, n);
                int last = Arena.c(11 + n, 10);
                h.check(ammo.throwPos(hero, last) == last
                        && ammo.throwPos(hero, Arena.c(12 + n, 10)) == rat.pos,
                        "解离穿透上限 " + (1 + n) + " 格");
                float factor = TacticalThrowTalen4Battlemage.procChanceMultiplier(hero);
                h.check(Math.abs(factor - n / 3f) < .001f, "杖芯倍率 " + n + " 级，实际 " + factor);
                meter.charged = 0;
                ammo.proc(hero, rat, 3);
                h.check(Math.abs(meter.charged - n * .5f) < .001f, "充能 " + n + " 级，实际 " + meter.charged);
            }
            hero.talents.get(2).put(Talent.WAR_THROW, 1);
            ammo.enchant(new com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Projecting());
            h.check(ammo.throwPos(hero, Arena.c(14, 10)) == Arena.c(14, 10), "本身有索敌时不缩短射程");
            ammo.enchant(null);
            hero.talents.get(2).put(Talent.WAR_THROW, 3);
            h.check(hero.buff(Talent.EmpoweredStrikeTracker.class) != null, "蓄能打击仍在");
            Buff.prolong(hero, MagicImmune.class, 3f);
            meter.charged = 0;
            ammo.proc(hero, rat, 3);
            h.check(ammo.throwPos(hero, beyond) == rat.pos && meter.charged == 0, "魔免不借用杖芯和充能");
            Buff.detach(hero, MagicImmune.class);
            hero.belongings.thrownWeapon = null;
            staff.proc(hero, rat, 3);
            h.check(hero.buff(Talent.EmpoweredStrikeTracker.class) == null && meter.charged == 1.5f,
                    "近战仍消耗蓄能打击，并按原值充能");
        });
    }
}
