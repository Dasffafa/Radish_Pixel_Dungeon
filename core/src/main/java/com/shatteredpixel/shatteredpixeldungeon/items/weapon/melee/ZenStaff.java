package com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.Ratmogrify.TransmogRat;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.CrystalMimic;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mimic;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.GoblinRider;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Thief;
import com.shatteredpixel.shatteredpixeldungeon.events.AttackHitEvent;
import com.shatteredpixel.shatteredpixeldungeon.events.SubscribeEvent;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.keys.Key;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.watabou.utils.Random;

public class ZenStaff extends MeleeWeapon {

	{
		image = ItemSpriteSheet.ZEN_STAFF;
		hitSound = Assets.Sounds.HIT_CRUSH;
		tier = 2;
	}

	@Override
	public int min(int lvl) {
		return 1 + lvl;
	}

	@Override
	public int max(int lvl) {
		return 10 + 2 * lvl;
	}

	private static float chance(int lvl) {
		return Math.max(0f, Math.min(100f, 10f + 2.5f * lvl));
	}

	@Override
	public String statsInfo() {
		return Messages.get(this, "stats_desc", Messages.decimalFormat("0.#", chance(levelKnown ? buffedLvl() : 0)));
	}

	// 普通伤害和斩杀已经结算，致命一击仍然给正常奖励。
	@SubscribeEvent(event = AttackHitEvent.class, priority = -550)
	public static void onHit(AttackHitEvent event) {
		if (!(event.getAttackerWeapon() instanceof ZenStaff) || !(event.getDefender() instanceof Mob)) return;
		Mob mob = (Mob) event.getDefender();
		if (event.getAttacker().alignment != Char.Alignment.ALLY || mob.alignment != Char.Alignment.ENEMY
				|| mob.HP <= 0 || !mob.isActive() || mob.deathMarked || !Dungeon.level.mobs.contains(mob)
				|| Char.hasProp(mob, Char.Property.BOSS) || Char.hasProp(mob, Char.Property.MINIBOSS)
				|| Char.hasProp(mob, Char.Property.BOSS_MINION) || Char.hasProp(mob, Char.Property.NPC)
				|| mob.isInvulnerable(ZenStaff.class) || carriesKeyOrStolenItem(mob)) return;
		if (Random.Float() * 100f < chance(event.getAttackerWeapon().buffedLvl())) mob.banish();
	}

	// 不能让宝箱钥匙或玩家被偷的物品随目标一起消失。
	private static boolean carriesKeyOrStolenItem(Mob mob) {
		if (mob instanceof TransmogRat) mob = ((TransmogRat) mob).getOriginal();
		if (mob instanceof GoblinRider || mob instanceof Thief && ((Thief) mob).item != null) return true;
		if (mob instanceof Mimic && ((Mimic) mob).items != null) {
			// 水晶宝箱怪初始仅有一件奖品，之后追加的是从背包偷走的物品。
			if (mob instanceof CrystalMimic && ((Mimic) mob).items.size() > 1) return true;
			for (Item item : ((Mimic) mob).items) if (item instanceof Key) return true;
		}
		return false;
	}
}
