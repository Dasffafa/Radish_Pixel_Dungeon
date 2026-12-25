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
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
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

    private static final int CURSE_INTERVAL = 30;
    private int curseTurns;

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
                desc += "\n\n" + Messages.get(this, "desc_cursed", CURSE_INTERVAL);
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
            if (!Dungeon.hero.fieldOfView[target]) {
                GLog.w(Messages.get(MagneticCrown.this, "not_visible"));
                return;
            }

            int targetPos = target;
            float minDist = Float.POSITIVE_INFINITY;
            Char nearest = null;

            Ballistica trajectory = null;
            for (Char ch : candidates()) {
                // 范围与预览都按方格数，范围内按到落点的直线距离排序。
                if (Dungeon.level.distance(targetPos, ch.pos) > range) continue;
                float dist = Dungeon.level.trueDistance(targetPos, ch.pos);
                if (dist > minDist) continue;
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
            boolean activeTrap = !nearest.flying && trap != null && trap.active && !trap.mcOnlyUpgrade;
            boolean pit = !nearest.flying && Dungeon.level.pit[newPos];
            // 普通怪物走动时会略过暗陷阱。只揭开被拖到脚下的陷阱，交给落地流程结算一次。
            // 英雄需要保留暗陷阱状态，供警觉天赋判断。
            if (!(nearest instanceof Hero) && !nearest.flying && trap != null && trap.active
                    && Dungeon.level.map[newPos] == Terrain.SECRET_TRAP) {
                Dungeon.level.discover(newPos);
            }
            Dungeon.level.occupyCell(nearest);
            if (activeTrap) trap.mcOnlyUpgrade = true;
            gainExperience(activeTrap ? 15 : pit ? 9 : 3);
            Dungeon.hero.spendAndNext(1f);

            CellEmitter.get(nearest.pos).burst(ShadowParticle.UP, 5);
            Sample.INSTANCE.play(Assets.Sounds.TELEPORT);
        }

        private ArrayList<Char> candidates() {
            ArrayList<Char> result = new ArrayList<>();
            for (Char ch : Actor.chars()) {
                if (!Dungeon.hero.fieldOfView[ch.pos] || Char.hasProp(ch, Char.Property.IMMOVABLE)
                        || Char.hasProp(ch, Char.Property.NPC)) continue;
                result.add(ch);
            }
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

        private int getPriority(Char ch) {
            if (ch.alignment == Char.Alignment.ALLY) return 2;
            if (ch.alignment == Char.Alignment.ENEMY) return 1;
            return 0;
        }
    }

    @Override
    public void charge(Hero target, float amount) {
        addCharge(target, 0.25f * amount);
    }

    private void addCharge(Hero hero, float amount) {
        if (charge >= chargeCap || cursed || amount <= 0 || hero.buff(MagicImmune.class) != null) return;
        amount *= RingOfEnergy.artifactChargeMultiplier(hero);
        MoveCount moves = hero.buff(MoveCount.class);
        if (moves != null) amount *= moves.chargeMultiplier(hero);
        partialCharge += amount;
        while (partialCharge >= 1f && charge < chargeCap) {
            charge++;
            partialCharge -= 1f;
        }
        if (charge == chargeCap) partialCharge = 0f;
        updateQuickslot();
    }

    private void triggerTraps(Hero hero) {
        Level level = Dungeon.level;
        if (level == null || level.heroFOV == null) return;

        // 陷阱可能传送英雄，或在连锁反应中替换其他陷阱。只处理这一刻视野里的原陷阱。
        ArrayList<Trap> visible = new ArrayList<>();
        for (Trap trap : level.traps.valueList()) {
            if (trap.active && level.insideMap(trap.pos) && level.heroFOV[trap.pos]) visible.add(trap);
        }
        if (visible.isEmpty()) return;

        GLog.w(Messages.get(this, "pulse"));
        for (Trap trap : visible) {
            if (Dungeon.level != level || Dungeon.hero != hero || !hero.isAlive()) break;
            if (!trap.active || level.traps.get(trap.pos) != trap) continue;
            int tile = level.map[trap.pos];
            if (tile == Terrain.TRAP || tile == Terrain.SECRET_TRAP) level.pressCell(trap.pos);
        }
    }

    public class Recharge extends ArtifactBuff {
        @Override
        public boolean act() {
            if (target instanceof Hero) {
                Hero hero = (Hero) target;
                if (!cursed) {
                    curseTurns = 0;
                    addCharge(hero, 1f / (50f - level()));
                } else if (isCursed() && hero == Dungeon.hero && hero.isAlive() && isEquipped(hero)
                        && ++curseTurns >= CURSE_INTERVAL) {
                    curseTurns = 0;
                    triggerTraps(hero);
                }
            }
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
        partialCharge = 0f;
        return this;
    }

    private void gainExperience(int amount) {
        if (!isEquipped(Dungeon.hero) || cursed) return;

        exp += amount;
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
    private static final String CURSE_TURNS = "curse_turns";

    @Override
    public void storeInBundle(Bundle bundle) {
        super.storeInBundle(bundle);
        bundle.put(CHARGE, charge);
        bundle.put(CHARGECAP, chargeCap);
        bundle.put(EXP, exp);
        bundle.put(CURSE_TURNS, curseTurns);
    }

    @Override
    public void restoreFromBundle(Bundle bundle) {
        super.restoreFromBundle(bundle);
        charge = bundle.getInt(CHARGE);
        chargeCap = bundle.getInt(CHARGECAP);
        exp = bundle.getInt(EXP);
        curseTurns = bundle.getInt(CURSE_TURNS);
    }
}