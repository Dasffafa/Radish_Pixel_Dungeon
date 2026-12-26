package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barrier;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.*;
import com.shatteredpixel.shatteredpixeldungeon.damage.*;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.*;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.WeaponFamily.Form;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.*;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndInfoItem;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import rpdtest.H;
import rpdtest.Scenario;

public class ArmorMatchups implements Scenario {
	public String describe() { return "怪物普通攻击与主护甲的双向物理抗性"; }

	private DamageInfo hit(Mob mob) {
		DamageInfo info = AttackBundle.build(mob, Dungeon.hero, 40, false, 1, 1, 0);
		info.setType(DamageType.PHYSICAL_NO_ARMOR);
		return info;
	}

	private void check(H h, DamageInfo info, int expected, String label) {
		Hero hero = Dungeon.hero;
		int before = hero.HP;
		hero.damage(info);
		h.check(before - hero.HP == expected, label + " 实扣 " + (before - hero.HP));
	}

	public void run(H h) {
		Arena.start(h);
		Rat rat = h.spawn(new Rat(), Arena.c(11,10));
		Skeleton bone = h.spawn(new Skeleton(), Arena.c(10,9));
		Gnoll gnoll = h.spawn(new Gnoll(), Arena.c(9,10));
		h.world("五阶主甲、持械、混合、非普攻", () -> {
			Hero hero = Dungeon.hero;
			hero.HP = hero.HT = 4000;
			rat.state = rat.PASSIVE;
			bone.state = bone.PASSIVE;
			gnoll.state = gnoll.PASSIVE;
			Armor[] armor = {new ClothArmor(), new LeatherArmor(), new MailArmor(), new ScaleArmor(), new PlateArmor()};
			int[][] losses = {{40,40,40},{50,30,40},{40,30,50},{50,40,30},{30,40,50}};
			for (int i = 0; i < armor.length; i++) {
				hero.belongings.armor = armor[i];
				WeaponMatchup profile = WeaponMatchup.armor(armor[i]);
				h.check(i == 0 ? profile == WeaponMatchup.NEUTRAL && !armor[i].info().contains("25%")
						: profile != WeaponMatchup.NEUTRAL && armor[i].info().contains(profile.description().trim()),
						"护甲强弱说明 " + i);
				check(h, hit(rat), losses[i][0], "突刺");
				check(h, hit(bone), losses[i][1], "斩击");
				check(h, hit(gnoll), losses[i][2], "打击");
			}
			WarriorArmor upgraded = new WarriorArmor();
			upgraded.tier = 1;
			hero.belongings.armor = upgraded;
			check(h, hit(bone), 40, "布甲制成职业护甲仍中性");
			h.check(WeaponMatchup.armor(new BlueWhiteBowl()) == WeaponMatchup.NIMBLE, "其他一阶护甲不变");
			upgraded.tier = 2;
			check(h, hit(rat), 50, "职业护甲沿用原阶级");
			hero.belongings.armor = armor[4];
			rat.mobEquipment.weapon = new Mace();
			DamageInfo blunt = hit(rat);
			rat.mobEquipment.weapon = null;
			h.check(blunt.copy().mobAttackForm == Form.STRIKE, "持械优先且出手后不受缴械影响");
			check(h, blunt, 50, "武器不重复加成");
			check(h, hit(rat).setMixedDamage(new MixedDamage().add(DamageType.PHYSICAL_NO_ARMOR, 0.5f)
					.add(DamageType.MAGICAL, 0.5f)), 35, "混合伤害只改物理分量");
			check(h, DamageInfo.of(40, DamageType.PHYSICAL_NO_ARMOR, rat, rat), 40, "非普攻物理");
			DamageInfo magic = hit(rat);
			magic.setType(DamageType.MAGICAL);
			check(h, magic, 40, "魔法");
			DamageInfo direct = hit(rat);
			direct.setType(DamageType.TRUE);
			check(h, direct, 40, "真伤");
			rat.alignment = Char.Alignment.ALLY;
			check(h, hit(rat), 40, "友方不套用");
			rat.alignment = Char.Alignment.ENEMY;
			hero.belongings.armor = null;
			check(h, hit(rat), 40, "无甲中性");
			hero.STR = 30;
			hero.belongings.weapon = null;
			hero.belongings.secondaryArmor = null;
			hero.belongings.armor = new PlateArmor() {
				@Override public int DRMin(int lvl) { return 8; }
				@Override public int DRMax(int lvl) { return 8; }
			};
			Buff.affect(hero, Barrier.class).setShield(10);
			DamageInfo physical = hit(rat);
			physical.setType(DamageType.PHYSICAL);
			check(h, physical, 14, "40 先减 8 护甲，再乘 0.75，最后扣 10 护盾");
			h.check(hero.shielding() == 0, "护盾耗尽");
			hero.belongings.armor = armor[4];
			GameScene.show(new WndInfoItem(armor[4]));
		});
		h.frames(5);
		h.screenshot("armor-info");
		h.closeInfoWindows();
		h.world("布甲面板", () -> GameScene.show(new WndInfoItem(new ClothArmor())));
		h.frames(5);
		h.screenshot("cloth-info");
		h.closeInfoWindows();
	}
}
