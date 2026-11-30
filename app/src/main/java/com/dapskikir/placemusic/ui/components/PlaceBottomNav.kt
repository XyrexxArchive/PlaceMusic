package com.dapskikir.placemusic.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dapskikir.placemusic.ui.theme.LocalPlaceColors

data class PlaceNavItem(
    val route: String,
    val label: String,
    val icon: ImageVector
)

val placeNavItems = listOf(
    PlaceNavItem("home", "Beranda", Icons.Rounded.Home),
    PlaceNavItem("search", "Search", Icons.Rounded.Search),
    PlaceNavItem("playlist", "Playlist", Icons.Rounded.LibraryMusic),
    PlaceNavItem("settings", "Pengaturan", Icons.Rounded.Settings)
)

/** Bottom navigation dock (glass sheet on the Liquid Glass theme). */
@Composable
fun PlaceBottomNav(
    currentRoute: String,
    onSelect: (String) -> Unit
) {
    val colors = LocalPlaceColors.current
    val selectedIndex = placeNavItems.indexOfFirst { it.route == currentRoute }

    GlassSurface(
        modifier = Modifier
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .fillMaxWidth(),
        cornerRadius = 26
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp)
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            placeNavItems.forEachIndexed { index, item ->
                val selected = index == selectedIndex
                val itemWeight = 1f
                Box(
                    modifier = Modifier
                        .weight(itemWeight)
                        .fillMaxWidth()
                        .height(52.dp),
                    contentAlignment = Alignment.Center
                ) {
                    val pillWidth: Dp by animateDpAsState(
                        targetValue = if (selected) 54.dp else 44.dp,
                        animationSpec = spring(stiffness = 380f),
                        label = "navPill"
                    )
                    val tint by animateColorAsState(
                        targetValue = if (selected) colors.accent else colors.textTertiary,
                        label = "navTint"
                    )
                    Box(
                        modifier = Modifier
                            .offset(y = if (selected) (-2).dp else 0.dp)
                            .width(pillWidth)
                            .height(44.dp)
                            .clip(RoundedCornerShape(22.dp))
                            .background(
                                if (selected) colors.accent.copy(alpha = 0.14f)
                                else androidx.compose.ui.graphics.Color.Transparent
                            )
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) { onSelect(item.route) },
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = item.icon,
                                contentDescription = item.label,
                                tint = tint,
                                modifier = Modifier.size(21.dp)
                            )
                            Text(
                                text = item.label,
                                color = tint,
                                fontSize = 9.5.sp,
                                lineHeight = 11.sp
                            )
                        }
                    }
                }
            }
        }
    }
}
