/*
 * Radish Pixel Dungeon
 * 分支系统 - 分支注册表
 */

package com.shatteredpixel.shatteredpixeldungeon.levels.branches;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.levels.VaultLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.CavesBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.CavesLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.CityBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.CityLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.ConvictLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.DeadEndLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.HallsBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.HallsLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.LastLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.MiningLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.PrisonBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.PrisonLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.SewerBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.SewerLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.SmallGrassMiniLevel;

import java.util.HashMap;
import java.util.Map;

/**
 * 分支注册表：管理所有注册的分支
 * 
 * 在游戏启动时初始化所有分支配置
 */
public class Branches {
    
    private static final Map<String, Branch> registry = new HashMap<>();
    
    private static final Branch originalMain = createMainBranch(FloorLayout.CLASSIC);

    // 预定义的分支 ID 常量
    public static final String MAIN = "main";
    public static final String MOSS = "moss";
    public static final String VAULT = "vault";
    public static final String MINING = "mining";
    public static final String CONVICT = "convict";
    public static final String TEST = "test";
    
    /**
     * 初始化所有分支（在游戏启动时调用）
     */
    public static void init() {
        registry.clear();
        
        // 主线分支
        register(createMainBranch(FloorLayout.EXPANDED));
        
        // 苔藓分支
        register(createMossBranch());
        
        // 采矿分支
        register(createMiningBranch());
        register(createVaultBranch());
        
        // 传奇重犯副本分支
        register(createConvictBranch());

        // 测试分支（无实际内容，仅验证循环门）
        register(createTestBranch());
    }
    
    /**
     * 注册分支
     */
    public static void register(Branch branch) {
        registry.put(branch.id, branch);
    }
    
    /**
     * 获取分支配置
     */
    public static Branch get(String branchId) {
        if (registry.isEmpty()) {
            init();
        }
        if (MAIN.equals(branchId) && Dungeon.layout == FloorLayout.CLASSIC) return originalMain;
        return registry.get(branchId);
    }
    
    /**
     * 检查分支是否存在
     */
    public static boolean exists(String branchId) {
        if (registry.isEmpty()) {
            init();
        }
        return registry.containsKey(branchId);
    }
    
    /**
     * 获取所有分支 ID
     */
    public static Iterable<String> getAllIds() {
        if (registry.isEmpty()) {
            init();
        }
        return registry.keySet();
    }
    
    // ====== 分支创建方法 ======
    
    private static Branch createMainBranch(FloorLayout layout) {
        @SuppressWarnings("unchecked")
        Class<? extends Level>[] levels = new Class[layout.last + 1];
        levels[0] = DeadEndLevel.class;
        for (int d = 1; d < layout.last; d++) {
            boolean boss = layout.boss(d);
            switch (layout.region(d)) {
                case 0: levels[d] = boss ? SewerBossLevel.class : SewerLevel.class; break;
                case 1: levels[d] = boss ? PrisonBossLevel.class : PrisonLevel.class; break;
                case 2: levels[d] = boss ? CavesBossLevel.class : CavesLevel.class; break;
                case 3: levels[d] = boss ? CityBossLevel.class : CityLevel.class; break;
                case 4: levels[d] = boss ? HallsBossLevel.class : HallsLevel.class; break;
            }
        }
        levels[layout.last] = LastLevel.class;
        return new Branch(MAIN, layout.last, "branch_main", levels);
    }

    private static Branch createMossBranch() {
        // 苔藓分支：2 层
        // 从主线 2 层进入
        @SuppressWarnings("unchecked")
        Class<? extends Level>[] levels = new Class[3];  // 索引 0-2
        levels[0] = DeadEndLevel.class;  // 占位，不使用
        levels[1] = SmallGrassMiniLevel.class;
        levels[2] = SmallGrassMiniLevel.class;  // 第2层
        
        return new Branch(MOSS, 2, "branch_moss", levels);
    }
    
    private static Branch createVaultBranch() {
        @SuppressWarnings("unchecked")
        Class<? extends Level>[] levels = new Class[]{DeadEndLevel.class, VaultLevel.class};
        return new Branch(VAULT, 1, "branch_vault", levels);
    }

    private static Branch createMiningBranch() {
        // 采矿分支：1 层（巨魔铁匠任务）
        // 从主线洞穴区域的铁匠房间进入
        @SuppressWarnings("unchecked")
        Class<? extends Level>[] levels = new Class[2];  // 索引 0-1
        levels[0] = DeadEndLevel.class;  // 占位，不使用
        levels[1] = MiningLevel.class;
        
        return new Branch(MINING, 1, "branch_mining", levels);
    }

    private static Branch createTestBranch() {
        @SuppressWarnings("unchecked")
        Class<? extends Level>[] levels = new Class[3];
        levels[0] = DeadEndLevel.class;
        levels[1] = com.shatteredpixel.shatteredpixeldungeon.levels.CycleTestLevel.class;
        levels[2] = com.shatteredpixel.shatteredpixeldungeon.levels.CycleTestLevel.class;
        return new Branch(TEST, 2, "branch_test", levels);
    }

    private static Branch createConvictBranch() {
        // 传奇重犯副本：1 层
        @SuppressWarnings("unchecked")
        Class<? extends Level>[] levels = new Class[2];  // 索引 0-1
        levels[0] = DeadEndLevel.class;  // 占位，不使用
        levels[1] = ConvictLevel.class;

        return new Branch(CONVICT, 1, "branch_convict", levels);
    }
}