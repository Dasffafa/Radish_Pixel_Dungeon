package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GnollGuard;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Blindness;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.BreakBallEntity;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DemonSpawner;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RipperDemon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.BreakBall;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import rpdtest.H;
import rpdtest.Scenario;

public class BallBlockade implements Scenario {
	public String describe() { return "追击中击破封路球，短路、远路、隐身、回调、撕裂者与血巢"; }

	private static final int FRONT = Arena.c(11, 10);
	private static final int BACK = Arena.c(12, 10);

	public static class Hunter extends Rat {
		int attacks;
		Char struck;
		BreakBallEntity recall;

		public Hunter() { state = HUNTING; }
		public boolean chasing() { return state == HUNTING && enemy == Dungeon.hero; }
		@Override public int attackSkill(Char target) { return INFINITE_ACCURACY; }
		@Override public int damageRoll() { return 6; }

		@Override
		public boolean attack(Char victim, float multiplier, float bonus, float accuracy) {
			attacks++;
			struck = victim;
			return super.attack(victim, multiplier, bonus, accuracy);
		}

		@Override
		protected boolean act() {
			boolean done = super.act();
			if (!done && recall != null) recall.collectToHero();
			return done;
		}
	}

	public static class Guard extends GnollGuard {
		int rolled;
		Char delayTarget;

		public Guard() { state = HUNTING; }
		@Override public int attackSkill(Char target) { return INFINITE_ACCURACY; }
		@Override public int damageRoll() {
			rolled = super.damageRoll();
			return rolled;
		}
		@Override public float attackDelay() {
			delayTarget = enemy;
			return super.attackDelay();
		}
		public boolean chasing() { return state == HUNTING && enemy == Dungeon.hero; }
	}

	private BreakBallEntity ball(H h, int cell) {
		return h.spawn(new BreakBallEntity(new BreakBall()), cell);
	}

	private void corridor(H h) {
		BreakBall item = new BreakBall();
		h.check(new BreakBallEntity(item).HT == 20, "未升级的球仍有20点生命");
		item.level(2);
		BreakBallEntity ball = h.spawn(new BreakBallEntity(item), FRONT);
		h.check(ball.HP == 30 && ball.HT == 30, "放下的球每级增加5点生命");
		Hunter rat = h.spawn(new Hunter(), BACK);
		h.rest(1);
		h.check(h.get(() -> rat.attacks == 1 && rat.struck == ball && rat.chasing() && rat.pos == BACK
				&& ball.HP > 0 && ball.HP < ball.HT && Dungeon.hero.HP == 300), "只对球近战一次，英雄不受伤，追击对象仍是英雄");
		int hp = h.get(() -> ball.HP);
		h.world("有旧路径但无法移动", () -> rat.rooted = true);
		h.rest(1);
		h.check(h.get(() -> ball.HP == hp), "被定身时不把无法移动算在破坏球头上");
		h.world("解除定身", () -> rat.rooted = false);
		h.saveAndReload();
		Hunter loaded = h.get(() -> (Hunter) Actor.findChar(BACK));
		BreakBallEntity saved = h.get(() -> (BreakBallEntity) Actor.findChar(FRONT));
		h.checkFatal(h.get(() -> loaded != null && saved != null && saved.HP == hp && saved.HT == 30 && saved.getSourceItem() != null),
				"读档保留球与当前生命");
		h.world("隐身", () -> Buff.prolong(Dungeon.hero, Invisibility.class, 5f));
		h.rest(1);
		h.check(h.get(() -> saved.HP == hp && loaded.attacks == 0), "看不到英雄时不持续打球");
		h.world("恢复追击", () -> {
			Buff.detach(Dungeon.hero, Invisibility.class);
			loaded.state = loaded.HUNTING;
			saved.HP = 1;
		});
		h.rest(1);
		h.check(h.get(() -> !saved.isAlive() && Actor.findChar(FRONT) == null
				&& loaded.attacks == 1 && Statistics.enemiesSlain == 0), "打碎球只消耗一次攻击，不增加击杀");
		h.rest(1);
		h.check(h.get(() -> loaded.pos == FRONT && loaded.chasing()), "路通后继续追击");
		h.world("清空走廊", () -> {
			loaded.banish();
			if (saved.isAlive()) saved.collectToHero();
		});
	}

	private void detour(H h) {
		BreakBallEntity ball = ball(h, FRONT);
		h.setTerrain(Arena.c(8, 9), Terrain.EMPTY);
		h.setTerrain(Arena.c(14, 9), Terrain.EMPTY);
		Hunter far = h.spawn(new Hunter(), BACK);
		h.rest(2);
		h.check(h.get(() -> far.pos == Arena.c(14, 9) && far.attacks == 0 && ball.HP == ball.HT),
				"即使绕路超过两倍也走向缺口，不在球前等候或往返");
		h.world("移走追兵", far::banish);
		h.setTerrain(Arena.c(8, 9), Terrain.WALL);
		h.setTerrain(Arena.c(14, 9), Terrain.WALL);
		h.setTerrain(Arena.c(11, 9), Terrain.EMPTY);
		Rat other = Arena.dummy(h, Arena.c(11, 9));
		Hunter near = h.spawn(new Hunter(), BACK);
		h.rest(1);
		h.check(h.get(() -> near.attacks == 0 && ball.HP == ball.HT), "绕路只是临时被同伴占据时不打球");
		h.world("同伴让路", other::banish);
		h.rest(1);
		h.check(h.get(() -> near.pos == Arena.c(11, 9) && near.chasing() && near.attacks == 0), "正常从旁绕行");
		h.world("移走追兵和球", () -> { near.banish(); ball.collectToHero(); });
		h.setTerrain(Arena.c(11, 9), Terrain.WALL);
	}

	public void run(H h) {
		Arena.start(h);
		h.fillTerrain(1, 9, 19, 9, Terrain.WALL);
		h.fillTerrain(1, 11, 19, 11, Terrain.WALL);
		h.world("走廊视野", Dungeon::observe);
		corridor(h);
		BreakBallEntity obstacle = ball(h, FRONT);
		Guard guard = h.spawn(new Guard(), BACK);
		h.rest(1);
		h.check(h.get(() -> guard.rolled >= 6 && guard.rolled <= 12 && obstacle.HP < obstacle.HT),
				"贴身清障应使用守卫近战伤害，实掷 " + guard.rolled);
		h.check(h.get(() -> guard.delayTarget == obstacle && guard.chasing() && Dungeon.hero.HP == 300),
				"以球为目标计算攻击耗时，之后仍追击英雄");
		h.world("移走守卫与球", () -> {
			guard.banish();
			if (obstacle.isAlive()) obstacle.collectToHero();
		});
		detour(h);

		BreakBallEntity disappearing = ball(h, FRONT);
		Hunter visible = h.spawn(new Hunter(), BACK);
		h.world("挥击动画中收走球", () -> visible.recall = disappearing);
		h.rest(1);
		h.check(h.get(() -> !disappearing.isAlive() && visible.attacks == 0 && visible.chasing()
				&& Dungeon.hero.HP == 300), "目标消失也恢复行动，不能隔空打到英雄");
		h.world("清场后致盲", () -> {
			visible.banish();
			if (disappearing.isAlive()) disappearing.collectToHero();
			Buff.prolong(Dungeon.hero, Blindness.class, 6f);
			Dungeon.observe();
		});
		BreakBallEntity unseen = ball(h, BACK);
		Hunter hidden = h.spawn(new Hunter(), Arena.c(13, 10));
		h.require(h.get(() -> !hidden.sprite.visible && !unseen.sprite.visible), "双方在英雄视野之外");
		h.rest(1);
		h.check(h.get(() -> hidden.attacks == 1 && hidden.struck == unseen && unseen.HP < unseen.HT),
				"不可见时即时结算");
		h.world("恢复视野", () -> {
			hidden.banish();
			unseen.collectToHero();
			Buff.detach(Dungeon.hero, Blindness.class);
			Dungeon.observe();
		});

		BreakBallEntity target = ball(h, FRONT);
		RipperDemon demon = h.spawn(new RipperDemon(), BACK);
		h.world("撕裂者贴球，英雄距其两格", () -> { target.HP = 1; demon.state = demon.HUNTING; });
		h.rest(1);
		h.check(h.get(() -> !target.isAlive() && Dungeon.hero.HP == 300), "撕裂者不能跳跃时也能清障");
		h.world("移走撕裂者", () -> {
			demon.banish();
			if (target.isAlive()) target.collectToHero();
		});
		h.setTerrain(Arena.c(13, 10), Terrain.WALL);
		BreakBallEntity plug = ball(h, FRONT);
		h.spawn(new DemonSpawner(), BACK);
		h.rest(1);
		h.check(h.get(() -> plug.HP == plug.HT && Actor.findChar(FRONT) == plug), "血巢本身不攻击，不重叠产怪");
		h.world("收回唯一出口的球", plug::collectToHero);
		h.rest(1);
		h.check(h.get(() -> Actor.findChar(FRONT) instanceof RipperDemon), "空出位置后血巢仍按原规则产怪");
	}
}
