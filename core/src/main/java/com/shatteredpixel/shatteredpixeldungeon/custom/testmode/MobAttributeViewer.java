package com.shatteredpixel.shatteredpixeldungeon.custom.testmode;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon;
import com.shatteredpixel.shatteredpixeldungeon.custom.messages.M;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.CellSelector;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.shatteredpixel.shatteredpixeldungeon.ui.HealthBar;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndTitledMessage;
import com.watabou.noosa.ui.Component;
import com.watabou.utils.Reflection;

import java.util.ArrayList;

public class MobAttributeViewer extends TestItem{
    {
        image = ItemSpriteSheet.WAND_MAGIC_MISSILE;
        defaultAction = AC_INSPECT;
    }

    private static final String AC_INSPECT = "inspect";

    private CellSelector.Listener selector = new CellSelector.Listener() {
        @Override
        public void onSelect(Integer cell) {
            if(cell == null) return;
            Char ch = Actor.findChar(cell);
            if(ch == null){
                GLog.w(M.L(MobAttributeViewer.class, "no_char"));
            }else{
                String desc = "";
                if(ch instanceof Mob){
                    desc += ((Mob) ch).description();
                }
                desc += "\n\n";
                desc += M.L(MobAttributeViewer.class, "health", ch.HP, ch.HT);
                desc += "\n";

                int tries = 500;

                int[] damage = new int[tries];
                for (int i = 0; i < tries; ++i) {
                    damage[i] = displayedDamageRoll(ch);
                }
                float variance = 0f;
                float average = 0f;
                for (int i = 0; i < tries; ++i) {
                    average += damage[i];
                }
                average /= tries;
                for (int i = 0; i < tries; ++i) {
                    variance += (damage[i] - average) * (damage[i] - average);
                }
                variance = (float) Math.sqrt(variance/tries);
                desc += M.L(MobAttributeViewer.class, "damage", average, variance);
                desc += "\n";

                int[] defense = new int[tries];
                for (int i = 0; i < tries; ++i) {
                    defense[i] = ch.drRoll();
                }
                variance = 0f;
                average = 0f;
                for (int i = 0; i < tries; ++i) {
                    average += defense[i];
                }
                average /= tries;
                for (int i = 0; i < tries; ++i) {
                    variance += (defense[i] - average) * (defense[i] - average);
                }
                variance = (float) Math.sqrt(variance/tries);
                desc += M.L(MobAttributeViewer.class, "defense", average, variance);
                desc += "\n";

                try {
                    desc += M.L(MobAttributeViewer.class, "accuracy", ch.attackSkill(null));
                    desc += "\n";
                }catch (NullPointerException ignored){

                }
                try {
                    desc += M.L(MobAttributeViewer.class, "evasion", ch.defenseSkill(null));
                    desc += "\n";
                }catch (NullPointerException ignored){

                }
                desc += M.L(MobAttributeViewer.class, "move_speed", ch.speed());
                desc += "\n";
                if (ch instanceof Mob) {
                    desc += M.L(MobAttributeViewer.class, "attack_delay", ((Mob) ch).attackDelay());
                    desc += "\n";
                }else if(ch instanceof Hero){
                    desc += M.L(MobAttributeViewer.class, "attack_delay", ((Hero) ch).attackDelayBeforeKill());
                    desc += "\n";
                }
                desc += M.L(MobAttributeViewer.class, "view_distance", ch.viewDistance);
                desc += "\n";
                if (ch instanceof Mob) {
                    desc += M.L(MobAttributeViewer.class, "exp", ((Mob) ch).EXP, ((Mob) ch).maxLvl);
                    desc += "\n";
                }
                GameScene.show(new WndMobInfo(ch, desc));
            }
        }

        @Override
        public String prompt() {
            return M.L(MobAttributeViewer.class, "select");
        }
    };

    @Override
    public ArrayList<String> actions(Hero hero) {
        ArrayList<String> actions = super.actions(hero);
        actions.add(AC_INSPECT);
        return actions;
    }

    @Override
    public void execute(Hero hero, String action) {
        super.execute(hero, action);
        if(action.equals(AC_INSPECT)){
            GameScene.selectCell(selector);
        }
    }

    /**
     * 与实际攻击结算保持一致：怪物持有装备武器时，攻击力来自武器本身
     * （OrdinaryAttackDamage.rollBaseDamage 走 KindOfWeapon.damageRoll），
     * 而蜜蜂这类怪自己覆写的 damageRoll() 只描述徒手伤害，直接采样会显示成武器的数值没生效。
     */
    private static int displayedDamageRoll(Char ch) {
        if (ch instanceof Mob) {
            KindOfWeapon weapon = ((Mob) ch).mobEquipment.weapon;
            if (weapon != null) {
                return weapon.damageRoll(ch);
            }
        }
        return ch.damageRoll();
    }

    public static class WndMobInfo extends WndTitledMessage {
        public WndMobInfo(){
            super(new CharTitle(new Rat()), null);
        }

        public WndMobInfo(Char ch, String message){
            super(new CharTitle(ch), message);
        }
    }

    public static class CharTitle extends Component {

        private static final int GAP = 2;

        private RenderedTextBlock name;
        private HealthBar health;
        private BuffIndicator buffs;

        public CharTitle(Char ch) {

            name = PixelScene.renderTextBlock(Messages.titleCase(ch.name()), 9);
            name.hardlight(0xFFFF00);
            add(name);

            health = new HealthBar();
            health.level(ch);
            add(health);

            // 英雄的状态图标条是全局登记的「唯一一条」（状态栏里那条）。这里再给英雄建一条会顶掉它的登记，
            // 窗口一关登记被清空，之后英雄增减状态都不再通知状态栏，图标就停在原样不动了。
            // 英雄的状态在状态栏上本来就看得到，所以查看英雄时不再重复显示
            if (ch != Dungeon.hero) {
                buffs = new BuffIndicator(ch, false);
                add(buffs);
            }
        }

        @Override
        protected void layout() {

            float innerWidth = width - GAP * 2;
            name.maxWidth((int) innerWidth);
            name.setPos(GAP, GAP);

            float bottom = name.bottom();
            if (buffs != null) {
                int size = BuffIndicator.SIZE_SMALL + 1;
                float left = name.right() + GAP;
                // 图标条的宽度限制的是最后一个图标的左边缘，右侧要留出一个完整图标。
                float available = width - GAP - left - size;
                buffs.setRect(left, bottom - size - 1, Math.max(1, available), size);
                if ((available < 1 && buffs.length > 0) || !buffs.allBuffsVisible()) {
                    buffs.setRect(GAP, bottom, innerWidth - size, size);
                    bottom = buffs.bottom() + 1;
                }
            }
            health.setRect(GAP, bottom + GAP, innerWidth, health.height());
            height = health.bottom();
        }
    }
}
