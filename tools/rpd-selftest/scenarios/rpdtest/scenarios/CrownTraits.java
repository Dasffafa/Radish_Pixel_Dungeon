package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Chill;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Frost;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Gnoll;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Warlock;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageType;
import com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.ClassArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.ColdIronCoat;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.CountessDress;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.LeatherArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.PlateArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.PrismArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.ScaleArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.Stone;
import com.shatteredpixel.shatteredpixeldungeon.items.legacyItem.Showdarker;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndInfoItem;

import rpdtest.H;
import rpdtest.Scenario;

public class CrownTraits implements Scenario {
	public String describe() { return "加冕后的被动、金币回血、反射、板甲阈值、皮甲掉落和鳞甲水中闪避"; }

	private ClassArmor wear(Armor armor, int level) {
		Hero hero = Dungeon.hero;
		if (hero.belongings.armor != null) hero.belongings.armor.removeFromWearer(hero);
		armor.level(level);
		ClassArmor result = ClassArmor.upgrade(hero, armor);
		hero.belongings.armor = result;
		result.activate(hero);
		return result;
	}

	public void run(H h) {
		Arena.start(h);
		Rat rat = Arena.dummy(h, Arena.c(14,10));
		h.world("解除初始护甲、设足够力量", () -> {
			Hero hero = Dungeon.hero;
			hero.STR = 30;
			hero.belongings.armor.removeFromWearer(hero);
			Gnoll gnoll = new Gnoll();
			float initial = gnoll.lootChance();
			ClassArmor leather = wear(new LeatherArmor(), 3);
			h.check(Math.abs(gnoll.lootChance() - initial - .2f) < .001f, "皮甲+3 的豺狼掉率增加 40%");
			leather.level(5);
			h.check(Math.abs(gnoll.lootChance() - initial - .25f) < .001f, "皮甲按新等级计算");
		});
		h.setTerrain(h.heroPos(), Terrain.WATER);
		h.world("鳞甲、板甲、礼服", () -> {
			Hero hero = Dungeon.hero;
			ClassArmor scale = wear(new ScaleArmor(), 3);
			h.check(scale.evasionFactor(hero, 10) == 15, "鳞甲水中增加 2+3 闪避");
			scale.inscribe(new Stone());
			h.check(scale.evasionFactor(hero, 10) == 0, "磐岩刻印仍清空闪避");
			wear(new PlateArmor(), 4);
			int hp = hero.HP;
			hero.damage(DamageInfo.of(5, DamageType.PHYSICAL_NO_ARMOR, rat, rat));
			h.check(hero.HP == hp, "板甲挡下低于阈值的伤害");
			hero.damage(DamageInfo.of(6, DamageType.PHYSICAL_NO_ARMOR, rat, rat));
			h.check(hero.HP == hp - 6, "板甲挡不下刚好等于阈值的伤害");
			wear(new CountessDress(), 4);
			CountessDress.onGoldChanged();
			h.check(hero.HP == hp - 3, "礼服按当前等级只治疗一次");
			wear(new ColdIronCoat(), 3);
			h.check(hero.isImmune(Frost.class) && hero.isImmune(Chill.class), "冷铁外套提供原有两项免疫");
			KindOfWeapon weapon = hero.belongings.weapon;
			hero.belongings.weapon = null;
			h.check(wear(new Showdarker(), 3).speedFactor(hero, 1) == 1, "空手时遇敌不会尝试读取武器");
			hero.belongings.weapon = weapon;
			ClassArmor prism = wear(new PrismArmor(), 13);
			h.check(!hero.isImmune(Chill.class), "换甲后没有残留寒冷免疫");
			h.check(prism.proc(rat,hero,20) == 15, "远程物理减伤只结算一次");
			h.check(prism.statsInfo().contains("100%"), "反射概率继承并封顶");
			int before = hero.HP;
			hero.damage(DamageInfo.of(20, DamageType.MAGICAL, rat, new Warlock.DarkBolt()));
			h.check(hero.HP == before, "满反射不扣英雄生命");
		});
		h.rest(1);
		h.check(h.get(() -> rat.HP == 480), "原施法者只受一次反射");
		h.saveAndReload();
		h.world("读回棱镜护铠", () -> {
			Hero hero = Dungeon.hero;
			Armor a = hero.belongings.armor;
			h.check(a instanceof ClassArmor && a.statsInfo().contains("100%"), "棱镜护铠读档恢复");
			a.level(-2);
			Char caster = Actor.findChar(Arena.c(14,10));
			h.require(caster != null, "攻击者仍在场");
			int hp = hero.HP;
			hero.damage(DamageInfo.of(20, DamageType.MAGICAL, caster, new Warlock.DarkBolt()));
			h.check(hp - hero.HP == 15, "降级后未反射时仍减免四分之一");
			h.check(a.statsInfo().contains("0%") && !a.statsInfo().contains("100%"), "反射率随当前等级变化");
			a.level(6);
			GameScene.show(new WndInfoItem(a));
		});
		h.frames(8);
		h.screenshot("prism");
		h.closeWindows();
	}
}
