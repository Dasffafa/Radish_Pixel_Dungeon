package com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.ShadowParticle;
import com.shatteredpixel.shatteredpixeldungeon.events.AttackEvent;
import com.shatteredpixel.shatteredpixeldungeon.events.SubscribeEvent;
import com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Random;

public class Rlyeh extends MeleeWeapon {

    {
        image = ItemSpriteSheet.RLYEH_BOOK;
        tier = 2;
    }

    @Override
    public int STRReq(int lvl) {
        return (9 + tier * 2) - (int)(Math.sqrt(8 * lvl + 1) - 1)/2;
    }

    @Override
    public int min(int lvl) {
        return 2 + lvl * 2;
    }

    @Override
    public int max(int lvl) {
        return 12 + lvl * 2;
    }

    private int reflectPercent() {
        return Math.max(0, Math.min(15 + 3 * buffedLvl(), 100));
    }

    @Override
    public String desc() {
        return isIdentified() ? Messages.get(this, "desc", reflectPercent()) : Messages.get(this, "normal_desc");
    }

    @SubscribeEvent(event = AttackEvent.class, priority = 100)
    public static void onAttack(AttackEvent event) {
        if (reflect(event.getAttacker(), event.getDefender(), event.getDamage())) event.cancel();
    }

    // 自行结算的箭、石和矛在命中后直接进这里。受伤时再判会让普通攻击掷两次概率。
    public static boolean reflect(Char attacker, Char defender, int damage) {
        Hero hero = Dungeon.hero;
        if (hero == null || Dungeon.level == null || defender != hero || attacker == null
                || attacker == hero || attacker.alignment != Char.Alignment.ENEMY) return false;

        // 投掷物结算期间 weapon() 会暂时指向弹药，防守仍取当前可用的主手。
        KindOfWeapon weapon = hero.belongings.equippedWeapon();
        if (!(weapon instanceof Rlyeh)) return false;
        Rlyeh book = (Rlyeh) weapon;
        if (Random.Float() >= book.reflectPercent() / 100f) return false;

        if (attacker.sprite != null) {
            attacker.sprite.emitter().burst(ShadowParticle.CURSE, 10);
        }
        Sample.INSTANCE.play(Assets.Sounds.CURSED);
        attacker.damage(DamageInfo.physical(damage, hero, book));
        return true;
    }

    // 旧档会按类名恢复此状态。反弹率已随命中实时计算，无需再每回合刷新。
    public static class StateProject extends Buff {
        @Override
        public boolean act() {
            detach();
            return true;
        }
    }
}
