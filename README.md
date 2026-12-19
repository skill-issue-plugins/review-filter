# Review Filter

A plugin for IntelliJ Platform IDEs that filters GitHub pull request files by their viewed status.

| All | Viewed | Unviewed |
| :---: | :---: | :---: |
| <img src="docs/filter-all.png" alt="The pull request file tree with both viewed and unviewed files" width="370"> | <img src="docs/filter-viewed.png" alt="The file tree showing only files marked as viewed" width="370"> | <img src="docs/filter-unviewed.png" alt="The file tree showing only files that still need review" width="370"> |

## Installation

### JetBrains Marketplace

Install [Review Filter](https://plugins.jetbrains.com/plugin/37521-review-filter) from JetBrains Marketplace or search for **Review Filter** under **Settings → Plugins → Marketplace** in your IDE.

### Build

Use JDK 25 or later and run the Gradle wrapper from the repository root.

```bash
./gradlew buildPlugin
```

The build uses `/usr/share/idea` by default. To use a different installation, pass `-PideHome=/path/to/idea`, set `ideHome` in `~/.gradle/gradle.properties`, or set the `IDE_HOME` environment variable.

### Install from a ZIP

1. In your IDE, open **Settings → Plugins** and select **Install Plugin from Disk** from the gear menu.
2. Select the ZIP in `build/distributions/` and restart the IDE if prompted.

## Usage

Open a GitHub pull request and go to **Changes**. Select **All commits** in the commit dropdown, then use **Show files** to switch between **All**, **Viewed**, and **Unviewed**. The list updates automatically when you mark a file as viewed or unviewed.

## License

Released under the [GNU General Public License](LICENSE), version 3 or any later version (`GPL-3.0-or-later`).
