package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Poison;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.WandEmpower;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageType;
import com.shatteredpixel.shatteredpixeldungeon.damage.MixedDamage;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfElements;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.FerretTuft;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.GoldRadish;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.MagicFeather;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.RiverCrystal;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.Trinket;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.TrinketCatalyst;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfGnollKing;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfMagicMissile;
import com.shatteredpixel.shatteredpixeldungeon.journal.Catalog;
import com.shatteredpixel.shatteredpixeldungeon.levels.branches.Branches;
import com.shatteredpixel.shatteredpixeldungeon.messages.Languages;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndInfoItem;
import com.watabou.utils.Bundle;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

import java.util.ArrayList;
import java.util.Arrays;

public class MagicFeatherEffects implements Scenario {
	public String describe() { return "魔法羽毛合成、法杖充能和伤害、元素抗性与旧档"; }

	private float recharge(Wand wand) {
		wand.curCharges = 0;
		wand.partialCharge = 0;
		Reflect.call(Reflect.get(wand, "charger"), "recharge", new Class[0]);
		return wand.partialCharge;
	}

	private void hit(H h, DamageInfo info, int expected) {
		Dungeon.hero.HP = Dungeon.hero.HT;
		Dungeon.hero.damage(info);
		int lost = Dungeon.hero.HT - Dungeon.hero.HP;
		h.check(lost == expected, info.getType() + " 预期 " + expected + " 实际 " + lost);
	}

	private void checkPool(H h) {
		Generator.Category cat = Generator.Category.TRINKET;
		int end = Arrays.asList(cat.classes).indexOf(MagicFeather.class);
		h.require(cat.probs.length == cat.classes.length && end > 0,
				"饰物加入掉落池并且与权重对齐");
		h.check(cat.defaultProbs[end] == 1f && cat.defaultProbs[16] == 0.1f, "保留金萝卜权重");
		h.check(Catalog.TRINKETS.items().contains(MagicFeather.class), "图鉴中存在魔法羽毛");
		Bundle original = new Bundle();
		Generator.storeInBundle(original);
		try {
			Bundle old = new Bundle();
			Generator.storeInBundle(old);
			old.put("trinket_branch_" + Branches.MAIN + "_probs", new float[end]);
			Generator.restoreFromBundle(old);
			h.check(cat.probs[0] == 0 && cat.probs[end-1] == 0 && cat.probs[end] == 1, "旧档补入羽毛且不重抽旧饰物");
			Arrays.fill(cat.probs, end + 1, cat.probs.length, 0);
			h.check(Generator.random(cat) instanceof MagicFeather, "剩余唯一饰物能够抽到");
			Generator.restoreFromBundle(old);
			Arrays.fill(cat.probs, end + 1, cat.probs.length, 0);
			cat.seed = -4739516486361945279L;
			cat.dropped = 0;
			TrinketCatalyst catalyst = new TrinketCatalyst();
			TrinketCatalyst.WndTrinket window = new TrinketCatalyst.WndTrinket(catalyst);
			window.destroy();
			ArrayList<Trinket> choices = Reflect.get(catalyst, "rolledTrinkets");
			h.check(choices.size() == 3 && choices.get(0) instanceof MagicFeather
					&& choices.get(1).getClass() != choices.get(0).getClass()
					&& choices.get(2).getClass() != choices.get(1).getClass()
					&& choices.get(2).getClass() != choices.get(0).getClass(), "补满旧池后同一窗口不重复");
			Arrays.fill(cat.probs, 0);
			cat.probs[end] = 1;
			Trinket mystery = Reflect.call(catalyst, "rollChoice", new Class[0]);
			for (Trinket shown : choices) {
				h.check(mystery.getClass() != shown.getClass(), "随机包裹避开已展示饰物 " + shown.name());
			}
			for (boolean alternate : new boolean[]{false, true}) {
				Arrays.fill(cat.probs, 0);
				cat.probs[16] = cat.defaultProbs[16];
				Item result = alternate ? Generator.random(cat, false) : Generator.random(cat);
				h.check(result instanceof GoldRadish && cat.probs[16] == 0, "抽出金萝卜不产生负权重 " + alternate);
			}
			float[] legacy = new float[end];
			legacy[16] = -0.9f;
			old.put("trinket_branch_" + Branches.MAIN + "_probs", legacy);
			Generator.restoreFromBundle(old);
			h.check(cat.probs[16] == 0 && cat.probs[end] == 1, "旧存档修复负权重且不补回金萝卜");
		} finally {
			Generator.restoreFromBundle(original);
		}
		Trinket.UpgradeTrinket recipe = new Trinket.UpgradeTrinket();
		ArrayList<Item> ingredients = new ArrayList<>();
		ingredients.add(new TrinketCatalyst());
		h.check(new TrinketCatalyst.Recipe().cost(ingredients) == 6, "初始合成消耗六点");
		ingredients.set(0, new MagicFeather().identify());
		for (int i = 0; i <= 3; i++) {
			h.check(ingredients.get(0).level() == i && recipe.testIngredients(ingredients) == (i < 3), "可升级条件 +" + i);
			if (i == 3) break;
			h.check(recipe.cost(ingredients) == 10 + i * 5, "炼金能量 +" + i);
			h.check(recipe.sampleOutput(ingredients).level() == i + 1, "升级预览 +" + i);
			ingredients.set(0, recipe.brew(ingredients));
		}
	}

	@Override
	public void run(H h) {
		Arena.start(h);
		h.world("合成和旧版饰物池", () -> checkPool(h));
		WandOfMagicMissile wand = h.give(new WandOfMagicMissile());
		float base = h.get(() -> recharge(wand));
		h.require(base > 0 && MagicFeather.multiplier() == 1f, "确认没有羽毛时的自然充能");
		TrinketCatalyst catalyst = h.give(new TrinketCatalyst());
		h.world("保留已选定的候选顺序", () -> {
			ArrayList<Trinket> choices = Reflect.get(catalyst, "rolledTrinkets");
			choices.add(new FerretTuft());
			choices.add(new MagicFeather());
			choices.add(new RiverCrystal());
		});
		MagicFeather feather = h.give(new MagicFeather());
		h.world("四级增益", () -> {
			feather.identify();
			WandOfMagicMissile fixed = new WandOfMagicMissile() {
				public int min(int lvl) { return 40; }
				public int max(int lvl) { return 40; }
			};
			for (int lvl = 0; lvl <= 3; lvl++) {
				feather.level(lvl);
				float mult = 1f + 0.075f * (1 + lvl);
				int damage = 43 + 3 * lvl;
				h.check(Math.abs(recharge(wand) / base - mult) < 0.0001f, "自然充能 +" + lvl);
				h.check(fixed.damageRoll() == damage && fixed.rollMin(0) == damage && fixed.rollMax(0) == damage
						&& fixed.upgradeStat1(0).equals(damage + "-" + damage), "伤害和面板 +" + lvl);
				h.check(Math.abs(Dungeon.hero.resist(Poison.class) - mult) < 0.0001f, "中毒抗性 +" + lvl);
				h.check(new Rat().resist(Poison.class) == 1f, "其他生物不受影响 +" + lvl);
			}
			WandOfMagicMissile fractional = new WandOfMagicMissile() {
				public int min(int lvl) { return 9; }
				public int max(int lvl) { return 9; }
			};
			h.check(fractional.damageRoll() == 11 && fractional.rollMax(0) == 11, "非整数伤害向下取整");
			Buff.affect(Dungeon.hero, WandEmpower.class).set(10, 1);
			h.check(fixed.damageRoll() == 65 && Dungeon.hero.buff(WandEmpower.class) == null, "强化后只放大一次");
			wand.partialCharge = 0;
			wand.gainCharge(0.5f);
			h.check(wand.partialCharge == 0.5f, "外部补充充能不放大");
			hit(h, DamageInfo.of(40, DamageType.FIRE, new Burning()), 52);
			hit(h, DamageInfo.of(40, DamageType.MAGICAL, new Object()), 52);
			hit(h, DamageInfo.of(40, DamageType.PHYSICAL_NO_ARMOR, new Object()), 40);
			hit(h, DamageInfo.of(40, DamageType.HUNGER, new Object()), 40);
			hit(h, DamageInfo.of(40, DamageType.BLEEDING, new Object()), 40);
			hit(h, DamageInfo.of(40, DamageType.TRUE, new Burning()), 40);
			hit(h, DamageInfo.of(40, DamageType.MAGICAL, new Object()).setMixedDamage(
					new MixedDamage().add(DamageType.PHYSICAL_NO_ARMOR, 0.5f).add(DamageType.MAGICAL, 0.5f)), 46);
			RingOfElements ring = new RingOfElements();
			ring.activate(Dungeon.hero);
			h.check(Math.abs(Dungeon.hero.resist(Poison.class) - 0.825f * 1.3f) < 0.0001f, "与元素之戒乘算");
			ring.onLoss(Dungeon.hero);
			Dungeon.hero.HP = Dungeon.hero.HT;
		});
		for (Languages lang : new Languages[]{Languages.ENGLISH, Languages.CHINESE}) {
			h.world("饰物说明", () -> {
				Messages.setup(lang);
				WandOfGnollKing gnoll = new WandOfGnollKing();
				String range = lang == Languages.ENGLISH ? "2-6" : "2~6";
				gnoll.levelKnown = false;
				h.check(gnoll.statsDesc().contains(range), lang + " 未鉴定豺狼法杖采用基础等级加成");
				gnoll.identify();
				h.check(gnoll.statsDesc().contains(range) && gnoll.upgradeStat1(0).equals("2-6"),
						lang + " 豺狼法杖面板与升级预览一致");
				feather.cursedKnown = false;
				h.check(feather.statsDesc().contains("7.5%"), lang + " 未鉴定仅显示通常数值");
				feather.identify();
				h.check(feather.info().contains("30%") && !feather.info().contains(Messages.NO_TEXT_FOUND), lang + " 鉴定显示当前数值");
				GameScene.show(new WndInfoItem(feather));
			});
			h.frames(10);
			h.screenshot(lang.name() + "-feather");
			h.closeWindows();
		}
		h.saveAndReload();
		h.world("读档后移出背包", () -> {
			TrinketCatalyst pending = Dungeon.hero.belongings.getItem(TrinketCatalyst.class);
			h.require(pending != null && pending.hasRolledTrinkets(), "保留尚未领取的饰物");
			ArrayList<Trinket> choices = Reflect.get(pending, "rolledTrinkets");
			h.check(choices.size() == 3 && choices.get(1) instanceof MagicFeather
					&& choices.get(0) instanceof FerretTuft
					&& choices.get(2) instanceof RiverCrystal, "读档不重掷饰物候选");
			MagicFeather restored = Dungeon.hero.belongings.getItem(MagicFeather.class);
			h.require(restored != null && restored.level() == 3 && MagicFeather.multiplier() == 1.3f, "读档保留强化等级与效果");
			restored.detachAll(Dungeon.hero.belongings.backpack);
			h.check(Dungeon.hero.resist(Poison.class) == 1f && MagicFeather.multiplier() == 1f, "移出后恢复抗性");
			h.check(Math.abs(recharge(Dungeon.hero.belongings.getItem(WandOfMagicMissile.class)) - base) < 0.0001f,
					"移出后充能复原");
		});
	}
}
