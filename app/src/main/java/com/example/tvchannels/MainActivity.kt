package com.example.tvchannels

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.MaterialTheme as M3
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage

class MainActivity : ComponentActivity() {

    private val vm: ChannelsViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = Color(0xFF64B5F6),
                    background = Color(0xFF0B0F17),
                    surface = Color(0xFF161C28)
                )
            ) {
                Box(Modifier.fillMaxSize().background(M3.colorScheme.background)) {
                    val current = vm.playing
                    if (current != null) {
                        PlayerScreen(
                            channel = current,
                            onClose = { vm.playing = null },
                            onStep = { vm.step(it) }
                        )
                    } else {
                        HomeScreen(vm)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(vm: ChannelsViewModel) {
    Column(Modifier.fillMaxSize().padding(12.dp)) {
        // الشريط العلوي
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Tv, contentDescription = null, tint = M3.colorScheme.primary)
            Text(
                "قنواتي",
                style = M3.typography.headlineSmall,
                color = Color.White,
                modifier = Modifier.padding(horizontal = 8.dp).weight(1f)
            )
            IconButton(onClick = { vm.load() }) {
                Icon(Icons.Default.Refresh, contentDescription = "تحديث", tint = Color.White)
            }
        }

        // المصادر الجاهزة
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(vertical = 6.dp)) {
            items(PRESET_SOURCES) { s ->
                FilterChip(
                    selected = vm.sourceUrl == s.url,
                    onClick = { vm.setSource(s.url) },
                    label = { Text(s.title) }
                )
            }
        }

        // البحث
        OutlinedTextField(
            value = vm.query,
            onValueChange = { vm.query = it },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            placeholder = { Text("ابحث عن قناة") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        // التصنيفات + المفضلة
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(vertical = 6.dp)) {
            item {
                FilterChip(
                    selected = vm.onlyFavorites,
                    onClick = { vm.onlyFavorites = !vm.onlyFavorites },
                    label = { Text("المفضلة") },
                    leadingIcon = { Icon(Icons.Default.Favorite, null, Modifier.size(16.dp)) }
                )
            }
            item {
                FilterChip(
                    selected = vm.selectedGroup == null,
                    onClick = { vm.selectedGroup = null },
                    label = { Text("الكل") }
                )
            }
            items(vm.groups) { g ->
                FilterChip(
                    selected = vm.selectedGroup == g,
                    onClick = { vm.selectedGroup = if (vm.selectedGroup == g) null else g },
                    label = { Text(g) }
                )
            }
        }

        // المحتوى
        Box(Modifier.fillMaxSize()) {
            when {
                vm.loading -> CircularProgressIndicator(Modifier.align(Alignment.Center))
                vm.error != null -> Column(
                    Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(vm.error!!, color = Color.White, textAlign = TextAlign.Center)
                    Button(onClick = { vm.load() }, modifier = Modifier.padding(top = 12.dp)) {
                        Text("إعادة المحاولة")
                    }
                }
                else -> {
                    val list = vm.filtered
                    if (list.isEmpty()) {
                        Text("لا توجد نتائج", color = Color.Gray, modifier = Modifier.align(Alignment.Center))
                    } else {
                        LazyVerticalGrid(
                            columns = GridCells.Adaptive(150.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(list, key = { it.url }) { ch ->
                                ChannelCard(
                                    channel = ch,
                                    favorite = ch.url in vm.favorites,
                                    onClick = { vm.playing = ch },
                                    onFavorite = { vm.toggleFavorite(ch) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ChannelCard(
    channel: Channel,
    favorite: Boolean,
    onClick: () -> Unit,
    onFavorite: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(Modifier.padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(70.dp)
                    .background(Color(0xFF222B3B), RoundedCornerShape(8.dp))
            ) {
                AsyncImage(
                    model = channel.logo,
                    contentDescription = channel.name,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize().padding(6.dp)
                )
                IconButton(
                    onClick = onFavorite,
                    modifier = Modifier.align(Alignment.TopEnd).size(32.dp)
                ) {
                    Icon(
                        if (favorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        contentDescription = "مفضلة",
                        tint = if (favorite) Color(0xFFFF5252) else Color.LightGray,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Text(
                channel.name,
                color = Color.White,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                style = M3.typography.bodyMedium,
                modifier = Modifier.padding(top = 6.dp)
            )
        }
    }
}
