<!-- Hand-written: tools/bindgen doesn't generate compose-raven. Keep it in step with compose/. -->

# Raven in Kotlin/Native, through compose-raven

A Kotlin/Native app reaches Raven through **compose-raven**: Compose's runtime over Raven's
widgets, in `compose/` of Raven's repository. Each composable owns a Raven widget, so what Raven
tells screen readers, what the driver finds and what a preview draws are the same as in C. The
app doesn't call Raven's C functions itself; compose-raven's own test harness and tools stand in
for the driver's.

## A headless test

The harness is `compose-raven-test`, added as a test dependency
(`sourceSets.nativeTest.dependencies { implementation(project(":compose-raven-test")) }`).
`runRavenTest` starts Raven headless on the null backend, with a fixed animation time step and
live reload off, and shuts it down after the block:

```kotlin
import raven.compose.ui.test.runRavenTest
import kotlin.test.Test

class NotesTest {
    @Test
    fun addsANote() = runRavenTest {
        setContent { NotesApp() }                        // the app's composable, in one window
        onNodeWithTag("draft").performTextInput("buy milk")
        onNodeWithTag("add").performClick()
        onNodeWithTag("note-0").assertExists()
        onNodeWithText("buy milk").assertExists()
        onNodeWithTag("count").assertTextEquals("1 note")
    }
}
```

```sh
cd compose && ./gradlew :samples:notes:macosArm64Test   # linuxX64Test, mingwX64Test elsewhere
```

- **Finding**: `onNodeWithTag` (the composable's `Modifier.testTag`), `onNodeWithText`,
  `onNodeWithContentDescription`, `onNode(hasTestTag("a") and hasText("b"))`, `onAllNodes…`, and
  `onWindow`, `onDialog` and `onPopup` to look in one place. The app tags what a test or an agent
  needs to reach.
- **Acting**: `performClick`, `performTextInput` (types at the caret, as a keyboard does),
  `performTextReplacement`, `performKeyPress`, `performScrollToIndex`, `performMouseInput { }`,
  `performTouchInput { }`. They are real input, so a disabled button stays unpressed.
- **Checking**: `assertTextEquals`, `assertIsEnabled` and `assertIsNotEnabled`, `assertIsChecked`,
  `assertIsFocused`, `assertValueEquals`, `assertCountEquals`, `assertWindowCount`.
- **Idle**: every step waits for idle (no recomposition, snapshot apply or dispatched task
  pending), and `waitForIdle()` waits by hand. Time passes only as frames are drawn: `mainClock`
  with `autoAdvance = false` and `advanceTimeBy` looks at an animation mid-way.
- **What fails a test**: Raven's errors, an exception from a composable or a coroutine, and, with
  `checkLeaks` (on by default), a widget whose composable was never released or a block Raven
  still holds after the test.
- `setApplicationContent { }` hosts the app as `application { }` does, its own `Window`s, titles
  and `RavenTheme` included, for a test of several windows or of `exitApplication()`.

Underneath, a found node is a `FoundNode` (`compose-raven-ui-test`): its reads and its real-input
actions. The harness and the `ui.*` tools below share it, so a step in a test and an agent's
`ui.click` on the running app act alike. An app uses the harness's `onNode…`, not `FoundNode`.

## Previews

`renderPreview`, in `compose-raven-test`, renders a composable to a PNG with no window shown, from
an ordinary test. It starts a Raven of its own on headless Vulkan, so it is called from a test
function, not inside `runRavenTest`:

```kotlin
@Test fun variants() {
    renderPreview("build/previews/notes-A.png", width = 420.dp, height = 260.dp) { NotesVariantA() }
    renderPreview("build/previews/notes-B.png", width = 420.dp, height = 260.dp, scale = 2f, darkTheme = true) { NotesVariantB() }
}
```

- `scale` is device pixels per UI pixel, drawn at that scale rather than resampled; `darkTheme`
  picks Raven's dark or light look. The folders of the path are made as needed. Look at the PNG to
  judge it.
- Without a usable Vulkan driver it prints why, writes nothing and returns false. A preview is not
  a check, so that doesn't fail the test. An exception from the content, an error from Raven, or
  a file that can't be written does.
- It is for a screen that needs the app's own code (a custom composable, real data). A screen
  that doesn't is drafted as XML, below.

## Variants: XML first, then translated

`prototype`'s variants are drafted as Raven XML whatever the app is written in, and rendered
side by side with `raven_preview` (see `SKILL.md`):

```sh
raven_preview variants/*.xml -o previews/ --size 420x260
```

The winner is folded in by translating it to Kotlin with `raven-xml2compose`, built in
`compose/` by `./gradlew :tools:raven-xml2compose:linkDebugExecutableMacosArm64` (LinuxX64,
MingwX64) into `tools/raven-xml2compose/build/bin/<target>/debugExecutable/raven-xml2compose.kexe`:

```sh
raven-xml2compose variants/winner/ --out src/nativeMain/kotlin/app/ui --package app.ui
```

Read its warnings (`file:line:column: warning: ...`): an element or attribute compose-raven has no
equivalent for yet (`<Shortcut>`, `<ListView>`, `AccessibleName` on a text field) is left out
of the Kotlin, and is put back by hand, a `Modifier.semantics` or a `LazyColumn` say.

It writes one Kotlin file per XML file, a composable named after the file (`notes_screen.xml`
becomes `NotesScreen(modifier)`), with `// Generated by raven-xml2compose` at the top. A file
with that header is overwritten the next time, so edit the translation after moving it out of
`--out`, or keep the XML as the source. Inside Raven's repository, the `raven.compose-xml` Gradle
plugin translates an app's XML folder at every build instead. Actions are bound by hand in the
Kotlin afterwards: the XML has no app code.

## Serving the `ui.*` tools, and the app's own

`compose-raven-mcp` serves Raven MCP from a compose-raven app. Its `application` and
`singleWindowApplication` take an `McpConfig`; `McpConfig.fromEnvironment` starts the server only
with `RAVEN_MCP=1`, and adds the `ui.*` tools with `RAVEN_MCP_UI=1`:

```kotlin
import raven.compose.mcp.McpConfig
import raven.compose.mcp.McpTool
import raven.compose.mcp.singleWindowApplication

@Serializable
data class AddNote(@McpDescription("The note's text") val text: String)

fun main() = singleWindowApplication(
    mcp = McpConfig.fromEnvironment(McpConfig(name = "notes")),   // token: ~/.raven/mcp/notes.json
    title = "Notes",
) {
    NotesApp()
}

@Composable
fun NotesTools(notes: SnapshotStateList<Note>) {
    McpTool<AddNote>("notes.add", "Add a note at the end of the list") { args ->
        require(args.text.isNotBlank()) { "a note needs some text" }   // a throw is the call's failure
        notes += Note(args.text)
        "added note ${notes.size - 1}"
    }
}
```

- An `McpTool` is published while it is composed, and withdrawn when it leaves. Its input schema
  comes from the `@Serializable` type, and its handler runs on the UI thread as a coroutine.
- compose-raven's `ui.*` tools (`ui.tree`, `ui.find`, `ui.click`, `ui.type`, `ui.key`,
  `ui.act`, `ui.screenshot`) work over the composition's nodes, and reply with the same outline as Raven's
  own. `ui.screenshot` captures what the app draws on Vulkan, as it runs by default; on the null
  backend, in a headless test, the image is blank.
- A test hosts the server with `McpServer(config) { Window(…) { NotesApp() } }` inside
  `setApplicationContent`, and calls it with `McpTestClient`. The worked example is
  `compose/samples/notes`, its `NotesTest.kt`, and `./launch-notes` runs it
  (`RAVEN_MCP=1 RAVEN_MCP_UI=1 ./launch-notes`).

## Selectors

The `ui.*` tools take the selectors of `SKILL.md`, with one difference: **`tag=add`** finds a node
by its `Modifier.testTag`, in place of `widget=`, which names a widget of Raven's XML and is
refused here. `ui.tree` shows each node's tag (`button "Add" tag="add"`), so each line can be used
as a selector. A test finds nodes with the harness's matchers instead (`hasTestTag`, `hasText`),
not with selector strings.
