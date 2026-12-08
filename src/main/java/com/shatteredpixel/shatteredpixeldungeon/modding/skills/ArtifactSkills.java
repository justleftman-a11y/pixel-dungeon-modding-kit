/* SPDX-License-Identifier: GPL-3.0-or-later */
package com.shatteredpixel.shatteredpixeldungeon.modding.skills;

import com.badlogic.gdx.Input;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.modding.aircombat.AirCombat;
import com.shatteredpixel.shatteredpixeldungeon.scenes.CellSelector;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;

/** 키/창 배치와 실제 스킬을 분리하는 작은 등록부. 빈 칸은 시전하지 않는다. */
public final class ArtifactSkills {
    private ArtifactSkills() {}
    public static final int COUNT = 10;
    public static final String[] LABELS = {"Q", "W", "E", "R", "A", "S", "D", "F", "G", "T"};
    private static final int[] KEYS = {Input.Keys.Q, Input.Keys.W, Input.Keys.E, Input.Keys.R,
            Input.Keys.A, Input.Keys.S, Input.Keys.D, Input.Keys.F, Input.Keys.G, Input.Keys.T};
    private static final int[] REQUIRED = {0, 1, 2, 3, 0, 0, 0, 0, 0, 4};
    private static final Skill[] SKILLS = new Skill[COUNT];

    public interface Skill {
        String name();
        String description();
        void select(Hero hero, SkillArtifact artifact);
    }

    public static void register(int slot, Skill skill) {
        if (slot < 0 || slot >= COUNT) throw new IllegalArgumentException("slot must be 0..9");
        SKILLS[slot] = skill;
    }
    public static Skill get(int slot) { return slot >= 0 && slot < COUNT ? SKILLS[slot] : null; }
    public static int indexForKey(int key) {
        for (int i = 0; i < COUNT; i++) if (KEYS[i] == key) return i;
        return -1;
    }
    public static int requiredLevel(int slot) { return REQUIRED[slot]; }
    public static boolean canUse(Hero hero, SkillArtifact artifact, int slot) {
        return hero != null && hero == Dungeon.hero && hero.ready && hero.isAlive() && hero.paralysed == 0
                && artifact != null && artifact.isEquipped(hero) && get(slot) != null
                && artifact.level() >= requiredLevel(slot);
    }
    public static boolean select(Hero hero, SkillArtifact artifact, int slot) {
        if (!canUse(hero, artifact, slot)) return false;
        SKILLS[slot].select(hero, artifact); return true;
    }

    static {
        // 실제 실행되는 범용 예제 세 개. 다른 칸은 register(slot, yourSkill)로 연결한다.
        register(0, new MeleeSkill("단타", "인접한 적을 일반 명중 판정으로 한 번 공격합니다.", 1, AirCombat.HitKind.NORMAL));
        register(1, new MeleeSkill("연타", "인접한 적을 두 번 공격합니다. 명중은 각각 판정하며 전체가 1턴입니다.", 2, AirCombat.HitKind.NORMAL));
        register(4, new MeleeSkill("띄우기", "인접한 적을 공격해 명중하면 띄웁니다. 이미 떠 있다면 공중 콤보를 유지합니다.", 1, AirCombat.HitKind.LAUNCH));
    }

    /** 대상 선택 취소/잘못된 대상에는 공격·턴 소모가 발생하지 않는 예제. */
    private static class MeleeSkill implements Skill {
        private final String name, description;
        private final int hits;
        private final AirCombat.HitKind kind;
        MeleeSkill(String name, String description, int hits, AirCombat.HitKind kind) {
            this.name = name; this.description = description; this.hits = hits; this.kind = kind;
        }
        @Override public String name() { return name; }
        @Override public String description() { return description; }
        @Override public void select(Hero hero, SkillArtifact artifact) {
            GameScene.selectCell(new CellSelector.Listener() {
                @Override public String prompt() { return name + " 대상을 선택하세요."; }
                @Override public void onSelect(Integer cell) {
                    if (cell == null || hero != Dungeon.hero || !hero.ready || !hero.isAlive()
                            || hero.paralysed > 0 || !artifact.isEquipped(hero) || Dungeon.level == null
                            || !Dungeon.level.insideMap(cell)) return;
                    Char enemy = Actor.findChar(cell);
                    if (enemy == null || enemy == hero || !enemy.isAlive() || enemy.alignment != Char.Alignment.ENEMY
                            || !Dungeon.level.heroFOV[cell] || enemy.invisible > 0 || hero.isCharmedBy(enemy)
                            || Dungeon.level.distance(hero.pos, cell) != 1) {
                        GLog.w("인접한 적을 선택하세요."); return;
                    }
                    final var level = Dungeon.level;
                    hero.busy();
                    if (hero.sprite != null) hero.sprite.showStatus(com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite.POSITIVE, name);
                    Runnable strike = () -> {
                        if (Dungeon.level != level || hero != Dungeon.hero || !hero.isAlive()) return;
                        for (int i = 0; i < hits && enemy.isAlive() && hero.isAlive(); i++)
                            AirCombat.attack(hero, enemy, 1f, kind);
                        AirCombat.finishAction(hero); // 연타 횟수와 관계없이 행동 완료는 딱 한 번.
                        if (hero.isAlive() && Dungeon.level == level) hero.spendAndNext(Actor.TICK);
                    };
                    if (hero.sprite != null && hero.sprite.parent != null) hero.sprite.attack(cell, strike::run);
                    else strike.run();
                }
            });
        }
    }
}
