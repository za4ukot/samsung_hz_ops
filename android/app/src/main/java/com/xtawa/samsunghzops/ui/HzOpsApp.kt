@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.xtawa.samsunghzops.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.BatteryStd
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Divider
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.xtawa.samsunghzops.core.model.AppProfile
import com.xtawa.samsunghzops.core.model.Capability
import com.xtawa.samsunghzops.core.model.CapabilityState
import com.xtawa.samsunghzops.core.model.CapabilityStatus
import com.xtawa.samsunghzops.core.model.DisplayModeInfo
import com.xtawa.samsunghzops.core.model.RefreshMode
import com.xtawa.samsunghzops.core.model.RefreshRange
import com.xtawa.samsunghzops.ui.theme.SamsungHzOpsTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HzOpsApp(viewModel: MainViewModel) {
    SamsungHzOpsTheme {
        val state by viewModel.uiState.collectAsStateWithLifecycle()
        val snackbarHostState = remember { SnackbarHostState() }
        val context = LocalContext.current
        LaunchedEffect(state.snackbar) {
            state.snackbar?.let {
                snackbarHostState.showSnackbar(it)
                viewModel.clearSnackbar()
            }
        }
        if (state.detailTitle != null && state.detailBody != null) {
            AlertDialog(
                onDismissRequest = viewModel::closeDetails,
                confirmButton = { TextButton(onClick = viewModel::closeDetails) { Text("Понятно") } },
                title = { Text(state.detailTitle!!) },
                text = { Text(state.detailBody!!) },
            )
        }
        if (state.showEmergencyResetConfirm) {
            EmergencyResetDialog(
                snapshotCount = state.managedSnapshotCount,
                busy = state.busy,
                onDismiss = viewModel::dismissEmergencyReset,
                onConfirm = viewModel::confirmEmergencyReset,
            )
        }
        Scaffold(
            topBar = {
                var expanded by remember { mutableStateOf(false) }
                TopAppBar(
                    title = { Text("Samsung Hz Ops", fontWeight = FontWeight.SemiBold) },
                    actions = {
                        IconButton(onClick = { expanded = true }) {
                            Icon(Icons.Default.MoreVert, contentDescription = "Дополнительно")
                        }
                        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                            DropdownMenuItem(
                                text = { Text("Обновить состояние устройства") },
                                leadingIcon = { Icon(Icons.Default.Refresh, contentDescription = null) },
                                onClick = {
                                    expanded = false
                                    viewModel.refreshCapabilities()
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("Экстренный сброс") },
                                leadingIcon = { Icon(Icons.Default.Restore, contentDescription = null) },
                                enabled = !state.busy,
                                onClick = {
                                    expanded = false
                                    viewModel.requestEmergencyReset()
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("Диагностика") },
                                leadingIcon = { Icon(Icons.Default.Info, contentDescription = null) },
                                onClick = {
                                    expanded = false
                                    viewModel.showDetails(
                                        "Журнал диагностики",
                                        state.journal.take(10).joinToString("\n") { record ->
                                            "${if (record.committed) "✓" else "!"} ${record.operation}${record.error?.let { ": $it" } ?: ""}"
                                        }.ifBlank { "Записей транзакций пока нет" },
                                    )
                                },
                            )
                        }
                    },
                )
            },
            bottomBar = {
                NavigationBar {
                    AppDestination.entries.forEach { destination ->
                        NavigationBarItem(
                            selected = state.destination == destination,
                            onClick = { viewModel.selectDestination(destination) },
                            icon = { DestinationIcon(destination) },
                            label = { Text(destination.label) },
                        )
                    }
                }
            },
            snackbarHost = { SnackbarHost(snackbarHostState) },
        ) { padding ->
            when (state.destination) {
                AppDestination.CONTROL -> ControlPage(state, viewModel, padding)
                AppDestination.RULES -> RulesPage(state, viewModel, padding)
                AppDestination.TOOLS -> ToolsPage(state, viewModel, padding)
                AppDestination.MORE -> MorePage(state, viewModel, padding, context)
            }
        }
    }
}

@Composable
private fun DestinationIcon(destination: AppDestination) {
    val icon = when (destination) {
        AppDestination.CONTROL -> Icons.Default.Tune
        AppDestination.RULES -> Icons.Default.Security
        AppDestination.TOOLS -> Icons.Default.Build
        AppDestination.MORE -> Icons.Default.MoreHoriz
    }
    Icon(icon, contentDescription = destination.label)
}

@Composable
private fun ControlPage(
    state: MainUiState,
    viewModel: MainViewModel,
    padding: PaddingValues,
) {
    val modes = state.snapshot.supportedModes
    val hzValues = modes.map { it.refreshRateHz }.distinct().sorted()
    var minSlider by remember(hzValues, state.snapshot.range) {
        mutableFloatStateOf(state.snapshot.range?.minHz ?: hzValues.firstOrNull() ?: 60f)
    }
    var maxSlider by remember(hzValues, state.snapshot.range) {
        mutableFloatStateOf(state.snapshot.range?.maxHz ?: hzValues.lastOrNull() ?: 120f)
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(padding),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            CurrentRateCard(state)
        }
        item {
            SectionTitle("Основное управление частотой", "Смена режима записывает мин./макс. частоту в систему")
            Spacer(Modifier.height(8.dp))
            ModeSelector(state.snapshot.activeMode, viewModel::applyMode)
        }
        item {
            ElevatedCard {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Адаптивный диапазон", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Используются только реальные Display.Mode устройства; несуществующие режимы не подбираются.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    RangeSliderRow(
                        label = "Мин",
                        value = minSlider,
                        values = hzValues,
                        enabled = hzValues.isNotEmpty(),
                        onValueChange = { minSlider = it.coerceAtMost(maxSlider) },
                        onValueChangeFinished = {
                            viewModel.applyAdaptiveRange(minSlider, maxSlider)
                        },
                    )
                    RangeSliderRow(
                        label = "Макс",
                        value = maxSlider,
                        values = hzValues,
                        enabled = hzValues.isNotEmpty(),
                        onValueChange = { maxSlider = it.coerceAtLeast(minSlider) },
                        onValueChangeFinished = {
                            viewModel.applyAdaptiveRange(minSlider, maxSlider)
                        },
                    )
                }
            }
        }
        item {
            FeatureSwitchRow(
                icon = Icons.Default.BatteryStd,
                title = "Сохранять высокую частоту в PSM",
                summary = "Повторно применять высокую частоту при PSM; OEM-ключи Samsung требуют проверки на устройстве",
                checked = state.psm.keepHighRefresh,
                onCheckedChange = viewModel::setKeepHighRefresh,
                onInfo = { viewModel.showDetails("Высокая частота в PSM", "Отслеживает POWER_SAVE_MODE_CHANGED и применяет политику через Global-ключи PSM Samsung. Соответствие ключей требует проверки на прошивке.") },
            )
        }
        item {
            PermissionSummary(state, onRefresh = viewModel::refreshCapabilities)
        }
        item {
            OutlinedButton(
                modifier = Modifier.fillMaxWidth(),
                enabled = !state.busy,
                onClick = viewModel::requestEmergencyReset,
            ) {
                Icon(Icons.Default.Restore, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Экстренно сбросить все изменения")
            }
        }
    }
}

@Composable
private fun EmergencyResetDialog(
    snapshotCount: Int,
    busy: Boolean,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Default.Restore, contentDescription = null) },
        title = { Text("Экстренно сбросить все изменения") },
        text = {
            Text(
                "Будут остановлены автоматизация и монитор, а $snapshotCount записанных системных настроек восстановлены до исходного состояния. Режим энергосбережения не отключается, правила приложений не удаляются.",
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !busy) { Text("Отмена") }
        },
        confirmButton = {
            Button(onClick = onConfirm, enabled = !busy) { Text("Сбросить") }
        },
    )
}

@Composable
private fun CurrentRateCard(state: MainUiState) {
    ElevatedCard(
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
        ),
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Текущая частота обновления", style = MaterialTheme.typography.labelLarge)
                    Text(
                        state.snapshot.activeRefreshRateHz?.let { "%.0f Hz".format(it) } ?: "Чтение…",
                        style = MaterialTheme.typography.displaySmall,
                        fontWeight = FontWeight.Bold,
                    )
                }
                AssistChip(
                    onClick = {},
                    label = { Text(state.snapshot.activeMode.label) },
                    leadingIcon = { Icon(Icons.Default.Refresh, contentDescription = null) },
                )
            }
            Text(
                state.decision.reason,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                style = MaterialTheme.typography.bodyMedium,
            )
            state.snapshot.lastError?.let { error ->
                Text(error, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun ModeSelector(selected: RefreshMode, onSelected: (RefreshMode) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        RefreshMode.entries.forEach { mode ->
            FilterChip(
                modifier = Modifier.weight(1f),
                selected = selected == mode,
                onClick = { onSelected(mode) },
                label = {
                    Text(
                        when (mode) {
                            RefreshMode.STANDARD -> "Стандарт"
                            RefreshMode.ADAPTIVE -> "Адаптив"
                            RefreshMode.MAXIMUM -> "Максимум"
                        },
                    )
                },
                leadingIcon = if (selected == mode) {
                    { Icon(Icons.Default.CheckCircle, contentDescription = null) }
                } else null,
            )
        }
    }
}

@Composable
private fun RangeSliderRow(
    label: String,
    value: Float,
    values: List<Float>,
    enabled: Boolean,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit,
) {
    val min = values.firstOrNull() ?: 60f
    val max = values.lastOrNull() ?: 120f
    val steps = (values.size - 2).coerceAtLeast(0)
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, modifier = Modifier.width(36.dp), style = MaterialTheme.typography.labelMedium)
        Slider(
            modifier = Modifier.weight(1f),
            value = value.coerceIn(min, max),
            onValueChange = onValueChange,
            onValueChangeFinished = onValueChangeFinished,
            valueRange = min..max,
            steps = steps,
            enabled = enabled && min < max,
        )
        Text("%.0f".format(value), modifier = Modifier.width(52.dp), style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
private fun PermissionSummary(state: MainUiState, onRefresh: () -> Unit) {
    val granted = state.capabilities.count { it.state == CapabilityState.GRANTED }
    ElevatedCard {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Lock, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Права и возможности", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                Text("$granted/${state.capabilities.size}", style = MaterialTheme.typography.labelLarge)
                IconButton(onClick = onRefresh) { Icon(Icons.Default.Refresh, contentDescription = "Обновить") }
            }
            state.capabilities.filter { it.state != CapabilityState.GRANTED }.take(2).forEach {
                Text("• ${it.explanation}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun RulesPage(state: MainUiState, viewModel: MainViewModel, padding: PaddingValues) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(padding),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { SectionTitle("Правила", "Все триггеры передаются в единый движок политик частоты") }
        item {
            FeatureSwitchRow(
                icon = Icons.Default.Security,
                title = "Автоматизация",
                summary = "Частота зависит от переднего плана, экрана блокировки, камеры, трансляции и режима сгиба",
                checked = state.automationEnabled,
                onCheckedChange = viewModel::setAutomationEnabled,
                onInfo = { viewModel.showDetails("Автоматизация", "Запускает foreground-сервис для потока политик; сервис обращается к RefreshRateRepository, а не пишет напрямую в Settings.") },
            )
        }
        item {
            ElevatedCard {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Apps, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Частота для приложений", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                        IconButton(onClick = viewModel::addForegroundProfile) { Icon(Icons.Default.Add, contentDescription = "Добавить текущее приложение") }
                    }
                    Text("Откройте нужное приложение и нажмите +, чтобы сохранить для него режим и диапазон.", style = MaterialTheme.typography.bodySmall)
                    if (state.profiles.isEmpty()) {
                        Text("Правил для приложений пока нет", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        state.profiles.forEach { profile -> ProfileRow(profile, viewModel::deleteProfile) }
                    }
                }
            }
        }
        item {
            RuleInfoCard("Выключенный экран и блокировка", "При выключении экрана или блокировке включается стандартный режим, после разблокировки восстанавливается политика", Icons.Default.Lock) {
                viewModel.showDetails("Экран и блокировка", "По умолчанию включены pauseWhenScreenOff/pauseOnKeyguard, чтобы экран не держал высокую частоту.")
            }
        }
        item {
            RuleInfoCard("Камера и трансляция", "При работе камеры или Cast может включаться максимальная частота", Icons.Default.PlayArrow) {
                viewModel.showDetails("Камера и трансляция", "Сигналы камеры и Cast участвуют в общем решении политики, а не меняют настройки напрямую в обработчике событий.")
            }
        }
        item {
            RuleInfoCard("Складной экран", "Профили основного и внешнего экрана разделены; если внешний экран недоступен, отображается статус", Icons.Default.MoreHoriz) {
                viewModel.showDetails("Складной экран", "Ключи внешнего экрана и состояние сгиба требуют калибровки на устройстве; интерфейс показывает статус доступности.")
            }
        }
    }
}

@Composable
private fun ProfileRow(profile: AppProfile, onDelete: (AppProfile) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.weight(1f)) {
            Text(profile.appLabel, style = MaterialTheme.typography.bodyLarge)
            Text("${profile.packageName} · ${profile.preferredMode.name}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        IconButton(onClick = { onDelete(profile) }) { Icon(Icons.Default.Delete, contentDescription = "Удалить") }
    }
}

@Composable
private fun ToolsPage(state: MainUiState, viewModel: MainViewModel, padding: PaddingValues) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(padding),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { SectionTitle("Инструменты", "Для каждого инструмента указаны нужные права и поддержка устройством") }
        item {
            FeatureSwitchRow(Icons.Default.PlayArrow, "Монитор частоты обновления", "Постоянное уведомление с текущей частотой Display.Mode", false, { _ -> }, onInfo = viewModel::startMonitor)
            Row(Modifier.fillMaxWidth().padding(start = 56.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = viewModel::startMonitor) { Icon(Icons.Default.PlayArrow, contentDescription = null); Spacer(Modifier.width(4.dp)); Text("Запуск") }
                TextButton(onClick = viewModel::stopMonitor) { Icon(Icons.Default.Stop, contentDescription = null); Spacer(Modifier.width(4.dp)); Text("Стоп") }
            }
        }
        item { FeatureSwitchRow(Icons.Default.Speed, "Скорость сети в статус-баре", "Показывает скорость сети через OEM-настройку network_speed", state.networkSpeedEnabled, viewModel::setNetworkSpeed, onInfo = { viewModel.showDetails("Скорость сети", "Требуется право записи Settings.System; на некоторых версиях Samsung также нужна перезагрузка System UI.") }) }
        item { FeatureSwitchRow(Icons.Default.BatteryStd, "Быстрый Doze", "Изменяет device_idle_constants для более быстрого перехода в режим ожидания", state.quickDozeEnabled, viewModel::setQuickDoze, onInfo = { viewModel.showDetails("Быстрый Doze", "Записывает Global device_idle_constants; при отключении удаляет значение, и система использует параметры по умолчанию.") }) }
        item { FeatureSwitchRow(Icons.Default.DarkMode, "Системные анимации", "Отключает три множителя анимаций для снижения задержек интерфейса", state.animationsEnabled, viewModel::setAnimations, onInfo = { viewModel.showDetails("Системные анимации", "Изменяет три Global-ключа: window/transition/animator_duration_scale.") }) }
        item { FeatureSwitchRow(Icons.Default.Settings, "Принудительный размер окон", "Разрешает приложениям без resizeable работать в многозадачности", state.forceResizableEnabled, viewModel::setForceResizable, onInfo = { viewModel.showDetails("Принудительный размер", "Использует Global force_resizable_activities; требуется привилегированная запись Secure/Global.") }) }
        item { FeatureSwitchRow(Icons.Default.Sensors, "Отключение датчиков", "Быстро отключает датчики через глобальный ключ sensors_off", state.sensorsOffEnabled, viewModel::setSensorsOff, onInfo = { viewModel.showDetails("Датчики", "Требуется привилегированная запись; разные версии One UI могут сбрасывать состояние.") }) }
        item { FeatureSwitchRow(Icons.Default.Sync, "Автосинхронизация", "Переключает главный флаг ContentResolver", state.syncEnabled, viewModel::setSync, onInfo = { viewModel.showDetails("Автосинхронизация", "Использует системный ContentResolver.setMasterSyncAutomatically.") }) }
        item { ToolInfoRow("AOD / Always On Display", "Управляет параметром aod_mode", Icons.Default.DarkMode) { viewModel.setAod(!state.aodEnabled) } }
        item { ToolInfoRow("Защита батареи", "Лимит зарядки Samsung зависит от OEM; без доступного бэкенда работает только чтение", Icons.Default.BatteryStd) { viewModel.showDetails("Защита батареи", "Приложение не подменяет запись BatteryManager; в будущем возможна интеграция с сервисами Samsung.") } }
        item { ToolInfoRow("Разрешение экрана", "DisplayManager не позволяет обычным приложениям менять физическое разрешение", Icons.Default.Settings) { viewModel.showDetails("Разрешение", "Требуется OEM/Root-бэкенд; сейчас раздел только показывает доступность.") } }
    }
}

@Composable
private fun MorePage(state: MainUiState, viewModel: MainViewModel, padding: PaddingValues, context: Context) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(padding),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { SectionTitle("Ещё", "Права, интеграции, диагностика и восстановление") }
        item {
            ElevatedCard {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Security, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Список разрешений", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                        TextButton(onClick = viewModel::refreshCapabilities) { Text("Обновить") }
                    }
                    state.capabilities.forEach { capability ->
                        CapabilityRow(capability) {
                            handleCapabilityAction(capability, viewModel, context)
                        }
                    }
                }
            }
        }
        item { ToolInfoRow("Tasker / Locale", "Заглушка для действий и условий; рекомендуется использовать app shortcuts или broadcast", Icons.Default.ArrowForward) { viewModel.showDetails("Tasker / Locale", "В будущем будут добавлены broadcast-команды: SET_MODE, SET_RANGE, GET_STATUS с защитой прав.") } }
        item { ToolInfoRow("Ярлыки и плитка QS", "Плитка режима частоты зарегистрирована; её можно добавить в панель быстрых настроек", Icons.Default.Tune) { viewModel.showDetails("QS Tile", "RefreshModeTileService считывает текущую политику и переключает режимы Standard/Adaptive/Maximum.") } }
        item { ToolInfoRow("Тема и язык", "Динамические цвета Material 3; тёмная тема и язык следуют за системой", Icons.Default.Language) { viewModel.showDetails("Тема и язык", "Сейчас используются системные динамические цвета и locale.") } }
        item { ToolInfoRow("Журнал диагностики", "Последние транзакции (${state.journal.size}); включают ошибки и откаты", Icons.Default.Info) { viewModel.showDetails("Журнал диагностики", state.journal.take(10).joinToString("\n") { record -> "${if (record.committed) "✓" else "!"} ${record.operation}${record.error?.let { ": $it" } ?: ""}" }.ifBlank { "Записей транзакций пока нет" }) } }
        item {
            ToolInfoRow(
                "Экстренно сбросить все изменения",
                "Остановить автоматизацию/монитор и восстановить ${state.managedSnapshotCount} записанных настроек",
                Icons.Default.Restore,
            ) { viewModel.requestEmergencyReset() }
        }
        item {
            Text("Samsung Hz Ops · Native 0.1.0", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun SectionTitle(title: String, summary: String) {
    Column {
        Text(title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
        Text(summary, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun FeatureSwitchRow(
    icon: ImageVector,
    title: String,
    summary: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    onInfo: () -> Unit,
) {
    ElevatedCard {
        Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            IconButton(onClick = onInfo) { Icon(Icons.Default.Info, contentDescription = "Подробнее") }
            Switch(checked = checked, onCheckedChange = onCheckedChange)
        }
    }
}

@Composable
private fun RuleInfoCard(title: String, summary: String, icon: ImageVector, onClick: () -> Unit) {
    ElevatedCard(onClick = onClick) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(Icons.Default.ArrowForward, contentDescription = null)
        }
    }
}

@Composable
private fun ToolInfoRow(title: String, summary: String, icon: ImageVector, onClick: () -> Unit) {
    ElevatedCard(onClick = onClick) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(Icons.Default.ArrowForward, contentDescription = null)
        }
    }
}

@Composable
private fun CapabilityRow(capability: CapabilityStatus, onAction: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Icon(
            if (capability.state == CapabilityState.GRANTED) Icons.Default.CheckCircle else Icons.Default.ErrorOutline,
            contentDescription = null,
            tint = if (capability.state == CapabilityState.GRANTED) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
        )
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(capability.capability.name, style = MaterialTheme.typography.bodyMedium)
            Text(capability.explanation, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (capability.actionLabel != null) TextButton(onClick = onAction) { Text(capability.actionLabel) }
    }
}

private fun handleCapabilityAction(
    capability: CapabilityStatus,
    viewModel: MainViewModel,
    context: Context,
) {
    when (capability.capability) {
        Capability.WRITE_SYSTEM_SETTINGS -> startSettingsActivity(
            context = context,
            intent = viewModel.openWriteSettingsIntent(),
            viewModel = viewModel,
            fallbackTitle = "Изменение системных настроек",
            fallbackBody = capability.explanation,
        )

        Capability.WRITE_SECURE_SETTINGS,
        Capability.WRITE_GLOBAL_SETTINGS,
        Capability.SHIZUKU,
        -> {
            if (viewModel.shouldOpenShizuku()) {
                val shizukuIntent = viewModel.openShizukuIntent()
                if (shizukuIntent == null) {
                    viewModel.showDetails(
                        "Требуется Shizuku",
                        "Установите и запустите Shizuku, затем вернитесь в Samsung Hz Ops и нажмите «Разрешить».",
                    )
                } else {
                    startSettingsActivity(
                        context = context,
                        intent = shizukuIntent,
                        viewModel = viewModel,
                        fallbackTitle = "Открыть Shizuku",
                        fallbackBody = "Не удалось открыть Shizuku; запустите Shizuku вручную и включите сервис.",
                    )
                }
            } else {
                viewModel.ensurePrivilegedSettingsAccess()
            }
        }

        Capability.ACCESSIBILITY -> startSettingsActivity(
            context = context,
            intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS),
            viewModel = viewModel,
            fallbackTitle = "Специальные возможности",
            fallbackBody = capability.explanation,
        )

        Capability.OVERLAY -> startSettingsActivity(
            context = context,
            intent = Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:${context.packageName}"),
            ),
            viewModel = viewModel,
            fallbackTitle = "Поверх других окон",
            fallbackBody = capability.explanation,
        )

        Capability.NOTIFICATIONS -> startSettingsActivity(
            context = context,
            intent = notificationSettingsIntent(context),
            viewModel = viewModel,
            fallbackTitle = "Уведомления",
            fallbackBody = capability.explanation,
        )

        Capability.IGNORE_BATTERY_OPTIMIZATIONS -> startSettingsActivity(
            context = context,
            intent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS),
            viewModel = viewModel,
            fallbackTitle = "Оптимизация батареи",
            fallbackBody = capability.explanation,
        )

        Capability.READ_DISPLAY,
        Capability.BATTERY_MANAGER,
        -> viewModel.showDetails(capability.capability.name, capability.explanation)
    }
}

private fun notificationSettingsIntent(context: Context): Intent =
    if (Build.VERSION.SDK_INT >= 26) {
        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
            .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
    } else {
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}"))
    }

private fun startSettingsActivity(
    context: Context,
    intent: Intent,
    viewModel: MainViewModel,
    fallbackTitle: String,
    fallbackBody: String,
) {
    runCatching { context.startActivity(intent) }
        .onFailure { viewModel.showDetails(fallbackTitle, fallbackBody) }
}
