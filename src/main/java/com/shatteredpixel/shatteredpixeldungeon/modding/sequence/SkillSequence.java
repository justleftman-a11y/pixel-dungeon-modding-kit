/* SPDX-License-Identifier: GPL-3.0-or-later */
package com.shatteredpixel.shatteredpixeldungeon.modding.sequence;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.watabou.noosa.Game;
import com.watabou.noosa.Gizmo;
import com.watabou.noosa.Scene;
import java.util.Objects;
import java.util.WeakHashMap;
import java.util.function.BooleanSupplier;

/** 화면 시간으로 시각표를 진행하고, 끝날 때만 Hero의 시간을 한 번 소모한다. */
public final class SkillSequence extends Gizmo {
    private static final WeakHashMap<Hero, SkillSequence> RUNNING = new WeakHashMap<>();
    private final Hero hero;
    private final Level level;
    private final Scene scene;
    private final int depth, branch;
    private final SkillTimeline.Cursor cursor;
    private final float turnCost;
    private final Runnable completed, cleanup;
    private volatile boolean cancelRequested, closed;

    private SkillSequence(Hero hero, SkillTimeline plan, float turnCost, Runnable completed, Runnable cleanup) {
        this.hero = hero; this.level = Dungeon.level; this.scene = Game.scene();
        depth = Dungeon.depth; branch = Dungeon.branch; cursor = plan.cursor();
        this.turnCost = turnCost; this.completed = completed; this.cleanup = cleanup;
        visible = false;
    }
    public static boolean isRunning(Hero hero) { synchronized (RUNNING) { return RUNNING.containsKey(hero); } }
    public static SkillSequence start(Hero hero, SkillTimeline plan, float turnCost) {
        return startIf(hero, plan, turnCost, () -> true, null, null);
    }
    /** commit은 MP 등 비용 검사·지불용이다. 시작 조건이 맞지 않으면 호출하지 않는다. */
    public static SkillSequence startIf(Hero hero, SkillTimeline plan, float turnCost,
            BooleanSupplier commit, Runnable completed, Runnable cleanup) {
        Objects.requireNonNull(plan); Objects.requireNonNull(commit); SkillTimeline.check(turnCost);
        final SkillSequence sequence;
        synchronized (RUNNING) {
            if (hero == null || hero != Dungeon.hero || !hero.ready || !hero.isAlive() || hero.paralysed > 0
                    || Dungeon.level == null || Game.scene() == null || Game.switchingScene() || RUNNING.containsKey(hero)) return null;
            if (!commit.getAsBoolean()) return null;
            sequence = new SkillSequence(hero, plan, turnCost, completed, cleanup);
            RUNNING.put(hero, sequence); hero.busy();
        }
        // Actor Thread에서 호출해도 화면 요소의 추가·삭제는 화면을 그리는 스레드에 맡긴다.
        Game.runOnRenderThread(() -> {
            if (sequence.closed) return;
            if (!sequence.validWorld() || sequence.cancelRequested) { sequence.finish(false, true); return; }
            sequence.scene.add(sequence); sequence.tick(0);
        });
        return sequence;
    }
    private boolean validWorld() {
        return hero == Dungeon.hero && hero.isAlive() && Dungeon.level == level && Dungeon.depth == depth
                && Dungeon.branch == branch && Game.scene() == scene && !Game.switchingScene();
    }
    private void tick(float elapsed) {
        if (closed) return;
        if (!validWorld() || cancelRequested) { finish(false, true); return; }
        try {
            cursor.advance(Math.max(0, elapsed), () -> validWorld() && !cancelRequested && !closed);
            if (!validWorld() || cancelRequested) finish(false, true);
            else if (cursor.isFinished()) finish(true, true);
        } catch (RuntimeException error) {
            finish(false, true); Game.reportException(error);
        }
    }
    @Override public void update() { tick(Game.elapsed); }

    public void cancel() {
        cancelRequested = true;
        Game.runOnRenderThread(() -> finish(false, true));
    }
    /** 저장 직전의 렌더 스레드용. 남은 공격을 버리고 시작한 행동의 시간은 정산한다. */
    public static void cancelBeforeSave(Hero hero) {
        SkillSequence sequence;
        synchronized (RUNNING) { sequence = RUNNING.get(hero); }
        if (sequence != null) { sequence.cancelRequested = true; sequence.finish(false, true); }
    }
    private void finish(boolean success, boolean chargeTime) {
        if (closed) return;
        closed = true; cursor.cancel();
        synchronized (RUNNING) { if (RUNNING.get(hero) == this) RUNNING.remove(hero); }
        killAndErase();
        try {
            if (cleanup != null) cleanup.run();
            if (success && validWorld() && completed != null) completed.run();
        } finally {
            // 다른 층·다른 장면·사망한 Hero에게 next()를 보내지 않는다.
            if (chargeTime && validWorld()) hero.spendAndNext(turnCost);
        }
    }
    @Override public void destroy() {
        // 장면을 폐기할 때는 이전 장면의 턴을 재개하지 않는다. 명시적 중단은 cancel()을 쓴다.
        finish(false, false); super.destroy();
    }
}
