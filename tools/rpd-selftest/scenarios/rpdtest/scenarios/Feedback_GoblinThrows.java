package rpdtest.scenarios;

import com.badlogic.gdx.audio.Sound;
import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MonkEnergy.MonkAbility.Focus;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.Goblin;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.GoblinRider;
import com.shatteredpixel.shatteredpixeldungeon.events.EventManager;
import com.shatteredpixel.shatteredpixeldungeon.events.HitCheckEvent;
import com.shatteredpixel.shatteredpixeldungeon.sprites.MissileSprite;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.ClothArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.FishingSpear;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.ThrowingStone;
import com.watabou.noosa.Gizmo;
import com.watabou.noosa.audio.Sample;
import rpdtest.Reflect;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

import rpdtest.H;
import rpdtest.Scenario;

public class Feedback_GoblinThrows implements Scenario {

	@Override
	public String describe() {
		return "石块与投矛只在落地时判定一次，命中与闪避各播放对应音效";
	}

	private static boolean forceHit;
	private static MissileSprite flight;
	private static int drRolls;
	private static int rolls;
	private static final List<String> order = new ArrayList<>();

	private static void aim(HitCheckEvent event) {
		if (!(event.getAttacker() instanceof Goblin)) return;
		if (flight != null && flight.alive) order.add("未落地");
		order.add(event.isMagic() ? "法术判定" : "判定");
		rolls++;
		if (forceHit) event.forceHit();
		else event.forceMiss();
	}

	private static Sound record(String name) {
		return (Sound) Proxy.newProxyInstance(Sound.class.getClassLoader(), new Class<?>[]{Sound.class},
				(obj, method, args) -> {
					if (method.getName().equals("play")) order.add(name);
					return method.getReturnType() == long.class ? 1L : null;
				});
	}

	@Override
	public void run(H h) {
		Arena.start(h);
		GoblinRider rider = h.spawn(new GoblinRider(), Arena.c(15, 10));
		Goblin goblin = h.spawn(new Goblin(), Arena.c(5, 10));
		HashMap<Object, Sound> originals = h.get(() -> Reflect.get(Sample.INSTANCE, "ids"));
		boolean enabled = h.get(() -> Reflect.get(Sample.INSTANCE, "enabled"));
		h.world("监听判定和音效", () -> {
			Dungeon.hero.belongings.armor = new ClothArmor() {
				@Override public int DRMin(int lvl) { drRolls++; return 0; }
				@Override public int DRMax(int lvl) { return 0; }
			};
			HashMap<Object, Sound> sounds = new HashMap<>(originals);
			sounds.put(Assets.Sounds.HIT_STAB, record("矛"));
			sounds.put(Assets.Sounds.HIT, record("石"));
			sounds.put(Assets.Sounds.MISS, record("闪避"));
			Reflect.set(Sample.INSTANCE, "ids", sounds);
			Reflect.set(Sample.INSTANCE, "enabled", true);
			EventManager.registerSubscriber(HitCheckEvent.class, Feedback_GoblinThrows.class, "aim", 0);
			rider.sprite.parent.add(new Gizmo() {
				@Override public void update() {
					List<Gizmo> members = Reflect.get(rider.sprite.parent, "members");
					for (Gizmo g : members) {
						if (g instanceof MissileSprite && g.alive && flight == null) {
							flight = (MissileSprite) g;
							order.add("飞行");
						}
					}
				}
			});
		});
		try {
			for (Goblin attacker : new Goblin[]{rider, goblin}) {
				for (boolean hit : new boolean[]{false, true}) {
					String kind = attacker == rider ? "矛" : "石";
					h.world("发射" + kind, () -> {
						order.clear();
						flight = null;
						drRolls = 0;
						rolls = 0;
						forceHit = hit;
						attacker.aggro(Dungeon.hero);
						attacker.sprite.visible = true;
						boolean immediate = Reflect.call(attacker, "doAttack", new Class<?>[]{Char.class}, Dungeon.hero);
						h.check(!immediate, "可见远程攻击等待动画");
					});
					h.require(h.waitUntil(() -> rolls > 0 && flight != null, 180), "投射物飞行且完成命中判定");
					h.frames(55);
					h.check(h.get(() -> order.equals(List.of("飞行", "判定", hit ? kind : "闪避"))),
							kind + (hit ? "命中" : "落空") + " 顺序为 " + h.get(order::toString));
					h.check(h.get(() -> rolls == 1), "一次投掷只判定一次");
					if (attacker == rider && hit) h.check(drRolls == 1, "投矛命中只结算一次护甲，实际 " + drRolls);
				}
			}
		} finally {
			h.world("恢复声音和事件", () -> {
				EventManager.unregister(Feedback_GoblinThrows.class);
				Reflect.set(Sample.INSTANCE, "ids", originals);
				Reflect.set(Sample.INSTANCE, "enabled", enabled);
			});
		}
		h.world("不强制结果时，武僧凝神可以招架石块和投矛", () -> {
			for (Goblin attacker : new Goblin[]{goblin, rider}) {
				Buff.prolong(Dungeon.hero, Focus.FocusBuff.class, 30f);
				MissileWeapon projectile = attacker == rider ? new FishingSpear() : new ThrowingStone();
				boolean hit = Reflect.call(attacker, "projectileHit",
						new Class<?>[]{Char.class, MissileWeapon.class}, Dungeon.hero, projectile);
				h.check(!hit && Dungeon.hero.buff(Focus.FocusBuff.class) == null,
						projectile.name() + "触发并消耗一次凝神");
			}
		});
	}
}
