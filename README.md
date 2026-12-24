<div align="center">
  <img src="assets/cleanerx.png" alt="CleanerX — Minecraft chat filter" width="200">
  <h1>CleanerX</h1>
  <p><strong>Censor swearing, block links and act on repeat offenders — keep your chat clean automatically.</strong></p>
  <p>
    <a href="#-download"><img src="https://cdn.jsdelivr.net/npm/@intergrav/devins-badges@3.2.0/assets/cozy/supported/paper_vector.svg" alt="Supports Paper" height="56"></a>
    <a href="#-download"><img src="assets/badges/folia.svg" alt="Supports Folia" height="56"></a>
    <a href="#-download"><img src="https://cdn.jsdelivr.net/npm/@intergrav/devins-badges@3.2.0/assets/cozy/supported/purpur_vector.svg" alt="Supports Purpur" height="56"></a>
    <a href="#-download"><img src="https://cdn.jsdelivr.net/npm/@intergrav/devins-badges@3.2.0/assets/cozy/supported/spigot_vector.svg" alt="Supports Spigot" height="56"></a>
  </p>

[![Build](https://github.com/SyntaxDevTeam/CleanerX/actions/workflows/buildexplorer.yml/badge.svg?branch=main)](https://github.com/SyntaxDevTeam/CleanerX/actions/workflows/buildexplorer.yml)
[![Modrinth Downloads](https://img.shields.io/modrinth/dt/zJ4dsnYc?label=Modrinth)](https://modrinth.com/plugin/cleanerx)
[![License: MIT](https://img.shields.io/badge/License-MIT-green.svg)](LICENSE)

**[Download](#-download)** · **[Quick start](#-quick-start)** · **[Commands](#-commands-and-permissions)** · **[Configuration](#%EF%B8%8F-configuration)** · **[Discord](https://discord.gg/Zk6mxv7eMh)** · **[Polski](#-polski)**

</div>

CleanerX filters player chat as it is sent. It censors banned words partially or completely, stops messages containing links, and counts offenses so that repeat offenders can be warned, muted or banned by commands you choose.

It comes in two editions: **Paper/Folia** and **Spigot**. This README describes the current `main` branch; check the changelog ([Paper](CleanerX-Paper/CHANGELOG.md), [Spigot](CleanerX-Spigot/CHANGELOG.md)) and the download's version notes for the features included in a particular release.

## ✨ Chat moderation tools

| Tool | What it does |
| --- | --- |
| **Word filter** | Censors banned words and phrases completely (`****`) or leaves the first two letters visible (`ba**`). A multilingual word list is included. |
| **Evasion detection** | Recognizes character substitutions such as `4`→`a` or `$`→`s`, accented letters, separators inside a word and short word endings. |
| **Whitelist** | Keeps legitimate words that resemble banned ones uncensored. |
| **Link blocking** | Cancels messages containing web addresses, domains or IP addresses and tells the player why. |
| **Automatic punishments** | Counts swear words per player and runs your console commands at the configured thresholds. |
| **Chat clearing** | Clears the chat of all online players with `/cleanx`. |
| **Remote word lists** | Optionally adds banned words from external text or YAML sources at startup. |

### Built for your server's rules

* **In-game word management:** add or remove blacklist and whitelist words and phrases with commands; changes apply immediately.
* **Role bundles:** give a rank a whole set of permissions with one `cleanerx.role.<role>` node defined in `roles.yml`.
* **Languages:** English, Polish, Spanish and Dutch messages are included, and every text can be edited.
* **Update checks:** new versions are looked up on GitHub and Modrinth, with optional automatic download.
* **Developer API:** other plugins can check and censor text using your server's word lists.

### Integrations

All integrations are optional and detected automatically at startup.

| Plugin | Behavior |
| --- | --- |
| **[PunisherX](https://github.com/SyntaxDevTeam/PunisherX)** | Recommended for the punishment commands. Messages from muted or jailed players are skipped, so they do not add offenses. |
| **[FlectonePulse](https://github.com/Flectone/FlectonePulse) 1.13+** | Censors messages inside FlectonePulse's own chat formatting on Paper and Spigot. |
| **LPC** | The Paper edition switches to a compatible chat mode when LPC is present. |

## 📦 Download

Find published versions on **[Modrinth](https://modrinth.com/plugin/cleanerx)** and **[GitHub Releases](https://github.com/SyntaxDevTeam/CleanerX/releases)**. Development build artifacts are available from successful [build workflow runs](https://github.com/SyntaxDevTeam/CleanerX/actions/workflows/buildexplorer.yml).

Choose the artifact for the platform where it will run:

| Platform | Artifact | Java |
| --- | --- | --- |
| Paper, Folia, Purpur | `CleanerX-Paper-<version>.jar` | 21+; also meet your server's requirement. |
| Spigot | `CleanerX-Spigot-<version>.jar` | 21+ from 1.5.10 (1.5.9 targets Java 25); also meet your server's requirement. |

Supported Minecraft versions: **1.20.6**, **1.21–1.21.11**, **26.1–26.1.2**, **26.2** and **26.3**. On other versions CleanerX logs a warning at startup.

## 🚀 Quick start

1. Download the Paper/Folia or Spigot artifact matching your server and place it in `plugins/`.
2. Start the server to generate the configuration, word lists and language files in `plugins/CleanerX/`.
3. Review `config.yml`. **Punishments are enabled by default:** either install a plugin that provides `/warn`, `/mute` and `/ban` with matching syntax, such as PunisherX, or change the commands, or set `use-punishment: false`.
4. Grant staff the permissions they need. All of them default to server operators.
5. Restart the server to apply your changes; see [what a reload covers](#applying-changes).

## 💬 Commands and permissions

| Task | Command | Permission |
| --- | --- | --- |
| Manage banned words | `/blacklistx <add\|remove\|list> [word]` | `cleanerx.cmd.blacklist` |
| Manage allowed words | `/whitelistx <add\|remove\|list> [word]` | `cleanerx.cmd.whitelist` |
| Clear the chat | `/cleanx` | `cleanerx.cmd.clean` |
| Reset an online player's swear counter | `/crx reset <player>` | `cleanerx.cmd.crx` |
| Reload configuration, messages and roles | `/crx reload` | `cleanerx.cmd.crx` |
| Show help or plugin information | `/crx help`, `/crx version` | `cleanerx.cmd.crx` |

`/crx` is short for `/cleanerx`. The `cleanerx.*` permission grants all of the above.

### Roles

Each role in `plugins/CleanerX/roles.yml` becomes a single permission. The defaults build on one another:

| Permission | Grants |
| --- | --- |
| `cleanerx.role.helper` | Clearing the chat. |
| `cleanerx.role.moderator` | Everything above, plus the blacklist and whitelist. |
| `cleanerx.role.admin` | Everything above, plus `/crx`. |

For example, with LuckPerms:

```text
/lp group moderator permission set cleanerx.role.moderator true
```

Role bundles are new in 1.5.10.

## ⚙️ Configuration

Main options in `config.yml` (full defaults: [Paper](CleanerX-Paper/src/main/resources/config.yml), [Spigot](CleanerX-Spigot/src/main/resources/config.yml)):

| Option | Default | Meaning |
| --- | --- | --- |
| `language` | `EN` | Message language: `EN`, `PL`, `ES` or `NL`. |
| `fullCensorship` | `false` | Censor the whole word instead of keeping its first two letters. |
| `block-links` | `true` | Block messages containing links. |
| `use-punishment` | `true` | Count swear words and run the threshold commands. |
| `swear-word-thresholds` | 5, 10, 15 | Console command for each count; `{player}` is replaced with the player's name. |
| `banned-words-sync` | disabled | Remote word lists: `enabled`, `remote-sources`, `timeout-ms` and `include-default-resource`. |
| `update` | check only | `check-for-updates`, `auto-download` and the update sources. |
| `stats.enabled` | `true` | Send plugin usage statistics. |

```yaml
swear-word-thresholds:
  5: "warn {player} 1d Too many swear words!"
  10: "mute {player} 15m Repeated use of swear words!"
  15: "ban {player} 1d Swear word limit exceeded!"
```

* A command runs when the counter reaches or passes its threshold. If one message passes several thresholds, their commands run from the lowest up. The counter resets when the player leaves, on `/crx reset` and on `/crx reload`.
* Words from the built-in list are restored at every startup. To remove some of them permanently, set `banned-words-sync.include-default-resource: false`, or add them to the whitelist.

### Applying changes

`/crx reload` applies the messages, roles, censorship mode, link blocking, punishment settings and manual edits to `banned_words.yml` and `whitelist_words.yml`. Restart the server after changing word synchronization, update or statistics settings.

## 🧩 Developer API

CleanerX registers `CleanerXAPI` in the Bukkit services manager. Add `CleanerX` as a dependency or soft dependency of your plugin, then:

```kotlin
val cleanerX = Bukkit.getServicesManager().load(CleanerXAPI::class.java)
if (cleanerX != null && cleanerX.containsBannedWord(message)) {
    val censored = cleanerX.censorMessage(message, fullCensorship = false)
}
```

See [CleanerXAPI.kt](CleanerX-Paper/src/main/kotlin/pl/syntaxdevteam/cleanerx/api/CleanerXAPI.kt) for details.

## 🛠️ Build from source

You need JDK 25 to build; the resulting plugins target Java 21.

```bash
./gradlew clean buildAll
```

Build only one edition:

```bash
./gradlew :CleanerX-Paper:build
./gradlew :CleanerX-Spigot:build
```

Plugin artifacts are written to each module's `build/libs/` directory. The version is declared in [build.gradle.kts](build.gradle.kts). Dependency and most Gradle plugin versions are centralized in [gradle/libs.versions.toml](gradle/libs.versions.toml), which also supplies the runtime library manifests.

## 🤝 Support and contributions

Join our **[Discord](https://discord.gg/Zk6mxv7eMh)** for support, or report a reproducible bug through **[GitHub Issues](https://github.com/SyntaxDevTeam/CleanerX/issues)**. Include your plugin version, server platform/version, relevant logs and steps to reproduce.

Contributions, translations and feedback are welcome. CleanerX is released under the **[MIT License](LICENSE)**.

## 🇵🇱 Polski

<details>
<summary><strong>Pokaż polską wersję README</strong></summary>

CleanerX filtruje czat graczy na bieżąco. Cenzuruje zakazane słowa częściowo lub całkowicie, zatrzymuje wiadomości z linkami i liczy przewinienia, dzięki czemu może ostrzegać, wyciszać lub banować recydywistów wybranymi przez Ciebie komendami.

Wtyczka ma dwie edycje: **Paper/Folia** oraz **Spigot**. Ten opis dotyczy bieżącej gałęzi `main`; funkcje konkretnego wydania znajdziesz w changelogu ([Paper](CleanerX-Paper/CHANGELOG.md), [Spigot](CleanerX-Spigot/CHANGELOG.md)).

### Możliwości

| Narzędzie | Działanie |
| --- | --- |
| **Filtr słów** | Cenzuruje zakazane słowa i frazy w całości (`****`) albo zostawia dwie pierwsze litery (`ba**`). Zawiera wielojęzyczną listę słów. |
| **Wykrywanie obejść** | Rozpoznaje zamianę znaków, np. `4`→`a` lub `$`→`s`, znaki diakrytyczne, separatory wewnątrz słowa i krótkie końcówki. |
| **Whitelista** | Chroni przed cenzurą zwykłe słowa podobne do zakazanych. |
| **Blokowanie linków** | Anuluje wiadomości z adresami stron, domenami lub adresami IP i informuje o tym gracza. |
| **Automatyczne kary** | Liczy przekleństwa każdego gracza i po osiągnięciu progów wykonuje komendy z konsoli. |
| **Czyszczenie czatu** | Czyści czat wszystkich graczy online komendą `/cleanx`. |
| **Zdalne listy słów** | Opcjonalnie dodaje przy starcie zakazane słowa z zewnętrznych źródeł tekstowych lub YAML. |

Do tego: role w `roles.yml`, komunikaty po angielsku, polsku, hiszpańsku i niderlandzku, sprawdzanie aktualizacji na GitHubie i Modrinth oraz API dla innych wtyczek.

**Integracje (opcjonalne, wykrywane przy starcie):**

* **[PunisherX](https://github.com/SyntaxDevTeam/PunisherX)** – zalecany do komend kar; wiadomości graczy wyciszonych i uwięzionych są pomijane, więc nie zwiększają licznika.
* **[FlectonePulse](https://github.com/Flectone/FlectonePulse) 1.13+** – cenzura w jego własnym formatowaniu czatu, na Paper i Spigot.
* **LPC** – zgodny tryb czatu w edycji Paper.

### Pobieranie

Wydania znajdziesz na **[Modrinth](https://modrinth.com/plugin/cleanerx)** i w **[GitHub Releases](https://github.com/SyntaxDevTeam/CleanerX/releases)**.

| Platforma | Plik | Java |
| --- | --- | --- |
| Paper, Folia, Purpur | `CleanerX-Paper-<wersja>.jar` | 21+ oraz zgodnie z wymaganiami serwera. |
| Spigot | `CleanerX-Spigot-<wersja>.jar` | 21+ od wersji 1.5.10 (1.5.9 jest budowana dla Javy 25) oraz zgodnie z wymaganiami serwera. |

Obsługiwane wersje Minecrafta: **1.20.6**, **1.21–1.21.11**, **26.1–26.1.2**, **26.2** i **26.3**.

### Szybki start

1. Pobierz plik odpowiedni dla swojego serwera i umieść go w `plugins/`.
2. Uruchom serwer, aby utworzyć konfigurację, listy słów i pliki językowe w `plugins/CleanerX/`.
3. Przejrzyj `config.yml`. **Kary są domyślnie włączone:** zainstaluj wtyczkę z komendami `/warn`, `/mute` i `/ban` o zgodnej składni, np. PunisherX, albo zmień komendy, albo ustaw `use-punishment: false`.
4. Nadaj ekipie potrzebne uprawnienia. Domyślnie mają je tylko operatorzy.
5. Uruchom serwer ponownie, aby zastosować zmiany.

### Komendy i uprawnienia

| Zadanie | Komenda | Uprawnienie |
| --- | --- | --- |
| Zarządzanie zakazanymi słowami | `/blacklistx <add\|remove\|list> [słowo]` | `cleanerx.cmd.blacklist` |
| Zarządzanie dozwolonymi słowami | `/whitelistx <add\|remove\|list> [słowo]` | `cleanerx.cmd.whitelist` |
| Czyszczenie czatu | `/cleanx` | `cleanerx.cmd.clean` |
| Zerowanie licznika przekleństw gracza online | `/crx reset <gracz>` | `cleanerx.cmd.crx` |
| Przeładowanie konfiguracji, komunikatów i ról | `/crx reload` | `cleanerx.cmd.crx` |
| Pomoc i informacje o wtyczce | `/crx help`, `/crx version` | `cleanerx.cmd.crx` |

`/crx` to skrót od `/cleanerx`, a `cleanerx.*` nadaje wszystkie powyższe uprawnienia.

Od wersji 1.5.10 każda rola z `roles.yml` jest też jednym uprawnieniem: `cleanerx.role.helper` (czyszczenie czatu), `cleanerx.role.moderator` (dodatkowo listy słów) i `cleanerx.role.admin` (dodatkowo `/crx`).

### Konfiguracja

Opis opcji zawiera [tabela powyżej](#%EF%B8%8F-configuration). Warto pamiętać, że:

* Komenda kary wykonuje się, gdy licznik osiągnie lub przekroczy próg. Jeśli jedna wiadomość przekroczy kilka progów, komendy wykonają się od najniższego. Licznik zeruje się po wyjściu gracza, po `/crx reset` i po `/crx reload`.
* Słowa z wbudowanej listy wracają przy każdym starcie. Aby usunąć je na stałe, ustaw `banned-words-sync.include-default-resource: false` albo dodaj je do whitelisty.
* `/crx reload` stosuje komunikaty, role, tryb cenzury, blokowanie linków, ustawienia kar oraz ręczne zmiany w `banned_words.yml` i `whitelist_words.yml`. Zmiana synchronizacji słów, aktualizacji lub statystyk wymaga restartu serwera.

### Pomoc i licencja

Zapraszamy na **[Discord](https://discord.gg/Zk6mxv7eMh)**, a powtarzalne błędy prosimy zgłaszać w **[GitHub Issues](https://github.com/SyntaxDevTeam/CleanerX/issues)**. CleanerX jest dostępny na **[licencji MIT](LICENSE)**.

</details>

<p align="center">
  <a href="https://buymeacoffee.com/syntaxdevteam"><img alt="Buy us a coffee" height="56" src="https://cdn.jsdelivr.net/npm/@intergrav/devins-badges@3/assets/cozy/donate/buymeacoffee-singular_vector.svg"></a>
</p>
