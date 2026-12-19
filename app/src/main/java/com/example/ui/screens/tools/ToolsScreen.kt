package com.example.ui.screens.tools

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.domain.model.PdfToolId
import com.example.domain.model.ToolCategory
import com.example.ui.components.icon

@Composable
fun ToolsScreen(
  onLaunchTool: (PdfToolId) -> Unit,
  modifier: Modifier = Modifier,
  viewModel: ToolsViewModel = hiltViewModel(),
) {
  var searchQuery by remember { mutableStateOf("") }

  val filteredByCategory =
    remember(searchQuery) {
      ToolCategory.entries.associateWith { cat ->
        PdfToolId.entries.filter {
          it.category == cat &&
            (searchQuery.isBlank() ||
              it.title.contains(searchQuery, true) ||
              it.subtitle.contains(searchQuery, true))
        }
      }.filterValues { it.isNotEmpty() }
    }

  Scaffold(
    modifier = modifier.fillMaxSize(),
    contentWindowInsets = WindowInsets(0, 0, 0, 0),
    containerColor = MaterialTheme.colorScheme.background,
  ) { innerPadding ->
    LazyColumn(
      modifier = Modifier.fillMaxSize().padding(innerPadding),
      contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 18.dp, bottom = 104.dp),
      verticalArrangement = Arrangement.spacedBy(22.dp),
    ) {
      item {
        Text(
          text = "Tools",
          style = MaterialTheme.typography.headlineLarge,
          fontWeight = FontWeight.Bold,
          modifier = Modifier.padding(horizontal = 4.dp),
        )
      }

      item {
        TextField(
          value = searchQuery,
          onValueChange = { searchQuery = it },
          modifier = Modifier.fillMaxWidth().testTag("tools_search_input"),
          placeholder = { Text("Search tools") },
          leadingIcon = {
            Icon(
              Icons.Rounded.Search,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          },
          trailingIcon = {
            if (searchQuery.isNotEmpty()) {
              IconButton(onClick = { searchQuery = "" }) {
                Icon(Icons.Rounded.Close, contentDescription = "Clear search")
              }
            }
          },
          singleLine = true,
          shape = CircleShape,
          colors =
            TextFieldDefaults.colors(
              focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
              unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
              focusedIndicatorColor = Color.Transparent,
              unfocusedIndicatorColor = Color.Transparent,
              disabledIndicatorColor = Color.Transparent,
            ),
        )
      }

      items(filteredByCategory.entries.toList(), key = { it.key.name }) { (category, tools) ->
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text(
            text = category.title.uppercase(),
            style =
              MaterialTheme.typography.labelMedium.copy(
                letterSpacing = 0.9.sp,
                fontWeight = FontWeight.SemiBold,
              ),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 8.dp),
          )

          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            tools.chunked(2).forEach { pair ->
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                pair.forEach { tool ->
                  ToolCompactTile(
                    tool = tool,
                    onClick = {
                      viewModel.recordToolUse(tool)
                      onLaunchTool(tool)
                    },
                    modifier = Modifier.weight(1f),
                  )
                }
                if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun ToolCompactTile(
  tool: PdfToolId,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier =
      modifier
        .testTag("tool_tile_${tool.name}")
        .clip(RoundedCornerShape(18.dp))
        .clickable(onClick = onClick),
    shape = RoundedCornerShape(18.dp),
    color = MaterialTheme.colorScheme.surfaceContainerLow,
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Box(
        modifier =
          Modifier.size(38.dp)
            .clip(RoundedCornerShape(11.dp))
            .background(
              when (tool.category) {
                ToolCategory.SECURITY -> MaterialTheme.colorScheme.secondaryContainer
                ToolCategory.CONVERT -> MaterialTheme.colorScheme.tertiaryContainer
                else -> MaterialTheme.colorScheme.primaryContainer
              }
            ),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = tool.icon(),
          contentDescription = null,
          modifier = Modifier.size(20.dp),
          tint =
            when (tool.category) {
              ToolCategory.SECURITY -> MaterialTheme.colorScheme.onSecondaryContainer
              ToolCategory.CONVERT -> MaterialTheme.colorScheme.onTertiaryContainer
              else -> MaterialTheme.colorScheme.onPrimaryContainer
            },
        )
      }
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = tool.title,
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.SemiBold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = tool.subtitle,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}
