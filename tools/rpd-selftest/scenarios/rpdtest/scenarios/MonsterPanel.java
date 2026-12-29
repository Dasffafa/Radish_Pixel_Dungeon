package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.watabou.gltextures.TextureCache;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.*;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.*;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.dicemage.spells.ExecuteSpell;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.*;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.CaveDragon;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.DragonCore;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.DwarfMech;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.PrimedBomb;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.*;
import com.shatteredpixel.shatteredpixeldungeon.damage.WeaponMatchup;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Dagger;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.ClothArmor;
import com.shatteredpixel.shatteredpixeldungeon.ui.ScrollPane;
import com.shatteredpixel.shatteredpixeldungeon.ui.DiceMageUI;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndInfoMob;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndMessage;
import com.watabou.noosa.Gizmo;
import com.watabou.noosa.Image;
import com.watabou.noosa.ui.Component;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;
import java.util.List;

public class MonsterPanel implements Scenario {
	public String describe() { return "敌人倍率、基础攻防、护盾与诛杀门槛"; }

	public void run(H h) {
		Arena.start(h);
		Rat rat = h.spawn(new Rat(), Arena.c(9, 9));
		h.world("残血", () -> { rat.HT = 10; rat.HP = 7; });
		show(h, rat);
		RenderedTextBlock[] values = values(h);
		h.check(values[8].text().equals("7/10"), "精确血量");
		h.check(values[9].text().equals("1~4") && values[10].text().equals("0~1"), "小鼠基础攻防");
		h.check(values[12].text().equals("8"), "基础命中");
		h.check(values[13].text().equals("1"), "标准攻速");
		h.screenshot("rat-stats");
		WndInfoMob ratWindow = h.findWindow(WndInfoMob.class);
		h.world("区分普通攻击与机关伤害", () -> {
			Pylon pylon = new Pylon();
			pylon.alignment = Char.Alignment.ENEMY;
			for (Mob mob : new Mob[]{new DragonCore(), new PrimedBomb(), new DemonSpawner(), new RotHeart(),
					pylon, new YogDzewa(), new WhitePlasticChair(), new FungalCore(),
					new Necromancer(), new SpectralNecromancer()}) {
				checkForm(h, ratWindow, mob, false);
			}
			for (Mob mob : new Mob[]{rat, new CaveDragon(), new DwarfMech(), new Statue(), new Mayfly()}) {
				checkForm(h, ratWindow, mob, true);
			}
		});
		h.input("点击怪物属性", () -> {
			for (Gizmo child : Reflect.<List<Gizmo>>get(ratWindow, "members")) {
				if (child.getClass().getSimpleName().equals("MobStats")) {
					Reflect.call(child, "onClick", new Class<?>[0]);
					return;
				}
			}
			throw new AssertionError("未找到属性按钮");
		});
		h.frames(5);
		WndMessage help = h.findWindow(WndMessage.class);
		h.check(h.get(() -> help.camera.width <= PixelScene.uiCamera.width && help.camera.height <= PixelScene.uiCamera.height),
				"受伤倍率和箭头说明不超出屏幕");
		h.screenshot("stat-help");
		h.closeWindows();

		h.world("装备属性不可试算", () -> {
			rat.mobEquipment.weapon = new Dagger() {
				@Override public float delayFactor(Char owner) { throw new AssertionError("查看触发攻速结算"); }
			};
			rat.mobEquipment.armor = new ClothArmor() {
				@Override public float speedFactor(Char owner, float speed) { throw new AssertionError("查看触发移速结算"); }
			};
		});
		show(h, rat);
		values = values(h);
		h.check(values[13].text().equals("?") && values[14].text().equals("?"), "查看不触发装备结算");
		h.closeInfoWindows();
		h.world("清除测试装备", () -> {
			rat.mobEquipment.weapon = null;
			rat.mobEquipment.armor = null;
		});

		SewerRabbit rabbit = new SewerRabbit();
		rabbit.pos = rat.pos;
		show(h, rabbit);
		values = values(h);
		h.check(values[13].text().equals("0.67") && values[14].text().equals("1") && rabbit.attackDelay() == 1.5f,
				"食人兔的速度为每回合0.67次，实际间隔不变");
		h.screenshot("rabbit-speed");
		h.closeInfoWindows();

		Jailer jailer = new Jailer();
		jailer.pos = rat.pos;
		show(h, jailer);
		values = values(h);
		h.check(values[9].text().equals("2~8") && values[10].text().equals("1~3")
				&& values[12].text().equals("12"), "巡警基础攻防与命中");
		h.screenshot("jailer-stats");
		h.closeInfoWindows();

		DM175 dm = h.spawn(new DM175(), Arena.c(11, 10));
		h.world("敌法精英 DM-175", () -> {
			dm.HP = 15;
			Buff.affect(dm, ChampionEnemy.AntiMagic.class);
		});
		show(h, dm);
		values = values(h);
		h.check(values[8].text().equals("15/20") && values[9].text().equals("4~15")
				&& values[10].text().equals("1~6") && values[11].text().equals("14")
				&& values[12].text().equals("16"), "DM-175 显示基础数值，精英减伤不计入护甲");
		h.screenshot("dm175-stats");
		h.closeInfoWindows();

		checkBase(h, new FetidRat(), "1~4", "0~3", "12");
		checkBase(h, new GnollTrickster(), "1~6", "0~2", "16");
		checkBase(h, new GreatCrab(), "1~7", "0~4", "12");
		Goo goo = new Goo();
		goo.pos = rat.pos;
		for (int charge : new int[]{0, 1, 2}) {
			for (int hp : new int[]{goo.HT / 2 + 1, goo.HT / 2}) {
				goo.HP = hp;
				Reflect.set(goo, "pumpedUp", charge);
				boolean angry = hp * 2 <= goo.HT;
				show(h, goo);
				values = values(h);
				String range = charge == 0 ? (angry ? "1~12" : "1~8") : (angry ? "3~36" : "3~24");
				String accuracy = charge == 0 ? (angry ? "15" : "10") : (angry ? "30" : "20");
				h.check(values[9].text().equals(range) && values[10].text().equals("0~2")
						&& values[11].text().equals(angry ? "12" : "8") && values[12].text().equals(accuracy),
						"粘咕血量 " + hp + " 蓄力 " + charge);
				h.check(Reflect.<Integer>get(goo, "pumpedUp") == charge, "查看不会消耗蓄力");
				if (charge == 2 && angry) h.screenshot("goo-charged");
				h.closeInfoWindows();
			}
		}
		checkBase(h, new Albino(), "1~4", "0~1", "8");
		checkBase(h, new GiantWorm(), "1~3", "0~2", "8");
		checkBase(h, new Mayfly(), "0", "0~2", "8");
		checkBase(h, new Dog(), "2~5", "1~2", "12");
		checkBase(h, new Goblin(), "2~3", "1~3", "14");
		checkBase(h, new CausticSlime(), "2~5", "0", "12");
		checkBase(h, new Bandit(), "1~10", "0~3", "12");
		checkBase(h, new Prisoner(), "2~12", "1~4", "15");
		checkBase(h, new Torturer(), "5", "2", "12");
		checkBase(h, new Grudge(), "4~12", "0", "14");
		checkBase(h, new Drake(), "8~15", "2~4", "20");
		checkBase(h, new GnollZealot(), "5~10", "0~6", "18");
		StoneSpirit stone = new StoneSpirit();
		stone.state = stone.SLEEPING;
		checkBase(h, stone, "4~8", "0~5", "25");
		stone.state = stone.HUNTING;
		checkBase(h, stone, "10~25", "5~10", "25");
		h.setTerrain(stone.pos, Terrain.GRASS);
		checkBase(h, stone, "4~8", "0~5", "25");
		h.setTerrain(stone.pos, Terrain.EMPTY);
		checkBase(h, new Gorgon(), "15~25", "1~8", "30");
		checkBase(h, new ShieldMage(), "10~16", "1~6", "30");
		checkBase(h, new Artillerist(), "12~18", "1~6", "26");
		RoyalGuard guard = new RoyalGuard();
		checkBase(h, guard, "?", "?", "30");
		guard.takeWeapon();
		checkBase(h, guard, "5~10", "1~8", "30");
		checkBase(h, new DemonLord(), "?", "1~10", "30");
		checkBase(h, new ClusteredSkeleton(), "20~35", "2~6", "35");
		checkBase(h, new Deminion(), "1", "0~5", "30");
		checkBase(h, new Deviloon(), "20~30", "0~10", "20");
		checkBase(h, new Acidic(), "30~40", "0~16", "36");
		checkBase(h, new Necromancer(), "?", "0~5", "?");
		checkBase(h, new SpectralNecromancer(), "?", "0~5", "?");
		checkBase(h, new Necromancer.NecroSkeleton(), "2~10", "0~5", "12");
		checkBase(h, new RipperDemon(), "15~25", "0~4", "30");
		checkBase(h, new WardenPrototype(100), "2~7", "1~4", "12");
		checkBase(h, new WardenPrototype(175), "4~10", "2~6", "16");

		Skeleton bone = h.spawn(new Skeleton(), Arena.c(11, 9));
		h.world("咒法学派", () -> {
			Hero hero = Dungeon.hero;
			hero.subClass = HeroSubClasses.DICE_MAGE;
			hero.talents.get(2).put(Talent.SCHOOL_CONJURATION, 1);
			Buff.affect(hero, MagicPoint.class).learnSpell(ExecuteSpell.class);
			bone.HT = bone.HP = ExecuteSpell.threshold(hero) + 7;
			Buff.affect(bone, Barrier.class).setShield(12);
		});
		show(h, bone);
		values = values(h);
		h.check(values[0].text().equals("0.75") && values[1].text().equals("1.25")
				&& values[2].text().equals("1.0"), "骷髅突刺打击斩击倍率");
		WndInfoMob window = h.findWindow(WndInfoMob.class);
		String details = h.get(() -> Reflect.call(window, "info", new Class<?>[]{Mob.class}, bone));
		h.check(details.contains("护盾：_12_")
				&& details.contains("诛杀门槛：_" + ExecuteSpell.threshold(Dungeon.hero) + "_，还需削减_7_生命。"),
				"诛杀只看生命，护盾另列");
		h.screenshot("dice-stats");
		h.world("核对龙核详情", () -> {
			DragonCore core = new DragonCore();
			checkForm(h, window, core, false);
			String coreInfo = Reflect.call(window, "info", new Class<?>[]{Mob.class}, core);
			h.check(coreInfo.contains(Messages.get(WndInfoMob.class, "shield", 0)) && coreInfo.contains("诛杀门槛"),
					"龙核仍显示咒法学派的护盾与诛杀提示");
		});
		h.closeInfoWindows();
		h.world("高阶咒法", () -> {
			Dungeon.hero.talents.get(2).put(Talent.SCHOOL_CONJURATION, 2);
			Dungeon.hero.buff(MagicPoint.class).learnedSpells().remove(ExecuteSpell.class);
		});
		show(h, bone);
		WndInfoMob higher = h.findWindow(WndInfoMob.class);
		String upgraded = h.get(() -> Reflect.call(higher, "info", new Class<?>[]{Mob.class}, bone));
		h.check(upgraded.contains("护盾：_12_") && !upgraded.contains("诛杀门槛"), "遗忘诛杀后只提示护盾");
		h.closeInfoWindows();
		int lines = h.get(() -> Math.max(80, PixelScene.uiCamera.height / 5 + 1));
		Rat longInfo = new Rat() {
			@Override public String info() {
				StringBuilder text = new StringBuilder();
				for (int i = 0; i < lines; i++) text.append("很长的说明文字。\n");
				text.append("最后一行。");
				return text.toString();
			}
		};
		longInfo.pos = rat.pos;
		longInfo.HP = longInfo.HT = 12345;
		show(h, longInfo);
		h.check(values(h)[8].text().equals("12345/12345"), "长血量不截断或遮挡相邻伤害");
		WndInfoMob longWindow = h.findWindow(WndInfoMob.class);
		h.check(h.get(() -> {
			for (Gizmo child : Reflect.<List<Gizmo>>get(longWindow, "members")) {
				if (child instanceof DiceMageUI.HealthPips) {
					DiceMageUI.HealthPips pips = (DiceMageUI.HealthPips) child;
					return pips.height() > 0 && pips.bottom() + 9 <= 38;
				}
			}
			return false;
		}), "高血量生命格为状态栏留出空间");
		ScrollPane scroll = h.get(() -> {
			for (Gizmo child : Reflect.<List<Gizmo>>get(longWindow, "members")) {
				if (child instanceof ScrollPane) return (ScrollPane) child;
			}
			return null;
		});
		h.require(scroll != null && h.get(() -> scroll.content().height() > scroll.height()), "长说明可滚动");
		h.screenshot("long-stats");
		h.input("滚至说明末尾", () -> scroll.setScrollY(scroll.content().height()));
		h.frames(3);
		h.check(h.get(() -> scroll.content().camera.scroll.y > 0
				&& Math.abs(scroll.content().camera.scroll.y + scroll.height() - scroll.content().height()) < 0.01f),
				"滚动可达说明最后一行");
		h.screenshot("long-bottom");
		h.input("回到说明开头", () -> scroll.setScrollY(0));
		h.check(h.get(() -> scroll.content().camera.scroll.y == 0), "长说明能滚回顶部");
		h.closeInfoWindows();
		h.world("友方", () -> bone.alignment = Char.Alignment.ALLY);
		show(h, bone);
		h.check(values(h) == null, "友方不出现敌人面板");
		h.closeInfoWindows();

		h.world("登顶挑战", () -> Buff.affect(Dungeon.hero, AscensionChallenge.class));
		Dog dog = h.spawn(new Dog(), Arena.c(8, 10));
		show(h, dog);
		RenderedTextBlock[] ascent = values(h);
		h.check(ascent[9].text().equals("24~60") && ascent[10].text().equals("12~24")
				&& ascent[11].text().equals("48") && ascent[12].text().equals("144"), "返程猎犬按实际强化显示基础攻防");
		h.closeInfoWindows();
		checkBase(h, new Necromancer(), "?", "0~20", "?");
		DM175 regional = new DM175();
		regional.strengthenForRegion();
		checkBase(h, regional, "13~43", "3~15", "40");
		Elemental.FireElemental fire = h.spawn(new Elemental.FireElemental(), Arena.c(9, 10));
		show(h, fire);
		h.check(values(h)[11].text().equals("33.4"), "缺少攻击数据时仍显示返程闪避");
		h.closeInfoWindows();
		h.world("豁免返程强化", () -> Buff.affect(dog, AscensionChallenge.AscensionBuffBlocker.class));
		checkBase(h, dog, "2~5", "1~2", "12");
	}

	private static void checkBase(H h, Mob mob, String damage, String armor, String accuracy) {
		mob.alignment = Char.Alignment.ENEMY;
		mob.pos = Arena.c(8, 10);
		show(h, mob);
		RenderedTextBlock[] stats = values(h);
		h.check(stats[9].text().equals(damage) && stats[10].text().equals(armor)
				&& stats[12].text().equals(accuracy), mob.name() + " 基础伤害、护甲和精准");
		if (mob.maxLvl < 0) h.check(stats[15].text().equals("0"), mob.name() + " 不显示内部等级上限");
		if (mob instanceof RoyalGuard && ((RoyalGuard) mob).equipment() == null) h.screenshot("guard-unarmed");
		h.closeInfoWindows();
	}

	private static void checkForm(H h, WndInfoMob window, Mob mob, boolean expected) {
		String text = Reflect.call(window, "info", new Class<?>[]{Mob.class}, mob);
		String line = Messages.get(WndInfoMob.class, "attack_form", WeaponMatchup.attackForm(mob).label());
		h.check(text.contains(line) == expected && text.contains(mob.info()),
				mob.getClass().getSimpleName() + (expected ? " 保留普攻类型" : " 省略普攻类型"));
	}

	private static void show(H h, Mob mob) {
		h.world("查看目标", () -> GameScene.show(new WndInfoMob(mob)));
		h.frames(5);
	}

	private static RenderedTextBlock[] values(H h) {
		WndInfoMob window = h.findWindow(WndInfoMob.class);
		return h.get(() -> {
			if (window.camera.width > PixelScene.uiCamera.width) {
				throw new AssertionError("怪物窗口横向超出屏幕");
			}
			for (Gizmo child : Reflect.<List<Gizmo>>get(window, "members")) {
				if (child instanceof Component && child.getClass().getSimpleName().equals("MobStats")) {
					Image[] icons = Reflect.get(child, "icons");
					RenderedTextBlock[] labels = Reflect.get(child, "values");
					for (int i = 0; i < 16; i++) {
						Image icon = icons[i];
						boolean skull = i == 3 || i == 4;
						String sheet = i < 3 ? Assets.Effects.WEAPON_MATCHUP : Assets.Effects.MOB_STATS;
						if (skull) sheet = com.shatteredpixel.shatteredpixeldungeon.SPDSettings.NORMAL_SKIN()
								? Assets.Interfaces.NORMAL_ICONS : Assets.Interfaces.ICONS;
						int column = skull ? 0 : i < 3 ? i * 8 : i % 8 * 7;
						if (icon.texture != TextureCache.get(sheet)
								|| Math.round(icon.frame().left * icon.texture.width) != column
								|| Math.round(icon.frame().top * icon.texture.height) != (skull ? 80 : i / 8 * 7)) {
							throw new AssertionError("属性图标来源或顺序不符 " + i);
						}
						if (Math.abs(icon.width() - 7) > 0.001f || Math.abs(icon.height() - 7) > 0.001f
								|| icon.x + icon.width() > labels[i].left()
								|| labels[i].right() > ((Component) child).right() + 0.5f
								|| (i > 0 && icon.y == icons[i-1].y && labels[i-1].right() > icon.x)) {
							throw new AssertionError("属性图标或文字越界 " + i);
						}
					}
					return labels;
				}
			}
			return null;
		});
	}
}
