package com.shatteredpixel.shatteredpixeldungeon.items.artifacts;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicImmune;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MoveCount;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.Pushing;
import com.shatteredpixel.shatteredpixeldungeon.effects.TargetedCell;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.ShadowParticle;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfEnergy;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.Trap;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.CellSelector;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.Game;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;

import java.util.ArrayList;
import java.util.HashSet;

public class MagneticCrown extends Artifact {
    {
        image = ItemSpriteSheet.MAGNETIC_CROWN;
        levelCap = 10;
        exp = 0;
        charge = 3;
        chargeCap = 3;
        defaultAction = AC_ACTIVATE;
    }

    public static final String AC_ACTIVATE = "ACTIVATE";

    @Override
    public ArrayList<String> actions(Hero hero) {
        ArrayList<String> actions = super.actions(hero);
        if (isEquipped(hero) && charge > 0 && !cursed) {
            actions.add(AC_ACTIVATE);
        }
        return actions;
    }

    @Override
    public void execute(Hero hero, String action) {
        super.execute(hero, action);
        // 反魔法期间神器一律不可用（原版各神器的 execute 都有这一句）
        if (hero.buff(MagicImmune.class) != null) return;
        if (action.equals(AC_ACTIVATE)) {
            if (!isEquipped(hero)) {
                GLog.w(Messages.get(this, "no_equip"));
                return;
            }
            if (cursed) {
                GLog.w(Messages.get(this, "cursed"));
                return;
            }
            if (charge <= 0) {
                GLog.w(Messages.get(this, "no_charge"));
                return;
            }
            GameScene.selectCell(new DragSelector());
        }
    }

    @Override
    protected ArtifactBuff passiveBuff() {
        return new Recharge();
    }

    @Override
    public String desc() {
        String desc = Messages.get(this, "desc");
        if (isEquipped(Dungeon.hero)) {
            if (cursed) {
                desc += "\n\n" + Messages.get(this, "desc_cursed");
            } else {
                desc += "\n\n" + Messages.get(this, "desc_range", (int)(3 + level * 0.5f));
            }
        }
        return desc;
    }

    @Override
    public String name() {
        return Messages.get(this, "name");
    }

    static int pullDestination(Char ch, Ballistica trajectory) {
        // 普通门可通行但会挡住弹道，落在门上。遇到占位者或狭窄地形时只沿原路回退。
        for (int i = trajectory.dist; i > 0; i--) {
            int cell = trajectory.path.get(i);
            if ((Dungeon.level.passable[cell] || Dungeon.level.avoid[cell])
                    && Actor.findChar(cell) == null
                    && (!Char.hasProp(ch, Char.Property.LARGE) || Dungeon.level.openSpace[cell])) {
                return cell;
            }
        }
        return ch.pos;
    }

    public class DragSelector extends CellSelector.Listener {
        private final int range = (int)(3 + level * 0.5f);

        @Override
        public void onSelect(Integer target) {
            if (target == null || !Dungeon.level.insideMap(target)) return;

            int targetPos = target;
            int minDist = Integer.MAX_VALUE;
            Char nearest = null;

            Ballistica trajectory = null;
            for (Char ch : candidates()) {
                int dist = Dungeon.level.distance(targetPos, ch.pos);
                if (dist > range || dist > minDist) continue;
                Ballistica path = new Ballistica(ch.pos, targetPos, Ballistica.PROJECTILE);
                if (path.collisionPos != targetPos && Dungeon.level.solid[path.collisionPos]) continue;
                if (nearest == null || dist < minDist || getPriority(ch) > getPriority(nearest)) {
                    minDist = dist;
                    nearest = ch;
                    trajectory = path;
                }
            }

            if (nearest == null) {
                GLog.w(Messages.get(MagneticCrown.this, "no_target"));
                return;
            }

            int newPos = pullDestination(nearest, trajectory);

            if (newPos == nearest.pos) {
                GLog.w(Messages.get(MagneticCrown.this, "no_target"));
                return;
            }

            charge--;
            updateQuickslot();

            Invisibility.dispel(Dungeon.hero);
            Actor.addDelayed(new Pushing(nearest, nearest.pos, newPos), -1);
            nearest.pos = newPos;
            Trap trap = Dungeon.level.traps.get(newPos);
            boolean activeTrap = trap != null && trap.active && !trap.mcOnlyUpgrade;
            Dungeon.level.occupyCell(nearest);
            if (activeTrap) {
                trap.mcOnlyUpgrade = true;
                onTrapTriggered();
            }
            Dungeon.hero.spendAndNext(1f);

            CellEmitter.get(nearest.pos).burst(ShadowParticle.UP, 5);
            Sample.INSTANCE.play(Assets.Sounds.TELEPORT);
        }

        private ArrayList<Char> candidates() {
            ArrayList<Char> result = new ArrayList<>();
            boolean nearbyEnemy = false;
            for (Char ch : Actor.chars()) {
                if (!Dungeon.hero.fieldOfView[ch.pos] || Char.hasProp(ch, Char.Property.IMMOVABLE)
                        || Char.hasProp(ch, Char.Property.NPC)) continue;
                result.add(ch);
                if (ch.alignment == Char.Alignment.ENEMY
                        && Dungeon.level.distance(Dungeon.hero.pos, ch.pos) <= range) {
                    nearbyEnemy = true;
                }
            }
            if (nearbyEnemy) result.removeIf(ch -> ch.alignment != Char.Alignment.ENEMY);
            return result;
        }

        @Override
        public String prompt() {
            HashSet<Integer> marked = new HashSet<>();
            for (Char ch : candidates()) {
                int color = ch.alignment == Char.Alignment.ENEMY ? 0xff0000 : Window.RADISH;
                for (int i = 0; i < Dungeon.level.length(); i++) {
                    if (Dungeon.level.distance(ch.pos, i) == range && marked.add(i)) {
                        Game.scene().addToFront(new TargetedCell(i, color));
                    }
                }
            }
            return Messages.get(MagneticCrown.this, "prompt");
        }

        // 辅助方法：获取目标的优先级
        private int getPriority(Char ch) {
            if (ch.alignment == Char.Alignment.ENEMY) {
                return 3;  // 敌人优先级最高
            } else if (ch == Dungeon.hero) {
                return 2;  // 玩家次之
            } else if (ch.alignment == Char.Alignment.ALLY) {
                return 1;  // 友方优先级最低
            }
            return 0;
        }
    }

    public class Recharge extends ArtifactBuff {
        // 零头充能直接记在神器本身的 partialCharge 上（Artifact 负责存读档）。
        // 这里不能再声明一个同名字段：它会遮住神器的那个，零头就只活在这个不进存档的状态对象里，读档、穿脱即丢。

        @Override
        public boolean act() {
            if (charge < chargeCap && !cursed && target.buff(MagicImmune.class) == null) {
                float chargeToGain = 1f / (50f - level());

                chargeToGain *= RingOfEnergy.artifactChargeMultiplier(target);

                if (target.buff(MoveCount.class) != null) {
                    chargeToGain *= target.buff(MoveCount.class).chargeMultiplier(Dungeon.hero);
                }

                partialCharge += chargeToGain;

                while (partialCharge >= 1f) {
                    if (charge < chargeCap) {
                        charge++;
                        partialCharge -= 1f;
                    } else {
                        partialCharge = 0f;
                        break;
                    }
                }
            } else {
                partialCharge = 0f;
            }

            updateQuickslot();
            spend(TICK);
            return true;
        }
    }

    @Override
    public Item upgrade() {
        super.upgrade();
        chargeCap++;
        if (chargeCap > 10) chargeCap = 10;
        charge = chargeCap;
        return this;
    }

    public void onTrapTriggered() {
        if (!isEquipped(Dungeon.hero) || cursed) return;

        exp += 10;
        int expNeeded = (50 + 7 * level());

        while (exp >= expNeeded && level() < levelCap) {
            exp -= expNeeded;
            upgrade();
            GLog.p(Messages.get(this, "levelup"));
            expNeeded = (50 + 7 * level());
        }

        updateQuickslot();
    }

    private static final String CHARGE = "charge";
    private static final String CHARGECAP = "chargeCap";
    private static final String EXP = "exp";

    @Override
    public void storeInBundle(Bundle bundle) {
        super.storeInBundle(bundle);
        bundle.put(CHARGE, charge);
        bundle.put(CHARGECAP, chargeCap);
        bundle.put(EXP, exp);
    }

    @Override
    public void restoreFromBundle(Bundle bundle) {
        super.restoreFromBundle(bundle);
        charge = bundle.getInt(CHARGE);
        chargeCap = bundle.getInt(CHARGECAP);
        exp = bundle.getInt(EXP);
    }
}