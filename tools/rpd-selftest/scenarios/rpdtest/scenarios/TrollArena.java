package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Vulnerable;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.TrollGod;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.BookshelfBlock;
import com.shatteredpixel.shatteredpixeldungeon.journal.MobBestiary;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.TrollGodLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.TrollRitual;
import com.shatteredpixel.shatteredpixeldungeon.levels.branches.FloorLayout;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.ui.BossHealthBar;
import com.watabou.utils.Random;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;
import java.util.ArrayList;

/** 用真实入口和封门验证三处多格目标。其余场景也从同一张地图开始。 */
public class TrollArena implements Scenario {
	static final int STARTING_SHELVES = 48;

	public String describe() { return "巨魔神的部件、寻路、弹道、预警与读档"; }

	static int c(int x, int y) { return x + (y + TrollGodLevel.PART_HEIGHT)*TrollGodLevel.WIDTH; }
	static TrollGodLevel arena() { return (TrollGodLevel)Dungeon.level; }
	static TrollRitual clock() { return Reflect.get(arena(), "ritual"); }
	static ArrayList<TrollRitual.Cast> pending() { return Reflect.get(clock(), "pending"); }

	static void enter(H h) {
		Arena.start(h);
		h.setHeroHP(1500, 1500);
		h.world("扩层", () -> Dungeon.layout = FloorLayout.EXPANDED);
		h.gotoLevel(30, TrollGodLevel.class);
	}

	static void start(H h) {
		enter(h);
		h.world("封门", () -> {
			if (!arena().locked) arena().seal();
		});
		h.frames(5);
	}

	static void hold() {
		int[] timers = Reflect.get(clock(), "cooldown");
		java.util.Arrays.fill(timers, 1000);
	}

	static TrollRitual.Cast prepare(int slot, TrollRitual.Skill skill) {
		Reflect.call(clock(), "prepare", new Class<?>[]{TrollGodLevel.class, int.class, TrollRitual.Skill.class},
				arena(), slot, skill);
		return pending().get(pending().size()-1);
	}

	// 只固定本次蓄力的随机输入，走实际选向、预警和入队逻辑。
	static TrollRitual.Cast beam(int step) {
		Random.pushGenerator(step == 1 ? 2L : step == -1 ? 5L : 0L);
		try {
			return prepare(TrollGodLevel.BODY, TrollRitual.Skill.BEAM);
		} finally {
			Random.popGenerator();
		}
	}

	static void release(TrollRitual.Cast cast) {
		Reflect.call(clock(), "release", new Class<?>[]{TrollGodLevel.class, TrollRitual.Cast.class}, arena(), cast);
	}

	static void checkParts(H h) {
		TrollGodLevel level = arena();
		h.require(level.locked && clock() != null, "封门后启动独立技能时钟");
		h.check(Actor.all().stream().filter(TrollRitual.class::isInstance).count() == 1, "只运行一个技能时钟");
		h.check(BossHealthBar.getBossCount() == 3, "三个血条");
		for (int slot = 0; slot < 3; slot++) {
			TrollGod part = level.part(slot);
			h.require(part != null, "部件在场 " + slot);
			h.check(part.HT == (slot == 0 ? 1200 : 600) && part.slot() == slot, "部件血量 " + slot);
			h.check(part.defenseSkill(Dungeon.hero) == (slot == 0 ? 25 : 20), "可见时的闪避 " + slot);
			h.check(Char.hasProp(part, Char.Property.BOSS) && Char.hasProp(part, Char.Property.DEMONIC)
					&& Char.hasProp(part, Char.Property.IMMOVABLE), "首领、恶魔、不可移动 " + slot);
			h.check(BossHealthBar.isAssigned(part), "血条归属 " + slot);
			h.check(MobBestiary.BOSSES.entities().contains(part.getClass()), "图鉴 " + slot);
			h.check(Messages.isAvailable(part.getClass(), "name") && Messages.isAvailable(part.getClass(), "desc")
					&& Messages.isAvailable(part.getClass(), "ghost_1"), "名称、描述与幽灵对话 " + slot);
			int anchor = level.anchor(slot);
			h.check(part.flying && part.sprite.width() == 96 && part.sprite.height() == 160, "浮空部件为六格宽、十格高 " + slot);
			for (int y = 0; y < 10; y++) {
				for (int x = -3; x <= 2; x++) {
					int cell = anchor + x - y*level.width();
					h.check(level.findMob(cell) == part && !level.passable[cell] && !level.avoid[cell]
							&& !level.canBuildAt(cell), "占位与点选 " + cell);
				}
			}
			h.check(level.distance(anchor-3+level.width(), anchor) == 1, "左下角可近战 " + slot);
			h.check(level.distance(anchor, anchor+2+level.width()) == 1, "右下角可近战 " + slot);
			Ballistica shot = new Ballistica(anchor+5*level.width()+2, anchor+2, Ballistica.PROJECTILE);
			h.check(shot.collisionPos == anchor && shot.dist == 5 && shot.path.get(shot.dist) == anchor,
					"射中右缘只命中该部件 " + slot);
		}
	}

	@Override
	public void run(H h) {
		enter(h);
		h.world("检查战前场地", () -> {
			TrollGodLevel a = arena();
			int challenges = Dungeon.challenges;
			try {
				Dungeon.challenges |= Challenges.DARKNESS;
				h.check(new TrollGodLevel().viewDistance == 2, "黑暗挑战沿用原来的视野限制");
			} finally {
				Dungeon.challenges = challenges;
			}
			h.require(!a.locked && a.width() == 20 && a.height() == 27 && a.fieldTop() == 11, "内场为 18×15，入场未封门");
			h.check(a.entrance() == c(10,15) && a.exit() == c(10,1) && a.map[a.exit()] != Terrain.EXIT,
					"进出口分列两端");
			Heap heap = a.heaps.get(a.entrance()-1);
			h.require(heap != null && heap.peek() instanceof BookshelfBlock && heap.peek().quantity() == STARTING_SHELVES,
					"入口边有 " + STARTING_SHELVES + " 个书架");
			h.check(!a.activateTransition(Dungeon.hero, a.getTransition(a.exit())), "开战前不能借出口跳关");
			h.check(clock() == null && !BossHealthBar.isAssigned(), "战前没有技能时钟或血条");
		});
		h.frames(8);
		h.screenshot("entrance");
		h.walkTo(c(10,13));
		h.frames(8);
		h.world("开战后部件和投射物", () -> checkParts(h));
		h.screenshot("parts");
		h.world("改造地面不能挤占巨魔神", () -> {
			int edge = arena().anchor(1)-arena().width()-1;
			Level.set(edge, Terrain.WATER);
			h.check(!arena().passable[edge] && !arena().openSpace[edge], "造水仍保留左手占位");
		});
		h.world("单独观察左手蓄力", () -> {
			hold();
			int[] timers = Reflect.get(clock(), "cooldown");
			timers[1] = 1;
		});
		h.rest(1);
		h.frames(12);
		h.world("左手读条", () -> {
			h.require(pending().size() == 1 && pending().get(0).slot == TrollGodLevel.LEFT, "冷却结束时左手预警");
			TrollRitual.Cast cast = pending().get(0);
			h.check(cast.skill == TrollRitual.Skill.PUNCH && cast.turns == 2
					|| cast.skill == TrollRitual.Skill.SLAM && cast.turns == 3, "飞拳两回合或掌击三回合");
			h.check(arena().part(0).buff(Vulnerable.class) != null
					&& arena().part(0).buff(Vulnerable.class).visualcooldown() == cast.turns
					&& arena().part(2).buff(Vulnerable.class) != null && arena().part(1).buff(Vulnerable.class) == null,
					"左手蓄力时另两个部件易伤");
			h.check(arena().part(1).away() && arena().part(1).isInvulnerable(Char.class), "左手腾空");
		});
		int[] lanes = h.get(() -> pending().get(0).targets.clone());
		h.screenshot("warning");
		h.saveAndReload();
		h.frames(8);
		h.world("保存中的预警和手", () -> {
			checkParts(h);
			h.check(pending().size() == 1 && java.util.Arrays.equals(lanes, pending().get(0).targets)
					&& arena().part(1).away(), "读档恢复预警和离场状态");
		});
		h.screenshot("reload");
	}
}
