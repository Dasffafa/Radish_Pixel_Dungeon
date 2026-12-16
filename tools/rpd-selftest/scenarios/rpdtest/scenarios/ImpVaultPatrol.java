package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.quest.vault.VaultDM100;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.quest.vault.VaultDM200;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.quest.vault.VaultElemental;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.quest.vault.VaultGhoul;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.quest.vault.VaultGolem;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.quest.vault.VaultRat;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.quest.vault.VaultShaman;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.quest.vault.VaultSkeleton;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.quest.vault.VaultBossElemental;
import com.shatteredpixel.shatteredpixeldungeon.challenge.SnakeBiteChallengeManager;
import com.watabou.utils.Bundle;
import rpdtest.Reflect;
import rpdtest.H;
import rpdtest.Scenario;

import java.util.Arrays;

public class ImpVaultPatrol implements Scenario {
	public String describe() { return "宝库守卫的调查状态、路线读档与普通老鼠对照"; }

	public void run(H h) {
		Arena.start(h);
		Mob[] sentries = {new VaultSkeleton(), new VaultGhoul(), new VaultGolem()};
		int[] home = {Arena.c(5, 5), Arena.c(10, 5), Arena.c(15, 5)};
		int[] fixedIds = new int[sentries.length];
		for (int i = 0; i < sentries.length; i++) {
			Mob sentry = h.spawn(sentries[i], home[i]);
			fixedIds[i] = h.get(sentry::id);
			h.world("守卫离岗后丢失目标", () -> {
				sentry.pos += 2;
				sentry.sprite.place(sentry.pos);
				sentry.state = sentry.HUNTING;
				sentry.state.act(false, false);
			});
		}
		Mob[] guards = h.get(() -> new Mob[]{new VaultDM100(), new VaultDM200(), new VaultGhoul(),
				new VaultGolem(), new VaultRat(), new VaultShaman(), new VaultSkeleton(),
				new VaultElemental.Fire(), new VaultElemental.Frost(), new VaultElemental.Shock()});
		Rat rat = h.spawn(new Rat(), Arena.c(11, 10));
		int ratId = h.get(rat::id);
		int[] ids = new int[guards.length];
		for (int i = 0; i < guards.length; i++) {
			Mob m = guards[i];
			h.spawn(m, Arena.c(5 + 2 * (i % 5), i < 5 ? 7 : 13));
			ids[i] = h.get(m::id);
			h.world("巡逻中收到警报", () -> {
				m.setupStealthGameplayWanderPositions(new int[]{m.pos, m.pos + 1}, 1);
				m.aggro(Dungeon.hero);
				m.state = m.WANDERING;
				m.state.act(true, true);
				h.check(m.investigatingVault(), m.getClass().getSimpleName() + "先调查");
			});
		}
		h.world("普通老鼠照常追击", () -> {
			rat.aggro(Dungeon.hero);
			rat.state = rat.WANDERING;
			rat.state.act(true, true);
			Bundle b = new Bundle();
			rat.storeInBundle(b);
			h.check(rat.state == rat.HUNTING && !rat.investigatingVault(), "非宝库单位立即追击");
			h.check(!b.contains("patrol_cells") && !b.contains("patrol_index"), "非宝库单位不写入巡逻存档");
		});
		h.saveAndReload();
		h.world("检查读档与后续索敌", () -> {
			for (int i = 0; i < fixedIds.length; i++) {
				Mob sentry = (Mob)Actor.findById(fixedIds[i]);
				h.check(sentry.state == sentry.WANDERING && (int)Reflect.get(sentry, "target") == home[i],
						sentry.getClass().getSimpleName() + "读档后仍以原岗位为目标");
				Bundle saved = new Bundle();
				sentry.storeInBundle(saved);
				h.check(Arrays.equals(saved.getIntArray("patrol_cells"), new int[]{home[i]}), "读档保留独立岗位");
				sentry.fieldOfView = new boolean[Dungeon.level.length()];
				Dungeon.level.updateFieldOfView(sentry, sentry.fieldOfView);
				sentry.state.act(false, false);
				h.check(Dungeon.level.adjacent(sentry.pos, home[i]), "离岗守卫向原岗位移动");
				sentry.state.act(false, false);
				h.check(sentry.pos == home[i], "守卫回到原岗位");
			}
			h.check(SnakeBiteChallengeManager.isMobClassBlacklisted(VaultBossElemental.class), "蛇咬挑战保留宝库首领专用精灵");
			Mob plain = (Mob) Actor.findById(ratId);
			h.check(plain != null && plain.state == plain.HUNTING && !plain.investigatingVault(), "读档后普通老鼠仍在追击");
			for (int id : ids) {
				Mob m = (Mob) Actor.findById(id);
				h.require(m != null, "守卫能恢复");
				String who = m.getClass().getSimpleName();
				Bundle b = new Bundle();
				m.storeInBundle(b);
				h.check(m.investigatingVault(), who + "恢复调查状态");
				h.check(Arrays.equals(b.getIntArray("patrol_cells"), new int[]{m.pos, m.pos + 1}) && b.getInt("patrol_index") == 1, who + "恢复巡逻路线");
				h.require(m.isTargeting(Dungeon.hero), who + "读档后保留调查目标");
				m.state.act(true, true);
				h.check(m.state == m.HUNTING && m.isTargeting(Dungeon.hero), who + "调查后追击");
			}
		});
	}
}
