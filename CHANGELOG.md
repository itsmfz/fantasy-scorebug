# Changelog

All notable changes to this project are documented here.
The format follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and the project uses [Semantic Versioning](https://semver.org/).

## [Unreleased]

### Fixed
- Setup selects the closest supported alert duration when the stored value falls between choices or outside their range.

## [0.6.0] - 2026-12-07

A redesigned, smaller scorebug.

### Added
- **Player photos in the starters list**, with initials while a photo loads or when a player has none.
- **Team logos for defenses**, in the starters list and in alert cards, with the full team name ("Buffalo Bills" instead of "BUF").
- **Position tags** (QB, RB, WR, TE, FLEX, K, DEF) in the starters list.
- Demo league defenses, so you can see a logo without an account.

### Changed
- **New minimal score chip**: both team avatars, the score and the week in one compact pill. The leading score is highlighted.
- The starters list is now a separate card under the chip, 300 dp wide (still capped at a third of the screen).
- Points and big-play alerts are compact cards that slide in next to the scorebug instead of across the bottom of the screen; touchdowns keep a larger gold banner.
- Shorter status text: `OFFLINE`, `OPEN APP TO SET UP`.

## [0.5.0] - 2026-11-27

First open-source release, renamed from *Fantasy Tracker* to **Fantasy Scorebug**.

### Added
- **Works with any Sleeper account.** Enter a username, press *Find my leagues*, pick a league. Nothing is hard-coded any more.
- **Demo mode**: username `demo` loads a fictional league with live-ticking scores.
- **adb setup**: configure username, league and season and start the scorebug from a computer with one command.
- **Position setting** for the scorebug (any corner).
- **Toggle for ESPN play-by-play alerts.**
- **Preview** button for points alerts.
- **Clear remote shortcuts** button; remote shortcuts now work with any spare button.
- `LeagueProvider` interface so other fantasy platforms can be added.
- Build-time defaults in `config.xml`; full palette in `colors.xml`; all text in `strings.xml`.
- Unit tests for Sleeper parsing, points tracking, play matching and the ESPN feed.
- CI, release workflow, contributor docs, and a new app icon and TV banner.

### Changed
- Codebase restructured into focused packages and fully reformatted.
- The season is detected automatically instead of being fixed to 2026.
- Team avatars now use custom team images from Sleeper when set.
- Avatar and headshot caching keyed by URL, so switching leagues never shows stale pictures.

### Fixed
- Team avatars set as custom team images in Sleeper were ignored and showed a placeholder.
- ESPN and Sleeper team abbreviations (WSH/WAS, JAX/JAC, LA/LAR) are now normalised the same way when deciding which live games to follow.

## [0.4.2] - 2026-11-18

Released as *Fantasy Tracker*.

### Added
- Remote-button shortcuts (accessibility service) to hide the overlay or collapse the starters list.
- "Your starters" list with headshots and points.
- Team avatars, compact layout, app icon and TV banner.

## [0.3.1] - 2026-11-17

Released as *Fantasy Overlay TV*.

### Added
- Separate points, big-play and touchdown alert cards with Off / Reduced / Normal motion.
- ESPN play-by-play matching for big plays and touchdowns, with baseline suppression of old plays.
- Big-play distance setting; portrait caching.

[Unreleased]: https://github.com/itsmfz/fantasy-scorebug/compare/v0.6.0...HEAD
[0.6.0]: https://github.com/itsmfz/fantasy-scorebug/compare/v0.5.0...v0.6.0
[0.5.0]: https://github.com/itsmfz/fantasy-scorebug/releases/tag/v0.5.0
