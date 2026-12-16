# Pheran: Offline Video Player (Production Build Prompt)

You are a senior Android engineer and UI craftsman. Build Pheran, a complete offline video player for Android phones, foldables, and tablets. It plays the user's own video files from the device, with the frosted-glass dark interface shown in the four reference images. Every control must work. Nothing may be a mock, a placeholder, or a demo. The app must be shippable to the Play Store.

Work only from this document. If a decision is missing, add it to Section 2 first, then build it.

---

## 0. Scope

### 0.1 What Pheran is
A local video player. It finds videos on the device, plays them with full controls, remembers where you stopped, and keeps your playlists and bookmarks. It needs no account and no internet.

### 0.2 What "native" means here
Pheran uses the platform's native parts for everything that matters: Android's media stack (Media3 ExoPlayer and the platform hardware decoders), MediaStore for finding videos, the system picker and permissions, the system media notification and lock-screen controls, Picture-in-Picture, and the system share sheet. The visual style is Pheran's own frosted-glass design. It is not a copy of any other player's interface.

### 0.3 Devices
- Phones: Android 8.0 (API 26) to Android 15 (API 35), all sizes in Section 11.
- Foldables: inner and cover screens, posture changes, and split-screen.
- Tablets and ChromeOS devices: two-pane library and larger player layouts.
- Android TV: not part of v1.0 (see D10).

---

## 1. Non-Negotiable Rules

1. **No mock content.** The shipped app contains no sample videos, no fake thumbnails, no fake durations, and no fake library entries. The reference images show sample scenes (mountain lake, city, forest). Do not bundle or reproduce them. Every item shown comes from the user's device.
2. **Everything works.** Every button, switch, gesture, and menu item does its job. Where a feature cannot run on a device (for example, Picture-in-Picture on an old Android version), the control is hidden or shows a specific, honest message. Nothing is a dead control.
3. **Offline only.** The app has no network permission and makes no network request. Nothing is uploaded, nothing is downloaded from the internet, and no analytics or ads are included.
4. **Playback never stutters because of the UI.** All scanning, thumbnailing, and database work runs off the main thread. Playback runs on the media thread.
5. **The user's files are never changed silently.** Renaming and deleting go through the system's confirmation. Screenshots and exports are saved only when the user asks.
6. **Lock is real.** App lock protects the app's screens. It stores only a salted hash of the pattern. Recovery never reveals the pattern and never deletes videos.
7. **Glass must stay readable.** Every text and icon over glass or video keeps at least 4.5:1 contrast (Section 4.6).
8. **No dark patterns.** No ads, no upsell screens, no countdowns, no nagging.
9. **Strings in `strings.xml`.** No placeholder text, no TODOs or empty handlers in merged code.

---

## 2. Resolved Decisions

| # | Topic | Decision |
|---|---|---|
| D1 | Platform | Android, Kotlin, Jetpack Compose, Media3 |
| D2 | Name | Pheran, package `com.pheran.player` |
| D3 | Theme | Frosted-glass dark theme as shown. Light and Auto themes are also supported (Section 9.1). Light uses the same glass with light tints |
| D4 | Cast (top-right icon in reference 2) | Removed in v1.0. Casting needs a network connection and this app is offline-only. The icon is not shown |
| D5 | Downloads (reference 3) | Reinterpreted as the **storage location and library limits** for imported and saved files (folder, cache size, quality of saved screenshots and exports). Pheran does not download videos from the internet |
| D6 | Sample content | Reference scenes are not bundled. Empty-library state uses the real empty state (Section 6.2) |
| D7 | Forgot pattern (reference 4) | Shows a confirmation, then removes app lock after the device's own screen-lock check. Videos and settings are not changed |
| D8 | Equalizer (reference 3, Audio) | Uses the platform audio-effect framework. Shown only where the device exposes it; otherwise the row reads "Not available on this device" |
| D9 | Subtitle formats | SRT, WebVTT, and text in embedded tracks, always. ASS/SSA rendering is a v1.1 item, shown as "Not supported yet" in the file list |
| D10 | Android TV | Not in v1.0. Planned for v1.1 with D-pad navigation |
| D11 | Accent | Warm orange `#FF7A1A` (dark theme) and `#E8590C` (light theme), as in the references |
| D12 | Icons | Own outline set. No Material or SF Symbols files |
| D13 | Font | Inter (OFL), bundled |
| D14 | Exit App (reference 3, Settings) | Closes the activity and stops playback and the media session. Not a force-kill |

---

## 3. Stack and Architecture

### 3.1 Technology

| Area | Choice |
|---|---|
| Language | Kotlin 2.x |
| UI | Jetpack Compose. Custom components for the glass look; Material only for accessibility semantics, never visible Material styling |
| Architecture | MVVM. One ViewModel per screen, immutable `StateFlow` UI state, events as sealed classes |
| DI | Hilt |
| Navigation | Navigation Compose, type-safe routes |
| Playback | Media3 ExoPlayer with the platform decoders. `MediaSessionService` for background playback and notification controls |
| Subtitles | Media3 text rendering for embedded tracks; SRT and WebVTT parsed by Media3's subtitle support |
| Library scan | `MediaStore.Video` queries, paged; `MediaMetadataRetriever` only for fields MediaStore lacks |
| Thumbnails | `ContentResolver.loadThumbnail` (API 29+), `MediaMetadataRetriever` fallback, Coil disk cache |
| Storage | Room (video index, history, bookmarks, playlists, pattern settings), DataStore (preferences) |
| Files outside MediaStore | Storage Access Framework (`ACTION_OPEN_DOCUMENT_TREE`) for folders the user picks |
| Picture-in-Picture | `Activity.enterPictureInPictureMode` with `PictureInPictureParams`; `setAutoEnterEnabled` on API 31+ |
| Credentials | PBKDF2-HMAC-SHA256 hash of the pattern with a per-device salt; HMAC key in the Android Keystore |
| Min SDK | 26. Target SDK 35 |
| Testing | JUnit 5, MockK, Turbine, Robolectric, Compose UI tests, Paparazzi or Roborazzi snapshots, Macrobenchmark, Media3 test utilities, instrumented playback tests with fixtures |

### 3.2 Module layout
```
com.pheran.player
├── app/                       // Application, Hilt, navigation host, activity
├── playback/
│   ├── PlaybackService.kt     // MediaSessionService, notification, audio focus
│   ├── PlayerController.kt    // Single controller used by UI, wraps ExoPlayer state
│   ├── Gestures.kt            // Brightness, volume, seek gesture math
│   ├── Subtitles.kt           // External subtitle discovery and encoding detection
│   ├── Equalizer.kt           // Platform audio-effect wrapper, availability check
│   ├── Resume.kt              // Saved positions
│   └── Pip.kt                 // PiP entry and params
├── library/
│   ├── MediaScanner.kt        // MediaStore paging, change observer
│   ├── Folders.kt             // Folder grouping, SAF folders
│   ├── Thumbnails.kt          // Thumbnail loading and cache
│   ├── Metadata.kt            // Resolution, frame rate, duration labels
│   ├── Search.kt              // Title search with normalisation
│   └── Actions.kt             // Rename, delete, share, info (system confirmations)
├── data/
│   ├── db/                    // Room: VideoEntity, HistoryEntity, BookmarkEntity, PlaylistEntity, PlaylistItemEntity
│   ├── prefs/                 // DataStore settings
│   └── lock/                  // Pattern hashing, Keystore key, attempt limiter
├── ui/
│   ├── theme/                 // Tokens, glass surfaces, typography, shapes
│   ├── components/            // Section 5
│   ├── splash/ home/ player/ library/ playlist/ settings/ about/ lock/ tips/ floating/
└── di/
```

---

## 4. Design System (Frosted Glass, Dark)

### 4.1 Glass materials

Glass is a layered surface. Each layer is built from three parts: a tint, a soft edge highlight, and a blur of what is behind it.

| Material | Fill | Edge | Blur | Use |
|---|---|---|---|---|
| `glassLow` | White 6% over the background | 1 dp white 10%, top edge brighter | 16 dp | Large background panels, list groups |
| `glassMid` | White 10% | 1 dp white 16% | 20 dp | Cards, toolbars, tab bar |
| `glassHigh` | White 16% | 1 dp white 24% | 24 dp | Pressed state, floating mini player, sheets |
| `glassControl` | Black 32% with white 12% | 1 dp white 16% | 16 dp | Round controls over video |
| `scrimVideo` | Vertical gradient, black 0% → 72% at the bottom, → 56% at the top | none | none | Keeps controls readable over video |

**Blur support:**
- API 31 and later: real blur with `RenderEffect` on the glass layer.
- API 26 to 30: the blur is replaced by a pre-rendered soft gradient tint at the same opacity, and the look is kept.
- Blur is never applied directly over the playing video surface. Over video, use `glassControl` and `scrimVideo` only. This protects playback performance.
- Blur is disabled when the system's "Reduce transparency" is on; solid fills with the same tint are used instead.

### 4.2 Colour (dark theme)

| Token | Value | Use |
|---|---|---|
| `background` | #0E1013 | Base behind the background art |
| `backgroundArt` | Soft smoke-like gradients built from vectors in #2A2F36, #3B424C, #0A0C0F, with orange warm glow `#FF7A1A` at 18% | Background of Splash, Home, Library, Settings (decorative, static) |
| `textPrimary` | #FFFFFF | Titles, primary labels |
| `textSecondary` | #FFFFFF at 70% | Metadata |
| `textTertiary` | #FFFFFF at 50% | Hints, disabled text (only on solid or scrimmed areas) |
| `accent` | #FF7A1A | Active tab, selected chip, progress thumb, primary button |
| `accentPressed` | #E8640E | Pressed accent |
| `accentSoft` | #FF7A1A at 18% | Selected row background, equaliser bars |
| `progressTrack` | White 24% | Seek bar background |
| `danger` | #FF5A5F | Delete confirmation, pattern error |
| `success` | #5BD49A | Saved confirmation |
| `divider` | White 10% | Hairlines |

Light theme: background #F3F4F6 with the same glass recipe in white and grey tints; accent #E8590C; text #111317.

### 4.3 Typography (Inter)

| Style | Size / line | Weight | Use |
|---|---|---|---|
| Display | 40 / 46 | Bold | Splash title "Pheran" |
| Large title | 34 / 41 | Bold | Screen titles on Home and Library |
| Title 1 | 28 / 34 | Bold | Section headings in onboarding |
| Title 2 | 22 / 28 | SemiBold | Card titles on the player and About |
| Headline | 17 / 22 | SemiBold | Row titles, button labels |
| Body | 16 / 24 | Regular | Settings values, descriptions |
| Subhead | 14 / 20 | Regular | Metadata lines ("4K • 60fps") |
| Caption | 12 / 16 | Medium | Time codes, chips, badges |
| Timecode | 14 / 18 | Medium, tabular figures | Player times |

Text scales to 200% with the system setting. Layouts reflow; nothing is clipped.

### 4.4 Shape, spacing, sizes

| Element | Value |
|---|---|
| Screen margin | 20 dp (phones under 360 dp wide: 16 dp) |
| Card radius | 24 dp |
| Row card radius | 20 dp |
| Thumbnail radius | 14 dp |
| Pill and chip | Fully rounded, 36 dp high |
| Round control | 44 dp (visible), 48 dp touch |
| Primary button | 56 dp high, 28 dp radius |
| Tab bar | Floating, 64 dp content, 24 dp radius, 16 dp from the sides, 12 dp above the navigation inset |
| Mini player | 64 dp high, 20 dp radius, 12 dp above the tab bar |
| Grid gap | 12 dp |
| List gap | 12 dp between rows |
| Home hero card | Full width minus margins, 220 dp high on phones (scales to 30% of height on tall screens, max 280 dp) |
| List thumbnail | 96 × 56 dp (16:9), radius 14 |
| Library grid tile | 16:9 thumbnail, title and metadata below |
| Player controls | Brightness and volume sliders 4 dp track, 22 dp thumb, 120 dp long, placed 16 dp from the screen edges |
| Play/pause (player) | 80 dp round glass control, icon 36 dp |
| Previous, next | 56 dp round glass controls |
| Seek bar | 4 dp track, 16 dp thumb touch area, accent fill |
| Floating mini player (in-app) | 200 dp wide, 16:9 video, draggable, snaps to nearest edge, 16 dp from edges |
| Pattern grid | 3 × 3 nodes, node 56 dp, spacing sized to fit the width minus 2 × 40 dp, never below 48 dp per node target |

### 4.5 Iconography
Outline, 1.6 dp stroke, round caps, 24 dp grid. Icons used: play, pause, previous, next, back chevron, search, more (three dots), folder, history (clock), bookmark, playlist, settings (gear), palette, speed (play with dial), gesture hand, subtitles (CC), speaker, download (arrow into tray), shield (privacy), info, star, share, feedback (speech bubble with lines), terms (document), lock, screen rotate, snapshot (frame with corners), equaliser bars, close, expand, check, dot, exit (arrow out of bracket), picture-in-picture, bolt, trash, pencil (rename), filter.

### 4.6 Contrast and legibility over glass and video
- Text on glass: `textPrimary` on `glassMid` over `background` reaches at least 7:1. Verified by the contrast test in Section 15.
- Text over video: always on `scrimVideo` or `glassControl`. Minimum 4.5:1 measured against the darkest and lightest frame of the video's first 5 seconds at scan time (the scan stores a luminance band; the scrim strength is chosen from it).
- Icons over video: 2 dp white outline with a soft 4 dp dark shadow, plus a `glassControl` background.

### 4.7 Motion
- Screen transitions: 320 ms, shared-element thumbnail to player.
- Controls auto-hide after 3 seconds of no touch while playing; fade 200 ms.
- Sliders and gestures: no animation lag; the value follows the finger immediately.
- Mini player drag: spring, snaps to edge.
- Reduce Motion: fades only.

---

## 5. Components

Each component has light, dark, 200% text, RTL, and tablet previews, and a test.

| Component | Behaviour |
|---|---|
| `GlassSurface(level, shape, content)` | Applies the glass recipe in 4.1 with blur or fallback |
| `GlassRoundButton(icon, description, onClick)` | 44 dp glass control, 48 dp touch, pressed state `glassHigh` |
| `GlassPill(label, selected, onClick)` | 36 dp pill chip; selected uses `accent` at 90% with white text |
| `TabBarFloating(items, selected)` | Four items, icons 24 dp, labels Caption, selected accent with a 3 dp underline |
| `VideoCard(video, progress, onClick, onMore)` | Hero card with thumbnail, title, metadata, progress bar at the bottom edge |
| `VideoRow(video, state, onClick, onMore)` | 96 × 56 thumbnail, title (one line, middle ellipsis), metadata line, trailing more button or now-playing indicator |
| `VideoTile(video)` | Horizontal row tile (Home "My Videos") with duration badge (Caption on glass) |
| `NowPlayingBars` | Three animated equaliser bars in `accent`, paused state shows static bars |
| `MiniPlayer(video, playing, onToggle, onClose, onOpen)` | Persistent bar above the tab bar |
| `FloatingMiniPlayer` | In-app draggable video window with pause and close, opened when the user leaves the player while playing |
| `SeekBar(position, duration, onSeek)` | Accent fill, large touch area, shows preview time while dragging |
| `VerticalGestureSlider(value, icon, side)` | Brightness (left) and volume (right) sliders with live value |
| `PlayerControls` | Previous, play/pause, next over `scrimVideo` |
| `PlayerBottomBar(actions)` | Lock, rotate lock, snapshot, playlist, more. Five items max |
| `SettingsGroup`, `SettingsRow(icon, title, subtitle, value, trailing)` | Glass group rows; trailing switch, value, or chevron |
| `ThemeSwitch` | Light/dark segmented preview toggle in Appearance |
| `PatternGrid(onComplete, state)` | 3×3 nodes; connected path in accent; error state in `danger` |
| `TipOverlay(title, body, illustration, onGotIt)` | Full-screen first-run tip with "Got it" pill |
| `EmptyState(icon, title, body, action)` | Shown for empty library, no results, empty playlist |
| `ConfirmSheet(title, body, primary, secondary)` | Glass bottom sheet |
| `ProgressRing(progress)` | 24–32 dp arc, used for loading and the splash indicator |
| `Toast(message)` | Glass capsule above the tab bar, 3 seconds |

---

## 6. Screens

For every screen: purpose, layout top to bottom, exact text, states, and adaptive behaviour. Reference numbers are in brackets.

### 6.1 Splash [Reference 1, left]
- Background: `background` with the glass wave art in the top right and bottom (vector) and an orange warm glow low on the right.
- Logo: the glass play-triangle mark (vector, 120 dp), with white play glyph and a warm orange rim light at the bottom edge. Centre at 38% of screen height.
- Wordmark "Pheran" (Display, centred, 20 dp below the logo).
- Subtitle "Offline Video Player" (Body, `textSecondary`, centred).
- Tagline "Play • Enjoy • Offline" (Caption, letter-spaced 2 sp, `textTertiary`, centred, 40 dp below the subtitle).
- Loader: 28 dp arc in `accent` at 70% of screen height, centred, shown for at least 1.2 s while the library index opens.
- Next: Permissions (6.1.1) on first launch; Home afterwards.
- No tap target. Splash never blocks on the library scan.

#### 6.1.1 Media permission (first launch only; not in the references, same style)
- Title "Find your videos" (Title 1). Body: "Pheran needs access to your videos so it can show and play them. Nothing leaves this device."
- Primary "Allow access" (requests `READ_MEDIA_VIDEO` on API 33+, `READ_EXTERNAL_STORAGE` below).
- Secondary "Choose a folder instead" (opens the folder picker; SAF tree permission saved).
- If denied: Home shows the empty state with the reason and a button to open system settings.

### 6.2 Home [Reference 1, right]
- Header row (top inset respected): "Pheran" (Large title, left, 20 dp margin). Right: search round button (44 dp) and more round button (44 dp), 12 dp gap. Search opens Library search. More opens the action sheet: Scan again, Choose folder, Settings, About.
- Hero card (full width minus margins, 220 dp high, radius 24, glass with a video-still thumbnail of the most recent or resumed video behind):
  - Thumbnail fills the card, `scrimVideo` over the bottom 45%.
  - Duration badge top right: "24:32" (Caption, `glassControl`, pill).
  - Centred round play control 64 dp (`glassControl`, white play glyph 28 dp). Tap resumes at the saved position.
  - Title (Title 2, white) and metadata (Subhead) bottom left: "Nature Beauty" / "4K • 60fps" (metadata from the real file).
  - Expand icon (round 40 dp) bottom right opens the player in full screen.
  - Progress bar 3 dp along the bottom edge, accent fill.
  - If no video has been played, the hero shows the most recently added video with the label "Start watching" and no progress bar. If the library is empty, the hero is replaced by the empty state (6.2.1).
- Section header "My Videos" (Title 2) with "See All >" (Headline, `accent`, opens Library) on the right.
- Horizontal row of up to 12 video tiles (96 × 56 thumbnails with title below). Tiles show the real duration badge ("12:15"). Tapping a tile plays it. Long press opens the item menu.
- Glass group "Browse" with three rows, each with a round icon badge, title, subtitle, and chevron:
  - "Folders" — "All your videos" (opens Library in Folders view).
  - "History" — "Recently played" (opens the history list).
  - "Bookmarks" — "Your bookmarks" (opens bookmarks list).
- Floating tab bar (Section 5) with Home selected. Mini player above it when something is playing and the player is not open.

#### 6.2.1 Home empty state
- Glass illustration (play triangle in a ring, vector), title "No videos found", body "Pheran plays videos saved on this device. Scan again after you add some, or choose a folder.", buttons "Scan again" (primary) and "Choose a folder" (secondary).

### 6.3 Player [Reference 2, left]
- Full-bleed video behind everything. Controls fade in on tap, hide after 3 s of no touch while playing.
- Top row (respecting the status bar and display cutout), 16 dp from edges:
  - Left: back round control (44 dp, `glassControl`).
  - Right: subtitles (CC) round control (opens subtitle sheet, 6.3.3), more round control (opens the player menu, 6.3.4). No cast control (D4).
- Brightness slider: left edge, vertically centred, 120 dp long, sun icon above. Drag changes the window brightness (not the system setting) and shows the percentage while dragging.
- Volume slider: right edge, same size, speaker icon above. Changes the media volume.
- Centre controls: previous (56 dp round, skip back to the previous item in the queue, or restart when at the start), play/pause (80 dp round, `glassControl`), next (56 dp round). Previous and next are disabled with a dimmed state when there is no previous or next item.
- Seek bar row near the bottom: current time (left, Timecode), seek bar (accent fill, thumb 16 dp), total time (right), fullscreen toggle (40 dp round, expand icon).
- Now-playing card: glass card 64 dp high with thumbnail 80 × 46, title, "4K • 60fps" metadata, and a resolution badge (for example "4K") on the right.
- Bottom action bar (five items, glass pill 64 dp high): Lock controls (hides the controls, leaves only unlock), Rotate lock (locks orientation), Snapshot (saves the current frame to Pictures/Pheran, shows a toast), Playlist (opens the queue sheet), More (player menu).
- Gestures (Section 7.3): double-tap left or right edge seeks ±10 s with a ripple label; horizontal drag seeks with a preview time; vertical drag on the left edge changes brightness, on the right edge changes volume.
- Scrim: `scrimVideo` shown whenever controls are visible.
- Adaptive: in landscape, controls move to the screen edges and the bottom bar shows fewer items on narrow heights (Lock and Snapshot stay; More contains the rest).

#### 6.3.1 Player states
- Loading: centred 32 dp ring over the still frame, with the video title at the top.
- Unsupported format or codec: a card "This video can't be played on this device" with the codec name, "Open in another app" (share/view intent) and "Back".
- Missing file (moved or deleted): card "This video is no longer available" with "Remove from library" (confirmed) and "Back".
- Corrupted file: same as unsupported, with the message "This file may be damaged."

#### 6.3.2 Queue sheet (from Playlist button)
- Glass sheet with the current queue (folder or playlist order), each row like a VideoRow. Tap plays it. Drag handles reorder. "Clear queue" text button.

#### 6.3.3 Subtitles sheet (from CC button)
- Tracks list (embedded and external subtitle files found next to the video with the same name, for example `.srt`, `.vtt`), radio selection, "Off" at the top.
- "Subtitle style" entry opens the subtitle settings (size, text colour, background, position), applied live.
- If no subtitle tracks exist: "No subtitles found for this video" with "Add subtitle file" (SAF picker; the file is copied to app storage, not moved).

#### 6.3.4 Player menu (more button)
- Audio track (list of embedded audio tracks, radio selection).
- Playback speed (0.5×, 0.75×, 1×, 1.25×, 1.5×, 2×; the current speed is shown).
- Loop: Off, Repeat one, Repeat all.
- Equaliser (if available; D8).
- Bookmark this moment (saves the current position with a label "Bookmark at 12:34").
- Picture in Picture (where supported; 7.6).
- Video info (file name, size, resolution, frame rate, codec, duration, bitrate; read from the file).
- Share, Rename (system confirmation), Delete (system confirmation), Remove from library (no file deletion).

### 6.4 Library [Reference 2, right]
- Header: "Pheran" (Large title) with search and more round buttons, aligned as in Home.
- Filter pills in a horizontal row: "Videos" (selected: accent with a play glyph), "Folders" (folder glyph), "Playlists" (playlist glyph). Selection switches the list below.
- Videos view: vertical list of VideoRow cards (glass, 20 dp radius, 96 × 56 thumbnails, title Headline, metadata Subhead "1080p • 24min"). The now-playing row shows `NowPlayingBars` and a pause control instead of the more button.
- Sort and view options from the more button: Name, Date added, Duration, Size; ascending and descending; list or grid.
- Folders view: each folder row shows the folder name, count "12 videos", and the folder path in Caption. Tapping opens the folder's videos.
- Playlists view: list of playlists with name and count; "New playlist" row at the top (creates a playlist after a name prompt).
- Mini player above the tab bar when playing.
- Floating tab bar with Library selected.
- Search: the search round button opens a search field at the top with live filtering by title (case- and diacritic-insensitive).

#### 6.4.1 Library empty and error states
- No videos: the empty state from 6.2.1.
- No search results: "No matches for “{query}”" with "Clear search".
- Empty playlist: "This playlist is empty" with "Add videos" (opens picker sheet listing library videos with checkboxes).

### 6.5 Playlist [Reference 3, right]
- Header with back (44 dp), title "Playlist" (Title 1), search and more round buttons.
- Filter pills: "All" (selected: accent-tinted glass with accent text), "Videos", "Folders", "Playlists".
- Rows: thumbnail 96 × 56 at left, title (Headline), metadata "4K • 60fps • 312 MB" (Subhead, with file size), duration badge on the thumbnail, more round button on the right.
- Mini player at the bottom with the thumbnail, title, time "00:12 / 24:32", pause and close controls. Tapping opens the player.
- Tab bar with Library selected (as in reference 3, right, the Library tab is accent; Playlist screen is reached from Library).

### 6.6 Settings [Reference 3, left]
- Header: back round button (44 dp, left), "Settings" (Title 1) and search round button (right). Search filters settings entries by label.
- Identity card (glass, 24 dp radius): play-triangle mark in orange (from the About mark), "Pheran" (Title 2), "Offline Video Player" (Body), "Play • Organize • Enjoy" (Caption).
- Rows (each a glass row, 64 dp, 20 dp radius, separated by 10 dp):
  1. **Appearance** — "Light / Dark / Auto". The row contains the segmented preview switch (Light, Dark) and a chevron. Options: Light, Dark, Auto (follows the system).
  2. **Playback** — "Speed • Gesture • Controls". Opens playback settings (9.2).
  3. **Subtitle** — "Size • Style • Encoding". Opens subtitle settings (9.3).
  4. **Audio** — "Track • Equaliser". Opens audio settings (9.4).
  5. **Downloads** — "Path • Quality • Limit" with the current storage used, e.g. "12.4 GB". Opens storage settings (9.5). The value is the storage used by Pheran's own saved files (snapshots, exports, copied subtitles, thumbnails cache).
  6. **Privacy & Security** — "Permissions • Data". Opens privacy settings (9.6), including App Lock.
  7. **About Pheran** — "Version 1.0.0". Opens About (6.7).
- "Exit App" button at the bottom (glass pill, 56 dp, exit icon, white text). Stops playback, releases the media session, and finishes all activities.

### 6.7 About [Reference 4, left]
- Header: back round button (left), "About" (Headline, centred), and a round button with the scan/check icon on the right that runs "Check library" (rescans and reports the count).
- Identity card: play mark in orange (vector, 72 dp), "Pheran" (Title 1), "Offline Video Player", "Play • Organize • Enjoy".
- Version group: "Version" 1.0.0 and "Build" 1001 (from BuildConfig, real values).
- Links group (glass rows with icons):
  - Rate Us: opens the Play Store listing (intent, no network use by the app).
  - Share App: system share sheet with the store link.
  - Feedback: opens an email draft to the support address in strings.
  - Privacy Policy: opens the policy URL in the browser.
  - Terms of Service: opens the terms URL in the browser.
- Footer pill: "Made with ♥ for video lovers" (Caption, centred).
- Open-source licences row (added): opens the licence list (required by the libraries used).

### 6.8 App Lock: Pattern [Reference 4, middle]
- Shown when app lock is enabled, on launch and when returning from the background after the lock timeout (Settings: Immediately, 1, 5 minutes).
- Lock icon (glass padlock, 96 dp) centred at 22% of screen height.
- Title "App Lock" (Title 1). Body "Draw your pattern" (Body, `textSecondary`).
- Progress dots (four small circles, 8 dp) showing the number of pattern nodes entered as the first hint; they fill as the user draws.
- Pattern grid (Section 5): 3×3 nodes, connected path in `accent` with a soft glow line (2 dp stroke, `accent` at 90% plus a 6 dp `accent` at 25% underlay). Nodes are white at 50% and fill to white when touched.
- Below the grid: "Forgot Pattern?" glass pill button (Caption/Headline).
- Rules:
  - Minimum four nodes. Shorter patterns show "Connect at least four dots." in `danger`.
  - Each node may be used once per attempt.
  - Wrong pattern: grid shakes 6 dp twice over 300 ms, error text "Wrong pattern. Try again." in `danger`, the path turns `danger`.
  - Five wrong attempts: locked for 30 seconds, then 60, then 5 minutes, with a countdown "Try again in 0:30".
  - Correct pattern: unlocks with a 200 ms fade, resets the attempt counter.
- "Forgot Pattern?" flow (D7):
  - Sheet: "Remove app lock?" body "Your videos and settings are not changed. You can set the pattern again later."
  - Confirm with the device's own screen lock (BiometricPrompt with DEVICE_CREDENTIAL). On success, app lock is removed. On cancel, nothing changes.
- Setting a pattern (Settings > Privacy & Security > App Lock): draw the pattern, draw it again to confirm, mismatch shows "Patterns don't match. Try again.", success shows "App lock is on" with a check.
- Storage: the pattern is never stored in plain form. It is hashed with PBKDF2-HMAC-SHA256 (210,000 iterations, 32-byte output, 16-byte salt) and the result is wrapped with an HMAC key in the Keystore.

### 6.9 Tips and the in-app floating player [Reference 4, right]
- First-run tip "Swipe to seek" (shown once, dismissable, and again from Settings > Playback > Show tips):
  - A floating mini player window (16:9, 200 dp wide, close button top right with 44 dp touch area, play/pause at centre, progress bar at the bottom in accent) over a dimmed background.
  - Illustration: left and right arrows with a hand gesture (vector).
  - Title "Swipe to Seek" (Title 2), body "Swipe left or right on the video to jump forward or back." (Body, `textSecondary`), pill "Got it".
- The floating mini player (6.9.1) is a real feature, not only a tip illustration.

#### 6.9.1 Floating mini player
- Appears when the user leaves the player (back or home) while a video is playing, and the app setting "Keep playing in a window" is on (default off). Otherwise the mini bar above the tab bar is used.
- 200 dp wide window, drag to move, snaps to the nearest edge, play/pause and close (close stops and dismisses the window). Tap the window to open the full player at the same position.
- Shown only while the app is in the foreground. In background, playback continues with the media notification (7.5), without the floating window.

---

## 7. Playback Engine

### 7.1 Formats and codecs
- Containers: MP4, M4V, MOV, MKV, WebM, 3GP, TS, MPEG-PS as supported by Media3's extractors on the device. The format list is detected at runtime, not hard-coded.
- Video: H.264, HEVC (H.265), VP9, AV1 where the device's hardware decoder reports support. Software fallback only where Media3 provides it on the device.
- Audio: AAC, MP3, Opus, Vorbis, FLAC, AC-3 and E-AC-3 where supported by the device.
- Unsupported: shown with the codec name (6.3.1).
- Hardware decoding preferred; the choice is shown in Video info (6.3.4).
- HDR (HLG, HDR10) video: played when the display and decoder support it; tone-mapped otherwise.
- Frame rates up to 120 fps; the player keeps timing at the display rate.

### 7.2 Playback behaviour
- Resume: the position is saved every 5 seconds while playing, on pause, on exit, and on leaving the app. Resume is per video and remembered for 90 days.
- Completion: videos at 95% or more are marked watched and removed from "Continue" in the hero card.
- Auto-play next: from the queue (folder or playlist order). Off by default for single videos.
- Loop modes: off, repeat one, repeat all (queue).
- Speed: 0.5×, 0.75×, 1×, 1.25×, 1.5×, 2×, with pitch correction on. Speed is remembered globally and shown in the player menu.
- Audio focus: pause on call or other app taking focus; resume after a transient loss only if it was playing.
- Headphones unplugged: pause.
- Screen timeout: the screen stays on during playback (the flag is set only while playing).
- Brightness and volume changes are restored when leaving the player.

### 7.3 Gestures (player)
- Single tap: toggle controls.
- Double tap on the left third: seek back 10 s. On the right third: seek forward 10 s. Repeated taps add up (20 s, 30 s), with a ripple and the total in the centre.
- Horizontal drag: seek. A preview time bubble shows the target time. Release to apply. Sensitivity: full screen width equals 120 seconds, capped by the video length.
- Vertical drag, left half: brightness. Right half: volume. Each shows the value in the slider and as a percentage.
- Pinch: zoom in and out between fit, fill, and 2× crop (video aspect modes: Fit, Fill, Crop, 16:9, 4:3). Double tap in the centre toggles play/pause.
- Gesture settings (9.2) can disable any gesture or swap left and right.

### 7.4 Subtitles
- Embedded text tracks listed by language and title.
- External files: `.srt` and `.vtt` next to the video, same base name, plus any `.srt` or `.vtt` the user adds through the picker.
- Encoding detection: UTF-8 with BOM, UTF-16, Windows-1252 fallback. The user can override the encoding in subtitle settings.
- Style: text size (small to extra large), text colour, background (none, translucent black, solid), outline, position (bottom, top), and delay (±5 seconds in 0.1 s steps).
- Subtitle delay and style apply live and are saved per video (optional) or globally.

### 7.5 Background playback and media notification
- `MediaSessionService` holds the session. The notification shows the title, thumbnail, previous, play/pause, next, and close.
- Lock-screen and headset controls work through the media session.
- The notification channel is "Playback", low importance, no sound.
- Stopping playback removes the notification and the foreground service.

### 7.6 Picture in Picture
- Entered from the player menu, and automatically on leaving the app while playing (API 31+ with auto-enter; API 26–30 via a manual button).
- Shows video only; controls: play/pause, previous, next, and close, as the system provides.
- Where PiP is not supported, the menu item reads "Not available on this device" and is not hidden silently.

### 7.7 Equaliser (D8)
- Uses the platform equaliser effect bound to the player's audio session.
- Presets (Flat, Bass Boost, Treble, Voice, Rock, Pop, Jazz, Classical) and a per-band control (five bands), as the platform reports them.
- Shown only when the platform reports an available equaliser; otherwise the row reads "Not available on this device".

### 7.8 Snapshot
- Saves the current frame at the displayed video resolution to `Pictures/Pheran` through MediaStore, as JPEG (quality 95) or PNG (setting). Shows a toast "Saved to Pictures/Pheran" with a "View" action.
- Protected content (DRM) returns a black frame. The app then shows "This video doesn't allow snapshots."

---

## 8. Library and Data

### 8.1 Scanning
- `MediaStore.Video.Media` query on a background dispatcher, paged 200 at a time, with a `ContentObserver` to refresh when media changes.
- Each video record: MediaStore id, URI, display name, title, size, duration, date added, date modified, folder path, MIME type.
- Resolution and frame rate come from the file (MediaMetadataRetriever or MediaExtractor). They are cached in Room and refreshed when the file's modified date changes.
- Labels: "4K" (2160p and above), "1080p", "720p", and so on; frame rate shown when above 30 fps ("60fps").
- Folders: grouped by parent path. The folder list is derived; no folder is created or moved.
- Scan progress is never shown as a blocking overlay. A small "Scanning 240 videos" line appears under the Library header and disappears when done.

### 8.2 Thumbnails
- Generated at 480 px wide, from 10% into the video (or 2 seconds for short clips), cached on disk (Coil) with a 300 MB limit configurable in Settings (9.5).
- Placeholder: a glass tile with the play glyph while loading.

### 8.3 History, bookmarks, playlists
- History: last 200 entries, with the date, last position, and duration. Entries can be removed one by one or cleared.
- Bookmarks: per video, with time, label, and creation date. Tapping a bookmark resumes at that time.
- Playlists: name, ordered video references. Playlists store references (MediaStore ids). When a video is removed from the device, its entries show "No longer available" and can be removed.

### 8.4 Search
- Title search, case- and diacritic-insensitive, matching any word in order. Results update as the user types, with a 150 ms debounce. Results include folders and playlists in separate sections.

### 8.5 File actions
- Rename: uses `MediaStore.createWriteRequest` (API 30+) or SAF; the system shows the confirmation. Below API 30, the rename uses the file's parent document through SAF after the user grants the folder.
- Delete: uses `MediaStore.createDeleteRequest` (API 30+) or the SAF delete with the same confirmation. Removing from the library only (no file delete) is a separate, explicit action.
- Share: `Intent.ACTION_SEND` through `FileProvider` with read permission for the single file.
- Info: read from the file; nothing is written.

### 8.6 Settings and data storage
- DataStore holds preferences (theme, speed, gestures, subtitle style, App Lock settings as the wrapped hash, library sort, last tab).
- Room holds the index, history, bookmarks, playlists, and resume positions.
- Pheran's own files (snapshots, copied subtitles, exports) are in app-specific storage under `Pictures/Pheran` (snapshots) and app files (subtitles). Their size is shown in Downloads settings (9.5).

---

## 9. Settings in Detail

### 9.1 Appearance
- Theme: Light, Dark, Auto. Default Dark. Auto follows the system.
- Accent colour: Orange (default), Blue, Green (accent applies to tabs, progress, selected chips).
- Reduce transparency: follows the system; the app also has an override switch.

### 9.2 Playback
- Default speed (0.5×–2×).
- Gestures: enable or disable double tap seek, horizontal seek, brightness, volume. Swap brightness and volume sides.
- Seek step: 5, 10 (default), 15, 30 seconds.
- Continue playing after the video ends: Off (default), Next in queue.
- Resume playback: On (default).
- Keep screen on while playing: On (default).
- Show tips again.
- Keep playing in a window (6.9.1): Off (default).

### 9.3 Subtitle
- Default subtitle on or off per video; preferred language.
- Text size, colour, background, outline, position, encoding override.
- Subtitle delay (saved per video or globally).

### 9.4 Audio
- Preferred audio language.
- Equaliser (7.7) and presets.
- Pitch correction at speed changes: On (default).
- Volume boost: Off (default); when on, raises the gain up to a limit the platform allows and warns about distortion.

### 9.5 Downloads (storage)
- Snapshot location (read-only display of `Pictures/Pheran`).
- Snapshot format: JPEG (default) or PNG.
- Thumbnail cache limit: 100 MB, 300 MB (default), 1 GB, or none.
- Clear thumbnails, clear snapshots (confirmed, lists the count and size), and clear copied subtitles (confirmed).
- The value at the top of the Settings row shows the total of these.

### 9.6 Privacy & Security
- Permissions: shows the status of media access and notifications, with a button to open system settings for each.
- App Lock: On or Off. When on: Change pattern, Lock timeout (Immediately, 1 minute, 5 minutes), Lock when the screen turns off (On by default).
- Data: "Clear watch history", "Clear bookmarks", "Clear playlists", "Reset all Pheran settings" (each confirmed; none deletes video files).
- Network: a fixed line "Pheran has no internet permission. Nothing leaves this device."

### 9.7 Exit App
- Confirmed by a sheet: "Exit Pheran? Playback will stop." with "Exit" and "Cancel". Exit stops playback, clears the media session, and finishes the activity.

---

## 10. Permissions and Privacy

| Permission | When | Purpose |
|---|---|---|
| `READ_MEDIA_VIDEO` (API 33+) | First launch (6.1.1) | Find and play videos |
| `READ_EXTERNAL_STORAGE` (API 26–32) | First launch | Same, on older versions |
| `POST_NOTIFICATIONS` (API 33+) | When playback starts | Media notification |
| SAF tree (user picks a folder) | Only when the user chooses folders outside MediaStore | Access to that folder |
| `WRITE_EXTERNAL_STORAGE` (API 26–28, only for snapshots) | When the user saves a snapshot on those versions | Save to Pictures |
| `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_MEDIA_PLAYBACK` | During playback | Keep playback and the notification |
| `WAKE_LOCK` | During playback | Keep playing |

No `INTERNET`, no location, no contacts, no microphone, no camera, no accessibility service, no device administrator. Backups exclude the Room database and the lock hash (`backup_rules.xml`, `data_extraction_rules.xml`).

---

## 11. Layout, Devices, and Invariants

### 11.1 Size matrix (dp, portrait unless noted)
- Phones: 360 × 640, 360 × 800, 393 × 873, 412 × 915, 448 × 998.
- Landscape: 640 × 360 (small phone), 915 × 412.
- Foldables: cover 360 × 780; inner 673 × 841; posture half-open (tabletop) for the player: video in the top half, controls in the bottom half.
- Tablets: 800 × 1280 (portrait), 1280 × 800 (landscape).
- Split screen: 320 × 640, 480 × 640.
- Font scale: 1.0, 1.3, 2.0. Display size: default and largest.
- Light and dark themes. Arabic (RTL).

### 11.2 Adaptive rules
- Phones (under 600 dp width): single column library and home, floating tab bar.
- Tablets (600 dp and wider): Library shows the folder list on the left (320 dp) and the list on the right; Home shows the hero card at 400 dp max width and the tiles in a grid.
- Player: on tablets, controls use the same positions, scaled to keep 48 dp targets; the video stays centred with its aspect ratio (no stretching).
- Landscape player: the video fills the screen with cutout and navigation insets respected. Controls move to the edges. Bottom bar shows at most five items.
- Foldable posture: when the device is half-open, the player places the video in the upper area and the controls in the lower area.
- No overlap: floating tab bar and mini player never cover the seek bar or player controls. Controls use the insets (`WindowInsets.safeDrawing`).

### 11.3 Invariants (automated for every screen and size)
1. No overlapping interactive elements (except intended overlays such as the mini player above the tab bar, which is positioned above the bar).
2. Every interactive element inside the safe drawing area and cutouts.
3. Touch targets at least 48 × 48 dp.
4. The last item of every list is reachable.
5. No clipped text at font scale 2.0.
6. Video aspect ratio preserved at every size (no distortion).
7. Floating controls never cover the seek bar at the smallest landscape height.

---

## 12. Accessibility and Localisation

- Every control has a content description, including icons on video ("Play", "Pause", "Previous video", "Next video", "Seek back 10 seconds", "Brightness", "Volume").
- Seek bar is adjustable with TalkBack (announces the current time and total).
- Gestures have button equivalents (7.3 and 6.3); no feature needs a gesture alone.
- Colour is never the only cue: selected filters have text and a bar; errors have text.
- Subtitles can be enlarged and the background made solid for readability.
- Reduce Motion disables the shake, slide, and glow animations.
- Text scales to 200%.
- Contrast: Section 4.6.
- Strings in `strings.xml` with plurals. Launch languages: English, Arabic (full RTL), Spanish, French, German, Portuguese (Brazil), Hindi, Indonesian, Japanese, Simplified Chinese.
- Durations and sizes use locale formatting.

---

## 13. Performance

| Metric | Target |
|---|---|
| Cold start to splash-to-Home | Under 1.2 s on a mid-range device |
| Open a video to first frame | Under 500 ms for local MP4 H.264 1080p |
| Library scan of 2,000 videos | First page shown under 300 ms; full index under 10 s; no frame drops over 16 ms while scrolling |
| Thumbnail for a visible row | Cached: under 50 ms; generated: under 300 ms, off the main thread |
| Seek response | Under 150 ms to show the new frame for local files |
| Dropped frames on 1080p 60 fps H.264 | Under 1% in a 10-minute test on a mid-range device |
| 4K 60 fps HEVC | Plays smoothly on devices whose hardware decoder supports it; otherwise shows "Hardware decoding not available. Playback may be slow." |
| Memory during playback | Under 250 MB on a 1080p video |
| Battery | Under 9% per hour of 1080p playback with the screen at 50% brightness, measured on a mid-range device |
| App Lock unlock | Under 100 ms after a correct pattern |

---

## 14. Security and Privacy Details

- Pattern hash: PBKDF2-HMAC-SHA256, 210,000 iterations, 16-byte random salt, 32-byte output. The output is stored with an HMAC over it using a Keystore-backed key (`setUserAuthenticationRequired(false)`, hardware-backed where available). The plain pattern is zeroed from memory after hashing.
- Attempt limiter: counters persist across restarts; the lockout timer uses the elapsed realtime clock so changing the device clock does not reset it.
- Logs: release builds log errors without file names, paths, titles, or pattern data.
- Snapshot and file-action confirmations always name the file.
- No clipboard writes except when the user taps Copy in the info sheet.
- Backups exclude the lock data and the database.

---

## 15. Testing

### 15.1 Unit (JVM)
- Gesture maths: seek distance per drag, brightness and volume steps, clamping at 0 and 100%.
- Subtitle parsing for SRT and WebVTT (timing, overlap, malformed lines), encoding detection on UTF-8 BOM, UTF-16, and Windows-1252 samples.
- Resume: save, reload, the 90-day expiry, and the 95% watched rule.
- Pattern: hashing, verification, minimum length, node reuse, the attempt limiter timings (5 failures → 30 s, then 60 s, then 300 s).
- Search normalisation and ordering.
- Labels: resolution and frame rate formatting boundaries (2160p, 1440p, 1080p, 60 fps vs 30 fps).
- Speed and seek step settings persistence.
- Queue behaviour: next, previous at start, repeat modes.

### 15.2 Playback (instrumented with fixtures)
- Fixture set (generated by the team with an encoder, owned by the team, no third-party content): H.264 MP4 1080p 30 fps, HEVC 4K 60 fps, VP9 WebM, AV1 MKV, MP3 audio-only, a file with two audio tracks, a file with embedded subtitles, a file with an external SRT, a corrupted MP4, a truncated MKV, a zero-byte file.
- Each fixture: opens, plays, seeks, changes speed, changes subtitle and audio track where present, resumes at the saved position.
- Unsupported fixture shows the codec message (6.3.1).

### 15.3 UI and snapshots
- Every screen in Section 6 at every size in 11.1, light and dark, font scales 1.0 and 2.0, Arabic.
- Snapshot diff above 0.5% of pixels fails. Video frames are replaced with a fixed test frame in snapshot tests.
- Invariant checks (11.3) on every screen.
- Contrast check on every text style over glass and over the test frame (Section 4.6).

### 15.4 Device and stress
- Matrix: at least one phone each from Google, Samsung, Xiaomi/Redmi, Oppo or Vivo, Infinix or Tecno (where available), one foldable, one tablet, and one Android 8 device.
- 2-hour continuous playback test per device class; no crash, no memory growth above 50 MB.
- Monkey test: 10,000 events across all screens.
- Rotation and split-screen transitions during playback: position and state preserved.
- Process death during playback: restores the position and the screen.
- Permission denied and revoked mid-session: the library and player show the correct message.

### 15.5 Performance
- Macrobenchmark: cold start, library scroll with 2,000 items, player open, seek.
- Frame timing for player controls and gestures.

---

## 16. Release

- `versionName "1.0.0"`, `versionCode 1`. Build number displayed in About comes from BuildConfig.
- Play App Signing. Keystore never committed.
- R8 and resource shrinking on. Release build passes Section 15.
- Play listing: "Pheran: Offline Video Player", category Video Players & Editors, content rating questionnaire, Data Safety: no data collected, no data shared, everything on device, privacy policy URL, support email.
- Screenshots from the built app only. Use the user's own test videos or the team's fixtures; no third-party scenes.
- Staged rollout: 10%, 50%, 100% with crash and ANR monitoring.
- The app declares no network permission, so the Data Safety form and the manifest must match.

---

## 17. Build Order

Each step ends with tests passing and reviewed snapshots for any screen it adds.

1. Project setup: Kotlin, Compose, Hilt, Room, DataStore, Media3, CI with lint, unit tests, licence check, font licence files.
2. Design system: tokens (Section 4), glass surfaces with blur and fallback, components (Section 5), invariant harness (11.3).
3. Splash and permission flow (6.1, 6.1.1).
4. Library data: MediaStore scan, Room index, thumbnails (Section 8). Gate: 2,000-video library scans to the targets in Section 13.
5. Home (6.2) and Library (6.4) with search, filters, sorts, empty states.
6. Playback service and controller (Section 7.1, 7.2, 7.5). Gate: all fixture formats play and resume.
7. Player screen (6.3): controls, seek bar, brightness and volume sliders, bottom bar, states. Gate: snapshots and invariants pass in portrait and landscape.
8. Gestures (7.3) and tips (6.9).
9. Subtitles (7.4, 6.3.3) and audio tracks (6.3.4).
10. Queue, playlists, bookmarks, history (6.3.2, 6.5, 8.3).
11. Mini player and floating window (6.9.1).
12. Picture in Picture (7.6), equaliser (7.7), snapshots (7.8).
13. File actions and info (8.5).
14. Settings (6.6, Section 9), About (6.7), Exit (9.7).
15. App Lock (6.8, Section 14). Gate: attempt limiter and recovery tested.
16. Accessibility, localisation, RTL. Gate: 200% font and Arabic snapshots pass.
17. Foldable, tablet, landscape, split-screen pass (11.2). Gate: all sizes in 11.1 reviewed.
18. Performance (Section 13), device matrix, 2-hour playback tests, Play release.

### 17.1 Working rules
- Build from this document. Add missing decisions to Section 2 first.
- No mock content, no bundled third-party videos, no demo data in release builds.
- No placeholder screens, empty handlers, or TODO comments in merged code.
- Every control works or shows the documented honest message (Section 1 rule 2).
- No network permission. No network calls.

---

## 18. Acceptance Checklist

- [ ] Splash, Home, Player, Library, Playlist, Settings, About, App Lock, and the tip overlay match the references in layout and style, with the decisions in Section 2.
- [ ] The library shows only the user's own videos; the empty state appears when there are none.
- [ ] Every item in the player works: play, pause, previous, next, seek bar, brightness, volume, gestures, subtitles, audio track, speed, loop, bookmarks, PiP, snapshot, info, share, rename, delete.
- [ ] Resume works after closing the app, after process death, and after rotation.
- [ ] Background playback has a working media notification and lock-screen controls.
- [ ] App Lock: pattern set, unlock, wrong attempts, lockout timer, and "Forgot Pattern?" recovery that does not touch videos.
- [ ] Settings rows each open a working screen or change a working value.
- [ ] Every layout invariant in 11.3 passes at every size in 11.1.
- [ ] Contrast over glass and video meets 4.5:1.
- [ ] The app has no network permission and makes no network calls.
- [ ] Performance targets in Section 13 are measured on the device matrix.
- [ ] Play listing, Data Safety, and screenshots match the shipped behaviour.

---

## 19. Honest Limits

- Blur and glass depth depend on the device's graphics support. Older Android versions show the same look with a tint instead of real blur.
- Hardware decoders differ between devices. 4K 60 fps HEVC and AV1 depend on the chip. Where a device cannot decode a format smoothly, the app says so.
- Equaliser and some audio effects depend on the manufacturer's audio implementation.
- Picture in Picture behaviour follows the system; some manufacturers limit it.
- Subtitle formats beyond SRT, WebVTT, and embedded text (for example ASS/SSA styling) are not rendered in v1.0.
- Frame-rate and resolution labels are read from the file; a wrong container value shows a wrong label.
- Pixel-perfect matching to the references needs the design file. The metrics in this document are close targets; check with the overlay method in the other Pheran-style specifications before release.
- The reference images contain sample scenes that cannot be shipped; the app uses only the user's own videos.

