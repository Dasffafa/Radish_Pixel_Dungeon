package com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.RadishEnemySprite.RoyalGuardSprite;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

public class RoyalGuard extends Mob {
    {
        spriteClass = RoyalGuardSprite.class;

        HP = HT = 80;
        defenseSkill = 30;


        EXP = 10;
        maxLvl = 21;

        properties.add(Property.UNDEAD);

        lootChance = 0.2f;
    }

    private static final String DISARMED = "disarmed";

    public RoyalGuard() {
        mobEquipment.weapon = (Weapon) Generator.randomUsingDefaults(
                Random.oneOf(Generator.Category.WEP_T4, Generator.Category.WEP_T5));
    }

    public Weapon equipment() {
        return (Weapon) mobEquipment.weapon;
    }

    public Weapon takeWeapon() {
        Weapon weapon = equipment();
        mobEquipment.cancelWindup();
        mobEquipment.weapon = null;
        return weapon;
    }

    @Override
    public void storeInBundle(Bundle bundle) {
        super.storeInBundle(bundle);
        bundle.put(DISARMED, equipment() == null);
    }

    @Override
    public void restoreFromBundle(Bundle bundle) {
        Weapon initial = equipment();
        super.restoreFromBundle(bundle);
        // 只给缺少装备数据的旧存档补武器，已被缴械的卫兵保持空手。
        if (equipment() == null && !bundle.getBoolean(DISARMED)) mobEquipment.weapon = initial;
    }

    @Override
    public String journalDesc() {
        return super.description();
    }

    @Override
    public String description() {
        String held = equipment() == null ? Messages.get(this, "unarmed")
                : Messages.get(this, "equipment", equipment().name());
        return super.description() + "\n\n" + held;
    }

    @Override
    public Item createLoot() {
        // Mob 死亡时还会掉落剩余装备，不能让战利品和装备同时持有这把武器。
        Weapon weapon = takeWeapon();
        if (weapon == null) return null;
        Dungeon.LimitedDrops.ROYALGUARD_WEP.count++;
        int upgrades = Random.Int(0, 100) < 50 ? 0 : (Random.Int(0, 50) < 40 ? 1 : 2);
        return weapon.upgrade(upgrades);
    }

    @Override
    public float lootChance() {
        if (equipment() == null) return 0;
        return (float) (super.lootChance() / Math.pow(2, Dungeon.LimitedDrops.ROYALGUARD_WEP.count));
    }

    @Override
    public int attackSkill(Char target) {
        return 30;
    }

    @Override
    public int damageRoll() {
        return equipment() == null ? Char.combatRoll(5, 10) : super.damageRoll();
    }

    @Override
    public int drRoll() {
        if (wieldsCircleSword()) return 0;
        return Random.NormalIntRange(1, 8) + (equipment() == null ? 0 : equipment().defenseFactor(this));
    }

    @Override
    protected String heroKilledMessage() {
        if (equipment() == null) return super.heroKilledMessage();
        return Messages.capitalize(Messages.get(RoyalGuard.class, "kill", equipment().name()));
    }
}
