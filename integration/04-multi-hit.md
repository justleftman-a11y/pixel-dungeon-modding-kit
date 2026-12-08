# 다단 공격과 연출 순서 연결하기

`modding/sequence/`의 Java 파일 세 개를 복사합니다. MP·유물·공중 시스템 없이도 사용할 수 있습니다.

| 파일 | 역할 |
|---|---|
| `SkillTimeline.java` | 실제 초를 기준으로 하는 타격/연출 시각표. 게임·화면 클래스에 의존하지 않음 |
| `SkillSequence.java` | 영웅 조작 잠금, 시각표 갱신, 비용 지불 연결, 종료·중단·정리, 전체 행동 시간 소모 |
| `MultiHitExample.java` | 6회 독립 명중 판정과 기본 공격 모션으로 동작하는 예제 |

## 1. 기본 사용

범위와 대상 선택이 완료된 곳에서 호출합니다.

```java
com.shatteredpixel.shatteredpixeldungeon.modding.sequence.MultiHitExample.cast(hero, enemy);
```

예제는 인접한 보이는 적을 대상으로 합니다. 0.2초 준비 후 0.15초 간격으로 6번 공격하고, 마지막 공격 이후 0.4초를 기다립니다. 총 연출 시간은 약 1.35초입니다. 일반 `Hero.attack(..., 1f)` 명중 판정을 각 타격마다 사용합니다.

처음 시전이 성립하면 `hero.busy()`로 조작을 막고, 여섯 타격이 끝날 때까지 중간에 `hero.next()`를 호출하지 않습니다. 시간 소모는 마지막에 한 번만 합니다. 대상이 중간에 죽으면 이후 공격을 생략하되 시각표의 후딜레이는 유지합니다.

**`turnCost = 1`은 전체에 한 번 지불하는 기본 행동 시간 1입니다.** 기본 구현은 `hero.spendAndNext(1f)`를 쓰므로 느려짐 등 해당 프로젝트의 일반 행동 시간 보정은 적용될 수 있습니다. 정확히 고정 1턴을 요구하는 모드는 아래 7번의 고정 시간 연결을 사용합니다.

## 2. 자신의 시각표 만들기

```java
import com.shatteredpixel.shatteredpixeldungeon.modding.sequence.SkillTimeline;
import com.shatteredpixel.shatteredpixeldungeon.modding.sequence.SkillSequence;

SkillTimeline.Builder plan = new SkillTimeline.Builder();
plan.at(0f, () -> {
    // 시전 시작 연출
});
plan.at(.4f, () -> hero.attack(enemy, 1f, 0f, 1f));
plan.at(.6f, () -> hero.attack(enemy, 1f, 0f, 1f));
plan.endAt(.9f); // 마지막 타격 이후 0.3초 기다림

SkillSequence running = SkillSequence.start(hero, plan.build(), 1f);
if (running == null) {
    // 행동 불가, 이미 다른 시퀀스 진행 중, 층/화면 없음 등으로 시작되지 않음
}
```

실제 스킬에서는 타격 콜백 안에서도 적이 살아 있고 올바른 범위에 있는지 확인합니다. 제공된 `MultiHitExample`이 그 형태입니다. 같은 시각의 이벤트는 등록 순서대로 실행됩니다.

각 타격 사이의 간격이 다를 때도 절대 시각으로 등록하면 됩니다.

```java
float time = 0;
for (int i = 0; i < 9; i++) {
    time += .9f - i * .1f;
    plan.at(time, () -> {
        if (enemy.isAlive()) hero.attack(enemy, 1f, 0f, 1f);
    });
}
plan.endAt(time + 1f);
```

프레임이 밀려 한 프레임에 여러 타격 시각을 지나치면 `while`로 미실행 타격을 모두 처리합니다. 타격을 누락하는 대신 같은 화면 프레임에 몰아서 표시될 수 있습니다. 게임 턴은 각 타격마다 진행되지 않습니다.

## 3. 중복 시간 소모 방지

스킬 연출용으로 기본 공격 모션을 재생할 때는 다음처럼 **빈 콜백**을 사용합니다.

```java
hero.sprite.attack(enemy.pos, () -> {});
```

기본 `hero.sprite.attack(enemy.pos)`는 영웅의 일반 `onAttackComplete()`로 이어질 수 있습니다. 그것을 사용하거나, 각 타격 안에서 `spendAndNext()`를 호출하면 전체 1행동이라는 구조가 깨집니다. 공격·명중·효과만 타격 콜백에 넣고 전체 시간 정산은 시퀀스에 맡깁니다.

## 4. MP·행동 완료·이펙트 정리 결합

MP 모듈과 Hero 연결을 함께 설치한 경우의 예입니다.

```java
SkillSequence running = SkillSequence.startIf(
    hero, plan.build(), 1f,
    () -> hero.modMana().trySpend(10f), // 시작 조건이 맞은 뒤 한 번만 검사·지불
    () -> {
        // 정상 완료 때 한 번 실행. 필요하면 AirCombat.finishAction(hero) 등을 연결.
    },
    () -> {
        // 정상 완료·중단에 공통으로 한 번 실행. 자신이 생성한 이펙트와 모션을 정리.
    }
);
```

MP가 부족하면 시작하지 않고, 중복 시전으로 거부된 호출은 MP 지불 함수 자체를 호출하지 않습니다. 시작 후 취소된 스킬의 MP는 자동 환급하지 않습니다.

정리 콜백은 화면 스레드에서 실행됩니다. 자신이 만든 `Image`/`Group` 등의 삭제는 이곳에서 수행할 수 있습니다. Actor Thread에서 그래픽 버퍼를 직접 `destroy()`하면 OpenGL 문맥 오류가 날 수 있어, 일반 `cancel()`도 정리를 화면 스레드로 넘깁니다.

타임라인에는 임의의 `Runnable`을 등록할 수 있으므로 기본 파티클·충격파·이동 모션을 같은 순서로 묶을 수 있습니다. 길이가 있는 연출은 그 연출의 종료 시간까지 `endAt()`을 늘리세요. 이 모듈이 외부의 모든 이펙트 종료를 자동 감지하지는 않습니다.

## 5. 입력과 중복 사용 연결

`hero.ready == false`와 진행 중 목록으로 중복 시작을 막습니다. 입력 경로를 확실하게 막으려면 다음 두 곳을 자신의 프로젝트에 합칩니다.

**Ctrl+F:** `public static boolean interfaceBlockingHero()` — `GameScene.java`

기존 조건들보다 앞에 추가합니다.

```java
if (com.shatteredpixel.shatteredpixeldungeon.modding.sequence.SkillSequence.isRunning(Dungeon.hero)) return true;
```

**Ctrl+F:** `public boolean handle( int cell )` — `Hero.java`

메서드 시작에 추가합니다.

```java
if (com.shatteredpixel.shatteredpixeldungeon.modding.sequence.SkillSequence.isRunning(this)) return false;
```

자신의 유물·아이템에 독자적인 실행 경로가 있다면 그 사용 조건에도 `isRunning(hero)` 또는 `hero.ready`를 검사합니다. 같은 영웅에게 두 번째 시퀀스를 시작하는 호출은 컨트롤러 자체에서 거부합니다.

## 6. 중단·층 이동·저장

```java
running.cancel();
```

같은 층/화면에서 시작된 스킬을 명시적으로 중단하면 남은 타격을 버리고, 선언한 전체 행동 시간을 한 번 정산합니다. 일반 취소로 중간 타격만 무료로 얻는 형태를 피하기 위한 기본 정책입니다.

영웅 사망·층/분기 이동·화면 전환·화면 폐기에서는 이전 영웅의 턴을 재개하지 않고 정리합니다. 정상 완료 콜백은 실행하지 않으며 공통 정리 콜백은 실행합니다.

### 저장 직전 연결은 필요하다

실행 중인 `Runnable`과 시각표 진행 위치를 저장 파일로 직렬화하지 않습니다. 대신 저장 직전에 남은 공격을 취소하고 시작한 행동을 정산합니다.

**Ctrl+F:** `public synchronized void onPause()` — `GameScene.java`

기존 actor thread 대기 및 `Dungeon.saveAll()`보다 앞에 다음을 넣습니다. `onPause()`가 이 프로젝트에서 렌더 스레드로 호출되는지 확인합니다.

```java
com.shatteredpixel.shatteredpixeldungeon.modding.sequence.SkillSequence.cancelBeforeSave(Dungeon.hero);
```

수동 저장 등 별도 경로가 있다면 동일하게 **렌더 스레드에서 동기적으로** 취소한 뒤, 기존 Actor Thread 대기 절차를 거쳐 저장합니다. 단순히 비동기 취소를 예약하고 즉시 저장하지 않습니다.

저장 후 불러왔을 때 중단된 다단 공격을 다시 이어서 재생하는 기능은 없습니다. 그러한 기능이 필요하다면 람다 대신 스킬 ID·대상 ID·진행 타격 수·남은 시간을 저장하는 별도 데이터 모델이 필요합니다.

## 7. 고정 턴 소모가 필요한 모드

버프에 따른 행동 속도와 무관하게 정확히 1턴을 쓰게 하려면 Hero에 다음 공개 메서드를 추가할 수 있습니다.

```java
public void spendAndNextModFixed(float turns) {
    busy();
    spendConstant(turns);
    next();
}
```

그 다음 **Ctrl+F:** `hero.spendAndNext(turnCost);` — 공유본의 `SkillSequence.java`

다음으로 교체합니다.

```java
hero.spendAndNextModFixed(turnCost);
```

이 선택은 Hero에 새 메서드를 추가하는 작업과 한 쌍입니다. 기본 공유본은 원작 API만으로 컴파일되도록 일반 `spendAndNext()`를 사용합니다. `spendConstant()`의 MP 회복 훅을 설치했다면 고정 시간 정산도 그 경로를 거칩니다.

## 8. 기존 유물 스킬창 예제에 등록

이 묶음의 `ArtifactSkills`를 함께 쓰는 경우 등록 예입니다.

```java
ArtifactSkills.register(1, new ArtifactSkills.Skill() {
    @Override public String name() { return "연속 공격"; }
    @Override public String description() { return "인접한 적을 여섯 번 공격합니다."; }
    @Override public void select(Hero hero, SkillArtifact artifact) {
        // 기존 selectCell 대상 선택과 유물 장착 재검사 후:
        // MultiHitExample.cast(hero, enemy);
    }
});
```

이 부분의 대상 선택은 기존 문서의 `MeleeSkill` 예제를 참고해 구현합니다. 다단 공격과 공중 모듈을 결합할 때는 각 타격의 `hero.attack()`을 `AirCombat.attack()`으로 바꾸고, 정상 완료 콜백에서 `AirCombat.finishAction(hero)`를 한 번 호출합니다. 중간에 타격한 뒤 같은 층에서 취소할 때의 공중 행동 집계는 자신의 취소 정책에 맞게 정리 콜백에도 연결할 수 있습니다.
