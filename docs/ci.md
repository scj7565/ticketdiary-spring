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
| 캐시가 있을 때 실행 시간 | 미측정 |
| 실행되는 테스트 수 | 21개 (당시 기준, 로컬 `./gradlew build`에서 확인) |

측정 조건: GitHub Actions `ubuntu-latest`, Temurin 21.
