# review-filter

Java-плагин для IntelliJ IDEA 2026.3.1 и IDE на IntelliJ Platform сборки `263.8311+` со встроенным плагином GitHub. В **Pull Requests → Changes** список **Show files** переключает режимы **All**, **Unviewed** и **Viewed**. Фильтр автоматически обновляется при изменении штатной галочки просмотра.

Фильтр доступен в режиме **All commits**, где GitHub предоставляет состояние просмотра для всего pull request.

## Сборка и установка

Нужны JDK 25+ и установленная IntelliJ IDEA 2026.3.1. Сборка использует Gradle Wrapper.

```bash
./gradlew buildPlugin
```

По умолчанию Gradle берёт библиотеки из `/usr/share/idea`. Для другой установки задайте `ideHome` в `~/.gradle/gradle.properties` или переменную `IDE_HOME`. В командной строке путь можно передать как `-PideHome=/path/to/idea`.

В IntelliJ откройте **Settings → Plugins → ⚙ → Install Plugin from Disk** и выберите ZIP из `build/distributions/`.
