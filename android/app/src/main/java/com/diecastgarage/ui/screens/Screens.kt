@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.diecastgarage.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.FilledTonalButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.diecastgarage.data.Car
import com.diecastgarage.data.GarageStore
import com.diecastgarage.data.SampleData
import com.diecastgarage.ui.components.BlisterCard
import com.diecastgarage.ui.components.CarThumb
import com.diecastgarage.ui.components.CardGrid
import com.diecastgarage.ui.components.Panel
import com.diecastgarage.ui.components.QuietNotice
import com.diecastgarage.ui.components.SectionHead
import com.diecastgarage.ui.components.Tag
import com.diecastgarage.ui.components.TrackProgress
import com.diecastgarage.ui.components.Wordmark
import com.diecastgarage.ui.theme.Ground
import com.diecastgarage.ui.theme.Ink
import com.diecastgarage.ui.theme.Ink2
import com.diecastgarage.ui.theme.Link
import com.diecastgarage.ui.theme.LinkSoft
import com.diecastgarage.ui.theme.OnLinkSoft
import com.diecastgarage.ui.theme.Outline
import com.diecastgarage.ui.theme.OutlineSoft
import com.diecastgarage.ui.theme.Rare
import com.diecastgarage.ui.theme.SurfaceTint
import com.diecastgarage.ui.theme.SurfaceWhite
import com.diecastgarage.ui.theme.Track
import com.diecastgarage.ui.theme.ErrorRed

private val Gutter = 20.dp

@Composable
private fun Page(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Column(modifier.fillMaxSize().background(Ground).verticalScroll(rememberScrollState()).padding(horizontal = Gutter)) {
        content()
        Spacer(Modifier.height(120.dp)) // clears the Scan button and navigation bar
    }
}

private fun ownedCars() = GarageStore.recent.map { SampleData.byId(it) }

private data class SeriesStat(val name: String, val owned: Int, val total: Int)

private fun seriesStats(): List<SeriesStat> =
    SampleData.cars.groupBy { it.series }
        .map { (name, cars) ->
            SeriesStat(name, cars.count { GarageStore.count(it.id) > 0 }, cars.first().seriesTotal)
        }
        .filter { it.owned > 0 }
        .sortedByDescending { it.owned.toFloat() / it.total }

@Composable
private fun SearchBox(value: String, onChange: (String) -> Unit, modifier: Modifier = Modifier, readOnlyClick: (() -> Unit)? = null) {
    Row(
        modifier.fillMaxWidth().height(52.dp).clip(RoundedCornerShape(12.dp)).background(SurfaceWhite)
            .then(if (readOnlyClick != null) Modifier.clickable(onClick = readOnlyClick) else Modifier)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(Icons.Rounded.Search, contentDescription = null, tint = Ink2)
        Box(Modifier.weight(1f)) {
            if (value.isEmpty()) Text("Name, toy number or barcode", style = MaterialTheme.typography.bodyLarge, color = Ink2)
            if (readOnlyClick == null) {
                BasicTextField(value, onChange, singleLine = true, textStyle = MaterialTheme.typography.bodyLarge.copy(color = Ink), modifier = Modifier.fillMaxWidth())
            }
        }
    }
}

// ---------- Home ----------
@Composable
fun HomeScreen(onOpen: (String) -> Unit, onGoSearch: () -> Unit, onGoGarage: () -> Unit) {
    Page {
        Row(Modifier.fillMaxWidth().padding(top = 20.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Wordmark(Modifier.weight(1f))
            Box(Modifier.size(36.dp).clip(CircleShape).background(Ink), contentAlignment = Alignment.Center) {
                Text("SC", style = MaterialTheme.typography.labelMedium, color = Color.White)
            }
        }
        SearchBox("", {}, readOnlyClick = onGoSearch)
        SectionHead("Recently added", action = "My garage", onAction = onGoGarage)
        CardGrid(ownedCars().take(2)) { car, m -> BlisterCard(car, m, onClick = { onOpen(car.id) }) }

        seriesStats().firstOrNull()?.let { s ->
            Panel(Modifier.padding(top = 20.dp)) {
                Column(Modifier.padding(16.dp)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(s.name, style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
                        Text("${s.owned} of ${s.total}", style = MaterialTheme.typography.bodySmall, color = Ink2)
                    }
                    Spacer(Modifier.height(10.dp))
                    TrackProgress(s.owned, s.total)
                }
            }
        }
        Text(
            "${GarageStore.owned.values.sum()} cars \u00B7 ${GarageStore.wishlist.size} on your wishlist",
            Modifier.padding(start = 2.dp, top = 14.dp), style = MaterialTheme.typography.bodyMedium, color = Ink2,
        )
        Spacer(Modifier.height(16.dp))
        QuietNotice("Prototype build 0.1: the cars and numbers here are sample data. Scanning is the next build step.")
    }
}

// ---------- Search ----------
@Composable
fun SearchScreen(onOpen: (String) -> Unit) {
    var query by remember { mutableStateOf("") }
    var mainlineOnly by remember { mutableStateOf(false) }
    var notOwned by remember { mutableStateOf(false) }
    val results = SampleData.cars.filter { c ->
        (query.isBlank() || c.name.contains(query, true) || c.toyNumber.contains(query, true) || c.series.contains(query, true)) &&
            (!mainlineOnly || c.line == "Mainline") && (!notOwned || GarageStore.count(c.id) == 0)
    }
    Page {
        Spacer(Modifier.height(20.dp))
        SearchBox(query, { query = it })
        Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(mainlineOnly, { mainlineOnly = !mainlineOnly }, { Text("Mainline") }, colors = chipColors(), border = chipBorder(mainlineOnly),
                leadingIcon = if (mainlineOnly) ({ Icon(Icons.Rounded.Check, null, Modifier.size(18.dp)) }) else null)
            FilterChip(notOwned, { notOwned = !notOwned }, { Text("Not owned") }, colors = chipColors(), border = chipBorder(notOwned),
                leadingIcon = if (notOwned) ({ Icon(Icons.Rounded.Check, null, Modifier.size(18.dp)) }) else null)
        }
        Text("${results.size} cars", Modifier.padding(top = 14.dp, bottom = 10.dp), style = MaterialTheme.typography.bodySmall, color = Ink2)
        if (results.isEmpty()) {
            QuietNotice("No cars match. Try a shorter name or clear a filter.")
        } else {
            Panel { Column { results.forEachIndexed { i, c -> CarRow(c, onOpen); if (i < results.lastIndex) HorizontalDivider(color = OutlineSoft) } } }
        }
    }
}

@Composable
private fun chipColors() = FilterChipDefaults.filterChipColors(
    containerColor = SurfaceWhite, labelColor = Ink,
    selectedContainerColor = LinkSoft, selectedLabelColor = OnLinkSoft, selectedLeadingIconColor = OnLinkSoft,
)

@Composable
private fun chipBorder(selected: Boolean) = FilterChipDefaults.filterChipBorder(
    enabled = true, selected = selected, borderColor = Outline, selectedBorderColor = Link,
)

@Composable
private fun CarRow(car: Car, onOpen: (String) -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable { onOpen(car.id) }.defaultMinSize(minHeight = 72.dp).padding(start = 16.dp, top = 10.dp, bottom = 10.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        CarThumb(car)
        Column(Modifier.weight(1f)) {
            Text(car.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            val rare = if (car.rare != null) " \u00B7 Treasure Hunt" else ""
            Text("${car.toyNumber} \u00B7 ${car.year} \u00B7 ${car.series}$rare", style = MaterialTheme.typography.bodySmall, color = Ink2, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        val n = GarageStore.count(car.id)
        if (n > 0) Tag("\u00D7$n", Ink, Color.White)
        WishButton(car.id)
    }
}

@Composable
private fun WishButton(id: String) {
    val on = GarageStore.isWished(id)
    IconButton(onClick = { GarageStore.toggleWish(id) }) {
        Icon(
            if (on) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
            contentDescription = if (on) "Remove from wishlist" else "Add to wishlist",
            tint = if (on) Link else Ink,
        )
    }
}

// ---------- Garage ----------
@Composable
fun GarageScreen(onOpen: (String) -> Unit, onGoSearch: () -> Unit) {
    var tab by remember { mutableIntStateOf(0) }
    val titles = listOf("Cars", "Series", "Wishlist")
    Column(Modifier.fillMaxSize().background(Ground)) {
        Column(Modifier.padding(start = Gutter, end = Gutter, top = 20.dp)) {
            Text("MY GARAGE", style = MaterialTheme.typography.displaySmall, color = Ink)
            Text(
                when (tab) {
                    0 -> "${GarageStore.owned.values.sum()} cars \u00B7 ${GarageStore.owned.size} different castings"
                    1 -> "${seriesStats().size} series in progress"
                    else -> "${GarageStore.wishlist.size} cars on your wishlist"
                },
                Modifier.padding(top = 6.dp), style = MaterialTheme.typography.bodyMedium, color = Ink2,
            )
        }
        PrimaryTabRow(tab, Modifier.padding(top = 10.dp), containerColor = Ground, contentColor = Ink, indicator = {
            androidx.compose.material3.TabRowDefaults.PrimaryIndicator(Modifier.tabIndicatorOffset(tab), color = Track, width = 56.dp)
        }) {
            titles.forEachIndexed { i, t ->
                Tab(tab == i, { tab = i }, text = { Text(t, style = MaterialTheme.typography.labelMedium) },
                    selectedContentColor = Ink, unselectedContentColor = Ink2)
            }
        }
        Page {
            Spacer(Modifier.height(16.dp))
            when (tab) {
                0 -> if (GarageStore.owned.isEmpty()) EmptyGarage(onGoSearch) else
                    CardGrid(ownedCars()) { c, m ->
                        BlisterCard(c, m, onClick = { onOpen(c.id) }, footer = {
                            val n = GarageStore.count(c.id)
                            if (n > 1) Tag("\u00D7$n", Color(0x38000000), c.card.onCard)
                            Tag(c.line, Color(0x38000000), c.card.onCard)
                        })
                    }
                1 -> Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    seriesStats().forEach { s ->
                        Panel { Column(Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(s.name, style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
                                if (s.owned == s.total) Tag("Complete", com.diecastgarage.ui.theme.OkSoft, com.diecastgarage.ui.theme.Ok)
                                else Text("${s.owned} / ${s.total}", style = MaterialTheme.typography.bodySmall, color = Ink2)
                            }
                            Spacer(Modifier.height(10.dp))
                            TrackProgress(s.owned, s.total)
                        } }
                    }
                }
                else -> if (GarageStore.wishlist.isEmpty()) QuietNotice("Nothing on your wishlist yet. Tap the heart on any car.") else
                    CardGrid(GarageStore.wishlist.map { SampleData.byId(it) }) { c, m ->
                        BlisterCard(c, m, missing = GarageStore.count(c.id) == 0, onClick = { onOpen(c.id) },
                            footer = if (c.rare != null) ({ Tag(if (c.rare == "STH") "Super Treasure Hunt" else "Treasure Hunt", Rare, Color.White) }) else null)
                    }
            }
        }
    }
}

@Composable
private fun EmptyGarage(onGoSearch: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(top = 40.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text("START YOUR WALL", style = MaterialTheme.typography.headlineMedium, color = Ink)
        Text("Search by name or scan a card. Each car you add lands here as its own card.", Modifier.padding(vertical = 10.dp), style = MaterialTheme.typography.bodyMedium, color = Ink2)
        Button(onGoSearch, colors = ButtonDefaults.buttonColors(containerColor = Track, contentColor = Ink), modifier = Modifier.defaultMinSize(minHeight = 56.dp)) { Text("Search by name", style = MaterialTheme.typography.labelLarge) }
    }
}

// ---------- Car detail ----------
@Composable
fun CarDetailScreen(carId: String, onBack: () -> Unit) {
    val car = SampleData.byId(carId)
    val ctx = LocalContext.current
    val n = GarageStore.count(carId)
    Column(Modifier.fillMaxSize().background(Ground)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = Ink) }
            Spacer(Modifier.weight(1f))
            WishButton(carId)
        }
        Page {
            BlisterCard(car, Modifier.padding(horizontal = 10.dp), hero = true)
            Panel(Modifier.padding(top = 18.dp)) {
                Row(Modifier.padding(start = 16.dp, top = 8.dp, bottom = 8.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("In your garage", style = MaterialTheme.typography.labelLarge)
                        Text(if (n == 0) "Not in your garage yet" else if (n == 1) "You own this car" else "You own $n copies", style = MaterialTheme.typography.bodySmall, color = Ink2)
                    }
                    Stepper(n) { GarageStore.setCount(carId, it) }
                }
            }
            Panel(Modifier.padding(top = 12.dp)) {
                Column {
                    DetailRow("Toy number", car.toyNumber, first = true)
                    DetailRow("Year", car.year.toString())
                    DetailRow("Series", "${car.series} \u00B7 ${car.numberInSeries} of ${car.seriesTotal}")
                    DetailRow("Line", car.line)
                }
            }
            SectionHead("Buy", action = null)
            Panel {
                Column {
                    Store("Amazon.in", "https://www.amazon.in/s?k=hot+wheels+${Uri.encode(car.name + " " + car.toyNumber)}", ctx)
                    HorizontalDivider(color = OutlineSoft)
                    Store("Flipkart", "https://www.flipkart.com/search?q=hot+wheels+${Uri.encode(car.name + " " + car.toyNumber)}", ctx)
                }
            }
            Text(
                "Affiliate links: we may earn a commission when you buy through them. It does not change the price.",
                Modifier.padding(start = 2.dp, top = 8.dp), style = MaterialTheme.typography.bodySmall, color = Ink2,
            )
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String, first: Boolean = false) {
    if (!first) HorizontalDivider(color = OutlineSoft)
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 13.dp)) {
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, color = Ink2)
        Text(value, style = MaterialTheme.typography.labelMedium, color = Ink)
    }
}

@Composable
private fun Store(name: String, url: String, ctx: android.content.Context) {
    Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        Icon(Icons.Rounded.Storefront, null, tint = Ink2)
        Column(Modifier.weight(1f)) {
            Text(name, style = MaterialTheme.typography.titleMedium)
            Text("Price shown on the store", style = MaterialTheme.typography.bodySmall, color = Ink2)
        }
        FilledTonalButton(
            { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) },
            colors = ButtonDefaults.filledTonalButtonColors(containerColor = SurfaceTint, contentColor = Ink),
            modifier = Modifier.defaultMinSize(minHeight = 48.dp),
        ) { Text("Open", style = MaterialTheme.typography.labelLarge); Spacer(Modifier.size(6.dp)); Icon(Icons.AutoMirrored.Rounded.OpenInNew, null, Modifier.size(18.dp)) }
    }
}

@Composable
private fun Stepper(value: Int, onChange: (Int) -> Unit) {
    Row(Modifier.clip(RoundedCornerShape(50)).background(SurfaceWhite), verticalAlignment = Alignment.CenterVertically) {
        IconButton({ onChange(value - 1) }, enabled = value > 0) { Icon(Icons.Rounded.Remove, "Remove one") }
        Text("$value", Modifier.defaultMinSize(minWidth = 28.dp), style = MaterialTheme.typography.labelLarge, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        IconButton({ onChange(value + 1) }) { Icon(Icons.Rounded.Add, "Add one") }
    }
}

// ---------- Profile ----------
@Composable
fun ProfileScreen() {
    Page {
        Row(Modifier.padding(top = 24.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Box(Modifier.size(56.dp).clip(CircleShape).background(Ink), contentAlignment = Alignment.Center) { Text("SC", style = MaterialTheme.typography.titleMedium, color = Color.White) }
            Column {
                Text("SAMPLE COLLECTOR", style = MaterialTheme.typography.titleLarge)
                Text("Guest (sign-in comes later)", style = MaterialTheme.typography.bodySmall, color = Ink2)
            }
        }
        Panel(Modifier.padding(top = 18.dp)) {
            Column(Modifier.padding(16.dp)) {
                Row { Text("Scans today", Modifier.weight(1f), style = MaterialTheme.typography.labelLarge); Text("0 of 30 used", style = MaterialTheme.typography.bodySmall, color = Ink2) }
                Spacer(Modifier.height(10.dp))
                Box(Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)).background(SurfaceTint))
                Text("Guests get 30 scans a day; signed-in collectors get 60.", Modifier.padding(top = 8.dp), style = MaterialTheme.typography.bodySmall, color = Ink2)
            }
        }
        Panel(Modifier.padding(top = 14.dp)) {
            Column {
                listOf("My photos", "Deals", "Notifications", "Help & feedback", "Privacy & terms").forEachIndexed { i, t ->
                    if (i > 0) HorizontalDivider(color = OutlineSoft)
                    Row(Modifier.fillMaxWidth().defaultMinSize(minHeight = 56.dp).padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(t, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = Ink2)
                    }
                }
            }
        }
        Text(
            "DieCast Garage is an independent fan app, not affiliated with or endorsed by Mattel. Hot Wheels is a trademark of Mattel. Version 0.1.0 (prototype).",
            Modifier.padding(start = 2.dp, top = 14.dp), style = MaterialTheme.typography.bodySmall, color = Ink2,
        )
    }
}
