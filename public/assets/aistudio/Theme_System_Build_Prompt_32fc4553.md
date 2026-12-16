# Theme System: Light, Dark, and Soft Neumorphic

## UI Build Prompt

You are a senior UI engineer. Build the theme system for the app with exactly three themes:

1. **Light**: flat, clean, elevation by border and soft shadow.
2. **Dark**: flat, low-glare, elevation by border and deep shadow.
3. **Soft Neumorphic**: tactile surfaces. Raised elements look pressed out of the background with soft dual shadows (dark bottom-right, light top-left). Pressed and depressed elements sink in with inset shadows. Motion is smooth. Based on the uploaded Soft Neumorphic card.

Every screen works identically in all three themes. Only the tokens change, never the layout.

Use `themes.css` (delivered with this prompt) as the reference implementation for the web. Use `theme_preview.html` to review all three themes side by side. For other platforms, map the same token names (Section 5).

---

## 1. Non-Negotiable Rules

1. **Exactly three themes.** Light, Dark, and Soft Neumorphic. Do not add a dark neumorphic variant or any fourth theme.
2. **Same geometry in every theme.** Size, spacing, radius, font size, and position never change with the theme. Only colour and shadow change.
3. **Text contrast meets WCAG AA in all three themes.** Normal text 4.5:1, large text 3:1, non-text UI (borders for inputs, icon-only buttons, focus rings) 3:1.
4. **Affordance never depends on shadow alone.** Neumorphic controls have low edge contrast, so every control also has a label, an icon, or a visible state change.
5. **Focus is always visible** in every theme (2 px focus ring, 3 px offset).
6. **No flash on load.** The saved theme is applied before the first paint.
7. **Smooth switching.** Changing theme animates colours and shadows in 240 ms. With reduced motion on, the change is instant.
8. **Reduced motion and reduced transparency respected.** No movement or shadow animation under reduced motion. No translucency where reduced transparency is on.
9. **No hard-coded colours in components.** Components read tokens only.
10. **Strings and copy unaffected by theme.** No theme-specific wording.

---

## 2. Resolved Decisions

| # | Topic | Decision |
|---|---|---|
| D1 | Theme names | "Light", "Dark", "Soft Neumorphic" |
| D2 | Default | Light. "Auto" follows the system and maps to Light or Dark. Soft Neumorphic is chosen manually |
| D3 | Soft Neumorphic base | `#e0e5ec`, from the uploaded card. It is a light-tinted base, not a dark one |
| D4 | Neumorphic accent | `#2a56d6` for text, fills, and icons. The uploaded card uses `#4d7cfe` for its button text, which measures 3.0:1 on `#e0e5ec` and fails AA for text. The new value measures 4.9:1 |
| D5 | Neumorphic muted text | `#50586b` (5.7:1). The uploaded `#6d7587` measures 3.6:1 and fails AA |
| D6 | Shadow colours | Light shadow `#ffffff` at 80%, dark shadow `#a3b1c6` at 60%. No pure black shadows in neumorphic |
| D7 | Depression | Pressed and selected states use inset shadows. Raised states use outward shadows |
| D8 | Dark and Light elevation | Flat. Elevation shows through a 1 px border and a soft shadow, not dual neumorphic shadows |
| D9 | Transparency | Not used in the three themes. Surfaces are solid, which keeps contrast predictable |

---

## 3. Token Reference

### 3.1 Colour

| Token | Light | Dark | Soft Neumorphic |
|---|---|---|---|
| `bg` | `#f5f6f8` | `#14171f` | `#e0e5ec` |
| `surface` | `#ffffff` | `#1e2230` | `#e0e5ec` |
| `surface-2` | `#eef0f4` | `#262b3b` | `#d6dce5` |
| `text` | `#111318` | `#e8ebf3` | `#31344b` |
| `muted` | `#5b6270` | `#9aa3b8` | `#50586b` |
| `accent` (fills, icons) | `#2a56d6` | `#7aa2ff` | `#2a56d6` |
| `accent-text` (text on bg) | `#2a56d6` | `#7aa2ff` | `#2a56d6` |
| `on-accent` (text on accent fill) | `#ffffff` | `#0d1220` | `#ffffff` |
| `border` | `#e3e6ec` | `#2c3245` | transparent |
| `focus` | `#2a56d6` | `#9dbaff` | `#2a56d6` |
| `track` (slider, switch, progress) | `#e6e9ee` | `#262b3b` | `#e0e5ec` |
| `field-bg` | `#ffffff` | `#171b26` | `#e0e5ec` |
| `success` | `#1f7a4d` | `#5fd39a` | `#1d7a52` |
| `warning` | `#8a5a00` | `#f5c063` | `#8a5a00` |
| `danger` | `#b42318` | `#ff8a80` | `#b42318` |

### 3.2 Shadow

| Token | Light | Dark | Soft Neumorphic |
|---|---|---|---|
| `shadow-none` | none | none | none |
| `shadow-raised-sm` | `0 1 2 rgba(17,19,24,.06)` plus `0 1 1 rgba(17,19,24,.04)` | `0 1 2 rgba(0,0,0,.40)` | `5 5 10 #a3b1c6 @60%`, `-5 -5 10 #ffffff @80%` |
| `shadow-raised-md` | `0 2 4 .06` plus `0 8 20 .08` | `0 2 4 .35` plus `0 8 20 .35` | `9 9 16 #a3b1c6 @60%`, `-9 -9 16 #ffffff @80%` |
| `shadow-raised-lg` | `0 4 8 .06` plus `0 16 36 .12` | `0 4 8 .35` plus `0 16 36 .45` | `14 14 28 #a3b1c6 @60%`, `-14 -14 28 #ffffff @80%` |
| `shadow-pressed` | `inset 0 1 2 .10` | `inset 0 1 3 .45` | `inset 5 5 10 #a3b1c6 @60%`, `inset -5 -5 10 #ffffff @80%` |

Neumorphic shadow format: `x y blur colour`, with the dark shadow offset positively and the light shadow offset negatively.

### 3.3 Contrast check (measured)

| Pair | Theme | Ratio | Result |
|---|---|---|---|
| `text` on `bg` | Light | about 17:1 | Pass |
| `muted` on `bg` | Light | 5.7:1 | Pass |
| `accent` text on `bg` | Light | 5.7:1 | Pass |
| `on-accent` on `accent` | Light | 5.7:1 | Pass |
| `text` on `bg` | Dark | about 13:1 | Pass |
| `muted` on `surface` | Dark | 6.3:1 | Pass |
| `accent-text` on `surface` | Dark | 6.4:1 | Pass |
| `on-accent` on `accent` | Dark | 6.4:1 | Pass |
| `text` on `bg` | Neumorphic | 9.6:1 | Pass |
| `muted` on `bg` | Neumorphic | 5.7:1 | Pass |
| `accent-text` on `bg` | Neumorphic | 4.9:1 | Pass |
| `on-accent` on `accent` | Neumorphic | 6.2:1 | Pass |
| Focus ring on `bg` | Neumorphic | 4.9:1 | Pass (3:1 required) |
| Input border (inset) | Neumorphic | Not a 3:1 border | Add a visible label above every field, and a placeholder that is also legible. A field's depressed outline is not enough on its own |

Rule: any new colour pair must be checked before use. The test suite (Section 9) runs these checks automatically.

### 3.4 Shape, type, space, motion

| Token | Value |
|---|---|
| `radius-sm` / `md` / `lg` / `xl` / `pill` | 10 / 14 / 20 / 28 / 999 px |
| `space-1` to `space-8` | 4, 8, 12, 16, 20, 24, 32 px |
| `target-min` | 44 px (touch), 48 px for full-width buttons |
| Font | Platform UI font with Inter as the fallback |
| Body | 16 / 24, regular |
| Label | 14 / 20, semibold |
| Title | 20 / 26, bold |
| Heading | 28 / 34, bold |
| `ease` | `cubic-bezier(.2, .7, .2, 1)` |
| `dur-fast` | 150 ms (press) |
| `dur` | 240 ms (state change, theme switch) |
| `dur-slow` | 320 ms (progress fill) |

---

## 4. Theme Mechanism

### 4.1 Applying a theme
- The root element carries `data-theme="light" | "dark" | "neumorphic"`.
- Stored value key: `app-theme`. Stored values: `light`, `dark`, `neumorphic`, `auto`.
- `auto` resolves to `light` or `dark` from the system setting and listens for changes.
- Before the first paint, read the stored value and set the attribute (see the inline script in `theme_preview.html`). Never render first in the default theme and then switch.

### 4.2 Switching
- Switching updates the attribute and the stored value. Every themed property transitions over 240 ms with the shared easing.
- Switching never reloads the page, never resets scroll, and never clears form input.
- The switcher is available in Settings > Appearance, with three options and an Auto option. Each option shows a small preview swatch.

### 4.3 Components and tokens
- Components reference tokens only: `var(--surface)` on the web, `MaterialTheme`-free equivalents on native (Section 5).
- A component must not check the theme name. It reads tokens. If a component needs different behaviour in a theme, that is a token, not a condition.

---

## 5. Platform Implementation Notes

### 5.1 Web
Use `themes.css` as delivered. It defines the tokens and base components: surface, card, button, field, switch, segmented control, slider, chip, badge, list row, progress, toast.

### 5.2 Android (Compose)
- Define one `ThemeTokens` data class with the names in Section 3. Provide three instances and select with `CompositionLocalProvider`.
- Compose has no CSS-style shadows. Draw raised and pressed shadows with `Modifier.drawBehind` using `android.graphics.Paint` with `setShadowLayer` (outward) and an inner-shadow path for pressed states. Two passes are needed for neumorphic: one dark offset (+x, +y) and one light offset (−x, −y).
- Cache the shadow path and paint per size. Recompute only when size or theme changes.
- Use a 240 ms `animateColorAsState` for colours and `animateFloatAsState` for shadow offset and blur so the switch is smooth.
- Keep the pressed state at `dur-fast` (150 ms) and release at 240 ms.
- Respect `Settings.Global.TRANSITION_ANIMATION_SCALE`; when reduced, set durations to 0.

### 5.3 iOS (SwiftUI)
- Define a `Theme` environment value with the tokens and three presets.
- Raised shadow: two `shadow` modifiers, dark offset (+x, +y) and light offset (−x, −y), in the same colours as Section 3.2.
- Pressed (inset) shadow: draw with an overlay that clips to the shape and blurs an inverted fill, or use a `Canvas` path. Do not fake it with a single outer shadow.
- Animate with `.animation(.easeOut(duration: 0.24), value: theme)`.

### 5.4 Other frameworks
Map the token names to the framework's theme object. Keep the same token names in every platform so a designer's spec, the CSS, and the native code can be compared line by line.

---

## 6. Component States by Theme

Every component below must render in all three themes with these states. Each state is a token change, not a layout change.

| Component | Rest | Hover (pointer) | Pressed | Selected | Focus | Disabled | Error |
|---|---|---|---|---|---|---|---|
| Button (default) | Raised md | Raised lg | Pressed | n/a | Focus ring | 50% opacity, no shadow | n/a |
| Button (primary) | Accent fill, raised md | Raised lg | Pressed | n/a | Focus ring | 50% opacity | n/a |
| Icon button | Raised md, circle | Raised lg | Pressed | Pressed | Focus ring | 50% | n/a |
| Text field | Pressed (neumorphic), bordered (light, dark) | Border or raised, no motion | Focus: ring | n/a | Focus ring | 50% | Text in `danger` below the field, border in `danger` (light, dark) or a danger inset ring (neumorphic) |
| Switch | Track pressed, knob raised | Knob raised lg | Knob raised lg | On: track `accent`, knob moved | Focus ring on track | 50% | n/a |
| Checkbox / radio | Pressed square or circle | Raised sm | Pressed | Accent fill with check or dot | Focus ring | 50% | Danger border |
| Slider | Track pressed, thumb raised | Thumb raised lg | Thumb pressed | n/a | Focus ring | 50% | n/a |
| Segmented control | Track pressed, segments transparent | Segment raised sm | Pressed | Segment raised sm (or pressed in neumorphic) | Focus ring | 50% | n/a |
| Card | Raised md (neumorphic), surface with border (light, dark) | Raised lg | n/a | n/a | Focus ring on the whole card | n/a | n/a |
| List row | Flat | Raised sm | Pressed | Accent text and a leading check | Focus ring | 50% | n/a |
| Chip | Raised sm | Raised md | Pressed | Accent fill, on-accent text | Focus ring | 50% | n/a |
| Progress | Track pressed, fill accent | n/a | n/a | n/a | n/a | n/a | Fill `danger` |
| Toast | Raised lg | n/a | n/a | n/a | n/a | n/a | Text `danger` with an icon |

---

## 7. Motion

- State changes: 240 ms, shared easing.
- Press: 150 ms into the pressed state, scale 0.98. Release: 240 ms.
- Theme switch: 240 ms for colours and shadows together.
- Progress fill: 320 ms.
- Reduced motion: state changes stay, movement and scale go, and transitions drop to 1 ms.
- No looping animation in any theme.

---

## 8. Accessibility

- Contrast: Section 3.3 values, verified by the tests in Section 9.
- Focus: the 2 px ring with a 3 px offset, present on every interactive element in every theme. The ring colour is chosen from the table (`focus`), not from the accent.
- Touch targets: 44 px minimum; full-width buttons 48 px.
- Labels: every field has a visible label. Placeholders are never the only label.
- Colour is not the only cue: selected states also change text weight or show a check; errors also show text; disabled states also lose their shadow.
- Dynamic text sizing: layouts grow with text. Nothing is clipped at 200%.
- Reduce transparency: no translucency is used, so nothing changes.
- Screen readers: switch and segmented controls announce their state (`role="switch"` with `aria-checked`, and `aria-pressed` on segments).

---

## 9. Testing

### 9.1 Automated
- Contrast test: every token pair in Section 3.3 is computed from the token values and must meet the ratio for its use. Fails the build below threshold.
- Theme token completeness: each theme defines every token name. A missing token fails the build.
- Snapshot test: each component and each screen rendered in all three themes, with and without focus, pressed, disabled, and error states.
- Layout invariance: the same screen rendered in all three themes produces identical element boxes (position and size).
- No-flash test (web): load with each stored value and assert the first computed background equals the stored theme's background before the first frame.
- Persistence test: choose a theme, reload, the same theme is applied.
- Auto test: system changes from light to dark while `auto` is set, and the app follows.
- Reduced motion test: transitions are 1 ms when the setting is on.

### 9.2 Manual (every release)
- Review `theme_preview.html` in all three themes on phone-width and desktop-width viewports.
- Keyboard-only walkthrough in all three themes; focus visible at every step.
- Screen reader walkthrough of the switcher and one form in Soft Neumorphic.
- Check on a low-brightness and a high-brightness display, since neumorphic edges are sensitive to brightness.

### 9.3 Performance
- Neumorphic shadows are costly on long lists. Limit raised-md and raised-lg to cards and buttons. List rows use raised-sm only on hover or focus.
- On devices with frame drops, switch long lists to flat rows in neumorphic (a token change on the list only). Document the list of such screens.

---

## 10. Acceptance Checklist

- [ ] Exactly three themes exist: Light, Dark, Soft Neumorphic. Auto maps to Light or Dark.
- [ ] Soft Neumorphic matches the uploaded card: base `#e0e5ec`, raised dual shadows, sunken inset shadows.
- [ ] Every screen renders with identical layout in all three themes.
- [ ] All token pairs pass the contrast table in Section 3.3.
- [ ] Focus is visible in every theme on every interactive element.
- [ ] Theme switching animates in 240 ms and does not reset form input or scroll.
- [ ] The saved theme is applied before the first paint.
- [ ] Reduced motion removes movement and shadow animation.
- [ ] Every component in Section 6 shows every state in all three themes.
- [ ] Automated contrast, token, snapshot, and layout tests pass.

---

## 11. Honest Limits

- Neumorphism has less contrast at the edges of raised elements than flat design. Labels and state changes carry the meaning, so the theme stays usable. It is still harder to scan than Light or Dark, especially in bright sunlight.
- Shadows look different on screens with different brightness and gamma settings. The contrast tests check the values, not the perceived edge, so review on several displays.
- Long lists with many raised items are heavier to render in neumorphic. Section 9.3 gives the mitigation.
- Native neumorphic shadows need custom drawing on Android and layered effects on iOS. The look will match the web closely but not pixel for pixel.
- The uploaded card's accent and muted colours were changed to pass WCAG AA (Section 2, D4 and D5). If the brand needs the original colours, the text must be placed on a surface that passes, which changes the design.

