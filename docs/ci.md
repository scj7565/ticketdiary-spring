# CI (GitHub Actions)

## 개요
PR(대상 main)과 main push마다 `./gradlew build`(컴파일 + 테스트)를 자동으로 실행한다. 워크플로 파일은 `.github/workflows/ci.yml`이다.

## 구성
- 러너는 `ubuntu-latest`(Docker 기본 포함), JDK는 Temurin 21, 의존성은 `gradle/actions/setup-gradle`로 캐시한다.
- DB가 필요한 테스트는 H2가 아니라 Testcontainers PostgreSQL 17로 실행한다. `NULLS NOT DISTINCT`, 부분 인덱스, 락은 H2에서 검증할 수 없다.
- `permissions: contents: read`, 같은 브랜치의 이전 실행 취소(`concurrency`), `timeout-minutes: 15`를 설정했다.
- 실패하면 테스트 리포트(`build/reports/tests/test`)를 아티팩트로 업로드한다.

## 겪은 문제
첫 실행이 `./gradlew: Permission denied`(exit 126)로 실패했다. Windows에서 커밋한 `gradlew`는 git에 실행 권한이 기록되지 않는다. 인덱스의 모드를 고치는 방법(`git update-index --chmod=+x`)은 이 환경에서 쉽게 되돌려져서, 워크플로에 `chmod +x gradlew` 단계를 추가해 해결했다.

## 실행 결과
| 항목 | 값 |
| --- | --- |
| 첫 성공 실행 시간 (Gradle 캐시 없음) | 1분 13초 |
| 이후 실행 시간 (PR #1, `CI #3`) | 1분 32초 |
| main 머지 후 캐시가 있을 때 실행 시간 | 미측정 |
| 실행되는 테스트 수 | 21개 (`CI #2` 당시, 로컬 `./gradlew build`에서 확인) |

측정 조건: GitHub Actions `ubuntu-latest`, Temurin 21. `CI #3`은 `CI #2`와 커밋 내용(테스트 수)이 달라 두 값을 직접 비교할 수 없다. `setup-gradle`은 기본적으로 기본 브랜치에서만 캐시를 저장하므로, 캐시 효과는 main 머지 후 실행으로 확인한다.
