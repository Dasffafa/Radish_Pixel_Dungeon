package rpdtest.scenarios;

import rpdtest.Reflect;
import java.util.List;
import com.watabou.noosa.Gizmo;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.messages.Languages;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barrier;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.custom.buffs.AttributeModifier;
import com.shatteredpixel.shatteredpixeldungeon.custom.testmode.EnemyAttributeModifier;
import com.shatteredpixel.shatteredpixeldungeon.damage.AttackBundle;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.events.EventManager;
import com.shatteredpixel.shatteredpixeldungeon.events.HitCheckEvent;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.SoulRend;
import rpdtest.H;
import rpdtest.Scenario;

public class TestAttributeAdjuster implements Scenario {
	public String describe() { return "测试模式属性调节器六项数值、护盾、存读档、切层和关闭"; }

	private void battle(H h, Rat rat) {
		Hero hero = Dungeon.hero;
		h.require(rat.buff(AttributeModifier.class) != null, "目标获得调节效果");
		float roll = AttackBundle.rollBaseDamage(rat).damage;
		int armor = AttackBundle.rollDefenseReduction(hero, rat, true);
		h.check(22 <= roll && roll <= 28, "老鼠的基础攻击从 1~4 调至 22~28，实际 " + roll);
		h.check(armor == 40 || armor == 42, "老鼠的护甲从 0~1 调至 40 或 42，实际 " + armor);
		HitCheckEvent check = new HitCheckEvent(rat, rat, false, null, null, 3, 5);
		EventManager.emit(check);
		h.check(check.getAccuracy() == 26 && check.getEvasion() == 45, "命中和闪避分别乘算再加算，且只算一次");
		int hp = rat.HP;
		rat.damage(DamageInfo.physical(25, hero));
		h.check(rat.HP == hp, "完全格挡不会因承伤加值而扣血");
		Buff.affect(rat, Barrier.class).setShield(7);
		rat.damage(DamageInfo.magical(10, hero));
		h.check(rat.HP == hp - 16 && rat.shielding() == 0, "10 点魔法伤害先变为 23，再扣除 7 点护盾");
		rat.damage(DamageInfo.trueDamage(3, new SoulRend()));
		h.check(rat.HP == hp - 19, "夺灵附伤不受第二次调节");
	}

	private void labels(H h, EnemyAttributeModifier item, Languages lang) {
		h.world("切换调节器语言", () -> Messages.setup(lang));
		h.use(item, "adjust");
		h.frames(6);
		Window panel = h.findWindow(Window.class);
		h.require(panel != null && panel.getClass().getName().contains("EnemyAttributeModifier"), "打开设置窗口");
		h.world("核对调节器六个标签", () -> {
			int count = 0;
			for (Gizmo child : Reflect.<List<Gizmo>>get(panel, "members")) {
				if (!(child instanceof RenderedTextBlock)) continue;
				RenderedTextBlock label = (RenderedTextBlock) child;
				String text = label.text();
				h.check(text.length() > 0 && !text.contains("!!!") && !text.startsWith("m:")
						&& label.right() <= 41 && label.height() <= 18, lang + " 标签 " + text);
				count++;
			}
			h.check(count == 6 && !Messages.get(EnemyAttributeModifier.class, "lock_on").contains("!!!"),
					"六项和锁定文案完整 " + lang);
		});
		h.screenshot("attributes-" + lang);
		h.closeWindows();
	}

	public void run(H h) {
		Arena.start(h);
		int cell = Arena.c(11, 10);
		Rat first = Arena.dummy(h, cell);
		EnemyAttributeModifier item = h.give(new EnemyAttributeModifier());
		h.world("在普通局准备测试工具", () -> {
			Dungeon.challenges &= ~Challenges.TEST_MODE;
			first.HP = 250;
			h.check("0.0001".equals(AttributeModifier.displayValue(0.0001f, false))
					&& "-1000000".equals(AttributeModifier.displayValue(-1000000, true))
					&& "+1000000".equals(AttributeModifier.displayValue(1000000, true)), "调节器不吞小倍率或显示双重正负号");
			item.mul = new float[]{2, 2, 2, 3, 2, 2};
			item.add = new float[]{20, 40, 20, 30, 3, 0};
		});
		h.use(item, "apply");
		h.world("普通局隔离", () -> {
			h.check(Dungeon.hero.buff(EnemyAttributeModifier.ModificationTracker.class) == null
					&& first.buff(AttributeModifier.class) == null && first.HT == 500, "普通局不能启用");
			Dungeon.challenges |= Challenges.TEST_MODE;
		});
		Languages original = h.get(Messages::lang);
		labels(h, item, Languages.ENGLISH);
		labels(h, item, Languages.CHINESE);
		h.world("还原语言", () -> Messages.setup(original));
		h.useAndWait(item, "apply");
		h.world("测试局调节", () -> {
			h.check(first.HT == 1000 && first.HP == 500, "当前生命比例不变");
			battle(h, first);
			first.HP = 401;
			first.state = first.PASSIVE;
		});
		h.saveAndReload();
		Rat loaded = h.get(() -> (Rat) Actor.findChar(cell));
		EnemyAttributeModifier restored = h.get(() -> Dungeon.hero.belongings.getItem(EnemyAttributeModifier.class));
		h.world("重载时不重复放大", () -> {
			h.require(loaded != null && loaded.HT == 1000 && loaded.HP == 401, "生命上限和当前生命按原值读回");
			battle(h, loaded);
			loaded.HP = 400;
			restored.mul[5] = 3;
			restored.add[0] = 70;
		});
		h.useAndWait(restored, "apply");
		h.world("重设和首领层", () -> {
			h.check(loaded.HT == 1500 && loaded.HP == 600 && AttackBundle.rollBaseDamage(loaded).damage >= 72,
					"重设从原始生命计算，攻击同步更新");
			int depth = Dungeon.depth;
			try {
				Dungeon.depth = Dungeon.layout.at(5);
				EnemyAttributeModifier.syncLevel();
				h.check(loaded.buff(AttributeModifier.class) == null && loaded.HT == 500 && loaded.HP == 200,
						"首领层不生效");
			} finally {
				Dungeon.depth = depth;
				EnemyAttributeModifier.syncLevel();
			}
			h.check(loaded.HT == 1500 && loaded.HP == 600, "返回普通层恢复本次配置");
		});
		Rat other = Arena.dummy(h, Arena.c(10, 11));
		h.rest(1);
		h.waitReady();
		h.check(h.get(() -> other.HT == 1500), "新刷出的怪物也受影响");
		h.useAndWait(restored, "cancel");
		h.world("关闭调节器", () -> {
			h.check(loaded.HT == 500 && other.HT == 500 && loaded.buff(AttributeModifier.class) == null
					&& other.buff(AttributeModifier.class) == null, "所有怪物还原");
			int hp = loaded.HP;
			loaded.damage(DamageInfo.magical(10, Dungeon.hero));
			h.check(loaded.HP == hp - 10 && AttackBundle.rollBaseDamage(loaded).damage <= 4
					&& AttackBundle.rollDefenseReduction(Dungeon.hero, loaded) <= 1, "关闭后实际攻击、防御与承伤还原");
		});
		h.useAndWait(restored, "apply");
		h.useAndWait(restored, "clear");
		h.check(h.get(() -> loaded.HT == 500 && loaded.buff(AttributeModifier.class) == null
				&& restored.add[0] == 0 && restored.mul[5] == 1), "启用时还原也清除参数和当前效果");
		EnemyAttributeModifier copy = h.give(new EnemyAttributeModifier());
		h.world("设为两倍生命", () -> restored.mul[5] = 2);
		h.use(restored, "lock");
		h.frames(5);
		h.chooseOption(0);
		h.waitReady();
		h.check(h.get(() -> loaded.HT == 1000 && !copy.actions(Dungeon.hero).contains("adjust")), "锁定时立即启用且副本不能调整");
		h.use(restored, "cancel");
		h.use(copy, "clear");
		h.use(copy, "adjust");
		h.frames(5);
		h.check(h.findWindow(Window.class) == null && h.get(() -> loaded.HT == 1000), "旧快捷键与副本不能绕过锁定");
		h.saveAndReload();
		h.world("锁定随英雄存档保留", () -> {
			Hero hero = Dungeon.hero;
			h.require(hero.belongings.getAllItems(EnemyAttributeModifier.class).size() == 2, "两个工具均读回");
			for (EnemyAttributeModifier tool : hero.belongings.getAllItems(EnemyAttributeModifier.class)) {
				h.check(!tool.actions(hero).contains("adjust") && tool.actions(hero).contains(Item.AC_DROP),
						"锁定不禁用通用物品操作");
				tool.execute(hero, "cancel");
			}
			h.check(Actor.findChar(cell).HT == 1000 && hero.buff(EnemyAttributeModifier.ModificationTracker.class) != null,
					"读档后不能用另一件调节器绕过锁定");
		});
	}
}
