package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Spear;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.SnakeSpear;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.ThrowingSpear;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.LeatherArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.spells.Alchemize;
import com.shatteredpixel.shatteredpixeldungeon.items.spells.BeaconOfReturning;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.GoldRadish;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.LightKing;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.RiverCrystal;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.CircleSword;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Cutterhead;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.HolyDecree;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.NamelessSword;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.ReplacePoint;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.Perfidy;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.Senbon;
import com.shatteredpixel.shatteredpixeldungeon.messages.Languages;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndInfoItem;
import rpdtest.H;
import rpdtest.Scenario;

public class GearProse implements Scenario {
	public String describe() { return "武器、饰物、菱晶与天赋的双语说明和装备前后显示"; }

	public void run(H h) {
		Arena.start(h);
		for (Languages lang : new Languages[]{Languages.ENGLISH, Languages.CHINESE}) {
			h.world("按当前状态查看装备", () -> {
				Messages.setup(lang);
				boolean zh = lang == Languages.CHINESE;
				Dungeon.hero.belongings.setWeapon(null);
				CircleSword wheel = new CircleSword();
				RiverCrystal glass = new RiverCrystal();
				LightKing crown = new LightKing();
				for (Item item : new Item[]{wheel, glass, crown, new GoldRadish(), new Cutterhead(),
						new HolyDecree(), new NamelessSword(), new ReplacePoint(), new Perfidy(), new Senbon(),
						new Alchemize(), new BeaconOfReturning()}) {
					h.check(EnchantmentText.readable(item.info(), zh), "基础说明 " + item.name());
					item.identify();
					h.check(EnchantmentText.readable(item.info(), zh), "鉴定后 " + item.name());
				}
				h.check(new SnakeSpear().info().contains(zh ? "惊人的攻击距离" : "exceptional reach")
						&& new Spear().info().contains(zh ? "额外的攻击距离" : "extra reach"), "灵蛇之矛与普通长矛区分射程");
				String distance = Messages.get(MissileWeapon.class, "distance");
				Senbon needles = new Senbon();
				String description = needles.info();
				h.check(!description.contains(distance) && description.contains("18%")
						&& description.contains(Messages.get(needles, "throw_info", needles.tier, needles.STRReq()))
						&& description.contains(Messages.get(needles, "uses_left", 10)), "千本保留力量需求、针伤害和耐久");
				h.check(new Perfidy().info().equals(new Perfidy().desc()), "背信弃义只显示技能效果");
				h.check(new ThrowingSpear().info().contains(distance), "普通投矛仍提示远近命中");
				h.check(!crown.statsDesc().contains(Messages.get(crown, "stats_desc_yes")), "未携带不显示当前增益");
				for (int i = 0; i <= 3; i++) {
					glass.level(i);
					String text = glass.statsDesc();
					h.check(text.contains(zh ? glass.virtualLevel() + "级" : "+" + glass.virtualLevel())
							&& text.contains(glass.judgeTimes() + (zh ? "次" : " times")), "玻璃显示当前等级的效果 +" + i);
				}
				Dungeon.hero.belongings.setWeapon(wheel);
				Dungeon.hero.belongings.armor = new LeatherArmor();
				Dungeon.hero.belongings.armor.identify();
				String text = wheel.statsInfo();
				h.check(!text.contains(zh ? "额外的攻击距离" : "extra reach") && text.contains(zh ? "护盾" : "shielding") && text.contains(zh ? "额外伤害" : "Bonus damage"),
						"装备后同时显示轮刃的用途与加成");
				h.check(EnchantmentText.readable(Talent.GIFT.desc(), zh)
						&& EnchantmentText.readable(Talent.FANATICISM_MAGIC.desc(), zh), "天赋说明");
				GameScene.show(new WndInfoItem(wheel));
			});
			h.waitForBadges();
			h.require(h.findWindow(WndInfoItem.class) != null, "截图前已打开装备说明");
			h.screenshot(lang == Languages.CHINESE ? "wheel-zh" : "wheel-en");
			h.closeInfoWindows();
		}
	}
}
