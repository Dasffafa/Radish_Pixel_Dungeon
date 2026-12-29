package com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barrier;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.damage.AttackBundle;
import com.shatteredpixel.shatteredpixeldungeon.events.AttackHitEvent;
import com.shatteredpixel.shatteredpixeldungeon.events.AttackMissEvent;
import com.shatteredpixel.shatteredpixeldungeon.events.SubscribeEvent;
import com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import com.watabou.noosa.Game;
import com.watabou.utils.Callback;
import com.watabou.utils.PathFinder;

/**
 * 推进附魔：不贴脸的攻击（近战加距离、法术、远程物理）命中或未命中后，
 * 询问玩家是否突进到目标身边。玩家可以拒绝，不会自动位移。
 */
public class Propulsion extends Weapon.Enchantment {

    //推进会把远程角色拽到敌人面前，对灵能弓是负收益，所以不给远程
    @Override
    public boolean canEnchant( Weapon weapon ){
        return !isRangedWeapon( weapon );
    }

    private static final ItemSprite.Glowing AZURE = new ItemSprite.Glowing( 0x1E90FF );

    // 选择框可能要等到英雄就绪才弹出。记录触发本次推进的武器和当时的增幅。
    private static final class Dash {
        final Char target;
        final Weapon weapon;
        final int shield;

        Dash(Char target, Weapon weapon, float power) {
            this.target = target;
            this.weapon = weapon;
            shield = barrier(power);
        }

        boolean valid(Hero hero) {
            return hero != null && hero == Dungeon.hero && hero.isAlive() && Dungeon.level != null
                    && hero.belongings.equippedWeapon() == weapon && weapon.hasEnchant(Propulsion.class, hero)
                    && target.isAlive() && Actor.chars().contains(target)
                    && Dungeon.level.distance(hero.pos, target.pos) >= 2;
        }
    }

    private static int barrier(float power) {
        return Math.max(0, Math.min(5, (int)Math.ceil(4f * (power - 1f))));
    }

    @Override
    protected String describeWeapon(Weapon weapon) {
        int shield = barrier(descriptionPower(weapon));
        return shield == 0 ? desc() : Messages.get(this, "active_desc", shield);
    }

    private static Dash pending;
    private static boolean prompting = false;

    @Override
    public int proc( Weapon weapon, Char attacker, Char defender, int damage ) {
        return damage;
    }

    // 在导能回路扣耐久前确定本次增幅。
    @SubscribeEvent(event = AttackHitEvent.class, priority = 1)
    public static void onAttackHit( AttackHitEvent event ) {
        AttackBundle hit = AttackBundle.active();
        onAttack(event.getAttacker(), event.getDefender(),
                hit != null && hit.getPrimaryDamage() == event.getDamage() ? hit : null);
    }

    @SubscribeEvent(event = AttackMissEvent.class, priority = 0)
    public static void onAttackMiss( AttackMissEvent event ) {
        onAttack(event.getAttacker(), event.getDefender(), null);
    }

    /** 统一入口：不管是近战远距、法术还是远程，只要不是贴脸就排队询问。 */
    private static void onAttack(Char attacker, Char defender, AttackBundle hit) {
        if (attacker == null || defender == null || attacker == defender) {
            return;
        }

        Hero hero;
        Char target;
        if (attacker instanceof Hero) {
            hero = (Hero) attacker;
            target = defender;
        } else if (defender instanceof Hero) {
            // 英雄被不贴脸的攻击命中/未命中，同样可以反推过去
            hero = (Hero) defender;
            target = attacker;
        } else {
            return;
        }

        KindOfWeapon held = hero.belongings.equippedWeapon();
        if (!(held instanceof Weapon) || !((Weapon) held).hasEnchant(Propulsion.class, hero)) return;
        if (target.isAlive() && Dungeon.level != null && Dungeon.level.distance(hero.pos, target.pos) >= 2) {
            Weapon weapon = (Weapon) held;
            float power = hit != null && hit.attacker == hero && hit.defender == target
                    ? hit.weaponPowerOnHit(weapon) : damagePower(weapon, hero, false);
            pending = new Dash(target, weapon, power);
            tryPrompt(hero);
        }
    }

    /** 英雄就绪后补上待处理的询问。 */
    public static void onHeroReady( Hero hero ) {
        tryPrompt( hero );
    }

    private static void tryPrompt( Hero hero ) {
        if (pending == null || prompting || hero == null || !hero.ready || hero.curAction != null) return;
        final Dash dash = pending;
        pending = null;
        if (!dash.valid(hero)) return;

        prompting = true;
        Game.runOnRenderThread( new Callback() {
            @Override
            public void call() {
                prompting = false;
                if (!dash.valid(Dungeon.hero) || !Dungeon.hero.ready) return;
                GameScene.show( new WndOptions(
                        Messages.get( Propulsion.class, "prompt_title" ),
                        Messages.get( Propulsion.class, "prompt_text" ),
                        Messages.get( Propulsion.class, "prompt_yes" ),
                        Messages.get( Propulsion.class, "prompt_no" ) ) {
                    @Override
                    protected void onSelect( int index ) {
                        if (index == 0) {
                            dashAdjacent(Dungeon.hero, dash);
                        }
                    }
                } );
            }
        } );
    }

    private static void dashAdjacent(Hero hero, Dash dash) {
        if (!dash.valid(hero) || hero.rooted) return;
        Char target = dash.target;
        int w = Dungeon.level.width();
        int tx = target.pos % w, ty = target.pos / w;
        for (int offset : PathFinder.NEIGHBOURS8) {
            int cell = target.pos + offset;
            if (cell < 0 || cell >= Dungeon.level.length()) {
                continue;
            }
            if (Math.abs( cell % w - tx ) > 1 || Math.abs( cell / w - ty ) > 1) {
                continue;
            }
            if (!Dungeon.level.passable[cell] || Dungeon.level.solid[cell]) {
                continue;
            }
            if (Actor.findChar( cell ) != null) {
                continue;
            }

            //走角色自己的瞬移流程，而不是直接改坐标再踩格子：离开门格要关门、漂浮时不该踩到陷阱和草、
            //落点的蛛网要生效，英雄移动事件也要照常发出
            hero.sprite.interruptMotion();
            hero.move( cell, false );
            if (hero.isAlive() && hero.pos == cell && dash.shield > 0 && Barrier.canGainShield(hero)) {
                Barrier current = hero.buff(Barrier.class);
                if (current == null || current.shielding() < dash.shield) {
                    Buff.affect(hero, Barrier.class).setShieldAndShow(dash.shield);
                }
            }
            hero.sprite.place( hero.pos );
            hero.sprite.visible = true;
            Dungeon.observe();
            return;
        }
    }

    @Override
    public ItemSprite.Glowing glowing() {
        return AZURE;
    }
}
