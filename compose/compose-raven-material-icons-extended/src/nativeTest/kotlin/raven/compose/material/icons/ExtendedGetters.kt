@file:Suppress("DEPRECATION")

package raven.compose.material.icons

import raven.compose.material.icons.automirrored.filled.*
import raven.compose.material.icons.automirrored.outlined.*
import raven.compose.material.icons.automirrored.rounded.*
import raven.compose.material.icons.automirrored.sharp.*
import raven.compose.material.icons.automirrored.twotone.*
import raven.compose.material.icons.filled.*
import raven.compose.material.icons.outlined.*
import raven.compose.material.icons.rounded.*
import raven.compose.material.icons.sharp.*
import raven.compose.material.icons.twotone.*
import raven.compose.ui.graphics.vector.ImageVector

// Extended getters the tests draw, by name, written from the downloaded drawables when the module
// was added. Each is referenced, so a missing one fails to compile. All 11,105 names were checked
// against upstream's material-icons-extended 1.7.8 then; drawing them all would take too long.

/** Every drawable with an even-odd path: 45, with their AutoMirrored getters. */
internal val evenOddGetters: List<Pair<String, () -> ImageVector>> = listOf(
    "Icons.Filled.BakeryDining" to { Icons.Filled.BakeryDining },
    "Icons.Filled.Ballot" to { Icons.Filled.Ballot },
    "Icons.Filled.BreakfastDining" to { Icons.Filled.BreakfastDining },
    "Icons.Filled.BrunchDining" to { Icons.Filled.BrunchDining },
    "Icons.Filled.BuildCircle" to { Icons.Filled.BuildCircle },
    "Icons.AutoMirrored.Filled.FactCheck" to { Icons.AutoMirrored.Filled.FactCheck },
    "Icons.Filled.FactCheck" to { Icons.Filled.FactCheck },
    "Icons.Filled.Flaky" to { Icons.Filled.Flaky },
    "Icons.Filled.GridView" to { Icons.Filled.GridView },
    "Icons.Filled.HorizontalRule" to { Icons.Filled.HorizontalRule },
    "Icons.Filled.HowToReg" to { Icons.Filled.HowToReg },
    "Icons.Filled.Icecream" to { Icons.Filled.Icecream },
    "Icons.Filled.LunchDining" to { Icons.Filled.LunchDining },
    "Icons.Filled.MapsUgc" to { Icons.Filled.MapsUgc },
    "Icons.Filled.PeopleAlt" to { Icons.Filled.PeopleAlt },
    "Icons.Filled.PushPin" to { Icons.Filled.PushPin },
    "Icons.Filled.RepeatOn" to { Icons.Filled.RepeatOn },
    "Icons.Filled.RepeatOneOn" to { Icons.Filled.RepeatOneOn },
    "Icons.Filled.ReplayCircleFilled" to { Icons.Filled.ReplayCircleFilled },
    "Icons.Filled.ShuffleOn" to { Icons.Filled.ShuffleOn },
    "Icons.Filled.TakeoutDining" to { Icons.Filled.TakeoutDining },
    "Icons.Filled.WorkOutline" to { Icons.Filled.WorkOutline },
    "Icons.Outlined.AdminPanelSettings" to { Icons.Outlined.AdminPanelSettings },
    "Icons.Outlined.BuildCircle" to { Icons.Outlined.BuildCircle },
    "Icons.AutoMirrored.Outlined.FactCheck" to { Icons.AutoMirrored.Outlined.FactCheck },
    "Icons.Outlined.FactCheck" to { Icons.Outlined.FactCheck },
    "Icons.Outlined.Flaky" to { Icons.Outlined.Flaky },
    "Icons.Outlined.HorizontalRule" to { Icons.Outlined.HorizontalRule },
    "Icons.Outlined.MapsUgc" to { Icons.Outlined.MapsUgc },
    "Icons.Rounded.BuildCircle" to { Icons.Rounded.BuildCircle },
    "Icons.AutoMirrored.Rounded.FactCheck" to { Icons.AutoMirrored.Rounded.FactCheck },
    "Icons.Rounded.FactCheck" to { Icons.Rounded.FactCheck },
    "Icons.Rounded.Flaky" to { Icons.Rounded.Flaky },
    "Icons.Rounded.HorizontalRule" to { Icons.Rounded.HorizontalRule },
    "Icons.Rounded.MapsUgc" to { Icons.Rounded.MapsUgc },
    "Icons.Rounded.PeopleAlt" to { Icons.Rounded.PeopleAlt },
    "Icons.Rounded.PushPin" to { Icons.Rounded.PushPin },
    "Icons.Sharp.BuildCircle" to { Icons.Sharp.BuildCircle },
    "Icons.AutoMirrored.Sharp.FactCheck" to { Icons.AutoMirrored.Sharp.FactCheck },
    "Icons.Sharp.FactCheck" to { Icons.Sharp.FactCheck },
    "Icons.Sharp.Flaky" to { Icons.Sharp.Flaky },
    "Icons.Sharp.HorizontalRule" to { Icons.Sharp.HorizontalRule },
    "Icons.Sharp.MapsUgc" to { Icons.Sharp.MapsUgc },
    "Icons.Sharp.PeopleAlt" to { Icons.Sharp.PeopleAlt },
    "Icons.Sharp.PinDrop" to { Icons.Sharp.PinDrop },
    "Icons.Sharp.PushPin" to { Icons.Sharp.PushPin },
    "Icons.TwoTone.Flaky" to { Icons.TwoTone.Flaky },
    "Icons.TwoTone.HorizontalRule" to { Icons.TwoTone.HorizontalRule },
    "Icons.TwoTone.MapsUgc" to { Icons.TwoTone.MapsUgc },
)

/** The TwoTone icons with a light layer other than 0.3. */
internal val oddAlphaGetters: List<Pair<String, () -> ImageVector>> = listOf(
    "Icons.TwoTone.AlternateEmail" to { Icons.TwoTone.AlternateEmail },
    "Icons.TwoTone.Gif" to { Icons.TwoTone.Gif },
    "Icons.TwoTone.Link" to { Icons.TwoTone.Link },
    "Icons.TwoTone.VerticalShadesClosed" to { Icons.TwoTone.VerticalShadesClosed },
)

/** Digit-led names, names differing only in case (AddChart, Addchart), icons 1.7.8 has that
 * Google's repository no longer does, icons Google has redrawn since, AutoMirrored icons and names the yardstick's corpora use. */
internal val otherGetters: List<Pair<String, () -> ImageVector>> = listOf(
    "Icons.Filled.AddChart" to { Icons.Filled.AddChart },
    "Icons.Filled.Addchart" to { Icons.Filled.Addchart },
    "Icons.TwoTone.AddChart" to { Icons.TwoTone.AddChart },
    "Icons.TwoTone.Addchart" to { Icons.TwoTone.Addchart },
    "Icons.Filled.LeaveBagsAtHome" to { Icons.Filled.LeaveBagsAtHome },
    "Icons.Rounded.LeaveBagsAtHome" to { Icons.Rounded.LeaveBagsAtHome },
    "Icons.Filled.Motorcycle" to { Icons.Filled.Motorcycle },
    "Icons.Sharp.Motorcycle" to { Icons.Sharp.Motorcycle },
    "Icons.Filled.Construction" to { Icons.Filled.Construction },
    "Icons.Filled.Gavel" to { Icons.Filled.Gavel },
    "Icons.Filled.Percent" to { Icons.Filled.Percent },
    "Icons.Filled._10k" to { Icons.Filled._10k },
    "Icons.AutoMirrored.TwoTone._360" to { Icons.AutoMirrored.TwoTone._360 },
    "Icons.TwoTone._360" to { Icons.TwoTone._360 },
    "Icons.AutoMirrored.Filled.Accessible" to { Icons.AutoMirrored.Filled.Accessible },
    "Icons.Filled.Accessible" to { Icons.Filled.Accessible },
    "Icons.Rounded.FormatListNumberedRtl" to { Icons.Rounded.FormatListNumberedRtl },
    "Icons.Filled.Visibility" to { Icons.Filled.Visibility },
    "Icons.Outlined.VisibilityOff" to { Icons.Outlined.VisibilityOff },
    "Icons.Filled.Folder" to { Icons.Filled.Folder },
    "Icons.AutoMirrored.Sharp.MenuBook" to { Icons.AutoMirrored.Sharp.MenuBook },
    "Icons.Sharp.MenuBook" to { Icons.Sharp.MenuBook },
    "Icons.TwoTone.Save" to { Icons.TwoTone.Save },
    "Icons.Filled.Fullscreen" to { Icons.Filled.Fullscreen },
)
