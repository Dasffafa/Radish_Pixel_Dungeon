package com.shatteredpixel.shatteredpixeldungeon.custom.testmode;

import com.shatteredpixel.shatteredpixeldungeon.custom.testmode.generator.LazyTest;
import com.shatteredpixel.shatteredpixeldungeon.custom.testmode.generator.SecondaryArmorSpawner;
import com.shatteredpixel.shatteredpixeldungeon.custom.testmode.generator.SpawnMisc;
import com.shatteredpixel.shatteredpixeldungeon.custom.testmode.generator.SpawnWeapon;
import com.shatteredpixel.shatteredpixeldungeon.custom.testmode.generator.TestArmor;
import com.shatteredpixel.shatteredpixeldungeon.custom.testmode.generator.TestArtifact;
import com.shatteredpixel.shatteredpixeldungeon.custom.testmode.generator.TestMissile;
import com.shatteredpixel.shatteredpixeldungeon.custom.testmode.generator.TestPotion;
import com.shatteredpixel.shatteredpixeldungeon.custom.testmode.generator.TestRing;
import com.shatteredpixel.shatteredpixeldungeon.custom.testmode.generator.TestTalentOFTerminalBook;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.Bag;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;

public class TestBag extends Bag {
    {
        image = ItemSpriteSheet.LOCKED_CHEST;
    }

    // 宝库必须用脱逃水晶恢复原背包，不能给会直接切换或重置楼层的工具。
    public static TestBag forVault() {
        TestBag bag = new TestBag();
        bag.items.add(new SpawnMisc());
        bag.items.add(new MobPlacer());
        bag.items.add(new CustomPlayer());
        bag.items.add(new SnakeBiteToggle());
        bag.items.add(new TalentSetter());
        bag.items.add(new TrapPlacer());
        bag.items.add(new TimeReverser());
        bag.items.add(new ImmortalShieldAffecter());
        bag.items.add(new BackpackCleaner());
        bag.items.add(new AnimationTweaker());
        bag.items.add(new EffectTester());
        bag.items.add(new LazyTest());
        bag.items.add(new TestArmor());
        bag.items.add(new TestArtifact());
        bag.items.add(new SecondaryArmorSpawner());
        bag.items.add(new SpawnWeapon());
        bag.items.add(new TestMissile());
        bag.items.add(new TestRing());
        bag.items.add(new SnDFunctions());
        bag.items.add(new TestPotion());
        bag.items.add(new GateTester());
        bag.items.add(new TestTalentOFTerminalBook());
        bag.items.add(new EnemyAttributeModifier());
        bag.items.add(new MobAttributeViewer());
        bag.items.add(new TerrainPlacer());
        return bag;
    }

    @Override
    public boolean canHold( Item item ) {
        if (item instanceof TestItem){
            return super.canHold(item);
        } else {
            return false;
        }
    }

    @Override
    public int value() {
        return 40;
    }

    public int capacity(){
        return 60;
    }
}
