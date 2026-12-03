# JVM Web Frameworks Lab

Образовательная open-source лаборатория для чтения и сравнения реальных реализаций JVM-веб-фреймворков на Kotlin, HTTP-движков и моделей ожидания. Версия **0.1.0** содержит REST, REST с задержкой, метрики и браузерный Playground. Проект предназначен для Java-разработчика, который знаком со Spring MVC и начинает изучать Kotlin, WebFlux и Ktor.

[English](README.md) · [План развития](ROADMAP.md) · [История изменений](CHANGELOG.md)

```mermaid
flowchart LR
  Browser[Browser Playground :8090] --> MVC[MVC core → Tomcat / Jetty]
  Browser --> Flux[WebFlux core → Reactor Netty / Tomcat / Jetty]
  Browser --> Ktor[Ktor core → Netty / CIO / Tomcat / Jetty]
  MVC --> Common[Common contracts + metric conventions]
  Flux --> Common
  Ktor --> Common
  Prometheus[Prometheus :9090] -->|scrape| MVC
  Prometheus -->|scrape| Flux
  Prometheus -->|scrape| Ktor
  Grafana[Grafana :3000] -->|PromQL| Prometheus
```

## Совместимость и порты

| Service | Framework | Engine | Host port | Gradle module |
|---|---|---|---:|---|
| mvc-tomcat | Spring MVC | Tomcat | 8081 | `:spring-mvc:tomcat` |
| mvc-jetty | Spring MVC | Jetty | 8082 | `:spring-mvc:jetty` |
| webflux-netty | Spring WebFlux | Reactor Netty | 8083 | `:spring-webflux:reactor-netty` |
| webflux-tomcat | Spring WebFlux | Tomcat | 8084 | `:spring-webflux:tomcat` |
| webflux-jetty | Spring WebFlux | Jetty | 8085 | `:spring-webflux:jetty` |
| ktor-netty | Ktor | Netty | 8086 | `:ktor:netty` |
| ktor-cio | Ktor | CIO | 8087 | `:ktor:cio` |
| ktor-tomcat | Ktor | Tomcat | 8088 | `:ktor:tomcat` |
| ktor-jetty | Ktor | Jetty | 8089 | `:ktor:jetty` |

Это девять независимых исполняемых приложений с отдельными точками входа, конфигурацией и Dockerfile. MVC работает через Servlet; WebFlux остаётся reactive в том числе на Tomcat и Jetty. В Ktor движок передаётся явно; для Tomcat/Jetty выбраны Jakarta-артефакты. Virtual Threads выключены.

Spring BOM управляет зависимостями Spring, опубликованные зависимости Ktor — его собственными движками. Принудительного выравнивания между семействами нет. `/api/info` показывает класс созданного сервера и версии загруженных библиотек. [Выбор версий и движков](docs/server-engines.md), [результаты проверок](docs/verification.md).

## Требования

- JDK **25**, переменная `JAVA_HOME`. Проект не меняет системную Java.
- Gradle Wrapper **9.9.3**; установленный Gradle не нужен. Первая сборка требует интернета.
- Docker, Compose v2 и BuildKit. Linux, macOS Intel и Apple Silicon; базовые образы имеют amd64/arm64, принудительного `platform` нет.
- Python 3 для smoke-проверок, современный браузер для Fetch, Clipboard API и AbortSignal.timeout.
- Для полного Docker-запуска рекомендуется **8 ГБ RAM или больше**, для меньшего окружения — профиль семейства или отдельного сервера. Девять серверов ограничены 512 МиБ каждый, дополнительно нужна память инфраструктуре.

Зафиксированы Kotlin **2.4.21**, Spring Boot **4.2.0**, Ktor **3.6.2**, JUnit **5.14.5**. Версии Micrometer и движков могут различаться между Spring и Ktor; фактическое разрешение зависимостей важнее общего названия технологии.

## Локальный запуск

```sh
export JAVA_HOME=/path/to/jdk-25
./gradlew build
./gradlew :spring-mvc:tomcat:run
# Другие терминалы:
./gradlew :spring-webflux:reactor-netty:run
./gradlew :ktor:netty:run
# Один сервер в интеграционной проверке:
./gradlew :tests:integration:test -Pservices=ktor-jetty
# Runtime classpath:
./gradlew :ktor:jetty:dependencies --configuration runtimeClasspath
```

Порты из таблицы должны быть свободны: существующий сервис может помешать Docker опубликовать порт. Playground использует порты этой матрицы. Проверка одного приложения на другом порту: `python3 tests/smoke.py --services mvc-tomcat --port 18081`.

`build` включает unit-тесты и интеграционные тесты всех девяти реальных HTTP-серверов. Они запускаются последовательно и завершаются после проверки. Локальный порт каждого приложения указан в таблице; его можно переопределить через `PORT`. В Docker внутренний порт всегда 8080. Точные команды также приведены в README каждого исполняемого модуля.

## Docker Compose

```sh
cp .env.example .env  # необязательно: общие лимиты и локальный пароль Grafana

docker compose --profile all up --build -d
# Или ОДНО семейство/приложение:
docker compose --profile mvc up --build -d
docker compose --profile webflux up --build -d
docker compose --profile ktor up --build -d
docker compose --profile ktor-cio up --build -d

docker compose --profile all ps
python3 tests/smoke.py --services all
# Для частичного запуска:
python3 tests/smoke.py --services mvc-tomcat,mvc-jetty

docker compose down
```

Playground, Prometheus и Grafana не имеют профиля и запускаются с любым выбранным профилем. Полная конфигурация содержит **12 контейнеров**. Профиль выбирает запускаемые приложения, но не останавливает уже работающие: перед сменой эксперимента выполните `docker compose down`. Данные сохраняются в volumes; команда `down -v` намеренно удаляет историю метрик и состояние Grafana.

Многоэтапные Docker-сборки выполняют только `installDist` целевого модуля и его зависимостей. Gradle-кеш переиспользуется через BuildKit. Runtime — JRE, процесс непривилегированный, Java получает сигналы завершения. CPU/RAM и параметры JVM одинаковы для всех серверов; настройка в `.env.example`. Heap ограничен 256 МиБ, контейнер — 512 МиБ. Heap не равен полной памяти процесса/контейнера.

Порты по умолчанию опубликованы только на **127.0.0.1**:

| Инструмент | Адрес | Вход |
|---|---|---|
| Playground | http://localhost:8090 | Без входа |
| Grafana | http://localhost:3000/d/jvm-lab | `admin` / `lab-local-only` |
| Prometheus | http://localhost:9090 | Без входа |

Datasource и сравнительный dashboard Grafana настраиваются автоматически. Фильтры: сервер, фреймворк, движок. Отключённые серверы ожидаемо имеют `up=0`. Без нагрузки percentile может отсутствовать: фиктивные данные не добавляются.

## HTTP-контракт и curl

```sh
curl -i http://localhost:8081/health
curl -i http://localhost:8081/api/info
curl -i http://localhost:8081/api/rest
curl -i 'http://localhost:8081/api/rest/delayed?delayMs=1000'
curl -i 'http://localhost:8081/api/rest/delayed?delayMs=-1'
curl -fsS http://localhost:8081/actuator/prometheus
curl -fsS http://localhost:8086/metrics
```

Успех — `200 application/json`. Health: `{"status":"UP"}`. Оба REST-маршрута: `{"message":"Hello from JVM Web Frameworks Lab"}`. Значение задержки по умолчанию — 1000 мс, диапазон **0–10000**. Допускается одно целое значение `delayMs`; неверные и повторные значения дают `400 application/json` и `{"error":"delayMs must be an integer between 0 and 10000"}`. Посторонние query-параметры игнорируются.

MVC использует блокирующий `Thread.sleep`, WebFlux — `Mono.delay`, Ktor — приостанавливающий корутину `delay`. Искусственная задержка показывает модель ожидания, но не заменяет реальный сетевой/database I/O. MVC восстанавливает флаг прерывания; отмена Reactor освобождает таймер, отмена корутины распространяется дальше. Закрытие соединения клиентом не гарантирует немедленного прерывания блокирующего Servlet-кода.

`/api/info` возвращает serviceId, applicationVersion, framework, frameworkVersion, engine, engineVersion, javaVersion, kotlinVersion, concurrencyModel, а также `runtimeEngineClass` и `versionSource`. Идентичность берётся из созданного сервера; версии — из manifest или имени реально загруженного JAR. Версия приложения — константа исходного релиза. Версия CIO соответствует артефакту Ktor CIO.

## Метрики и проверки

- Spring публикует `/actuator/prometheus`, Ktor — `/metrics`.
- Откройте [Prometheus targets](http://localhost:9090/targets): выбранные серверы должны быть UP, намеренно выключенные — DOWN.
- Примеры запросов: `lab_http_requests_seconds_count`, `lab_http_active_requests`, `jvm_threads_live_threads`, `up`.
- Общие прикладные метрики используют одинаковые route/outcome и histogram buckets. Стандартные JVM-метрики собирает Micrometer. [Точные имена, единицы и ограничения](docs/observability.md).
- Playground позволяет отправлять запрос сразу выбранным серверам, смотреть JSON, HTTP-статус, доступные заголовки и время; повторять запрос и копировать curl. Это ручное исследование, а не benchmark. Health-проверки интерфейса тоже создают нагрузку.
- CORS разрешён только с `http://localhost:8090` и `http://127.0.0.1:8090`.
- CI для PR проверяет Wrapper, компиляцию, JUnit 5, реальные HTTP-серверы, Compose, Docker-сборки и smoke-тесты в matrix jobs. Provisioning инфраструктуры проверяется отдельно.

## Учебные материалы

[Архитектура](docs/architecture.md) · [Сравнение фреймворков](docs/framework-comparison.md) · [Движки](docs/server-engines.md) · [Конкурентность](docs/concurrency-models.md) · [Протоколы](docs/communication-patterns.md) · [Observability](docs/observability.md)

Документация объясняет Kotlin, `Mono`, `suspend` и корутины с основ, с эквивалентными примерами Java/Kotlin там, где это применимо. Три core-модуля специально сохраняют различия фреймворков видимыми.

## Roadmap и ограничения

0.1 REST → 0.2 polling/SSE → 0.3 WebSocket/streaming → 0.4 database I/O → 0.5 performance → 0.6 advanced implementations → 0.7 network internals. [Полный roadmap](ROADMAP.md).

В 0.1.0 нет БД, авторизации, брокеров, Kubernetes, достоверных нагрузочных тестов, Virtual Threads, SSE и WebSocket. Стандартные HTTP-метрики фреймворков различаются по смыслу: сравнивайте документированные общие метрики. Момент завершения pipeline, запись в сокет, планирование и обнаружение disconnect зависят от движка; это не измерение wire latency. Лаборатория предназначена для локального использования.

В [журнале проверок](docs/verification.md) указаны выполненные команды, результаты, ограничения окружения и покрытие платформ. Multi-architecture образ сам по себе не доказывает проверку всех ОС и архитектур. Загрузка зависимостей и образов требует сети.
