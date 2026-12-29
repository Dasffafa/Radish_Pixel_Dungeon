package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.HealingBlocked;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.definition.subclasses.Druid;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DruidSunflower;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DruidVines;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.custom.testmode.TestArenaLevel;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfBlastWave;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.branches.Branches;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.InterlevelScene;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndDruidSkills;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import com.watabou.noosa.Game;
import com.watabou.utils.PathFinder;
import java.util.List;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class DruidPlants implements Scenario {
	public String describe() {
		return "荆棘藤和太阳花点选位置、能量、替换、扎根和无耗时收回";
	}

	private void start(H h) {
		Arena.start(h, HeroClasses.HUNTRESS);
		h.world("德鲁伊的法术书", () -> {
			Hero hero = Dungeon.hero;
			hero.lvl = 30;
			hero.subClass = HeroSubClasses.DRUID;
			Talent.initSubclassTalents(hero);
			Druid.gainEnergy(hero, 40);
		});
	}

	private void cast(H h, int index) {
		h.input("打开法术书", () -> Dungeon.hero.buff(Druid.DruidEnergy.class).doAction());
		WndDruidSkills book = h.findWindow(WndDruidSkills.class);
		h.require(book != null, "出现法术书");
		h.input("选择植物", () -> {
			for (Object b : Reflect.<List<?>>get(book, "members")) {
				if (b instanceof WndDruidSkills.SpellButton && (int) Reflect.get(b, "index") == index) {
					Reflect.call(b, "onClick", new Class<?>[0]);
					return;
				}
			}
			throw new IllegalStateException("未找到法术 " + index);
		});
		h.frames(4);
	}

	private float energy(H h) {
		return h.get(() -> Druid.energy(Dungeon.hero));
	}

	private void invalid(H h, int cell, String label) {
		float before = h.now();
		float energy = energy(h);
		cast(h, 5);
		h.require(!h.get(GameScene::defaultCellSelection), "等待选格");
		h.input(label, () -> GameScene.handleCell(cell));
		h.waitReady();
		h.check(energy(h) == energy && h.now() == before, label + " 未消耗");
	}

	private void ask(H h, int cell) {
		h.tryTap(cell);
		h.frames(7);
		h.require(h.findWindow(WndOptions.class) != null, "询问是否让植物枯萎");
	}

	public void run(H h) {
		start(h);
		int origin = h.heroPos();
		int cell = Arena.c(11, 10);
		int wall = Arena.c(10, 9);
		int occupied = Arena.c(9, 10);
		Arena.dummy(h, occupied);
		h.world("墙和通道", () -> {
			Level.set(wall, Terrain.WALL);
			Level.set(cell, Terrain.OPEN_DOOR);
			Dungeon.observe();
		});
		float before = h.now();
		cast(h, 4);
		h.require(!h.get(GameScene::defaultCellSelection), "荆棘藤等待指定落点");
		h.screenshot("select");
		h.input("取消选格", GameScene::cancelCellSelector);
		h.check(energy(h) == 40 && h.now() == before, "取消不扣费");
		cast(h, 4);
		h.selectCell(cell);
		h.check(h.now() == before + 1 && energy(h) == 30, "荆棘藤实耗10能量和一回合");
		Mob vine = h.get(() -> Dungeon.level.findMob(cell));
		h.require(vine instanceof DruidVines && h.get(() -> Char.hasProp(vine, Char.Property.IMMOVABLE)),
				"荆棘藤在指定门格扎根");
		h.screenshot("vines");
		invalid(h, wall, "墙壁");
		invalid(h, occupied, "已有敌人");
		invalid(h, Arena.c(12, 10), "相距两格");
		invalid(h, origin, "自己脚下");
		h.world("不能在视野之外种植", () -> {
			int unseen = Arena.c(10, 11);
			Dungeon.level.heroFOV[unseen] = false;
			h.check(!Druid.summonSunflower(Dungeon.hero, unseen), "视野外不生效");
			Dungeon.observe();
			h.check(vine.isActive() && Actor.findChar(cell) == vine, "无效操作不替换原来的藤蔓");
		});
		before = h.now();
		ask(h, cell);
		h.screenshot("keep");
		h.chooseOption(1);
		h.check(h.heroPos() == origin && h.now() == before && h.get(() -> vine.pos == cell && vine.isActive()),
				"保留植物不换位、不耗时");
		cast(h, 5);
		h.selectCell(cell);
		h.check(h.now() == before + 1 && energy(h) == 0, "原位改种只耗30能量和一回合");
		h.check(h.get(() -> Actor.findChar(cell) instanceof DruidSunflower && !Dungeon.level.mobs.contains(vine)),
				"替换后原位置只留太阳花");
		h.saveAndReload();
		Mob flower = h.get(() -> Dungeon.level.findMob(cell));
		h.require(flower instanceof DruidSunflower && h.get(() -> Char.hasProp(flower, Char.Property.IMMOVABLE)),
				"读档后太阳花仍扎根");
		h.world("冲击波不能推走扎根的植物", () -> {
			Ballistica trajectory = new Ballistica(cell, Arena.c(14, 10), Ballistica.PROJECTILE);
			WandOfBlastWave.throwChar(flower, trajectory, 2, false, false, Dungeon.hero);
			h.check(flower.pos == cell && Actor.findChar(cell) == flower, "冲击波没有移动太阳花");
		});
		h.placeHero(Arena.c(15, 10));
		h.world("重新观察", Dungeon::observe);
		int pos = h.heroPos();
		int kills = h.get(() -> Statistics.enemiesSlain);
		before = h.now();
		ask(h, cell);
		h.screenshot("dismiss");
		h.chooseOption(0);
		h.frames(8);
		h.check(h.heroPos() == pos && h.now() == before && energy(h) == 0, "远处收回不走过去，不耗时也不返能");
		h.check(h.get(() -> Actor.findChar(cell) == null && !Dungeon.level.mobs.contains(flower)
				&& !flower.isActive() && Statistics.enemiesSlain == kills), "格子让出，不计入击杀");
		h.walkTo(cell);
		h.check(h.heroPos() == cell, "移除后能走过原来的门格");
		sharing(h);
		arrival(h);
	}

	private void arrival(H h) {
		h.gotoLevel(2, null);
		int cell = h.get(() -> {
			for (int offset : PathFinder.NEIGHBOURS8) {
				int pos = Dungeon.hero.pos + offset;
				if (Dungeon.level.passable[pos] && !Dungeon.level.solid[pos] && Dungeon.level.heroFOV[pos]
						&& Actor.findChar(pos) == null) return pos;
			}
			return -1;
		});
		h.require(cell != -1, "入口旁有可用的落点");
		h.world("在返程信标的落点种藤蔓", () -> {
			Druid.gainEnergy(Dungeon.hero, 10);
			h.require(Druid.summonVines(Dungeon.hero, cell), "成功在落点种植");
		});
		int kills = h.get(() -> Statistics.enemiesSlain);
		h.gotoLevel(3, TestArenaLevel.class);
		h.world("跨层返回原来的落点", () -> {
			InterlevelScene.mode = InterlevelScene.Mode.RETURN;
			InterlevelScene.returnDepth = 2;
			InterlevelScene.returnBranchId = Branches.MAIN;
			InterlevelScene.returnPos = cell;
			Game.switchScene(InterlevelScene.class);
		});
		h.frames(5);
		h.waitReady();
		h.require(h.get(() -> Dungeon.depth == 2 && Dungeon.hero.pos == cell), "英雄落在信标格");
		h.check(h.get(() -> Dungeon.level.findMob(cell) == null && Actor.findChar(cell) == Dungeon.hero),
				"跨层落点没有英雄与植物叠格");
		h.check(h.get(() -> {
			for (Mob mob : Dungeon.level.mobs) {
				if (mob instanceof DruidVines) {
					return Dungeon.level.passable[mob.pos] && !Dungeon.level.avoid[mob.pos]
							&& Actor.findChar(mob.pos) == mob && mob.pos != cell;
				}
			}
			return false;
		}), "藤蔓移栽到空地并继续扎根");
		h.saveAndReload();
		h.check(h.get(() -> Dungeon.hero.pos == cell && Dungeon.level.findMob(cell) == null
				&& Statistics.enemiesSlain == kills), "读档后落点仍然空出，未触发击杀");
	}

	private void sharing(H h) {
		DruidSunflower flower = new DruidSunflower();
		flower.HT = 20;
		flower.HP = 17;
		h.spawn(flower, Arena.c(10, 10));
		Rat ally = Arena.dummy(h, Arena.c(12, 10));
		h.world("伤痛难愈只限制给英雄的外源治疗", () -> {
			Hero hero = Dungeon.hero;
			hero.HP = 100;
			ally.alignment = Char.Alignment.ALLY;
			ally.HP = 100;
			Rat target = new Rat();
			flower.attackProc(target, 15);
			h.check(flower.HP == 20 && hero.HP == 106 && ally.HP == 106, "平时先自疗3点，余下12点平分");
			Dungeon.challenges |= Challenges.DAMAGE_NO;
			flower.attackProc(target, 12);
			h.check(hero.HP == 107 && ally.HP == 117, "英雄获得1点，剩下11点给队友");
			HealingBlocked.block(hero, 8);
			flower.attackProc(target, 12);
			h.check(hero.HP == 107 && ally.HP == 129, "禁疗英雄不占用其他队友的份额");
			flower.attackProc(target, 210);
			h.check(ally.HP == 293 && (int) Reflect.get(flower, "allyHealing") == 200, "累计治疗仍不超过200点");
		});
	}
}
