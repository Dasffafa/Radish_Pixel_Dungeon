package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.custom.testmode.generator.TestRing;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfBlastWave;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfShockBomb;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.Ring;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfBenediction;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfCompression;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfDestruction;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfTransmutation;
import com.shatteredpixel.shatteredpixeldungeon.journal.Catalog;
import com.shatteredpixel.shatteredpixeldungeon.ui.IconButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.OptionSlider;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.watabou.utils.Random;
import java.util.List;
import java.util.Arrays;
import java.util.HashSet;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class CompressionRing implements Scenario {
	public String describe() { return "挤压之戒暂停随机生成，保留登记、旧物、测试工具和效果"; }

	@Override
	public void run(H h) {
		Arena.start(h);
		h.world("普通图鉴不要求新收集停产戒指", () -> {
			boolean test = Dungeon.isChallenged(Challenges.TEST_MODE);
			Dungeon.challenges &= ~Challenges.TEST_MODE;
			try {
				h.check(!Catalog.RINGS.items().contains(RingOfCompression.class)
						&& Catalog.RINGS.totalItems() == Generator.Category.RING.classes.length - 1, "未收集挤压不影响图鉴完成");
				Dungeon.challenges |= Challenges.TEST_MODE;
				h.check(Catalog.RINGS.items().contains(RingOfCompression.class)
						&& Catalog.RINGS.totalItems() == 16 && Catalog.RINGS.totalSeen() == 16, "测试模式仍可预览全部戒指");
				Dungeon.challenges &= ~Challenges.TEST_MODE;
				Catalog.setSeen(RingOfCompression.class);
				h.check(Catalog.RINGS.items().contains(RingOfCompression.class)
						&& Catalog.RINGS.totalItems() == 16 && Catalog.isSeen(RingOfCompression.class), "保留以往已收录的挤压之戒");
			} finally {
				if (test) Dungeon.challenges |= Challenges.TEST_MODE;
			}
		});
		TestRing tool = h.give(new TestRing());
		h.world("戒指列表完整，旧存档的序号不变", () -> {
			int count = Reflect.call(tool, "total", new Class<?>[]{int.class}, 0);
			HashSet<Class<?>> choices = new HashSet<>();
			for (int i = 0; i < count; i++) {
				Class<?> cls = Reflect.call(tool, "idToRing", new Class<?>[]{int.class}, i);
				choices.add(cls);
				if (i == 0) h.check(cls == RingOfBenediction.class, "首项仍为祝福");
				if (i == 14) h.check(cls == RingOfDestruction.class, "旧末项仍为毁灭");
			}
			h.check(count == choices.size() && choices.equals(new HashSet<>(Arrays.asList(Generator.Category.RING.classes))),
					"测试工具无遗漏无重复，戒指种类 " + count);
			tool.execute(Dungeon.hero, "GIVE");
		});
		h.frames(3);
		Window window = h.findWindow(Window.class);
		h.checkFatal(window != null, "打开戒指测试工具");
		h.world("切换至法杖再切回戒指", () -> {
			OptionSlider category = Reflect.get(window, "o_category");
			for (int value : new int[]{1, 0}) {
				category.setSelectedValue(value);
				Reflect.call(category, "onChange", new Class<?>[0]);
				List<IconButton> buttons = Reflect.get(window, "iconButtonsList");
				h.check(buttons.size() == 16, "切换后只保留当前分类的 16 个按钮");
			}
			List<IconButton> buttons = Reflect.get(window, "iconButtonsList");
			Reflect.call(buttons.get(15), "onClick", new Class<?>[0]);
			OptionSlider level = Reflect.get(window, "o_level");
			level.setSelectedValue(7);
			Reflect.call(level, "onChange", new Class<?>[0]);
		});
		h.frames(3);
		h.screenshot("compression");
		h.world("创建已选戒指", () -> {
			Reflect.call(Reflect.get(window, "b_create"), "onClick", new Class<?>[0]);
			Ring ring = Dungeon.hero.belongings.getItem(RingOfCompression.class);
			h.check(ring != null && ring.level() == 7 && ring.isIdentified(), "末项生成已鉴定的 +7 挤压之戒");
		});
		h.closeWindows();
		h.world("普通生成和嬗变", () -> {
			Random.pushGenerator(1329L);
			try {
				Generator.Category rings = Generator.Category.RING;
				h.require(rings.probs.length == rings.classes.length, "每种戒指都有对应权重");
				HashSet<Class<?>> available = new HashSet<>(Arrays.asList(rings.classes));
				h.require(available.remove(RingOfCompression.class), "挤压仍参与宝石和旧存档映射");
				for (int i = 0; i < rings.classes.length; i++) {
					float expected = rings.classes[i] == RingOfCompression.class ? 0f : 1f;
					h.check(rings.probs[i] == expected, rings.classes[i].getSimpleName() + " 权重应为 " + expected);
				}
				HashSet<Class<?>> direct = new HashSet<>(), defaults = new HashSet<>(), changed = new HashSet<>();
				Ring source = new RingOfBenediction();
				source.level(4);
				source.cursed = source.cursedKnown = true;
				boolean preserved = true;
				for (int i = 0; i < 256; i++) {
					direct.add(Generator.random(rings).getClass());
					defaults.add(Generator.randomUsingDefaults(rings).getClass());
					Ring result = (Ring) ScrollOfTransmutation.changeItem(source);
					changed.add(result.getClass());
					preserved &= result.level() == 4 && result.cursed && result.cursedKnown;
				}
				h.check(direct.equals(available) && defaults.equals(available), "普通和默认池只生成其余十五种");
				available.remove(source.getClass());
				h.check(changed.equals(available) && preserved, "嬗变只出其余十四种，保留等级和已知诅咒");
				Ring test = Dungeon.hero.belongings.getItem(RingOfCompression.class);
				Ring replacement = (Ring) ScrollOfTransmutation.changeItem(test);
				h.check(!(replacement instanceof RingOfCompression) && replacement.level() == 7
						&& replacement.levelKnown, "已有的挤压仍能向外嬗变");
			} finally {
				Random.popGenerator();
			}
		});
		Rat friend = Arena.dummy(h, Arena.c(15, 10));
		Rat enemy = Arena.dummy(h, Arena.c(11, 8));
		h.world("装备 +0 挤压之戒", () -> {
			friend.alignment = Char.Alignment.ALLY;
			RingOfCompression ring = new RingOfCompression();
			Dungeon.hero.belongings.ring = ring;
			ring.activate(Dungeon.hero);
		});
		WandOfShockBomb shock = h.give(new WandOfShockBomb());
		h.zap(shock, Arena.c(14, 10));
		h.rest(1);
		h.waitReady();
		h.check(friend.pos == Arena.c(17, 10) && friend.HP == friend.HT, "友军震爆仍只推两格，实际 " + h.cellStr(friend.pos));
		h.input("对敌人的击退仍可加强", () -> {
			Dungeon.hero.busy();
			Ballistica line = new Ballistica(enemy.pos, enemy.pos + 1, Ballistica.MAGIC_BOLT);
			WandOfBlastWave.throwChar(enemy, line, 2, false, true, new WandOfBlastWave());
			Dungeon.hero.spendAndNext(1);
		});
		h.waitReady();
		h.check(enemy.pos == Arena.c(14, 8), "敌人由两格增至三格，实际 " + h.cellStr(enemy.pos));
	}
}
