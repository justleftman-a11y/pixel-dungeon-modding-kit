# 원본 위치와 공유본 정리 범위

현재 모드의 실제 Java 파일을 읽고 다음 위치를 확인했습니다. 경로는 원래 게임 프로젝트의 `core/src/main/java/com/shatteredpixel/shatteredpixeldungeon/` 기준입니다.

| 원본 파일 | 확인한 역할 | 공유본 위치 |
|---|---|---|
| `actors/buffs/Aerial.java` | 공중 상태, 콤보, 미피격 행동, 1칸 밀침, 착지 시 2칸 밀침 | `modding/aircombat/Aerial.java`, `AirCombat.java` |
| `actors/buffs/AerialRecovery.java` | 낙법 준비 버프와 전용 아이콘 | `modding/aircombat/AerialRecovery.java` |
| `actors/Char.java` | 공중 대상 명중 보정과 실제 접촉 기록 | 연결 문서의 `Char.java` 부분 |
| `actors/mobs/Mob.java` | 공중 중 행동 정지와 별개로 회피 유지, 기습 예외 | 연결 문서의 `Mob.java` 부분 |
| `actors/hero/Hero.java` | 기본 공격·이동·대기·다단 공격의 공중 행동 집계 | `AirCombat` 공개 함수와 연결 문서 |
| `actors/buffs/Paralysis.java` | 마비가 새로 붙을 때 공중 해제 | 연결 문서의 `Paralysis.java` 부분 |
| `items/artifacts/Regulator.java` | 유물 사용 액션에서 스킬창 열기, 장착 검사 | `modding/skills/SkillArtifact.java` |
| `windows/WndWMSkills.java` | QWERT/ASDFG 위치, KeyEvent → 버튼 공통 실행, 설명 모드 | `modding/skills/WndArtifactSkills.java`, `ArtifactSkills.java` |

## 그대로 살린 규칙

공중 상태가 `paralysed`를 증가시켜 행동을 막는 구조, 마지막 띄우기 이후 미피격 두 행동으로 착지하는 구조, 4회 추가 공중 타격 후 낙법, 보스의 4회째 즉시 착지, 공중 대상 명중 20% 보정, 공중 콤보 회피 보정을 살렸습니다.

유물 장착 여부를 확인하고 창을 연 뒤, 버튼과 키보드가 동일한 스킬 선택 함수를 호출하는 구조도 유지했습니다. QWER 뒤에 T를 놓고 ASDFG를 아랫줄에 놓는 배치와 슬롯 번호도 같습니다.

## 공유본에서 정리한 부분

- 직업 이름과 구체적인 직업 스킬 함수 대신 일반 단타·연타·띄우기 예제를 넣었습니다.
- 원래 유물의 강화 재료·마나·특성·다른 유물·메이커 생성 클래스 의존성을 제거했습니다.
- 전용 아이콘 대신 기본 부유/방어 아이콘을 사용합니다. 이미지 파일은 복사하지 않았습니다.
- 공중 버프 안에 섞여 있던 범용 밀치기를 `AirCombat`으로 분리했습니다.
- 원본의 공중 콤보 필드에는 별도 저장 코드가 없어, 공유본에는 `Bundle` 저장·불러오기를 추가했습니다.
- 중복 해제 시 마비 카운터가 또 줄어들지 않도록 검사합니다.
- 밀치기의 좌우 맵 경계를 x/y로 검사하고, 이동 콜백 시 층과 점유 상태를 재확인합니다.
- 낙법 준비 표시는 공중 상태가 끝날 때 함께 제거합니다. 원본의 별도 100턴 표시 만료 대신, 공유본에서는 공중 상태에 맞춰 표시를 유지합니다.
- 원본은 기본 공격·이동·대기 등 여러 곳에서 공중 행동을 갱신합니다. 공유본은 `finishAction(hero)`로 호출부를 통일했고, 호출할 위치를 문서화했습니다.

## 의도적으로 포함하지 않은 것

원래 모드의 `Hero.java` 전체, 직업별 스킬 구현, 갑옷능력, 스킬 이펙트, 무기 효과, 도전 모드, 캐릭터 이미지, 음원, 영상, 완성된 게임은 이 묶음에 없습니다.

코드는 다른 픽던 모드에 옮겨 쓰기 위한 추출·정리본입니다. 원래 게임 파일을 통째로 덮어쓰는 배포 패치나 원본과 완전히 같은 실행 파일은 아닙니다.
