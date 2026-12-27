package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.AscensionChallenge;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Imp;
import com.shatteredpixel.shatteredpixeldungeon.levels.CityLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.VaultLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.branches.Branches;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.PoisonDartTrap;
import com.shatteredpixel.shatteredpixeldungeon.messages.Languages;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.MenuPane;
import com.watabou.noosa.BitmapText;
import com.watabou.noosa.Image;
import com.watabou.utils.Random;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class ImpVaultFloor implements Scenario {
	public String describe() { return "宝库入口强度、首领房地砖和分支名布局"; }

	private void checkLabel(H h, MenuPane menu, int width) {
		menu.setPos(width - MenuPane.WIDTH, 1);
		BitmapText depth = Reflect.get(menu, "depthText");
		BitmapText challenges = Reflect.get(menu, "challengeText");
		Image icon = Reflect.get(menu, "challengeIcon");
		h.check("V1".equals(depth.text()) && depth.x >= 81
				&& depth.x + depth.width() <= Reflect.<com.shatteredpixel.shatteredpixeldungeon.ui.Button>get(menu, "btnJournal").left()+0.25f,
				Messages.lang() + " 宽度 " + width + " 宝库层号位于生命条与日志之间");
		float offset = challenges.x + challenges.width()/2 - icon.x - icon.width()/2;
		h.check(Math.abs(offset) <= 0.5f && challenges.y >= PixelScene.align(icon.y + icon.height()) && challenges.y == depth.y,
				"挑战数 " + challenges.text() + " 居中，偏差 " + offset + "，图标下沿 " + (icon.y + icon.height())
						+ "，文字纵坐标 " + challenges.y + "/" + depth.y);
		h.check(challenges.x >= 81 && (challenges.y + challenges.baseLine() <= depth.y
				|| challenges.x + challenges.width() <= depth.x)
				&& (PixelScene.align(icon.y + icon.height()) <= depth.y || icon.x + icon.width() <= depth.x), "挑战图标和数量不遮挡层号");
	}

	private void checkScaling(H h, int entrance) {
		// 新局城市有四个可选入口，新增的第 23 层沿用第 22 层的强度。
		int depth = Math.min(19, entrance - 3);
		int poison = depth == 17 ? 19 : depth == 18 ? 20 : 21;
		h.check(Branches.VAULT.equals(Dungeon.branchId) && Dungeon.depth == 1 && Imp.Quest.entranceDepth == entrance
				&& Dungeon.scalingDepth() == depth, "保存局部层号，读档恢复入口强度");
		Burning burning = new Burning();
		Reflect.set(burning, "left", 20f);
		int expected = 0;
		Random.pushGenerator(32);
		try {
			for (int i = 0; i < 20; i++) expected += Char.combatRoll(1, 3 + depth/4);
		} finally {
			Random.popGenerator();
		}
		Random.pushGenerator(32);
		try {
			h.check(burning.remainingDamage() == expected, "同种子燃烧伤害与主线入口一致");
		} finally {
			Random.popGenerator();
		}
		PoisonDartTrap trap = new PoisonDartTrap();
		trap.set(Dungeon.hero.pos);
		h.require(Dungeon.level.traps.get(trap.pos) == null, "中心无陷阱");
		Dungeon.level.traps.put(trap.pos, trap);
		h.check(Reflect.<Integer>call(trap, "poisonAmount", new Class<?>[0]) == poison, "固定毒镖按入口强度");
		Buff.affect(Dungeon.hero, AscensionChallenge.class);
		h.check(Dungeon.scalingDepth() == 26 && Reflect.<Integer>call(trap, "poisonAmount", new Class<?>[0]) == poison,
				"登顶挑战不改变固定陷阱强度");
		Dungeon.level.traps.remove(trap.pos);
		h.check(Reflect.<Integer>call(trap, "poisonAmount", new Class<?>[0]) == 25, "回收陷阱按登顶强度");
		Buff.detach(Dungeon.hero, AscensionChallenge.class);
	}

	public void run(H h) {
		h.newGame(HeroClasses.WARRIOR, "CAVERN");
		ImpVault.openEntrance(h, 20);
		int entrance = h.get(() -> Dungeon.depth);
		h.require(entrance >= 20 && entrance <= 23, "新局小恶魔出现在城市的委托层");
		ImpVault.confirmEntrance(h);
		h.placeHero(h.get(() -> Dungeon.level.pointToCell(((VaultLevel)Dungeon.level).finalRoom().center())));
		h.world("模拟启用新手引导的设备载入宝库", () -> {
			Dungeon.challenges |= Challenges.NO_FOOD;
			SPDSettings.intro(true);
		});
		h.saveAndReload();
		h.check(h.get(() -> !SPDSettings.intro() && IntroAfterRestore.controlsVisible()),
				"分支第一层不能被主线教学锁住界面");
		h.frames(40);
		h.screenshot("vault-floor");
		h.world("检查支线强度与贴图", () -> {
			h.check(Dungeon.level.tilesTex().equals(Assets.Environment.TILES_VAULT)
					&& new CityLevel().tilesTex().equals(Assets.Environment.TILES_CITY), "宝库和主线城市图集隔离");
			checkScaling(h, entrance);
			Languages language = Messages.lang();
			try {
				for (Languages lang : new Languages[]{Languages.CHINESE, Languages.ENGLISH}) {
					Messages.setup(lang);
					int original = Dungeon.challenges;
					for (int flags : new int[]{original, Challenges.MAX_VALUE & ~Challenges.TEST_MODE}) {
						Dungeon.challenges = flags;
						MenuPane menu = new MenuPane();
						for (int width : new int[]{135, 144, 160, 240}) checkLabel(h, menu, width);
						menu.destroy();
					}
					Dungeon.challenges = original;
				}
			} finally {
				Messages.setup(language);
			}
			MenuPane current = Reflect.get(ShatteredPixelDungeon.scene(), "menu");
			h.check("V1".equals(Reflect.<BitmapText>get(current, "depthText").text()), "读档后保留宝库缩写");
		});
	}
}
