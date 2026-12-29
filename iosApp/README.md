# iosApp

Приложение для iPhone (iOS 16 и новее, ТЗ 2.3), шаг **5.1**. Всё, что на экране, — общие экраны Compose Multiplatform из `shared/ui` (фреймворк `PersonalkaUI`); здесь только оболочка на Swift.

| Файл | Что |
| --- | --- |
| `iosApp.xcodeproj` | Проект Xcode, одна цель `iosApp` (пакет `com.akenory.personalka`, имя на экране — «Персоналка») |
| `Configuration/Config.xcconfig` | Пакет, команда Apple (`TEAM_ID`), версия |
| `iosApp/iOSApp.swift` | Запуск (`startPersonalka`), возврат в приложение (`onAppActive`), нажатия на уведомления |
| `iosApp/ContentView.swift` | Экраны Compose на весь экран; PDF, открытый в приложении, — в «Сверки» |
| `iosApp/Info.plist`, `PrivacyInfo.xcprivacy` | Русский язык, открытие PDF, манифест приватности App Store |
| `iosApp/Assets.xcassets` | Значок (рисует `tools/icon.swift` из `docs/mockups/icon/icon-master.svg`) и цвет заставки |
| `PersonalkaWidgets/` | Виджеты — раздел [ниже](#виджеты) |
| `tools/widgets/` | Проверка виджетов без iPhone и без Mac |

Платформенные части на Kotlin — `iosMain` модулей:

- `shared/data/src/iosMain` — база в Application Support (`personalkaDatabase(folder)`), настройки телефона в `NSUserDefaults`, токены в Связке ключей, сеть Ktor на NSURLSession, копии: SHA-256 и AES из CommonCrypto, свой GCM (`Gcm.kt`) и zip (`Zip.kt`, сжатие zlib) — файл копии тот же, что на Android; папка копий — закладка на папку из «Файлов».
- `shared/ui/src/iosMain/.../ios` — `IosApp` (репозитории), `MainViewController` (входы для Swift), `IosFiles` (окно «Файлов», «Поделиться», буфер), `IosPhotos` (выбор фото), `IosNotifications` (уведомления наперёд — будильника, как на Android, у iPhone нет).

Отчёт 1С (PDF) разбирается общим кодом `shared/domain` (`report1c`) — PDFKit не нужен.

## Сборка на Mac

1. Нужны Xcode, JDK 21 (Gradle ищет его в `~/.gradle/gradle.properties`: `org.gradle.java.installations.paths=…`) и Android SDK в `local.properties` (`sdk.dir=…`) — Gradle настраивает все модули.
2. Первый раз Kotlin-часть лучше собрать в Терминале: `./gradlew :shared:ui:linkDebugFrameworkIosSimulatorArm64` (качает Kotlin/Native и библиотеки).
3. Открыть `iosApp/iosApp.xcodeproj`, выбрать симулятор iPhone, ▶︎. Фаза «Compile Kotlin Framework» сама зовёт `./gradlew :shared:ui:embedAndSignAppleFrameworkForXcode`.

Из Терминала: `xcodebuild -project iosApp/iosApp.xcodeproj -scheme iosApp -sdk iphonesimulator -destination 'platform=iOS Simulator,name=iPhone 17' build`.

## TestFlight

Обычно — само (шаги 5.1в и 5.59). Push в `main` — это выпуск для всех, как и на Android. Workflow «iPhone» (`.github/workflows/ios.yml`) идёт тремя заданиями:

1. **«Сборка iPhone и TestFlight»**, Mac: архив и выгрузка в App Store Connect. Ключ — App Store Connect API (секреты `ASC_KEY_ID`, `ASC_ISSUER_ID`, `ASC_KEY_P8`, роль «Администратор»).
2. **«TestFlight — открыть людям»**, Linux: `.github/scripts/testflight.py release` ждёт обработки у Apple, пишет «Что проверить» из `.github/testflight.txt`, включает уведомление, отправляет сборку на проверку Apple и открывает её внешней группе. Одной выгрузки мало: сборки 529 и 533 людям так и не пришли. Первый выпуск этим путём — 29.12.2026, сборка 760: от выгрузки до людей прошло 4 минуты, потому что у версии 0.1.0 уже была одобренная сборка. Новой версии (`MARKETING_VERSION`) понадобится полная проверка Apple, она дольше. После одобрения TestFlight сам сообщает людям о новой версии, а у кого включено автоматическое обновление — ставит её. Задание упало — перезапустить только его: сделанное пропускается, Mac не нужен.
3. **«Снова в очередь за Mac»**: свободный Mac не нашёлся за 15 минут — сборка ставится в очередь снова, до 20 раз. В ветках шагов так же: там собирается и подписывается только архив.

Перед выпуском обновить `.github/testflight.txt`; те же новости — в окне «Что нового» (`domain/about/WhatsNew.kt`), расхождение ловит тест `testFlightTellsSameNews`. Что сейчас в TestFlight — workflow «TestFlight, состояние» (`testflight.yml`): только читает, имён и почт не печатает. Порядок выпуска проверяет `test-testflight.py` на подставном App Store Connect. Кнопка «Run workflow» у «iPhone» в ветке шага только проверяет, что архив собирается. Отметить «выгрузить» — сборка уйдёт в App Store Connect, но людям не откроется.

**Сертификаты (шаг 5.3ж).** Машина GitHub каждый раз чистая, и Xcode при архивации создаёт по ключу API новый сертификат «Apple Development»; у Apple их число ограничено, и 29.10.2026 сборка упала с «maximum number of certificates». Теперь шаг «Отзыв временного сертификата» в конце каждой сборки отзывает сертификат этой машины (`.github/scripts/revoke_runner_cert.py`, по серийному номеру из её связки ключей — чужие не трогает). Выпуск подписывается облачным сертификатом Apple и от этого не зависит. Если ошибка всё же повторится: developer.apple.com → Certificates → отозвать старые «Apple Development» с пометкой «Created via API» → перезапустить сборку «iPhone».

Вручную с Mac (шаг 5.1б) — так:

Приложение в App Store Connect — «Персоналка», Bundle ID `com.akenory.personalka`, SKU `personalka`. Номер сборки — число коммитов, версия — `MARKETING_VERSION` в `Config.xcconfig`.

```
xcodebuild -project iosApp/iosApp.xcodeproj -scheme iosApp -configuration Release -destination 'generic/platform=iOS' \
  -archivePath ~/tools/Personalka.xcarchive -allowProvisioningUpdates archive
xcodebuild -exportArchive -archivePath ~/tools/Personalka.xcarchive -exportOptionsPlist iosApp/Configuration/ExportOptions.plist \
  -exportPath ~/tools/export -allowProvisioningUpdates
```

Release-сборке Kotlin/Native мало 3 ГБ из `gradle.properties` — на Mac в `~/.gradle/gradle.properties` стоит `org.gradle.jvmargs=-Xmx6g`. Архив и выгрузка — 15–20 минут, обработка в App Store Connect — ещё 10–30.

## Виджеты

Расширение `PersonalkaWidgets`: десять виджетов, обычные и яркие (ТЗ [5.2](../docs/tz/5.2.md), шаг 5.58, [макет](../docs/mockups/widgets/README.md)). Kotlin в нём нет: приложение заранее пишет кадры — тексты и числа на каждый момент дня — в App Group `group.com.akenory.personalka`, ключ `widget.timeline` (`shared/ui/src/iosMain/.../ios`, правила и фразы — `domain/widget/Widget.kt`). Виджет только рисует.

| Файл | Что |
| --- | --- |
| `Model.swift` | Чтение кадров |
| `WidgetBoard.swift` | Доска: холст, шрифт, подгонка текста под место |
| `PlainWidgets.swift`, `BrightWidgets.swift` | Сцены, обычные и яркие |
| `WidgetViews.swift` | Показ на экране, живой отсчёт, нажатия, экран блокировки |
| `Sample.swift` | Пример для списка виджетов |
| `PersonalkaWidgets.swift` | Сами виджеты. `kind` не менять: по нему уже стоящие виджеты сменят вид сами |
| `Pictures` | Тюля, пловец и сундук — PNG 480 px, рисует `docs/mockups/widgets/src/art.py` |

**Память.** iPhone даёт расширению 30 МБ на все виджеты вместе ([ветка на форуме Apple](https://developer.apple.com/forums/thread/853355?answerId=912133022)); займёт больше — закрывает его, и виджеты замирают без единой ошибки. На симуляторе предела нет, поэтому за ним следит проверка: не больше 28 МБ. Все десять виджетов, 14 обновлений подряд: iOS 26.5 — 24–27 МБ, пик 27,6; iOS 18.5 — 21–23 МБ, пик 24,3. От раза к разу память не растёт. Чем занималась память и как не вернуть её обратно:

- рисунки — обычными файлами в `Pictures`, не в `Assets.xcassets`: каталог держит каждый показанный рисунок распакованным, пока живёт расширение;
- у надписей нет `minimumScaleFactor`: размер подбирает доска, а подгонка самой iOS держит по шрифту на каждую попытку. Исключение — включённый в телефоне жирный шрифт;
- за один раз — не больше 24 кадров (`Plan.most`), при нехватке памяти меньше; запись приложения читается один раз на все виджеты (`Saved`), ширина каждой надписи меряется один раз (`Letters`).

**Однотонные и прозрачные значки** (iOS 26, «Изменить» → «Настроить» на экране «Домой»). iPhone сам убирает фон виджета и все цвета, остаётся только прозрачность. Сцены рисуются для этого отдельно — без подложки, белым (`bare` и `mono` в `WidgetBoard.swift`). На экране iOS 26.5 посмотрены все десять: слова читаются, рисунки видны.

Проверить без Mac: `iosApp/tools/widgets/run.py` рисует все сцены картинками на Linux — нужны Swift, шрифт Inter и Chromium, порядок запуска — в начале файла. На симуляторе — workflow «Виджеты iPhone» (`widgets-iphone.yml`, `.github/scripts/widgets-iphone.py`): собирает виджеты настоящим Xcode, ставит их на экран «Домой», снимает днём, ночью, с однотонными и прозрачными значками, нажимает, смотрит журнал и память. Вместо приложения там подставка `tools/widgets/phone/Host.swift`. Вся проверка — около часа; кнопкой «Run workflow» можно выбрать iOS и только нужную часть, например нажатия.
