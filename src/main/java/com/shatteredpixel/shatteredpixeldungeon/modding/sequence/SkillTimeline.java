/* SPDX-License-Identifier: GPL-3.0-or-later */
package com.shatteredpixel.shatteredpixeldungeon.modding.sequence;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.function.BooleanSupplier;

/** 화면 API와 독립된 시각표. 각 이벤트는 한 번만, 같은 시각이면 등록 순서대로 실행한다. */
public final class SkillTimeline {
    private static final float EPSILON = .00001f;
    private static class Event {
        final float seconds; final Runnable action;
        Event(float seconds, Runnable action) { this.seconds = seconds; this.action = action; }
    }
    private final List<Event> events;
    public final float duration;
    private SkillTimeline(List<Event> events, float duration) { this.events = events; this.duration = duration; }
    public Cursor cursor() { return new Cursor(); }

    public static class Builder {
        private final ArrayList<Event> events = new ArrayList<>();
        private float end;
        public Builder at(float seconds, Runnable action) {
            check(seconds); events.add(new Event(seconds, Objects.requireNonNull(action))); end = Math.max(end, seconds); return this;
        }
        /** 마지막 공격 뒤에 후딜레이를 둔다. 마지막 이벤트를 잘라내지는 않는다. */
        public Builder endAt(float seconds) { check(seconds); end = Math.max(end, seconds); return this; }
        public SkillTimeline build() {
            ArrayList<Event> copy = new ArrayList<>(events);
            copy.sort(Comparator.comparingDouble(event -> event.seconds));
            return new SkillTimeline(Collections.unmodifiableList(copy), end);
        }
    }

    public final class Cursor {
        private float elapsed;
        private int next;
        private boolean canceled;
        public float elapsed() { return elapsed; }
        public boolean isFinished() { return !canceled && elapsed + EPSILON >= duration && next == events.size(); }
        public void cancel() { canceled = true; }
        public void advance(float seconds, BooleanSupplier canContinue) {
            check(seconds); Objects.requireNonNull(canContinue);
            if (canceled) return;
            elapsed = Math.min(duration, elapsed + seconds);
            // 한 프레임에 여러 시각을 지나쳐도 아직 실행하지 않은 타격을 모두 처리한다.
            while (!canceled && next < events.size() && events.get(next).seconds <= elapsed + EPSILON) {
                if (!canContinue.getAsBoolean()) { canceled = true; return; }
                Event event = events.get(next++); // 콜백이 재진입하더라도 같은 이벤트를 중복 실행하지 않는다.
                event.action.run();
            }
        }
    }
    static void check(float value) {
        if (!Float.isFinite(value) || value < 0) throw new IllegalArgumentException("Expected finite, nonnegative seconds");
    }
}
